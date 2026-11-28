package com.bilo.vactive

import androidx.compose.ui.window.ComposeUIViewController
import com.bilo.vactive.app.VActiveApp
import platform.UIKit.UIViewController

/** Entry point for SwiftUI (`ContentView.swift`). */
@Suppress("FunctionName", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController = ComposeUIViewController { VActiveApp() }
