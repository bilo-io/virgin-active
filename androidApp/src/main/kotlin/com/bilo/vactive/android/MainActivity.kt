package com.bilo.vactive.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bilo.vactive.app.VActiveApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Exposes every Compose testTag as an Android resource id, so UI Automator, Maestro and
        // accessibility tooling can find the same nodes the Compose tests use. No visual effect.
        setContent { VActiveApp(modifier = Modifier.semantics { testTagsAsResourceId = true }) }
    }
}
