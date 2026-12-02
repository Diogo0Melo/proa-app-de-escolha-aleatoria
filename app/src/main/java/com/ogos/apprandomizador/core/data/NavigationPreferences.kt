package com.ogos.apprandomizador.core.data

import androidx.compose.runtime.Immutable

@Immutable
data class NavigationPreferences(
    val shortcuts: List<String?>,
    val startupScreen: String
)
