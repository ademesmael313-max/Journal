package com.ledgerline.journal.ui.screens.playbook

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.TextSecondary

@Composable
fun PlaybookScreen(viewModel: PlaybookViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    state.message?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_LONG).show(); viewModel.dismissMessage() } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Trading playbook", style = MaterialTheme.typography.titleLarge)
        Text("Create a model and list its rules, one per line. Apply it from the trade editor.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        LedgerTextField(state.modelName, viewModel::name, "Model name")
        LedgerTextField(state.modelRules, viewModel::rules, "Rules, one per line", singleLine = false, minLines = 3)
        val validRules = state.modelRules.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()
        SecondaryButton("Add or update model", viewModel::put, enabled = !state.loading && state.modelName.isNotBlank() && validRules.isNotEmpty() && validRules.size <= 30)
        state.draft.toSortedMap().forEach { (name, rules) ->
            LedgerCard {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("${rules.lines().count { it.isNotBlank() }} rules", color = TextSecondary)
                Row {
                    TextButton(onClick = { viewModel.edit(name, rules) }) { Text("Edit") }
                    TextButton(onClick = { viewModel.remove(name) }) { Text("Remove") }
                }
            }
        }
        PrimaryButton("Save playbook changes", viewModel::save, enabled = state.dirty && !state.loading, loading = state.saving)
    }
}
