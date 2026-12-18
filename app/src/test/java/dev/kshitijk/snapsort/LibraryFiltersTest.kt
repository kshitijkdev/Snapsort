package dev.kshitijk.snapsort.ui.screens

import dev.kshitijk.snapsort.data.ScreenshotEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFiltersTest {
    private fun shot(at: String) = ScreenshotEntity(
        mediaStoreId = 1, contentUriString = "", displayName = "", relativePath = null,
        dateTaken = Instant.parse(at).toEpochMilli(), dateAdded = 0,
        width = 100, height = 100, size = 1, mimeType = "image/png", isScreenshot = true,
        category = "Travel", favorite = true
    )

    @Test fun includesLocalDayAcrossClockChange() {
        val day = LocalDate.parse("2026-03-08")
        val first = shot("2026-03-08T05:00:00Z")
        val last = shot("2026-03-09T03:59:59.999Z")
        val items = listOf(shot("2026-03-08T04:59:59Z"), first, last, shot("2026-03-09T04:00:00Z"))
        assertEquals(listOf(first, last), filterItems(items, null, false, day, day, ZoneId.of("America/New_York")))
    }

    @Test fun combinesFiltersAndRespectsOpenDates() {
        val first = shot("2026-12-17T18:30:00Z")
        val before = first.copy(dateTaken = first.dateTaken - 1)
        val items = listOf(before, first, first.copy(favorite = false), first.copy(category = "Food"))
        val zone = ZoneId.of("Asia/Kolkata")
        val day = LocalDate.parse("2026-12-18")
        assertEquals(listOf(first), filterItems(items, "Travel", true, day, null, zone))
        assertEquals(listOf(before), filterItems(items, null, false, null, day.minusDays(1), zone))
        assertEquals(items, filterItems(items, null, false, null, null, zone))
    }
}
