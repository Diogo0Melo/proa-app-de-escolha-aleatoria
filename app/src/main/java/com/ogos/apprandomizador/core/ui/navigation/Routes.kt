package com.ogos.apprandomizador.core.ui.navigation

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object Routes {
    // Navigation resolves enum arguments by class name at runtime.
    @Keep
    enum class Origin { TAB, CATALOG }

    sealed interface Mode {
        val origin: Origin
    }

    @Serializable
    @SerialName("home_randomize")
    data class HomeRandomize(override val origin: Origin) : Mode

    @Serializable
    @SerialName("home_shuffle")
    data class HomeShuffle(override val origin: Origin) : Mode

    @Serializable
    @SerialName("home_fingers")
    data class HomeFingers(override val origin: Origin) : Mode

    @Serializable
    @SerialName("home_modes")
    data object HomeModes

    @Serializable
    @SerialName("mode_oracle")
    data class Oracle(override val origin: Origin) : Mode

    @Serializable
    @SerialName("mode_oracle_history")
    data object OracleHistory

    @Serializable
    @SerialName("mode_tarot")
    data class Tarot(override val origin: Origin) : Mode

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
    @SerialName("settings_visibility")
    data object SettingsVisibility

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

    @Serializable
    @SerialName("settings_navigation")
    data object SettingsNavigation
}
