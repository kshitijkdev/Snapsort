package dev.kshitijk.snapsort.classifier

import dev.kshitijk.snapsort.data.ScreenshotEntity
import dev.kshitijk.snapsort.ui.screens.duplicates
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class InsightsTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val date = today.minusDays(7).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private val ticket = ScreenshotEntity(
        id = 1, mediaStoreId = 1, contentUriString = "", displayName = "Screenshot.png",
        relativePath = null, dateTaken = date, dateAdded = 0, width = 400, height = 800,
        size = 1000, mimeType = "image/png", isScreenshot = true, digest = "same",
        ocrText = "Boarding pass\nDelhi to Goa\nPaid to: Demo Rail\nTotal INR 2,450.00\nUTR: 876543211234\n24 December 2026"
    )

    @Test fun separatesContactsFromTransactionNumbers() {
        assertNull(Insights.dialCandidate(ticket.ocrText))
        assertNull(Insights.dialCandidate("Order ID: 9876543210"))
        assertEquals("+91 98765 43210", Insights.dialCandidate("Contact +91 98765 43210"))
        val fields = Insights.receipt(ticket.ocrText)
        assertEquals("Demo Rail", fields["Payee"])
        assertEquals("INR 2,450.00", fields["Amount"])
        assertEquals("876543211234", fields["Reference"])
    }

    @Test fun invalidDateNeverSchedulesAnEvent() {
        assertNull(Insights.eventDate("31/02/2026"))
        assertEquals(today.plusDays(6), Insights.eventDate(ticket.ocrText))
    }

    @Test fun searchesPastWeekAndExactNumbers() {
        val items = listOf(ticket, ticket.copy(dateTaken = date + 7 * 86400000L))
        assertEquals(listOf(ticket), Insights.search(items, "my ₹2450 payment last week", today, ZoneOffset.UTC))
        assertTrue(Insights.search(items, "₹450", today).isEmpty())
        assertEquals(items, Insights.search(items, "find my flight to Goa", today))
    }

    @Test fun findsVisualLabelsAndHindiNotes() {
        val only = ticket.copy(labels = "Dog, Pet", ocrText = "", note = "यात्रा")
        assertEquals(listOf(only), Insights.search(listOf(only), "dog"))
        assertEquals(listOf(only), Insights.search(listOf(only), "यात्रा"))
        assertTrue(Insights.summary(only).contains("Dog"))
    }

    @Test fun duplicateSuggestionsProtectPersonalEditsAndRequireVerifiedHash() {
        val saved = ticket.copy(id = 2, favorite = true)
        val noted = ticket.copy(id = 3, note = "Keep")
        assertEquals(listOf(ticket), duplicates(listOf(ticket, saved, noted)))
        assertTrue(duplicates(listOf(saved, noted)).isEmpty())
        assertTrue(duplicates(listOf(ticket, saved).map { it.copy(digest = "") }).isEmpty())
    }

    @Test fun aBlankPageShouldNotBeatASimilarReceipt() {
        val base = ticket.copy(category = "Finance", signature = "abcd")
        val blank = base.copy(category = "Other", ocrText = "")
        assertTrue(Insights.distance(base, base.copy(signature = "bcde")) < Insights.distance(base, blank))
    }

    @Test fun ranksVisuallyRelatedImagesFirst() {
        val base = ticket.copy(signature = "abcd")
        assertTrue(Insights.distance(base, base.copy(signature = "abce")) <
            Insights.distance(base, base.copy(signature = "zzzz")))
        assertEquals(Double.MAX_VALUE, Insights.distance(base, ticket), 0.0)
    }
}
