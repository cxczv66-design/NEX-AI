package com.example

import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.AiToolType
import com.example.ai.ArtifactExtractor
import com.example.ai.ArtifactKind
import com.example.ai.FollowUpSuggestionsParser
import com.example.ai.HttpRetryPolicy
import com.example.ai.LiveSpeechChunker
import com.example.ai.MemoryExtractionParser
import com.example.ai.ResponseTransformMode
import com.example.ai.SpeechMarkdownSanitizer
import com.example.ai.UserMemoryCodec
import com.example.ai.VoicePersona
import com.example.ai.WebCitation
import com.example.ai.WebCitationsCodec
import com.example.ai.WebUrlExtractor
import com.example.data.local.MessageEntity
import com.example.data.local.MessageVersionsCodec
import com.example.ui.localization.stringsForLanguage
import com.example.ui.theme.AccentPreset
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

    @Test
    fun message_versions_codec_preserves_and_switches_versions() {
        val original = MessageEntity(
            id = "m1",
            conversationId = "c1",
            role = "assistant",
            content = "First answer",
            providerId = "gemini",
            modelId = "gemini-4-hydrogen",
            reasoningText = "First step reasoning",
            citationsJson = """[{"title":"Kotlin Docs","url":"https://kotlinlang.org","domain":"kotlinlang.org","snippet":""}]""",
            searchSuggestionsHtml = "<div>chips</div>"
        )
        val withSecond = MessageVersionsCodec.appendVersion(
            existing = original,
            newContent = "Second answer",
            providerId = "gemini",
            modelId = "gemini-3.5-flash-lite",
            reasoningText = "Second step reasoning",
            citationsJson = """[{"title":"Android","url":"https://developer.android.com","domain":"developer.android.com","snippet":""}]""",
            searchSuggestionsHtml = "<div>chips2</div>"
        )
        assertEquals(1, withSecond.activeVersionIndex)
        assertEquals("Second answer", withSecond.content)
        assertEquals("Second step reasoning", withSecond.reasoningText)
        assertEquals("<div>chips2</div>", withSecond.searchSuggestionsHtml)
        assertEquals(2, MessageVersionsCodec.decode(withSecond).size)

        val switchedBack = MessageVersionsCodec.selectVersion(withSecond, 0)
        assertEquals(0, switchedBack.activeVersionIndex)
        assertEquals("First answer", switchedBack.content)
        assertEquals("First step reasoning", switchedBack.reasoningText)
        assertEquals("gemini-4-hydrogen", switchedBack.modelId)
        assertEquals("<div>chips</div>", switchedBack.searchSuggestionsHtml)
        assertEquals("https://kotlinlang.org", WebCitationsCodec.decode(switchedBack.citationsJson).first().url)
    }

    @Test
    fun follow_up_parser_handles_json_and_list_formats() {
        val jsonOut = FollowUpSuggestionsParser.parse(
            """```json
            ["Compare cost", "Show Kotlin code", "Summarize steps"]
            ```""".trimIndent()
        )
        assertEquals(listOf("Compare cost", "Show Kotlin code", "Summarize steps"), jsonOut)

        val bulletOut = FollowUpSuggestionsParser.parse(
            """
            1. Explain how Room migrations work
            2. Add a practical example
            3. Compare with DataStore
            """.trimIndent()
        )
        assertEquals(3, bulletOut.size)
        assertEquals("Explain how Room migrations work", bulletOut.first())
    }

    @Test
    fun transform_modes_have_localized_labels_and_instructions() {
        ResponseTransformMode.entries.forEach { mode ->
            assertTrue(mode.label(false).isNotBlank())
            assertTrue(mode.label(true).isNotBlank())
            assertTrue(mode.instruction(false).isNotBlank())
            assertTrue(mode.instruction(true).isNotBlank())
        }
    }

    @Test
    fun user_memory_codec_deduplicates_caps_and_round_trips() {
        var list = UserMemoryCodec.addFact(emptyList(), "User builds Android apps in Kotlin")
        list = UserMemoryCodec.addFact(list, "  user builds android apps in kotlin! ")
        assertEquals(1, list.size)

        list = UserMemoryCodec.addFact(list, "Prefers concise Arabic responses")
        assertEquals(2, list.size)

        val json = UserMemoryCodec.encode(list)
        val decoded = UserMemoryCodec.decode(json)
        assertEquals(2, decoded.size)
        assertEquals("Prefers concise Arabic responses", decoded[1].fact)

        val removed = UserMemoryCodec.removeFact(decoded, decoded[0].id)
        assertEquals(1, removed.size)
        assertEquals("Prefers concise Arabic responses", removed[0].fact)
    }

    @Test
    fun memory_extraction_parser_handles_empty_array_and_envelope() {
        assertEquals(emptyList<String>(), MemoryExtractionParser.parse("[]"))
        assertEquals(emptyList<String>(), MemoryExtractionParser.parse("```json\n[]\n```"))

        val parsed = MemoryExtractionParser.parse(
            """```json
            ["Works as a senior Godot & Android developer", "Prefers dark UI themes", "Extra third item"]
            ```""".trimIndent()
        )
        assertEquals(2, parsed.size)
        assertEquals("Works as a senior Godot & Android developer", parsed[0])

        val fromEnvelope = MemoryExtractionParser.parse(
            """{"facts":["Building an AI mobile assistant named Nex AI"]}"""
        )
        assertEquals(listOf("Building an AI mobile assistant named Nex AI"), fromEnvelope)
    }

    @Test
    fun web_url_extractor_filters_private_hosts_and_strips_urls() {
        val input = "Summarize https://kotlinlang.org/docs/coroutines-overview.html, ignore http://127.0.0.1:8080/secret and http://192.168.1.10/admin please."
        val urls = WebUrlExtractor.extractUrls(input)
        assertEquals(listOf("https://kotlinlang.org/docs/coroutines-overview.html"), urls)
        assertFalse(WebUrlExtractor.isSafePublicUrl("http://localhost:3000"))
        assertFalse(WebUrlExtractor.isSafePublicUrl("http://172.16.0.5/internal"))
        assertTrue(WebUrlExtractor.isSafePublicUrl("https://developer.android.com/ai"))
        val stripped = WebUrlExtractor.stripUrls("Check https://kotlinlang.org/docs now")
        assertEquals("Check now", stripped)
    }

    @Test
    fun web_extractor_parses_html_and_duckduckgo_redirects() {
        val pageHtml = """
            <html><head><title>Nex &amp; AI Guide</title><script>var secret=1;</script></head>
            <body><nav>Menu</nav><h1>Kotlin Coroutines</h1><p>Structured concurrency &amp; flows.</p></body></html>
        """.trimIndent()
        val (title, body) = WebUrlExtractor.cleanHtmlToText(pageHtml)
        assertEquals("Nex & AI Guide", title)
        assertTrue(body.contains("Kotlin Coroutines"))
        assertTrue(body.contains("Structured concurrency & flows."))
        assertFalse(body.contains("var secret"))

        val ddgHtml = """
            <div class="result">
              <a class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fkotlinlang.org%2Fdocs&amp;rut=123">Kotlin <b>Docs</b></a>
              <a class="result__snippet">Official Kotlin documentation &amp; guides.</a>
            </div>
        """.trimIndent()
        val results = WebUrlExtractor.parseDuckDuckGoHtmlResults(ddgHtml)
        assertEquals(1, results.size)
        assertEquals("https://kotlinlang.org/docs", results[0].url)
        assertEquals("Kotlin Docs", results[0].title)
        assertEquals("kotlinlang.org", results[0].domain)
        assertEquals("Official Kotlin documentation & guides.", results[0].snippet)
    }

    @Test
    fun web_citations_codec_deduplicates_and_round_trips() {
        val raw = listOf(
            WebCitation(title = "", url = "https://developer.android.com/"),
            WebCitation(title = "Android Developers", url = "https://developer.android.com", snippet = "Official docs"),
            WebCitation(title = "Firebase", url = "https://firebase.google.com/docs")
        )
        val encoded = WebCitationsCodec.encode(raw)
        val decoded = WebCitationsCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Android Developers", decoded[0].title)
        assertEquals("Official docs", decoded[0].snippet)
        assertEquals("firebase.google.com", decoded[1].domain)
    }

    @Test
    fun artifact_extractor_classifies_extracts_and_parses_csv_and_mermaid() {
        val md = """
            Here is your dashboard:
            ```html
            <!DOCTYPE html><html><head><title>Sales KPI</title></head><body><h1>42</h1></body></html>
            ```
            And the flow:
            ```mermaid
            graph TD
              A[User Prompt] -->|Web| B[Search Grounding]
              B --> C[Cited Answer]
            ```
            Short inline command:
            ```bash
            echo hi
            ```
        """.trimIndent()

        val artifacts = ArtifactExtractor.extractFromMarkdown(md)
        assertEquals(2, artifacts.size)
        assertEquals(ArtifactKind.HTML, artifacts[0].kind)
        assertEquals("Sales KPI", artifacts[0].title)
        assertEquals("sales_kpi.html", artifacts[0].suggestedFileName)

        assertEquals(ArtifactKind.MERMAID, artifacts[1].kind)
        val mermaidHtml = ArtifactExtractor.buildOfflineMermaidHtml(artifacts[1].content)
        assertTrue(mermaidHtml.contains("<svg"))
        assertTrue(mermaidHtml.contains("User Prompt"))
        assertTrue(mermaidHtml.contains("Search Grounding"))

        val csv = ArtifactExtractor.parseCsv(
            """
            Model,Latency,"Cost, USD"
            Gemini,420ms,"0.00"
            Claude,580ms,"0.02"
            """.trimIndent()
        )
        assertEquals(listOf("Model", "Latency", "Cost, USD"), csv?.headers)
        assertEquals(2, csv?.rows?.size)
        assertEquals("0.02", csv?.rows?.get(1)?.get(2))
    }

    @Test
    fun http_retry_policy_handles_status_codes_and_retry_after() {
        assertTrue(HttpRetryPolicy.isRetryableStatus(429))
        assertTrue(HttpRetryPolicy.isRetryableStatus(503))
        assertFalse(HttpRetryPolicy.isRetryableStatus(401))
        assertFalse(HttpRetryPolicy.isRetryableStatus(400))

        assertEquals(3000L, HttpRetryPolicy.parseRetryAfterMs("3"))
        assertEquals(10_000L, HttpRetryPolicy.parseRetryAfterMs("60"))
        assertEquals(700L, HttpRetryPolicy.computeBackoffDelayMs(0))
        assertEquals(1400L, HttpRetryPolicy.computeBackoffDelayMs(1))
        assertEquals(5000L, HttpRetryPolicy.computeBackoffDelayMs(0, retryAfterHeader = "5"))
    }

    @Test
    fun speech_markdown_sanitizer_strips_formatting_and_code_blocks() {
        val raw = """
            ### Summary
            Use **Kotlin Coroutines** [Docs](https://kotlinlang.org/docs) [1].
            ```kotlin
            fun test() = Unit
            ```
            See https://example.com/path for details.
        """.trimIndent()
        val spokenEn = SpeechMarkdownSanitizer.sanitizeForSpeech(raw)
        assertFalse(spokenEn.contains("###"))
        assertFalse(spokenEn.contains("**"))
        assertFalse(spokenEn.contains("fun test()"))
        assertFalse(spokenEn.contains("https://"))
        assertTrue(spokenEn.contains("Kotlin Coroutines Docs"))
        assertTrue(spokenEn.contains("Code snippet omitted."))

        val rawAr = "### الحل\nاستخدم **ميزة البحث** [2]\n```json\n{\"ok\":true}\n```"
        val spokenAr = SpeechMarkdownSanitizer.sanitizeForSpeech(rawAr, isArabicFallback = true)
        assertTrue(SpeechMarkdownSanitizer.containsArabic(spokenAr))
        assertTrue(spokenAr.contains("مقتطف برمجي."))
        assertFalse(spokenAr.contains("**"))
    }

    @Test
    fun live_speech_chunker_emits_sentences_incrementally_and_protects_code_fences() {
        val chunker = LiveSpeechChunker(isArabicFallback = false, minSentenceChars = 20)

        val d1 = "The value of pi is 3.14 and the speed is steady"
        assertEquals(emptyList<String>(), chunker.pushDelta(d1))

        val d2 = "$d1 in this system. Next sentence continues here"
        val firstBatch = chunker.pushDelta(d2)
        assertEquals(1, firstBatch.size)
        assertEquals("The value of pi is 3.14 and the speed is steady in this system.", firstBatch[0])

        // Unclosed code fence must pause emission until closed
        val d3 = "$d2\n```kotlin\nval x = 10."
        assertEquals(emptyList<String>(), chunker.pushDelta(d3))

        val d4 = "$d3\n```\nAll systems are ready now!"
        val tail = chunker.flushRemaining(d4)
        assertEquals(1, tail.size)
        assertTrue(tail[0].contains("Code snippet omitted."))
        assertTrue(tail[0].contains("All systems are ready now!"))

        // Arabic chunker + persona lookup
        val arChunker = LiveSpeechChunker(isArabicFallback = true, minSentenceChars = 15)
        val arOut = arChunker.pushDelta("مرحباً بك في نيكس الذكي، كيف أساعدك؟ أخبرني الآن")
        assertEquals(1, arOut.size)
        assertTrue(arOut[0].contains("كيف أساعدك؟"))

        assertEquals(VoicePersona.EMBER, VoicePersona.fromId("ember"))
        assertEquals(VoicePersona.SOL, VoicePersona.fromId("unknown_id"))
    }

    @Test
    fun accent_preset_resolves_all_presets_and_defaults_to_orange() {
        assertEquals(AccentPreset.ORANGE, AccentPreset.fromId("orange"))
        assertEquals(AccentPreset.AMBER, AccentPreset.fromId("amber"))
        assertEquals(AccentPreset.GREEN, AccentPreset.fromId("green"))
        assertEquals(AccentPreset.BLUE, AccentPreset.fromId("blue"))
        assertEquals(AccentPreset.PLUM, AccentPreset.fromId("plum"))
        assertEquals(AccentPreset.ORANGE, AccentPreset.fromId("nonexistent"))
    }

    @Test
    fun localization_resolves_all_six_languages_without_blank_clon_strings() {
        val codes = listOf("en", "ar", "fr", "es", "de", "tr")
        codes.forEach { code ->
            val s = stringsForLanguage(code)
            assertEquals("Clon ai", s.brandName)
            assertTrue("Missing hero greeting for $code", s.emptyHeroGreeting.isNotBlank())
            assertTrue("Missing settings title for $code", s.settingsTitle.isNotBlank())
            assertTrue("Missing camera label for $code", s.cameraMenuLabel.isNotBlank())
            assertTrue("Missing log out label for $code", s.logOutLabel.isNotBlank())
        }
        assertTrue(stringsForLanguage("ar").isArabic)
        assertFalse(stringsForLanguage("fr").isArabic)
    }
}
