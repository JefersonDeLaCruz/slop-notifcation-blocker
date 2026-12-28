package dev.notifirewall

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.util.Log
import java.util.concurrent.TimeUnit

/**
 * Blocks voicemail and user-picked notifications by snoozing them for years instead of cancelling them.
 *
 * Android stores a snooze per notification key and checks it before posting, so later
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

    private val settledSync = Runnable { sync() }

    override fun onListenerConnected() {
        instance = this
        handler.removeCallbacks(periodicSync)
        handler.post(periodicSync)
        FirewallState.notifyShadeChanged()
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
        handler.removeCallbacksAndMessages(null)
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (FirewallState.isBlockingEnabled(this)) {
            // Hiding the last child of a group leaves its summary behind, so check those too.
            if (matchesRule(sbn)) sync() else if (sbn.isAppSummary()) syncWhenSettled()
        }
        FirewallState.notifyShadeChanged()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) =
        FirewallState.notifyShadeChanged()

    private fun sync() {
        try {
            val active = activeNotifications.orEmpty().toList()
            val snoozed = snoozedNotifications.orEmpty().toList()
            val toHide = if (FirewallState.isBlockingEnabled(this)) {
                notificationsToHide(active.map(::toShadeItem), snoozed.map(::toShadeItem))
            } else {
                emptySet()
            }
            val (hideNow, keep) = active.partition { it.key in toHide }
            keep.forEach { FirewallDatabase.get(this).unhold(it.key) }
            hideNow.forEach {
                when {
                    matchesRule(it) -> hide(it, wasShown = true)
                    System.currentTimeMillis() - it.postTime >= SETTLE_MS -> hide(it, wasShown = true)
                }
            }
            if (hideNow.isNotEmpty()) {
                syncWhenSettled()
                restoreCollateral(hideNow.map { it.groupKey }.toSet(), snoozed.map { it.key }.toSet())
            }
            snoozed.forEach {
                if (it.key in toHide) hide(it, wasShown = false) else releaseIfHeld(it)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access was revoked during sync", e)
        }
    }

    /** Apps post a summary and its children separately, so wait before judging a group. */
    private fun syncWhenSettled() {
        handler.removeCallbacks(settledSync)
        handler.postDelayed(settledSync, SETTLE_MS)
    }

    /**
     * Snoozing part of a group can make Android snooze its other notifications too. Those were
     * not picked by the user, so bring back whatever was caught along.
     */
    private fun restoreCollateral(groups: Set<String>, snoozedBefore: Set<String>) {
        handler.postDelayed({
            val snoozed = snoozedNotifications.orEmpty().toList()
            val toHide = notificationsToHide(
                activeNotifications.orEmpty().map(::toShadeItem), snoozed.map(::toShadeItem)
            )
            snoozed.filter {
                it.groupKey in groups && it.key !in snoozedBefore && it.key !in toHide
            }.forEach { snoozeNotification(it.key, RELEASE_DELAY_MS) }
        }, RESTORE_DELAY_MS)
    }

    private fun hide(sbn: StatusBarNotification, wasShown: Boolean) {
        val database = FirewallDatabase.get(this)
        database.hold(sbn.key)
        val isNew = matchesRule(sbn) && database.add(
            BlockedNotification(
                key = sbn.key,
                postTime = sbn.postTime,
                title = sbn.title(),
                text = sbn.text(),
                source = if (sbn.isVoicemail()) sbn.notification.channelId.orEmpty() else appName(sbn),
                wasShown = wasShown,
            )
        )
        // Never snooze a key twice: Android would then snooze the rest of its group as well.
        if (wasShown) snoozeNotification(sbn.key, BLOCK_DURATION_MS)
        if (isNew) FirewallState.notifyLogChanged()
    }

    /** A listener cannot unsnooze directly, so shorten the snooze and let it expire. */
    private fun releaseIfHeld(sbn: StatusBarNotification) {
        if (FirewallDatabase.get(this).unhold(sbn.key)) snoozeNotification(sbn.key, RELEASE_DELAY_MS)
    }

    private fun candidates(): List<Candidate> {
        val phonePackages = setOfNotNull(
            VoicemailRule.PHONE_PACKAGE,
            getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
        )
        return try {
            activeNotifications.orEmpty()
                .filter {
                    it.packageName != packageName && !matchesRule(it) &&
                        it.notification.flags and NOT_PICKABLE_FLAGS == 0
                }
                .map {
                    Candidate(
                        rule = UserRule(
                            it.key, it.notification.channelId.orEmpty(), appName(it), it.title()
                        ),
                        text = it.text(),
                        isPhone = it.packageName in phonePackages,
                    )
                }
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access was revoked while listing", e)
            emptyList()
        }
    }

    private fun toShadeItem(sbn: StatusBarNotification) =
        ShadeItem(sbn.key, sbn.groupKey, sbn.isAppSummary(), matchesRule(sbn))

    private fun matchesRule(sbn: StatusBarNotification): Boolean = sbn.isVoicemail() ||
        FirewallDatabase.get(this).rules().any { it.matches(sbn.key, sbn.notification.channelId) }

    private fun appName(sbn: StatusBarNotification): String = try {
        packageManager.getApplicationLabel(
            packageManager.getApplicationInfo(sbn.packageName, 0)
        ).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        sbn.packageName
    }

    private fun StatusBarNotification.isVoicemail(): Boolean =
        VoicemailRule.matches(packageName, notification.group, notification.channelId)

    private fun StatusBarNotification.isAppSummary(): Boolean =
        notification.flags and Notification.FLAG_GROUP_SUMMARY != 0 &&
            notification.flags and FLAG_AUTOGROUP_SUMMARY == 0

    private fun StatusBarNotification.title(): String =
        notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()

    private fun StatusBarNotification.text(): String =
        notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

    companion object {
        private const val TAG = "NotiFirewall"
        private val BLOCK_DURATION_MS = TimeUnit.DAYS.toMillis(3650)
        private val SYNC_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5)
        private const val RELEASE_DELAY_MS = 1L
        private const val SETTLE_MS = 1_500L
        private const val RESTORE_DELAY_MS = 500L

        /** Hidden framework flag on summaries that Android creates by itself. */
        private const val FLAG_AUTOGROUP_SUMMARY = 0x400

        /** Summaries stand for several notifications; services need theirs to keep running. */
        private const val NOT_PICKABLE_FLAGS =
            Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_FOREGROUND_SERVICE

        private var instance: FirewallListenerService? = null

        /** Applies the current setting now. Call from the main thread. */
        fun syncNow() {
            instance?.sync()
        }

        /** Notifications showing now that can be picked. Call from the main thread. */
        fun currentCandidates(): List<Candidate> = instance?.candidates().orEmpty()
    }
}
