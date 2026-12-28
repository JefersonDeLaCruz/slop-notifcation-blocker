package dev.notifirewall

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Settings and change signals shared by the service and the log screen (same process). */
object FirewallState {
    private const val PREFS = "firewall"
    private const val KEY_ENABLED = "blocking_enabled"

    private val _logVersion = MutableStateFlow(0)

    /** Changes whenever the log has new entries. */
    val logVersion: StateFlow<Int> = _logVersion.asStateFlow()

    private val _shadeVersion = MutableStateFlow(0)

    /** Changes whenever any notification is posted or removed, or the listener connects. */
    val shadeVersion: StateFlow<Int> = _shadeVersion.asStateFlow()

    fun notifyShadeChanged() = _shadeVersion.update { it + 1 }

    fun notifyLogChanged() = _logVersion.update { it + 1 }

    /** Off by default: installing the app or granting access must not hide anything by itself. */
    fun isBlockingEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setBlockingEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        FirewallListenerService.syncNow()
    }

    fun addRule(context: Context, rule: UserRule) {
        FirewallDatabase.get(context).addRule(rule)
        FirewallListenerService.syncNow()
    }

    fun removeRule(context: Context, key: String) {
        FirewallDatabase.get(context).removeRule(key)
        FirewallListenerService.syncNow()
    }
}
