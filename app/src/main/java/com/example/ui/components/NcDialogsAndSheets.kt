package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NcProgramEntity
import com.example.nc.ControllerDialect
import com.example.nc.MachineType
import com.example.ui.CncColorTheme
import com.example.ui.UiAppearanceSettings
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadCyan
import com.example.ui.theme.CadEmerald
import com.example.ui.theme.CadError
import com.example.ui.theme.CadPanel
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadVoid
import com.example.ui.theme.RapidAmber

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
        containerColor = MaterialTheme.colorScheme.surface,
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
                    color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
fun ShiftAxisDialog(
    onApplyShift: (Char, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var axis by remember { mutableStateOf('X') }
    var amountText by remember { mutableStateOf("10.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Koordinat Kaydır (Ofset)", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf('X', 'Y', 'Z').forEach { ax ->
                        FilterChip(
                            selected = axis == ax,
                            onClick = { axis = ax },
                            label = { Text("$ax Ekseni") },
                            modifier = Modifier.testTag("shift_axis_$ax"),
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Kaydırma Miktarı (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_amount_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val delta = amountText.toFloatOrNull() ?: 0f
                    if (delta != 0f) {
                        onApplyShift(axis, delta)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("apply_shift_button"),
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsSheet(
    settings: UiAppearanceSettings,
    onSelectTheme: (CncColorTheme) -> Unit,
    onSelectFontSize: (Int) -> Unit,
    onToggleLineNumbers: (Boolean) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onToggleHighlightLine: (Boolean) -> Unit,
    onSelectStrokeScale: (Float) -> Unit,
    onToggleGridStock: (Boolean) -> Unit,
    onToggleAxes: (Boolean) -> Unit,
    onToggleColorByTool: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(8.dp))
                    Text("Arayüz ve Görünüm Ayarları", style = MaterialTheme.typography.headlineSmall)
                }
                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("reset_ui_settings"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sıfırla")
                }
            }

            Text("Renk Teması ve Editör Paleti", style = MaterialTheme.typography.labelLarge, color = accent)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CncColorTheme.entries.forEach { t ->
                    val selected = t == settings.colorTheme
                    val swatch = when (t) {
                        CncColorTheme.INDUSTRIAL_CYAN -> listOf(CadVoid, CadCyan)
                        CncColorTheme.CIMCO_CLASSIC -> listOf(Color(0xFFF8FAFC), Color(0xFF0369A1))
                        CncColorTheme.AMBER_NIGHT -> listOf(Color(0xFF090B0E), RapidAmber)
                        CncColorTheme.EMERALD_PRO -> listOf(Color(0xFF061210), CadEmerald)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                        onClick = { onSelectTheme(t) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_${t.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatch[0]),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatch[1]),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(t.displayName, style = MaterialTheme.typography.titleMedium)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = accent)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text("NC Editör Ayarları", style = MaterialTheme.typography.labelLarge, color = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Yazı Boyutu:", style = MaterialTheme.typography.bodyMedium)
                listOf(11, 13, 15, 17).forEach { sp ->
                    FilterChip(
                        selected = settings.editorFontSizeSp == sp,
                        onClick = { onSelectFontSize(sp) },
                        label = { Text("${sp}sp") },
                        modifier = Modifier.testTag("font_size_$sp"),
                    )
                }
            }

            SettingsSwitchRow(
                title = "Aktif Satırı Üste Otomatik Kaydır",
                subtitle = "Simülasyon ilerledikçe aktif satır üst sıraya taşınır",
                checked = settings.autoScrollActiveLine,
                onCheckedChange = onToggleAutoScroll,
                tag = "switch_auto_scroll",
            )
            SettingsSwitchRow(
                title = "Aktif Satırı Vurgula (Highlight)",
                subtitle = "Çalışan satırı şerit halinde belirginleştirir",
                checked = settings.highlightActiveLine,
                onCheckedChange = onToggleHighlightLine,
                tag = "switch_highlight_line",
            )
            SettingsSwitchRow(
                title = "Satır Numaralarını Göster",
                subtitle = "Sol kenarda satır sırası ve uyarı işaretlerini gösterir",
                checked = settings.showLineNumbers,
                onCheckedChange = onToggleLineNumbers,
                tag = "switch_line_numbers",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text("3D Simülasyon Görünümü", style = MaterialTheme.typography.labelLarge, color = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Çizgi Kalınlığı:", style = MaterialTheme.typography.bodyMedium)
                listOf(0.75f to "İnce", 1.0f to "Orta", 1.4f to "Kalın").forEach { (scale, label) ->
                    FilterChip(
                        selected = settings.toolpathStrokeScale == scale,
                        onClick = { onSelectStrokeScale(scale) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("stroke_$label"),
                    )
                }
            }

            SettingsSwitchRow(
                title = "Takım No'ya Göre Renklendirme",
                subtitle = "T1, T2, T3... takımları için ayrı kesme renkleri",
                checked = settings.colorByToolNumber,
                onCheckedChange = onToggleColorByTool,
                tag = "switch_color_by_tool",
            )
            SettingsSwitchRow(
                title = "Izgara ve Kütük Sınır Kutusu",
                subtitle = "3D çalışma alanı ızgarası ve stok sınır çerçevesi",
                checked = settings.showGridAndStock,
                onCheckedChange = onToggleGridStock,
                tag = "switch_grid_stock",
            )
            SettingsSwitchRow(
                title = "X / Y / Z Eksen Okları",
                subtitle = "Parça sıfır noktasında eksen göstergeleri",
                checked = settings.showAxes,
                onCheckedChange = onToggleAxes,
                tag = "switch_axes",
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag),
            )
        }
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
    val accent = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text("Tezgah ve Kontrol Ünitesi Seçimi", style = MaterialTheme.typography.headlineSmall)
            }

            Text("Tezgah Tipi", style = MaterialTheme.typography.labelLarge, color = accent)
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
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent,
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
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text("Kontrol Ünitesi / Tezgah Markası", style = MaterialTheme.typography.labelLarge, color = accent)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ControllerDialect.entries.forEach { d ->
                    val selected = d == dialect
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                        onClick = { onSelectDialect(d) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialect_${d.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(d.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(d.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = accent)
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
    val accent = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text("NC Programları ve Dosya İşlemleri", style = MaterialTheme.typography.headlineSmall)
            }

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

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text("Kayıtlı ve Örnek Programlar (${programs.size})", style = MaterialTheme.typography.labelLarge, color = accent)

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
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = accent)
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
