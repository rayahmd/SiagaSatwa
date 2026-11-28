package id.siagasatwa.core.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface LlmGatewayApi {
    @POST("identify")
    suspend fun identify(@Body body: IdentifyRequest): IdentifyResponse
}

/**
 * Klien REST ke LLM gateway (Cloud Function). Aplikasi tidak pernah memanggil provider LLM
 * langsung dan tidak menyimpan API key. URL diatur lewat `siaga.gatewayUrl` di gradle.properties;
 * bila kosong, [isConfigured] = false dan core:ai memakai mode demo.
 */
@Singleton
class GatewayClient @Inject constructor() {

    val isConfigured: Boolean = BuildConfig.GATEWAY_URL.isNotBlank()

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    val api: LlmGatewayApi? by lazy {
        if (!isConfigured) return@lazy null
        val baseUrl = BuildConfig.GATEWAY_URL.let { if (it.endsWith("/")) it else "$it/" }
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            // TODO: tambahkan token Firebase App Check / ID token di header saat backend sungguhan aktif.
            .build()
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(LlmGatewayApi::class.java)
    }
}
