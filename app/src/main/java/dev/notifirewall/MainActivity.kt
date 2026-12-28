package dev.notifirewall

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import dev.notifirewall.ui.theme.NotiFirewallTheme
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var hasAccess by mutableStateOf(false)
    private var blocking by mutableStateOf(false)
    private var picking by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotiFirewallTheme {
                val version by FirewallState.logVersion.collectAsState()
                var entries by remember { mutableStateOf(emptyList<BlockedNotification>()) }
                LaunchedEffect(version) {
                    entries = withContext(Dispatchers.IO) { FirewallDatabase.get(this@MainActivity).recent() }
                }
                if (picking) {
                    val shade by FirewallState.shadeVersion.collectAsState()
                    var candidates by remember { mutableStateOf(emptyList<Candidate>()) }
                    var rules by remember { mutableStateOf(emptyList<UserRule>()) }
                    fun refresh() {
                        candidates = FirewallListenerService.currentCandidates()
                        rules = FirewallDatabase.get(this).rules()
                    }
                    LaunchedEffect(shade) { refresh() }
                    BackHandler { picking = false }
                    PickerScreen(
                        candidates = candidates,
                        rules = rules,
                        onBlock = {
                            FirewallState.addRule(this, it)
                            refresh()
                        },
                        onUnblock = {
                            FirewallState.removeRule(this, it.key)
                            refresh()
                        },
                        onBack = { picking = false },
                    )
                } else LogScreen(
                    hasAccess = hasAccess,
                    blocking = blocking,
                    entries = entries,
                    onPick = { picking = true },
                    onGrantAccess = { startActivity(notificationAccessIntent(this)) },
                    onBlockingChange = {
                        blocking = it
                        FirewallState.setBlockingEnabled(this, it)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess = packageName in NotificationManagerCompat.getEnabledListenerPackages(this)
        blocking = FirewallState.isBlockingEnabled(this)
        FirewallListenerService.syncNow()
    }
}

private fun notificationAccessIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, FirewallListenerService::class.java).flattenToString(),
        )
    } else {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

@Composable
fun LogScreen(
    hasAccess: Boolean,
    blocking: Boolean,
    entries: List<BlockedNotification>,
    onPick: () -> Unit,
    onGrantAccess: () -> Unit,
    onBlockingChange: (Boolean) -> Unit,
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            if (!hasAccess) {
                Text(stringResource(R.string.access_needed))
                Button(onClick = onGrantAccess, modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(stringResource(R.string.grant_access))
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = blocking,
                        enabled = hasAccess,
                        role = Role.Switch,
                        onValueChange = onBlockingChange,
                    )
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        stringResource(R.string.block_voicemail),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.block_voicemail_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = blocking, onCheckedChange = null, enabled = hasAccess)
            }
            OutlinedButton(
                onClick = onPick,
                enabled = hasAccess && blocking,
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Text(stringResource(R.string.pick_notification))
            }
            HorizontalDivider()
            if (entries.isEmpty()) {
                Text(stringResource(R.string.log_empty), Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn {
                    items(entries, key = { "${it.key}@${it.postTime}" }) { LogRow(it) }
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: BlockedNotification) {
    val time = remember(entry.postTime) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(entry.postTime))
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(entry.title, style = MaterialTheme.typography.titleSmall)
        if (entry.text.isNotEmpty()) Text(entry.text, style = MaterialTheme.typography.bodyMedium)
        // Samsung names the second SIM's channel "SIM 2[SEC_SIM2]".
        Text("$time · ${entry.source.substringBefore('[')}", style = MaterialTheme.typography.bodySmall)
        Text(
            stringResource(if (entry.wasShown) R.string.was_shown else R.string.blocked_silently),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    HorizontalDivider()
}
