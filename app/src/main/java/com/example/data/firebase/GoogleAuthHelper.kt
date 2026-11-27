package com.example.data.firebase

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
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val AUTH_TAG = "Auth"

/**
 * Holds a newly entered full name during Email Sign-Up or Phone OTP sign-in so
 * Firestore profile creation captures it immediately even before updateProfile settles.
 */
object PendingAuthProfile {
    @Volatile
    var fullName: String? = null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun mapFirebaseAuthError(e: Throwable): String {
    val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    return when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password. Please check and try again."
        "ERROR_USER_NOT_FOUND" -> "No account found with this email. Switch to Create Account to register."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email. Sign in instead."
        "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters long."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        "ERROR_INVALID_VERIFICATION_CODE" -> "Invalid 6-digit OTP code. Please check the SMS and try again."
        "ERROR_SESSION_EXPIRED" -> "OTP expired. Request a new verification code."
        "ERROR_INVALID_PHONE_NUMBER" -> "Enter a valid phone number including country code (e.g. +91)."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method is not enabled in Firebase Authentication."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Authentication failed. Please try again."
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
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
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to locate Activity context for Google Sign-In.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            PendingAuthProfile.fullName = null
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    scope.launch {
        try {
            PendingAuthProfile.fullName = null
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Email sign-in failed", e)
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun signUpWithEmail(
    fullName: String,
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    if (cleanName.length < 2) {
        onAuthError("Please enter your full name.")
        return
    }
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    scope.launch {
        try {
            PendingAuthProfile.fullName = cleanName
            val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            result.user?.let { user ->
                try {
                    user.updateProfile(userProfileChangeRequest {
                        displayName = cleanName
                    }).await()
                } catch (profileErr: Exception) {
                    Log.w(AUTH_TAG, "Display name update deferred: ${profileErr.message}")
                }
            }
            onAuthSuccess()
        } catch (e: Exception) {
            PendingAuthProfile.fullName = null
            Log.e(AUTH_TAG, "Email sign-up failed", e)
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun sendPasswordResetEmail(
    email: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
        onError("Enter your account email first to receive a password reset link.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("Password reset link sent to $cleanEmail. Check your inbox or spam folder.")
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Password reset failed", e)
            onError(mapFirebaseAuthError(e))
        }
    }
}

fun startPhoneOtpVerification(
    context: Context,
    phoneNumber: String,
    optionalFullName: String?,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to locate Activity context for Phone OTP verification.")
        return
    }
    val cleanPhone = phoneNumber.replace("\\s+".toRegex(), "")
    if (!cleanPhone.startsWith("+") || cleanPhone.length < 10) {
        onError("Enter a valid phone number with country code (e.g. +919876543210).")
        return
    }

    val cleanName = optionalFullName?.trim()?.takeIf { it.isNotBlank() }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    if (cleanName != null) {
                        PendingAuthProfile.fullName = cleanName
                    }
                    val result = Firebase.auth.signInWithCredential(credential).await()
                    if (cleanName != null) {
                        result.user?.let { user ->
                            try {
                                if (user.displayName.isNullOrBlank()) {
                                    user.updateProfile(userProfileChangeRequest {
                                        displayName = cleanName
                                    }).await()
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                    onAutoVerified()
                } catch (e: Exception) {
                    PendingAuthProfile.fullName = null
                    Log.e(AUTH_TAG, "Auto phone sign-in failed", e)
                    onError(mapFirebaseAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e(AUTH_TAG, "Phone verification failed", e)
            onError(mapFirebaseAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(cleanPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "PhoneAuthProvider invocation failed", e)
        onError(mapFirebaseAuthError(e))
    }
}

fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    optionalFullName: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanCode = smsCode.trim()
    if (cleanCode.length < 6) {
        onAuthError("Please enter the 6-digit OTP sent to your phone.")
        return
    }
    val cleanName = optionalFullName?.trim()?.takeIf { it.isNotBlank() }

    scope.launch {
        try {
            if (cleanName != null) {
                PendingAuthProfile.fullName = cleanName
            }
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val result = Firebase.auth.signInWithCredential(credential).await()
            if (cleanName != null) {
                result.user?.let { user ->
                    try {
                        if (user.displayName.isNullOrBlank()) {
                            user.updateProfile(userProfileChangeRequest {
                                displayName = cleanName
                            }).await()
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            onAuthSuccess()
        } catch (e: Exception) {
            PendingAuthProfile.fullName = null
            Log.e(AUTH_TAG, "OTP verification failed", e)
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                PendingAuthProfile.fullName = null
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
