package com.example.data.cloud

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val APP_CHECK_TAG = "AppCheckInit"
private const val AUTH_TAG = "TVReader_GoogleAuth"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Configures Firebase App Check before any Compose UI or Firebase requests run.
 * Must be called from MainActivity.onCreate() after super.onCreate(savedInstanceState).
 */
fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }

    if (BuildConfig.DEBUG) {
      val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
      if (!debugToken.isNullOrEmpty()) {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
          "$DEBUG_STORE_PREFIX$persistenceKey",
          Context.MODE_PRIVATE
        )
        // CRITICAL: Must use synchronous commit() before installing DebugAppCheckProviderFactory
        prefs.edit()
          .putString(DEBUG_SECRET_KEY, debugToken)
          .commit()
        Log.d(APP_CHECK_TAG, "App Check debug secret configured successfully.")
      } else {
        Log.w(APP_CHECK_TAG, "No debug token found in Intent extra.")
      }

      FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        DebugAppCheckProviderFactory.getInstance()
      )
      Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed.")
    } else {
      val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
      if (resId != 0) {
        val siteKey = context.getString(resId)
        if (siteKey.isNotBlank()) {
          FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
          )
          Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
        } else {
          Log.e(APP_CHECK_TAG, "recaptcha_site_key resource string is blank.")
        }
      } else {
        Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found in package.")
      }
    }
  } catch (e: Exception) {
    Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
  }
}

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", provider.email)
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put("error", rootError.message ?: rootError.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    trySend(firebaseAuth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

/**
 * Silent check for an already-authorized Google credential via Credential Manager.
 */
suspend fun attemptAutoSignIn(
  context: Context,
  auth: FirebaseAuth = Firebase.auth
): Result<FirebaseUser?> {
  if (auth.currentUser != null) return Result.success(auth.currentUser)
  return try {
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(context.getString(R.string.default_web_client_id))
      .setAutoSelectEnabled(true)
      .build()

    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()

    val response = credentialManager.getCredential(context, request)
    val credential = response.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = auth.signInWithCredential(firebaseCredential).await()
      Result.success(authResult.user)
    } else {
      Result.success(null)
    }
  } catch (_: NoCredentialException) {
    Result.success(null)
  } catch (_: GetCredentialCancellationException) {
    Result.success(null)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Log.w(AUTH_TAG, "Silent Google auto sign-in unavailable: ${e.message}")
    Result.success(null)
  }
}

/**
 * Interactive Google Sign-In flow via Jetpack Credential Manager (GetSignInWithGoogleOption).
 */
suspend fun onGoogleSignInClicked(
  activityContext: Context,
  auth: FirebaseAuth = Firebase.auth
): Result<FirebaseUser> {
  return try {
    val credentialManager = CredentialManager.create(activityContext)
    val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
      activityContext.getString(R.string.default_web_client_id)
    ).build()

    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInWithGoogleOption)
      .build()

    val result = credentialManager.getCredential(
      request = request,
      context = activityContext
    )
    val credential = result.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = auth.signInWithCredential(firebaseCredential).await()
      val user = authResult.user
        ?: return Result.failure(IllegalStateException("Google Sign-In did not return a Firebase user."))
      Result.success(user)
    } else {
      Result.failure(IllegalStateException("Unsupported credential type returned."))
    }
  } catch (e: GetCredentialCancellationException) {
    Log.w(AUTH_TAG, "Google Sign-In cancelled by user", e)
    Result.failure(e)
  } catch (e: GetCredentialException) {
    Log.e(AUTH_TAG, "Credential Manager sign-in failed", e)
    Result.failure(e)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Log.e(AUTH_TAG, "Firebase Google authentication failed", e)
    Result.failure(e)
  }
}

/**
 * Detaches active listeners, clears Credential Manager state, and signs out cleanly
 * under NonCancellable context so cleanup cannot be interrupted mid-transition.
 */
suspend fun signOutWithCleanup(
  context: Context,
  auth: FirebaseAuth = Firebase.auth,
  onBeforeSignOut: () -> Unit = {}
) {
  withContext(NonCancellable) {
    runCatching { onBeforeSignOut() }
    runCatching {
      CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    }.onFailure { err ->
      Log.w(AUTH_TAG, "Failed clearing Credential Manager state", err)
    }
    auth.signOut()
  }
}
