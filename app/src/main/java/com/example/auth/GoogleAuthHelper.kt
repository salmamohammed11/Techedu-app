package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthAttemptResult {
    data class Success(val user: FirebaseUser) : AuthAttemptResult
    data object Cancelled : AuthAttemptResult
    data object NoSavedCredentials : AuthAttemptResult
    data class Failure(val message: String) : AuthAttemptResult
}

object GoogleAuthHelper {

    fun authStateFlow(auth: FirebaseAuth = FirebaseAuth.getInstance()): Flow<FirebaseUser?> =
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            trySend(auth.currentUser)
            awaitClose { auth.removeAuthStateListener(listener) }
        }

    suspend fun attemptAutoSignIn(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ): AuthAttemptResult {
        val current = auth.currentUser
        if (current != null) return AuthAttemptResult.Success(current)

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(context.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val response = credentialManager.getCredential(context = context, request = request)
            val user = exchangeCredentialWithFirebase(response, auth)
            AuthAttemptResult.Success(user)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Auto sign-in cancelled by user", e)
            AuthAttemptResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.i("Auth", "No authorized saved Google credentials for auto sign-in", e)
            AuthAttemptResult.NoSavedCredentials
        } catch (e: GetCredentialException) {
            Log.w("Auth", "Auto sign-in credential error", e)
            AuthAttemptResult.Failure(e.message ?: "Unable to restore session")
        } catch (e: Exception) {
            Log.e("Auth", "Unexpected auto sign-in failure", e)
            AuthAttemptResult.Failure(e.message ?: "Authentication error")
        }
    }

    suspend fun onGoogleSignInClicked(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ): AuthAttemptResult {
        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(
            context.getString(R.string.default_web_client_id)
        ).build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(context = context, request = request)
            val user = exchangeCredentialWithFirebase(response, auth)
            AuthAttemptResult.Success(user)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Sign-in cancelled by user", e)
            AuthAttemptResult.Cancelled
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Sign-in failed", e)
            AuthAttemptResult.Failure(
                "Google Sign-In failed. Ensure a Google account is added on this device and try again."
            )
        } catch (e: Exception) {
            Log.e("Auth", "Firebase sign-in failed", e)
            AuthAttemptResult.Failure(e.message ?: "Unable to complete Google Sign-In")
        }
    }

    suspend fun signOut(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: ClearCredentialException) {
                Log.w("Auth", "Failed to clear credential state", e)
            } finally {
                auth.signOut()
            }
        }
    }

    private suspend fun exchangeCredentialWithFirebase(
        response: GetCredentialResponse,
        auth: FirebaseAuth
    ): FirebaseUser {
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            return authResult.user
                ?: throw IllegalStateException("Firebase returned null user after Google Sign-In")
        }
        throw IllegalStateException("Unsupported credential type: ${credential.type}")
    }
}
