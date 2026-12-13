package com.example.auth

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private const val TAG = "IndianPhoneOtp"
private val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")

fun isValidIndianMobile(tenDigits: String): Boolean {
    return INDIAN_MOBILE_REGEX.matches(tenDigits.trim())
}

fun formatIndianE164(tenDigits: String): String {
    return "+91${tenDigits.trim()}"
}

fun startIndianPhoneOtpVerification(
    context: Context,
    tenDigits: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onInstantVerified: (PhoneAuthCredential) -> Unit,
    onVerificationFailed: (String) -> Unit
) {
    if (!isValidIndianMobile(tenDigits)) {
        onVerificationFailed("Enter a valid 10-digit Indian mobile number starting with 6-9.")
        return
    }
    val activity = context.findActivity() ?: run {
        onVerificationFailed("Activity context unavailable for reCAPTCHA verification.")
        return
    }

    val phoneNumber = formatIndianE164(tenDigits)
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            onInstantVerified(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e(TAG, "Phone OTP verification failed", e)
            val msg = e.localizedMessage ?: "SMS OTP verification could not be started."
            onVerificationFailed(
                "$msg (Note: Firebase Phone Auth requires Phone sign-in enabled in Firebase Console.)"
            )
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(phoneNumber)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        optionsBuilder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
}

suspend fun submitIndianOtpCredential(
    verificationId: String,
    otpCode: String
): Result<String> {
    return try {
        val cleaned = otpCode.trim()
        require(cleaned.length == 6 && cleaned.all { it.isDigit() }) {
            "Enter the 6-digit SMS OTP code."
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, cleaned)
        val user = Firebase.auth.currentUser
        if (user != null) {
            // Link or update phone number on the active Google-authenticated Firebase account
            user.updatePhoneNumber(credential).await()
            Result.success(user.phoneNumber ?: "Verified")
        } else {
            // Sign in directly with Firebase Phone Auth if user initiated OTP sign-in
            val authResult = Firebase.auth.signInWithCredential(credential).await()
            Result.success(authResult.user?.phoneNumber ?: "Verified")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "OTP credential submission failed", e)
        Result.failure(e)
    }
}
