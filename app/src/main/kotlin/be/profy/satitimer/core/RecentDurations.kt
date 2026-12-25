package be.profy.satitimer.core

val DEFAULT_DURATIONS = listOf(60, 1200, 1800)

private const val MAX_RECENT_COUNT = 3

fun withRecentDuration(
    durations: List<Int>,
    newest: Int,
): List<Int> = (listOf(newest) + durations.filter { it != newest }).take(MAX_RECENT_COUNT)

fun parseDurations(stored: String?): List<Int> {
    val durations = stored?.split(",")?.map { it.trim().toIntOrNull() ?: return DEFAULT_DURATIONS }
    return durations.orEmpty().filter { it > 0 }.ifEmpty { DEFAULT_DURATIONS }
}

fun formatDurations(durations: List<Int>): String = durations.joinToString(",")
