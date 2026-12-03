package com.ogos.apprandomizador.core.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.core.ui.navigation.ModeEntry
import com.ogos.apprandomizador.core.ui.navigation.ModeIcon

@Composable
fun CatalogModeIcon(
    mode: ModeEntry,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val iconModifier = modifier.size(24.dp)
    when (val icon = mode.icon) {
        is ModeIcon.Drawable -> Icon(painterResource(icon.resId), null, iconModifier, tint)
        is ModeIcon.Vector -> Icon(icon.image, null, iconModifier, tint)
    }
}
