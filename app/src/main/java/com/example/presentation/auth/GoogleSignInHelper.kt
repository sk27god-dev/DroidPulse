package com.example.presentation.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.domain.model.AuthUser
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

fun FirebaseUser.toDomainAuthUser(): AuthUser = AuthUser(
  uid = uid,
  displayName = displayName?.takeIf { it.isNotBlank() }
    ?: email?.substringBefore('@')?.takeIf { it.isNotBlank() }
    ?: "DroidPulse User",
  email = email,
  photoUrl = photoUrl?.toString(),
)

fun observeAuthState(context: Context): Flow<FirebaseUser?> = callbackFlow {
  val auth = runCatching {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
  }.getOrNull()

  if (auth == null) {
    trySend(null)
    awaitClose { }
    return@callbackFlow
  }

  val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    trySend(firebaseAuth.currentUser)
  }
  auth.addAuthStateListener(listener)
  awaitClose { auth.removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivityOrNull()
  else -> null
}

/**
 * 1. Silent Auto-Sign-In on Startup (single credential option: GetGoogleIdOption).
 */
fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (AuthUser) -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  val currentUser = runCatching {
    if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth.currentUser else null
  }.getOrNull()
  if (currentUser != null) {
    onAuthSuccess(currentUser.toDomainAuthUser())
    return
  }

  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onUnauthenticated()
    return
  }

  val activity = context.findActivityOrNull()
  if (activity == null) {
    onUnauthenticated()
    return
  }

  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()

  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()

  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val result = Firebase.auth
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        val signedIn = result.user
        if (signedIn != null) {
          onAuthSuccess(signedIn.toDomainAuthUser())
        } else {
          onUnauthenticated()
        }
      } else {
        onUnauthenticated()
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

/**
 * 2. Interactive Google Sign-In Button flow (single credential option: GetSignInWithGoogleOption).
 */
fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (AuthUser) -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
    return
  }

  val activity = context.findActivityOrNull()
  if (activity == null) {
    onAuthError("Unable to launch Google Sign-In outside an Activity context.")
    return
  }

  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()

  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val result = Firebase.auth
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        val signedIn = result.user
        if (signedIn != null) {
          onAuthSuccess(signedIn.toDomainAuthUser())
        } else {
          onAuthError("Firebase Sign-In did not return a user session.")
        }
      } else {
        onAuthError("Unexpected credential type returned by Google Play Services.")
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: GetCredentialCancellationException) {
      Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
    }
  }
}

/**
 * 3. Sign-Out Flow inside NonCancellable so UI unmount never aborts credential cleanup.
 */
fun signOutGoogleSession(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onBeforeSignOut: suspend () -> Unit = {},
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        onBeforeSignOut()
      } catch (e: Exception) {
        Log.w(AUTH_TAG, "Pre-sign-out cleanup warning: ${e.message}")
      }
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        runCatching { Firebase.auth.signOut() }
        onSignOutComplete()
      }
    }
  }
}
