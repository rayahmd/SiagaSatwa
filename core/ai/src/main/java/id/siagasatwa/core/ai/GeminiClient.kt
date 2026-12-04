package id.siagasatwa.core.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.model.SpeciesCandidate
import javax.inject.Inject
import javax.inject.Singleton

/** Kuota harian tier gratis habis (HTTP 429). */
class AiQuotaException(cause: Throwable) : Exception(cause)

/** Pemanggil LLM vision. Diabstraksikan supaya repository bisa diuji tanpa jaringan. */
interface VisionLlm {
    /** true bila Firebase terpasang (app/google-services.json ada). */
    val isAvailable: Boolean
    suspend fun generate(jpeg: ByteArray, prompt: String, allowed: List<SpeciesCandidate>): String?
}

/**
 * Gemini lewat Firebase AI Logic (Gemini Developer API, tier gratis, paket Spark).
 * Tidak ada API key di aplikasi: permintaan lewat proxy Firebase dan dijaga App Check.
 */
@Singleton
class FirebaseGemini @Inject constructor(
    @ApplicationContext private val context: Context,
) : VisionLlm {

    override val isAvailable: Boolean get() = FirebaseApp.getApps(context).isNotEmpty()

    override suspend fun generate(jpeg: ByteArray, prompt: String, allowed: List<SpeciesCandidate>): String? {
        val schema = Schema.obj(
            mapOf(
                "candidates" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "species" to Schema.enumeration(allowed.map { it.species }),
                            "confidence" to Schema.float(),
                        ),
                    ),
                ),
                "draft" to Schema.string(),
            ),
        )
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = BuildConfig.GEMINI_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                temperature = 0.2f
                maxOutputTokens = 1024
            },
        )
        try {
            return model.generateContent(
                content {
                    inlineData(jpeg, "image/jpeg")
                    text(prompt)
                },
            ).text
        } catch (e: QuotaExceededException) {
            throw AiQuotaException(e)
        }
    }
}
