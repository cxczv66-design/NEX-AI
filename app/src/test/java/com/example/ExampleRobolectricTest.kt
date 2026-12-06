package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
    fun `app name and onboarding to dashboard to chat flow works`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nex AI", appName)

        // Verify FirebaseApp and Google Sign-In web client ID are initialized from google-services.json
        assertTrue("Expected FirebaseApp to be initialized", FirebaseApp.getApps(context).isNotEmpty())
        val webClientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        assertTrue("Expected default_web_client_id resource to exist", webClientIdRes != 0)
        assertTrue(context.getString(webClientIdRes).isNotBlank())

        // Onboarding screen renders Google Sign-In, Continue, and Skip
        composeRule.onNodeWithTag("onboarding_google_signin_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_continue_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_continue_btn").performClick()

        // Dashboard renders AI Space Designer Pro card and bottom nav
        composeRule.onNodeWithTag("space_designer_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_chat").assertIsDisplayed().performClick()

        // Chat screen renders Ask Smarter input and model switcher
        composeRule.onNodeWithTag("chat_model_switcher").assertIsDisplayed()
        composeRule.onNodeWithTag("ask_smarter_input").assertIsDisplayed()
    }
}
