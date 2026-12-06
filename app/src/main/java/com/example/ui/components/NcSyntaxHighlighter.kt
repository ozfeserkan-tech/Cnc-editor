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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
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
import com.example.nc.DiagnosticSeverity
import com.example.nc.NcDiagnostic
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

private val CommentGreen = Color(0xFF6B8F71)
private val MCodeViolet = Color(0xFFC084FC)
private val AxisXCoral = Color(0xFFFCA5A5)
private val AxisYMint = Color(0xFF86EFAC)
private val AxisZSky = Color(0xFF7DD3FC)
private val FeedSpeedYellow = Color(0xFFFDE047)
private val ArcParamTeal = Color(0xFF5EEAD4)
private val LineNumberGray = Color(0xFF64748B)

class NcVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(highlightNcCode(text.text), OffsetMapping.Identity)
    }
}

fun highlightNcCode(source: String): AnnotatedString {
    return buildAnnotatedString {
        append(source)
        if (source.isEmpty()) return@buildAnnotatedString

        var pos = 0
        val lines = source.split('\n')
        for (line in lines) {
            highlightLine(line, pos)
            pos += line.length + 1
        }
    }
}

private fun AnnotatedString.Builder.highlightLine(line: String, lineOffset: Int) {
    if (line.isEmpty()) return
    val len = line.length
    var i = 0
    while (i < len) {
        val ch = line[i]
        when {
            // Semicolon comment to end of line
            ch == ';' -> {
                addStyle(
                    SpanStyle(color = CommentGreen, fontStyle = FontStyle.Italic),
                    lineOffset + i,
                    lineOffset + len,
                )
                return
            }
            // Parenthesis comment
            ch == '(' -> {
                val closeIdx = line.indexOf(')', i + 1)
                val end = if (closeIdx >= 0) closeIdx + 1 else len
                addStyle(
                    SpanStyle(color = CommentGreen, fontStyle = FontStyle.Italic),
                    lineOffset + i,
                    lineOffset + end,
                )
                i = end
            }
            // Program header % or Oxxxx
            ch == '%' -> {
                addStyle(
                    SpanStyle(color = CadTextMuted, fontWeight = FontWeight.Bold),
                    lineOffset + i,
                    lineOffset + i + 1,
                )
                i++
            }
            // Siemens CYCLE81 / CYCLE83
            (ch == 'C' || ch == 'c') && line.substring(i).startsWith("CYCLE", ignoreCase = true) -> {
                var end = i + 5
                while (end < len && line[end].isDigit()) end++
                addStyle(
                    SpanStyle(color = DrillRose, fontWeight = FontWeight.Bold),
                    lineOffset + i,
                    lineOffset + end,
                )
                i = end
            }
            // Word letter + number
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
                        0 -> SpanStyle(color = RapidAmber, fontWeight = FontWeight.Bold)
                        1 -> SpanStyle(color = CadCyan, fontWeight = FontWeight.Bold)
                        2 -> SpanStyle(color = ArcCwTeal, fontWeight = FontWeight.Bold)
                        3 -> SpanStyle(color = ArcCcwLime, fontWeight = FontWeight.Bold)
                        73, 81, 82, 83, 84, 85 -> SpanStyle(color = DrillRose, fontWeight = FontWeight.Bold)
                        80, 98, 99 -> SpanStyle(color = DrillRose.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                        else -> SpanStyle(color = Color(0xFF93C5FD), fontWeight = FontWeight.SemiBold)
                    }
                    'M' -> SpanStyle(color = MCodeViolet, fontWeight = FontWeight.Bold)
                    'T' -> SpanStyle(color = CadEmerald, fontWeight = FontWeight.Bold)
                    'N' -> SpanStyle(color = LineNumberGray)
                    'O' -> SpanStyle(color = CadTextSecondary, fontWeight = FontWeight.Bold)
                    'X', 'U' -> SpanStyle(color = AxisXCoral)
                    'Y', 'V' -> SpanStyle(color = AxisYMint)
                    'Z', 'W' -> SpanStyle(color = AxisZSky)
                    'I', 'J', 'K', 'R' -> SpanStyle(color = ArcParamTeal)
                    'F', 'S', 'P', 'Q' -> SpanStyle(color = FeedSpeedYellow)
                    else -> SpanStyle(color = CadTextPrimary)
                }
                addStyle(style, lineOffset + i, lineOffset + end)
                i = end
            }
            else -> i++
        }
    }
}

private val QuickSnippets = listOf(
    "G00 " to RapidAmber,
    "G01 " to CadCyan,
    "G02 " to ArcCwTeal,
    "G03 " to ArcCcwLime,
    "G81 " to DrillRose,
    "G83 " to DrillRose,
    "X" to AxisXCoral,
    "Y" to AxisYMint,
    "Z" to AxisZSky,
    "I" to ArcParamTeal,
    "J" to ArcParamTeal,
    "R" to ArcParamTeal,
    "F" to FeedSpeedYellow,
    "S" to FeedSpeedYellow,
    "T01 " to CadEmerald,
    "M03 " to MCodeViolet,
    "M30" to MCodeViolet,
)

@Composable
fun NcCodeEditorPanel(
    code: String,
    activeLineIndex: Int,
    diagnostics: List<NcDiagnostic>,
    onCodeChange: (String) -> Unit,
    onJumpToLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(code)) }

    // Keep TextFieldValue synced when external transforms/loads alter code
    LaunchedEffect(code) {
        if (tfv.text != code) {
            val safePos = tfv.selection.start.coerceIn(0, code.length)
            tfv = TextFieldValue(code, selection = TextRange(safePos))
        }
    }

    val lines = remember(code) { code.split('\n') }
    val diagByLine = remember(diagnostics) {
        diagnostics.groupBy { it.lineIndex }
    }
    val visualTransformation = remember { NcVisualTransformation() }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    val monoLineHeight = 20.sp
    val rowHeightDp = 20.dp

    Column(
        modifier = modifier
            .background(CadVoid)
            .fillMaxSize(),
    ) {
        // Quick G-Code Snippet Insertion Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CadPanel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickSnippets.forEach { (snippet, tint) ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CadSurface,
                    border = BorderStroke(1.dp, CadBorder),
                    onClick = {
                        val sel = tfv.selection
                        val start = sel.min.coerceIn(0, tfv.text.length)
                        val end = sel.max.coerceIn(0, tfv.text.length)
                        val updated = tfv.text.substring(0, start) + snippet + tfv.text.substring(end)
                        val newCursor = start + snippet.length
                        tfv = TextFieldValue(updated, TextRange(newCursor))
                        onCodeChange(updated)
                    },
                    modifier = Modifier.testTag("snippet_${snippet.trim()}"),
                ) {
                    Text(
                        text = snippet.trim(),
                        style = MaterialTheme.typography.labelMedium,
                        color = tint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(vScroll),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val x = 56.dp.toPx()
                        drawLine(
                            color = CadBorder,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
            ) {
                // Interactive Line-Number + Active Simulation / Error Gutter
                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .background(CadPanel.copy(alpha = 0.72f))
                        .padding(vertical = 8.dp),
                ) {
                    lines.indices.forEach { lineIdx ->
                        val isSimActive = lineIdx == activeLineIndex
                        val lineDiags = diagByLine[lineIdx]
                        val hasError = lineDiags?.any { it.severity == DiagnosticSeverity.ERROR } == true
                        val hasWarn = lineDiags?.any { it.severity == DiagnosticSeverity.WARNING } == true

                        val bg = when {
                            isSimActive -> CadCyan.copy(alpha = 0.22f)
                            hasError -> CadError.copy(alpha = 0.18f)
                            hasWarn -> CadWarning.copy(alpha = 0.16f)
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
                                    tint = CadCyan,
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

                            Text(
                                text = "${lineIdx + 1}",
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.sp,
                                lineHeight = monoLineHeight,
                                color = if (isSimActive) CadCyan else LineNumberGray,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Syntax-highlighted Code Text Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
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
                            fontSize = 13.sp,
                            lineHeight = monoLineHeight,
                            color = CadTextPrimary,
                        ),
                        cursorBrush = SolidColor(CadCyan),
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
