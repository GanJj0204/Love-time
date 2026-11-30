package com.lovetimer.anniversary

import android.content.Context
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.widget.WidgetUpdater

/** 기념일을 바꾸면 반드시 모든 위젯(홈·잠금화면)을 다시 그린다 — 같은 데이터를 공유하기 위한 단일 진입점. */
class AnniversaryManager(private val context: Context) {

    private val dao = AnniversaryDao(context)

    fun all(): List<AnniversaryEntity> = dao.anniversaries()
    fun get(id: Long): AnniversaryEntity? = dao.anniversary(id)
    fun primary(): AnniversaryEntity? = dao.primaryAnniversary()

    fun save(a: AnniversaryEntity): Long {
        val id = dao.upsertAnniversary(a)
        WidgetUpdater.updateAll(context)
        return id
    }

    fun delete(id: Long) {
        dao.deleteAnniversary(id)
        WidgetUpdater.updateAll(context)
    }

    fun setPrimary(id: Long) {
        dao.anniversary(id)?.let { save(it.copy(isPrimary = true)) }
    }
}
