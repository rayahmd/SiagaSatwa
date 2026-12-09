package id.siagasatwa.feature.report.lapor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.location.AddressResolver
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.feature.report.flow.ReportFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LaporViewModel @Inject constructor(
    private val flow: ReportFlow,
    private val addressResolver: AddressResolver,
) : ViewModel() {
    val draft = flow.draft
    val location = flow.location
    val aiNotice = flow.aiNotice

    private val _address = MutableStateFlow<String?>(null)
    /** Alamat jalan/desa/kecamatan hasil reverse-geocoding dari koordinat GPS atau Bidik Satwa. */
    val address = _address.asStateFlow()

    private val _submitting = MutableStateFlow(false)
    val submitting = _submitting.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        flow.refreshLocation()
        viewModelScope.launch {
            combine(location, draft) { loc, d ->
                val targetLat = d.aim?.animalLat ?: loc?.lat
                val targetLng = d.aim?.animalLng ?: loc?.lng
                val isDemo = d.aim == null && loc?.isDemo == true
                if (targetLat != null && targetLng != null && !isDemo) targetLat to targetLng else null
            }.distinctUntilChanged().collect { coords ->
                if (coords == null) {
                    _address.value = null
                } else {
                    _address.value = addressResolver.resolve(coords.first, coords.second)
                }
            }
        }
    }

    fun setEvent(e: EventType) = flow.update { it.copy(eventType = e) }
    fun setGroup(g: AnimalGroup) = flow.update { it.copy(animalGroup = g) }
    fun setUrgency(r: RiskLevel) = flow.update { it.copy(userUrgency = r) }
    fun changeCount(delta: Int) = flow.update { it.copy(count = (it.count + delta).coerceIn(1, 99)) }
    fun setDescription(text: String) = flow.setDescription(text)
    fun setManualSpecies(name: String) = flow.setManualSpecies(name, updateDraftFromTemplate = false)
    fun removePhoto() = flow.removePhoto()
    fun refreshLocation() = flow.refreshLocation()

    fun submit(onDone: (String) -> Unit) {
        if (_submitting.value) return
        viewModelScope.launch {
            _submitting.value = true
            try {
                val report = flow.submit()
                onDone(report.id)
            } catch (e: Exception) {
                _error.value = e.message ?: "Laporan gagal disimpan"
            } finally {
                _submitting.value = false
            }
        }
    }

    fun clearError() { _error.value = null }
}
