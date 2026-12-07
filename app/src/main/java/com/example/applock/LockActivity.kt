package com.example.applock

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LockActivity : AppCompatActivity() {

    private lateinit var securityManager: SecurityManager
    private lateinit var tvStatus: TextView
    private lateinit var etSecret: EditText
    private lateinit var btnUnlock: Button
    private lateinit var btnFingerprint: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock)

        securityManager = SecurityManager(this)

        tvStatus = findViewById(R.id.tvStatus)
        etSecret = findViewById(R.id.etSecret)
        btnUnlock = findViewById(R.id.btnUnlock)
        btnFingerprint = findViewById(R.id.btnFingerprint)

        setupInputModeByLockType()

        btnUnlock.setOnClickListener {
            val entered = etSecret.text.toString()
            if (entered.isBlank()) {
                Toast.makeText(this, "කරුණාකර ඔබේ PIN / Pattern / Password ඇතුළත් කරන්න", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (securityManager.verifyCredential(entered)) {
                unlockSuccess()
            } else {
                etSecret.text.clear()
                tvStatus.text = "වැරදියි! නැවත උත්සාහ කරන්න"
                Toast.makeText(this, "Incorrect credential", Toast.LENGTH_SHORT).show()
            }
        }

        if (securityManager.isBiometricEnabled() && BiometricHelper.canUseBiometric(this)) {
            btnFingerprint.visibility = View.VISIBLE
            btnFingerprint.setOnClickListener { triggerFingerprint() }
            triggerFingerprint()
        } else {
            btnFingerprint.visibility = View.GONE
        }
    }

    private fun setupInputModeByLockType() {
        when (securityManager.getLockType()) {
            SecurityManager.TYPE_PIN -> {
                etSecret.hint = "PIN අංකය ගහන්න"
                etSecret.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                tvStatus.text = "Unlock කරන්න PIN එක ඇතුළත් කරන්න"
            }
            SecurityManager.TYPE_PATTERN -> {
                // Pattern sequence (උදා: 0-1-2-5-8) හෝ තාවකාලික input test සඳහා
                etSecret.hint = "Pattern (උදා: 0-1-2-5-8)"
                etSecret.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                tvStatus.text = "Unlock කරන්න Pattern එක ඇතුළත් කරන්න"
            }
            else -> {
                etSecret.hint = "Password එක ගහන්න"
                etSecret.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                tvStatus.text = "Unlock කරන්න Password එක ඇතුළත් කරන්න"
            }
        }
    }

    private fun triggerFingerprint() {
        BiometricHelper.showFingerprintPrompt(
            activity = this,
            negativeButtonText = "PIN / Password",
            onSuccess = {
                runOnUiThread { unlockSuccess() }
            },
            onFallback = {
                runOnUiThread {
                    etSecret.requestFocus()
                }
            }
        )
    }

    private fun unlockSuccess() {
        setResult(Activity.RESULT_OK)
        finish()
    }

    @Deprecated("Use OnBackPressedDispatcher")
    override fun onBackPressed() {
        // Lock screen එකේදී Back button එකෙන් lock bypass වෙන්න දෙන්නේ නැහැ
        moveTaskToBack(true)
    }
}
