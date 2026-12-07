package com.example.applock

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var securityManager: SecurityManager
    private lateinit var rvApps: RecyclerView
    private lateinit var tvPermissionStatus: TextView
    private lateinit var btnFixPermissions: Button
    private lateinit var btnLockMethod: Button
    private lateinit var switchBiometric: Switch
    private lateinit var bannerContainer: FrameLayout

    private var appList: List<AppItem> = emptyList()
    private lateinit var adapter: AppsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        securityManager = SecurityManager(this)

        rvApps = findViewById(R.id.rvApps)
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        btnFixPermissions = findViewById(R.id.btnFixPermissions)
        btnLockMethod = findViewById(R.id.btnLockMethod)
        switchBiometric = findViewById(R.id.switchBiometric)
        bannerContainer = findViewById(R.id.bannerContainer)

        rvApps.layoutManager = LinearLayoutManager(this)
        adapter = AppsAdapter(emptyList()) { item ->
            toggleAppLock(item)
        }
        rvApps.adapter = adapter

        btnFixPermissions.setOnClickListener {
            checkAndRequestPermissionsStepByStep()
        }

        btnLockMethod.setOnClickListener {
            showLockMethodDialog()
        }

        switchBiometric.isChecked = securityManager.isBiometricEnabled()
        switchBiometric.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !BiometricHelper.canUseBiometric(this)) {
                switchBiometric.isChecked = false
                Toast.makeText(
                    this,
                    "මෙම උපාංගයේ Fingerprint සක්‍රිය කළ නොහැක",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                securityManager.setBiometricEnabled(isChecked)
            }
        }

        setupSettingsBottomBanner()
        loadAppsList()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionUI()
        loadAppsList()

        if (PermissionHelper.hasUsageStatsPermission(this) && PermissionHelper.hasOverlayPermission(this)) {
            startLockMonitorService()
        }
    }

    private fun updatePermissionUI() {
        val hasUsage = PermissionHelper.hasUsageStatsPermission(this)
        val hasOverlay = PermissionHelper.hasOverlayPermission(this)

        if (hasUsage && hasOverlay) {
            tvPermissionStatus.text = "Permissions සක්‍රියයි — App Lock ක්‍රියාත්මකයි"
            btnFixPermissions.visibility = View.GONE
        } else {
            val missing = mutableListOf<String>()
            if (!hasUsage) missing.add("Usage Access")
            if (!hasOverlay) missing.add("Display Over Other Apps")
            tvPermissionStatus.text = "අවශ්‍ය Permissions: ${missing.joinToString(" + ")}"
            btnFixPermissions.visibility = View.VISIBLE
        }
    }

    private fun checkAndRequestPermissionsStepByStep() {
        when {
            !PermissionHelper.hasUsageStatsPermission(this) -> {
                Toast.makeText(this, "ලැයිස්තුවෙන් ඇප් එක තෝරා Usage Access Allow කරන්න", Toast.LENGTH_LONG).show()
                PermissionHelper.openUsageStatsSettings(this)
            }
            !PermissionHelper.hasOverlayPermission(this) -> {
                Toast.makeText(this, "Display over other apps Allow කරන්න", Toast.LENGTH_LONG).show()
                PermissionHelper.openOverlayPermissionSettings(this)
            }
            else -> {
                startLockMonitorService()
                Toast.makeText(this, "සියලු Permissions සූදානම්!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startLockMonitorService() {
        val serviceIntent = Intent(this, AppLockService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun loadAppsList() {
        val locked = securityManager.getLockedApps()
        appList = InstalledAppsHelper.getUserLaunchableApps(this, locked)
        adapter.updateItems(appList)
    }

    private fun toggleAppLock(item: AppItem) {
        val newState = !item.isLocked
        item.isLocked = newState
        securityManager.setAppLocked(item.packageName, newState)
        adapter.notifyDataSetChanged()
    }

    private fun showLockMethodDialog() {
        val methods = arrayOf("PIN", "Pattern", "Password")
        val types = arrayOf(
            SecurityManager.TYPE_PIN,
            SecurityManager.TYPE_PATTERN,
            SecurityManager.TYPE_PASSWORD
        )
        val currentIdx = types.indexOf(securityManager.getLockType()).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Lock ක්‍රමය සහ Secret සකසන්න")
            .setSingleChoiceItems(methods, currentIdx) { dialog, which ->
                dialog.dismiss()
                promptForNewSecret(methods[which], types[which])
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun promptForNewSecret(label: String, lockType: String) {
        val input = android.widget.EditText(this).apply {
            hint = if (lockType == SecurityManager.TYPE_PATTERN) {
                "Pattern sequence (උදා: 0-1-2-5-8)"
            } else {
                "නව $label ඇතුළත් කරන්න"
            }
        }

        AlertDialog.Builder(this)
            .setTitle("නව $label සකසන්න")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val secret = input.text.toString().trim()
                if (secret.length < 4) {
                    Toast.makeText(this, "අවම අකුරු/අංක 4ක්වත් ඇතුළත් කරන්න", Toast.LENGTH_SHORT).show()
                } else {
                    securityManager.saveCredential(lockType, secret)
                    btnLockMethod.text = "Lock Method: $label"
                    Toast.makeText(this, "$label සාර්ථකව save වුණා", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupSettingsBottomBanner() {
        // Settings/Main screen එකේ පහළ banner container එක සූදානම් කිරීම.
        // AdMob SDK dependency එකේ Ad Unit ID එක add කළාම මෙතනට AdView එක attach කරන්න පුළුවන්.
        bannerContainer.visibility = View.VISIBLE
    }

    private class AppsAdapter(
        private var items: List<AppItem>,
        private val onItemClick: (AppItem) -> Unit
    ) : RecyclerView.Adapter<AppsAdapter.AppViewHolder>() {

        class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
            val tvName: TextView = view.findViewById(R.id.tvAppName)
            val tvLockState: TextView = view.findViewById(R.id.tvLockState)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_app_lock, parent, false)
            return AppViewHolder(view)
        }

        override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
            val item = items[position]
            holder.ivIcon.setImageDrawable(item.icon)
            holder.tvName.text = item.appName
            holder.tvLockState.text = if (item.isLocked) "LOCKED" else "Unlocked"
            holder.itemView.setOnClickListener { onItemClick(item) }
        }

        override fun getItemCount(): Int = items.size

        fun updateItems(newItems: List<AppItem>) {
            items = newItems
            notifyDataSetChanged()
        }
    }
}
