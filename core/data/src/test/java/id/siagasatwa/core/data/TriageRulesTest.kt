package id.siagasatwa.core.data

import id.siagasatwa.core.data.domain.TriageRules
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class TriageRulesTest {

    @Test
    fun humanAttackIsAlwaysDarurat() {
        val r = TriageRules.evaluate(RiskLevel.OBSERVASI, EventType.HUMAN_ATTACK, null, false, null)
        assertEquals(RiskLevel.DARURAT, r.level)
    }

    @Test
    fun tigerNearHomesIsRaisedToDarurat() {
        val r = TriageRules.evaluate(RiskLevel.WASPADA, EventType.SIGHTING, "Harimau sumatera", true, 150.0)
        assertEquals(RiskLevel.DARURAT, r.level)
    }

    @Test
    fun tigerFarFromHomesKeepsReporterLevel() {
        val r = TriageRules.evaluate(RiskLevel.WASPADA, EventType.SIGHTING, "Harimau sumatera", true, 900.0)
        assertEquals(RiskLevel.WASPADA, r.level)
    }

    @Test
    fun rulesNeverLowerReporterUrgency() {
        val r = TriageRules.evaluate(RiskLevel.DARURAT, EventType.SIGHTING, "Rangkong badak", true, 3000.0)
        assertEquals(RiskLevel.DARURAT, r.level)
    }

    @Test
    fun livestockPredationIsAtLeastWaspada() {
        val r = TriageRules.evaluate(RiskLevel.OBSERVASI, EventType.LIVESTOCK_PREDATION, null, false, null)
        assertEquals(RiskLevel.WASPADA, r.level)
    }
}
