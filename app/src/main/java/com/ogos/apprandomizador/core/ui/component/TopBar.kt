package com.ogos.apprandomizador.core.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ogos.apprandomizador.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(state: TopBarState) {
    TopAppBar(
        title = {
            Text(
                text = state.title?.takeIf { it.isNotBlank() } ?: stringResource(state.titleRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (state.showBackButton) {
                IconButton(onClick = state.onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back)
                    )
                }
            }
        },
        actions = {
            state.actions.forEach { action ->
                IconButton(onClick = action.onClick, enabled = action.enabled) {
                    Icon(
                        imageVector = action.iconImageVector,
                        contentDescription = stringResource(action.contentDescriptionRes)
                    )
                }
            }
        }
    )
}
