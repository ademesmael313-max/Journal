package com.ledgerline.journal.ui.screens.playbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.repo.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaybookState(
    val loading: Boolean = true,
    val draft: Map<String, String> = emptyMap(),
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val modelName: String = "",
    val modelRules: String = "",
)

class PlaybookViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val mutable = MutableStateFlow(PlaybookState())
    val state = mutable.asStateFlow()
    init {
        viewModelScope.launch {
            repository.observeProfile().collect { profile ->
                mutable.update { if (it.dirty || it.saving) it.copy(loading = false) else it.copy(loading = false, draft = profile?.playbook.orEmpty()) }
            }
        }
    }
    fun name(value: String) { mutable.update { it.copy(modelName = value.take(80)) } }
    fun rules(value: String) { mutable.update { it.copy(modelRules = value.take(4000)) } }
    fun edit(name: String, rules: String) { mutable.update { it.copy(modelName = name, modelRules = rules) } }
    fun put() {
        mutable.update {
            val rules = it.modelRules.lines().map { line -> line.trim() }.filter { line -> line.isNotBlank() }.distinct()
            if (it.modelName.isBlank() || rules.isEmpty() || rules.size > 30) it else it.copy(
                draft = it.draft + (it.modelName.trim() to rules.joinToString("\n")), dirty = true, modelName = "", modelRules = ""
            )
        }
    }
    fun remove(name: String) { mutable.update { it.copy(draft = it.draft - name, dirty = true) } }
    fun save() {
        val before = mutable.value
        if (!before.dirty || before.saving) return
        mutable.update { it.copy(saving = true) }
        viewModelScope.launch {
            repository.savePlaybook(before.draft).fold(
                onSuccess = { mutable.update { it.copy(saving = false, dirty = it.draft != before.draft, message = "Playbook saved") } },
                onFailure = { error -> mutable.update { it.copy(saving = false, message = error.message ?: "Could not save playbook") } },
            )
        }
    }
    fun dismissMessage() { mutable.update { it.copy(message = null) } }
}
