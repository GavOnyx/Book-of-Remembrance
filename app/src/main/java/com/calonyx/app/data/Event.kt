// A calendar event. Times are epoch milliseconds; the type is a foreign key that nulls out when the type is deleted.

package com.calonyx.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A calendar event. Times are stored as epoch milliseconds so the day
 * cascade, month fill percentages, and iCal export all share one source.
 */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = EventType::class,
            parentColumns = ["id"],
            childColumns = ["eventTypeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("eventTypeId"), Index("startTime")]
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startTime: Long,
    val endTime: Long,
    val location: String? = null,
    val description: String? = null,
    val eventTypeId: Long? = null,
    val status: EventStatus = EventStatus.UNMARKED,
    /**
     * Stable iCalendar UID for import/export deduplication. Null for rows
     * created before milestone 7; generated on export.
     */
    val icalUid: String? = null,
    /**
     * RFC 5545 recurrence rule (e.g. "FREQ=WEEKLY;INTERVAL=1") when this
     * event belongs to a recurring series. Null for one-off events.
     */
    val recurrenceRule: String? = null,
    /**
     * UUID shared by every instance of a recurring series. Null for
     * one-off events and for instances detached by editing.
     */
    val seriesId: String? = null,
    /**
     * Last modification time (epoch millis), stamped on every write.
     * Powers M16 partner sync: deltas are records with updatedAt newer
     * than the partner's sync cursor; conflicts resolve last-writer-wins.
     */
    val updatedAt: Long = 0,
    /**
     * Per-category modification times (v1.1.0 category-level sync merge).
     * Each of the five sync categories carries its own stamp so a sync
     * can take the newest value per category instead of the newest whole
     * row: [titleUpdatedAt] for the title; [dateTimeUpdatedAt] for the
     * start/end times AND the event type (one category — picking a type
     * can move the end time via its default duration, and detaching a
     * recurring instance clears the series link, so times, type, and
     * series travel together); [locationUpdatedAt] for the location;
     * [statusUpdatedAt] for the status; [detailsUpdatedAt] for the
     * description. Stamped by [CalOnyxRepository.saveEvent] /
     * [CalOnyxRepository.updateEvent] by diffing against the stored row,
     * so every save path stamps exactly the categories it touched.
     * Rows created before v1.1.0 backfill from updatedAt (v14 migration).
     */
    val titleUpdatedAt: Long = 0,
    val dateTimeUpdatedAt: Long = 0,
    val locationUpdatedAt: Long = 0,
    val statusUpdatedAt: Long = 0,
    val detailsUpdatedAt: Long = 0
)
