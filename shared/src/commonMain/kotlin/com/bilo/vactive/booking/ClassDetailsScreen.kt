package com.bilo.vactive.booking

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.class_details_placeholder
import com.bilo.vactive.resources.class_details_title
import com.bilo.vactive.resources.ic_arrow_back
import com.bilo.vactive.resources.navigate_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Placeholder: F3 shows the class, its booking state and the book / waitlist / cancel actions here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailsScreen(
    clubId: String,
    classId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.class_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Text(
            text = stringResource(Res.string.class_details_placeholder, clubId, classId),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(innerPadding).padding(16.dp),
        )
    }
}
