package com.ogos.apprandomizador.features.randomize.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.features.randomize.ui.RandomizeViewModel
import com.ogos.apprandomizador.features.randomize.ui.component.ListCollection

@Composable
fun HomeRandomizeViewRoute(
    onNavigateToActive: (index: Long) -> Unit,
    viewModel: RandomizeViewModel,
    modifier: Modifier = Modifier,
    onEditList: (Long) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
) {
    val allItemsList = viewModel.getAllItems().collectAsStateWithLifecycle(initialValue = emptyList()).value
    ListCollection(
        onNavigateToActive = onNavigateToActive,
        modifier = modifier,
        allItemsList = allItemsList,
        onEdit = onEditList,
        bottomContentPadding = bottomContentPadding,
    )
}
