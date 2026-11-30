package com.lovetimer.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.WidgetInstanceEntity
import com.lovetimer.design.DesignRepository

/**
 * 표준 AppWidgetProvider. 홈 화면(One UI Home)과 LockStar는 둘 다 이 Provider의 인스턴스를 만든다.
 * 인스턴스(appWidgetId)마다 기념일·디자인이 독립 저장된다.
 */
abstract class BaseLoveTimerProvider : AppWidgetProvider() {

    abstract val compact: Boolean
    private val tag get() = if (compact) "미니" else "기본"

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val dao = AnniversaryDao(context)
        DesignRepository.seed(context)
        ids.forEach { id ->
            val opts = manager.getAppWidgetOptions(id)
            ensureInstance(dao, id, opts)
            WidgetEventLog.add(context, "[$tag] onUpdate id=$id ${LoveTimerWidget.describeOptions(opts)}")
            WidgetUpdater.push(context, manager, id, compact)
        }
        WidgetUpdater.scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle,
    ) {
        val dao = AnniversaryDao(context)
        ensureInstance(dao, id, newOptions)
        WidgetEventLog.add(context, "[$tag] optionsChanged id=$id ${LoveTimerWidget.describeOptions(newOptions)}")
        WidgetUpdater.push(context, manager, id, compact) // 크기가 바뀌면 그 크기에 맞춰 다시 렌더링
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val dao = AnniversaryDao(context)
        ids.forEach { dao.deleteInstance(it); WidgetEventLog.add(context, "[$tag] onDeleted id=$it") }
    }

    override fun onEnabled(context: Context) {
        WidgetEventLog.add(context, "[$tag] onEnabled (첫 인스턴스 추가)")
    }

    override fun onDisabled(context: Context) {
        WidgetEventLog.add(context, "[$tag] onDisabled (마지막 인스턴스 제거)")
        WidgetUpdater.scheduleNext(context)
    }

    override fun onRestored(context: Context, oldIds: IntArray, newIds: IntArray) {
        val dao = AnniversaryDao(context)
        oldIds.zip(newIds).forEach { (o, n) -> dao.remapInstance(o, n) }
        WidgetEventLog.add(context, "[$tag] onRestored ${oldIds.toList()} → ${newIds.toList()}")
    }

    private fun ensureInstance(dao: AnniversaryDao, id: Int, opts: Bundle?) {
        val cat = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, -1) ?: -1
        val existing = dao.instance(id)
        if (existing == null) {
            dao.upsertInstance(
                WidgetInstanceEntity(
                    appWidgetId = id, anniversaryId = null, designId = null,
                    provider = javaClass.simpleName, hostCategory = cat,
                )
            )
        } else if (existing.hostCategory != cat && cat != -1) {
            dao.upsertInstance(existing.copy(hostCategory = cat))
        }
    }
}

/** 기본 위젯 (4x2, 크기에 따라 소형 레이아웃으로 자동 전환) */
class LoveTimerWidgetProvider : BaseLoveTimerProvider() {
    override val compact = false
}

/** 미니 위젯 (2x1) — 잠금화면 작은 칸·AOD 테스트용 */
class LoveTimerCompactProvider : BaseLoveTimerProvider() {
    override val compact = true
}
