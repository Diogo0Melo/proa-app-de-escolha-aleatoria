package com.ogos.apprandomizador.core.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.ui.graphics.Color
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
    val dockAccent: Color,
    val hasUsageStats: Boolean = false
)

object ModeCatalog {
    const val MODES_ID = "modes"

    val entries = listOf(
        ModeEntry("draw", Routes::HomeRandomize, R.string.draw, R.string.mode_draw_description,
            ModeIcon.Drawable(R.drawable.dice_3_svgrepo_com), dockAccent = Color(0xFFBB78EF)),
        ModeEntry("shuffle", Routes::HomeShuffle, R.string.shuffle, R.string.mode_shuffle_description,
            ModeIcon.Vector(Icons.Filled.Shuffle), dockAccent = Color(0xFF36DCCB)),
        ModeEntry("fingers", Routes::HomeFingers, R.string.fingers, R.string.mode_fingers_description,
            ModeIcon.Vector(Icons.Filled.Fingerprint), dockAccent = Color(0xFF9A9AFF)),
        ModeEntry(ORACLE_MODE_ID, Routes::Oracle, R.string.mode_oracle, R.string.mode_oracle_description,
            ModeIcon.Drawable(R.drawable.ic_mode_oracle), dockAccent = Color(0xFFF08DBB), hasUsageStats = true),
        ModeEntry("tarot", Routes::Tarot, R.string.mode_tarot, R.string.mode_tarot_description,
            ModeIcon.Drawable(R.drawable.ic_mode_tarot), dockAccent = Color(0xFFFFAA77), hasUsageStats = true)
    )

    fun find(id: String?): ModeEntry? = entries.firstOrNull { it.id == id }
}
