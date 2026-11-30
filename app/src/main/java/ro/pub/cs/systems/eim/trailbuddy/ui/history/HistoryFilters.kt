package ro.pub.cs.systems.eim.trailbuddy.ui.history

import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

internal enum class DateFilter(val label: String) {
    ALL("Toate"),
    THIS_MONTH("Luna aceasta"),
    LAST_3_MONTHS("Ultimele 3 luni"),
    THIS_YEAR("Anul acesta"),
}

internal enum class DistanceFilter(val label: String) {
    ANY("Orice distanta"),
    SHORT("Sub 5 km"),
    MEDIUM("5–15 km"),
    LONG("Peste 15 km"),
}

internal enum class HikeSort(val label: String) {
    RECENT("Recente"),
    LONGEST("Cele mai lungi"),
    MOST_GAIN("Cea mai mare urcare"),
}

internal data class HistoryQuery(
    val text: String = "",
    val date: DateFilter = DateFilter.ALL,
    val distance: DistanceFilter = DistanceFilter.ANY,
    val sort: HikeSort = HikeSort.RECENT,
) {
    val narrowsResults: Boolean
        get() = text.isNotBlank() || date != DateFilter.ALL || distance != DistanceFilter.ANY

    fun cleared(): HistoryQuery = HistoryQuery(sort = sort)
}

internal const val SHORT_HIKE_MAX_METERS = 5_000.0
internal const val LONG_HIKE_MIN_METERS = 15_000.0

internal fun filterHikes(
    hikes: List<HikeEntity>,
    query: HistoryQuery,
    today: LocalDate,
    zone: ZoneId,
): List<HikeEntity> {
    val tokens = searchTokens(query.text)
    val fromDate = when (query.date) {
        DateFilter.ALL -> null
        DateFilter.THIS_MONTH -> YearMonth.from(today).atDay(1)
        DateFilter.LAST_3_MONTHS -> today.minusMonths(3)
        DateFilter.THIS_YEAR -> LocalDate.of(today.year, 1, 1)
    }
    val filtered = hikes.filter { hike ->
        matchesDistance(hike.distanceMeters, query.distance) &&
            (fromDate == null || !startDate(hike, zone).isBefore(fromDate)) &&
            matchesText(hike, tokens)
    }
    val newestFirst = compareByDescending<HikeEntity> { it.startTime }
    return when (query.sort) {
        HikeSort.RECENT -> filtered.sortedWith(newestFirst)
        HikeSort.LONGEST -> filtered.sortedWith(compareByDescending<HikeEntity> { it.distanceMeters }.then(newestFirst))
        HikeSort.MOST_GAIN -> filtered.sortedWith(compareByDescending<HikeEntity> { it.elevationGainMeters }.then(newestFirst))
    }
}

internal fun matchesDistance(meters: Double, filter: DistanceFilter): Boolean = when (filter) {
    DistanceFilter.ANY -> true
    DistanceFilter.SHORT -> meters < SHORT_HIKE_MAX_METERS
    DistanceFilter.MEDIUM -> meters >= SHORT_HIKE_MAX_METERS && meters <= LONG_HIKE_MIN_METERS
    DistanceFilter.LONG -> meters > LONG_HIKE_MIN_METERS
}

internal fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
        .replace(WHITESPACE, " ")
        .trim()

internal fun resultsCountText(count: Int): String = when {
    count == 1 -> "1 traseu gasit"
    count >= 20 && (count % 100 == 0 || count % 100 >= 20) -> "$count de trasee gasite"
    else -> "$count trasee gasite"
}

private val COMBINING_MARKS = Regex("\\p{Mn}+")
private val WHITESPACE = Regex("\\s+")

private fun searchTokens(text: String): List<String> =
    normalizeForSearch(text).split(' ').filter { it.isNotEmpty() }

private fun matchesText(hike: HikeEntity, tokens: List<String>): Boolean {
    if (tokens.isEmpty()) return true
    val haystack = normalizeForSearch(listOfNotNull(hike.name, hike.startPlace, hike.endPlace).joinToString(" "))
    return tokens.all { haystack.contains(it) }
}

private fun startDate(hike: HikeEntity, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(hike.startTime).atZone(zone).toLocalDate()
