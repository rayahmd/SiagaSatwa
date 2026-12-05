package id.siagasatwa.feature.report.lapor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.feature.report.flow.ReportFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LaporViewModel @Inject constructor(private val flow: ReportFlow) : ViewModel() {
    val draft = flow.draft
    val location = flow.location
    val aiNotice = flow.aiNotice

    private val _submitting = MutableStateFlow(false)
    val submitting = _submitting.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        flow.refreshLocation()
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
