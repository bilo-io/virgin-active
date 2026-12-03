package com.bilo.vactive.android.e2e

import android.graphics.Bitmap
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.Description
import java.io.File

/**
 * Saves what the device showed when a test failed: a full-screen PNG from `UiAutomation` (dialogs and system UI
 * included, unlike a Compose `captureToImage`). It goes to AGP's additional test output directory, which
 * `connectedDebugAndroidTest` pulls into `androidApp/build/outputs/connected_android_test_additional_output/`,
 * or to the app's external files when that directory isn't set.
 */
object FailureScreenshot {
    private const val TAG = "E2eFailure"
    private const val PNG_QUALITY = 100

    fun capture(description: Description) {
        runCatching {
            val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
            val file = File(outputDir(), "${description.testClass.simpleName}.${description.methodName}.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
            Log.e(TAG, "Failure screenshot: ${file.absolutePath}")
        }.onFailure { Log.w(TAG, "Could not save a failure screenshot", it) }
    }

    private fun outputDir(): File {
        val additional = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val dir =
            additional?.let(::File)
                ?: File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "e2e")
        dir.mkdirs()
        return dir
    }
}
