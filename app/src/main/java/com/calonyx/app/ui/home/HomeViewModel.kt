// Home state: the month fill percentages, the stats donut data, and the unmarked-events list.

package com.calonyx.app.ui.home

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calonyx.app.data.AppSettings
import com.calonyx.app.data.CalOnyxRepository
import com.calonyx.app.data.Contact
import com.calonyx.app.data.Event
import com.calonyx.app.data.EventStatus
import com.calonyx.app.data.StatsMode
import com.calonyx.app.data.StatsScope
import com.calonyx.app.ui.EventDisplay
import com.calonyx.app.ui.endOfDayMillis
import com.calonyx.app.ui.millisAtHour
import com.calonyx.app.ui.startOfDayMillis
import com.calonyx.app.ui.toLocalDate
import com.calonyx.app.ui.withTypes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/** Fill summary for one calendar day in the month grid. */
data class DayFill(
    val date: LocalDate,
    /** 0..1 fraction of the fill window occupied by events. */
    val fillFraction: Float,
    val eventCount: Int
)

/** One slice of the Home stats donut chart. */
data class StatsSlice(
    val label: String,
    val color: Color,
    /** Millis in the range, clipped per the stats scope (day/window). */
    val millis: Long
)

/** Time breakdown for the Home stats section. */
data class StatsData(
    /** Event-type slices (only >0) plus "No type" and, except in events mode, "Unused time". */
    val slices: List<StatsSlice>,
    /**
     * The percentage denominator: total window millis across the range
     * in fill-window/all-day mode, the sum of event-type millis in
     * events mode (no unused slice there).
     */
    val totalWindowMillis: Long,
    /** e.g. "Today" or "Last 8 days". */
    val rangeLabel: String
) {
    companion object {
        val EMPTY = StatsData(emptyList(), 0L, "Today")
    }
}

/** One slice of the Home contact-stats donut chart. */
data class ContactStatsSlice(
    /** Null for the "Alone time" slice. */
    val contactId: Long?,
    val label: String,
    val color: Color,
    /** Number of events tallied for this row. */
    val count: Long,
    /** Total clipped duration in millis for this row. */
    val millis: Long
)

/** Interaction counts for the Home stats section in Contacts mode. */
data class ContactStatsData(
    /** Contact slices (only >0), most-interacted first, plus "Alone time". */
    val slices: List<ContactStatsSlice>,
    /** Sum of all durations (the donut denominator). */
    val totalMillis: Long,
    /** e.g. "Today" or "Last 8 days". */
    val rangeLabel: String
) {
    companion object {
        val EMPTY = ContactStatsData(emptyList(), 0L, "Today")
    }
}

/**
 * Fixed rotating palette for contact-stats donut slices. Assigned by
 * sorted position (most-interacted first), so colors stay stable across
 * recompositions. "Alone time" always uses [ALONE_TIME_COLOR].
 */
val CONTACT_STATS_PALETTE = listOf(
    Color(0xFFEF5350), Color(0xFFAB47BC), Color(0xFF5C6BC0),
    Color(0xFF29B6F6), Color(0xFF26A69A), Color(0xFF9CCC65),
    Color(0xFFFFCA28), Color(0xFFFF7043), Color(0xFF8D6E63),
    Color(0xFFEC407A)
)
val ALONE_TIME_COLOR = Color(0xFF9E9E9E)

/**
 * Home tab: unmarked past events plus the month fill-% dashboard. The fill
 * window comes from [AppSettings]; each day's cell shows what fraction of
 * that window is occupied by events.
 */
class HomeViewModel(private val repository: CalOnyxRepository) : ViewModel() {
    val today: LocalDate = LocalDate.now()

    /**
     * v0.21.2: current theme Accent (ThemeSettings.primary). Events with
     * no type render in it; falls back to the Original accent pre-seed,
     * matching CalOnyxTheme's own fallback.
     */
    val themeAccent: StateFlow<Color> =
        repository.observeTheme()
            .map { Color(it?.primary ?: 0xFFBB86FC.toInt()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Color(0xFFBB86FC))


    val appSettings: StateFlow<AppSettings> =
        repository.observeAppSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
        
    /**
     * Events still needing a status: UNMARKED and already started, limited
     * to the past-days window so a big import doesn't bury the user.
     * Most-recent-first.
     */
    val unmarkedEvents: StateFlow<List<EventDisplay>> =
        combine(
            appSettings,
            repository.observeEventTypes(),
            themeAccent
        ) { settings, types, accent ->
            Triple(settings, types, accent)
        }.flatMapLatest { (settings, types, accent) ->
            val from = today.minusDays((settings.statsPastDays - 1).toLong()).startOfDayMillis()
            repository.observeEventsInRange(from, today.endOfDayMillis())
                .map { events ->
                    val now = System.currentTimeMillis()
                    events.filter { it.status == EventStatus.UNMARKED && it.startTime <= now }
                        .withTypes(types, accent)
                        .sortedByDescending { it.event.startTime }
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthFill: StateFlow<List<DayFill>> =
        combine(visibleMonth, appSettings) { month, settings -> month to settings }
            .flatMapLatest { (month, settings) ->
                val first = month.atDay(1)
                val lastExclusive = month.atEndOfMonth().plusDays(1)
                repository.observeEventsInRange(first.startOfDayMillis(), lastExclusive.startOfDayMillis())
                    .map { events -> computeDayFills(month, events, settings) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun shiftMonth(months: Long) {
        visibleMonth.value = visibleMonth.value.plusMonths(months)
    }

    fun goToCurrentMonth() {
        visibleMonth.value = YearMonth.now()
    }

    /**
     * Time breakdown per event type over today plus
     * [AppSettings.statsPastDays] past days, per [AppSettings.statsScope].
     * Today is still in progress, so its range is clipped at "now".
     * DID_NOT_HAPPEN events never count.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val stats: StateFlow<StatsData> =
        combine(appSettings, repository.observeEventTypes()) { settings, types ->
            settings to types
        }.flatMapLatest { (settings, types) ->
            val from = today.minusDays((settings.statsPastDays - 1).toLong()).startOfDayMillis()
            repository.observeEventsInRange(from, today.endOfDayMillis())
                .map { events -> computeStats(today, settings, events, types) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsData.EMPTY)

    /**
     * Interaction counts per contact over the same range the type stats
     * use (today plus [AppSettings.statsPastDays] past days). Each event
     * adds +1 to every linked contact; events with no linked contacts add
     * +1 to "Alone time". DID_NOT_HAPPEN events never count. Slices are
     * sized by count, most-interacted first.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val contactStats: StateFlow<ContactStatsData> =
        appSettings.flatMapLatest { settings ->
            val from = today.minusDays((settings.statsPastDays - 1).toLong()).startOfDayMillis()
            repository.observeEventsInRange(from, today.endOfDayMillis())
                .map { events -> computeContactStats(today, settings, events) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ContactStatsData.EMPTY)

    /** Persists the Stats Types|Contacts toggle. */
    fun setStatsMode(mode: StatsMode) {
        viewModelScope.launch { repository.setStatsMode(mode) }
    }

    /**
     * Tallies per-contact interaction counts **and** total time.
     * An event linked to multiple contacts contributes its full (clipped)
     * duration to every linked contact. DID_NOT_HAPPEN events never count.
     * Ring chart is sized by time; legend shows "count | hours".
     */
    private suspend fun computeContactStats(
        today: LocalDate,
        settings: AppSettings,
        events: List<Event>
    ): ContactStatsData {
        val now = System.currentTimeMillis()
        val scope = StatsScope.fromValue(settings.statsScope)

        // Collect per-contact count + millis, and alone-time equivalents
        val counts = mutableMapOf<Long, Long>()
        val millisMap = mutableMapOf<Long, Long>()
        var aloneCount = 0L
        var aloneMillis = 0L

        for (d in 0 until settings.statsPastDays) {
            val date = today.minusDays(d.toLong())
            val winStart = when (scope) {
                StatsScope.FILL_WINDOW -> date.millisAtHour(settings.fillWindowStartHour)
                StatsScope.EVENTS, StatsScope.ALL_DAY -> date.startOfDayMillis()
            }
            var winEnd = when (scope) {
                StatsScope.FILL_WINDOW -> date.millisAtHour(settings.fillWindowEndHour)
                StatsScope.EVENTS, StatsScope.ALL_DAY -> date.endOfDayMillis()
            }
            if (d == 0) winEnd = minOf(winEnd, now)
            if (winEnd <= winStart) continue

            val dayEvents = events.filter { e ->
                if (e.status == EventStatus.DID_NOT_HAPPEN) return@filter false
                // Overlap with the window for this day
                e.endTime > winStart && e.startTime < winEnd
            }

            val refs = if (dayEvents.isEmpty()) emptyList()
            else repository.getContactRefsForEvents(dayEvents.map { it.id })
            val contactIdsByEvent = refs.groupBy({ it.eventId }, { it.contactId })

            for (e in dayEvents) {
                val s = maxOf(e.startTime, winStart)
                val en = minOf(e.endTime, winEnd)
                if (en <= s) continue
                val duration = en - s

                val ids = contactIdsByEvent[e.id].orEmpty().distinct()
                if (ids.isEmpty()) {
                    aloneCount++
                    aloneMillis += duration
                } else {
                    ids.forEach { id ->
                        counts[id] = (counts[id] ?: 0L) + 1L
                        millisMap[id] = (millisMap[id] ?: 0L) + duration
                    }
                }
            }
        }

        val contactsById = repository.getAllContacts().associateBy { it.id }
        val slices = mutableListOf<ContactStatsSlice>()

        // Sort by time (millis) descending so the ring and legend match
        millisMap.entries.sortedByDescending { it.value }.forEachIndexed { index, (id, millis) ->
            if (millis <= 0) return@forEachIndexed
            val count = counts[id] ?: 0L
            val contact = contactsById[id]
            val label = contact?.let {
                Contact.displayNameFor(it.firstName, it.lastName, it.displayName)
            } ?: "Unknown"
            slices.add(
                ContactStatsSlice(
                    contactId = id,
                    label = label,
                    color = CONTACT_STATS_PALETTE[index % CONTACT_STATS_PALETTE.size],
                    count = count,
                    millis = millis
                )
            )
        }
        if (aloneMillis > 0 || aloneCount > 0) {
            slices.add(
                ContactStatsSlice(
                    contactId = null,
                    label = "Alone time",
                    color = ALONE_TIME_COLOR,
                    count = aloneCount,
                    millis = aloneMillis
                )
            )
        }

        val rangeLabel = if (settings.statsPastDays <= 1) "Today"
        else "Last ${settings.statsPastDays} days"

        return ContactStatsData(
            slices = slices,
            totalMillis = millisMap.values.sum() + aloneMillis,
            rangeLabel = rangeLabel
        )
    }
}

/**
 * For every day of [month], computes what fraction of the configured fill
 * window is covered by events. Each event is clipped to the window and
 * overlapping intervals are merged (union), so simultaneous events count
 * once — the fill is how much of your time is accounted for, not the sum
 * of event durations. The result is capped at 100%.
 * Events marked DID_NOT_HAPPEN never fill the day.
 */
private fun computeDayFills(
    month: YearMonth,
    events: List<Event>,
    settings: AppSettings
): List<DayFill> {
    val windowMinutes = (settings.fillWindowEndHour - settings.fillWindowStartHour) * 60
    return (1..month.lengthOfMonth()).map { day ->
        val date = month.atDay(day)
        val winStart = date.millisAtHour(settings.fillWindowStartHour)
        val winEnd = date.millisAtHour(settings.fillWindowEndHour)
        val intervals = mutableListOf<Pair<Long, Long>>()
        var count = 0
        for (e in events) {
            if (e.status == EventStatus.DID_NOT_HAPPEN) continue
            val s = maxOf(e.startTime, winStart)
            val en = minOf(e.endTime, winEnd)
            if (en > s) {
                intervals.add(s to en)
                count++
            }
        }
        val busyMillis = unionMillis(intervals)
        val fraction = if (windowMinutes > 0) {
            (busyMillis / 60_000f / windowMinutes).coerceIn(0f, 1f)
        } else 0f
        DayFill(date, fraction, count)
    }
}

/**
 * Total millis covered by the union of [intervals] ([start, end) pairs).
 * Overlapping or touching intervals merge into one; disjoint ones add up.
 */
private fun unionMillis(intervals: List<Pair<Long, Long>>): Long {
    val sorted = intervals.filter { it.second > it.first }.sortedBy { it.first }
    if (sorted.isEmpty()) return 0L
    var total = 0L
    var curStart = sorted[0].first
    var curEnd = sorted[0].second
    for (i in 1..sorted.lastIndex) {
        val (s, e) = sorted[i]
        if (s <= curEnd) {
            curEnd = maxOf(curEnd, e)
        } else {
            total += curEnd - curStart
            curStart = s
            curEnd = e
        }
    }
    return total + (curEnd - curStart)
}

/**
 * Sums per-event-type millis over today plus [settings.statsPastDays]
 * past days, per [AppSettings.statsScope]. Today's range ends at "now"
 * since the day is still in progress. Only types with >0 time get a
 * slice; events without a type share a "No type" slice. Per-type slices
 * sum each type's own time (an hour in two types counts for both).
 *
 * - EVENTS: events are clipped to the day (00:00–24:00) and the
 *   denominator is the sum of the type slices — the types are compared
 *   against each other and there is NO "Unused time" slice, since
 *   untracked time simply isn't recorded.
 * - FILL_WINDOW: the pre-v1.1.0 behavior — per-type millis clipped to
 *   each day's fill window, denominator = total fill-window time, and
 *   the "Unused time" slice is the window minus the UNION of all event
 *   intervals, so overlaps never double-count.
 * - ALL_DAY: the v1.1.0 all-events behavior — whole days 00:00–24:00,
 *   denominator = total day time, unused slice included the same way.
 */
private fun computeStats(
    today: LocalDate,
    settings: AppSettings,
    events: List<Event>,
    types: List<com.calonyx.app.data.EventType>
): StatsData {
    val now = System.currentTimeMillis()
    val scope = StatsScope.fromValue(settings.statsScope)
    val perType = mutableMapOf<Long?, Long>()
    var totalWindow = 0L
    var usedUnion = 0L
    for (d in 0 until settings.statsPastDays) {
        val date = today.minusDays(d.toLong())
        // v1.1.2: events and all-day modes measure against the whole day;
        // fill-window mode keeps the old window. Either way today ends
        // at "now" since the day is still in progress.
        val winStart = when (scope) {
            StatsScope.FILL_WINDOW -> date.millisAtHour(settings.fillWindowStartHour)
            StatsScope.EVENTS, StatsScope.ALL_DAY -> date.startOfDayMillis()
        }
        var winEnd = when (scope) {
            StatsScope.FILL_WINDOW -> date.millisAtHour(settings.fillWindowEndHour)
            StatsScope.EVENTS, StatsScope.ALL_DAY -> date.endOfDayMillis()
        }
        if (d == 0) winEnd = minOf(winEnd, now)
        if (winEnd <= winStart) continue
        if (scope != StatsScope.EVENTS) totalWindow += winEnd - winStart
        val intervals = mutableListOf<Pair<Long, Long>>()
        for (e in events) {
            if (e.status == EventStatus.DID_NOT_HAPPEN) continue
            val s = maxOf(e.startTime, winStart)
            val en = minOf(e.endTime, winEnd)
            if (en > s) {
                perType[e.eventTypeId] = (perType[e.eventTypeId] ?: 0L) + (en - s)
                intervals.add(s to en)
            }
        }
        if (scope != StatsScope.EVENTS) usedUnion += unionMillis(intervals)
    }
    val byId = types.associateBy { it.id }
    val slices = mutableListOf<StatsSlice>()
    perType.entries.sortedByDescending { it.value }.forEach { (typeId, millis) ->
        if (millis <= 0) return@forEach
        val type = typeId?.let { byId[it] }
        slices.add(
            StatsSlice(
                label = type?.name ?: "No type",
                color = type?.let { Color(it.colorArgb) } ?: Color(0xFF9E9E9E),
                millis = millis
            )
        )
    }
    // v1.1.2: in events mode the denominator is the sum of the type
    // slices and there is no unused slice; the other modes measure
    // against the window and always show the unused remainder.
    val total = if (scope == StatsScope.EVENTS) perType.values.sum() else totalWindow
    if (scope != StatsScope.EVENTS) {
        slices.add(
            StatsSlice(
                label = "Unused time",
                color = Color(0xFF616161),
                millis = (totalWindow - usedUnion).coerceAtLeast(0L)
            )
        )
    }
    val rangeLabel = if (settings.statsPastDays <= 1) "Today"
    else "Last ${settings.statsPastDays} days"
    return StatsData(slices, total, rangeLabel)
}
