package com.devbehindyou.atomicfilemanager

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import java.io.File

internal fun requireRevampVisualEmulator() {
    assumeTrue(InstrumentationRegistry.getArguments().getString("captureAtomicFileOptions") == "true")
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val emulatorCheck = instrumentation.uiAutomation.executeShellCommand("getprop ro.kernel.qemu")
    val isEmulator =
        ParcelFileDescriptor.AutoCloseInputStream(emulatorCheck).bufferedReader().use {
            it.readText().trim() == "1"
        }
    assumeTrue(isEmulator)
}

internal fun captureRevampVisual(
    name: String,
    config: Configuration,
    node: SemanticsNodeInteraction? = null,
    crop: String = "surface",
) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val destination = File(instrumentation.targetContext.filesDir, "atomic-file-options-visual")
    check(destination.isDirectory || destination.mkdir())
    // Synchronize the composed pixels before taking the display screenshot.
    node?.captureToImage()?.asAndroidBitmap()?.let { rendered ->
        writeRevampBitmap(rendered, File(destination, "$name-$crop.png"))
    }
    val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
    val details =
        listOf(
            "widthDp=${config.screenWidthDp}",
            "heightDp=${config.screenHeightDp}",
            "densityDpi=${config.densityDpi}",
            "fontScale=${config.fontScale}",
            "orientation=${config.orientation}",
            "uiMode=${config.uiMode}",
            "bitmapPx=${bitmap.width}x${bitmap.height}",
        )
    writeRevampBitmap(bitmap, File(destination, "$name.png"))
    File(destination, "$name.txt").writeText(details.joinToString("\n", postfix = "\n"))
}

private fun writeRevampBitmap(
    bitmap: Bitmap,
    file: File,
) {
    try {
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    } finally {
        bitmap.recycle()
    }
}
