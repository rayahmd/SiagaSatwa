package id.siagasatwa.core.ai

import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.RiskLevel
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

    private fun input(photo: String) = AiInput(
        photoPath = photo, lat = -6.9175, lng = 107.6191, regionId = RegionSpecies.DEFAULT_REGION,
        group = AnimalGroup.LARGE_MAMMAL, count = 2, urgency = RiskLevel.WASPADA,
        distanceM = 38.4, bearingDeg = 47.0, cardinal = "Timur Laut",
    )

    private fun photo(): String = File.createTempFile("foto", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)); deleteOnExit() }.path

    private class FakeLlm(private vararg val answers: Any?) : VisionLlm {
        var calls = 0
        var lastPrompt = ""
        override val isAvailable = true
        override suspend fun generate(jpeg: ByteArray, prompt: String): String? {
            lastPrompt = prompt
            val a = answers[minOf(calls++, answers.lastIndex)]
            if (a is Throwable) throw a
            return a as String?
        }
    }

    @Test fun parse_acceptsAnyIndonesianSpecies_andEnrichesKnownOnes() {
        val raw = """Ini jawabannya: {"candidates":[
            {"species":"tapir asia","scientificName":"","confidence":0.1,"isProtected":false},
            {"species":"Gajah sumatera","scientificName":"","confidence":1.7,"isProtected":false},
            {"species":"Babi rusa","scientificName":"Babyrousa babyrussa","confidence":0.85,"isProtected":true},
            {"species":"Babi hutan","scientificName":"Sus scrofa","confidence":0.05,"isProtected":false}],
            "draft":"  Dua gajah terlihat di kebun.  "}"""
        val parsed = GeminiPrompt.parse(raw)!!
        assertEquals(listOf("Gajah sumatera", "Babi rusa", "Tapir asia"), parsed.candidates.map { it.species })
        assertEquals(1f, parsed.candidates.first().confidence)
        assertEquals("Elephas maximus sumatranus", parsed.candidates.first().scientificName)
        assertTrue(parsed.candidates.first().isProtected)
        assertEquals("Babyrousa babyrussa", parsed.candidates[1].scientificName)
        assertTrue(parsed.candidates[1].isProtected)
        assertEquals("Dua gajah terlihat di kebun.", parsed.draft)
    }

    @Test fun parse_rejectsGarbageAndEmptyCandidates() {
        assertNull(GeminiPrompt.parse(null))
        assertNull(GeminiPrompt.parse("bukan json"))
        assertNull(GeminiPrompt.parse("""{"candidates":[],"draft":"tidak ada satwa"}"""))
    }

    @Test fun prompt_containsSensorDistanceAndIndonesiaGps() {
        val p = GeminiPrompt.build(input("x"))
        assertTrue(p.contains("38 m arah timur laut"))
        assertTrue(p.contains("-6.9175, 107.6191"))
        assertTrue(p.contains("seluruh Indonesia"))
        assertTrue(p.contains("Mamalia Besar"))
    }

    @Test fun manualCandidate_enrichesKnownAndAcceptsCustomSpecies() {
        val known = RegionSpecies.toManualCandidate("macan tutul jawa")!!
        assertEquals("Macan tutul jawa", known.species)
        assertEquals("Panthera pardus melas", known.scientificName)
        assertTrue(known.isProtected)
        assertTrue(known.isManual)

        val custom = RegionSpecies.toManualCandidate("ular pucuk hijau")!!
        assertEquals("Ular pucuk hijau", custom.species)
        assertFalse(custom.isProtected)
        assertTrue(custom.isManual)
    }

    @Test fun identify_success_isRealNotDemo() = runBlocking {
        val llm = FakeLlm("""{"candidates":[{"species":"Orangutan kalimantan","scientificName":"Pongo pygmaeus","confidence":0.93,"isProtected":true}],"draft":"Satu orangutan di pohon."}""")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input(photo()))
        out as AiOutcome.Success
        assertFalse(out.isDemo)
        assertEquals("Orangutan kalimantan", out.candidates.single().species)
        assertTrue(out.candidates.single().isProtected)
        assertEquals("Satu orangutan di pohon.", out.draft)
        assertEquals(1, llm.calls)
    }

    @Test fun identify_invalidThenValid_retriesOnce() = runBlocking {
        val llm = FakeLlm("ngawur", """{"candidates":[{"species":"Harimau sumatera","scientificName":"","confidence":0.7,"isProtected":true}],"draft":""}""")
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
        assertEquals("AI tidak yakin, masukkan spesies secara manual", out.reason)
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
        assertEquals("Tidak ada koneksi, masukkan spesies secara manual", out.reason)
    }

    @Test fun identify_missingPhoto_deferred() = runBlocking {
        val llm = FakeLlm("{}")
        val out = DefaultAiRepository(GatewayClient(), llm).identify(input("/tidak/ada.jpg"))
        out as AiOutcome.Deferred
        assertEquals(0, llm.calls)
    }
}
