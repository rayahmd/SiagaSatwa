package id.siagasatwa.core.ai

import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.DebugInfo
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SpeciesCandidate
import id.siagasatwa.core.network.GatewayClient
import id.siagasatwa.core.network.IdentifyRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class AiInput(
    val photoPath: String,
    val lat: Double,
    val lng: Double,
    val regionId: String,
    val group: AnimalGroup?,
    val count: Int,
    val urgency: RiskLevel,
    val distanceM: Double?,
    val bearingDeg: Double?,
    val cardinal: String?,
)

sealed interface AiOutcome {
    /** Hasil AI-1 + AI-8. isDemo = true bila Firebase/gateway belum dipasang (data tiruan untuk demo). */
    data class Success(val candidates: List<SpeciesCandidate>, val draft: String, val isDemo: Boolean) : AiOutcome

    /** Offline atau gagal: identifikasi ditunda, draf dari template field terstruktur. */
    data class Deferred(val templateDraft: String, val reason: String) : AiOutcome
}

interface AiRepository {
    suspend fun identify(input: AiInput): AiOutcome
    fun templateDraft(count: Int, subject: String, distanceM: Double?, cardinal: String?): String
}

@Singleton
class DefaultAiRepository @Inject constructor(
    private val gateway: GatewayClient,
    private val gemini: VisionLlm,
) : AiRepository {

    /**
     * Urutan sumber AI:
     * 1. Gemini lewat Firebase AI Logic (gratis, paket Spark) bila google-services.json terpasang.
     * 2. Gateway Cloud Function (butuh paket Blaze) bila siaga.gatewayUrl diisi.
     * 3. Data tiruan (Mode demo).
     */
    override suspend fun identify(input: AiInput): AiOutcome = withContext(Dispatchers.IO) {
        val subject = input.group?.label?.lowercase() ?: "satwa"
        val fallback = templateDraft(input.count, subject, input.distanceM, input.cardinal)
        if (gemini.isAvailable) return@withContext identifyWithGemini(input, fallback)
        val api = gateway.api
        if (api == null) {
            delay(1_200) // meniru latensi LLM supaya alur demo terasa nyata
            val candidates = DemoCandidates.forGroup(input.group)
            val top = candidates.first().species.lowercase()
            return@withContext AiOutcome.Success(
                candidates = candidates,
                draft = templateDraft(input.count, top, input.distanceM, input.cardinal),
                isDemo = true,
            )
        }
        val base64 = ImageCompressor.toBase64(File(input.photoPath))
            ?: return@withContext AiOutcome.Deferred(fallback, "Foto tidak bisa dibaca")
        try {
            val res = withTimeout(15_000) {
                api.identify(
                    IdentifyRequest(
                        imageBase64 = base64,
                        lat = input.lat,
                        lng = input.lng,
                        regionId = input.regionId,
                        animalGroup = input.group?.name,
                        count = input.count,
                        userUrgency = input.urgency.name,
                        distanceM = input.distanceM,
                        bearingDeg = input.bearingDeg,
                        cardinal = input.cardinal,
                    ),
                )
            }
            val candidates = res.candidates
                .sortedByDescending { it.confidence }
                .take(3)
                .map { SpeciesCandidate(it.species, it.scientificName, it.confidence.coerceIn(0f, 1f), it.isProtected) }
            if (candidates.isEmpty()) AiOutcome.Deferred(fallback, "AI tidak yakin")
            else AiOutcome.Success(candidates, res.draft.ifBlank { fallback }, isDemo = false)
        } catch (e: Exception) {
            AiOutcome.Deferred(fallback, "Tidak ada koneksi, identifikasi menyusul")
        }
    }

    private suspend fun identifyWithGemini(input: AiInput, fallback: String): AiOutcome {
        val jpeg = ImageCompressor.readBytes(File(input.photoPath))
            ?: return AiOutcome.Deferred(fallback, "Foto tidak bisa dibaca")
        val prompt = GeminiPrompt.build(input)
        var offline = false
        // Jawaban tidak valid dicoba ulang sekali, lalu kembali ke input manual.
        for (attempt in 0 until 2) {
            try {
                val raw = withTimeout(GEMINI_TIMEOUT_MS) { gemini.generate(jpeg, prompt) }
                val parsed = GeminiPrompt.parse(raw)
                if (parsed != null) {
                    DebugInfo.lastAiDebug = null
                    return AiOutcome.Success(parsed.candidates, parsed.draft.ifBlank { fallback }, isDemo = false)
                }
            } catch (e: AiQuotaException) {
                return AiOutcome.Deferred(fallback, "Kuota AI gratis hari ini habis. Masukkan spesies secara manual.")
            } catch (e: TimeoutCancellationException) {
                offline = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                offline = offline || e.isNetworkError()
            }
        }
        return AiOutcome.Deferred(
            fallback,
            if (offline) "Tidak ada koneksi, masukkan spesies secara manual" else "AI tidak yakin, masukkan spesies secara manual",
        )
    }

    private fun Throwable.isNetworkError(): Boolean =
        generateSequence(this) { it.cause }.any { it is java.io.IOException }

    override fun templateDraft(count: Int, subject: String, distanceM: Double?, cardinal: String?): String {
        val who = if (count > 1) "$count $subject" else subject.replaceFirstChar { it.uppercase() }
        val where = if (distanceM != null && cardinal != null) {
            ", sekitar ${distanceM.roundToInt()} m arah ${cardinal.lowercase()} dari pelapor"
        } else ""
        return "$who terlihat$where."
            .replaceFirstChar { it.uppercase() }
    }
}

private const val GEMINI_TIMEOUT_MS = 25_000L

/** Kandidat tiruan per kelompok saat Firebase belum dipasang (mode demo). */
internal object DemoCandidates {
    fun forGroup(group: AnimalGroup?): List<SpeciesCandidate> = when (group) {
        AnimalGroup.CARNIVORE -> listOf(
            SpeciesCandidate("Harimau sumatera", "Panthera tigris sumatrae", 0.81f, true),
            SpeciesCandidate("Kucing hutan", "Prionailurus bengalensis", 0.11f, true),
            SpeciesCandidate("Beruang madu", "Helarctos malayanus", 0.05f, true),
        )
        AnimalGroup.PRIMATE -> listOf(
            SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0.88f, false),
            SpeciesCandidate("Siamang", "Symphalangus syndactylus", 0.08f, true),
            SpeciesCandidate("Kukang sumatera", "Nycticebus coucang", 0.02f, true),
        )
        AnimalGroup.REPTILE_OTHER -> listOf(
            SpeciesCandidate("Ular sanca kembang", "Malayopython reticulatus", 0.74f, false),
            SpeciesCandidate("Kobra sumatera", "Naja sumatrana", 0.18f, false),
            SpeciesCandidate("Buaya muara", "Crocodylus porosus", 0.04f, true),
        )
        AnimalGroup.LARGE_MAMMAL, null -> listOf(
            SpeciesCandidate("Gajah sumatera", "Elephas maximus sumatranus", 0.92f, true),
            SpeciesCandidate("Tapir asia", "Tapirus indicus", 0.05f, true),
            SpeciesCandidate("Babi hutan", "Sus scrofa", 0.02f, false),
        )
    }
}
