package com.gymfiik.app.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Minimal Room type converters for the `java.time` types used by the
 * entities.
 *
 * [LocalDate] is persisted as its epoch day ([LocalDate.toEpochDay]), which
 * preserves calendar-day semantics (no timezone drift) and sorts correctly as
 * a plain integer column. Registered on [AppDatabase] via `@TypeConverters`.
 */
class Converters {
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? =
        epochDay?.let(LocalDate::ofEpochDay)
}
