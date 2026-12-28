package dev.notifirewall

import android.app.Notification
import android.content.ComponentName
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import java.util.concurrent.TimeUnit

/**
 * Blocks voicemail notifications by snoozing them for years instead of cancelling them.
 *
 * Android stores a snooze per notification key and checks it before posting, so later voicemail
 * notifications with the same key never reach the UI or play a sound. Those diverted posts do
 * not trigger [onNotificationPosted], which is why [sync] also reads the snoozed list.
 */
class FirewallListenerService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private val periodicSync = object : Runnable {
        override fun run() {
            sync()
            handler.postDelayed(this, SYNC_INTERVAL_MS)
        }
    }

    override fun onListenerConnected() {
        instance = this
        handler.removeCallbacks(periodicSync)
        handler.post(periodicSync)
    }

    override fun onListenerDisconnected() {
        stopSync()
        requestRebind(ComponentName(this, FirewallListenerService::class.java))
    }

    override fun onDestroy() {
        stopSync()
        super.onDestroy()
    }

    private fun stopSync() {
        handler.removeCallbacks(periodicSync)
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.isVoicemail() && FirewallState.isBlockingEnabled(this)) block(sbn, wasShown = true)
    }

    private fun sync() {
        try {
            val snoozed = snoozedNotifications.orEmpty()
                .filter { it.packageName == VoicemailRule.PHONE_PACKAGE }
            if (FirewallState.isBlockingEnabled(this)) {
                activeNotifications.orEmpty().filter { it.isVoicemail() }
                    .forEach { block(it, wasShown = true) }
                snoozed.forEach {
                    // Another alert reusing a blocked key must not stay hidden.
                    if (it.isVoicemail()) block(it, wasShown = false) else release(it)
                }
            } else {
                snoozed.forEach(::release)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access was revoked during sync", e)
        }
    }

    private fun block(sbn: StatusBarNotification, wasShown: Boolean) {
        val extras = sbn.notification.extras
        val isNew = BlockLog.get(this).add(
            BlockedNotification(
                key = sbn.key,
                postTime = sbn.postTime,
                title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                source = sbn.notification.channelId.orEmpty(),
                wasShown = wasShown,
            )
        )
        // Snoozing a newly diverted post again also renews its expiry.
        if (wasShown || isNew) snoozeNotification(sbn.key, BLOCK_DURATION_MS)
        if (isNew) FirewallState.notifyLogChanged()
    }

    /** A listener cannot unsnooze directly, so shorten the snooze and let it expire. */
    private fun release(sbn: StatusBarNotification) = snoozeNotification(sbn.key, RELEASE_DELAY_MS)

    private fun StatusBarNotification.isVoicemail(): Boolean =
        VoicemailRule.matches(packageName, notification.group, notification.channelId)

    companion object {
        private const val TAG = "NotiFirewall"
        private val BLOCK_DURATION_MS = TimeUnit.DAYS.toMillis(3650)
        private val SYNC_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5)
        private const val RELEASE_DELAY_MS = 1L

        private var instance: FirewallListenerService? = null

        /** Applies the current setting now. Call from the main thread. */
        fun syncNow() {
            instance?.sync()
        }
    }
}
