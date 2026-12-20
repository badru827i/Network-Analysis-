package com.badru827i.networkanalysis.data.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.badru827i.networkanalysis.BuildConfig
import com.badru827i.networkanalysis.data.model.AuthUser
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

sealed class AuthResult {
    data class Success(val user: AuthUser) : AuthResult()
    data class NotConfigured(val message: String) : AuthResult()
    data class Cancelled(val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class GoogleAuthManager(context: Context) {

    private val credentialManager = CredentialManager.create(context.applicationContext)

    val isConfigured: Boolean
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun signInWithGoogle(activity: Activity): AuthResult {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (clientId.isEmpty()) {
            return AuthResult.NotConfigured(
                "GOOGLE_WEB_CLIENT_ID is not configured in this build. Add it via GitHub Secrets or gradle.properties to enable real Google Sign-In, or continue in Guest Mode."
            )
        }

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activity
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                AuthResult.Success(
                    AuthUser(
                        displayName = googleCred.displayName ?: googleCred.id,
                        email = googleCred.id,
                        photoUrl = googleCred.profilePictureUri?.toString(),
                        isGuest = false
                    )
                )
            } else {
                AuthResult.Error("Unexpected credential type returned by Google.")
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled("Google Sign-In was cancelled.")
        } catch (_: NoCredentialException) {
            AuthResult.Error("No Google account found on device or OAuth SHA-1 fingerprint mismatch.")
        } catch (e: GetCredentialException) {
            AuthResult.Error(e.errorMessage?.toString() ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Unable to complete Google Sign-In.")
        }
    }

    suspend fun signOut() {
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
