package com.example.auth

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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

internal fun googleRequest(webClient: String, explicitButton: Boolean): GetCredentialRequest {
  require(webClient.endsWith(".apps.googleusercontent.com"))
  val builder = GetCredentialRequest.Builder()
  if (explicitButton) {
    builder.addCredentialOption(GetSignInWithGoogleOption.Builder(webClient).build())
  } else {
    builder.addCredentialOption(GetGoogleIdOption.Builder()
      .setServerClientId(webClient)
      .setFilterByAuthorizedAccounts(false)
      .setAutoSelectEnabled(false)
      .build())
  }
  return builder.build()
}

internal suspend fun completeGoogleLogin(
  pick: suspend () -> String,
  exchange: suspend (String) -> Boolean,
  onVerifying: () -> Unit,
): String? {
  var stage = "GOOGLE"
  return try {
    val token = kotlinx.coroutines.withTimeout(120_000L) { pick() }
    if (token.isBlank()) return "GOOGLE_TOKEN • Google से पहचान नहीं मिली। दूसरा तरीका चुनें।"
    stage = "FIREBASE"
    onVerifying()
    val session = kotlinx.coroutines.withTimeout(45_000L) { exchange(token) }
    if (session) null else "FIREBASE_SESSION • Google खाता मिला, पर सत्र नहीं बना।"
  } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
    "$stage TIMEOUT • जवाब नहीं मिला। इंटरनेट जाँचकर फिर कोशिश करें।"
  } catch (e: CancellationException) {
    kotlinx.coroutines.currentCoroutineContext().ensureActive()
    "$stage CANCELLED • अनुरोध अधूरा रहा। दूसरा तरीका चुनें।"
  } catch (e: GetCredentialCancellationException) {
    "GOOGLE_CANCELLED • खाते की अनुमति पूरी नहीं हुई। दूसरा तरीका चुनें।"
  } catch (e: androidx.credentials.exceptions.NoCredentialException) {
    "GOOGLE_ACCOUNT • उपलब्ध Google खाता नहीं मिला। दूसरा तरीका चुनें या फ़ोन की सेटिंग में Google खाता जोड़ें।"
  } catch (e: com.google.firebase.FirebaseNetworkException) {
    "FIREBASE_NETWORK • कनेक्शन नहीं हुआ। इंटरनेट जाँचें।"
  } catch (e: com.google.firebase.auth.FirebaseAuthException) {
    "FIREBASE • ${e.errorCode} • Google खाते का सत्यापन पूरा नहीं हुआ।"
  } catch (e: Exception) {
    val code = Regex("""\b\d{1,6}:""").find(e.message.orEmpty())?.value.orEmpty()
    "$stage • ${e.javaClass.simpleName} $code • लॉगिन अधूरा है। फिर कोशिश करें।"
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
  explicitButton: Boolean = false,
  onVerifying: () -> Unit = {},
) {
  val activity = context.findActivity() ?: return onAuthError("GOOGLE_ACTIVITY • ऐप दोबारा खोलें।")
  scope.launch {
    val error = completeGoogleLogin(
      pick = {
        val request = googleRequest(activity.getString(R.string.default_web_client_id),explicitButton)
        val cred = credentialManager.getCredential(activity,request).credential
        require(cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
        GoogleIdTokenCredential.createFrom(cred.data).idToken
      },
      exchange = { token ->
        val auth = Firebase.auth
        val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token,null)).await()
        val uid = result.user?.uid
        uid != null && auth.currentUser?.uid == uid
      },
      onVerifying = onVerifying,
    )
    if (error == null) onAuthSuccess() else onAuthError(error)
  }
}

/**
 * Clean sign-out inside NonCancellable so CredentialManager clears before auth.signOut().
 */
fun signOutUser(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}
