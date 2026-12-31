package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertEquals
import org.junit.Test

class RebindRetryTest {

    /** A fake clock: scheduled blocks run when time is advanced past them. */
    private class FakeClock {
        var now = 0L
            private set
        private val pending = mutableListOf<Pair<Long, () -> Unit>>()

        fun schedule(delayMs: Long, block: () -> Unit) {
            pending += (now + delayMs) to block
        }

        fun advanceTo(t: Long) {
            while (true) {
                val due = pending.filter { it.first <= t }.minByOrNull { it.first } ?: break
                pending.remove(due)
                now = due.first
                due.second()
            }
            now = t
        }
    }

    private class Harness {
        val clock = FakeClock()
        var access = true
        var connected = false
        val retriesAt = mutableListOf<Long>()
        val retry = RebindRetry(
            schedule = clock::schedule,
            shouldRetry = { access && !connected },
            rebind = { retriesAt += clock.now },
        )
    }

    @Test
    fun `retries at 5 s, 15 s, 1 min and 5 min while access is on`() {
        val h = Harness()
        h.retry.start()
        h.clock.advanceTo(60 * 60_000)
        assertEquals(listOf(5_000L, 15_000L, 60_000L, 300_000L), h.retriesAt)
    }

    @Test
    fun `nothing happens before the first retry is due`() {
        val h = Harness()
        h.retry.start()
        h.clock.advanceTo(4_999)
        assertEquals(emptyList<Long>(), h.retriesAt)
    }

    @Test
    fun `stops when access turns off`() {
        val h = Harness()
        h.retry.start()
        h.clock.advanceTo(20_000)
        h.access = false
        h.clock.advanceTo(60 * 60_000)
        assertEquals(listOf(5_000L, 15_000L), h.retriesAt)
    }

    @Test
    fun `stops when the listener connects`() {
        val h = Harness()
        h.retry.start()
        h.clock.advanceTo(5_000)
        h.connected = true
        h.clock.advanceTo(60 * 60_000)
        assertEquals(listOf(5_000L), h.retriesAt)
    }

    @Test
    fun `stays stopped when access comes back after the schedule stopped`() {
        val h = Harness()
        h.access = false
        h.retry.start()
        h.clock.advanceTo(10_000)
        h.access = true
        h.clock.advanceTo(60 * 60_000)
        assertEquals(emptyList<Long>(), h.retriesAt)
    }

    @Test
    fun `starting again replaces the schedule in progress`() {
        val h = Harness()
        h.retry.start()
        h.clock.advanceTo(10_000)
        h.retry.start()
        h.clock.advanceTo(60 * 60_000)
        assertEquals(listOf(5_000L, 15_000L, 25_000L, 70_000L, 310_000L), h.retriesAt)
    }
}
