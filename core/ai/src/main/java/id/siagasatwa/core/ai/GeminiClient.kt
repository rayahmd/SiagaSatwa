package id.siagasatwa.core.ai

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.model.DebugInfo
import javax.inject.Inject
import javax.inject.Singleton

/** Kuota harian tier gratis habis (HTTP 429). */
class AiQuotaException(cause: Throwable) : Exception(cause)

/** Pemanggil LLM vision. Diabstraksikan supaya repository bisa diuji tanpa jaringan. */
interface VisionLlm {
    /** true bila Firebase terpasang (app/google-services.json ada). */
    val isAvailable: Boolean
    suspend fun generate(jpeg: ByteArray, prompt: String): String?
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

    override suspend fun generate(jpeg: ByteArray, prompt: String): String? {
        val schema = Schema.obj(
            mapOf(
                "candidates" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "species" to Schema.string(),
                            "scientificName" to Schema.string(),
                            "confidence" to Schema.float(),
                            "isProtected" to Schema.boolean(),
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
                maxOutputTokens = 4096
            },
        )
        try {
            val text = model.generateContent(
                content {
                    inlineData(jpeg, "image/jpeg")
                    text(prompt)
                },
            ).text
            Log.d("SiagaSatwaAI", "Gemini (${BuildConfig.GEMINI_MODEL}) ok: ${text?.take(300)}")
            DebugInfo.lastAiDebug = if (BuildConfig.DEBUG) "model=${BuildConfig.GEMINI_MODEL} raw=${text?.take(140)}" else null
            return text
        } catch (e: QuotaExceededException) {
            Log.w("SiagaSatwaAI", "Kuota Gemini habis (${BuildConfig.GEMINI_MODEL}): ${e.message}")
            DebugInfo.lastAiDebug = if (BuildConfig.DEBUG) "model=${BuildConfig.GEMINI_MODEL} quota: ${e.message?.take(140)}" else null
            throw AiQuotaException(e)
        } catch (e: Exception) {
            Log.e("SiagaSatwaAI", "Gemini gagal (${BuildConfig.GEMINI_MODEL}): ${e.javaClass.simpleName}: ${e.message}", e)
            DebugInfo.lastAiDebug = if (BuildConfig.DEBUG) "model=${BuildConfig.GEMINI_MODEL} ${e.javaClass.simpleName}: ${e.message?.take(160)}" else null
            throw e
        }
    }
}
