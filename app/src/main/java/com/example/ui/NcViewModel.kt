package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.NcProgramEntity
import com.example.data.NcRepository
import com.example.nc.ControllerDialect
import com.example.nc.MachineType
import com.example.nc.NcParser
import com.example.nc.NcTransformTools
import com.example.nc.ParsedProgram
import com.example.nc.SamplePrograms
import com.example.nc.SegmentKind
import com.example.nc.ToolpathSegment
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class NcWorkspaceState(
    val programId: Long = 0L,
    val programName: String = SamplePrograms.templates.first().name,
    val code: String = SamplePrograms.templates.first().code,
    val machineType: MachineType = SamplePrograms.templates.first().machineType,
    val dialect: ControllerDialect = SamplePrograms.templates.first().dialect,
    val latheDiameterMode: Boolean = SamplePrograms.templates.first().latheDiameterMode,
    val parsedProgram: ParsedProgram = NcParser.parse(
        code = SamplePrograms.templates.first().code,
        machineType = SamplePrograms.templates.first().machineType,
        dialect = SamplePrograms.templates.first().dialect,
        latheDiameterMode = SamplePrograms.templates.first().latheDiameterMode,
    ),
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
    val simSegmentIndex: Int = 0,
    val simSegmentFraction: Float = 1f,
    val simScrollTick: Long = 0L,
    val showRapid: Boolean = true,
    val showGhost: Boolean = true,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val savedPrograms: List<NcProgramEntity> = emptyList(),
    val uiSettings: UiAppearanceSettings = UiAppearanceSettings(),
    val statusBanner: String? = null,
) {
    val activeLineIndex: Int
        get() {
            val seg = parsedProgram.segments.getOrNull(
                simSegmentIndex.coerceIn(0, (parsedProgram.segments.size - 1).coerceAtLeast(0))
            )
            return seg?.lineIndex ?: 0
        }

    val overallProgress: Float
        get() {
            val total = parsedProgram.segments.size
            if (total <= 0) return 0f
            return ((simSegmentIndex + simSegmentFraction) / total.toFloat()).coerceIn(0f, 1f)
        }
}

class NcViewModel(
    private val repository: NcRepository,
    private val uiPrefsStore: UiPreferencesStore? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        NcWorkspaceState(
            uiSettings = uiPrefsStore?.load() ?: UiAppearanceSettings(),
        )
    )
    val state: StateFlow<NcWorkspaceState> = _state.asStateFlow()

    private var playJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedSamplesIfEmpty()
            repository.observePrograms().collect { list ->
                _state.update { current ->
                    val matchedId = if (current.programId == 0L) {
                        list.firstOrNull { it.name == current.programName }?.id ?: 0L
                    } else {
                        current.programId
                    }
                    current.copy(savedPrograms = list, programId = matchedId)
                }
            }
        }
        val segCount = _state.value.parsedProgram.segments.size
        if (segCount > 0) {
            _state.update { it.copy(simSegmentIndex = segCount - 1, simSegmentFraction = 1f) }
        }
    }

    // --- UI Appearance Settings ---
    private fun updateUiSettings(transform: (UiAppearanceSettings) -> UiAppearanceSettings) {
        _state.update { cur ->
            val updated = transform(cur.uiSettings)
            uiPrefsStore?.save(updated)
            cur.copy(uiSettings = updated)
        }
    }

    fun setColorTheme(theme: CncColorTheme) = updateUiSettings { it.copy(colorTheme = theme) }
    fun setEditorFontSize(sp: Int) = updateUiSettings { it.copy(editorFontSizeSp = sp) }
    fun setShowLineNumbers(show: Boolean) = updateUiSettings { it.copy(showLineNumbers = show) }
    fun setAutoScrollActiveLine(auto: Boolean) = updateUiSettings { it.copy(autoScrollActiveLine = auto) }
    fun setHighlightActiveLine(highlight: Boolean) = updateUiSettings { it.copy(highlightActiveLine = highlight) }
    fun setToolpathStrokeScale(scale: Float) = updateUiSettings { it.copy(toolpathStrokeScale = scale) }
    fun setShowGridAndStock(show: Boolean) = updateUiSettings { it.copy(showGridAndStock = show) }
    fun setShowAxes(show: Boolean) = updateUiSettings { it.copy(showAxes = show) }
    fun setColorByToolNumber(byTool: Boolean) = updateUiSettings { it.copy(colorByToolNumber = byTool) }

    fun resetUiSettings() {
        val defaults = UiAppearanceSettings()
        uiPrefsStore?.save(defaults)
        _state.update { it.copy(uiSettings = defaults, statusBanner = "Arayüz ayarları sıfırlandı") }
    }

    fun updateCode(newCode: String, pushUndo: Boolean = true) {
        val prev = _state.value
        if (newCode == prev.code) return
        val newUndo = if (pushUndo) {
            (prev.undoStack + prev.code).takeLast(50)
        } else {
            prev.undoStack
        }
        val parsed = NcParser.parse(newCode, prev.machineType, prev.dialect, prev.latheDiameterMode)
        val clampedIdx = if (parsed.segments.isEmpty()) 0 else prev.simSegmentIndex.coerceIn(0, parsed.segments.lastIndex)
        _state.update {
            it.copy(
                code = newCode,
                parsedProgram = parsed,
                undoStack = newUndo,
                redoStack = if (pushUndo) emptyList() else it.redoStack,
                simSegmentIndex = clampedIdx,
            )
        }
    }

    fun undo() {
        val prev = _state.value
        val last = prev.undoStack.lastOrNull() ?: return
        val parsed = NcParser.parse(last, prev.machineType, prev.dialect, prev.latheDiameterMode)
        val clampedIdx = if (parsed.segments.isEmpty()) 0 else prev.simSegmentIndex.coerceIn(0, parsed.segments.lastIndex)
        _state.update {
            it.copy(
                code = last,
                parsedProgram = parsed,
                undoStack = prev.undoStack.dropLast(1),
                redoStack = (prev.redoStack + prev.code).takeLast(50),
                simSegmentIndex = clampedIdx,
                statusBanner = "Geri alındı",
            )
        }
    }

    fun redo() {
        val prev = _state.value
        val next = prev.redoStack.lastOrNull() ?: return
        val parsed = NcParser.parse(next, prev.machineType, prev.dialect, prev.latheDiameterMode)
        val clampedIdx = if (parsed.segments.isEmpty()) 0 else prev.simSegmentIndex.coerceIn(0, parsed.segments.lastIndex)
        _state.update {
            it.copy(
                code = next,
                parsedProgram = parsed,
                undoStack = (prev.undoStack + prev.code).takeLast(50),
                redoStack = prev.redoStack.dropLast(1),
                simSegmentIndex = clampedIdx,
                statusBanner = "İleri alındı",
            )
        }
    }

    fun clearBanner() {
        _state.update { it.copy(statusBanner = null) }
    }

    fun setMachineType(machineType: MachineType) {
        val prev = _state.value
        val parsed = NcParser.parse(prev.code, machineType, prev.dialect, prev.latheDiameterMode)
        val lastIdx = (parsed.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                machineType = machineType,
                parsedProgram = parsed,
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                isPlaying = false,
            )
        }
        playJob?.cancel()
    }

    fun setDialect(dialect: ControllerDialect) {
        val prev = _state.value
        val parsed = NcParser.parse(prev.code, prev.machineType, dialect, prev.latheDiameterMode)
        val lastIdx = (parsed.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                dialect = dialect,
                parsedProgram = parsed,
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                isPlaying = false,
            )
        }
        playJob?.cancel()
    }

    fun setLatheDiameterMode(diameterMode: Boolean) {
        val prev = _state.value
        val parsed = NcParser.parse(prev.code, prev.machineType, prev.dialect, diameterMode)
        _state.update {
            it.copy(
                latheDiameterMode = diameterMode,
                parsedProgram = parsed,
            )
        }
    }

    fun toggleRapid() {
        _state.update { it.copy(showRapid = !it.showRapid) }
    }

    fun toggleGhost() {
        _state.update { it.copy(showGhost = !it.showGhost) }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.5f, 1f, 2f, 4f, 8f)
        val current = _state.value.playbackSpeed
        val idx = speeds.indexOfFirst { it == current }
        val next = speeds[(idx + 1) % speeds.size]
        _state.update { it.copy(playbackSpeed = next) }
    }

    fun togglePlay() {
        if (_state.value.isPlaying) {
            pauseSimulation()
        } else {
            startPlayback()
        }
    }

    fun pauseSimulation() {
        playJob?.cancel()
        playJob = null
        _state.update { it.copy(isPlaying = false) }
    }

    fun resetSimulation() {
        pauseSimulation()
        _state.update {
            it.copy(
                simSegmentIndex = 0,
                simSegmentFraction = 0f,
                simScrollTick = it.simScrollTick + 1,
            )
        }
    }

    fun showAllToolpath() {
        pauseSimulation()
        val lastIdx = (_state.value.parsedProgram.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                simScrollTick = it.simScrollTick + 1,
            )
        }
    }

    private fun startPlayback() {
        val segs = _state.value.parsedProgram.segments
        if (segs.isEmpty()) return

        if (_state.value.simSegmentIndex >= segs.lastIndex && _state.value.simSegmentFraction >= 0.99f) {
            _state.update {
                it.copy(
                    simSegmentIndex = 0,
                    simSegmentFraction = 0f,
                    simScrollTick = it.simScrollTick + 1,
                )
            }
        }

        _state.update { it.copy(isPlaying = true) }
        playJob?.cancel()
        playJob = viewModelScope.launch {
            val tickMs = 20L
            while (isActive) {
                delay(tickMs)
                val cur = _state.value
                if (!cur.isPlaying) break
                val list = cur.parsedProgram.segments
                if (list.isEmpty()) {
                    _state.update { it.copy(isPlaying = false) }
                    break
                }

                var idx = cur.simSegmentIndex.coerceIn(0, list.lastIndex)
                val prevLine = list[idx].lineIndex
                var frac = cur.simSegmentFraction
                val seg = list[idx]
                val segLen = segmentLength(seg).coerceAtLeast(0.5f)
                val unitsPerSec = when (seg.kind) {
                    SegmentKind.RAPID -> 90f
                    else -> 36f
                } * cur.playbackSpeed
                val dFrac = ((unitsPerSec * (tickMs / 1000f)) / segLen).coerceIn(0.03f, 0.85f)
                frac += dFrac

                while (frac >= 1f) {
                    if (idx < list.lastIndex) {
                        idx++
                        frac -= 1f
                        if (frac > 1f) frac = 0.2f
                    } else {
                        _state.update {
                            it.copy(
                                simSegmentIndex = idx,
                                simSegmentFraction = 1f,
                                isPlaying = false,
                                simScrollTick = it.simScrollTick + 1,
                            )
                        }
                        return@launch
                    }
                }

                val nextLine = list[idx].lineIndex
                _state.update {
                    it.copy(
                        simSegmentIndex = idx,
                        simSegmentFraction = frac.coerceIn(0f, 1f),
                        simScrollTick = if (nextLine != prevLine) it.simScrollTick + 1 else it.simScrollTick,
                    )
                }
            }
        }
    }

    fun stepForwardLine() {
        pauseSimulation()
        val segs = _state.value.parsedProgram.segments
        if (segs.isEmpty()) return
        val curIdx = _state.value.simSegmentIndex.coerceIn(0, segs.lastIndex)
        if (_state.value.simSegmentFraction < 0.99f) {
            val curLine = segs[curIdx].lineIndex
            val lastSegOfLine = segs.indexOfLast { it.lineIndex == curLine }.coerceAtLeast(curIdx)
            _state.update {
                it.copy(
                    simSegmentIndex = lastSegOfLine,
                    simSegmentFraction = 1f,
                    simScrollTick = it.simScrollTick + 1,
                )
            }
            return
        }
        val curLine = segs[curIdx].lineIndex
        val nextSegIdx = segs.indexOfFirst { it.lineIndex > curLine }
        if (nextSegIdx >= 0) {
            val targetLine = segs[nextSegIdx].lineIndex
            val lastOfTarget = segs.indexOfLast { it.lineIndex == targetLine }.coerceAtLeast(nextSegIdx)
            _state.update {
                it.copy(
                    simSegmentIndex = lastOfTarget,
                    simSegmentFraction = 1f,
                    simScrollTick = it.simScrollTick + 1,
                )
            }
        }
    }

    fun stepBackwardLine() {
        pauseSimulation()
        val segs = _state.value.parsedProgram.segments
        if (segs.isEmpty()) return
        val curIdx = _state.value.simSegmentIndex.coerceIn(0, segs.lastIndex)
        val curLine = segs[curIdx].lineIndex
        val prevIdx = segs.indexOfLast { it.lineIndex < curLine }
        if (prevIdx >= 0) {
            _state.update {
                it.copy(
                    simSegmentIndex = prevIdx,
                    simSegmentFraction = 1f,
                    simScrollTick = it.simScrollTick + 1,
                )
            }
        } else {
            _state.update {
                it.copy(
                    simSegmentIndex = 0,
                    simSegmentFraction = 0f,
                    simScrollTick = it.simScrollTick + 1,
                )
            }
        }
    }

    fun scrubToFraction(fraction: Float) {
        pauseSimulation()
        val segs = _state.value.parsedProgram.segments
        if (segs.isEmpty()) return
        val clamped = fraction.coerceIn(0f, 1f)
        val pos = clamped * segs.lastIndex
        val idx = pos.toInt().coerceIn(0, segs.lastIndex)
        val segFrac = if (idx == segs.lastIndex && clamped >= 0.995f) 1f else (pos - idx).coerceIn(0f, 1f)
        _state.update {
            it.copy(
                simSegmentIndex = idx,
                simSegmentFraction = segFrac,
                simScrollTick = it.simScrollTick + 1,
            )
        }
    }

    fun jumpToLine(lineIndex: Int) {
        pauseSimulation()
        val segs = _state.value.parsedProgram.segments
        if (segs.isEmpty()) return
        val exactEnd = segs.indexOfLast { it.lineIndex == lineIndex }
        val fallback = segs.indexOfLast { it.lineIndex <= lineIndex }
        val target = when {
            exactEnd >= 0 -> exactEnd
            fallback >= 0 -> fallback
            else -> 0
        }
        _state.update {
            it.copy(
                simSegmentIndex = target,
                simSegmentFraction = 1f,
                simScrollTick = it.simScrollTick + 1,
            )
        }
    }

    // --- Quick NC Manipulation Commands ---
    fun applyRenumber(start: Int = 10, step: Int = 10) {
        updateCode(NcTransformTools.renumberLines(_state.value.code, start, step))
        _state.update { it.copy(statusBanner = "Satırlar N$start (+$step) olarak numaralandı") }
    }

    fun applyStripLineNumbers() {
        updateCode(NcTransformTools.stripLineNumbers(_state.value.code))
        _state.update { it.copy(statusBanner = "N satır numaraları kaldırıldı") }
    }

    fun applyFormatSpaces() {
        updateCode(NcTransformTools.formatSpaces(_state.value.code))
        _state.update { it.copy(statusBanner = "NC kod biçimi düzenlendi") }
    }

    fun applyScaleFeed(factor: Float) {
        updateCode(NcTransformTools.scaleWord(_state.value.code, 'F', factor))
        val pct = ((factor - 1f) * 100).toInt()
        val sign = if (pct >= 0) "+$pct%" else "$pct%"
        _state.update { it.copy(statusBanner = "İlerleme (F) $sign ölçeklendi") }
    }

    fun applyScaleSpindle(factor: Float) {
        updateCode(NcTransformTools.scaleWord(_state.value.code, 'S', factor))
        val pct = ((factor - 1f) * 100).toInt()
        val sign = if (pct >= 0) "+$pct%" else "$pct%"
        _state.update { it.copy(statusBanner = "Devir (S) $sign ölçeklendi") }
    }

    fun applyShiftAxis(axis: Char, delta: Float) {
        updateCode(NcTransformTools.shiftAxis(_state.value.code, axis, delta))
        _state.update { it.copy(statusBanner = "$axis ekseni ${delta}mm kaydırıldı") }
    }

    fun applyMirrorAxis(axis: Char) {
        updateCode(NcTransformTools.mirrorAxis(_state.value.code, axis))
        _state.update { it.copy(statusBanner = "$axis ekseninde aynalandı (G02/G03 güncellendi)") }
    }

    fun applyStripComments() {
        updateCode(NcTransformTools.stripComments(_state.value.code))
        _state.update { it.copy(statusBanner = "Açıklama satırları temizlendi") }
    }

    fun applyReplaceAll(find: String, replace: String, caseSensitive: Boolean): Int {
        val (updated, count) = NcTransformTools.replaceAll(_state.value.code, find, replace, caseSensitive)
        if (count > 0) {
            updateCode(updated)
            _state.update { it.copy(statusBanner = "$count eşleşme değiştirildi") }
        } else {
            _state.update { it.copy(statusBanner = "Eşleşme bulunamadı") }
        }
        return count
    }

    // --- Saved Programs & File Import/Export ---
    fun loadProgram(entity: NcProgramEntity) {
        pauseSimulation()
        val machine = MachineType.entries.firstOrNull { it.name == entity.machineType } ?: MachineType.MILL_3AXIS
        val dialect = ControllerDialect.entries.firstOrNull { it.name == entity.dialect } ?: ControllerDialect.FANUC_ISO
        val parsed = NcParser.parse(entity.code, machine, dialect, entity.latheDiameterMode)
        val lastIdx = (parsed.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                programId = entity.id,
                programName = entity.name,
                code = entity.code,
                machineType = machine,
                dialect = dialect,
                latheDiameterMode = entity.latheDiameterMode,
                parsedProgram = parsed,
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                simScrollTick = it.simScrollTick + 1,
                undoStack = emptyList(),
                redoStack = emptyList(),
                statusBanner = "${entity.name} yüklendi",
            )
        }
    }

    fun createNewProgram() {
        pauseSimulation()
        val cur = _state.value
        val template = if (cur.machineType == MachineType.LATHE_2AXIS) {
            "%\nO0001 (YENI TORNA PROGRAMI)\nG21 G18 G90 G99\nT0101\nG97 S1200 M03\nG00 X40.0 Z5.0\nG01 Z0.0 F0.2\nG01 X20.0\nG01 Z-30.0\nG00 X60.0 Z50.0\nM30\n%"
        } else {
            "%\nO0001 (YENI FREZE PROGRAMI)\nG21 G17 G90 G40 G80\nT01 M06\nS3000 M03\nG00 X0 Y0 Z20.0\nG00 X10.0 Y10.0 Z5.0\nG01 Z-3.0 F200\nG01 X50.0 Y10.0 F500\nG01 X50.0 Y50.0\nG00 Z25.0\nM05\nM30\n%"
        }
        val parsed = NcParser.parse(template, cur.machineType, cur.dialect, cur.latheDiameterMode)
        val lastIdx = (parsed.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                programId = 0L,
                programName = "Yeni_Program.nc",
                code = template,
                parsedProgram = parsed,
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                simScrollTick = it.simScrollTick + 1,
                undoStack = emptyList(),
                redoStack = emptyList(),
                statusBanner = "Yeni program oluşturuldu",
            )
        }
    }

    fun saveCurrentProgram(name: String) {
        val cur = _state.value
        viewModelScope.launch {
            val savedId = repository.saveProgram(
                id = cur.programId,
                name = name,
                code = cur.code,
                machineType = cur.machineType,
                dialect = cur.dialect,
                latheDiameterMode = cur.latheDiameterMode,
            )
            _state.update {
                it.copy(
                    programId = savedId,
                    programName = name.trim().ifEmpty { "Adsız Program.nc" },
                    statusBanner = "Program kaydedildi",
                )
            }
        }
    }

    fun deleteProgram(id: Long) {
        viewModelScope.launch {
            repository.deleteProgram(id)
            _state.update { cur ->
                cur.copy(
                    programId = if (cur.programId == id) 0L else cur.programId,
                    statusBanner = "Program silindi",
                )
            }
        }
    }

    fun importNcText(fileName: String, content: String) {
        pauseSimulation()
        val cur = _state.value
        val normalized = content.replace("\r\n", "\n").replace('\r', '\n')
        val guessedMachine = if (normalized.contains("G18") || normalized.contains(Regex("T\\d{4}"))) {
            MachineType.LATHE_2AXIS
        } else {
            cur.machineType
        }
        val guessedDialect = when {
            normalized.contains("CYCLE8", ignoreCase = true) || normalized.contains(";") -> ControllerDialect.SIEMENS_SINUMERIK
            normalized.contains("G05.1", ignoreCase = true) -> ControllerDialect.FANUC_ROBODRILL
            normalized.contains(Regex("\\bE\\d+\\b")) -> ControllerDialect.FADAL_CNC88
            else -> cur.dialect
        }
        val parsed = NcParser.parse(normalized, guessedMachine, guessedDialect, cur.latheDiameterMode)
        val lastIdx = (parsed.segments.size - 1).coerceAtLeast(0)
        _state.update {
            it.copy(
                programId = 0L,
                programName = fileName,
                code = normalized,
                machineType = guessedMachine,
                dialect = guessedDialect,
                parsedProgram = parsed,
                simSegmentIndex = lastIdx,
                simSegmentFraction = 1f,
                simScrollTick = it.simScrollTick + 1,
                undoStack = emptyList(),
                redoStack = emptyList(),
                statusBanner = "$fileName içe aktarıldı",
            )
        }
    }

    private fun segmentLength(s: ToolpathSegment): Float {
        val dx = s.end.x - s.start.x
        val dy = s.end.y - s.start.y
        val dz = s.end.z - s.start.z
        return hypot(hypot(dx, dy), dz)
    }

    class Factory(
        private val repository: NcRepository,
        private val uiPrefsStore: UiPreferencesStore? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NcViewModel(repository, uiPrefsStore) as T
        }
    }
}
