package com.bilo.vactive.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.timetable_placeholder
import com.bilo.vactive.resources.timetable_title
import org.jetbrains.compose.resources.stringResource

/** Placeholder: F5 renders the weekly timetable with the day filter here. */
@Composable
fun TimetableScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.timetable_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(Res.string.timetable_placeholder),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
