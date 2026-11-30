package com.lovetimer.widget

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 위젯 생명주기 이벤트 기록(최근 150건).
 * LockStar에 위젯을 추가했을 때 시스템이 우리 앱에 어떤 콜백을 보내는지 실기기에서 확인하는 용도.
 */
object WidgetEventLog {
    private const val PREFS = "widget_event_log"
    private const val KEY = "lines"
    private const val MAX = 150
    private val fmt = SimpleDateFormat("MM-dd HH:mm:ss", Locale.KOREA)

    @Synchronized
    fun add(context: Context, message: String) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lines = p.getString(KEY, "").orEmpty().split('\n').filter { it.isNotBlank() }.toMutableList()
        lines.add(0, "${fmt.format(Date())}  $message")
        p.edit().putString(KEY, lines.take(MAX).joinToString("\n")).apply()
        android.util.Log.i("LoveTimerWidget", message)
    }

    fun read(context: Context): List<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty().split('\n').filter { it.isNotBlank() }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
