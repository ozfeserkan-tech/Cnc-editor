package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.nc.DiagnosticSeverity
import com.example.nc.NcDiagnostic
import com.example.render.ToolpathViewport
import com.example.ui.NcViewModel
import com.example.ui.NcWorkspaceState
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.components.FindReplaceDialog
import com.example.ui.components.MachineSettingsSheet
import com.example.ui.components.NcCodeEditorPanel
import com.example.ui.components.ProgramsSheet
import com.example.ui.components.ShiftAxisDialog
import com.example.ui.theme.CadEmerald
import com.example.ui.theme.CadError
import com.example.ui.theme.CadWarning

private enum class WorkspaceTab {
    SPLIT,
    SIM_3D,
    EDITOR,
    DIAGNOSTICS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CncMainScreen(
    state: NcWorkspaceState,
    viewModel: NcViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(WorkspaceTab.SPLIT) }
    var wideLeftTab by remember { mutableStateOf(0) } // 0 = Editor, 1 = Diagnostics
    var showFindDialog by remember { mutableStateOf(false) }
    var showShiftDialog by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showMachineSheet by remember { mutableStateOf(false) }
    var showProgramsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                var fileName = "Program.nc"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(idx) ?: fileName
                    }
                }
                viewModel.importNcText(fileName, content)
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(state.code)
                }
            }
        }
    }

    if (activeTab != WorkspaceTab.SPLIT) {
        BackHandler { activeTab = WorkspaceTab.SPLIT }
    }

    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CncTopBar(
                state = state,
                onOpenMachineSettings = { showMachineSheet = true },
                onOpenAppearanceSettings = { showAppearanceSheet = true },
                onOpenPrograms = { showProgramsSheet = true },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWide = maxWidth >= 760.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(0.47f)
                            .fillMaxHeight(),
                    ) {
                        PrimaryTabRow(
                            selectedTabIndex = wideLeftTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = accent,
                        ) {
                            Tab(
                                selected = wideLeftTab == 0,
                                onClick = { wideLeftTab = 0 },
                                text = { Text(stringResource(R.string.tab_editor)) },
                                modifier = Modifier.testTag("wide_tab_editor"),
                            )
                            Tab(
                                selected = wideLeftTab == 1,
                                onClick = { wideLeftTab = 1 },
                                text = { DiagnosticsTabLabel(state.parsedProgram.diagnostics) },
                                modifier = Modifier.testTag("wide_tab_issues"),
                            )
                        }

                        if (wideLeftTab == 0) {
                            NcCodeEditorPanel(
                                code = state.code,
                                activeLineIndex = state.activeLineIndex,
                                simScrollTick = state.simScrollTick,
                                diagnostics = state.parsedProgram.diagnostics,
                                uiSettings = state.uiSettings,
                                canUndo = state.undoStack.isNotEmpty(),
                                canRedo = state.redoStack.isNotEmpty(),
                                onCodeChange = { viewModel.updateCode(it) },
                                onJumpToLine = { viewModel.jumpToLine(it) },
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onOpenFindReplace = { showFindDialog = true },
                                onRenumber = { viewModel.applyRenumber() },
                                onStripLineNumbers = { viewModel.applyStripLineNumbers() },
                                onFormatSpaces = { viewModel.applyFormatSpaces() },
                                onStripComments = { viewModel.applyStripComments() },
                                onScaleFeed = { viewModel.applyScaleFeed(it) },
                                onScaleSpindle = { viewModel.applyScaleSpindle(it) },
                                onOpenShiftAxis = { showShiftDialog = true },
                                onMirrorAxis = { viewModel.applyMirrorAxis(it) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            DiagnosticsPanel(
                                diagnostics = state.parsedProgram.diagnostics,
                                onSelectLine = { line ->
                                    viewModel.jumpToLine(line)
                                    wideLeftTab = 0
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline),
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.53f)
                            .fillMaxHeight(),
                    ) {
                        ToolpathViewport(
                            parsedProgram = state.parsedProgram,
                            machineType = state.machineType,
                            simSegmentIndex = state.simSegmentIndex,
                            simSegmentFraction = state.simSegmentFraction,
                            isPlaying = state.isPlaying,
                            showRapid = state.showRapid,
                            showGhost = state.showGhost,
                            uiSettings = state.uiSettings,
                            onToggleRapid = { viewModel.toggleRapid() },
                            onToggleGhost = { viewModel.toggleGhost() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        SimulationTransportBar(
                            state = state,
                            onReset = { viewModel.resetSimulation() },
                            onStepBack = { viewModel.stepBackwardLine() },
                            onTogglePlay = { viewModel.togglePlay() },
                            onStepForward = { viewModel.stepForwardLine() },
                            onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                            onShowAll = { viewModel.showAllToolpath() },
                            onScrub = { viewModel.scrubToFraction(it) },
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    PrimaryTabRow(
                        selectedTabIndex = activeTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = accent,
                    ) {
                        Tab(
                            selected = activeTab == WorkspaceTab.SPLIT,
                            onClick = { activeTab = WorkspaceTab.SPLIT },
                            text = { Text(stringResource(R.string.tab_split), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("tab_split"),
                        )
                        Tab(
                            selected = activeTab == WorkspaceTab.SIM_3D,
                            onClick = { activeTab = WorkspaceTab.SIM_3D },
                            text = { Text("3D Sim", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("tab_sim_3d"),
                        )
                        Tab(
                            selected = activeTab == WorkspaceTab.EDITOR,
                            onClick = { activeTab = WorkspaceTab.EDITOR },
                            text = { Text("Editör", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("tab_editor"),
                        )
                        Tab(
                            selected = activeTab == WorkspaceTab.DIAGNOSTICS,
                            onClick = { activeTab = WorkspaceTab.DIAGNOSTICS },
                            text = { DiagnosticsTabLabel(state.parsedProgram.diagnostics) },
                            modifier = Modifier.testTag("tab_issues"),
                        )
                    }

                    when (activeTab) {
                        WorkspaceTab.SPLIT -> {
                            ToolpathViewport(
                                parsedProgram = state.parsedProgram,
                                machineType = state.machineType,
                                simSegmentIndex = state.simSegmentIndex,
                                simSegmentFraction = state.simSegmentFraction,
                                isPlaying = state.isPlaying,
                                showRapid = state.showRapid,
                                showGhost = state.showGhost,
                                uiSettings = state.uiSettings,
                                onToggleRapid = { viewModel.toggleRapid() },
                                onToggleGhost = { viewModel.toggleGhost() },
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxWidth(),
                            )
                            SimulationTransportBar(
                                state = state,
                                onReset = { viewModel.resetSimulation() },
                                onStepBack = { viewModel.stepBackwardLine() },
                                onTogglePlay = { viewModel.togglePlay() },
                                onStepForward = { viewModel.stepForwardLine() },
                                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                                onShowAll = { viewModel.showAllToolpath() },
                                onScrub = { viewModel.scrubToFraction(it) },
                            )
                            NcCodeEditorPanel(
                                code = state.code,
                                activeLineIndex = state.activeLineIndex,
                                simScrollTick = state.simScrollTick,
                                diagnostics = state.parsedProgram.diagnostics,
                                uiSettings = state.uiSettings,
                                canUndo = state.undoStack.isNotEmpty(),
                                canRedo = state.redoStack.isNotEmpty(),
                                onCodeChange = { viewModel.updateCode(it) },
                                onJumpToLine = { viewModel.jumpToLine(it) },
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onOpenFindReplace = { showFindDialog = true },
                                onRenumber = { viewModel.applyRenumber() },
                                onStripLineNumbers = { viewModel.applyStripLineNumbers() },
                                onFormatSpaces = { viewModel.applyFormatSpaces() },
                                onStripComments = { viewModel.applyStripComments() },
                                onScaleFeed = { viewModel.applyScaleFeed(it) },
                                onScaleSpindle = { viewModel.applyScaleSpindle(it) },
                                onOpenShiftAxis = { showShiftDialog = true },
                                onMirrorAxis = { viewModel.applyMirrorAxis(it) },
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxWidth(),
                            )
                        }

                        WorkspaceTab.SIM_3D -> {
                            ToolpathViewport(
                                parsedProgram = state.parsedProgram,
                                machineType = state.machineType,
                                simSegmentIndex = state.simSegmentIndex,
                                simSegmentFraction = state.simSegmentFraction,
                                isPlaying = state.isPlaying,
                                showRapid = state.showRapid,
                                showGhost = state.showGhost,
                                uiSettings = state.uiSettings,
                                onToggleRapid = { viewModel.toggleRapid() },
                                onToggleGhost = { viewModel.toggleGhost() },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                            SimulationTransportBar(
                                state = state,
                                onReset = { viewModel.resetSimulation() },
                                onStepBack = { viewModel.stepBackwardLine() },
                                onTogglePlay = { viewModel.togglePlay() },
                                onStepForward = { viewModel.stepForwardLine() },
                                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                                onShowAll = { viewModel.showAllToolpath() },
                                onScrub = { viewModel.scrubToFraction(it) },
                            )
                        }

                        WorkspaceTab.EDITOR -> {
                            NcCodeEditorPanel(
                                code = state.code,
                                activeLineIndex = state.activeLineIndex,
                                simScrollTick = state.simScrollTick,
                                diagnostics = state.parsedProgram.diagnostics,
                                uiSettings = state.uiSettings,
                                canUndo = state.undoStack.isNotEmpty(),
                                canRedo = state.redoStack.isNotEmpty(),
                                onCodeChange = { viewModel.updateCode(it) },
                                onJumpToLine = { viewModel.jumpToLine(it) },
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onOpenFindReplace = { showFindDialog = true },
                                onRenumber = { viewModel.applyRenumber() },
                                onStripLineNumbers = { viewModel.applyStripLineNumbers() },
                                onFormatSpaces = { viewModel.applyFormatSpaces() },
                                onStripComments = { viewModel.applyStripComments() },
                                onScaleFeed = { viewModel.applyScaleFeed(it) },
                                onScaleSpindle = { viewModel.applyScaleSpindle(it) },
                                onOpenShiftAxis = { showShiftDialog = true },
                                onMirrorAxis = { viewModel.applyMirrorAxis(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                            SimulationTransportBar(
                                state = state,
                                onReset = { viewModel.resetSimulation() },
                                onStepBack = { viewModel.stepBackwardLine() },
                                onTogglePlay = { viewModel.togglePlay() },
                                onStepForward = { viewModel.stepForwardLine() },
                                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                                onShowAll = { viewModel.showAllToolpath() },
                                onScrub = { viewModel.scrubToFraction(it) },
                            )
                        }

                        WorkspaceTab.DIAGNOSTICS -> {
                            DiagnosticsPanel(
                                diagnostics = state.parsedProgram.diagnostics,
                                onSelectLine = { line ->
                                    viewModel.jumpToLine(line)
                                    activeTab = WorkspaceTab.SPLIT
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFindDialog) {
        FindReplaceDialog(
            code = state.code,
            onReplaceAll = { find, replace, caseSensitive ->
                viewModel.applyReplaceAll(find, replace, caseSensitive)
            },
            onDismiss = { showFindDialog = false },
        )
    }

    if (showShiftDialog) {
        ShiftAxisDialog(
            onApplyShift = { axis, delta -> viewModel.applyShiftAxis(axis, delta) },
            onDismiss = { showShiftDialog = false },
        )
    }

    if (showAppearanceSheet) {
        AppearanceSettingsSheet(
            settings = state.uiSettings,
            onSelectTheme = { viewModel.setColorTheme(it) },
            onSelectFontSize = { viewModel.setEditorFontSize(it) },
            onToggleLineNumbers = { viewModel.setShowLineNumbers(it) },
            onToggleAutoScroll = { viewModel.setAutoScrollActiveLine(it) },
            onToggleHighlightLine = { viewModel.setHighlightActiveLine(it) },
            onSelectStrokeScale = { viewModel.setToolpathStrokeScale(it) },
            onToggleGridStock = { viewModel.setShowGridAndStock(it) },
            onToggleAxes = { viewModel.setShowAxes(it) },
            onToggleColorByTool = { viewModel.setColorByToolNumber(it) },
            onResetDefaults = { viewModel.resetUiSettings() },
            onDismiss = { showAppearanceSheet = false },
        )
    }

    if (showMachineSheet) {
        MachineSettingsSheet(
            machineType = state.machineType,
            dialect = state.dialect,
            latheDiameterMode = state.latheDiameterMode,
            onSelectMachine = { viewModel.setMachineType(it) },
            onSelectDialect = { viewModel.setDialect(it) },
            onToggleLatheDiameter = { viewModel.setLatheDiameterMode(it) },
            onDismiss = { showMachineSheet = false },
        )
    }

    if (showProgramsSheet) {
        ProgramsSheet(
            currentName = state.programName,
            programs = state.savedPrograms,
            onSelectProgram = { viewModel.loadProgram(it) },
            onSaveCurrent = { viewModel.saveCurrentProgram(it) },
            onNewProgram = { viewModel.createNewProgram() },
            onDeleteProgram = { viewModel.deleteProgram(it) },
            onImportFile = { openDocLauncher.launch(arrayOf("*/*")) },
            onExportFile = {
                val baseName = state.programName.ifBlank { "program.nc" }
                val outName = if (baseName.endsWith(".nc", ignoreCase = true)) baseName else "$baseName.nc"
                createDocLauncher.launch(outName)
            },
            onDismiss = { showProgramsSheet = false },
        )
    }
}

@Composable
private fun CncTopBar(
    state: NcWorkspaceState,
    onOpenMachineSettings: () -> Unit,
    onOpenAppearanceSettings: () -> Unit,
    onOpenPrograms: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = state.programName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = onOpenMachineSettings,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("machine_selector_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.PrecisionManufacturing,
                            contentDescription = "Tezgah ve kontrol ünitesi seçimi",
                            tint = accent,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${state.machineType.displayName} • ${state.dialect.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenPrograms,
                modifier = Modifier.testTag("action_programs"),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.action_programs), tint = accent)
            }
            IconButton(
                onClick = onOpenAppearanceSettings,
                modifier = Modifier.testTag("action_ui_settings"),
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.action_ui_settings))
            }
        }
    }
}

@Composable
private fun SimulationTransportBar(
    state: NcWorkspaceState,
    onReset: () -> Unit,
    onStepBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onStepForward: () -> Unit,
    onCycleSpeed: () -> Unit,
    onShowAll: () -> Unit,
    onScrub: (Float) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReset, modifier = Modifier.testTag("sim_reset")) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.sim_reset))
                    }
                    IconButton(onClick = onStepBack, modifier = Modifier.testTag("sim_step_back")) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = stringResource(R.string.sim_step_back))
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (state.isPlaying) CadWarning else accent,
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sim_play_pause"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (state.isPlaying) R.string.sim_pause else R.string.sim_play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    IconButton(onClick = onStepForward, modifier = Modifier.testTag("sim_step_forward")) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = stringResource(R.string.sim_step_forward))
                    }
                    IconButton(onClick = onShowAll, modifier = Modifier.testTag("sim_show_all")) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "Tüm takım yolunu göster")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = onCycleSpeed,
                    modifier = Modifier.testTag("sim_speed_button"),
                ) {
                    val speedLabel = if (state.playbackSpeed == 0.5f) "0.5x" else "${state.playbackSpeed.toInt()}x"
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Slider(
                    value = state.overallProgress,
                    onValueChange = onScrub,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .testTag("sim_scrub_slider"),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Satır ${state.activeLineIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val p = state.parsedProgram
                Text(
                    text = "Kesim: ${"%.1f".format(p.totalCutLength)} mm",
                    style = MaterialTheme.typography.labelSmall,
                    color = CadEmerald,
                )
                Text(
                    text = "Boşta: ${"%.1f".format(p.totalRapidLength)} mm",
                    style = MaterialTheme.typography.labelSmall,
                    color = CadWarning,
                )
                Text(
                    text = "Delik: ${p.holes.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Süre: ~${p.estimatedTimeSec.toInt()} sn",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsTabLabel(diagnostics: List<NcDiagnostic>) {
    val errWarnCount = diagnostics.count { it.severity != DiagnosticSeverity.INFO }
    if (errWarnCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = CadError, contentColor = MaterialTheme.colorScheme.onError) {
                    Text("$errWarnCount")
                }
            },
        ) {
            Text(stringResource(R.string.tab_issues), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Text(stringResource(R.string.tab_issues), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DiagnosticsPanel(
    diagnostics: List<NcDiagnostic>,
    onSelectLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    if (diagnostics.isEmpty()) {
        Box(
            modifier = modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CadEmerald.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = CadEmerald,
                        modifier = Modifier.size(40.dp),
                    )
                    Text("NC Kod Temiz", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Sözdizimi, yay merkezi, ilerleme veya dalma hatası tespit edilmedi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(diagnostics) { item ->
            val itemAccent = when (item.severity) {
                DiagnosticSeverity.ERROR -> CadError
                DiagnosticSeverity.WARNING -> CadWarning
                DiagnosticSeverity.INFO -> accent
            }
            val icon = when (item.severity) {
                DiagnosticSeverity.ERROR -> Icons.Rounded.Error
                DiagnosticSeverity.WARNING -> Icons.Rounded.Warning
                DiagnosticSeverity.INFO -> Icons.Rounded.Info
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, itemAccent.copy(alpha = 0.5f)),
                onClick = { onSelectLine(item.lineIndex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diagnostic_${item.lineIndex}"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(itemAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = item.severity.name, tint = itemAccent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = itemAccent)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Text(
                                    text = item.lineLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
