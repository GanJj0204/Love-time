package com.lovetimer.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor

/** 기념일·디자인·위젯 인스턴스 CRUD. 모든 호출은 짧고 동기적이다(위젯 수신기에서도 사용). */
class AnniversaryDao(context: Context) {

    private val db = AppDatabase.get(context)

    // ───────────── 기념일 ─────────────

    fun anniversaries(): List<AnniversaryEntity> =
        db.readableDatabase.rawQuery(
            "SELECT * FROM anniversary ORDER BY is_primary DESC, epoch_day ASC", null
        ).use { c -> buildList { while (c.moveToNext()) add(c.toAnniversary()) } }

    fun anniversary(id: Long): AnniversaryEntity? =
        db.readableDatabase.rawQuery("SELECT * FROM anniversary WHERE id=?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) c.toAnniversary() else null }

    fun primaryAnniversary(): AnniversaryEntity? = anniversaries().firstOrNull()

    fun upsertAnniversary(a: AnniversaryEntity): Long {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            if (a.isPrimary) w.execSQL("UPDATE anniversary SET is_primary=0")
            val cv = ContentValues().apply {
                put("title", a.title)
                put("epoch_day", a.epochDay)
                if (a.minuteOfDay == null) putNull("minute_of_day") else put("minute_of_day", a.minuteOfDay)
                put("zone_id", a.zoneId)
                put("start_day_is_one", a.startDayIsOne.toInt())
                put("emoji", a.emoji)
                put("is_primary", a.isPrimary.toInt())
                put("created_at", a.createdAt)
            }
            val id = if (a.id == 0L) {
                w.insertOrThrow("anniversary", null, cv)
            } else {
                w.update("anniversary", cv, "id=?", arrayOf(a.id.toString())); a.id
            }
            // 대표 기념일이 하나도 없으면 첫 기념일을 대표로 지정
            w.execSQL(
                "UPDATE anniversary SET is_primary=1 WHERE id=(SELECT id FROM anniversary ORDER BY id LIMIT 1) " +
                    "AND NOT EXISTS (SELECT 1 FROM anniversary WHERE is_primary=1)"
            )
            w.setTransactionSuccessful()
            return id
        } finally {
            w.endTransaction()
        }
    }

    fun deleteAnniversary(id: Long) {
        val w = db.writableDatabase
        w.delete("anniversary", "id=?", arrayOf(id.toString()))
        // 이 기념일을 쓰던 위젯은 대표 기념일로 되돌린다
        w.execSQL("UPDATE widget_instance SET anniversary_id=NULL WHERE anniversary_id=?", arrayOf(id))
        w.execSQL(
            "UPDATE anniversary SET is_primary=1 WHERE id=(SELECT id FROM anniversary ORDER BY id LIMIT 1) " +
                "AND NOT EXISTS (SELECT 1 FROM anniversary WHERE is_primary=1)"
        )
    }

    // ───────────── 디자인 ─────────────

    fun designs(): List<WidgetDesignEntity> =
        db.readableDatabase.rawQuery(
            "SELECT * FROM widget_design ORDER BY is_favorite DESC, (preset_key IS NULL) DESC, updated_at DESC, id ASC", null
        ).use { c -> buildList { while (c.moveToNext()) add(c.toDesign()) } }

    fun design(id: Long): WidgetDesignEntity? =
        db.readableDatabase.rawQuery("SELECT * FROM widget_design WHERE id=?", arrayOf(id.toString()))
            .use { c -> if (c.moveToFirst()) c.toDesign() else null }

    fun designByPreset(key: String): WidgetDesignEntity? =
        db.readableDatabase.rawQuery("SELECT * FROM widget_design WHERE preset_key=?", arrayOf(key))
            .use { c -> if (c.moveToFirst()) c.toDesign() else null }

    fun upsertDesign(d: WidgetDesignEntity): Long {
        val cv = ContentValues().apply {
            put("name", d.name)
            if (d.presetKey == null) putNull("preset_key") else put("preset_key", d.presetKey)
            put("spec_json", DesignJson.encode(d.spec))
            put("is_favorite", d.isFavorite.toInt())
            put("updated_at", d.updatedAt)
        }
        val w = db.writableDatabase
        return if (d.id == 0L) w.insertOrThrow("widget_design", null, cv)
        else { w.update("widget_design", cv, "id=?", arrayOf(d.id.toString())); d.id }
    }

    fun deleteDesign(id: Long) {
        val w = db.writableDatabase
        w.delete("widget_design", "id=? AND preset_key IS NULL", arrayOf(id.toString()))
        w.execSQL("UPDATE widget_instance SET design_id=NULL WHERE design_id=?", arrayOf(id))
    }

    /** 이 디자인을 쓰는 위젯 ID */
    fun instancesUsingDesign(id: Long): List<Int> =
        instances().filter { it.designId == id }.map { it.appWidgetId }

    // ───────────── 위젯 인스턴스 ─────────────

    fun instances(): List<WidgetInstanceEntity> =
        db.readableDatabase.rawQuery("SELECT * FROM widget_instance ORDER BY created_at ASC", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.toInstance()) } }

    fun instance(appWidgetId: Int): WidgetInstanceEntity? =
        db.readableDatabase.rawQuery(
            "SELECT * FROM widget_instance WHERE app_widget_id=?", arrayOf(appWidgetId.toString())
        ).use { c -> if (c.moveToFirst()) c.toInstance() else null }

    fun upsertInstance(i: WidgetInstanceEntity) {
        val cv = ContentValues().apply {
            put("app_widget_id", i.appWidgetId)
            if (i.anniversaryId == null) putNull("anniversary_id") else put("anniversary_id", i.anniversaryId)
            if (i.designId == null) putNull("design_id") else put("design_id", i.designId)
            put("provider", i.provider)
            if (i.label == null) putNull("label") else put("label", i.label)
            put("host_category", i.hostCategory)
            put("created_at", i.createdAt)
        }
        db.writableDatabase.insertWithOnConflict(
            "widget_instance", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteInstance(appWidgetId: Int) {
        db.writableDatabase.delete("widget_instance", "app_widget_id=?", arrayOf(appWidgetId.toString()))
    }

    /** 백업 복원 시 ID가 바뀌는 경우 */
    fun remapInstance(oldId: Int, newId: Int) {
        db.writableDatabase.execSQL(
            "UPDATE widget_instance SET app_widget_id=? WHERE app_widget_id=?", arrayOf(newId, oldId)
        )
    }

    // ───────────── 매핑 ─────────────

    private fun Boolean.toInt() = if (this) 1 else 0
    private fun Cursor.str(n: String): String = getString(getColumnIndexOrThrow(n))
    private fun Cursor.strOrNull(n: String): String? =
        getColumnIndexOrThrow(n).let { if (isNull(it)) null else getString(it) }
    private fun Cursor.long(n: String): Long = getLong(getColumnIndexOrThrow(n))
    private fun Cursor.longOrNull(n: String): Long? =
        getColumnIndexOrThrow(n).let { if (isNull(it)) null else getLong(it) }
    private fun Cursor.int(n: String): Int = getInt(getColumnIndexOrThrow(n))
    private fun Cursor.bool(n: String): Boolean = int(n) != 0

    private fun Cursor.toAnniversary() = AnniversaryEntity(
        id = long("id"),
        title = str("title"),
        epochDay = long("epoch_day"),
        minuteOfDay = longOrNull("minute_of_day")?.toInt(),
        zoneId = str("zone_id"),
        startDayIsOne = bool("start_day_is_one"),
        emoji = str("emoji"),
        isPrimary = bool("is_primary"),
        createdAt = long("created_at"),
    )

    private fun Cursor.toDesign() = WidgetDesignEntity(
        id = long("id"),
        name = str("name"),
        presetKey = strOrNull("preset_key"),
        spec = DesignJson.decode(str("spec_json")),
        isFavorite = bool("is_favorite"),
        updatedAt = long("updated_at"),
    )

    private fun Cursor.toInstance() = WidgetInstanceEntity(
        appWidgetId = int("app_widget_id"),
        anniversaryId = longOrNull("anniversary_id"),
        designId = longOrNull("design_id"),
        provider = str("provider"),
        label = strOrNull("label"),
        hostCategory = int("host_category"),
        createdAt = long("created_at"),
    )
}
