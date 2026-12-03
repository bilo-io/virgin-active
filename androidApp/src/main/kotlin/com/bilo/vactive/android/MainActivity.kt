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
        // Debug builds expose the Compose testTags in the main window as Android resource ids, so UI Automator and
        // Maestro find the same nodes the Compose tests use. Dialogs and menus are separate windows and keep their
        // tags Compose-only. Release builds don't leak internal tags to accessibility services. No visual effect.
        val rootModifier = if (BuildConfig.DEBUG) Modifier.semantics { testTagsAsResourceId = true } else Modifier
        setContent { VActiveApp(modifier = rootModifier) }
    }
}
