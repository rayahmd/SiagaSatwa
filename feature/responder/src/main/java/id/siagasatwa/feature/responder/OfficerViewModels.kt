package id.siagasatwa.feature.responder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.location.LocationProvider
import id.siagasatwa.core.model.Assignment
import id.siagasatwa.core.model.AssignmentInstructions
import id.siagasatwa.core.data.repository.DefaultReportRepository
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SosEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Ringkasan untuk header inbox & akun petugas. */
data class InboxCounts(val actionable: Int, val verified: Int, val assigned: Int)

internal val actionableStatuses = setOf(ReportStatus.SUBMITTED, ReportStatus.RECEIVED)

fun List<Report>.counts() = InboxCounts(
    actionable = count { it.status in actionableStatuses },
    verified = count { it.status == ReportStatus.VERIFIED },
    assigned = count { it.status == ReportStatus.HANDLED },
)

/** Pesan singkat setelah keputusan, dengan opsi urungkan. */
data class UndoNotice(val message: String, val previous: Report)

abstract class DecisionViewModel(
    protected val repository: ReportRepository,
    protected val auth: AuthRepository,
) : ViewModel() {
    private val _undo = MutableStateFlow<UndoNotice?>(null)
    val undo: StateFlow<UndoNotice?> = _undo.asStateFlow()

    protected suspend fun officerName(): String? = auth.currentUser.first()?.name

    fun verify(r: Report, species: String? = r.speciesName, level: RiskLevel = r.riskLevel) = viewModelScope.launch {
        repository.verify(r.id, species, level, officerName())
        _undo.value = UndoNotice("Laporan ${r.displayCode} diverifikasi", r)
    }

    fun reject(r: Report, reason: String) = viewModelScope.launch {
        repository.reject(r.id, reason, officerName())
        _undo.value = UndoNotice("Laporan ${r.displayCode} ditolak", r)
    }

    fun close(r: Report) = viewModelScope.launch {
        repository.close(r.id)
        _undo.value = UndoNotice("Laporan ${r.displayCode} ditandai selesai", r)
    }

    fun reopen(r: Report) = viewModelScope.launch { repository.reopen(r.id) }

    fun undo() {
        val notice = _undo.value ?: return
        _undo.value = null
        viewModelScope.launch { repository.restore(notice.previous) }
    }

    fun dismissUndo() { _undo.value = null }
}

@HiltViewModel
class InboxViewModel @Inject constructor(
    repository: ReportRepository,
    auth: AuthRepository,
    location: LocationProvider,
) : DecisionViewModel(repository, auth) {
    val reports = repository.observeInbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sos = repository.observeActiveSos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _me = MutableStateFlow<GeoPoint?>(null)
    val me: StateFlow<GeoPoint?> = _me.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDemoIfNeeded()
            refresh()
        }
        viewModelScope.launch { _me.value = location.current() }
    }

    fun refresh() = viewModelScope.launch {
        _refreshing.value = true
        repository.refreshInbox()
        _refreshing.value = false
    }

    fun resolveSos(e: SosEvent) = viewModelScope.launch { repository.resolveSos(e.id) }
}

enum class MapFilter(val label: String) { ALL("Semua"), DARURAT("Darurat"), WASPADA("Waspada"), OBSERVASI("Observasi"), SOS("SOS") }

@HiltViewModel
class OfficerMapViewModel @Inject constructor(
    repository: ReportRepository,
    auth: AuthRepository,
    location: LocationProvider,
    savedState: SavedStateHandle,
) : DecisionViewModel(repository, auth) {
    val reports = repository.observeInbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sos = repository.observeActiveSos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _me = MutableStateFlow<GeoPoint?>(null)
    val me: StateFlow<GeoPoint?> = _me.asStateFlow()
    private val _filter = MutableStateFlow(
        savedState.get<String>("filter")?.let { f -> MapFilter.entries.firstOrNull { it.name == f } } ?: MapFilter.ALL,
    )
    val filter: StateFlow<MapFilter> = _filter.asStateFlow()
    private val _selected = MutableStateFlow(savedState.get<String>("focus")?.takeIf { it.isNotBlank() })
    val selected: StateFlow<String?> = _selected.asStateFlow()
    private val _hotspots = MutableStateFlow(false)
    val hotspots: StateFlow<Boolean> = _hotspots.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDemoIfNeeded()
            repository.refreshInbox()
        }
        viewModelScope.launch { _me.value = location.current() }
    }

    fun setFilter(f: MapFilter) {
        _filter.value = f
        _selected.update { null }
    }
    fun select(id: String?) { _selected.value = id }
    fun toggleHotspots() = _hotspots.update { !it }
    fun resolveSos(id: String) = viewModelScope.launch {
        repository.resolveSos(id)
        _selected.value = null
    }
}

@HiltViewModel
class OfficerDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: ReportRepository,
    auth: AuthRepository,
) : DecisionViewModel(repository, auth) {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _species = MutableStateFlow<String?>(null)
    /** Spesies final pilihan petugas (null = ikuti saran AI teratas). */
    val species: StateFlow<String?> = _species.asStateFlow()

    fun chooseSpecies(name: String) { _species.value = name }

    fun setLevel(level: RiskLevel) = viewModelScope.launch { repository.setRiskLevel(id, level, officerName()) }

    fun verifyCurrent() {
        val r = report.value ?: return
        val chosen = _species.value ?: r.speciesName
        val final = if (chosen == null || chosen == UNIDENTIFIED) (r.animalGroup?.label ?: "Satwa tak teridentifikasi") else chosen
        verify(r, species = final, level = r.riskLevel)
    }

    companion object {
        const val UNIDENTIFIED = "Tidak teridentifikasi"
    }
}

data class AssignForm(
    val team: ResponseTeam = ResponseTeam.VILLAGE,
    val instructions: Set<String> = setOf("Giring kembali ke hutan", "Amankan warga"),
    val note: String = "",
    val alertResidents: Boolean = true,
    val busy: Boolean = false,
    val done: Assignment? = null,
)

@HiltViewModel
class AssignViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: ReportRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _form = MutableStateFlow(AssignForm())
    val form: StateFlow<AssignForm> = _form.asStateFlow()
    val alertPreview: StateFlow<String> = report.map { r ->
        r?.let { DefaultAlert.text(it) } ?: ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    init {
        // Lanjutkan isian penugasan sebelumnya bila laporan sudah pernah ditugaskan.
        viewModelScope.launch {
            val existing = repository.observe(id).first()?.assignment ?: return@launch
            _form.update { it.copy(team = existing.team, instructions = existing.instructions.toSet(), note = existing.note, alertResidents = existing.alertResidents) }
        }
    }

    fun team(t: ResponseTeam) = _form.update { it.copy(team = t) }
    fun toggleInstruction(i: String) = _form.update { f -> f.copy(instructions = if (i in f.instructions) f.instructions - i else f.instructions + i) }
    fun note(v: String) = _form.update { it.copy(note = v.take(300)) }
    fun alert(v: Boolean) = _form.update { it.copy(alertResidents = v) }

    fun submit() {
        val f = _form.value
        if (f.busy) return
        _form.update { it.copy(busy = true) }
        viewModelScope.launch {
            val assignment = Assignment(
                team = f.team,
                instructions = AssignmentInstructions.filter { it in f.instructions },
                note = f.note.trim(),
                alertResidents = f.alertResidents,
                assignedAtMillis = System.currentTimeMillis(),
                assignedBy = auth.currentUser.first()?.name,
            )
            repository.assign(id, assignment)
            _form.update { it.copy(busy = false, done = assignment) }
        }
    }
}

/** Teks peringatan sama dengan yang dikirim repository (pratinjau di layar 15). */
object DefaultAlert {
    fun text(r: Report): String = DefaultReportRepository.alertText(r).let { "${it.first}\n${it.second}" }
}

@HiltViewModel
class OfficerAccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    repository: ReportRepository,
) : ViewModel() {
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val counts = repository.observeInbox().map { it.counts() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InboxCounts(0, 0, 0))

    fun logout(done: () -> Unit) = viewModelScope.launch {
        auth.logout()
        done()
    }
}
