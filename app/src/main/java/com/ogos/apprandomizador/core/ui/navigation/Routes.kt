package com.ogos.apprandomizador.core.ui.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object Routes {
    sealed interface Mode

    @Serializable
    @SerialName("home_randomize")
    data object HomeRandomize

    @Serializable
    @SerialName("home_shuffle")
    data object HomeShuffle

    @Serializable
    @SerialName("home_fingers")
    data object HomeFingers

    @Serializable
    @SerialName("home_modes")
    data object HomeModes

    @Serializable
    @SerialName("mode_oracle")
    data object Oracle : Mode

    @Serializable
    @SerialName("mode_oracle_history")
    data object OracleHistory

    @Serializable
    @SerialName("mode_tarot")
    data object Tarot : Mode

    @Serializable
    @SerialName("mode_tarot_history")
    data object TarotHistory

    @Serializable
    @SerialName("mode_ai_settings")
    data object AiSettings

    @Serializable
    @SerialName("settings_hub")
    data object SettingsHub

    @Serializable
    @SerialName("settings_appearance")
    data object SettingsAppearance

    @Serializable
    @SerialName("settings_privacy")
    data object SettingsPrivacy

    @Serializable
    @SerialName("settings_voice")
    data object SettingsVoice

    @Serializable
    @SerialName("randomize_route")
    data class Randomize(val itemID: Long)

    @Serializable
    @SerialName("list_create")
    data object ListCreate

    @Serializable
    @SerialName("list_edit")
    data class ListEdit(val listId: Long)
}
