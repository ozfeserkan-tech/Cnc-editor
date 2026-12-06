package com.example.nc

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object NcParser {

    private enum class Plane { G17_XY, G18_XZ, G19_YZ }

    private data class WordToken(val letter: Char, val rawValue: String, val numValue: Float?)

    fun parse(
        code: String,
        machineType: MachineType,
        dialect: ControllerDialect,
        latheDiameterMode: Boolean,
    ): ParsedProgram {
        val rawLines = code.split('\n')
        val segments = ArrayList<ToolpathSegment>(rawLines.size * 2)
        val holes = ArrayList<DrillHoleMarker>()
        val diagnostics = ArrayList<NcDiagnostic>()
        val toolsSet = LinkedHashSet<Int>()

        var plane = if (machineType == MachineType.LATHE_2AXIS) Plane.G18_XZ else Plane.G17_XY
        var isAbsolute = true // G90
        var isMetric = true // G21
        var motionCode = 0 // 0, 1, 2, 3, 81, 82, 83, 73, 84, 85
        var activeTool = 1
        var toolCalledExplicitly = false
        var feed = 0f
        var spindleRpm = 0
        var spindleRunning = false
        var retractR = 2f
        var cannedZ = -5f
        var peckQ = 2f
        var returnToInitialZ = true // G98 true, G99 false
        var initialCannedZ = 10f
        var programEnded = false
        var lastBlockN: Int? = null
        val seenBlockNs = HashSet<Int>()

        var curX = 0f
        var curY = 0f
        var curZ = if (machineType == MachineType.LATHE_2AXIS) 25f else 20f

        var rapidWarningCount = 0
        var noFeedWarningCount = 0
        var noSpindleWarningCount = 0

        var cumulativeDist = 0f
        var totalCutLength = 0f
        var totalRapidLength = 0f
        var estimatedTimeSec = 0f

        val wordRegex = Regex("([A-Za-z])([+-]?\\d*(?:\\.\\d+)?)")

        for (lineIdx in rawLines.indices) {
            val raw = rawLines[lineIdx].trim()
            if (raw.isEmpty() || raw == "%" || raw.startsWith("O", ignoreCase = true) && raw.drop(1).all { it.isDigit() }) {
                continue
            }

            // Parentheses balance check
            var parenDepth = 0
            var parenError = false
            for (ch in raw) {
                if (ch == '(') parenDepth++
                else if (ch == ')') {
                    parenDepth--
                    if (parenDepth < 0) parenError = true
                }
            }
            if (parenDepth != 0 || parenError) {
                diagnostics.add(
                    NcDiagnostic(
                        lineIndex = lineIdx,
                        lineLabel = "Satır ${lineIdx + 1}",
                        severity = DiagnosticSeverity.ERROR,
                        title = "Parantez Hatası",
                        detail = "Açılan veya kapanan yorum parantezi '()' eşleşmiyor.",
                    )
                )
            }

            // Strip comments (...) and ;...
            var cleaned = raw.replace(Regex("\\([^)]*\\)"), " ")
            val semiIdx = cleaned.indexOf(';')
            if (semiIdx >= 0) cleaned = cleaned.substring(0, semiIdx)
            cleaned = cleaned.trim()
            if (cleaned.isEmpty() || cleaned.startsWith("/")) continue

            // Siemens CYCLE81/83 simple support
            if (dialect == ControllerDialect.SIEMENS_SINUMERIK && cleaned.contains("CYCLE8", ignoreCase = true)) {
                val isPeck = cleaned.contains("CYCLE83", ignoreCase = true)
                val argsText = cleaned.substringAfter('(', "").substringBefore(')')
                val nums = argsText.split(',').mapNotNull { it.trim().toFloatOrNull() }
                val rPlane = nums.getOrNull(1) ?: 2f
                val depthZ = nums.getOrNull(3) ?: nums.getOrNull(2) ?: -10f
                val holeX = curX
                val holeY = curY
                val start3 = toWorldPos(holeX, holeY, curZ, machineType, latheDiameterMode)
                val r3 = toWorldPos(holeX, holeY, rPlane, machineType, latheDiameterMode)
                val b3 = toWorldPos(holeX, holeY, depthZ, machineType, latheDiameterMode)

                fun pushSeg(a: Vec3, b: Vec3, kind: SegmentKind, label: String) {
                    val len = dist3(a, b)
                    if (len < 0.0001f) return
                    cumulativeDist += len
                    if (kind == SegmentKind.RAPID) totalRapidLength += len else totalCutLength += len
                    segments.add(
                        ToolpathSegment(
                            start = a, end = b, kind = kind,
                            toolNumber = activeTool, lineIndex = lineIdx,
                            feed = feed, spindleRpm = spindleRpm, gCodeLabel = label,
                            displayPosEnd = Vec3(holeX, holeY, depthZ),
                            cumulativeDist = cumulativeDist,
                        )
                    )
                }

                val cycleName = if (isPeck) "CYCLE83" else "CYCLE81"
                pushSeg(start3, r3, SegmentKind.RAPID, "G00")
                pushSeg(r3, b3, SegmentKind.DRILL, cycleName)
                pushSeg(b3, start3, SegmentKind.RAPID, "G00")
                holes.add(DrillHoleMarker(b3.x, b3.y, r3.z, b3.z, activeTool, lineIdx, cycleName))
                continue
            }

            // Siemens tool name T="T1"
            if (cleaned.contains("T=\"", ignoreCase = true)) {
                val tMatch = Regex("T=\"[^\"]*?(\\d+)\"", RegexOption.IGNORE_CASE).find(cleaned)
                val parsedT = tMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (parsedT != null) {
                    activeTool = parsedT.coerceAtLeast(1)
                    toolCalledExplicitly = true
                    toolsSet.add(activeTool)
                }
                cleaned = cleaned.replace(Regex("T=\"[^\"]*\"", RegexOption.IGNORE_CASE), " ")
            }

            val tokens = ArrayList<WordToken>()
            for (m in wordRegex.findAll(cleaned)) {
                val letter = m.groupValues[1].first().uppercaseChar()
                val rawVal = m.groupValues[2]
                if (rawVal.isEmpty() || rawVal == "+" || rawVal == "-") {
                    diagnostics.add(
                        NcDiagnostic(
                            lineIndex = lineIdx,
                            lineLabel = "Satır ${lineIdx + 1}",
                            severity = DiagnosticSeverity.ERROR,
                            title = "Eksik Sayısal Değer",
                            detail = "'$letter' adresinden sonra geçerli bir sayı bekleniyor.",
                        )
                    )
                    continue
                }
                tokens.add(WordToken(letter, rawVal, rawVal.toFloatOrNull()))
            }

            var blockHasAxisMove = false
            var targetX: Float? = null
            var targetY: Float? = null
            var targetZ: Float? = null
            var paramI: Float? = null
            var paramJ: Float? = null
            var paramK: Float? = null
            var paramR: Float? = null
            var paramQ: Float? = null
            var hasG28 = false
            var lineCanceledCanned = false

            for (tok in tokens) {
                val v = tok.numValue ?: continue
                when (tok.letter) {
                    'N' -> {
                        val nVal = v.toInt()
                        if (!seenBlockNs.add(nVal)) {
                            diagnostics.add(
                                NcDiagnostic(
                                    lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.WARNING,
                                    "Tekrarlanan Blok Numarası", "N$nVal blok numarası birden fazla kez kullanılmış.",
                                )
                            )
                        } else if (lastBlockN != null && nVal < lastBlockN) {
                            diagnostics.add(
                                NcDiagnostic(
                                    lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.INFO,
                                    "Sırasız Blok Numarası", "N$nVal önceki bloktan (N$lastBlockN) küçük.",
                                )
                            )
                        }
                        lastBlockN = nVal
                    }
                    'G' -> {
                        val gInt = v.toInt()
                        when (gInt) {
                            0 -> motionCode = 0
                            1 -> motionCode = 1
                            2 -> motionCode = 2
                            3 -> motionCode = 3
                            17 -> plane = Plane.G17_XY
                            18 -> plane = Plane.G18_XZ
                            19 -> plane = Plane.G19_YZ
                            20 -> isMetric = false
                            21 -> isMetric = true
                            28 -> hasG28 = true
                            73, 81, 82, 83, 84, 85 -> {
                                motionCode = gInt
                                initialCannedZ = curZ
                            }
                            80 -> {
                                motionCode = 0
                                lineCanceledCanned = true
                            }
                            90 -> isAbsolute = true
                            91 -> isAbsolute = false
                            98 -> returnToInitialZ = true
                            99 -> returnToInitialZ = false
                        }
                    }
                    'M' -> {
                        when (v.toInt()) {
                            3, 4 -> spindleRunning = true
                            5 -> spindleRunning = false
                            2, 30 -> {
                                spindleRunning = false
                                programEnded = true
                            }
                        }
                    }
                    'T' -> {
                        val rawInt = tok.rawValue.substringBefore('.').toIntOrNull() ?: v.toInt()
                        val parsedTool = if (machineType == MachineType.LATHE_2AXIS && tok.rawValue.length >= 4) {
                            tok.rawValue.take(2).toIntOrNull() ?: rawInt
                        } else {
                            rawInt
                        }
                        activeTool = parsedTool.coerceAtLeast(1)
                        toolCalledExplicitly = true
                        toolsSet.add(activeTool)
                    }
                    'F' -> feed = v
                    'S' -> spindleRpm = v.toInt()
                    'X' -> { targetX = v; blockHasAxisMove = true }
                    'Y' -> { targetY = v; blockHasAxisMove = true }
                    'Z' -> { targetZ = v; blockHasAxisMove = true }
                    'I' -> paramI = v
                    'J' -> paramJ = v
                    'K' -> paramK = v
                    'R' -> paramR = v
                    'Q' -> paramQ = v
                }
            }

            if (lineCanceledCanned && !blockHasAxisMove) continue

            // Handle G28 Home Return
            if (hasG28) {
                val nextX = if (targetX != null && isAbsolute) targetX else curX
                val nextY = if (targetY != null && isAbsolute) targetY else curY
                val nextZ = if (targetZ != null && isAbsolute) targetZ else curZ
                val homeX = if (targetX != null) 0f else nextX
                val homeY = if (targetY != null) 0f else nextY
                val homeZ = if (targetZ != null) (if (machineType == MachineType.LATHE_2AXIS) 35f else 30f) else nextZ

                val p0 = toWorldPos(curX, curY, curZ, machineType, latheDiameterMode)
                val p1 = toWorldPos(homeX, homeY, homeZ, machineType, latheDiameterMode)
                val d = dist3(p0, p1)
                if (d > 0.001f) {
                    cumulativeDist += d
                    totalRapidLength += d
                    segments.add(
                        ToolpathSegment(
                            start = p0, end = p1, kind = SegmentKind.RAPID,
                            toolNumber = activeTool, lineIndex = lineIdx,
                            feed = feed, spindleRpm = spindleRpm, gCodeLabel = "G28",
                            displayPosEnd = Vec3(homeX, homeY, homeZ),
                            cumulativeDist = cumulativeDist,
                        )
                    )
                }
                curX = homeX; curY = homeY; curZ = homeZ
                continue
            }

            // Canned Drilling Cycles (G73, G81, G82, G83, G84, G85)
            if (motionCode in listOf(73, 81, 82, 83, 84, 85) && (blockHasAxisMove || paramR != null)) {
                val scale = if (isMetric) 1f else 25.4f
                val holeX = when {
                    targetX == null -> curX
                    isAbsolute -> targetX * scale
                    else -> curX + targetX * scale
                }
                val holeY = when {
                    targetY == null -> curY
                    isAbsolute -> targetY * scale
                    else -> curY + targetY * scale
                }
                if (paramR != null) retractR = paramR * scale
                if (targetZ != null) {
                    cannedZ = if (isAbsolute) targetZ * scale else curZ + targetZ * scale
                }
                if (paramQ != null) peckQ = max(0.5f, paramQ * scale)

                if (feed <= 0f && noFeedWarningCount < 3) {
                    noFeedWarningCount++
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.ERROR,
                            "Delik İlerleme Hızı (F) Eksik", "G$motionCode delme çevriminde F değeri 0 veya tanımlı değil.",
                        )
                    )
                }
                if ((!spindleRunning || spindleRpm <= 0) && noSpindleWarningCount < 3) {
                    noSpindleWarningCount++
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.WARNING,
                            "İş Mili Kapalı", "Delme çevrimi sırasında M03/M04 veya S devri aktif değil.",
                        )
                    )
                }

                val safeRetract = if (returnToInitialZ) max(initialCannedZ, retractR) else retractR
                val pStart = toWorldPos(curX, curY, curZ, machineType, latheDiameterMode)
                val pAbove = toWorldPos(holeX, holeY, safeRetract, machineType, latheDiameterMode)
                val pR = toWorldPos(holeX, holeY, retractR, machineType, latheDiameterMode)
                val pBottom = toWorldPos(holeX, holeY, cannedZ, machineType, latheDiameterMode)

                fun addHoleSeg(a: Vec3, b: Vec3, kind: SegmentKind, label: String, dispZ: Float) {
                    val len = dist3(a, b)
                    if (len < 0.0001f) return
                    cumulativeDist += len
                    if (kind == SegmentKind.RAPID) totalRapidLength += len else totalCutLength += len
                    estimatedTimeSec += len / max(1f, if (kind == SegmentKind.RAPID) 4000f / 60f else max(60f, feed) / 60f)
                    segments.add(
                        ToolpathSegment(
                            start = a, end = b, kind = kind,
                            toolNumber = activeTool, lineIndex = lineIdx,
                            feed = feed, spindleRpm = spindleRpm, gCodeLabel = label,
                            displayPosEnd = Vec3(holeX, holeY, dispZ),
                            cumulativeDist = cumulativeDist,
                        )
                    )
                }

                addHoleSeg(pStart, pAbove, SegmentKind.RAPID, "G00", safeRetract)
                addHoleSeg(pAbove, pR, SegmentKind.RAPID, "G00", retractR)
                addHoleSeg(pR, pBottom, SegmentKind.DRILL, "G$motionCode", cannedZ)
                addHoleSeg(pBottom, pAbove, SegmentKind.RAPID, "G00", safeRetract)

                holes.add(
                    DrillHoleMarker(
                        x = pBottom.x,
                        y = pBottom.y,
                        zTop = pR.z,
                        zBottom = pBottom.z,
                        toolNumber = activeTool,
                        lineIndex = lineIdx,
                        cycleCode = "G$motionCode",
                    )
                )

                curX = holeX
                curY = holeY
                curZ = safeRetract
                continue
            }

            if (!blockHasAxisMove) continue

            val scale = if (isMetric) 1f else 25.4f
            val nextX = when {
                targetX == null -> curX
                isAbsolute -> targetX * scale
                else -> curX + targetX * scale
            }
            val nextY = when {
                targetY == null -> curY
                isAbsolute -> targetY * scale
                else -> curY + targetY * scale
            }
            val nextZ = when {
                targetZ == null -> curZ
                isAbsolute -> targetZ * scale
                else -> curZ + targetZ * scale
            }

            // Diagnostics for linear/arc cutting moves
            if (motionCode in 1..3) {
                if (!toolCalledExplicitly && toolsSet.isEmpty()) {
                    toolCalledExplicitly = true
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.INFO,
                            "Takım Çağrısı Eksik", "Kesme başlamadan önce T01 gibi bir takım çağrısı önerilir.",
                        )
                    )
                }
                if (feed <= 0f && noFeedWarningCount < 3) {
                    noFeedWarningCount++
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.ERROR,
                            "İlerleme Hızı (F) Sıfır", "G0$motionCode kesme hareketinde geçerli bir F ilerleme hızı yok.",
                        )
                    )
                }
                if ((!spindleRunning || spindleRpm <= 0) && noSpindleWarningCount < 3) {
                    noSpindleWarningCount++
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.WARNING,
                            "İş Mili Aktif Değil", "G0$motionCode kesme sırasında M03/M04 ve devir (S) açık görünmüyor.",
                        )
                    )
                }
            } else if (motionCode == 0) {
                if (nextZ < -0.5f && nextZ < curZ && rapidWarningCount < 3) {
                    rapidWarningCount++
                    diagnostics.add(
                        NcDiagnostic(
                            lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.WARNING,
                            "G00 ile Negatif Z İnişi", "Hızlı hareket (G00) ile Z=${"%.2f".format(nextZ)} seviyesine iniliyor. Çarpma riski!",
                        )
                    )
                }
            }

            if (nextZ < -120f) {
                diagnostics.add(
                    NcDiagnostic(
                        lineIdx, "Satır ${lineIdx + 1}", DiagnosticSeverity.WARNING,
                        "Aşırı Z Derinliği", "Z=${"%.1f".format(nextZ)} mm çok derin görünüyor; takım boyunu kontrol edin.",
                    )
                )
            }

            toolsSet.add(activeTool)

            if (motionCode == 0 || motionCode == 1) {
                val p0 = toWorldPos(curX, curY, curZ, machineType, latheDiameterMode)
                val p1 = toWorldPos(nextX, nextY, nextZ, machineType, latheDiameterMode)
                val len = dist3(p0, p1)
                if (len > 0.0001f) {
                    val kind = if (motionCode == 0) SegmentKind.RAPID else SegmentKind.LINEAR
                    cumulativeDist += len
                    if (kind == SegmentKind.RAPID) {
                        totalRapidLength += len
                        estimatedTimeSec += len / (5000f / 60f)
                    } else {
                        totalCutLength += len
                        estimatedTimeSec += len / (max(60f, feed) / 60f)
                    }
                    segments.add(
                        ToolpathSegment(
                            start = p0, end = p1, kind = kind,
                            toolNumber = activeTool, lineIndex = lineIdx,
                            feed = feed, spindleRpm = spindleRpm,
                            gCodeLabel = if (motionCode == 0) "G00" else "G01",
                            displayPosEnd = Vec3(nextX, nextY, nextZ),
                            cumulativeDist = cumulativeDist,
                        )
                    )
                }
            } else if (motionCode == 2 || motionCode == 3) {
                val cw = (motionCode == 2)
                val arcPts = tessellateArc(
                    curX = curX, curY = curY, curZ = curZ,
                    nextX = nextX, nextY = nextY, nextZ = nextZ,
                    paramI = paramI?.times(scale),
                    paramJ = paramJ?.times(scale),
                    paramK = paramK?.times(scale),
                    paramR = paramR?.times(scale),
                    cw = cw,
                    plane = plane,
                    machineType = machineType,
                    latheDiameterMode = latheDiameterMode,
                    lineIndex = lineIdx,
                    diagnostics = diagnostics,
                )
                val kind = if (cw) SegmentKind.ARC_CW else SegmentKind.ARC_CCW
                val label = if (cw) "G02" else "G03"
                for (i in 0 until arcPts.size - 1) {
                    val a = arcPts[i].first
                    val b = arcPts[i + 1].first
                    val dispB = arcPts[i + 1].second
                    val len = dist3(a, b)
                    if (len > 0.0001f) {
                        cumulativeDist += len
                        totalCutLength += len
                        estimatedTimeSec += len / (max(60f, feed) / 60f)
                        segments.add(
                            ToolpathSegment(
                                start = a, end = b, kind = kind,
                                toolNumber = activeTool, lineIndex = lineIdx,
                                feed = feed, spindleRpm = spindleRpm, gCodeLabel = label,
                                displayPosEnd = dispB,
                                cumulativeDist = cumulativeDist,
                            )
                        )
                    }
                }
            }

            curX = nextX
            curY = nextY
            curZ = nextZ
        }

        if (!programEnded && segments.isNotEmpty()) {
            diagnostics.add(
                NcDiagnostic(
                    lineIndex = rawLines.lastIndex.coerceAtLeast(0),
                    lineLabel = "Program Sonu",
                    severity = DiagnosticSeverity.INFO,
                    title = "Program Sonu Kodu Eksik",
                    detail = "Program sonunda M30 veya M02 komutu bulunamadı.",
                )
            )
        }

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (s in segments) {
            for (p in arrayOf(s.start, s.end)) {
                if (p.x < minX) minX = p.x
                if (p.y < minY) minY = p.y
                if (p.z < minZ) minZ = p.z
                if (p.x > maxX) maxX = p.x
                if (p.y > maxY) maxY = p.y
                if (p.z > maxZ) maxZ = p.z
            }
        }
        if (segments.isEmpty()) {
            minX = -20f; minY = -20f; minZ = -10f
            maxX = 20f; maxY = 20f; maxZ = 20f
        }

        return ParsedProgram(
            segments = segments,
            holes = holes,
            diagnostics = diagnostics,
            boundsMin = Vec3(minX, minY, minZ),
            boundsMax = Vec3(maxX, maxY, maxZ),
            toolsUsed = toolsSet.toList().sorted(),
            totalCutLength = totalCutLength,
            totalRapidLength = totalRapidLength,
            estimatedTimeSec = estimatedTimeSec,
            lineCount = rawLines.size,
        )
    }

    private fun toWorldPos(
        x: Float,
        y: Float,
        z: Float,
        machineType: MachineType,
        latheDiameterMode: Boolean,
    ): Vec3 {
        return if (machineType == MachineType.LATHE_2AXIS) {
            // Lathe: X is radial/diametral, Z is spindle axis. Render X on horizontal+up or standard XZ plane
            val radiusX = if (latheDiameterMode) x * 0.5f else x
            Vec3(radiusX, 0f, z)
        } else {
            Vec3(x, y, z)
        }
    }

    private fun tessellateArc(
        curX: Float, curY: Float, curZ: Float,
        nextX: Float, nextY: Float, nextZ: Float,
        paramI: Float?, paramJ: Float?, paramK: Float?, paramR: Float?,
        cw: Boolean,
        plane: Plane,
        machineType: MachineType,
        latheDiameterMode: Boolean,
        lineIndex: Int,
        diagnostics: MutableList<NcDiagnostic>,
    ): List<Pair<Vec3, Vec3>> {
        val sx: Float; val sy: Float; val sz: Float
        val ex: Float; val ey: Float; val ez: Float
        val offA: Float?; val offB: Float?

        // In Lathe Diameter mode, X is diameter while I is usually radius incremental (Fanuc default)
        val xScale = if (machineType == MachineType.LATHE_2AXIS && latheDiameterMode) 0.5f else 1f

        when (plane) {
            Plane.G17_XY -> {
                sx = curX * xScale; sy = curY; sz = curZ
                ex = nextX * xScale; ey = nextY; ez = nextZ
                offA = paramI; offB = paramJ
            }
            Plane.G18_XZ -> {
                // In G18 (XZ), CW looking from +Y is Z->X (so +X is vertical-like axis, +Z is horizontal axis)
                sx = curZ; sy = curX * xScale; sz = curY
                ex = nextZ; ey = nextX * xScale; ez = nextY
                offA = paramK; offB = paramI
            }
            Plane.G19_YZ -> {
                sx = curY; sy = curZ; sz = curX * xScale
                ex = nextY; ey = nextZ; ez = nextX * xScale
                offA = paramJ; offB = paramK
            }
        }

        val cx: Float
        val cy: Float
        val radius: Float

        if (offA != null || offB != null) {
            val iVal = offA ?: 0f
            val jVal = offB ?: 0f
            cx = sx + iVal
            cy = sy + jVal
            radius = hypot(sx - cx, sy - cy)
            val endR = hypot(ex - cx, ey - cy)
            if (radius < 0.001f || abs(radius - endR) > 0.35f) {
                diagnostics.add(
                    NcDiagnostic(
                        lineIndex, "Satır ${lineIndex + 1}", DiagnosticSeverity.ERROR,
                        "Yay Merkez (I/J/K) Uyuşmazlığı",
                        "Başlangıç yarıçapı (${"%.2f".format(radius)}) ile bitiş yarıçapı (${"%.2f".format(endR)}) uyuşmuyor.",
                    )
                )
            }
        } else if (paramR != null) {
            val rAbs = abs(paramR)
            val dx = ex - sx
            val dy = ey - sy
            val chord = hypot(dx, dy)
            if (chord < 0.0001f || rAbs * 2f + 0.01f < chord) {
                diagnostics.add(
                    NcDiagnostic(
                        lineIndex, "Satır ${lineIndex + 1}", DiagnosticSeverity.ERROR,
                        "Geçersiz Yay Yarıçapı (R)",
                        "R=${"%.2f".format(paramR)} değeri iki nokta arasındaki mesafe için çok küçük.",
                    )
                )
                return listOf(
                    toWorldPos(curX, curY, curZ, machineType, latheDiameterMode) to Vec3(curX, curY, curZ),
                    toWorldPos(nextX, nextY, nextZ, machineType, latheDiameterMode) to Vec3(nextX, nextY, nextZ),
                )
            }
            val mx = (sx + ex) * 0.5f
            val my = (sy + ey) * 0.5f
            val h = sqrt(max(0f, rAbs * rAbs - (chord * 0.5f) * (chord * 0.5f)))
            val nx = -dy / chord
            val ny = dx / chord
            // Choose center side based on CW/CCW and sign of R
            val sign = if ((cw && paramR > 0f) || (!cw && paramR < 0f)) -1f else 1f
            cx = mx + nx * h * sign
            cy = my + ny * h * sign
            radius = rAbs
        } else {
            diagnostics.add(
                NcDiagnostic(
                    lineIndex, "Satır ${lineIndex + 1}", DiagnosticSeverity.ERROR,
                    "Eksik Yay Parametresi",
                    "G02/G03 komutu için I/J/K veya R parametresi tanımlanmamış.",
                )
            )
            return listOf(
                toWorldPos(curX, curY, curZ, machineType, latheDiameterMode) to Vec3(curX, curY, curZ),
                toWorldPos(nextX, nextY, nextZ, machineType, latheDiameterMode) to Vec3(nextX, nextY, nextZ),
            )
        }

        val startAngle = atan2(sy - cy, sx - cx)
        val endAngle = atan2(ey - cy, ex - cx)
        var sweep = endAngle - startAngle

        val isFullCircle = hypot(ex - sx, ey - sy) < 0.001f && (offA != null || offB != null)
        if (isFullCircle) {
            sweep = if (cw) (-2f * PI.toFloat()) else (2f * PI.toFloat())
        } else if (cw) {
            while (sweep >= 0f) sweep -= 2f * PI.toFloat()
        } else {
            while (sweep <= 0f) sweep += 2f * PI.toFloat()
        }

        val steps = ceil(abs(sweep) / (PI.toFloat() / 18f)).toInt().coerceIn(8, 48)
        val result = ArrayList<Pair<Vec3, Vec3>>(steps + 1)

        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val ang = startAngle + sweep * t
            val px = cx + cos(ang) * radius
            val py = cy + sin(ang) * radius
            val pz = sz + (ez - sz) * t

            val worldVec: Vec3
            val dispVec: Vec3
            when (plane) {
                Plane.G17_XY -> {
                    worldVec = Vec3(px, py, pz)
                    dispVec = Vec3(px / xScale, py, pz)
                }
                Plane.G18_XZ -> {
                    // sx=Z, sy=X*xScale, sz=Y
                    worldVec = Vec3(py, if (machineType == MachineType.LATHE_2AXIS) 0f else pz, px)
                    dispVec = Vec3(py / xScale, pz, px)
                }
                Plane.G19_YZ -> {
                    worldVec = Vec3(pz, px, py)
                    dispVec = Vec3(pz / xScale, px, py)
                }
            }
            result.add(worldVec to dispVec)
        }
        return result
    }

    private fun dist3(a: Vec3, b: Vec3): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val dz = b.z - a.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}
