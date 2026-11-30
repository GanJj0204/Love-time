package com.lovetimer.anniversary

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * 기념일 시간 계산. Android 의존성이 없어 JVM 단위 테스트로 검증한다.
 *
 * 용어
 *  - 기준 시각(start): 기념일 날짜 + 시각(미지정 시 00:00), 기념일에 저장된 시간대 기준
 *  - 일수(D+N): 달력 기준. 한국식(시작일 = 1일)이 기본, 옵션으로 시작일 = 0일
 *  - 초 단위 표시: 오늘 몫의 "기준 시각 이후 경과 시간"(HH:MM:SS).
 *    시각 미지정이면 자정부터의 경과 시간과 같다.
 */
object TimeCalculator {

    const val MILLIS_PER_DAY = 86_400_000L

    fun startOf(date: LocalDate, time: LocalTime?, zone: ZoneId): ZonedDateTime =
        ZonedDateTime.of(date, time ?: LocalTime.MIDNIGHT, zone)

    /** 달력 기준 일수. 미래 날짜면 음수(D-N)를 돌려준다. */
    fun dayCount(start: LocalDate, today: LocalDate, startDayIsOne: Boolean): Long {
        val diff = ChronoUnit.DAYS.between(start, today)
        return if (diff >= 0) diff + (if (startDayIsOne) 1 else 0) else diff
    }

    /** "D+1,234" / "D-12" / "D-DAY" 문자열 */
    fun dayLabel(count: Long, startDayIsOne: Boolean): String = when {
        count < 0 -> "D-${"%,d".format(-count)}"
        count == 0L && !startDayIsOne -> "D-DAY"
        else -> "D+${"%,d".format(count)}"
    }

    data class Elapsed(
        val isFuture: Boolean,
        val totalMillis: Long,     // 절댓값
        val days: Long,
        val hours: Int,
        val minutes: Int,
        val seconds: Int,
    ) {
        val hms: String get() = "%02d:%02d:%02d".format(hours, minutes, seconds)
    }

    /** 기준 시각과 현재 사이의 정확한 경과(또는 남은) 시간 */
    fun elapsed(start: ZonedDateTime, now: Instant): Elapsed {
        val millis = Duration.between(start.toInstant(), now).toMillis()
        val future = millis < 0
        val abs = kotlin.math.abs(millis)
        val totalSec = abs / 1000
        return Elapsed(
            isFuture = future,
            totalMillis = abs,
            days = totalSec / 86_400,
            hours = ((totalSec % 86_400) / 3600).toInt(),
            minutes = ((totalSec % 3600) / 60).toInt(),
            seconds = (totalSec % 60).toInt(),
        )
    }

    /**
     * 위젯 Chronometer에 넘길 "오늘 몫" 밀리초.
     * 과거 기념일: 마지막 기준 시각 이후 경과(0 ≤ x < 24h) → 카운트업
     * 미래 기념일: 다음 24시간 경계까지 남은 시간(0 < x ≤ 24h) → 카운트다운
     */
    fun chronometerMillis(start: ZonedDateTime, now: Instant): Long {
        val millis = Duration.between(start.toInstant(), now).toMillis()
        return if (millis >= 0) {
            millis % MILLIS_PER_DAY
        } else {
            val r = (-millis) % MILLIS_PER_DAY
            if (r == 0L) MILLIS_PER_DAY else r
        }
    }

    /** 년·월·일 분해 (예: 2년 3개월 5일). 미래면 남은 기간 */
    fun period(start: LocalDate, today: LocalDate): Period =
        if (!today.isBefore(start)) Period.between(start, today) else Period.between(today, start)

    /**
     * 위젯이 다시 그려져야 하는 다음 시각.
     *  - 자정(달력 일수 변경)
     *  - 기준 시각의 24시간 경계(Chronometer 리셋)
     * 둘 중 빠른 것.
     */
    fun nextRefresh(start: ZonedDateTime, now: Instant, zone: ZoneId): Instant {
        val today = now.atZone(zone).toLocalDate()
        val nextMidnight = today.plusDays(1).atStartOfDay(zone).toInstant()
        val chrono = chronometerMillis(start, now)
        val millis = Duration.between(start.toInstant(), now).toMillis()
        val toBoundary = if (millis >= 0) MILLIS_PER_DAY - chrono else chrono
        val nextBoundary = now.plusMillis(toBoundary)
        return if (nextBoundary.isBefore(nextMidnight)) nextBoundary else nextMidnight
    }

    /**
     * TextClock 트릭: TextClock은 "현재 시각"만 표시하지만, 시간대를 (기념일 시간대 오프셋 − 시작 시각)으로
     * 바꾸면 "오늘 기준 시각 이후 경과 시간"을 HH:mm:ss로 보여준다. 시스템이 매초 그리므로 앱이 깨어날 필요가 없다.
     * @return "GMT+hh:mm" 형식의 사용자 정의 시간대 ID (−12:00 초과 ~ +12:00 이하로 정규화)
     */
    fun textClockZoneId(zoneOffsetSeconds: Int, startMinuteOfDay: Int): String {
        var off = ((zoneOffsetSeconds - startMinuteOfDay * 60) % 86_400 + 86_400) % 86_400
        if (off > 43_200) off -= 86_400
        val sign = if (off < 0) "-" else "+"
        val abs = kotlin.math.abs(off)
        return "GMT%s%02d:%02d".format(sign, abs / 3600, (abs % 3600) / 60)
    }

    data class Milestone(val label: String, val date: LocalDate, val daysLeft: Long)

    /** 다가오는 기념일: 100일 단위 + N주년 */
    fun upcomingMilestones(
        start: LocalDate,
        today: LocalDate,
        startDayIsOne: Boolean,
        limit: Int = 3,
    ): List<Milestone> {
        if (today.isBefore(start)) {
            return listOf(Milestone("D-DAY", start, ChronoUnit.DAYS.between(today, start)))
        }
        val offset = if (startDayIsOne) 1 else 0
        val result = mutableListOf<Milestone>()
        val current = dayCount(start, today, startDayIsOne)

        // 100일 단위: N일째 날짜 = start + (N - offset)
        var n = ((current / 100) + 1) * 100
        if (current % 100 == 0L && current > 0) n = current // 오늘이 100일 단위면 오늘 포함
        repeat(limit) {
            val date = start.plusDays(n - offset)
            result += Milestone("${"%,d".format(n)}일", date, ChronoUnit.DAYS.between(today, date))
            n += 100
        }

        // N주년
        var year = Period.between(start, today).years.let { if (it < 1) 1 else it }
        while (true) {
            val date = start.plusYears(year.toLong())
            if (!date.isBefore(today)) {
                result += Milestone("${year}주년", date, ChronoUnit.DAYS.between(today, date))
                break
            }
            year++
        }
        return result.sortedBy { it.date }.take(limit)
    }
}
