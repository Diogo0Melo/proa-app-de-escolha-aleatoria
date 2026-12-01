package com.ogos.apprandomizador.core.ui.navigation

object Routes {
    const val HOME_RANDOMIZE = "home_randomize"
    const val HOME_SHUFFLE = "home_shuffle"
    const val HOME_FINGERS = "home_fingers"
    const val HOME_MODES = "home_modes"
    const val MODE_ORACLE = "mode_oracle"
    const val MODE_ORACLE_HISTORY = "mode_oracle_history"
    const val MODE_TAROT = "mode_tarot"
    const val MODE_TAROT_HISTORY = "mode_tarot_history"
    const val MODE_AI_SETTINGS = "mode_ai_settings"
    const val SETTINGS_HUB = "settings_hub"
    const val SETTINGS_APPEARANCE = "settings_appearance"
    const val SETTINGS_PRIVACY = "settings_privacy"
    const val SETTINGS_VOICE = "settings_voice"
    const val RANDOMIZE_ROUTE = "randomize_route"
    const val RANDOMIZE_FULL = "randomize_route/{itemID}"
    const val LIST_CREATE = "list_create"
    const val LIST_EDIT = "list_edit/{listId}"

    fun randomizeWithId(id: Long) = "randomize_route/$id"
    fun listEdit(id: Long) = "list_edit/$id"
}
