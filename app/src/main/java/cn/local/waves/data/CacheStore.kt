package cn.local.waves.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class CacheHit<T>(val value: T, val fetchedAt: Long, val stale: Boolean)

data class RawRow(
    val id: Long,
    val ts: Long,
    val endpoint: String,
    val uidMasked: String,
    val httpStatus: Int,
    val code: Int,
    val payload: String,
)

class CacheStore(context: Context) : SQLiteOpenHelper(context, "cache.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE snapshot (
                key TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                uid TEXT NOT NULL,
                sub_key TEXT NOT NULL DEFAULT '',
                payload TEXT NOT NULL,
                fetched_at INTEGER NOT NULL,
                ttl INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_snapshot_type_uid ON snapshot(type, uid)")
        db.execSQL(
            """
            CREATE TABLE raw_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                ts INTEGER NOT NULL,
                endpoint TEXT NOT NULL,
                uid_masked TEXT NOT NULL DEFAULT '',
                http_status INTEGER NOT NULL DEFAULT 0,
                code INTEGER NOT NULL DEFAULT 0,
                payload TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_raw_endpoint ON raw_log(endpoint, ts DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun put(type: String, uid: String, sub: String, payload: String, ttl: Long) {
        val values = ContentValues().apply {
            put("key", CacheKeys.key(type, uid, sub))
            put("type", type)
            put("uid", uid)
            put("sub_key", sub)
            put("payload", payload)
            put("fetched_at", System.currentTimeMillis())
            put("ttl", ttl)
        }
        writableDatabase.insertWithOnConflict("snapshot", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        trimIfNeeded()
    }

    fun <T> get(type: String, uid: String, sub: String = "", parser: (String) -> T?): CacheHit<T>? {
        val now = System.currentTimeMillis()
        readableDatabase.query(
            "snapshot",
            arrayOf("payload", "fetched_at", "ttl"),
            "key = ?",
            arrayOf(CacheKeys.key(type, uid, sub)),
            null, null, null, "1",
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val payload = cursor.getString(0)
            val fetchedAt = cursor.getLong(1)
            val ttl = cursor.getLong(2)
            if (CacheKeys.isExpired(fetchedAt, ttl, now)) return null
            val value = try {
                parser(payload)
            } catch (_: Exception) {
                null
            } ?: run {
                writableDatabase.delete("snapshot", "key = ?", arrayOf(CacheKeys.key(type, uid, sub)))
                return null
            }
            return CacheHit(value, fetchedAt, CacheKeys.isStale(fetchedAt, ttl, now))
        }
    }

    fun <T> getIgnoringTtl(type: String, uid: String, sub: String = "", parser: (String) -> T?): T? {
        readableDatabase.query(
            "snapshot",
            arrayOf("payload"),
            "key = ?",
            arrayOf(CacheKeys.key(type, uid, sub)),
            null, null, null, "1",
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return try {
                parser(cursor.getString(0))
            } catch (_: Exception) {
                null
            }
        }
    }

    fun invalidateUid(uid: String) {
        writableDatabase.delete("snapshot", "uid = ?", arrayOf(uid))
    }

    /** 读取某类快照下某账号的全部条目（sub_key → payload），忽略 TTL。 */
    fun payloads(type: String, uid: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        readableDatabase.query(
            "snapshot",
            arrayOf("sub_key", "payload"),
            "type = ? AND uid = ?",
            arrayOf(type, uid),
            null, null, null,
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.getString(0) to cursor.getString(1))
        }
        return result
    }

    fun clearAllSnapshots() {
        writableDatabase.delete("snapshot", null, null)
    }

    fun pruneExpired() {
        val now = System.currentTimeMillis()
        writableDatabase.execSQL(
            "DELETE FROM snapshot WHERE ttl > 0 AND ? - fetched_at > ttl",
            arrayOf<Any>(now),
        )
    }

    fun recordRaw(endpoint: String, uidMasked: String, httpStatus: Int, code: Int, payload: String) {
        val clipped = if (payload.length > MAX_RAW) payload.substring(0, MAX_RAW) + "…(截断)" else payload
        val db = writableDatabase
        val values = ContentValues().apply {
            put("ts", System.currentTimeMillis())
            put("endpoint", endpoint)
            put("uid_masked", uidMasked)
            put("http_status", httpStatus)
            put("code", code)
            put("payload", clipped)
        }
        db.insert("raw_log", null, values)
        db.execSQL("DELETE FROM raw_log WHERE id NOT IN (SELECT id FROM raw_log ORDER BY id DESC LIMIT $RAW_CAPACITY)")
    }

    fun rawList(limit: Int = 200): List<RawRow> = queryRaw(null, limit)

    fun rawFor(endpoint: String, limit: Int = 50): List<RawRow> = queryRaw(endpoint, limit)

    fun rawEndpoints(): List<Pair<String, Int>> {
        val result = mutableListOf<Pair<String, Int>>()
        readableDatabase.rawQuery(
            "SELECT endpoint, COUNT(*) FROM raw_log GROUP BY endpoint ORDER BY MAX(ts) DESC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.getString(0) to cursor.getInt(1))
        }
        return result
    }

    fun clearRaw() {
        writableDatabase.delete("raw_log", null, null)
    }

    private fun queryRaw(endpoint: String?, limit: Int): List<RawRow> {
        val result = mutableListOf<RawRow>()
        val selection = endpoint?.let { "endpoint = ?" }
        val args = endpoint?.let { arrayOf(it) }
        readableDatabase.query(
            "raw_log",
            arrayOf("id", "ts", "endpoint", "uid_masked", "http_status", "code", "payload"),
            selection,
            args,
            null,
            null,
            "ts DESC",
            limit.toString(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    RawRow(
                        id = cursor.getLong(0),
                        ts = cursor.getLong(1),
                        endpoint = cursor.getString(2),
                        uidMasked = cursor.getString(3),
                        httpStatus = cursor.getInt(4),
                        code = cursor.getInt(5),
                        payload = cursor.getString(6),
                    ),
                )
            }
        }
        return result
    }

    private fun trimIfNeeded() {
        val db = readableDatabase
        var total = 0L
        db.rawQuery("SELECT IFNULL(SUM(LENGTH(payload)), 0) FROM snapshot WHERE ttl > 0", null).use {
            if (it.moveToFirst()) total = it.getLong(0)
        }
        if (total <= MAX_SNAPSHOT_BYTES) return
        db.execSQL(
            "DELETE FROM snapshot WHERE ttl > 0 AND key IN (" +
                "SELECT key FROM snapshot WHERE ttl > 0 ORDER BY fetched_at ASC " +
                "LIMIT MAX(1, (SELECT COUNT(*) FROM snapshot WHERE ttl > 0) / 5))",
        )
    }

    private companion object {
        const val MAX_RAW = 200_000
        const val RAW_CAPACITY = 200
        const val MAX_SNAPSHOT_BYTES = 6_000_000L
    }
}
