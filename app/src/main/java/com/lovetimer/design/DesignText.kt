package com.lovetimer.design

import com.lovetimer.anniversary.TimeCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 디자인 설정에 따라 위젯에 들어갈 문자열을 만든다 (Android 의존성 없음). */
object DesignText {

    data class Content(val title: String, val number: String, val sub: String?)

    private val dateFmt = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    fun number(count: Long, startDayIsOne: Boolean, format: String): String {
        val future = count < 0
        val n = "%,d".format(kotlin.math.abs(count))
        return when (format) {
            NumberFormat.DAYS_KO -> if (future) "${n}일 남음" else "${n}일"
            NumberFormat.DAYS_EN -> if (future) "$n DAYS LEFT" else "$n DAYS"
            NumberFormat.PLAIN -> if (future) "-${kotlin.math.abs(count)}" else "${kotlin.math.abs(count)}"
            NumberFormat.HEART -> if (future) "D-$n ♥" else "$n ♥"
            else -> TimeCalculator.dayLabel(count, startDayIsOne)
        }
    }

    fun content(
        title: String,
        date: LocalDate,
        today: LocalDate,
        startDayIsOne: Boolean,
        spec: DesignSpec,
    ): Content {
        val count = TimeCalculator.dayCount(date, today, startDayIsOne)
        val t = if (spec.titleUppercase) title.uppercase() else title
        val sub = if (spec.showStartDate) {
            date.format(dateFmt) + if (count < 0) "까지" else " ~"
        } else null
        return Content(t, number(count, startDayIsOne, spec.numberFormat), sub)
    }
}
