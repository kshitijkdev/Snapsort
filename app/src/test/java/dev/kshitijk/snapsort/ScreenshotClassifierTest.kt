package dev.kshitijk.snapsort

import dev.kshitijk.snapsort.classifier.ScreenshotClassifier
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ProcessingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotClassifierTest {

    @Test
    fun testMedicalClassification() {
        val result = ScreenshotClassifier.classifyText("Hospital Report Dr. Smith Prescription 500mg Amoxicillin Dosage 1 tablet daily")
        assertEquals(Categories.MEDICAL, result.category)
        assertTrue(result.tags.contains("Prescription"))
    }

    @Test
    fun testFinanceClassification() {
        val result = ScreenshotClassifier.classifyText("UPI Payment Successful Paid $45.00 Total Amount Credit Card Transaction ID 98765")
        assertEquals(Categories.FINANCE, result.category)
        assertTrue(result.tags.contains("Receipt"))
    }

    @Test
    fun testShoppingClassification() {
        val result = ScreenshotClassifier.classifyText("Amazon Order Summary Subtotal $29.99 Shipping Free Add to Cart Buy Now")
        assertEquals(Categories.SHOPPING, result.category)
    }

    @Test
    fun testFoodClassification() {
        val result = ScreenshotClassifier.classifyText("Zomato Restaurant Menu Pizza Burger Calories 650 Ingredients Cheese")
        assertEquals(Categories.FOOD, result.category)
    }

    @Test
    fun testEducationClassification() {
        val result = ScreenshotClassifier.classifyText("University Lecture Chapter 4 Calculus Formula Theorem Assignment Due Homework")
        assertEquals(Categories.EDUCATION, result.category)
        assertTrue(result.tags.contains("Document"))
    }

    @Test
    fun testTravelClassification() {
        val result = ScreenshotClassifier.classifyText("Boarding Pass Flight AA123 Departure Gate 4B Seat 12A Hotel Reservation Ticket")
        assertEquals(Categories.TRAVEL, result.category)
        assertTrue(result.tags.contains("Ticket"))
    }

    @Test
    fun testNeedsReviewUncertainClassification() {
        val result = ScreenshotClassifier.classifyText("Random text with single keyword price")
        assertEquals(ProcessingState.NEEDS_REVIEW, result.processingState)
    }
}
