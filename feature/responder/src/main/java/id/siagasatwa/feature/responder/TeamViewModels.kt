package id.siagasatwa.feature.responder

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.auth.AuthResult
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.data.repository.TeamRepository
import id.siagasatwa.core.location.AddressResolver
import id.siagasatwa.core.location.LocationProvider
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResponseTeam
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/** Ringkasan angka tugas Tim Lapangan. */
data class TeamTaskCounts(val waiting: Int, val inProgress: Int, val completed: Int)

fun List<Report>.teamCounts() = TeamTaskCounts(
    waiting = count { it.status == ReportStatus.HANDLED },
    inProgress = count { it.status == ReportStatus.EN_ROUTE || it.status == ReportStatus.ON_SITE },
    completed = count { it.status == ReportStatus.CLOSED },
)

private fun resolveTeam(
    teamId: String?,
    email: String?,
    teams: List<ResponseTeam>,
): ResponseTeam? {
    if (!teamId.isNullOrBlank()) {
        teams.firstOrNull { it.id == teamId }?.let { return it }
    }
    val norm = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
    return teams.firstOrNull { it.accountEmail?.trim()?.lowercase() == norm }
}

@HiltViewModel
class TeamTasksViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val auth: AuthRepository,
    private val teamRepository: TeamRepository,
    private val location: LocationProvider,
    private val addressResolver: AddressResolver,
    private val prefs: UserPreferences,
) : ViewModel() {
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val team: StateFlow<ResponseTeam?> = combine(auth.currentUser, teamRepository.teams) { u, list ->
        resolveTeam(u?.teamId, u?.email, list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val tasks: StateFlow<List<Report>> = team.flatMapLatest { t ->
        if (t == null) flowOf(emptyList()) else repository.observeTeamTasks(t.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Jumlah tugas baru/update yang belum dilihat pada lonceng notifikasi tim. */
    val unseenCount: StateFlow<Int> = combine(tasks, prefs.lastSeenStatusAt) { list, seen ->
        list.count { it.status == ReportStatus.HANDLED && it.updatedAtMillis > seen }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        refresh()
    }

    fun markNotificationsSeen() = viewModelScope.launch { prefs.markStatusSeen() }

    fun refresh() = viewModelScope.launch {
        _refreshing.value = true
        runCatching { teamRepository.refresh() }
        val u = auth.currentUser.first()
        val email = u?.email
        if (!email.isNullOrBlank()) {
            repository.refreshTeamTasks(email)
        }
        // Kirim posisi GPS terbaru Tim Lapangan agar Petugas mendapat jarak & ETA akurat.
        val myTeam = resolveTeam(u?.teamId, email, teamRepository.teams.first())
        if (myTeam != null) {
            runCatching {
                val pt = location.current()
                if (!pt.isDemo) {
                    val addr = addressResolver.resolve(pt.lat, pt.lng)
                    teamRepository.updateTeamLocation(myTeam.id, pt.lat, pt.lng, addr)
                }
            }
        }
        _refreshing.value = false
    }

    fun markEnRoute(id: String) = viewModelScope.launch { repository.markEnRoute(id) }
    fun markOnSite(id: String) = viewModelScope.launch { repository.markOnSite(id) }
}

@HiltViewModel
class TeamMapViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val auth: AuthRepository,
    private val teamRepository: TeamRepository,
    location: LocationProvider,
    savedState: SavedStateHandle,
) : ViewModel() {
    val team: StateFlow<ResponseTeam?> = combine(auth.currentUser, teamRepository.teams) { u, list ->
        resolveTeam(u?.teamId, u?.email, list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val tasks: StateFlow<List<Report>> = team.flatMapLatest { t ->
        if (t == null) flowOf(emptyList()) else repository.observeTeamTasks(t.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _me = MutableStateFlow<GeoPoint?>(null)
    val me: StateFlow<GeoPoint?> = _me.asStateFlow()

    private val _selected = MutableStateFlow(savedState.get<String>("focus")?.takeIf { it.isNotBlank() })
    val selected: StateFlow<String?> = _selected.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { teamRepository.refresh() }
            auth.currentUser.first()?.email?.takeIf { it.isNotBlank() }?.let { repository.refreshTeamTasks(it) }
        }
        viewModelScope.launch { _me.value = location.current() }
    }

    fun select(id: String?) { _selected.value = id }
}

@HiltViewModel
class TeamTaskDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: ReportRepository,
    private val addressResolver: AddressResolver,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _address = MutableStateFlow<String?>(null)
    val address: StateFlow<String?> = _address.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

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

    fun markEnRoute() = viewModelScope.launch {
        _busy.value = true
        repository.markEnRoute(id)
        _busy.value = false
    }

    fun markOnSite() = viewModelScope.launch {
        _busy.value = true
        repository.markOnSite(id)
        _busy.value = false
    }

    fun complete(outcome: String, note: String, photoPath: String?, onDone: () -> Unit = {}) = viewModelScope.launch {
        _busy.value = true
        repository.completeTask(id, outcome, note, photoPath)
        _busy.value = false
        onDone()
    }

    fun saveResolutionBitmap(bitmap: Bitmap): String? = runCatching {
        val dir = File(context.cacheDir, "resolution_photos").apply { mkdirs() }
        val file = File(dir, "${id}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out) }
        file.absolutePath
    }.getOrNull()

    fun copyResolutionUri(uri: Uri): String? = runCatching {
        val dir = File(context.cacheDir, "resolution_photos").apply { mkdirs() }
        val file = File(dir, "${id}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        } ?: return null
        file.absolutePath
    }.getOrNull()
}

@HiltViewModel
class TeamAccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val repository: ReportRepository,
    private val teamRepository: TeamRepository,
    private val location: LocationProvider,
    private val addressResolver: AddressResolver,
) : ViewModel() {
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val team: StateFlow<ResponseTeam?> = combine(auth.currentUser, teamRepository.teams) { u, list ->
        resolveTeam(u?.teamId, u?.email, list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val counts: StateFlow<TeamTaskCounts> = team.flatMapLatest { t ->
        if (t == null) flowOf(TeamTaskCounts(0, 0, 0))
        else repository.observeTeamTasks(t.id).map { it.teamCounts() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamTaskCounts(0, 0, 0))

    private val _updatingLocation = MutableStateFlow(false)
    val updatingLocation: StateFlow<Boolean> = _updatingLocation.asStateFlow()

    private val _savingProfile = MutableStateFlow(false)
    val savingProfile: StateFlow<Boolean> = _savingProfile.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { teamRepository.refresh() }
            auth.currentUser.first()?.email?.takeIf { it.isNotBlank() }?.let { repository.refreshTeamTasks(it) }
        }
    }

    fun clearError() { _saveError.value = null }

    fun saveAccount(
        label: String,
        code: String,
        phone: String,
        domicile: String,
        onSaved: () -> Unit,
    ) = viewModelScope.launch {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank()) {
            _saveError.value = "Nama tim wajib diisi."
            return@launch
        }
        _savingProfile.value = true
        _saveError.value = null
        val currentTeam = team.value
        if (currentTeam != null) {
            teamRepository.updateTeamIdentity(
                teamId = currentTeam.id,
                label = cleanLabel,
                code = code,
                phone = phone,
                domicile = domicile,
            )
        }
        val currentUser = user.value
        val result = if (currentUser != null) {
            auth.updateProfile(
                name = cleanLabel,
                email = currentUser.email,
                phone = phone.trim(),
                domicile = domicile.trim(),
            )
        } else {
            null
        }
        _savingProfile.value = false
        when (result) {
            is AuthResult.Error -> _saveError.value = result.message
            else -> onSaved()
        }
    }

    fun updateMyLocation() = viewModelScope.launch {
        val myTeam = team.value ?: return@launch
        _updatingLocation.value = true
        runCatching {
            val pt = location.current()
            val addr = if (!pt.isDemo) addressResolver.resolve(pt.lat, pt.lng) else null
            teamRepository.updateTeamLocation(myTeam.id, pt.lat, pt.lng, addr ?: "Lokasi GPS tim")
        }
        _updatingLocation.value = false
    }

    fun logout(done: () -> Unit) = viewModelScope.launch {
        auth.logout()
        done()
    }
}
