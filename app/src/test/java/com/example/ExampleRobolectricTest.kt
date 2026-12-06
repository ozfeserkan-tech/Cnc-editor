package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ozfe CNC", appName)
    }

    @Test
    fun `main activity launches and exercises editor pulldowns, appearance settings, and expanded machines`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("machine_selector_pill").assertExists()
        composeRule.onNodeWithTag("sim_play_pause").assertExists()
        composeRule.onNodeWithTag("nc_code_editor_input").assertExists()

        // Test editor pulldown menus (Edit -> Renumber)
        composeRule.onNodeWithTag("editor_menu_edit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_renumber").performClick()
        composeRule.waitForIdle()

        // Test simulator step & reset
        composeRule.onNodeWithTag("sim_reset").performClick()
        composeRule.onNodeWithTag("sim_step_forward").performClick()
        composeRule.onNodeWithTag("sim_show_all").performClick()

        // Test UI Appearance settings sheet
        composeRule.onNodeWithTag("action_ui_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_CIMCO_CLASSIC").performClick()
        composeRule.onNodeWithTag("theme_INDUSTRIAL_CYAN").performClick()

        // Test expanded Machine & Controller sheet (Fadal, Mazak, Robodrill)
        composeRule.onNodeWithTag("machine_selector_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialect_FADAL_CNC88").performClick()
        composeRule.onNodeWithTag("dialect_FANUC_ROBODRILL").performClick()
    }
}
