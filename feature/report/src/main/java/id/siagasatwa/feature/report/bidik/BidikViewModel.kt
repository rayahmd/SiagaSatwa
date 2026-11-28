package id.siagasatwa.feature.report.bidik

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.location.Declination
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.location.LocationProvider
import id.siagasatwa.core.model.AimResult
import id.siagasatwa.core.model.DistanceBucket
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.sensor.OrientationReading
import id.siagasatwa.core.sensor.OrientationTracker
import id.siagasatwa.feature.report.flow.ReportFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BidikStep { DIRECTION, DISTANCE, RESULT }

data class BidikState(
    val step: BidikStep = BidikStep.DIRECTION,
    val lockedAzimuthTrue: Double? = null,
    val lockedAccuracy: HeadingAccuracy = HeadingAccuracy.MEDIUM,
    val lockedPitch: Double? = null,
    val lockedRoll: Double? = null,
    val distanceM: Double? = null,
    val distanceMethod: DistanceMethod = DistanceMethod.NONE,
    val uncertaintyM: Double? = null,
    val animal: Pair<Double, Double>? = null,
    val message: String? = null,
    val calibrationDismissed: Boolean = false,
)

/** S1 (arah), S2 (jarak), S3 (proyeksi), S10 (kalibrasi) — PRD Bagian 8. */
@HiltViewModel
class BidikViewModel @Inject constructor(
    private val tracker: OrientationTracker,
    private val locationProvider: LocationProvider,
    private val prefs: UserPreferences,
    private val flow: ReportFlow,
) : ViewModel() {

    val availability = tracker.availability

    /** Sensor hanya aktif selama layar terlihat (WhileSubscribed + collectAsStateWithLifecycle). */
    val reading: StateFlow<OrientationReading?> =
        tracker.readings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), null)

    private val _state = MutableStateFlow(BidikState())
    val state: StateFlow<BidikState> = _state.asStateFlow()

    private var origin: GeoPoint? = flow.location.value

    init {
        viewModelScope.launch { if (origin == null) origin = locationProvider.current() }
    }

    private fun originPoint(): GeoPoint = origin ?: LocationProvider.DEMO_POINT

    fun trueAzimuth(r: OrientationReading): Double {
        val o = originPoint()
        return Declination.trueAzimuth(r.azimuthMagneticDeg, o.lat, o.lng)
    }

    fun needsCalibration(r: OrientationReading?): Boolean =
        r != null && !_state.value.calibrationDismissed &&
            (r.accuracy == HeadingAccuracy.LOW || r.accuracy == HeadingAccuracy.UNRELIABLE || r.magneticInterference)

    fun dismissCalibration() = _state.update { it.copy(calibrationDismissed = true) }

    fun lockDirection() {
        val r = reading.value ?: return
        _state.update {
            it.copy(
                step = BidikStep.DISTANCE,
                lockedAzimuthTrue = trueAzimuth(r),
                lockedAccuracy = r.accuracy,
                message = null,
            )
        }
    }

    /** Fallback tanpa magnetometer: pengguna memilih arah mata angin manual. */
    fun lockManualDirection(bearingDeg: Double) = _state.update {
        it.copy(step = BidikStep.DISTANCE, lockedAzimuthTrue = bearingDeg, lockedAccuracy = HeadingAccuracy.UNRELIABLE)
    }

    fun lockDistance() {
        val r = reading.value ?: return
        viewModelScope.launch {
            val h = prefs.settings.first().eyeHeightM
            val d = GeoMath.distanceFromDepression(h, r.depressionDeg)
            if (d == null) {
                _state.update { it.copy(message = "Sudut terlalu landai. Bidik kaki satwa, atau pilih rentang jarak di bawah.") }
                return@launch
            }
            finish(d, DistanceMethod.PITCH, GeoMath.distanceUncertainty(h, r.depressionDeg).coerceAtLeast(3.0), r.elevationDeg, r.rollDeg)
        }
    }

    fun chooseBucket(bucket: DistanceBucket) = finish(bucket.midpointM, DistanceMethod.MANUAL_BUCKET, bucket.uncertaintyM, null, null)

    private fun finish(distance: Double, method: DistanceMethod, uncertainty: Double, pitch: Double?, roll: Double?) {
        val az = _state.value.lockedAzimuthTrue ?: return
        val o = originPoint()
        val animal = GeoMath.project(o.lat, o.lng, az, distance)
        _state.update {
            it.copy(
                step = BidikStep.RESULT, distanceM = distance, distanceMethod = method, uncertaintyM = uncertainty,
                animal = animal, lockedPitch = pitch, lockedRoll = roll, message = null,
            )
        }
    }

    fun reset() = _state.update { BidikState(calibrationDismissed = it.calibrationDismissed) }

    fun confirm() {
        val s = _state.value
        val az = s.lockedAzimuthTrue ?: return
        val d = s.distanceM ?: return
        val a = s.animal ?: return
        flow.setAim(
            AimResult(
                azimuthTrueDeg = az,
                headingAccuracy = s.lockedAccuracy,
                pitchDeg = s.lockedPitch,
                rollDeg = s.lockedRoll,
                distanceM = d,
                distanceMethod = s.distanceMethod,
                animalLat = a.first,
                animalLng = a.second,
                uncertaintyM = s.uncertaintyM ?: 0.0,
            ),
        )
    }
}
