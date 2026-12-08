package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `clon ai splash auth chat composer drawer account and all settings routes work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Clon ai", context.getString(R.string.app_name))

        assertTrue("Expected FirebaseApp to be initialized", FirebaseApp.getApps(context).isNotEmpty())
        val webClientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        assertTrue("Expected default_web_client_id resource to exist", webClientIdRes != 0)
        assertTrue(context.getString(webClientIdRes).isNotBlank())

        // 1. Splash -> Auth screen
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clon_auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_google_signin_btn").performScrollTo().assertIsDisplayed()

        // Toggle Sign Up form and back
        composeRule.onNodeWithTag("auth_mode_toggle_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_name_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_mode_toggle_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Continue without account to Chat
        composeRule.onNodeWithTag("onboarding_skip_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 2. Chat Hero & '+' 2x3 Action Menu
        composeRule.onNodeWithTag("chat_empty_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_model_switcher").assertIsDisplayed()
        composeRule.onNodeWithTag("ask_smarter_input").assertIsDisplayed()

        composeRule.onNodeWithTag("composer_plus_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("composer_plus_popover").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_camera_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("composer_web_search_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("composer_attach_image_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_create_image_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("composer_attach_file_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_analyze_code_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("composer_deep_think_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_live_voice_btn").assertIsDisplayed()

        // Toggle Create Image mode and close popover
        composeRule.onNodeWithTag("menu_create_image_btn").performClick()
        composeRule.waitForIdle()

        // 3. Open Drawer -> Projects -> Back
        composeRule.onNodeWithTag("chat_menu_drawer_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clon_navigation_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_projects_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tools_space_designer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_empty_hero").assertIsDisplayed()

        // 4. Open Drawer -> Library & Bookmarks -> Back
        composeRule.onNodeWithTag("chat_menu_drawer_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_library_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_menu_drawer_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_bookmarks_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bookmarks_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // 5. Open Drawer -> Account -> Close
        composeRule.onNodeWithTag("chat_menu_drawer_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_account_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_signout_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("account_close_btn").performClick()
        composeRule.waitForIdle()

        // 6. Open Drawer -> Settings -> Every Settings Sub-screen -> Back to Chat
        composeRule.onNodeWithTag("chat_menu_drawer_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_home_screen").assertIsDisplayed()

        // General
        composeRule.onNodeWithTag("settings_row_general").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("general_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // Appearance (also test clicking an accent preset)
        composeRule.onNodeWithTag("settings_row_appearance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("accent_swatch_blue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accent_swatch_orange").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // Language
        composeRule.onNodeWithTag("settings_row_language").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // Data Controls
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_row_data_controls"))
        composeRule.onNodeWithTag("settings_row_data_controls").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("data_controls_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // Help & Support
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_row_help_support"))
        composeRule.onNodeWithTag("settings_row_help_support").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("help_support_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // About
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_row_about"))
        composeRule.onNodeWithTag("settings_row_about").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()

        // Close Settings back to Chat
        composeRule.onNodeWithTag("settings_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_empty_hero").assertIsDisplayed()
    }
}
