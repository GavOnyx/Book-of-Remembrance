// The app's settings, stored as a single database row: hours, fill window, sort, text size, stats, sync identity.

package com.calonyx.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Contacts-list sort orders. Persisted by name in [AppSettings.contactSortOrder]. */
enum class ContactSort(val label: String) {
    ALPHABETICAL("A–Z"),
    RECENT("Recent"),
    FREQUENT("Frequent"),
    RELATIONSHIP("Relationship");

    companion object {
        fun fromName(name: String?): ContactSort =
            values().firstOrNull { it.name == name } ?: ALPHABETICAL
    }
}

/**
 * User-configurable app behavior. Stored as a singleton row (id = 1).
 * Every screen reads it from [CalOnyxRepository.observeAppSettings], and
 * the Settings view writes it — add a field here and a row there and the
 * setting exists.
 *
 * Hours are whole hours on a 24h clock: [calendarStartHour, calendarEndHour)
 * is the visible range of the calendar day timeline, and
 * [fillWindowStartHour, fillWindowEndHour) is the window the Home month
 * fill-% view measures each day against.
 *
 * [textScale] multiplies body text sizes app-wide (applied to the theme
 * Typography); the Settings view lets the user adjust it.
 */
@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val calendarStartHour: Int = 0,
    val calendarEndHour: Int = 24,
    val fillWindowStartHour: Int = 6,
    val fillWindowEndHour: Int = 22,
    /** Persisted contacts-list sort, one of [ContactSort] names. */
    val contactSortOrder: String = ContactSort.ALPHABETICAL.name,
    /** Multiplier for text sizes app-wide (applied to the theme Typography). */
    val textScale: Float = 1f,
    /** User-added color swatches, comma-separated ARGB ints. */
    val customSwatches: String = "",
    /** Preset swatch colors the user deleted, comma-separated ARGB ints. */
    val removedSwatches: String = "",
    /** Auto-create contacts for unknown attendees/imported people. */
    val autoCreateContactsOnImport: Boolean = true,
    /** Stats section: how many days total (including today) the Home stats look back. Min 1. */
    val statsPastDays: Int = 7,
    /**
     * Stats scope (v1.1.0): true = the Home stats pull from ALL events,
     * false = only events overlapping the day fill window. Default true.
     * Governs both the Types and Contacts stats modes.
     *
     * RETIRED in v1.1.2 — replaced by [statsScope]. The column stays in
     * the table (never read or written) so the upgrade needs no table
     * rebuild; see MIGRATION_14_15.
     */
    val statsAllEvents: Boolean = true,
    /**
     * Stats scope (v1.1.2): which events the Home stats pull from, one
     * of [StatsScope] values. Replaces the retired [statsAllEvents]
     * toggle. Default "events" — stats compare only recorded events
     * against each other, with no unused-time slice.
     */
    val statsScope: String = StatsScope.EVENTS.value,
    /** Stats section view, one of [StatsMode] names. */
    val statsMode: String = StatsMode.TYPE.name,
    /**
     * Stable per-install UUID for M16 partner sync identity. Generated
     * once on first run (see repository.getOrCreateDeviceUuid) and never
     * rotated — a fresh install is a new identity. Blank until generated.
     */
    val deviceUuid: String = "",
    /**
     * Milestone 20: calendar day-view mode. False = the timeline cascade,
     * true = the journal card view. Toggled by the calendar top-bar
     * button (not a Settings row); persists across leaving the tab and
     * across restarts, so the calendar reopens in the mode it was left in.
     */
    val calendarJournalMode: Boolean = false
) {
    /** Clamps every field into a sane range; used before persisting. */
    fun sanitized(): AppSettings {        val calStart = calendarStartHour.coerceIn(0, 23)
        val calEnd = calendarEndHour.coerceIn(calStart + 1, 24)
        val fillStart = fillWindowStartHour.coerceIn(0, 23)
        val fillEnd = fillWindowEndHour.coerceIn(fillStart + 1, 24)
        return copy(
            calendarStartHour = calStart,
            calendarEndHour = calEnd,
            fillWindowStartHour = fillStart,
            fillWindowEndHour = fillEnd,
            contactSortOrder = ContactSort.fromName(contactSortOrder).name,
            textScale = textScale.coerceIn(0.5f, 3f),
            statsPastDays = statsPastDays.coerceIn(1, 30),
            statsScope = StatsScope.fromValue(statsScope).value,
            statsMode = StatsMode.fromName(statsMode).name
        )
    }
}

/** Home Stats section view. Persisted by name in [AppSettings.statsMode]. */
enum class StatsMode(val label: String) {
    TYPE("Types"),
    CONTACT("Contacts");

    companion object {
        fun fromName(name: String?): StatsMode =
            values().firstOrNull { it.name == name } ?: TYPE
    }
}

/**
 * Which events the Home stats pull from (v1.1.2). Persisted by [value]
 * in [AppSettings.statsScope]; the label is the exact Settings dropdown
 * text.
 *
 * - EVENTS: only recorded events count. Type stats compare the types
 *   against each other (denominator = sum of event-type durations) and
 *   there is no unused-time slice — unused time is simply not tracked.
 * - FILL_WINDOW: the pre-v1.1.0 behavior — per-type time clipped to each
 *   day's fill window, denominator = total fill-window time, unused
 *   time included as a slice.
 * - ALL_DAY: the v1.1.0 all-events behavior — whole days 00:00–24:00
 *   (today clipped at now), denominator = total day time, unused time
 *   included as a slice.
 *
 * Contacts stats follow the same event set (no unused concept there):
 * EVENTS and ALL_DAY count all events; FILL_WINDOW counts only events
 * overlapping that day's fill window.
 */
enum class StatsScope(val value: String, val label: String) {
    EVENTS("events", "Stats pull from events"),
    FILL_WINDOW("fillWindow", "Stats pull from day fill window"),
    ALL_DAY("allDay", "Stats pull from all day");

    companion object {
        fun fromValue(value: String?): StatsScope =
            values().firstOrNull { it.value == value } ?: EVENTS
    }
}

/** Parses a comma-separated ARGB-int list as stored by [AppSettings]. */
fun parseSwatchList(raw: String): List<Int> =
    raw.split(",").mapNotNull { it.trim().toIntOrNull() }

/** Serializes ARGB ints for [AppSettings] swatch columns. */
fun swatchListToString(colors: List<Int>): String = colors.joinToString(",")

/**
 * The effective color-picker palette: presets minus user-removed ones,
 * plus user-added custom swatches.
 */
fun availableSwatches(settings: AppSettings, presets: List<Int>): List<Int> {
    val removed = parseSwatchList(settings.removedSwatches).toSet()
    return (presets.filterNot { it in removed } + parseSwatchList(settings.customSwatches))
        .distinct()
}
