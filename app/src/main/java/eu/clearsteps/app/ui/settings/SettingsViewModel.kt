package eu.clearsteps.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.goalOn
import eu.clearsteps.app.data.Backup
import eu.clearsteps.app.data.DecodeResult
import eu.clearsteps.app.data.ExportFile
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.StepSource
import eu.clearsteps.app.health.StepSync
import eu.clearsteps.app.health.SyncResult
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsState(
    /** Null = off. */
    val goal: Int?,
    val body: Body,
    val units: Units,
    val access: Boolean,
    val background: Boolean,
    /** Goes up when everything has been replaced, so that the fields fill anew. */
    val revision: Int,
)

enum class Notice { SAVED, NOT_SAVED, READ, TOO_NEW, NOT_A_BACKUP, NOT_READ, DELETED_NOT_READ }

class SettingsViewModel(
    private val settings: Settings,
    private val repository: StepRepository,
    private val sync: StepSync,
    private val source: StepSource,
    private val backup: Backup,
    private val today: () -> LocalDate,
    /** For what is outside of the screens, such as the widget. */
    private val changed: suspend () -> Unit,
) : ViewModel() {
    private val rights = MutableStateFlow(look0())
    private val revision = MutableStateFlow(0)

    val notice = MutableStateFlow<Notice?>(null)

    /** A backup file that has been read and waits for the yes. */
    val pending = MutableStateFlow<ExportFile?>(null)

    private val person = combine(settings.body, settings.units, repository.goals, ::Triple)

    val state = combine(person, rights, revision) { (body, units, goals), (access, background), at ->
        SettingsState(goals.goalOn(today()), body, units, access, background, at)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun look0() = (source.access() == Access.GRANTED) to (source.backgroundAccess() == Access.GRANTED)

    /** After coming back, the rights may have changed. */
    fun look() {
        rights.value = look0()
    }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            changed()
        }
    }

    fun setGoal(steps: Int?) = change { repository.setGoal(today(), steps) }
    fun setBody(body: Body) = change { settings.setBody(body) }
    fun setUnits(units: Units) = change { settings.setUnits(units) }
    fun delete() = change {
        if (sync.deleteAndReadAgain() != SyncResult.DONE) notice.value = Notice.DELETED_NOT_READ
    }

    val fileName: String get() = backup.fileName()

    fun export(uri: Uri) {
        viewModelScope.launch { notice.value = if (backup.export(uri)) Notice.SAVED else Notice.NOT_SAVED }
    }

    fun read(uri: Uri) {
        viewModelScope.launch {
            when (val result = backup.read(uri)) {
                is DecodeResult.Ok -> pending.value = result.file
                DecodeResult.TooNew -> notice.value = Notice.TOO_NEW
                DecodeResult.NotABackup -> notice.value = Notice.NOT_A_BACKUP
                null -> notice.value = Notice.NOT_READ
            }
        }
    }

    fun import() {
        val file = pending.value ?: return
        pending.value = null
        viewModelScope.launch {
            backup.import(file)
            revision.value++
            notice.value = Notice.READ
            sync.sync()
        }
    }
}
