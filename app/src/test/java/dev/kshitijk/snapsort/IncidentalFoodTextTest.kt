package dev.kshitijk.snapsort

import dev.kshitijk.snapsort.classifier.ScreenshotClassifier
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ProcessingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentalFoodTextTest {

    @Test
    fun incidentalFoodText() {
        val cases = mapOf(
            "Screen time Most used app categories Shopping Food" to Categories.OTHER,
            "Food court Searching cab drivers in your orbit" to Categories.TRAVEL,
            "Tea coffee biscuits grooming juices cereals up to 40% off" to Categories.SHOPPING
        )
        cases.forEach { (text, expected) -> assertEquals(expected, ScreenshotClassifier.classifyText(text).category) }
    }
}
