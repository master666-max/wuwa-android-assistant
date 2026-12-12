package cn.local.waves.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import cn.local.waves.core.AppLog
import java.io.File

data class GachaInsertResult(val inserted: Int, val skipped: Int)

class GachaStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "gacha.db", null, 2) {

    private val dbFile = context.getDatabasePath("gacha.db")

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_SQL)
        db.execSQL("CREATE INDEX idx_gacha_uid_time ON gacha_record(uid, time_ms DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            backup()
            try {
                db.execSQL(CREATE_SQL.replace("gacha_record", "gacha_record_new"))
                db.execSQL(
                    """
                    INSERT INTO gacha_record_new
                        (uid, pool_id, card_pool_type, resource_id, quality, resource_type, name, count, time, time_ms)
                    SELECT uid, pool_id, card_pool_type, resource_id, quality, resource_type, name, count, time, time_ms
                    FROM gacha_record
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE gacha_record")
                db.execSQL("ALTER TABLE gacha_record_new RENAME TO gacha_record")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_gacha_uid_time ON gacha_record(uid, time_ms DESC)")
            } catch (e: Exception) {
                AppLog.e("GachaStore", "v2 迁移失败，重建表（历史需重新导入）", e)
                db.execSQL("DROP TABLE IF EXISTS gacha_record")
                db.execSQL("DROP TABLE IF EXISTS gacha_record_new")
                onCreate(db)
            }
        }
    }

    private fun backup() {
        runCatching {
            if (dbFile.exists()) {
                File(dbFile.parent, "gacha.db.bak").writeBytes(dbFile.readBytes())
            }
        }
    }

    fun insertAll(uid: String, records: List<GachaRecord>): GachaInsertResult {
        if (records.isEmpty()) return GachaInsertResult(0, 0)
        val db = writableDatabase
        var inserted = 0
        var skipped = 0
        db.beginTransaction()
        try {
            records.forEach { record ->
                val values = contentValues(uid, record)
                val id = db.insertWithOnConflict("gacha_record", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                if (id == -1L) skipped++ else inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return GachaInsertResult(inserted, skipped)
    }

    fun load(uid: String, limit: Int = 500, offset: Int = 0): List<GachaRecord> {
        val result = mutableListOf<GachaRecord>()
        readableDatabase.query(
            "gacha_record",
            arrayOf("pool_id", "card_pool_type", "resource_id", "quality", "resource_type", "name", "count", "time"),
            "uid = ?",
            arrayOf(uid),
            null,
            null,
            "time_ms DESC, id DESC",
            "$offset, $limit",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    GachaRecord(
                        poolId = cursor.getInt(0),
                        cardPoolType = cursor.getString(1).orEmpty(),
                        resourceId = cursor.getInt(2),
                        qualityLevel = cursor.getInt(3),
                        resourceType = cursor.getString(4).orEmpty(),
                        name = cursor.getString(5).orEmpty(),
                        count = cursor.getInt(6),
                        time = cursor.getString(7).orEmpty(),
                    ),
                )
            }
        }
        return result
    }

    fun count(uid: String): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM gacha_record WHERE uid = ?", arrayOf(uid)).use {
            return if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    fun clear(uid: String) {
        writableDatabase.delete("gacha_record", "uid = ?", arrayOf(uid))
    }

    private fun contentValues(uid: String, record: GachaRecord) = ContentValues().apply {
        put("uid", uid)
        put("pool_id", record.poolId)
        put("card_pool_type", record.cardPoolType)
        put("resource_id", record.resourceId)
        put("quality", record.qualityLevel)
        put("resource_type", record.resourceType)
        put("name", record.name)
        put("count", record.count)
        put("time", record.time)
        put("time_ms", record.timeMs)
    }

    private companion object {
        val CREATE_SQL = """
            CREATE TABLE gacha_record (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                uid TEXT NOT NULL,
                pool_id INTEGER NOT NULL,
                card_pool_type TEXT NOT NULL DEFAULT '',
                resource_id INTEGER NOT NULL DEFAULT 0,
                quality INTEGER NOT NULL DEFAULT 0,
                resource_type TEXT NOT NULL DEFAULT '',
                name TEXT NOT NULL,
                count INTEGER NOT NULL DEFAULT 1,
                time TEXT NOT NULL,
                time_ms INTEGER NOT NULL DEFAULT 0,
                UNIQUE (uid, pool_id, resource_id, time)
            )
        """.trimIndent()
    }
}
