package com.example.ui

import android.content.Context
import android.content.SharedPreferences

enum class CncColorTheme(
    val displayName: String,
    val isLightEditor: Boolean,
) {
    INDUSTRIAL_CYAN("Endüstriyel Koyu (Cyan)", false),
    CIMCO_CLASSIC("CIMCO Klasik (Açık Editör)", true),
    AMBER_NIGHT("Amber Gece (Yüksek Kontrast)", false),
    EMERALD_PRO("Zümrüt Atölye", false),
}

data class UiAppearanceSettings(
    val colorTheme: CncColorTheme = CncColorTheme.INDUSTRIAL_CYAN,
    val editorFontSizeSp: Int = 13,
    val showLineNumbers: Boolean = true,
    val autoScrollActiveLine: Boolean = true,
    val highlightActiveLine: Boolean = true,
    val toolpathStrokeScale: Float = 1.0f,
    val showGridAndStock: Boolean = true,
    val showAxes: Boolean = true,
    val colorByToolNumber: Boolean = true,
)

class UiPreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("ozfe_cnc_ui_prefs", Context.MODE_PRIVATE)

    fun load(): UiAppearanceSettings {
        val themeName = prefs.getString("color_theme", CncColorTheme.INDUSTRIAL_CYAN.name)
        val theme = CncColorTheme.entries.firstOrNull { it.name == themeName } ?: CncColorTheme.INDUSTRIAL_CYAN
        return UiAppearanceSettings(
            colorTheme = theme,
            editorFontSizeSp = prefs.getInt("editor_font_sp", 13).coerceIn(11, 18),
            showLineNumbers = prefs.getBoolean("show_line_numbers", true),
            autoScrollActiveLine = prefs.getBoolean("auto_scroll_active_line", true),
            highlightActiveLine = prefs.getBoolean("highlight_active_line", true),
            toolpathStrokeScale = prefs.getFloat("toolpath_stroke_scale", 1.0f).coerceIn(0.6f, 1.8f),
            showGridAndStock = prefs.getBoolean("show_grid_stock", true),
            showAxes = prefs.getBoolean("show_axes", true),
            colorByToolNumber = prefs.getBoolean("color_by_tool", true),
        )
    }

    fun save(s: UiAppearanceSettings) {
        prefs.edit()
            .putString("color_theme", s.colorTheme.name)
            .putInt("editor_font_sp", s.editorFontSizeSp)
            .putBoolean("show_line_numbers", s.showLineNumbers)
            .putBoolean("auto_scroll_active_line", s.autoScrollActiveLine)
            .putBoolean("highlight_active_line", s.highlightActiveLine)
            .putFloat("toolpath_stroke_scale", s.toolpathStrokeScale)
            .putBoolean("show_grid_stock", s.showGridAndStock)
            .putBoolean("show_axes", s.showAxes)
            .putBoolean("color_by_tool", s.colorByToolNumber)
            .apply()
    }
}
