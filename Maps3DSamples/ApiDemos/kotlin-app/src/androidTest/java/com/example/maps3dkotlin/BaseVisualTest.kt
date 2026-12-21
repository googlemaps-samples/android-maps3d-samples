/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.maps3dkotlin

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.maps.android.testing.visual.GeminiVisualTestHelper
import org.junit.Assert.assertTrue
import java.io.File

/**
 * Base class for visual tests in Kotlin app.
 * Provides common setup, screenshot capture, and map rendering wait utilities.
 */
abstract class BaseVisualTest {

    protected val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val uiDevice: UiDevice = UiDevice.getInstance(instrumentation)
    protected val context: Context = instrumentation.targetContext
    protected val geminiModel: String =
        listOf(
            InstrumentationRegistry.getArguments().getString("GEMINI_MODEL"),
            BuildConfig.GEMINI_MODEL,
        ).firstOrNull { !it.isNullOrBlank() }?.trim()
            ?: GeminiVisualTestHelper.DEFAULT_FALLBACK_MODEL
    protected val helper = GeminiVisualTestHelper(preferredModel = geminiModel)

    protected val geminiApiKey: String by lazy {
        val key = BuildConfig.GEMINI_API_KEY
        assertTrue(
            "GEMINI_API_KEY is not set in secrets.properties. Please add GEMINI_API_KEY=YOUR_API_KEY to your secrets.properties file.",
            key != "YOUR_GEMINI_API_KEY"
        )
        key
    }

    /**
     * Captures a screenshot and saves it to the device's files directory.
     *
     * @param filename The name of the screenshot file.
     * @return The captured screenshot as a Bitmap.
     */
    protected fun captureScreenshot(filename: String = "screenshot_${System.currentTimeMillis()}.png"): Bitmap {
        val screenshotFile = File(context.filesDir, filename)
        val screenshotTaken = uiDevice.takeScreenshot(screenshotFile)
        assertTrue("Failed to take screenshot: $filename", screenshotTaken)

        val bitmap = BitmapFactory.decodeFile(screenshotFile.absolutePath)
        assertTrue("Failed to decode screenshot file: $filename", bitmap != null)

        println("Screenshot saved to device: ${screenshotFile.absolutePath}")
        println("To pull: adb pull ${screenshotFile.absolutePath}")

        return bitmap
    }

    /**
     * Waits for the map to render by looking for the "MapSteady" description.
     *
     * @param timeoutSeconds The maximum time to wait in seconds.
     */
    protected fun waitForMapRendering(timeoutSeconds: Long = 30) {
        Log.i("BaseVisualTest", "Waiting up to ${timeoutSeconds}s for map to become steady...")
        val steady = uiDevice.wait(Until.hasObject(By.desc("MapSteady")), timeoutSeconds * 1000)
        if (!steady) {
            Log.w("BaseVisualTest", "Map did not report MapSteady within ${timeoutSeconds}s; proceeding with capture.")
        }
    }
}
