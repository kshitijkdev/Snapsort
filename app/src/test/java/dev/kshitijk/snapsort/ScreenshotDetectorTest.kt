package dev.kshitijk.snapsort

import dev.kshitijk.snapsort.scanner.ScreenshotDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotDetectorTest {

    @Test
    fun testScreenshotFileNamesAndPaths() {
        assertTrue(ScreenshotDetector.isScreenshot("Screenshot_20261212_120000.png", "Pictures/Screenshots", "/sdcard/Pictures/Screenshots/Screenshot_20261212_120000.png"))
        assertTrue(ScreenshotDetector.isScreenshot("screen_capture_123.jpg", "DCIM/Screenshots", "/sdcard/DCIM/Screenshots/screen_capture_123.jpg"))
        assertTrue(ScreenshotDetector.isScreenshot("20261212_001600.png", "Pictures/Screenshots", "/sdcard/Pictures/Screenshots/20261212_001600.png"))
        assertTrue(ScreenshotDetector.isScreenshot("scrnshot_test.png", null, "/storage/emulated/0/screencap/scrnshot_test.png"))
    }

    @Test
    fun testNegativeNonScreenshotFiles() {
        assertFalse(ScreenshotDetector.isScreenshot("IMG_20261212_120000.jpg", "DCIM/Camera", "/sdcard/DCIM/Camera/IMG_20261212_120000.jpg"))
        assertFalse(ScreenshotDetector.isScreenshot("document_download.pdf", "Download", "/sdcard/Download/document_download.pdf"))
        assertFalse(ScreenshotDetector.isScreenshot("vacation_photo.png", "Pictures", "/sdcard/Pictures/vacation_photo.png"))
    }
}
