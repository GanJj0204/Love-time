package com.lovetimer.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * SQLite 데이터베이스.
 * Room 대신 SQLiteOpenHelper를 쓴 이유: 위젯 브로드캐스트 수신기에서 동기적으로 빠르게 읽어야 하고,
 * 어노테이션 처리(KSP) 버전 의존성을 없애 빌드 실패 요인을 줄이기 위해서다.
 */
class AppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, NAME, null, VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(false)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE anniversary(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                epoch_day INTEGER NOT NULL,
                minute_of_day INTEGER,
                zone_id TEXT NOT NULL,
                start_day_is_one INTEGER NOT NULL DEFAULT 1,
                emoji TEXT NOT NULL DEFAULT '♥',
                is_primary INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL)"""
        )
        createDesignTable(db)
        db.execSQL(
            """CREATE TABLE widget_instance(
                app_widget_id INTEGER PRIMARY KEY,
                anniversary_id INTEGER,
                design_id INTEGER,
                provider TEXT NOT NULL,
                label TEXT,
                host_category INTEGER NOT NULL DEFAULT -1,
                created_at INTEGER NOT NULL)"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // v1(MVP)의 디자인 테이블은 열 단위였다 → v2부터 DesignSpec JSON 한 칸으로 저장.
            // v1에는 사용자 디자인이 없었으므로(프리셋만) 테이블을 다시 만들고 프리셋을 다시 넣는다.
            db.execSQL("DROP TABLE IF EXISTS widget_design")
            createDesignTable(db)
            db.execSQL("UPDATE widget_instance SET design_id=NULL")
        }
    }

    private fun createDesignTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE widget_design(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                preset_key TEXT UNIQUE,
                spec_json TEXT NOT NULL,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL)"""
        )
    }

    companion object {
        private const val NAME = "lovetimer.db"
        private const val VERSION = 2

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: AppDatabase(context).also { instance = it }
            }
    }
}
