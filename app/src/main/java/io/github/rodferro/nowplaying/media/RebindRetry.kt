package io.github.rodferro.nowplaying.media

/**
 * Retries a listener rebind on a fixed schedule, measured from [start]: at 5 s, 15 s, 1 min
 * and 5 min. Each retry first checks [shouldRetry] (access still on, listener not connected);
 * the first time it says no, the schedule stops. Starting again replaces any schedule in progress.
 */
class RebindRetry(
    private val schedule: (delayMs: Long, block: () -> Unit) -> Unit,
    private val shouldRetry: () -> Boolean,
    private val rebind: (attempt: Int) -> Unit,
) {
    private var generation = 0

    fun start() {
        val gen = ++generation
        next(gen, attempt = 0, elapsedMs = 0)
    }

    private fun next(gen: Int, attempt: Int, elapsedMs: Long) {
        if (attempt >= OFFSETS_MS.size) return
        val at = OFFSETS_MS[attempt]
        schedule(at - elapsedMs) {
            if (gen != generation || !shouldRetry()) return@schedule
            rebind(attempt + 1)
            next(gen, attempt + 1, at)
        }
    }

    companion object {
        /** Retry times after [start]. */
        val OFFSETS_MS = longArrayOf(5_000, 15_000, 60_000, 300_000)
    }
}
