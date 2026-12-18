package com.gymfiik.app.repository

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Remarcação de uma sessão concluída para o dia perdido. */
class SessionDateShiftTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun sameDateKeepsTimestampsUntouched() {
        val start = epoch(2026, 12, 17, 18, 30)
        val finish = start + 45 * 60_000L

        val (shiftedStart, shiftedFinish) =
            shiftSessionMillisToDate(start, finish, LocalDate.of(2026, 12, 17), zone)

        assertEquals(start, shiftedStart)
        assertEquals(finish, shiftedFinish)
    }

    @Test
    fun earlierDatePreservesLocalTimeAndDuration() {
        val start = epoch(2026, 12, 17, 18, 30)
        val finish = start + 45 * 60_000L

        val (shiftedStart, shiftedFinish) =
            shiftSessionMillisToDate(start, finish, LocalDate.of(2026, 12, 16), zone)

        assertEquals(epoch(2026, 12, 16, 18, 30), shiftedStart)
        assertEquals(45 * 60_000L, shiftedFinish!! - shiftedStart)
        assertEquals(
            LocalDateTime.of(2026, 12, 16, 18, 30),
            Instant.ofEpochMilli(shiftedStart).atZone(zone).toLocalDateTime(),
        )
    }

    @Test
    fun dstBoundaryKeepsWallClockTime() {
        // Berlim entra no horário de verão em 29/03/2026: 30/03 é UTC+2 e
        // 28/03 é UTC+1. O horário local precisa continuar 10:00.
        val start = epoch(2026, 3, 30, 10, 0)
        val finish = start + 60 * 60_000L

        val (shiftedStart, shiftedFinish) =
            shiftSessionMillisToDate(start, finish, LocalDate.of(2026, 3, 28), zone)

        assertEquals(
            LocalDateTime.of(2026, 3, 28, 10, 0),
            Instant.ofEpochMilli(shiftedStart).atZone(zone).toLocalDateTime(),
        )
        assertEquals(60 * 60_000L, shiftedFinish!! - shiftedStart)
    }

    @Test
    fun unfinishedSessionKeepsNullFinish() {
        val start = epoch(2026, 12, 17, 18, 30)

        val (shiftedStart, shiftedFinish) =
            shiftSessionMillisToDate(start, null, LocalDate.of(2026, 12, 16), zone)

        assertEquals(epoch(2026, 12, 16, 18, 30), shiftedStart)
        assertNull(shiftedFinish)
    }
}
