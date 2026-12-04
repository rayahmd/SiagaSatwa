package id.siagasatwa.feature.account

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Hasil meminta akun Google lewat Credential Manager. */
sealed interface GoogleTokenResult {
    data class Token(val idToken: String) : GoogleTokenResult
    data object Cancelled : GoogleTokenResult
    data class Failed(val message: String) : GoogleTokenResult
}

object GoogleSignIn {
    /**
     * OAuth web client ID dibuat otomatis oleh plugin google-services dari google-services.json
     * (resource string "default_web_client_id"). Dicari saat runtime agar build tanpa Firebase tetap jalan.
     */
    fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
    }

    /** @param activityContext harus Context milik Activity (dialog pemilih akun). */
    suspend fun requestIdToken(activityContext: Context): GoogleTokenResult {
        val clientId = webClientId(activityContext)
            ?: return GoogleTokenResult.Failed("Login Google belum dikonfigurasi: aktifkan penyedia Google di Firebase Authentication lalu unduh ulang google-services.json.")
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleTokenResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleTokenResult.Failed("Akun yang dipilih bukan akun Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleTokenResult.Cancelled
        } catch (e: GetCredentialException) {
            GoogleTokenResult.Failed(e.message ?: "Tidak ada akun Google di ponsel ini.")
        }
    }
}
