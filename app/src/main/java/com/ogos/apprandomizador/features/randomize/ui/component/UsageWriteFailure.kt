package com.ogos.apprandomizador.features.randomize.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.features.randomize.ui.RandomizeViewModel

@Composable
internal fun UsageWriteFailure(viewModel: RandomizeViewModel) {
    val failed by viewModel.writeFailed.collectAsStateWithLifecycle()
    if (failed) AlertDialog(
        onDismissRequest = viewModel::dismissWriteFailure,
        title = { Text(stringResource(R.string.usage_write_failed_title)) },
        text = { Text(stringResource(R.string.usage_write_failed_body)) },
        confirmButton = {
            TextButton(onClick = viewModel::dismissWriteFailure) { Text(stringResource(R.string.close)) }
        }
    )
}
