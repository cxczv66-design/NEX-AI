package com.example

import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.AiToolType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun all_twelve_providers_have_models() {
        assertEquals(12, AiProviderId.entries.size)
        AiProviderId.entries.forEach { provider ->
            val models = AiProviderRegistry.defaultModelsFor(provider)
            assertTrue("Expected models for ${provider.displayName}", models.isNotEmpty())
        }
    }

    @Test
    fun gemini_does_not_require_user_key_while_third_party_providers_do() {
        assertFalse(AiProviderId.GEMINI.requiresUserApiKey)
        AiProviderId.entries.filter { it != AiProviderId.GEMINI }.forEach { provider ->
            assertTrue(provider.requiresUserApiKey)
        }
    }

    @Test
    fun all_tools_have_english_and_arabic_labels() {
        AiToolType.entries.forEach { tool ->
            assertTrue(tool.title(false).isNotBlank())
            assertTrue(tool.title(true).isNotBlank())
            assertTrue(tool.subtitle(false).isNotBlank())
            assertTrue(tool.subtitle(true).isNotBlank())
        }
    }
}
