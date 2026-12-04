package id.siagasatwa.core.ai

import id.siagasatwa.core.model.SpeciesCandidate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

/** Hasil AI-1 (top-3 spesies) + AI-8 (draf deskripsi) yang sudah lolos validasi. */
data class ParsedIdentification(val candidates: List<SpeciesCandidate>, val draft: String)

/** Prompt dan validasi jawaban LLM. Dipisah dari SDK supaya bisa diuji tanpa jaringan. */
object GeminiPrompt {

    fun build(input: AiInput, allowed: List<SpeciesCandidate>): String {
        val where = if (input.distanceM != null && input.cardinal != null) {
            "Jarak dan arah DIHITUNG SENSOR (salin apa adanya, jangan diubah): sekitar " +
                "${input.distanceM.roundToInt()} m arah ${input.cardinal.lowercase()} dari pelapor."
        } else {
            "Jarak dan arah tidak tersedia; jangan menyebut jarak atau arah."
        }
        return listOf(
            "Kamu membantu warga desa melaporkan satwa liar. Identifikasi satwa di foto.",
            "Pilih HANYA dari daftar spesies berikut: ${allowed.joinToString(", ") { it.species }}.",
            "Kelompok pilihan pelapor: ${input.group?.label ?: "tidak diisi"}. Jumlah menurut pelapor: ${input.count}.",
            where,
            "Tulis draf deskripsi 1–2 kalimat bahasa Indonesia, HANYA tentang yang terlihat di foto. " +
                "Jangan menyarankan warga mendekat, mengusir sendiri, atau memindahkan satwa.",
            "Bila foto tidak memperlihatkan satwa, beri confidence rendah (di bawah 0.2).",
            "Balas HANYA JSON: {\"candidates\":[{\"species\":string,\"confidence\":number}],\"draft\":string}. " +
                "Maksimal 3 kandidat, confidence 0–1.",
        ).joinToString("\n")
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** null = jawaban tidak valid (format salah atau tak ada spesies dari daftar). */
    fun parse(raw: String?, allowed: List<SpeciesCandidate>): ParsedIdentification? {
        if (raw.isNullOrBlank()) return null
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val obj: JsonObject = json.parseToJsonElement(raw.substring(start, end + 1)).jsonObject
            val draft = obj["draft"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val candidates = obj["candidates"]?.jsonArray.orEmpty().mapNotNull { el ->
                val c = el.jsonObject
                val name = c["species"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
                val match = allowed.firstOrNull { it.species.equals(name, ignoreCase = true) } ?: return@mapNotNull null
                val conf = c["confidence"]?.jsonPrimitive?.floatOrNull?.takeIf { it.isFinite() } ?: 0f
                match.copy(confidence = conf.coerceIn(0f, 1f))
            }
                .groupBy { it.species }.map { (_, same) -> same.maxBy { it.confidence } }
                .sortedByDescending { it.confidence }
                .take(3)
            if (candidates.isEmpty()) null else ParsedIdentification(candidates, draft.take(400))
        }.getOrNull()
    }
}
