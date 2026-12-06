package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.nc.DiagnosticSeverity
import com.example.nc.NcDiagnostic
import com.example.ui.CncColorTheme
import com.example.ui.UiAppearanceSettings
import com.example.ui.theme.ArcCcwLime
import com.example.ui.theme.ArcCwTeal
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadCyan
import com.example.ui.theme.CadEmerald
import com.example.ui.theme.CadError
import com.example.ui.theme.CadPanel
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadTextMuted
import com.example.ui.theme.CadTextPrimary
import com.example.ui.theme.CadTextSecondary
import com.example.ui.theme.CadVoid
import com.example.ui.theme.CadWarning
import com.example.ui.theme.DrillRose
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RapidAmber

private val DarkCommentGreen = Color(0xFF6B8F71)
private val DarkMCodeViolet = Color(0xFFC084FC)
private val DarkAxisXCoral = Color(0xFFFCA5A5)
private val DarkAxisYMint = Color(0xFF86EFAC)
private val DarkAxisZSky = Color(0xFF7DD3FC)
private val DarkFeedSpeedYellow = Color(0xFFFDE047)
private val DarkArcParamTeal = Color(0xFF5EEAD4)

private val LightCommentGreen = Color(0xFF15803D)
private val LightMCodeViolet = Color(0xFF7E22CE)
private val LightAxisX = Color(0xFFDC2626)
private val LightAxisY = Color(0xFF059669)
private val LightAxisZ = Color(0xFF0284C7)
private val LightFeedSpeed = Color(0xFFB45309)
private val LightArcParam = Color(0xFF0D9488)
private val LightRapidAmber = Color(0xFFD97706)
private val LightCutBlue = Color(0xFF0369A1)
private val LightDrillRose = Color(0xFFE11D48)

private val LineNumberGray = Color(0xFF64748B)

class NcVisualTransformation(private val isLight: Boolean) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(highlightNcCode(text.text, isLight), OffsetMapping.Identity)
    }
}

fun highlightNcCode(source: String, isLight: Boolean = false): AnnotatedString {
    return buildAnnotatedString {
        append(source)
        if (source.isEmpty()) return@buildAnnotatedString

        var pos = 0
        val lines = source.split('\n')
        for (line in lines) {
            highlightLine(line, pos, isLight)
            pos += line.length + 1
        }
    }
}

private fun AnnotatedString.Builder.highlightLine(line: String, lineOffset: Int, isLight: Boolean) {
    if (line.isEmpty()) return
    val len = line.length
    val commentColor = if (isLight) LightCommentGreen else DarkCommentGreen
    val rapidColor = if (isLight) LightRapidAmber else RapidAmber
    val cutColor = if (isLight) LightCutBlue else CadCyan
    val arcCwColor = if (isLight) Color(0xFF0F766E) else ArcCwTeal
    val arcCcwColor = if (isLight) Color(0xFF4D7C0F) else ArcCcwLime
    val drillColor = if (isLight) LightDrillRose else DrillRose
    val otherGColor = if (isLight) Color(0xFF1D4ED8) else Color(0xFF93C5FD)
    val mColor = if (isLight) LightMCodeViolet else DarkMCodeViolet
    val tColor = if (isLight) Color(0xFF047857) else CadEmerald
    val xColor = if (isLight) LightAxisX else DarkAxisXCoral
    val yColor = if (isLight) LightAxisY else DarkAxisYMint
    val zColor = if (isLight) LightAxisZ else DarkAxisZSky
    val arcParamColor = if (isLight) LightArcParam else DarkArcParamTeal
    val fsColor = if (isLight) LightFeedSpeed else DarkFeedSpeedYellow
    val defaultTextColor = if (isLight) Color(0xFF0F172A) else CadTextPrimary

    var i = 0
    while (i < len) {
        val ch = line[i]
        when {
            ch == ';' -> {
                addStyle(
                    SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                    lineOffset + i,
                    lineOffset + len,
                )
                return
            }
            ch == '(' -> {
                val closeIdx = line.indexOf(')', i + 1)
                val end = if (closeIdx >= 0) closeIdx + 1 else len
                addStyle(
                    SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                    lineOffset + i,
                    lineOffset + end,
                )
                i = end
            }
            ch == '%' -> {
                addStyle(
                    SpanStyle(color = CadTextMuted, fontWeight = FontWeight.Bold),
                    lineOffset + i,
                    lineOffset + i + 1,
                )
                i++
            }
            (ch == 'C' || ch == 'c') && line.substring(i).startsWith("CYCLE", ignoreCase = true) -> {
                var end = i + 5
                while (end < len && line[end].isDigit()) end++
                addStyle(
                    SpanStyle(color = drillColor, fontWeight = FontWeight.Bold),
                    lineOffset + i,
                    lineOffset + end,
                )
                i = end
            }
            ch.isLetter() -> {
                val upper = ch.uppercaseChar()
                var end = i + 1
                while (end < len && (line[end].isDigit() || line[end] == '.' || line[end] == '+' || line[end] == '-')) {
                    end++
                }
                val numStr = line.substring(i + 1, end)
                val numVal = numStr.toFloatOrNull()?.toInt()
                val style = when (upper) {
                    'G' -> when (numVal) {
                        0 -> SpanStyle(color = rapidColor, fontWeight = FontWeight.Bold)
                        1 -> SpanStyle(color = cutColor, fontWeight = FontWeight.Bold)
                        2 -> SpanStyle(color = arcCwColor, fontWeight = FontWeight.Bold)
                        3 -> SpanStyle(color = arcCcwColor, fontWeight = FontWeight.Bold)
                        73, 81, 82, 83, 84, 85 -> SpanStyle(color = drillColor, fontWeight = FontWeight.Bold)
                        80, 98, 99 -> SpanStyle(color = drillColor.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                        else -> SpanStyle(color = otherGColor, fontWeight = FontWeight.SemiBold)
                    }
                    'M' -> SpanStyle(color = mColor, fontWeight = FontWeight.Bold)
                    'T' -> SpanStyle(color = tColor, fontWeight = FontWeight.Bold)
                    'N' -> SpanStyle(color = LineNumberGray)
                    'O' -> SpanStyle(color = if (isLight) Color(0xFF475569) else CadTextSecondary, fontWeight = FontWeight.Bold)
                    'X', 'U' -> SpanStyle(color = xColor)
                    'Y', 'V' -> SpanStyle(color = yColor)
                    'Z', 'W' -> SpanStyle(color = zColor)
                    'I', 'J', 'K', 'R' -> SpanStyle(color = arcParamColor)
                    'F', 'S', 'P', 'Q' -> SpanStyle(color = fsColor)
                    else -> SpanStyle(color = defaultTextColor)
                }
                addStyle(style, lineOffset + i, lineOffset + end)
                i = end
            }
            else -> i++
        }
    }
}

@Composable
fun NcCodeEditorPanel(
    code: String,
    activeLineIndex: Int,
    simScrollTick: Long,
    diagnostics: List<NcDiagnostic>,
    uiSettings: UiAppearanceSettings,
    canUndo: Boolean,
    canRedo: Boolean,
    onCodeChange: (String) -> Unit,
    onJumpToLine: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onRenumber: () -> Unit,
    onStripLineNumbers: () -> Unit,
    onFormatSpaces: () -> Unit,
    onStripComments: () -> Unit,
    onScaleFeed: (Float) -> Unit,
    onScaleSpindle: (Float) -> Unit,
    onOpenShiftAxis: () -> Unit,
    onMirrorAxis: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(code)) }
    var showEditMenu by remember { mutableStateOf(false) }
    var showTransformMenu by remember { mutableStateOf(false) }

    LaunchedEffect(code) {
        if (tfv.text != code) {
            val safePos = tfv.selection.start.coerceIn(0, code.length)
            tfv = TextFieldValue(code, selection = TextRange(safePos))
        }
    }

    val lines = remember(code) { code.split('\n') }
    val diagByLine = remember(diagnostics) { diagnostics.groupBy { it.lineIndex } }
    val isLightEditor = uiSettings.colorTheme.isLightEditor
    val visualTransformation = remember(isLightEditor) { NcVisualTransformation(isLightEditor) }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    val fontSizeSp = uiSettings.editorFontSizeSp
    val lineHeightSp = fontSizeSp + 7
    val rowHeightDp = lineHeightSp.dp
    val density = LocalDensity.current
    val rowHeightPx = with(density) { rowHeightDp.toPx() }
    val verticalPadDp = 8.dp
    val verticalPadPx = with(density) { verticalPadDp.toPx() }

    val editorBg = when (uiSettings.colorTheme) {
        CncColorTheme.CIMCO_CLASSIC -> Color(0xFFF8FAFC)
        CncColorTheme.AMBER_NIGHT -> Color(0xFF090B0E)
        CncColorTheme.EMERALD_PRO -> Color(0xFF061210)
        CncColorTheme.INDUSTRIAL_CYAN -> CadVoid
    }
    val gutterBg = when (uiSettings.colorTheme) {
        CncColorTheme.CIMCO_CLASSIC -> Color(0xFFE2E8F0)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    }
    val activeAccent = MaterialTheme.colorScheme.primary
    val activeHighlightBg = if (isLightEditor) {
        Color(0xFF0284C7).copy(alpha = 0.16f)
    } else {
        activeAccent.copy(alpha = 0.22f)
    }

    // Smoothly auto-scroll so active simulation line stays clearly near the top row
    LaunchedEffect(simScrollTick, activeLineIndex, uiSettings.autoScrollActiveLine) {
        if (uiSettings.autoScrollActiveLine && lines.isNotEmpty()) {
            val targetLine = (activeLineIndex - 1).coerceAtLeast(0)
            val targetPx = (targetLine * rowHeightPx).toInt().coerceIn(0, vScroll.maxValue)
            vScroll.animateScrollTo(targetPx)
        }
    }

    Column(
        modifier = modifier
            .background(editorBg)
            .fillMaxSize(),
    ) {
        // Editor Pulldown Menu & Action Bar (Düzenle ▼ | Dönüştür ▼ | Undo/Redo/Find)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Pulldown 1: Düzenle (Find/Replace, Satır Numarası Ekle/Kaldır, Düzenle, Yorum Sil)
                Box {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { showEditMenu = true },
                        modifier = Modifier.testTag("editor_menu_edit"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Düzenle", style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showEditMenu,
                        onDismissRequest = { showEditMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Bul ve Değiştir (Find / Replace)") },
                            leadingIcon = { Icon(Icons.Rounded.FindReplace, contentDescription = null, tint = activeAccent) },
                            onClick = {
                                showEditMenu = false
                                onOpenFindReplace()
                            },
                            modifier = Modifier.testTag("menu_find_replace"),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        DropdownMenuItem(
                            text = { Text("Satır Numarası Ekle (N10, N20...)") },
                            leadingIcon = { Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, tint = activeAccent) },
                            onClick = {
                                showEditMenu = false
                                onRenumber()
                            },
                            modifier = Modifier.testTag("menu_renumber"),
                        )
                        DropdownMenuItem(
                            text = { Text("Satır Numaralarını Kaldır (N Sil)") },
                            leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                            onClick = {
                                showEditMenu = false
                                onStripLineNumbers()
                            },
                            modifier = Modifier.testTag("menu_strip_n"),
                        )
                        DropdownMenuItem(
                            text = { Text("Kod Boşluklarını Düzenle") },
                            leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            onClick = {
                                showEditMenu = false
                                onFormatSpaces()
                            },
                            modifier = Modifier.testTag("menu_format"),
                        )
                        DropdownMenuItem(
                            text = { Text("Açıklama Satırlarını Temizle") },
                            leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                            onClick = {
                                showEditMenu = false
                                onStripComments()
                            },
                            modifier = Modifier.testTag("menu_strip_comments"),
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Pulldown 2: Dönüştür (F/S Ölçekle, Ofset Kaydır, Aynala)
                Box {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { showTransformMenu = true },
                        modifier = Modifier.testTag("editor_menu_transform"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Dönüştür", style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showTransformMenu,
                        onDismissRequest = { showTransformMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Koordinat Kaydır (X/Y/Z Ofset)...") },
                            leadingIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = activeAccent) },
                            onClick = {
                                showTransformMenu = false
                                onOpenShiftAxis()
                            },
                            modifier = Modifier.testTag("menu_shift_axis"),
                        )
                        DropdownMenuItem(
                            text = { Text("X Ekseninde Aynala") },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onMirrorAxis('X')
                            },
                            modifier = Modifier.testTag("menu_mirror_x"),
                        )
                        DropdownMenuItem(
                            text = { Text("Y Ekseninde Aynala") },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onMirrorAxis('Y')
                            },
                            modifier = Modifier.testTag("menu_mirror_y"),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        DropdownMenuItem(
                            text = { Text("İlerleme (F) +%20") },
                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onScaleFeed(1.2f)
                            },
                            modifier = Modifier.testTag("menu_f_up"),
                        )
                        DropdownMenuItem(
                            text = { Text("İlerleme (F) -%20") },
                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onScaleFeed(0.8f)
                            },
                            modifier = Modifier.testTag("menu_f_down"),
                        )
                        DropdownMenuItem(
                            text = { Text("Devir (S) +%15") },
                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onScaleSpindle(1.15f)
                            },
                            modifier = Modifier.testTag("menu_s_up"),
                        )
                        DropdownMenuItem(
                            text = { Text("Devir (S) -%15") },
                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                            onClick = {
                                showTransformMenu = false
                                onScaleSpindle(0.85f)
                            },
                            modifier = Modifier.testTag("menu_s_down"),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onOpenFindReplace,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("action_find_replace"),
                ) {
                    Icon(
                        Icons.Rounded.FindReplace,
                        contentDescription = stringResource(R.string.action_find_replace),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("action_undo"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.action_undo),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("action_redo"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.action_redo),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Code Scroll Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(vScroll),
        ) {
            val gutterWidthDp = if (uiSettings.showLineNumbers) 54.dp else 22.dp
            val outlineColor = MaterialTheme.colorScheme.outline

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val x = gutterWidthDp.toPx()
                        drawLine(
                            color = outlineColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
            ) {
                // Interactive Line-Number & Active Simulation / Error Gutter
                Column(
                    modifier = Modifier
                        .width(gutterWidthDp)
                        .background(gutterBg)
                        .padding(vertical = verticalPadDp),
                ) {
                    lines.indices.forEach { lineIdx ->
                        val isSimActive = lineIdx == activeLineIndex
                        val lineDiags = diagByLine[lineIdx]
                        val hasError = lineDiags?.any { it.severity == DiagnosticSeverity.ERROR } == true
                        val hasWarn = lineDiags?.any { it.severity == DiagnosticSeverity.WARNING } == true

                        val bg = when {
                            isSimActive && uiSettings.highlightActiveLine -> activeHighlightBg
                            hasError -> CadError.copy(alpha = 0.20f)
                            hasWarn -> CadWarning.copy(alpha = 0.18f)
                            else -> Color.Transparent
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeightDp)
                                .background(bg)
                                .clickable { onJumpToLine(lineIdx) }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            when {
                                isSimActive -> Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Aktif simülasyon satırı",
                                    tint = activeAccent,
                                    modifier = Modifier.size(12.dp),
                                )
                                hasError -> Icon(
                                    Icons.Rounded.Error,
                                    contentDescription = "Hata",
                                    tint = CadError,
                                    modifier = Modifier.size(12.dp),
                                )
                                hasWarn -> Icon(
                                    Icons.Rounded.Warning,
                                    contentDescription = "Uyarı",
                                    tint = CadWarning,
                                    modifier = Modifier.size(12.dp),
                                )
                                else -> Spacer(Modifier.width(12.dp))
                            }

                            if (uiSettings.showLineNumbers) {
                                Text(
                                    text = "${lineIdx + 1}",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = (fontSizeSp - 2).coerceAtLeast(9).sp,
                                    lineHeight = lineHeightSp.sp,
                                    color = if (isSimActive) activeAccent else LineNumberGray,
                                    fontWeight = if (isSimActive) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                // Syntax-highlighted Code Text Field with Full-Width Active Line Highlight
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .drawBehind {
                            if (uiSettings.highlightActiveLine && activeLineIndex in lines.indices) {
                                val y = verticalPadPx + activeLineIndex * rowHeightPx
                                drawRect(
                                    color = activeHighlightBg,
                                    topLeft = Offset(0f, y),
                                    size = Size(size.width, rowHeightPx),
                                )
                                drawRect(
                                    color = activeAccent,
                                    topLeft = Offset(0f, y),
                                    size = Size(3.dp.toPx(), rowHeightPx),
                                )
                            }
                        }
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 10.dp, vertical = verticalPadDp),
                ) {
                    BasicTextField(
                        value = tfv,
                        onValueChange = { next ->
                            tfv = next
                            if (next.text != code) {
                                onCodeChange(next.text)
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFont,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            color = if (isLightEditor) Color(0xFF0F172A) else CadTextPrimary,
                        ),
                        cursorBrush = SolidColor(activeAccent),
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nc_code_editor_input"),
                    )
                }
            }
        }
    }
}
