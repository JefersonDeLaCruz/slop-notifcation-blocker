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

/** A notification the user picked. Matches that exact notification, never the whole app. */
data class UserRule(
    val key: String,
    val channelId: String,
    val appName: String,
    val title: String,
) {
    /** The channel guards against the app reusing the same ID for a different kind of alert. */
    fun matches(key: String, channelId: String?): Boolean =
        this.key == key && this.channelId == channelId.orEmpty()
}

/** Local block history and rules. Never leaves the device. */
class FirewallDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context, "block_log.db", null, 2) {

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
        createRuleTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createRuleTables(db)
            // Version 1 did not track its snoozes separately, but it logged every one.
            db.execSQL("INSERT INTO held SELECT DISTINCT notification_key FROM blocked")
        }
    }

    private fun createRuleTables(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE rules (
                notification_key TEXT PRIMARY KEY,
                channel_id TEXT NOT NULL,
                app_name TEXT NOT NULL,
                title TEXT NOT NULL)"""
        )
        // Keys snoozed by this app, so snoozes made by the user are never touched.
        db.execSQL("CREATE TABLE held (notification_key TEXT PRIMARY KEY)")
    }

    @Volatile private var cachedRules: List<UserRule>? = null

    fun rules(): List<UserRule> = cachedRules ?: readableDatabase.query(
        "rules", arrayOf("notification_key", "channel_id", "app_name", "title"),
        null, null, null, null, "app_name, title"
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(UserRule(c.getString(0), c.getString(1), c.getString(2), c.getString(3)))
            }
        }
    }.also { cachedRules = it }

    fun addRule(rule: UserRule) {
        val values = ContentValues().apply {
            put("notification_key", rule.key)
            put("channel_id", rule.channelId)
            put("app_name", rule.appName)
            put("title", rule.title)
        }
        writableDatabase.insertWithOnConflict(
            "rules", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
        cachedRules = null
    }

    fun removeRule(key: String) {
        writableDatabase.delete("rules", "notification_key = ?", arrayOf(key))
        cachedRules = null
    }

    fun hold(key: String) {
        writableDatabase.insertWithOnConflict(
            "held", null, ContentValues().apply { put("notification_key", key) },
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    /** Returns true if this app was holding the notification. */
    fun unhold(key: String): Boolean =
        writableDatabase.delete("held", "notification_key = ?", arrayOf(key)) > 0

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
        @Volatile private var instance: FirewallDatabase? = null

        fun get(context: Context): FirewallDatabase = instance ?: synchronized(this) {
            instance ?: FirewallDatabase(context.applicationContext).also { instance = it }
        }
    }
}
