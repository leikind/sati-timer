package be.profy.satitimer.core

const val PREPARATION_SECONDS = 10

sealed interface SessionPosition

data class Preparing(
    val secondsLeft: Int,
) : SessionPosition

data class Meditating(
    val secondsLeft: Int,
) : SessionPosition

data object Finished : SessionPosition

fun sessionPosition(
    preparationMs: Long,
    meditationMs: Long,
    elapsedMs: Long,
): SessionPosition {
    val endMs = preparationMs + meditationMs
    return when {
        elapsedMs < preparationMs -> Preparing(secondsLeft(preparationMs - elapsedMs))
        elapsedMs < endMs -> Meditating(secondsLeft(endMs - elapsedMs))
        else -> Finished
    }
}

private fun secondsLeft(ms: Long): Int = ((ms + MS_PER_SECOND - 1) / MS_PER_SECOND).toInt()

data class TimerClock(
    val startedAt: Long,
    val pausedMs: Long = 0,
    val pausedAt: Long? = null,
) {
    val isPaused: Boolean
        get() = pausedAt != null

    fun elapsed(now: Long): Long = (pausedAt ?: now) - startedAt - pausedMs

    fun pause(now: Long): TimerClock = if (isPaused) this else copy(pausedAt = now)

    fun resume(now: Long): TimerClock =
        pausedAt?.let { copy(pausedMs = pausedMs + (now - it), pausedAt = null) } ?: this
}
