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
        // Exposes the Compose testTags in the main window as Android resource ids, so UI Automator, Maestro and
        // accessibility tooling find the same nodes the Compose tests use. Dialogs and menus are separate
        // windows and keep their tags Compose-only. No visual effect.
        setContent { VActiveApp(modifier = Modifier.semantics { testTagsAsResourceId = true }) }
    }
}
