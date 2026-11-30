package com.lovetimer.data

import com.lovetimer.anniversary.TimeCalculator
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 기념일 1건.
 * @param minuteOfDay 시작 시각(분 단위, 0~1439). null이면 00:00 기준.
 * @param zoneId 기념일 기준 시간대. 해외에서 써도 숫자가 바뀌지 않도록 저장 시점의 시간대를 고정한다.
 */
data class AnniversaryEntity(
    val id: Long = 0,
    val title: String,
    val epochDay: Long,
    val minuteOfDay: Int? = null,
    val zoneId: String = ZoneId.systemDefault().id,
    val startDayIsOne: Boolean = true,
    val emoji: String = "♥",
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
    val time: LocalTime? get() = minuteOfDay?.let { LocalTime.of(it / 60, it % 60) }
    val zone: ZoneId get() = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.systemDefault())
    val start: ZonedDateTime get() = TimeCalculator.startOf(date, time, zone)
}
