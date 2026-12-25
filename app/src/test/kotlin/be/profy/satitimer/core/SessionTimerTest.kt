package be.profy.satitimer.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTimerTest {
    private val preparationMs = 10_000L
    private val meditationMs = 120_000L

    private fun at(elapsedMs: Long) = sessionPosition(preparationMs, meditationMs, elapsedMs)

    @Test
    fun `at the start the full preparation is left`() {
        assertEquals(Preparing(10), at(0))
    }

    @Test
    fun `a started second still counts as left`() {
        assertEquals(Preparing(10), at(1))
        assertEquals(Preparing(9), at(1_000))
        assertEquals(Meditating(120), at(10_001))
        assertEquals(Meditating(119), at(11_000))
    }

    @Test
    fun `just before the end of the preparation one second is left`() {
        assertEquals(Preparing(1), at(9_999))
    }

    @Test
    fun `exactly at the end of the preparation the meditation starts in full`() {
        assertEquals(Meditating(120), at(10_000))
    }

    @Test
    fun `just before the end of the meditation one second is left`() {
        assertEquals(Meditating(1), at(129_999))
    }

    @Test
    fun `at and after the end the session is finished`() {
        assertEquals(Finished, at(130_000))
        assertEquals(Finished, at(130_001))
        assertEquals(Finished, at(100_000_000))
    }

    @Test
    fun `a long jump lands at the right second`() {
        val clock = TimerClock(startedAt = 5_000)
        assertEquals(Preparing(8), at(clock.elapsed(7_000)))
        assertEquals(Meditating(30), at(clock.elapsed(105_000)))
    }

    @Test
    fun `a long jump from the preparation past the end finishes the session`() {
        val clock = TimerClock(startedAt = 5_000)
        assertEquals(Preparing(8), at(clock.elapsed(7_000)))
        assertEquals(Finished, at(clock.elapsed(10_000_000)))
    }

    @Test
    fun `the remaining time holds during a pause`() {
        val clock = TimerClock(startedAt = 0).pause(70_000)
        assertEquals(Meditating(60), at(clock.elapsed(70_000)))
        assertEquals(Meditating(60), at(clock.elapsed(900_000)))
    }

    @Test
    fun `the meditation continues after a pause and does not restart`() {
        val clock = TimerClock(startedAt = 0).pause(70_000).resume(100_000)
        assertEquals(Meditating(60), at(clock.elapsed(100_000)))
        assertEquals(Meditating(1), at(clock.elapsed(159_999)))
        assertEquals(Finished, at(clock.elapsed(160_000)))
    }

    @Test
    fun `the meditation continues after two pauses`() {
        val clock =
            TimerClock(startedAt = 0)
                .pause(40_000)
                .resume(50_000)
                .pause(80_000)
                .resume(200_000)
        assertEquals(Meditating(60), at(clock.elapsed(200_000)))
        assertEquals(Finished, at(clock.elapsed(260_000)))
    }

    @Test
    fun `the preparation continues after a pause and does not restart`() {
        val clock = TimerClock(startedAt = 0).pause(4_000).resume(60_000)
        assertEquals(Preparing(6), at(clock.elapsed(60_000)))
        assertEquals(Meditating(120), at(clock.elapsed(66_000)))
    }

    @Test
    fun `the preparation continues after two pauses`() {
        val clock =
            TimerClock(startedAt = 0)
                .pause(2_000)
                .resume(5_000)
                .pause(8_000)
                .resume(20_000)
        assertEquals(Preparing(5), at(clock.elapsed(20_000)))
        assertEquals(Meditating(120), at(clock.elapsed(25_000)))
    }

    @Test
    fun `repeated pause or resume changes nothing`() {
        val paused = TimerClock(startedAt = 0).pause(10_000)
        assertEquals(paused, paused.pause(20_000))
        val running = paused.resume(30_000)
        assertEquals(running, running.resume(40_000))
    }
}
