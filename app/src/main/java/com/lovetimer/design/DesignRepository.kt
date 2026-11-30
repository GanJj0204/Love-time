package com.lovetimer.design

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.WidgetDesignEntity
import com.lovetimer.widget.WidgetUpdater
import java.io.File
import java.util.UUID

/** 디자인 저장소. 저장·삭제하면 그 디자인을 쓰는 위젯을 다시 그린다. */
class DesignRepository(private val context: Context) {

    private val dao = AnniversaryDao(context)

    /** 정렬: 즐겨찾기 → 내 디자인(최근 수정순) → 갤러리 테마(정의된 순서) */
    fun all(): List<WidgetDesignEntity> {
        val order = DesignPresets.all.withIndex().associate { it.value.key to it.index }
        return dao.designs().sortedWith(
            compareBy<WidgetDesignEntity>(
                { !it.isFavorite },
                { it.isPreset },
                { if (it.isPreset) order[it.presetKey] ?: Int.MAX_VALUE else 0 },
                { -it.updatedAt },
            )
        )
    }
    fun get(id: Long): WidgetDesignEntity? = dao.design(id)

    fun default(): WidgetDesignEntity =
        dao.designByPreset(DesignPresets.DEFAULT_KEY)
            ?: DesignPresets.byKey.getValue(DesignPresets.DEFAULT_KEY).let {
                WidgetDesignEntity(name = it.name, presetKey = it.key, spec = it.spec)
            }

    fun save(d: WidgetDesignEntity): Long {
        val id = dao.upsertDesign(d.copy(updatedAt = System.currentTimeMillis()))
        refreshWidgetsUsing(id)
        return id
    }

    /** 복제 → 사용자 디자인(편집 가능)으로 새로 저장 */
    fun duplicate(source: WidgetDesignEntity, name: String = "${source.name} 사본"): Long =
        dao.upsertDesign(WidgetDesignEntity(name = name, presetKey = null, spec = source.spec))

    fun delete(id: Long) {
        val users = dao.instancesUsingDesign(id)
        dao.deleteDesign(id)
        users.forEach { WidgetUpdater.update(context, it) }
    }

    fun toggleFavorite(d: WidgetDesignEntity) {
        dao.upsertDesign(d.copy(isFavorite = !d.isFavorite))
    }

    /** 디자인을 위젯에 적용 */
    fun applyToWidget(designId: Long, appWidgetId: Int) {
        val inst = dao.instance(appWidgetId)
            ?: com.lovetimer.data.WidgetInstanceEntity(appWidgetId, null, null, "unknown")
        dao.upsertInstance(inst.copy(designId = designId))
        WidgetUpdater.update(context, appWidgetId)
    }

    private fun refreshWidgetsUsing(id: Long) {
        val users = dao.instancesUsingDesign(id)
        if (users.isNotEmpty()) WidgetUpdater.updateAll(context)
    }

    companion object {
        /** 갤러리 테마를 DB에 넣거나 최신 정의로 갱신한다 (테마는 읽기 전용, 즐겨찾기는 유지). */
        fun seed(context: Context) {
            val dao = AnniversaryDao(context)
            DesignPresets.all.forEach { p ->
                val existing = dao.designByPreset(p.key)
                if (existing == null) {
                    dao.upsertDesign(WidgetDesignEntity(name = p.name, presetKey = p.key, spec = p.spec))
                } else if (existing.spec != p.spec || existing.name != p.name) {
                    dao.upsertDesign(existing.copy(name = p.name, spec = p.spec))
                }
            }
        }

        fun backgroundDir(context: Context) = File(context.filesDir, "backgrounds").apply { mkdirs() }

        /** 갤러리 사진을 최대 1080px JPEG로 줄여 앱 내부에 저장하고 파일 이름을 돌려준다. */
        fun importBackground(context: Context, uri: Uri): String? = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1080) sample *= 2
            val bmp = context.contentResolver.openInputStream(uri)!!.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }!!
            val scale = 1080f / maxOf(bmp.width, bmp.height)
            val out = if (scale < 1f) Bitmap.createScaledBitmap(
                bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true
            ) else bmp
            val name = "bg_${UUID.randomUUID()}.jpg"
            File(backgroundDir(context), name).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            name
        }.getOrNull()
    }
}
