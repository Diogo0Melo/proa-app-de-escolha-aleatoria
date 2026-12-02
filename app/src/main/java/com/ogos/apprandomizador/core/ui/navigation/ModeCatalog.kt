package com.ogos.apprandomizador.core.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.ui.graphics.vector.ImageVector
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.outcome.ORACLE_MODE_ID

sealed interface ModeIcon {
    data class Drawable(@DrawableRes val resId: Int) : ModeIcon
    data class Vector(val image: ImageVector) : ModeIcon
}

data class ModeEntry(
    val id: String,
    val route: (Routes.Origin) -> Routes.Mode,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ModeIcon,
    val hasUsageStats: Boolean = false
)

object ModeCatalog {
    const val MODES_ID = "modes"

    val entries = listOf(
        ModeEntry("draw", Routes::HomeRandomize, R.string.draw, R.string.mode_draw_description,
            ModeIcon.Drawable(R.drawable.dice_3_svgrepo_com)),
        ModeEntry("shuffle", Routes::HomeShuffle, R.string.shuffle, R.string.mode_shuffle_description,
            ModeIcon.Vector(Icons.Filled.Shuffle)),
        ModeEntry("fingers", Routes::HomeFingers, R.string.fingers, R.string.mode_fingers_description,
            ModeIcon.Vector(Icons.Filled.Fingerprint)),
        ModeEntry(ORACLE_MODE_ID, Routes::Oracle, R.string.mode_oracle, R.string.mode_oracle_description,
            ModeIcon.Drawable(R.drawable.ic_mode_oracle), hasUsageStats = true),
        ModeEntry("tarot", Routes::Tarot, R.string.mode_tarot, R.string.mode_tarot_description,
            ModeIcon.Drawable(R.drawable.ic_mode_tarot), hasUsageStats = true)
    )

    fun find(id: String?): ModeEntry? = entries.firstOrNull { it.id == id }
}
