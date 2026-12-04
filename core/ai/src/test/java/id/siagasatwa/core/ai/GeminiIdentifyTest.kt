package id.siagasatwa.core.ai

import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SpeciesCandidate
import id.siagasatwa.core.network.GatewayClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class GeminiIdentifyTest {

    private val allowed = RegionSpecies.forRegion(RegionSpecies.DEFAULT_REGION)

    private fun input(photo: String) = AiInput(
        photoPath = photo, lat = -5.03, lng = 105.77, regionId = RegionSpecies.DEFAULT_REGION,
        group = AnimalGroup.LARGE_MAMMAL, count = 2, urgency = RiskLevel.WASPADA,
        distanceM = 38.4, bearingDeg = 47.0, cardinal = "Timur Laut",
    )

    private fun photo(): String = File.createTempFile("foto", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)); deleteOnExit() }.path

    private class FakeLlm(private vararg val answers: Any?) : VisionLlm {
        var calls = 0
        var lastPrompt = ""
        override val isAvailable = true
        override suspend fun generate(jpeg: ByteArray, prompt: String, allowed: List<SpeciesCandidate>): String? {
            lastPrompt = prompt
            val a = answers[minOf(calls++, answers.lastIndex)]
            if (a is Throwable) throw a
            return a as String?
        }
    }

    @Test fun parse_keepsOnlyAllowedSpecies_sortedAndClamped() {
        val raw = """Ini jawabannya: {"candidates":[
            {"species":"tapir asia","confidence":0.1},
            {"species":"Gajah sumatera","confidence":1.7},
            {"species":"Dinosaurus","confidence":0.9},
            {"species":"Babi hutan","confidence":0.05},
            {"species":"Beruang madu","confidence":0.02}],
            "draft":"  Dua gajah terlihat di kebun.  "}"""
        val parsed = GeminiPrompt.parse(raw, allowed)!!
        assertEquals(listOf("Gajah sumatera", "Tapir asia", "Babi hutan"), parsed.candidates.map { it.species })
        assertEquals(1f, parsed.candidates.first().confidence)
        assertEquals("Elephas maximus sumatranus", parsed.candidates.first().scientificName)
        assertTrue(parsed.candidates.first().isProtected)
        assertEquals("Dua gajah terlihat di kebun.", parsed.draft)
    }

    @Test fun parse_rejectsGarbageAndUnknownSpecies() {
        assertNull(GeminiPrompt.parse(null, allowed))
        assertNull(GeminiPrompt.parse("bukan json", allowed))
        assertNull(GeminiPrompt.parse("""{"candidates":[{"species":"Kucing","confidence":0.9}],"draft":"x"}""", allowed))
    }

    @Test fun prompt_containsSensorDistanceAndSpeciesList() {
        val p = GeminiPrompt.build(input("x"), allowed)
        assertTrue(p.contains("38 m arah timur laut"))
        assertTrue(p.contains("Gajah sumatera, Harimau sumatera"))
        assertTrue(p.contains("Mamalia Besar"))
    }

    @Test fun identify_success_isRealNotDemo() = runBlocking {
        val llm = FakeLlm("""{"candidates":[{"species":"Gajah sumatera","confidence":0.93}],"draft":"Dua gajah di kebun."}""")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Success
        assertFalse(out.isDemo)
        assertEquals("Gajah sumatera", out.candidates.single().species)
        assertEquals("Dua gajah di kebun.", out.draft)
        assertEquals(1, llm.calls)
    }

    @Test fun identify_invalidThenValid_retriesOnce() = runBlocking {
        val llm = FakeLlm("ngawur", """{"candidates":[{"species":"Harimau sumatera","confidence":0.7}],"draft":""}""")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Success
        assertEquals(2, llm.calls)
        // Draf kosong diganti template dari data sensor.
        assertEquals("2 mamalia besar terlihat, sekitar 38 m arah timur laut dari pelapor.", out.draft)
    }

    @Test fun identify_invalidTwice_fallsBackToManual() = runBlocking {
        val llm = FakeLlm("ngawur", "masih ngawur", "tidak dipanggil")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Deferred
        assertEquals(2, llm.calls)
        assertEquals("AI tidak yakin, pilih spesies secara manual", out.reason)
    }

    @Test fun identify_quotaExhausted_stopsImmediately() = runBlocking {
        val llm = FakeLlm(AiQuotaException(RuntimeException("429")))
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Deferred
        assertEquals(1, llm.calls)
        assertTrue(out.reason.contains("Kuota AI gratis"))
    }

    @Test fun identify_offline_reportsConnection() = runBlocking {
        val llm = FakeLlm(RuntimeException("gagal", IOException("no network")))
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Deferred
        assertEquals("Tidak ada koneksi, pilih spesies secara manual", out.reason)
    }

    @Test fun identify_missingPhoto_deferred() = runBlocking {
        val llm = FakeLlm("{}")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input("/tidak/ada.jpg"))
        out as AiOutcome.Deferred
        assertEquals(0, llm.calls)
    }
}
