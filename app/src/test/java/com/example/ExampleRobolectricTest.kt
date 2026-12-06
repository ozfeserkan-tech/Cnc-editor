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
        assertEquals("CNC SimPro", appName)
    }

    @Test
    fun `main activity launches and exercises simulator, editor, tools, and machine settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("machine_selector_pill").assertExists()
        composeRule.onNodeWithTag("sim_play_pause").assertExists()
        composeRule.onNodeWithTag("nc_code_editor_input").assertExists()

        // Test camera zoom & presets
        composeRule.onNodeWithTag("cam_zoom_in").performClick()
        composeRule.onNodeWithTag("cam_top").performClick()
        composeRule.onNodeWithTag("cam_iso").performClick()

        // Test simulator step & reset
        composeRule.onNodeWithTag("sim_reset").performClick()
        composeRule.onNodeWithTag("sim_step_forward").performClick()
        composeRule.onNodeWithTag("sim_show_all").performClick()

        // Test switching tabs
        composeRule.onNodeWithTag("tab_issues").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_sim_3d").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_editor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_split").performClick()
        composeRule.waitForIdle()

        // Test NC Quick Tools sheet
        composeRule.onNodeWithTag("action_nc_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_renumber").performClick()
        composeRule.waitForIdle()

        // Test Machine & Controller sheet
        composeRule.onNodeWithTag("machine_selector_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("machine_LATHE_2AXIS").performClick()
        composeRule.onNodeWithTag("machine_MILL_3AXIS").performClick()
    }
}
