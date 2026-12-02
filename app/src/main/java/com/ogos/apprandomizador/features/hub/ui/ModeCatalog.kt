package com.ogos.apprandomizador.features.hub.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.outcome.ORACLE_MODE_ID
import com.ogos.apprandomizador.core.ui.navigation.Routes

data class ModeEntry(
    val id: String,
    val route: Routes.Mode,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    @DrawableRes val iconRes: Int
)

object ModeCatalog {
    val entries = listOf(
        ModeEntry(
            id = ORACLE_MODE_ID,
            route = Routes.Oracle,
            titleRes = R.string.mode_oracle,
            descriptionRes = R.string.mode_oracle_description,
            iconRes = R.drawable.ic_mode_oracle
        ),
        ModeEntry(
            id = "tarot",
            route = Routes.Tarot,
            titleRes = R.string.mode_tarot,
            descriptionRes = R.string.mode_tarot_description,
            iconRes = R.drawable.ic_mode_tarot
        )
    )
}
