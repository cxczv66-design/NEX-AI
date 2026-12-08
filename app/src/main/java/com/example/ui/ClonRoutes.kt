package com.example.ui

import com.example.ai.AiToolType

sealed interface NexRoute {
    data object Splash : NexRoute
    data object Onboarding : NexRoute
    data object Chat : NexRoute
    data object Tools : NexRoute
    data object Library : NexRoute
    data object Bookmarks : NexRoute
    data class ToolWorkspace(val tool: AiToolType) : NexRoute
    data object ModelArena : NexRoute
    data object ProvidersSettings : NexRoute
    data object Settings : NexRoute
    data object GeneralSettings : NexRoute
    data object AppearanceSettings : NexRoute
    data object LanguageSettings : NexRoute
    data object DataControls : NexRoute
    data object HelpSupport : NexRoute
    data object About : NexRoute
    data object Account : NexRoute
}
