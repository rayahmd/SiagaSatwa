package id.siagasatwa.feature.responder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.auth.AuthResult
import id.siagasatwa.core.data.auth.AuthValidation
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.OfficerRepository
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.data.repository.TeamRepository
import id.siagasatwa.core.location.AddressResolver
import id.siagasatwa.core.location.GeoMath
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
import kotlinx.coroutines.flow.combine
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
    assigned = count { it.status in setOf(ReportStatus.HANDLED, ReportStatus.EN_ROUTE, ReportStatus.ON_SITE) },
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
    private val teamRepository: TeamRepository,
    private val officerRepository: OfficerRepository,
    private val location: LocationProvider,
    private val addressResolver: AddressResolver,
    private val prefs: UserPreferences,
) : DecisionViewModel(repository, auth) {
    val reports = repository.observeInbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sos = repository.observeActiveSos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val teams = teamRepository.teams.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unseenCount: StateFlow<Int> = combine(reports, sos, prefs.lastSeenStatusAt) { list, activeSos, seen ->
        activeSos.size + list.count { it.status in actionableStatuses && it.updatedAtMillis > seen }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    private val _me = MutableStateFlow<GeoPoint?>(null)
    val me: StateFlow<GeoPoint?> = _me.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDemoIfNeeded()
            refresh()
        }
        syncOfficerLocation()
    }

    private fun syncOfficerLocation() = viewModelScope.launch {
        val pt = runCatching { location.current() }.getOrNull() ?: return@launch
        _me.value = pt
        if (!pt.isDemo) {
            val addr = runCatching { addressResolver.resolve(pt.lat, pt.lng) }.getOrNull()
            officerRepository.updateMyLocation(pt.lat, pt.lng, addr)
        }
    }

    fun markNotificationsSeen() = viewModelScope.launch { prefs.markStatusSeen() }

    fun refresh() = viewModelScope.launch {
        _refreshing.value = true
        repository.refreshInbox()
        runCatching { teamRepository.refresh() }
        syncOfficerLocation()
        _refreshing.value = false
    }

    fun resolveSos(e: SosEvent) = viewModelScope.launch { repository.resolveSos(e.id) }
}

enum class MapFilter(val label: String) {
    ALL("Semua"),
    DARURAT("Darurat"),
    WASPADA("Waspada"),
    OBSERVASI("Observasi"),
    SOS("SOS"),
    TIM("Tim"),
}

@HiltViewModel
class OfficerMapViewModel @Inject constructor(
    repository: ReportRepository,
    auth: AuthRepository,
    private val teamRepository: TeamRepository,
    location: LocationProvider,
    savedState: SavedStateHandle,
) : DecisionViewModel(repository, auth) {
    val reports = repository.observeInbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sos = repository.observeActiveSos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val teams = teamRepository.teams.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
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
            runCatching { teamRepository.refresh() }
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
    private val addressResolver: AddressResolver,
) : DecisionViewModel(repository, auth) {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _species = MutableStateFlow<String?>(null)
    /** Spesies final pilihan petugas (null = ikuti saran AI teratas). */
    val species: StateFlow<String?> = _species.asStateFlow()

    private val _address = MutableStateFlow<String?>(null)
    /** Alamat jalan/desa/kecamatan hasil reverse-geocoding (gratis via Android Geocoder). */
    val address: StateFlow<String?> = _address.asStateFlow()

    init {
        viewModelScope.launch {
            report.collect { r ->
                if (r != null && _address.value == null) {
                    val resolved = addressResolver.resolve(r.bestLat, r.bestLng)
                    if (!resolved.isNullOrBlank()) _address.value = resolved
                }
            }
        }
    }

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

/** Pilihan tim pada layar Tugaskan Tim, dilengkapi jarak & ETA otomatis dari posisi tim ke TKP. */
data class TeamOption(
    val team: ResponseTeam,
    val distanceM: Double?,
    val etaMinutes: Int,
    val isDynamicEta: Boolean,
)

data class AssignForm(
    val team: ResponseTeam? = null,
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
    private val teamRepository: TeamRepository,
) : ViewModel() {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val teamOptions: StateFlow<List<TeamOption>> = combine(teamRepository.teams, report) { list, r ->
        val options = list.map { t ->
            val dist = if (r != null && t.hasLocation) {
                GeoMath.haversineM(t.lat!!, t.lng!!, r.bestLat, r.bestLng)
            } else null
            TeamOption(
                team = t,
                distanceM = dist,
                etaMinutes = dist?.let { GeoMath.estimateEtaMinutes(it) } ?: t.etaMinutes,
                isDynamicEta = dist != null,
            )
        }
        // Urutkan tim yang memiliki posisi GPS berdasarkan jarak terdekat ke TKP.
        val withLoc = options.filter { it.distanceM != null }.sortedBy { it.distanceM }
        val withoutLoc = options.filter { it.distanceM == null }
        withLoc + withoutLoc
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _form = MutableStateFlow(AssignForm())
    val form: StateFlow<AssignForm> = _form.asStateFlow()
    val alertPreview: StateFlow<String> = report.map { r ->
        r?.let { DefaultAlert.text(it) } ?: ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    init {
        viewModelScope.launch { teamRepository.refresh() }
        // Pastikan tim yang terpilih selalu valid sesuai daftar tim aktif.
        viewModelScope.launch {
            teamOptions.collect { options ->
                val cur = _form.value.team
                when {
                    options.isEmpty() -> if (cur != null) _form.update { it.copy(team = null) }
                    cur == null || options.none { it.team.id == cur.id } -> _form.update { it.copy(team = options.first().team) }
                }
            }
        }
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
        val selected = f.team ?: return
        if (f.busy) return
        _form.update { it.copy(busy = true) }
        viewModelScope.launch {
            val matched = teamOptions.value.firstOrNull { it.team.id == selected.id }
            val resolvedTeam = matched?.team?.copy(etaMinutes = matched.etaMinutes) ?: selected
            val assignment = Assignment(
                team = resolvedTeam,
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

enum class TeamLocationAction { KEEP, SET_CURRENT_GPS, CLEAR }

@HiltViewModel
class OfficerAccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val repository: ReportRepository,
    private val teamRepository: TeamRepository,
    private val officerRepository: OfficerRepository,
    private val location: LocationProvider,
    private val addressResolver: AddressResolver,
) : ViewModel() {
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val counts = repository.observeInbox().map { it.counts() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InboxCounts(0, 0, 0))
    val teams: StateFlow<List<ResponseTeam>> = teamRepository.teams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val myLocationLabel: StateFlow<String?> = officerRepository.myLocationLabel
    val myLocationUpdatedAt: StateFlow<Long?> = officerRepository.myLocationUpdatedAt

    private val _updatingLocation = MutableStateFlow(false)
    val updatingLocation: StateFlow<Boolean> = _updatingLocation.asStateFlow()

    private val _savingProfile = MutableStateFlow(false)
    val savingProfile: StateFlow<Boolean> = _savingProfile.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    private val _teamFormBusy = MutableStateFlow(false)
    val teamFormBusy: StateFlow<Boolean> = _teamFormBusy.asStateFlow()

    private val _teamFormError = MutableStateFlow<String?>(null)
    val teamFormError: StateFlow<String?> = _teamFormError.asStateFlow()

    init {
        viewModelScope.launch {
            teamRepository.refresh()
            officerRepository.loadMyLocation()
            val pt = runCatching { location.current() }.getOrNull()
            if (pt != null && !pt.isDemo) {
                val addr = runCatching { addressResolver.resolve(pt.lat, pt.lng) }.getOrNull()
                officerRepository.updateMyLocation(pt.lat, pt.lng, addr)
            }
        }
    }

    fun updateMyLocation() = viewModelScope.launch {
        _updatingLocation.value = true
        runCatching {
            val pt = location.current()
            if (!pt.isDemo) {
                val addr = runCatching { addressResolver.resolve(pt.lat, pt.lng) }.getOrNull()
                officerRepository.updateMyLocation(pt.lat, pt.lng, addr)
            }
        }
        _updatingLocation.value = false
    }

    fun clearProfileError() { _saveError.value = null }
    fun clearTeamError() { _teamFormError.value = null }

    fun saveAccount(
        name: String,
        phone: String,
        domicile: String,
        onSaved: () -> Unit,
    ) = viewModelScope.launch {
        val currentUser = user.value ?: return@launch
        _savingProfile.value = true
        _saveError.value = null
        val result = auth.updateProfile(
            name = name.trim(),
            email = currentUser.email,
            phone = phone.trim(),
            domicile = domicile.trim(),
        )
        _savingProfile.value = false
        when (result) {
            is AuthResult.Error -> _saveError.value = result.message
            is AuthResult.Success -> onSaved()
        }
    }

    fun addTeam(
        label: String,
        detail: String,
        accountEmail: String?,
        initialPassword: String?,
        useCurrentGps: Boolean,
        onDone: () -> Unit = {},
    ) = viewModelScope.launch {
        val cleanEmail = accountEmail?.trim()?.takeIf { it.isNotBlank() }
        val cleanPass = initialPassword?.takeIf { it.isNotBlank() }
        if (cleanPass != null && cleanEmail == null) {
            _teamFormError.value = "Isi email akun tim jika ingin membuat kata sandi login."
            return@launch
        }
        if (cleanEmail != null) {
            AuthValidation.email(cleanEmail)?.let {
                _teamFormError.value = it
                return@launch
            }
        }
        if (cleanPass != null) {
            AuthValidation.password(cleanPass)?.let {
                _teamFormError.value = it
                return@launch
            }
        }
        _teamFormBusy.value = true
        _teamFormError.value = null
        val created = runCatching {
            val pt = if (useCurrentGps) runCatching { location.current() }.getOrNull() else null
            val addr = if (pt != null && !pt.isDemo) addressResolver.resolve(pt.lat, pt.lng) else null
            teamRepository.addTeam(
                label = label,
                detail = detail,
                accountEmail = cleanEmail,
                lat = pt?.lat,
                lng = pt?.lng,
                locationLabel = addr ?: if (pt != null) "Posko tim" else null,
            )
        }.onFailure {
            _teamFormError.value = it.localizedMessage ?: "Gagal menambah tim."
        }.getOrNull()
        if (created != null && cleanEmail != null && cleanPass != null) {
            val err = auth.provisionTeamAccount(created.label, cleanEmail, cleanPass, created.id)
            if (err != null) {
                _teamFormBusy.value = false
                _teamFormError.value = "Tim tersimpan, tetapi akun login gagal dibuat: $err"
                return@launch
            }
        }
        _teamFormBusy.value = false
        if (created != null) onDone()
    }

    fun updateTeam(
        teamId: String,
        label: String,
        detail: String,
        accountEmail: String?,
        locationAction: TeamLocationAction = TeamLocationAction.KEEP,
    ) = viewModelScope.launch {
        runCatching {
            when (locationAction) {
                TeamLocationAction.KEEP -> {
                    teamRepository.updateTeam(
                        teamId = teamId,
                        label = label,
                        detail = detail,
                        accountEmail = accountEmail,
                        updateLocation = false,
                    )
                }
                TeamLocationAction.SET_CURRENT_GPS -> {
                    val pt = location.current()
                    val addr = if (!pt.isDemo) addressResolver.resolve(pt.lat, pt.lng) else null
                    teamRepository.updateTeam(
                        teamId = teamId,
                        label = label,
                        detail = detail,
                        accountEmail = accountEmail,
                        lat = pt.lat,
                        lng = pt.lng,
                        locationLabel = addr ?: "Posko tim",
                        updateLocation = true,
                    )
                }
                TeamLocationAction.CLEAR -> {
                    teamRepository.updateTeam(
                        teamId = teamId,
                        label = label,
                        detail = detail,
                        accountEmail = accountEmail,
                        lat = null,
                        lng = null,
                        locationLabel = null,
                        updateLocation = true,
                    )
                }
            }
            repository.syncAssignedTeamEmail(teamId, accountEmail)
        }
    }

    fun removeTeam(id: String) = viewModelScope.launch {
        runCatching { teamRepository.removeTeam(id) }
    }

    fun logout(done: () -> Unit) = viewModelScope.launch {
        auth.logout()
        done()
    }
}
