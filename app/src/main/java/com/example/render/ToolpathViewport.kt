package com.example.render

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.nc.MachineType
import com.example.nc.ParsedProgram
import com.example.nc.SegmentKind
import com.example.nc.ToolpathSegment
import com.example.nc.Vec3
import com.example.ui.UiAppearanceSettings
import com.example.ui.theme.ArcCcwLime
import com.example.ui.theme.ArcCwTeal
import com.example.ui.theme.CadCyan
import com.example.ui.theme.DrillRose
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RapidAmber
import com.example.ui.theme.ToolColorPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val depth: Float,
)

private data class DrawableLine3D(
    val p1: ProjectedPoint,
    val p2: ProjectedPoint,
    val color: Color,
    val strokeWidth: Float,
    val dashed: Boolean,
    val avgDepth: Float,
)

@Composable
fun ToolpathViewport(
    parsedProgram: ParsedProgram,
    machineType: MachineType,
    simSegmentIndex: Int,
    simSegmentFraction: Float,
    isPlaying: Boolean,
    showRapid: Boolean,
    showGhost: Boolean,
    uiSettings: UiAppearanceSettings,
    onToggleRapid: () -> Unit,
    onToggleGhost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var yawDeg by remember { mutableFloatStateOf(38f) }
    var pitchDeg by remember { mutableFloatStateOf(32f) }
    var zoomFactor by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var toolSpinDeg by remember { mutableFloatStateOf(0f) }

    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(machineType, parsedProgram.boundsMin, parsedProgram.boundsMax) {
        yawDeg = if (machineType == MachineType.LATHE_2AXIS) 16f else 38f
        pitchDeg = if (machineType == MachineType.LATHE_2AXIS) 18f else 32f
        zoomFactor = 1f
        panOffset = Offset.Zero
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(25L)
            toolSpinDeg = (toolSpinDeg + 18f) % 360f
        }
    }

    val currentSeg = parsedProgram.segments.getOrNull(
        simSegmentIndex.coerceIn(0, (parsedProgram.segments.size - 1).coerceAtLeast(0))
    )

    val livePos = if (currentSeg != null) {
        Vec3(
            currentSeg.displayPosEnd.x,
            currentSeg.displayPosEnd.y,
            currentSeg.displayPosEnd.z,
        )
    } else Vec3(0f, 0f, 0f)

    val rapidDash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    val strokeScale = uiSettings.toolpathStrokeScale
    val accentColor = MaterialTheme.colorScheme.primary
    val viewportBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .clipToBounds()
            .background(viewportBg)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        zoomFactor = (zoomFactor * zoom).coerceIn(0.25f, 8f)
                        panOffset += pan
                    } else {
                        yawDeg = (yawDeg - pan.x * 0.35f) % 360f
                        pitchDeg = (pitchDeg + pan.y * 0.35f).coerceIn(-89f, 89f)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas

            val minGl = toWorld(parsedProgram.boundsMin, machineType)
            val maxGl = toWorld(parsedProgram.boundsMax, machineType)
            val loX = min(minGl.x, maxGl.x); val hiX = max(minGl.x, maxGl.x)
            val loY = min(minGl.y, maxGl.y); val hiY = max(minGl.y, maxGl.y)
            val loZ = min(minGl.z, maxGl.z); val hiZ = max(minGl.z, maxGl.z)

            val centerX = (loX + hiX) * 0.5f
            val centerY = (loY + hiY) * 0.5f
            val centerZ = (loZ + hiZ) * 0.5f

            val span = max(max(hiX - loX, hiY - loY), hiZ - loZ).coerceAtLeast(25f)
            val baseScale = (min(w, h) * 0.62f) / span
            val activeScale = baseScale * zoomFactor
            val camDist = span * 3.8f

            val yawRad = yawDeg * (PI / 180.0).toFloat()
            val pitchRad = pitchDeg * (PI / 180.0).toFloat()
            val cosY = cos(yawRad); val sinY = sin(yawRad)
            val cosP = cos(pitchRad); val sinP = sin(pitchRad)

            val cxScreen = w * 0.5f + panOffset.x
            val cyScreen = h * 0.52f + panOffset.y

            fun project(pt: Vec3): ProjectedPoint {
                val dx = pt.x - centerX
                val dy = pt.y - centerY
                val dz = pt.z - centerZ

                val rx = dx * cosY - dz * sinY
                val rz0 = dx * sinY + dz * cosY

                val ry = dy * cosP - rz0 * sinP
                val rz = dy * sinP + rz0 * cosP

                val denom = (camDist - rz).coerceAtLeast(camDist * 0.25f)
                val persp = camDist / denom
                val sx = cxScreen + rx * activeScale * persp
                val sy = cyScreen - ry * activeScale * persp
                return ProjectedPoint(sx, sy, rz)
            }

            // 1. Background Grid Floor & Stock Wireframe Box
            if (uiSettings.showGridAndStock) {
                val gridSpan = max(max(hiX - loX, hiZ - loZ), 60f)
                val halfGrid = ((gridSpan * 0.8f) / 10f).toInt().coerceIn(4, 24) * 10f
                val step = (halfGrid / 8f).coerceAtLeast(5f)
                val gCx = ((loX + hiX) * 0.5f / step).toInt() * step
                val gCz = ((loZ + hiZ) * 0.5f / step).toInt() * step
                val gridY = if (machineType == MachineType.LATHE_2AXIS) 0f else min(0f, loY)
                val gridColor = Color(0xFF1F2B3D)

                var gv = -halfGrid
                while (gv <= halfGrid + 0.01f) {
                    val a = project(Vec3(gCx + gv, gridY, gCz - halfGrid))
                    val b = project(Vec3(gCx + gv, gridY, gCz + halfGrid))
                    drawLine(gridColor, Offset(a.sx, a.sy), Offset(b.sx, b.sy), strokeWidth = 1.2f)

                    val c = project(Vec3(gCx - halfGrid, gridY, gCz + gv))
                    val d = project(Vec3(gCx + halfGrid, gridY, gCz + gv))
                    drawLine(gridColor, Offset(c.sx, c.sy), Offset(d.sx, d.sy), strokeWidth = 1.2f)
                    gv += step
                }

                val boxColor = Color(0xFF334B69).copy(alpha = 0.55f)
                val corners = listOf(
                    Vec3(loX, loY, loZ), Vec3(hiX, loY, loZ), Vec3(hiX, loY, hiZ), Vec3(loX, loY, hiZ),
                    Vec3(loX, hiY, loZ), Vec3(hiX, hiY, loZ), Vec3(hiX, hiY, hiZ), Vec3(loX, hiY, hiZ),
                ).map { project(it) }
                val boxEdges = listOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0,
                    4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7,
                )
                for ((i1, i2) in boxEdges) {
                    drawLine(
                        color = boxColor,
                        start = Offset(corners[i1].sx, corners[i1].sy),
                        end = Offset(corners[i2].sx, corners[i2].sy),
                        strokeWidth = 1.5f,
                    )
                }
            }

            // 2. Origin Triad Axes + Labels
            if (uiSettings.showAxes) {
                val axisLen = (span * 0.24f).coerceIn(10f, 36f)
                val originP = project(Vec3(0f, 0f, 0f))
                if (machineType == MachineType.LATHE_2AXIS) {
                    val zNegP = project(Vec3(-axisLen * 1.4f, 0f, 0f))
                    val zPosP = project(Vec3(axisLen * 1.4f, 0f, 0f))
                    val xPosP = project(Vec3(0f, axisLen, 0f))
                    drawLine(Color(0xFF38BDF8), Offset(zNegP.sx, zNegP.sy), Offset(zPosP.sx, zPosP.sy), strokeWidth = 2.6f)
                    drawLine(Color(0xFFF87171), Offset(originP.sx, originP.sy), Offset(xPosP.sx, xPosP.sy), strokeWidth = 2.8f)

                    drawText(
                        textMeasurer, "Z", Offset(zPosP.sx + 4f, zPosP.sy - 14f),
                        style = TextStyle(color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFont),
                    )
                    drawText(
                        textMeasurer, "X", Offset(xPosP.sx + 4f, xPosP.sy - 14f),
                        style = TextStyle(color = Color(0xFFF87171), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFont),
                    )
                } else {
                    val xPosP = project(Vec3(axisLen, 0f, 0f))
                    val yPosP = project(Vec3(0f, 0f, -axisLen))
                    val zPosP = project(Vec3(0f, axisLen, 0f))
                    drawLine(Color(0xFFF87171), Offset(originP.sx, originP.sy), Offset(xPosP.sx, xPosP.sy), strokeWidth = 2.8f)
                    drawLine(Color(0xFF4ADE80), Offset(originP.sx, originP.sy), Offset(yPosP.sx, yPosP.sy), strokeWidth = 2.8f)
                    drawLine(Color(0xFF38BDF8), Offset(originP.sx, originP.sy), Offset(zPosP.sx, zPosP.sy), strokeWidth = 2.8f)

                    drawText(
                        textMeasurer, "X", Offset(xPosP.sx + 4f, xPosP.sy - 10f),
                        style = TextStyle(color = Color(0xFFF87171), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFont),
                    )
                    drawText(
                        textMeasurer, "Y", Offset(yPosP.sx + 4f, yPosP.sy - 10f),
                        style = TextStyle(color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFont),
                    )
                    drawText(
                        textMeasurer, "Z", Offset(zPosP.sx + 4f, zPosP.sy - 14f),
                        style = TextStyle(color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFont),
                    )
                }
            }

            // 3. Drill Hole Target Circles & Bottom Crosshairs
            val holeSides = 12
            val holeRad = 1.6f
            for (hole in parsedProgram.holes) {
                val topCnc = Vec3(hole.x, hole.y, hole.zTop)
                val botCnc = Vec3(hole.x, hole.y, hole.zBottom)
                var prevP: ProjectedPoint? = null
                for (sIdx in 0..holeSides) {
                    val ang = (2.0 * PI * sIdx / holeSides).toFloat()
                    val ringWorld = if (machineType == MachineType.LATHE_2AXIS) {
                        toWorld(Vec3(topCnc.x + cos(ang) * holeRad, 0f, topCnc.z + sin(ang) * holeRad), machineType)
                    } else {
                        toWorld(Vec3(topCnc.x + cos(ang) * holeRad, topCnc.y + sin(ang) * holeRad, topCnc.z), machineType)
                    }
                    val p = project(ringWorld)
                    if (prevP != null) {
                        drawLine(DrillRose.copy(alpha = 0.85f), Offset(prevP.sx, prevP.sy), Offset(p.sx, p.sy), strokeWidth = 2.0f * strokeScale)
                    }
                    prevP = p
                }
                val botW = toWorld(botCnc, machineType)
                val b1 = project(Vec3(botW.x - holeRad, botW.y, botW.z))
                val b2 = project(Vec3(botW.x + holeRad, botW.y, botW.z))
                val b3 = project(Vec3(botW.x, botW.y, botW.z - holeRad))
                val b4 = project(Vec3(botW.x, botW.y, botW.z + holeRad))
                drawLine(DrillRose.copy(alpha = 0.85f), Offset(b1.sx, b1.sy), Offset(b2.sx, b2.sy), strokeWidth = 2.0f * strokeScale)
                drawLine(DrillRose.copy(alpha = 0.85f), Offset(b3.sx, b3.sy), Offset(b4.sx, b4.sy), strokeWidth = 2.0f * strokeScale)
            }

            // 4. Build & Depth-Sort Toolpath Segments
            val segs = parsedProgram.segments
            if (segs.isNotEmpty()) {
                val clampedIdx = simSegmentIndex.coerceIn(0, segs.lastIndex)
                val linesToDraw = ArrayList<DrawableLine3D>(segs.size)

                for (i in segs.indices) {
                    val seg = segs[i]
                    if (!showRapid && seg.kind == SegmentKind.RAPID) continue

                    val isFuture = i > clampedIdx
                    if (isFuture && !showGhost) continue

                    val aWorld = toWorld(seg.start, machineType)
                    val endWorld = if (i == clampedIdx) {
                        val ix = seg.start.x + (seg.end.x - seg.start.x) * simSegmentFraction
                        val iy = seg.start.y + (seg.end.y - seg.start.y) * simSegmentFraction
                        val iz = seg.start.z + (seg.end.z - seg.start.z) * simSegmentFraction
                        toWorld(Vec3(ix, iy, iz), machineType)
                    } else {
                        toWorld(seg.end, machineType)
                    }

                    if (i == clampedIdx && showGhost && simSegmentFraction < 0.99f) {
                        val fullEndWorld = toWorld(seg.end, machineType)
                        val gp1 = project(endWorld)
                        val gp2 = project(fullEndWorld)
                        linesToDraw.add(
                            DrawableLine3D(
                                p1 = gp1,
                                p2 = gp2,
                                color = segmentComposeColor(seg, uiSettings.colorByToolNumber).copy(alpha = 0.22f),
                                strokeWidth = 1.6f * strokeScale,
                                dashed = seg.kind == SegmentKind.RAPID,
                                avgDepth = (gp1.depth + gp2.depth) * 0.5f,
                            )
                        )
                    }

                    val p1 = project(aWorld)
                    val p2 = project(endWorld)
                    val baseCol = segmentComposeColor(seg, uiSettings.colorByToolNumber)
                    val color = if (isFuture) baseCol.copy(alpha = 0.20f) else baseCol
                    val width = when {
                        isFuture -> 1.5f
                        i == clampedIdx -> 5.2f
                        seg.kind == SegmentKind.RAPID -> 2.1f
                        else -> 3.4f
                    } * strokeScale
                    linesToDraw.add(
                        DrawableLine3D(
                            p1 = p1,
                            p2 = p2,
                            color = color,
                            strokeWidth = width,
                            dashed = seg.kind == SegmentKind.RAPID,
                            avgDepth = (p1.depth + p2.depth) * 0.5f,
                        )
                    )
                }

                linesToDraw.sortBy { it.avgDepth }
                for (item in linesToDraw) {
                    drawLine(
                        color = item.color,
                        start = Offset(item.p1.sx, item.p1.sy),
                        end = Offset(item.p2.sx, item.p2.sy),
                        strokeWidth = item.strokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = if (item.dashed) rapidDash else null,
                    )
                }

                // 5. Animated 3D Toolhead at Exact Tip Position
                val activeSeg = segs[clampedIdx]
                val tipCnc = Vec3(
                    activeSeg.start.x + (activeSeg.end.x - activeSeg.start.x) * simSegmentFraction,
                    activeSeg.start.y + (activeSeg.end.y - activeSeg.start.y) * simSegmentFraction,
                    activeSeg.start.z + (activeSeg.end.z - activeSeg.start.z) * simSegmentFraction,
                )
                val tipWorld = toWorld(tipCnc, machineType)
                val tipProj = project(tipWorld)

                drawCircle(
                    color = Color(0xFFFACC15).copy(alpha = 0.30f),
                    radius = 12f,
                    center = Offset(tipProj.sx, tipProj.sy),
                )

                val toolHeight = (span * 0.16f).coerceIn(5f, 22f)
                val toolRadius = toolHeight * 0.18f
                val spinRad = toolSpinDeg * (PI / 180.0).toFloat()

                if (machineType == MachineType.LATHE_2AXIS) {
                    val shankTop = project(Vec3(tipWorld.x + toolHeight * 0.35f, tipWorld.y + toolHeight, tipWorld.z))
                    val shankLeft = project(Vec3(tipWorld.x - toolRadius, tipWorld.y + toolHeight * 0.4f, tipWorld.z))
                    val shankRight = project(Vec3(tipWorld.x + toolRadius * 2.2f, tipWorld.y + toolHeight * 0.4f, tipWorld.z))
                    drawLine(Color(0xFFFACC15), Offset(tipProj.sx, tipProj.sy), Offset(shankLeft.sx, shankLeft.sy), strokeWidth = 3.2f)
                    drawLine(Color(0xFFFACC15), Offset(tipProj.sx, tipProj.sy), Offset(shankRight.sx, shankRight.sy), strokeWidth = 3.2f)
                    drawLine(Color(0xFF93C5FD), Offset(shankLeft.sx, shankLeft.sy), Offset(shankTop.sx, shankTop.sy), strokeWidth = 3.0f)
                    drawLine(Color(0xFF93C5FD), Offset(shankRight.sx, shankRight.sy), Offset(shankTop.sx, shankTop.sy), strokeWidth = 3.0f)
                } else {
                    val flutes = 6
                    val shoulderY = tipWorld.y + toolHeight * 0.25f
                    val topY = tipWorld.y + toolHeight
                    val ringBotPts = ArrayList<ProjectedPoint>(flutes)
                    val ringTopPts = ArrayList<ProjectedPoint>(flutes)
                    for (f in 0 until flutes) {
                        val a = spinRad + (2.0 * PI * f / flutes).toFloat()
                        ringBotPts.add(project(Vec3(tipWorld.x + cos(a) * toolRadius, shoulderY, tipWorld.z + sin(a) * toolRadius)))
                        ringTopPts.add(project(Vec3(tipWorld.x + cos(a) * toolRadius * 1.25f, topY, tipWorld.z + sin(a) * toolRadius * 1.25f)))
                    }
                    for (f in 0 until flutes) {
                        val next = (f + 1) % flutes
                        drawLine(Color(0xFFFACC15), Offset(tipProj.sx, tipProj.sy), Offset(ringBotPts[f].sx, ringBotPts[f].sy), strokeWidth = 2.4f)
                        drawLine(Color(0xFFE2E8F0), Offset(ringBotPts[f].sx, ringBotPts[f].sy), Offset(ringBotPts[next].sx, ringBotPts[next].sy), strokeWidth = 2.0f)
                        drawLine(Color(0xFF93C5FD), Offset(ringBotPts[f].sx, ringBotPts[f].sy), Offset(ringTopPts[f].sx, ringTopPts[f].sy), strokeWidth = 2.2f)
                        drawLine(Color(0xFFE2E8F0), Offset(ringTopPts[f].sx, ringTopPts[f].sy), Offset(ringTopPts[next].sx, ringTopPts[next].sy), strokeWidth = 2.0f)
                    }
                }
                drawCircle(
                    color = Color(0xFFFACC15),
                    radius = 4.2f,
                    center = Offset(tipProj.sx, tipProj.sy),
                )
            }
        }

        // Top-left Live Coordinate & Modal Readout Overlay (DRO)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                val coordsText = if (machineType == MachineType.LATHE_2AXIS) {
                    "X:${"%.2f".format(livePos.x)}  Z:${"%.2f".format(livePos.z)}"
                } else {
                    "X:${"%.2f".format(livePos.x)}  Y:${"%.2f".format(livePos.y)}  Z:${"%.2f".format(livePos.z)}"
                }
                Text(
                    text = coordsText,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                )
                val modalText = if (currentSeg != null) {
                    "${currentSeg.gCodeLabel} • T${currentSeg.toolNumber} • F${currentSeg.feed.toInt()} • S${currentSeg.spindleRpm}"
                } else {
                    "Hazır • ${parsedProgram.segments.size} segment"
                }
                Text(
                    text = modalText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Top-right Camera Presets & Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CameraChip(label = stringResource(R.string.view_iso), tag = "cam_iso") {
                    yawDeg = if (machineType == MachineType.LATHE_2AXIS) 16f else 38f
                    pitchDeg = if (machineType == MachineType.LATHE_2AXIS) 18f else 32f
                    zoomFactor = 1f
                    panOffset = Offset.Zero
                }
                CameraChip(label = stringResource(R.string.view_top), tag = "cam_top") {
                    yawDeg = 0f
                    pitchDeg = 89f
                    zoomFactor = 1f
                    panOffset = Offset.Zero
                }
                CameraChip(label = stringResource(R.string.view_front), tag = "cam_front") {
                    yawDeg = 0f
                    pitchDeg = 0f
                    zoomFactor = 1f
                    panOffset = Offset.Zero
                }
                CameraChip(label = stringResource(R.string.view_side), tag = "cam_side") {
                    yawDeg = 90f
                    pitchDeg = 0f
                    zoomFactor = 1f
                    panOffset = Offset.Zero
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = {
                        zoomFactor = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.testTag("cam_fit"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.CenterFocusStrong,
                            contentDescription = stringResource(R.string.sim_fit_view),
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = { zoomFactor = (zoomFactor * 1.25f).coerceIn(0.25f, 8f) },
                    modifier = Modifier.testTag("cam_zoom_in"),
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Yakınlaştır",
                        tint = accentColor,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = { zoomFactor = (zoomFactor / 1.25f).coerceIn(0.25f, 8f) },
                    modifier = Modifier.testTag("cam_zoom_out"),
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "Uzaklaştır",
                        tint = accentColor,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
            }
        }

        // Bottom Color Legend + Rapid/Ghost toggles
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendPill(color = RapidAmber, label = "G00 Boşta")
            if (uiSettings.colorByToolNumber) {
                for (t in parsedProgram.toolsUsed.take(4)) {
                    val c = ToolColorPalette[(t - 1).coerceAtLeast(0) % ToolColorPalette.size]
                    LegendPill(color = c, label = "T$t Kesim")
                }
            } else {
                LegendPill(color = CadCyan, label = "G01 Kesim")
            }
            LegendPill(color = ArcCwTeal, label = "G02")
            LegendPill(color = ArcCcwLime, label = "G03")
            if (parsedProgram.holes.isNotEmpty()) {
                LegendPill(color = DrillRose, label = "Delik (${parsedProgram.holes.size})")
            }

            FilterChip(
                selected = showRapid,
                onClick = onToggleRapid,
                label = { Text("G0", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(
                        if (showRapid) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RapidAmber.copy(alpha = 0.22f),
                    selectedLabelColor = RapidAmber,
                ),
                modifier = Modifier.testTag("toggle_rapid_chip"),
            )

            FilterChip(
                selected = showGhost,
                onClick = onToggleGhost,
                label = { Text("Önizleme", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.20f),
                    selectedLabelColor = accentColor,
                ),
                modifier = Modifier.testTag("toggle_ghost_chip"),
            )
        }
    }
}

private fun toWorld(cnc: Vec3, machine: MachineType): Vec3 {
    return if (machine == MachineType.LATHE_2AXIS) {
        Vec3(cnc.z, cnc.x, 0f)
    } else {
        Vec3(cnc.x, cnc.z, -cnc.y)
    }
}

private fun segmentComposeColor(s: ToolpathSegment, colorByToolNumber: Boolean): Color {
    return when (s.kind) {
        SegmentKind.RAPID -> RapidAmber
        SegmentKind.ARC_CW -> ArcCwTeal
        SegmentKind.ARC_CCW -> ArcCcwLime
        SegmentKind.DRILL -> DrillRose
        SegmentKind.LINEAR -> if (colorByToolNumber) {
            ToolColorPalette[(s.toolNumber - 1).coerceAtLeast(0) % ToolColorPalette.size]
        } else {
            CadCyan
        }
    }
}

@Composable
private fun CameraChip(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LegendPill(color: Color, label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
