package com.bilo.vactive.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.home_open_sample_class
import com.bilo.vactive.resources.home_placeholder
import org.jetbrains.compose.resources.stringResource

private const val SAMPLE_CLUB_ID = "sample-club"
private const val SAMPLE_CLASS_ID = "sample-class"

/** Placeholder: F2 renders the server-driven manifest here. The button only exercises the ClassDetails route. */
@Composable
fun HomeScreen(
    onOpenClass: (clubId: String, classId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.home_placeholder),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedButton(onClick = { onOpenClass(SAMPLE_CLUB_ID, SAMPLE_CLASS_ID) }) {
            Text(stringResource(Res.string.home_open_sample_class))
        }
    }
}
