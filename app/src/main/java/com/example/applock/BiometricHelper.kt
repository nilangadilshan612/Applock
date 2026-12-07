package com.example.applock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {

    fun canUseBiometric(activity: FragmentActivity): Boolean {
        val biometricManager = BiometricManager.from(activity)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        return biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun showFingerprintPrompt(
        activity: FragmentActivity,
        negativeButtonText: String = "PIN / අනෙක් ක්‍රමය",
        onSuccess: () -> Unit,
        onFallback: () -> Unit
    ) {
        if (!canUseBiometric(activity)) {
            onFallback()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                // User cancel කළොත් හෝ වෙනත් error එකක් ආවොත් PIN / Pattern / Password වලට යන්න
                onFallback()
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // ඇඟිල්ල හඳුනාගත්තේ නැහැ - user ට නැවත try කරන්න පුළුවන්
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("App Lock")
            .setSubtitle("ඇප් එක unlock කරන්න Fingerprint තබන්න")
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }
}
