package com.lovetimer.anniversary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeCalculatorTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    @Test fun startDayCountsAsOne() {
        val d = LocalDate.of(2024, 1, 1)
        assertEquals(1L, TimeCalculator.dayCount(d, d, true))
        assertEquals(100L, TimeCalculator.dayCount(d, LocalDate.of(2024, 4, 9), true)) // 2024 윤년
        assertEquals(0L, TimeCalculator.dayCount(d, d, false))
    }

    @Test fun futureDateIsNegative() {
        val d = LocalDate.of(2026, 12, 25)
        val today = LocalDate.of(2026, 11, 30)
        assertEquals(-25L, TimeCalculator.dayCount(d, today, true))
        assertEquals("D-25", TimeCalculator.dayLabel(-25, true))
    }

    @Test fun labels() {
        assertEquals("D+1,234", TimeCalculator.dayLabel(1234, true))
        assertEquals("D-DAY", TimeCalculator.dayLabel(0, false))
        assertEquals("D+1", TimeCalculator.dayLabel(1, true))
    }

    @Test fun elapsedExact() {
        val start = ZonedDateTime.of(2025, 1, 1, 0, 0, 0, 0, seoul)
        val now = ZonedDateTime.of(2025, 1, 3, 5, 6, 7, 0, seoul).toInstant()
        val e = TimeCalculator.elapsed(start, now)
        assertEquals(2L, e.days)
        assertEquals("05:06:07", e.hms)
        assertTrue(!e.isFuture)
    }

    @Test fun chronometerWithStartTime() {
        val start = TimeCalculator.startOf(LocalDate.of(2025, 5, 1), LocalTime.of(19, 30), seoul)
        val now = ZonedDateTime.of(2025, 6, 10, 20, 0, 0, 0, seoul).toInstant()
        assertEquals(30 * 60_000L, TimeCalculator.chronometerMillis(start, now))
        val beforeBoundary = ZonedDateTime.of(2025, 6, 10, 19, 0, 0, 0, seoul).toInstant()
        assertEquals(23 * 3_600_000L + 30 * 60_000L, TimeCalculator.chronometerMillis(start, beforeBoundary))
    }

    @Test fun chronometerCountdown() {
        val start = TimeCalculator.startOf(LocalDate.of(2026, 12, 25), null, seoul)
        val now = ZonedDateTime.of(2026, 12, 24, 23, 0, 0, 0, seoul).toInstant()
        assertEquals(3_600_000L, TimeCalculator.chronometerMillis(start, now))
    }

    @Test fun nextRefreshPicksEarlier() {
        val start = TimeCalculator.startOf(LocalDate.of(2025, 5, 1), LocalTime.of(19, 30), seoul)
        val now = ZonedDateTime.of(2025, 6, 10, 18, 0, 0, 0, seoul).toInstant()
        assertEquals(ZonedDateTime.of(2025, 6, 10, 19, 30, 0, 0, seoul).toInstant(),
            TimeCalculator.nextRefresh(start, now, seoul))
        val late = ZonedDateTime.of(2025, 6, 10, 21, 0, 0, 0, seoul).toInstant()
        assertEquals(ZonedDateTime.of(2025, 6, 11, 0, 0, 0, 0, seoul).toInstant(),
            TimeCalculator.nextRefresh(start, late, seoul))
    }

    @Test fun nextRefreshMidnightStart() {
        val start = TimeCalculator.startOf(LocalDate.of(2025, 5, 1), null, seoul)
        val now = ZonedDateTime.of(2025, 6, 10, 23, 59, 59, 0, seoul).toInstant()
        assertEquals(ZonedDateTime.of(2025, 6, 11, 0, 0, 0, 0, seoul).toInstant(),
            TimeCalculator.nextRefresh(start, now, seoul))
    }

    @Test fun milestones() {
        val start = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 3, 1) // 60일째
        val m = TimeCalculator.upcomingMilestones(start, today, true)
        assertEquals("100일", m[0].label)
        assertEquals(LocalDate.of(2026, 4, 10), m[0].date) // 2026-01-01 + 99일
        assertEquals("200일", m[1].label)
    }

    @Test fun milestoneTodayIncluded() {
        val start = LocalDate.of(2024, 1, 1)
        val today = LocalDate.of(2024, 4, 9) // 100일째
        val m = TimeCalculator.upcomingMilestones(start, today, true)
        assertEquals("100일", m[0].label)
        assertEquals(0L, m[0].daysLeft)
    }

    @Test fun anniversaryYear() {
        val start = LocalDate.of(2024, 2, 29)
        val today = LocalDate.of(2025, 2, 1)
        val m = TimeCalculator.upcomingMilestones(start, today, true, limit = 5)
        val y = m.first { it.label == "1주년" }
        assertEquals(LocalDate.of(2025, 2, 28), y.date) // 윤일 → 2월 28일
    }

    @Test fun textClockZone() {
        // 서울(+9) 시작 19:30 → +9:00 − 19:30 = −10:30
        assertEquals("GMT-10:30", TimeCalculator.textClockZoneId(9 * 3600, 19 * 60 + 30))
        // 시작 00:00 → 그대로 +09:00
        assertEquals("GMT+09:00", TimeCalculator.textClockZoneId(9 * 3600, 0))
        // 서울 시작 08:00 → +01:00
        assertEquals("GMT+01:00", TimeCalculator.textClockZoneId(9 * 3600, 8 * 60))
    }

    @Test fun textClockZoneShowsElapsed() {
        // 실제로 그 시간대의 현재 시각이 chronometerMillis와 일치하는지 교차 검증
        val start = TimeCalculator.startOf(LocalDate.of(2025, 5, 1), LocalTime.of(19, 30), seoul)
        for (h in listOf(0, 7, 19, 20, 23)) {
            val now = ZonedDateTime.of(2025, 6, 10, h, 15, 42, 0, seoul).toInstant()
            val tz = java.util.TimeZone.getTimeZone(TimeCalculator.textClockZoneId(9 * 3600, 19 * 60 + 30))
            val shown = now.atZone(tz.toZoneId()).toLocalTime()
            val expected = LocalTime.MIDNIGHT.plusNanos(TimeCalculator.chronometerMillis(start, now) * 1_000_000)
            assertEquals(expected, shown)
        }
    }

    @Test fun period() {
        val p = TimeCalculator.period(LocalDate.of(2023, 8, 15), LocalDate.of(2025, 11, 20))
        assertEquals(2, p.years); assertEquals(3, p.months); assertEquals(5, p.days)
    }
}
