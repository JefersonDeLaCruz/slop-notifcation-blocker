package dev.notifirewall

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A notification showing now, with the rule that would block it. */
data class Candidate(val rule: UserRule, val text: String, val isPhone: Boolean)

@Composable
fun PickerScreen(
    candidates: List<Candidate>,
    rules: List<UserRule>,
    onBlock: (UserRule) -> Unit,
    onUnblock: (UserRule) -> Unit,
    onBack: () -> Unit,
) {
    var confirming by remember { mutableStateOf<UserRule?>(null) }
    val (phone, other) = candidates.partition { it.isPhone }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 20.dp)) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                Text(
                    stringResource(R.string.picker_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(stringResource(R.string.picker_hint), Modifier.padding(vertical = 12.dp))
            }
            candidateSection(R.string.section_phone, phone) { confirming = it }
            candidateSection(R.string.section_other, other) { confirming = it }
            if (candidates.isEmpty()) {
                item { Text(stringResource(R.string.picker_empty), Modifier.padding(vertical = 12.dp)) }
            }
            if (rules.isNotEmpty()) {
                item { SectionTitle(R.string.section_blocked) }
                items(rules, key = { "rule:${it.key}" }) { rule ->
                    PickerRow(rule, "", R.string.unblock) { onUnblock(rule) }
                }
            }
        }
    }

    confirming?.let { rule ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            title = { Text(stringResource(R.string.confirm_title)) },
            text = { Text(stringResource(R.string.confirm_text, rule.displayTitle(), rule.appName)) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = null
                    onBlock(rule)
                }) { Text(stringResource(R.string.block)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun LazyListScope.candidateSection(
    title: Int,
    candidates: List<Candidate>,
    onPick: (UserRule) -> Unit,
) {
    if (candidates.isEmpty()) return
    item { SectionTitle(title) }
    items(candidates, key = { it.rule.key }) {
        PickerRow(it.rule, it.text, R.string.block) { onPick(it.rule) }
    }
}

@Composable
private fun SectionTitle(title: Int) = Text(
    stringResource(title),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
)

@Composable
private fun PickerRow(rule: UserRule, text: String, action: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                rule.displayTitle(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (text.isNotEmpty()) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(rule.appName, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onClick) { Text(stringResource(action)) }
    }
    HorizontalDivider()
}

@Composable
private fun UserRule.displayTitle(): String = title.ifEmpty { stringResource(R.string.no_title) }
