package com.ledgerline.journal.ui.screens.settings

import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.ledgerline.journal.data.repo.JournalBackupCodec
import com.ledgerline.journal.data.imports.Mt5CsvImport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ledgerline.journal.data.demo.DemoTrades
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.AuthRepository
import com.ledgerline.journal.data.repo.GoogleDriveSyncRepository
import com.ledgerline.journal.data.repo.NotionSyncRepository
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.SettingsProfilePage
import com.ledgerline.journal.data.repo.mergeSettingsPage
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.domain.r
import com.ledgerline.journal.ui.screens.JournalViewModel
import com.ledgerline.journal.util.TimeUtils
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

data class SettingsUiState(
    val loading: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val draft: UserProfile = UserProfile(),
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val busyLabel: String? = null,
    val tradeCount: Int = 0,
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val message: String? = null,
    val messagePage: String? = null,
    val messages: Map<String, String> = emptyMap(),
    val busyPage: String? = null,
    val notionToken: String = "",
    val notionDatabaseId: String = "",
    val notionDraftToken: String = "",
    val notionDraftDatabaseId: String = "",
    val mt5Preview: List<Trade>? = null,
    val mt5DuplicateCount: Int = 0,
)

sealed interface SettingsEvent {
    data class Message(val text: String) : SettingsEvent
}

class SettingsViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
    private val authRepository: AuthRepository?,
    private val driveSyncRepository: GoogleDriveSyncRepository,
    private val notionSyncRepository: NotionSyncRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            profile.collect { p ->
                _uiState.mutate {
                    if (p == null) {
                        it
                    } else if (it.dirty || it.saving) {
                        it.copy(profile = p, loading = false)
                    } else {
                        it.copy(profile = p, draft = p, loading = false, dirty = false)
                    }
                }
            }
        }
        viewModelScope.launch {
            trades.collect { list -> _uiState.mutate { it.copy(tradeCount = list?.size ?: 0) } }
        }
        _uiState.mutate {
            it.copy(
                notionToken = notionSyncRepository.getToken(),
                notionDatabaseId = notionSyncRepository.getDatabaseId(),
                notionDraftToken = notionSyncRepository.getToken(),
                notionDraftDatabaseId = notionSyncRepository.getDatabaseId(),
            )
        }
        authRepository?.currentUser()?.let { user ->
            _uiState.mutate {
                it.copy(
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString(),
                )
            }
        }
    }

    /* ------------------------------ profile editing ------------------------------ */

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        _uiState.mutate { state -> val draft = transform(state.draft); state.copy(draft = draft, dirty = draft != state.profile) }
    }

    fun discardChanges() {
        _uiState.mutate { it.copy(draft = it.profile, dirty = false) }
    }

    fun addStrategy(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateProfile { p -> if (clean in p.strategies) p else p.copy(strategies = p.strategies + clean) }
    }

    fun removeStrategy(name: String) = updateProfile { it.copy(strategies = it.strategies - name) }

    fun addSetup(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateProfile { p -> if (clean in p.setups) p else p.copy(setups = p.setups + clean) }
    }

    fun removeSetup(name: String) = updateProfile { it.copy(setups = it.setups - name) }

    fun saveProfile(page: SettingsProfilePage) {
        val state = _uiState.value
        if (state.saving || state.loading || state.busyLabel != null) return
        val draft = state.draft
        val pageName = page.name
        _uiState.mutate { it.copy(saving = true, messagePage = pageName, message = null) }
        viewModelScope.launch {
            profileRepository.saveSettingsPage(draft, page).fold(
                onSuccess = {
                    _uiState.mutate { current ->
                        val merged = mergeSettingsPage(current.profile, draft, page)
                        val draftNow = mergeSettingsPage(merged, current.draft, page)
                        current.copy(profile = merged, draft = draftNow, saving = false, dirty = draftNow != merged, message = "Settings saved", messagePage = pageName)
                    }
                },
                onFailure = { e -> _uiState.mutate { it.copy(saving = false, message = e.message ?: "Could not save settings", messagePage = pageName) } },
            )
        }
    }

    /* --------------------------------- actions --------------------------------- */

    fun addDemoTrades() {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val p = _uiState.value.profile
        _uiState.mutate { it.copy(busyLabel = "Adding demo trades…") }
        viewModelScope.launch {
            tradeRepository.insertAll(DemoTrades.build(accountSize = p.startingBalance, riskPercent = p.riskPercent))
                .fold(
                    onSuccess = { count ->
                        _uiState.mutate { it.copy(busyLabel = null, message = "Added $count demo trades") }
                    },
                    onFailure = { e ->
                        _uiState.mutate { it.copy(busyLabel = null, message = e.message ?: "Could not add demo trades") }
                    },
                )
        }
    }

    fun deleteAllTrades() {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        _uiState.mutate { it.copy(busyLabel = "Deleting journal…") }
        viewModelScope.launch {
            tradeRepository.deleteAll().fold(
                onSuccess = { count ->
                    _uiState.mutate { it.copy(busyLabel = null, message = "Deleted $count trades") }
                },
                onFailure = { e ->
                    _uiState.mutate { it.copy(busyLabel = null, message = e.message ?: "Could not delete trades") }
                },
            )
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch { authRepository?.signOut(); onDone() }
    }

    fun dismissMessage(page: String) {
        _uiState.mutate { it.copy(messages = it.messages - page, message = if (it.messagePage == page) null else it.message, messagePage = if (it.messagePage == page) null else it.messagePage) }
    }

    /** Whole journal as CSV — handed to the Android share sheet. */
    fun buildCsv(): String {
        val list = trades.value.orEmpty().sortedBy { it.entryTime }
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val sb = StringBuilder(2_048)
        sb.append("entryTime,exitTime,symbol,assetClass,side,timeframe,quantity,entryPrice,")
        sb.append("exitPrice,stopLoss,takeProfit,fees,pnl,rMultiple,strategy,setup,session,")
        sb.append("tags,emotion,mistakes,followedPlan,rating,notes\n")
        for (t in list) {
            sb.append(csv(formatter.format(TimeUtils.localDateTime(t.entryTime)))).append(',')
            sb.append(csv(t.exitTime?.let { formatter.format(TimeUtils.localDateTime(it)) })).append(',')
            sb.append(csv(t.displaySymbol)).append(',')
            sb.append(csv(t.assetClass.name)).append(',')
            sb.append(csv(t.side.name)).append(',')
            sb.append(csv(t.timeframe)).append(',')
            sb.append(t.quantity).append(',')
            sb.append(t.entryPrice).append(',')
            sb.append(t.exitPrice?.toString().orEmpty()).append(',')
            sb.append(t.stopLoss?.toString().orEmpty()).append(',')
            sb.append(t.takeProfit?.toString().orEmpty()).append(',')
            sb.append(t.fees).append(',')
            sb.append(round2(t.pnl)).append(',')
            sb.append(t.r?.let { round2(it) }?.toString().orEmpty()).append(',')
            sb.append(csv(t.strategy)).append(',')
            sb.append(csv(t.setup)).append(',')
            sb.append(csv(t.session.name)).append(',')
            sb.append(csv(t.tags.joinToString("|"))).append(',')
            sb.append(csv(t.emotion?.name)).append(',')
            sb.append(csv(t.mistakes.joinToString("|") { it.name })).append(',')
            sb.append(t.followedPlan).append(',')
            sb.append(t.rating).append(',')
            sb.append(csv(t.notes))
            sb.append('\n')
        }
        return sb.toString()
    }

    private fun round2(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)

    private fun csv(value: String?): String {
        val v = value ?: ""
        return if (v.any { it == ',' || it == '"' || it == '\n' || it == ';' }) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else {
            v
        }
    }

    fun previewMt5(context: Context, uri: Uri, account: String, timeZone: String) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        if (trades.value == null) { _uiState.mutate { it.copy(message = "Journal is still loading.") }; return }
        _uiState.mutate { it.copy(busyLabel = "Reading MT5 CSV…", mt5Preview = null) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val zone = java.time.ZoneId.of(timeZone.trim())
                    val input = context.contentResolver.openInputStream(uri) ?: error("Could not open CSV")
                    val bytes = input.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            require(out.size() + count <= 5_000_000) { "File exceeds 5 MB." }
                            out.write(buffer, 0, count)
                        }
                        out.toByteArray()
                    }
                    val decoder = Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    Mt5CsvImport.parse(decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString(), account, zone)
                }
            }
            result.fold(onSuccess = { rows ->
                val existing = trades.value.orEmpty().map { it.id }.toSet()
                _uiState.mutate { it.copy(busyLabel = null, mt5Preview = rows.filterNot { row -> row.id in existing }, mt5DuplicateCount = rows.count { row -> row.id in existing }) }
            }, onFailure = { error ->
                _uiState.mutate { it.copy(busyLabel = null, message = error.message ?: "Could not read MT5 CSV") }
            })
        }
    }

    fun cancelMt5Preview() { _uiState.mutate { it.copy(mt5Preview = null) } }

    fun importMt5() {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val rows = _uiState.value.mt5Preview ?: return
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(busyLabel = "Importing positions…", mt5Preview = null) }
        viewModelScope.launch {
            var imported = 0
            val outcome = runCatching {
                val existing = trades.value?.map { it.id }?.toSet() ?: error("Journal is not loaded")
                for (trade in rows) {
                    if (trade.id !in existing) { tradeRepository.save(trade).getOrThrow(); imported++ }
                }
            }
            _uiState.mutate { it.copy(busyLabel = null, message = outcome.fold({ "Imported $imported MT5 positions." }, { e -> "Import stopped after $imported positions: ${e.message ?: "unknown error"}" })) }
        }
    }

    fun exportBackup(context: Context, uri: Uri) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val snapshot = trades.value
        if (snapshot == null || _uiState.value.loading) {
            _uiState.mutate { it.copy(message = "Journal is still loading; try again.") }
            return
        }
        val currentProfile = _uiState.value.profile
        _uiState.mutate { it.copy(busyLabel = "Exporting backup…") }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val text = JournalBackupCodec.encode(currentProfile, snapshot)
                    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open backup file")
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                }
            }
            _uiState.mutate { it.copy(busyLabel = null, message = result.fold({ "Backup exported (${snapshot.size} trades). Screenshots are not included." }, { e -> e.message ?: "Export failed" })) }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val currentTrades = trades.value
        if (currentTrades == null || _uiState.value.loading) {
            _uiState.mutate { it.copy(message = "Journal is still loading; try again.") }
            return
        }
        val screenshots = currentTrades.associate { it.id to it.screenshotUri }
        _uiState.mutate { it.copy(busyLabel = "Restoring backup…") }
        viewModelScope.launch {
            var restored = 0
            val result = runCatching {
                val backup = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: error("Could not open backup")
                    val bytes = input.use { stream ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            require(output.size() + count <= 10 * 1024 * 1024) { "Backup is larger than 10 MB" }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    require(bytes.size <= 10 * 1024 * 1024) { "Backup is larger than 10 MB" }
                    JournalBackupCodec.decode(bytes.toString(Charsets.UTF_8))
                }
                for (trade in backup.trades) {
                    tradeRepository.save(restoredTrade(trade, screenshots)).getOrThrow()
                    restored++
                }
                val current = _uiState.value.profile
                profileRepository.save(restoredProfile(backup.profile, current)).getOrThrow()
            }
            _uiState.mutate { it.copy(busyLabel = null, message = result.fold({ "Restored $restored trades and settings." }, { e -> "Restore stopped after $restored trades: ${e.message ?: "unknown error"}" })) }
        }
    }

    fun backupToGoogleDrive(email: String) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val snapshot = trades.value
        if (snapshot == null || _uiState.value.loading) {
            _uiState.mutate { it.copy(message = "Journal is still loading; try again.") }
            return
        }
        val currentProfile = _uiState.value.profile
        _uiState.mutate { it.copy(busyLabel = "Backing up to Google Drive…") }
        viewModelScope.launch {
            val result = driveSyncRepository.backupToDrive(currentProfile, snapshot, email)
            _uiState.mutate { it.copy(busyLabel = null, message = result.fold({ "$it Screenshots are not included." }, { e -> e.message ?: "Google Drive backup failed" })) }
        }
    }

    fun restoreFromGoogleDrive(email: String) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "DATA", busyPage = "DATA", message = null) }
        val currentTrades = trades.value
        if (currentTrades == null || _uiState.value.loading) {
            _uiState.mutate { it.copy(message = "Journal is still loading; try again.") }
            return
        }
        val screenshots = currentTrades.associate { it.id to it.screenshotUri }
        _uiState.mutate { it.copy(busyLabel = "Restoring from Google Drive…") }
        viewModelScope.launch {
            var restored = 0
            val result = runCatching {
                val backup = driveSyncRepository.restoreFromDrive(email).getOrThrow()
                for (trade in backup.trades) {
                    tradeRepository.save(restoredTrade(trade, screenshots)).getOrThrow()
                    restored++
                }
                val current = _uiState.value.profile
                profileRepository.save(restoredProfile(backup.profile, current)).getOrThrow()
            }
            _uiState.mutate { it.copy(busyLabel = null, message = result.fold({ "Restored $restored trades and settings." }, { e -> "Restore stopped after $restored trades: ${e.message ?: "unknown error"}" })) }
        }
    }

    fun editNotionToken(value: String) { _uiState.mutate { it.copy(notionDraftToken = value) } }
    fun editNotionDatabaseId(value: String) { _uiState.mutate { it.copy(notionDraftDatabaseId = value) } }
    fun discardNotionChanges() { _uiState.mutate { it.copy(notionDraftToken = it.notionToken, notionDraftDatabaseId = it.notionDatabaseId) } }

    fun updateNotionConfig(token: String, databaseId: String) {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "INTEGRATIONS", busyPage = "INTEGRATIONS", message = null) }
        notionSyncRepository.saveConfig(token, databaseId)
        _uiState.mutate {
            it.copy(
                notionToken = token.trim(),
                notionDatabaseId = databaseId.trim(),
                notionDraftToken = token.trim(),
                notionDraftDatabaseId = databaseId.trim(),
                message = "Notion settings saved",
            )
        }
    }

    fun syncToNotion() {
        if (_uiState.value.busyLabel != null || _uiState.value.saving) return
        _uiState.mutate { it.copy(messagePage = "INTEGRATIONS", busyPage = "INTEGRATIONS", message = null, busyLabel = "Syncing trades to Notion…") }
        viewModelScope.launch {
            val currentTrades = trades.value.orEmpty()
            notionSyncRepository.syncTrades(currentTrades).fold(
                onSuccess = { msg ->
                    _uiState.mutate { it.copy(busyLabel = null, message = msg) }
                },
                onFailure = { e ->
                    _uiState.mutate { it.copy(busyLabel = null, message = e.message ?: "Notion sync failed") }
                },
            )
        }
    }
}

private inline fun MutableStateFlow<SettingsUiState>.mutate(crossinline transform: (SettingsUiState) -> SettingsUiState) {
    update { old ->
        val next = transform(old)
        val page = next.messagePage
        val message = next.message
        if (page != null && message != null) next.copy(messages = next.messages + (page to message)) else next
    }
}
