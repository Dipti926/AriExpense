package com.ariexpense.app.data.sync

import android.accounts.Account
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.ariexpense.app.BuildConfig
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
private const val OAUTH_DRIVE_SCOPE = "oauth2:$DRIVE_FILE_SCOPE"

data class GoogleUserAccount(
    val email: String,
    val displayName: String,
    val idToken: String?
)

sealed class AuthResult {
    data class Success(val account: GoogleUserAccount) : AuthResult()
    data class Cancelled(val message: String = "Sign-in cancelled") : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class TokenResult {
    data class Success(val accessToken: String) : TokenResult()
    data class NeedsConsent(val message: String, val recoverIntent: android.content.Intent?) : TokenResult()
    data class Error(val message: String) : TokenResult()
}

/**
 * Modern Google Sign-In powered by Android Credential Manager + Google ID library.
 * Uses GetSignInWithGoogleOption for explicit user sign-in and clearCredentialState() on sign-out.
 */
class GoogleAuthManager(private val context: Context) {
    private val credentialManager = CredentialManager.create(context)

    suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) {
            return AuthResult.Error(
                "Google Web Client ID is not configured yet. Follow CLOUD_SYNC_SETUP.md to set ARIEXPENSE_WEB_CLIENT_ID and register your SHA-1 fingerprint."
            )
        }

        val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        return try {
            val response: GetCredentialResponse = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            handleCredentialResponse(response)
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled()
        } catch (e: GetCredentialException) {
            Log.w("GoogleAuthManager", "Credential Manager error", e)
            AuthResult.Error(e.errorMessage?.toString() ?: e.message ?: "Google Sign-In failed")
        } catch (e: Exception) {
            Log.e("GoogleAuthManager", "Unexpected sign-in error", e)
            AuthResult.Error(e.message ?: "Unexpected error during Google Sign-In")
        }
    }

    private fun handleCredentialResponse(response: GetCredentialResponse): AuthResult {
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            return AuthResult.Success(
                GoogleUserAccount(
                    email = googleCred.id,
                    displayName = googleCred.displayName ?: googleCred.id.substringBefore("@"),
                    idToken = googleCred.idToken
                )
            )
        }
        return AuthResult.Error("Unsupported credential type returned by Google.")
    }

    /**
     * Fetches an OAuth 2.0 access token strictly for the non-restricted drive.file scope.
     */
    suspend fun getDriveAccessToken(email: String): TokenResult = withContext(Dispatchers.IO) {
        return@withContext try {
            val account = Account(email, "com.google")
            val token = GoogleAuthUtil.getToken(context, account, OAUTH_DRIVE_SCOPE)
            TokenResult.Success(token)
        } catch (recoverable: UserRecoverableAuthException) {
            TokenResult.NeedsConsent(
                message = "Google Drive permission needed to create 'AriExpense Backups'.",
                recoverIntent = recoverable.intent
            )
        } catch (e: Exception) {
            Log.w("GoogleAuthManager", "Failed to acquire Drive OAuth token", e)
            TokenResult.Error(e.message ?: "Could not acquire Drive access token.")
        }
    }

    suspend fun invalidateToken(accessToken: String) = withContext(Dispatchers.IO) {
        runCatching { GoogleAuthUtil.clearToken(context, accessToken) }
    }

    suspend fun signOut(): Result<Unit> {
        return runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
