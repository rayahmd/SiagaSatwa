package id.siagasatwa.core.ai

import id.siagasatwa.core.model.SpeciesCandidate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import kotlin.math.roundToInt

/** Hasil AI-1 (top-3 spesies) + AI-8 (draf deskripsi) yang sudah lolos validasi. */
data class ParsedIdentification(val candidates: List<SpeciesCandidate>, val draft: String)

/** Prompt dan validasi jawaban LLM. Dipisah dari SDK supaya bisa diuji tanpa jaringan. */
object GeminiPrompt {

    fun build(input: AiInput): String {
        val where = if (input.distanceM != null && input.cardinal != null) {
            "Jarak dan arah DIHITUNG SENSOR (salin apa adanya, jangan diubah): sekitar " +
                "${input.distanceM.roundToInt()} m arah ${input.cardinal.lowercase()} dari pelapor."
        } else {
            "Jarak dan arah tidak tersedia; jangan menyebut jarak atau arah."
        }
        val coords = "${"%.4f".format(Locale.US, input.lat)}, ${"%.4f".format(Locale.US, input.lng)}"
        return listOf(
            "Kamu membantu warga di seluruh Indonesia melaporkan satwa liar. Identifikasi satwa yang terlihat di foto.",
            "Lokasi pelapor (GPS): $coords (Indonesia). Pertimbangkan persebaran fauna Indonesia di wilayah tersebut.",
            "Gunakan nama umum satwa dalam bahasa Indonesia (mis. Gajah sumatera, Macan tutul jawa, Orangutan kalimantan, Biawak air, Ular kobra), sertakan nama ilmiah dan status dilindungi di Indonesia (isProtected).",
            "Kelompok pilihan pelapor: ${input.group?.label ?: "tidak diisi"}. Jumlah menurut pelapor: ${input.count}.",
            where,
            "Tulis draf deskripsi 1–2 kalimat bahasa Indonesia, HANYA tentang yang terlihat di foto. " +
                "Jangan menyarankan warga mendekat, mengusir sendiri, atau memindahkan satwa.",
            "Bila foto tidak memperlihatkan satwa sama sekali atau terlalu buram untuk dikenali, kembalikan candidates kosong [].",
            "Balas HANYA JSON: {\"candidates\":[{\"species\":string,\"scientificName\":string,\"confidence\":number,\"isProtected\":boolean}],\"draft\":string}. " +
                "Maksimal 3 kandidat, confidence 0–1.",
        ).joinToString("\n")
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** null = jawaban tidak valid (format salah atau tidak ada kandidat satwa). */
    fun parse(raw: String?): ParsedIdentification? {
        if (raw.isNullOrBlank()) return null
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val obj: JsonObject = json.parseToJsonElement(raw.substring(start, end + 1)).jsonObject
            val draft = obj["draft"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val candidates = obj["candidates"]?.jsonArray.orEmpty().mapNotNull { el ->
                val c = el.jsonObject
                val rawName = c["species"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (rawName.length < 2) return@mapNotNull null
                val conf = c["confidence"]?.jsonPrimitive?.floatOrNull?.takeIf { it.isFinite() } ?: return@mapNotNull null
                val clampedConf = conf.coerceIn(0f, 1f)
                val known = RegionSpecies.findKnown(rawName)
                if (known != null) {
                    known.copy(confidence = clampedConf, isManual = false)
                } else {
                    val sci = c["scientificName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val llmProtected = c["isProtected"]?.jsonPrimitive?.booleanOrNull ?: false
                    SpeciesCandidate(
                        species = rawName.replaceFirstChar { it.uppercase() },
                        scientificName = sci,
                        confidence = clampedConf,
                        isProtected = llmProtected || RegionSpecies.isKnownProtected(rawName),
                        isManual = false,
                    )
                }
            }
                .groupBy { it.species.lowercase() }.map { (_, same) -> same.maxBy { it.confidence } }
                .sortedByDescending { it.confidence }
                .take(3)
            if (candidates.isEmpty()) null else ParsedIdentification(candidates, draft.take(400))
        }.getOrNull()
    }
}
