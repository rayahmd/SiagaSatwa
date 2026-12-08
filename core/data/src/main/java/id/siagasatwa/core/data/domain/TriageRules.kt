package id.siagasatwa.core.data.domain

import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.RiskLevel

/**
 * AI-3 versi MVP: berbasis aturan, tanpa LLM (PRD Bagian 7).
 * Level awal = urgensi pilihan pelapor. Aturan hanya boleh MENAIKKAN level;
 * hanya petugas yang boleh menurunkan.
 */
object TriageRules {

    data class Result(val level: RiskLevel, val reason: String)

    private val dangerousNearHomes = listOf("harimau", "macan", "gajah", "beruang", "buaya", "komodo", "kobra", "badak")
    private const val NEAR_HOME_M = 200.0

    fun evaluate(
        userUrgency: RiskLevel,
        eventType: EventType,
        species: String?,
        isProtected: Boolean,
        distanceToSettlementM: Double?,
    ): Result {
        var level = userUrgency
        var reason = "Sesuai urgensi pilihan pelapor."

        fun raise(to: RiskLevel, why: String) {
            if (to.ordinal > level.ordinal) {
                level = to
                reason = why
            }
        }

        val name = species?.lowercase().orEmpty()
        if (eventType == EventType.HUMAN_ATTACK) {
            raise(RiskLevel.DARURAT, "Serangan ke manusia selalu Darurat.")
        }
        if (distanceToSettlementM != null && distanceToSettlementM < NEAR_HOME_M &&
            dangerousNearHomes.any { name.contains(it) }
        ) {
            raise(RiskLevel.DARURAT, "${species?.replaceFirstChar { it.uppercase() }} kurang dari 200 m dari rumah warga.")
        }
        if (eventType == EventType.LIVESTOCK_PREDATION) {
            raise(RiskLevel.WASPADA, "Ternak dimangsa: predator kemungkinan masih di sekitar.")
        }
        if (eventType == EventType.INJURED_TRAPPED && isProtected) {
            raise(RiskLevel.WASPADA, "Satwa dilindungi terluka atau terjebak, perlu penanganan petugas.")
        }
        return Result(level, reason)
    }
}
