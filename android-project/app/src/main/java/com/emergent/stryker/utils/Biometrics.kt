package com.emergent.stryker.utils

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

sealed class BiometricOutcome {
    data object Success : BiometricOutcome()
    data class Error(val code: Int, val message: String) : BiometricOutcome()
    data object Unavailable : BiometricOutcome()
}

object Biometrics {

    private val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(allowed) ==
                BiometricManager.BIOMETRIC_SUCCESS

    suspend fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock history",
        subtitle: String = "Authenticate to view past OSINT scans",
    ): BiometricOutcome = suspendCancellableCoroutine { cont ->
        if (!canAuthenticate(activity)) {
            cont.resume(BiometricOutcome.Unavailable); return@suspendCancellableCoroutine
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (cont.isActive) cont.resume(BiometricOutcome.Success)
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (cont.isActive) cont.resume(BiometricOutcome.Error(errorCode, errString.toString()))
                }
                override fun onAuthenticationFailed() { /* user may retry */ }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(allowed)
            .build()
        runCatching { prompt.authenticate(info) }.onFailure { t ->
            if (cont.isActive) cont.resume(BiometricOutcome.Error(-1, t.message ?: "prompt failed"))
        }
    }
}
