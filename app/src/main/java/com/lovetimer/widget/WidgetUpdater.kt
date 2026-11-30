package com.lovetimer.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.lovetimer.anniversary.TimeCalculator
import com.lovetimer.data.AnniversaryDao
import java.time.Instant

/**
 * 위젯 갱신 정책 (배터리 우선)
 *  - 초 단위 숫자는 TextClock/Chronometer가 시스템 쪽에서 그린다 → 앱은 매초 깨어나지 않는다.
 *  - 앱이 직접 다시 그리는 시점: 자정(D+ 변경), 기준 시각 경계(Chronometer 리셋), 시간/시간대 변경, 재부팅, 데이터 변경.
 *  - 알람은 "다음 갱신 시각" 1개만 예약한다.
 */
object WidgetUpdater {

    const val ACTION_REFRESH = "com.lovetimer.action.REFRESH"

    fun providers(context: Context) = listOf(
        ComponentName(context, LoveTimerWidgetProvider::class.java) to false,
        ComponentName(context, LoveTimerCompactProvider::class.java) to true,
    )

    /** (appWidgetId, compact) 목록 — 홈 화면·LockStar 등 모든 호스트의 인스턴스 */
    fun allIds(context: Context): List<Pair<Int, Boolean>> {
        val mgr = AppWidgetManager.getInstance(context)
        return providers(context).flatMap { (cn, compact) -> mgr.getAppWidgetIds(cn).map { it to compact } }
    }

    /**
     * 위젯 1개를 그려 보낸다. 이미지 방식이 실패하면(메모리 한도 등) 텍스트 방식으로 자동 대체하고 기록한다.
     */
    fun push(context: Context, mgr: AppWidgetManager, id: Int, compact: Boolean) {
        try {
            mgr.updateAppWidget(id, LoveTimerWidget.build(context, id, compact))
        } catch (t: Throwable) {
            WidgetEventLog.add(context, "이미지 위젯 실패 id=$id → 텍스트 방식: ${t.javaClass.simpleName} ${t.message}")
            runCatching { mgr.updateAppWidget(id, LoveTimerWidget.build(context, id, compact, forceText = true)) }
                .onFailure { WidgetEventLog.add(context, "텍스트 방식도 실패 id=$id: ${it.message}") }
        }
    }

    /** 모든 위젯을 다시 그린다. 잠금화면 배경 모드는 무거우므로 백그라운드에서 갱신한다. */
    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        allIds(context).forEach { (id, compact) -> push(context, mgr, id, compact) }
        val app = context.applicationContext
        Thread { runCatching { com.lovetimer.design.LockWallpaper.refreshIfEnabled(app) } }.start()
        scheduleNext(context)
    }

    /** 브로드캐스트 수신기용: 잠금화면 배경까지 이 스레드에서 끝낸다(goAsync 안에서 호출). */
    fun updateAllBlocking(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        allIds(context).forEach { (id, compact) -> push(context, mgr, id, compact) }
        runCatching { com.lovetimer.design.LockWallpaper.refreshIfEnabled(context) }
        scheduleNext(context)
    }

    fun update(context: Context, appWidgetId: Int) {
        val compact = allIds(context).firstOrNull { it.first == appWidgetId }?.second ?: false
        push(context, AppWidgetManager.getInstance(context), appWidgetId, compact)
        scheduleNext(context)
    }

    fun scheduleNext(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = refreshIntent(context)
        val ids = allIds(context)
        val wall = com.lovetimer.design.LockWallpaper.load(context)
        if (ids.isEmpty() && !wall.enabled) { am.cancel(pi); return }

        val dao = AnniversaryDao(context)
        val now = Instant.now()
        val anniversaries = (ids.mapNotNull { (id, _) ->
            dao.instance(id)?.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary()
        } + listOfNotNull(
            if (wall.enabled) wall.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary() else null
        )).distinctBy { it.id }

        val next = anniversaries.minOfOrNull { TimeCalculator.nextRefresh(it.start, now, it.zone) }
            ?: now.plusSeconds(3600)
        val at = next.toEpochMilli() + 1_000 // 경계 직후

        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            // 정확한 알람 권한이 없으면 1분 창 안에서 갱신 (자정 직후 최대 수 분 늦을 수 있음)
            am.setWindow(AlarmManager.RTC_WAKEUP, at, 60_000, pi)
        }
    }

    private fun refreshIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 1,
            Intent(context, SystemEventReceiver::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

/** 시간·시간대 변경, 재부팅, 앱 업데이트, 예약 갱신을 받아 모든 위젯을 다시 그린다. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != WidgetUpdater.ACTION_REFRESH) {
            WidgetEventLog.add(context, "system: ${action.substringAfterLast('.')}")
        }
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            com.lovetimer.lockscreen.LockOverlay.sync(context) // 재부팅·업데이트 후 잠금화면 위젯 모드 재시작
        }
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try { WidgetUpdater.updateAllBlocking(app) } finally { pending.finish() }
        }.start()
    }
}
