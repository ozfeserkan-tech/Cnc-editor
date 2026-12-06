package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NcProgramEntity
import com.example.nc.ControllerDialect
import com.example.nc.MachineType
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadCyan
import com.example.ui.theme.CadEmerald
import com.example.ui.theme.CadError
import com.example.ui.theme.CadPanel
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadVoid

@Composable
fun FindReplaceDialog(
    code: String,
    onReplaceAll: (find: String, replace: String, caseSensitive: Boolean) -> Int,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }

    val matchCount = remember(code, findText, caseSensitive) {
        if (findText.isEmpty()) 0
        else {
            val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex(Regex.escape(findText), opts).findAll(code).count()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CadPanel,
        title = { Text(stringResource(R.string.action_find_replace), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = findText,
                    onValueChange = { findText = it },
                    label = { Text(stringResource(R.string.find_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("find_input"),
                )
                OutlinedTextField(
                    value = replaceText,
                    onValueChange = { replaceText = it },
                    label = { Text(stringResource(R.string.replace_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replace_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.find_case_sensitive),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = caseSensitive,
                        onCheckedChange = { caseSensitive = it },
                        modifier = Modifier.testTag("find_case_switch"),
                    )
                }
                Text(
                    text = if (findText.isEmpty()) "Aramak için metin girin" else "$matchCount eşleşme bulundu",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (matchCount > 0) CadCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onReplaceAll(findText, replaceText, caseSensitive)
                    onDismiss()
                },
                enabled = findText.isNotEmpty() && matchCount > 0,
                modifier = Modifier.testTag("replace_all_button"),
            ) {
                Text(stringResource(R.string.replace_all))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("find_close_button")) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NcQuickToolsSheet(
    onRenumber: (Int, Int) -> Unit,
    onStripNumbers: () -> Unit,
    onFormatSpaces: () -> Unit,
    onStripComments: () -> Unit,
    onScaleFeed: (Float) -> Unit,
    onScaleSpindle: (Float) -> Unit,
    onShiftAxis: (Char, Float) -> Unit,
    onMirrorAxis: (Char) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var shiftAxis by remember { mutableStateOf('X') }
    var shiftAmountText by remember { mutableStateOf("10.0") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadPanel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Hızlı CNC Düzenleme Komutları",
                style = MaterialTheme.typography.headlineSmall,
            )

            Text("Satır Numarası ve Kod Temizliği", style = MaterialTheme.typography.labelLarge, color = CadCyan)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToolActionChip("N10, N20... Numarala", "tool_renumber") {
                    onRenumber(10, 10)
                    onDismiss()
                }
                ToolActionChip("N Numaralarını Sil", "tool_strip_n") {
                    onStripNumbers()
                    onDismiss()
                }
                ToolActionChip("Boşlukları Düzenle", "tool_format") {
                    onFormatSpaces()
                    onDismiss()
                }
                ToolActionChip("Yorumları Temizle", "tool_strip_comments") {
                    onStripComments()
                    onDismiss()
                }
            }

            HorizontalDivider(color = CadBorder)

            Text("İlerleme (F) ve Devir (S) Ölçekleme", style = MaterialTheme.typography.labelLarge, color = CadCyan)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToolActionChip("F -%20", "tool_f_down") {
                    onScaleFeed(0.8f)
                    onDismiss()
                }
                ToolActionChip("F +%20", "tool_f_up") {
                    onScaleFeed(1.2f)
                    onDismiss()
                }
                ToolActionChip("S -%15", "tool_s_down") {
                    onScaleSpindle(0.85f)
                    onDismiss()
                }
                ToolActionChip("S +%15", "tool_s_up") {
                    onScaleSpindle(1.15f)
                    onDismiss()
                }
            }

            HorizontalDivider(color = CadBorder)

            Text("Koordinat Kaydırma (Ofset) ve Aynalama", style = MaterialTheme.typography.labelLarge, color = CadCyan)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf('X', 'Y', 'Z').forEach { ax ->
                    FilterChip(
                        selected = shiftAxis == ax,
                        onClick = { shiftAxis = ax },
                        label = { Text("$ax Ekseni") },
                        modifier = Modifier.testTag("shift_axis_$ax"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = shiftAmountText,
                    onValueChange = { shiftAmountText = it },
                    label = { Text("Kaydırma (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shift_amount_input"),
                )
                Button(
                    onClick = {
                        val delta = shiftAmountText.toFloatOrNull() ?: 0f
                        if (delta != 0f) {
                            onShiftAxis(shiftAxis, delta)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("apply_shift_button"),
                ) {
                    Text(stringResource(R.string.apply))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onMirrorAxis('X')
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mirror_x_button"),
                ) {
                    Text("X Ekseninde Aynala")
                }
                OutlinedButton(
                    onClick = {
                        onMirrorAxis('Y')
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mirror_y_button"),
                ) {
                    Text("Y Ekseninde Aynala")
                }
            }
        }
    }
}

@Composable
private fun ToolActionChip(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CadSurface,
        border = BorderStroke(1.dp, CadBorder),
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachineSettingsSheet(
    machineType: MachineType,
    dialect: ControllerDialect,
    latheDiameterMode: Boolean,
    onSelectMachine: (MachineType) -> Unit,
    onSelectDialect: (ControllerDialect) -> Unit,
    onToggleLatheDiameter: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadPanel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, tint = CadCyan)
                Spacer(Modifier.width(8.dp))
                Text("Tezgah ve Kontrol Ünitesi Seçimi", style = MaterialTheme.typography.headlineSmall)
            }

            Text("Tezgah Tipi", style = MaterialTheme.typography.labelLarge, color = CadCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MachineType.entries.forEach { m ->
                    val selected = m == machineType
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMachine(m) },
                        label = { Text(m.displayName) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CadCyan.copy(alpha = 0.22f),
                            selectedLabelColor = CadCyan,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("machine_${m.name}"),
                    )
                }
            }

            if (machineType == MachineType.LATHE_2AXIS) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CadSurface,
                    border = BorderStroke(1.dp, CadBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Torna X Ekseni Çap Modu", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (latheDiameterMode) "X değerleri çap (2x yarıçap) olarak yorumlanır" else "X değerleri yarıçap olarak yorumlanır",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = latheDiameterMode,
                            onCheckedChange = onToggleLatheDiameter,
                            modifier = Modifier.testTag("lathe_diameter_switch"),
                        )
                    }
                }
            }

            HorizontalDivider(color = CadBorder)

            Text("Kontrol Ünitesi (CNC Dialect)", style = MaterialTheme.typography.labelLarge, color = CadCyan)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ControllerDialect.entries.forEach { d ->
                    val selected = d == dialect
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CadCyan.copy(alpha = 0.16f) else CadSurface,
                        border = BorderStroke(1.dp, if (selected) CadCyan else CadBorder),
                        onClick = { onSelectDialect(d) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialect_${d.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(d.displayName, style = MaterialTheme.typography.titleMedium)
                                val desc = when (d) {
                                    ControllerDialect.FANUC_ISO -> "Standart G00-G03, G81/G83 çevrimleri, (yorum)"
                                    ControllerDialect.SIEMENS_SINUMERIK -> "CYCLE81/CYCLE83 desteği, ; noktalı virgül yorum"
                                    ControllerDialect.HAAS_CNC -> "Haas G-kod kuralları, G83 gagalama ve alt programlar"
                                }
                                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = CadCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramsSheet(
    currentName: String,
    programs: List<NcProgramEntity>,
    onSelectProgram: (NcProgramEntity) -> Unit,
    onSaveCurrent: (String) -> Unit,
    onNewProgram: () -> Unit,
    onDeleteProgram: (Long) -> Unit,
    onImportFile: () -> Unit,
    onExportFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var saveName by remember(currentName) { mutableStateOf(currentName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadPanel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CadCyan)
                Spacer(Modifier.width(8.dp))
                Text("NC Programları ve Dosya İşlemleri", style = MaterialTheme.typography.headlineSmall)
            }

            // Save Current Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { Text("Program Adı") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("program_name_input"),
                )
                Button(
                    onClick = { onSaveCurrent(saveName) },
                    colors = ButtonDefaults.buttonColors(containerColor = CadEmerald, contentColor = CadVoid),
                    modifier = Modifier.testTag("save_program_button"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.save))
                }
            }

            // Import / Export / New row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onNewProgram()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_program_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Yeni")
                }
                OutlinedButton(
                    onClick = {
                        onImportFile()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_nc_button"),
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Dosya Aç")
                }
                OutlinedButton(
                    onClick = {
                        onExportFile()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_nc_button"),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Dışa Aktar")
                }
            }

            HorizontalDivider(color = CadBorder)

            Text("Kayıtlı ve Örnek Programlar (${programs.size})", style = MaterialTheme.typography.labelLarge, color = CadCyan)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(programs, key = { it.id }) { item ->
                    val machineLabel = MachineType.entries.firstOrNull { it.name == item.machineType }?.displayName ?: item.machineType
                    val dialectLabel = ControllerDialect.entries.firstOrNull { it.name == item.dialect }?.displayName ?: item.dialect
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CadSurface,
                        border = BorderStroke(1.dp, CadBorder),
                        onClick = {
                            onSelectProgram(item)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("program_item_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = CadCyan)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$machineLabel • $dialectLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteProgram(item.id) },
                                modifier = Modifier.testTag("delete_program_${item.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Programı sil",
                                    tint = CadError,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
