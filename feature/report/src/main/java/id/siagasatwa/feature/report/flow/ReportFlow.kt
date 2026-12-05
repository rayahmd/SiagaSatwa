package id.siagasatwa.feature.report.flow

import id.siagasatwa.core.ai.AiInput
import id.siagasatwa.core.ai.AiOutcome
import id.siagasatwa.core.ai.AiRepository
import id.siagasatwa.core.ai.RegionSpecies
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.location.LocationProvider
import id.siagasatwa.core.model.AimResult
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportDraft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Status laporan yang sedang dibuat, dibagi antara layar Lapor Cepat, Kamera, Bidik Satwa,
 * dan Hasil AI. Hidup selama proses aplikasi; di-reset setelah laporan terkirim.
 */
@Singleton
class ReportFlow @Inject constructor(
    private val ai: AiRepository,
    private val reports: ReportRepository,
    private val locationProvider: LocationProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var aiJob: Job? = null

    private val _draft = MutableStateFlow(ReportDraft())
    val draft: StateFlow<ReportDraft> = _draft.asStateFlow()

    private val _location = MutableStateFlow<GeoPoint?>(null)
    val location: StateFlow<GeoPoint?> = _location.asStateFlow()

    /** Pesan tentang AI: mode demo, offline, atau gagal. */
    private val _aiNotice = MutableStateFlow<String?>(null)
    val aiNotice: StateFlow<String?> = _aiNotice.asStateFlow()

    fun refreshLocation() {
        scope.launch { _location.value = locationProvider.current() }
    }

    fun update(transform: (ReportDraft) -> ReportDraft) = _draft.update(transform)

    fun setDescription(text: String) = _draft.update {
        val source = when (it.descriptionSource) {
            DescriptionSource.AI_DRAFT, DescriptionSource.AI_DRAFT_EDITED ->
                if (text.isBlank()) DescriptionSource.MANUAL else DescriptionSource.AI_DRAFT_EDITED
            DescriptionSource.MANUAL -> DescriptionSource.MANUAL
        }
        it.copy(description = text, descriptionSource = source)
    }

    fun setAim(aim: AimResult) = _draft.update { it.copy(aim = aim) }

    fun removePhoto() {
        aiJob?.cancel()
        _aiNotice.value = null
        _draft.update {
            it.copy(
                photoPath = null, photoOrientation = null, aiCandidates = emptyList(), aiRunning = false,
                description = if (it.descriptionSource == DescriptionSource.AI_DRAFT) "" else it.description,
                descriptionSource = if (it.descriptionSource == DescriptionSource.AI_DRAFT) DescriptionSource.MANUAL else it.descriptionSource,
            )
        }
    }

    /** Foto baru → satu panggilan LLM (AI-1 + AI-8). Offline → ditunda, draf dari template. */
    fun onPhotoCaptured(path: String, orientation: Triple<Double, Double, Double>?) {
        _draft.update {
            it.copy(
                photoPath = path,
                photoOrientation = orientation,
                aiRunning = true,
                aiCandidates = emptyList(),
                selectedCandidate = 0,
                manualSpecies = null,
            )
        }
        _aiNotice.value = null
        aiJob?.cancel()
        aiJob = scope.launch {
            val loc = _location.value ?: locationProvider.current().also { _location.value = it }
            val d = _draft.value
            val outcome = ai.identify(
                AiInput(
                    photoPath = path,
                    lat = loc.lat,
                    lng = loc.lng,
                    regionId = RegionSpecies.DEFAULT_REGION,
                    group = d.animalGroup,
                    count = d.count,
                    urgency = d.userUrgency,
                    distanceM = d.aim?.distanceM,
                    bearingDeg = d.aim?.azimuthTrueDeg,
                    cardinal = d.aim?.azimuthTrueDeg?.let { GeoMath.cardinal(it) },
                ),
            )
            when (outcome) {
                is AiOutcome.Success -> {
                    _draft.update {
                        val keepManual = it.descriptionSource == DescriptionSource.MANUAL && it.description.isNotBlank()
                        it.copy(
                            aiRunning = false,
                            aiCandidates = outcome.candidates,
                            selectedCandidate = 0,
                            description = if (keepManual) it.description else outcome.draft,
                            descriptionSource = if (keepManual) DescriptionSource.MANUAL else DescriptionSource.AI_DRAFT,
                        )
                    }
                    _aiNotice.value = if (outcome.isDemo) "Mode demo: hasil AI tiruan" else null
                }
                is AiOutcome.Deferred -> {
                    _draft.update {
                        it.copy(
                            aiRunning = false,
                            description = it.description.ifBlank { outcome.templateDraft },
                            descriptionSource = if (it.description.isBlank()) DescriptionSource.AI_DRAFT else it.descriptionSource,
                        )
                    }
                    _aiNotice.value = outcome.reason
                }
            }
        }
    }

    fun selectCandidate(index: Int) = _draft.update { d ->
        val chosen = d.aiCandidates.getOrNull(index) ?: return@update d
        val previous = d.selectedSpecies
        val newDescription = if (d.descriptionSource == DescriptionSource.AI_DRAFT && previous != null) {
            d.description.replace(previous.species.lowercase(), chosen.species.lowercase(), ignoreCase = true)
        } else d.description
        d.copy(selectedCandidate = index, manualSpecies = null, description = newDescription)
    }

    /** Simpan nama satwa manual (dari layar Hasil AI saat tidak cocok, atau langsung di form Lapor). */
    fun setManualSpecies(rawName: String, updateDraftFromTemplate: Boolean = true) = _draft.update { d ->
        val candidate = RegionSpecies.toManualCandidate(rawName)
        val shouldReplaceDraft = updateDraftFromTemplate && candidate != null &&
            (d.description.isBlank() || d.descriptionSource == DescriptionSource.AI_DRAFT)
        val newDescription = if (shouldReplaceDraft) {
            ai.templateDraft(
                d.count,
                candidate!!.species.lowercase(),
                d.aim?.distanceM,
                d.aim?.azimuthTrueDeg?.let { GeoMath.cardinal(it) },
            )
        } else d.description
        val newSource = if (shouldReplaceDraft) DescriptionSource.MANUAL else d.descriptionSource
        d.copy(manualSpecies = candidate, description = newDescription, descriptionSource = newSource)
    }

    /** Lewati spesies AI maupun manual (kembali ke form Lapor tanpa nama spesies). */
    fun clearSpeciesSelection() {
        aiJob?.cancel()
        _draft.update { d ->
            val clearDraft = d.descriptionSource == DescriptionSource.AI_DRAFT
            d.copy(
                aiRunning = false,
                aiCandidates = emptyList(),
                selectedCandidate = 0,
                manualSpecies = null,
                description = if (clearDraft) "" else d.description,
                descriptionSource = if (clearDraft) DescriptionSource.MANUAL else d.descriptionSource,
            )
        }
    }

    suspend fun submit(): Report {
        val loc = _location.value ?: locationProvider.current()
        val report = reports.submit(_draft.value, loc)
        reset()
        return report
    }

    fun reset() {
        aiJob?.cancel()
        _aiNotice.value = null
        _draft.value = ReportDraft()
    }
}
