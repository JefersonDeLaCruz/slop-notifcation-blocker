package dev.notifirewall

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class BlockedNotification(
    val key: String,
    val postTime: Long,
    val title: String,
    val text: String,
    val source: String,
    /** True when Android had already shown it, so it may have been seen or heard. */
    val wasShown: Boolean,
)

/** Local history of blocked notifications. Never leaves the device. */
class BlockLog private constructor(context: Context) :
    SQLiteOpenHelper(context, "block_log.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE blocked (
                notification_key TEXT NOT NULL,
                post_time INTEGER NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                source TEXT NOT NULL,
                was_shown INTEGER NOT NULL,
                PRIMARY KEY (notification_key, post_time))"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Returns true if this post had not been recorded before. */
    fun add(entry: BlockedNotification): Boolean {
        val values = ContentValues().apply {
            put("notification_key", entry.key)
            put("post_time", entry.postTime)
            put("title", entry.title)
            put("text", entry.text)
            put("source", entry.source)
            put("was_shown", if (entry.wasShown) 1 else 0)
        }
        return writableDatabase.insertWithOnConflict(
            "blocked", null, values, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun recent(limit: Int = 500): List<BlockedNotification> =
        readableDatabase.query(
            "blocked", null, null, null, null, null, "post_time DESC", limit.toString()
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        BlockedNotification(
                            key = c.getString(c.getColumnIndexOrThrow("notification_key")),
                            postTime = c.getLong(c.getColumnIndexOrThrow("post_time")),
                            title = c.getString(c.getColumnIndexOrThrow("title")),
                            text = c.getString(c.getColumnIndexOrThrow("text")),
                            source = c.getString(c.getColumnIndexOrThrow("source")),
                            wasShown = c.getInt(c.getColumnIndexOrThrow("was_shown")) == 1,
                        )
                    )
                }
            }
        }

    companion object {
        @Volatile private var instance: BlockLog? = null

        fun get(context: Context): BlockLog = instance ?: synchronized(this) {
            instance ?: BlockLog(context.applicationContext).also { instance = it }
        }
    }
}
