package be.profy.satitimer.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentDurationsTest {
    @Test
    fun `a new duration goes first and the oldest drops out`() {
        assertEquals(listOf(300, 60, 1200), withRecentDuration(listOf(60, 1200, 1800), 300))
    }

    @Test
    fun `an existing duration moves to the front`() {
        assertEquals(listOf(1800, 60, 1200), withRecentDuration(listOf(60, 1200, 1800), 1800))
    }

    @Test
    fun `the first duration used again changes nothing`() {
        assertEquals(listOf(60, 1200, 1800), withRecentDuration(listOf(60, 1200, 1800), 60))
    }

    @Test
    fun `a short list grows up to three`() {
        assertEquals(listOf(300, 60), withRecentDuration(listOf(60), 300))
        assertEquals(listOf(600, 300, 60), withRecentDuration(listOf(300, 60), 600))
    }

    @Test
    fun `stored durations are read back in order`() {
        val durations = listOf(300, 60, 1200)
        assertEquals(durations, parseDurations(formatDurations(durations)))
        assertEquals(durations, parseDurations(" 300, 60 ,1200 "))
    }

    @Test
    fun `durations that are not above zero are left out`() {
        assertEquals(listOf(300), parseDurations("0,300,-60"))
    }

    @Test
    fun `missing or broken text falls back to the defaults`() {
        listOf(null, "", "abc", "60,abc", "60,,1200", "0", "99999999999").forEach {
            assertEquals("stored: $it", DEFAULT_DURATIONS, parseDurations(it))
        }
    }
}
