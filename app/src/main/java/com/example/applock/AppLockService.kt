package com.example.applock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class AppLockService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var securityManager: SecurityManager
    private var lastForegroundPkg: String? = null
    private var unlockedTempPkg: String? = null

    companion object {
        private const val CHANNEL_ID = "app_lock_service_channel"
        private const val NOTIFICATION_ID = 1001
        private const val CHECK_INTERVAL_MS = 400L
    }

    private val monitorRunnable = object : Runnable {
        override fun run() {
            checkForegroundApp()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        securityManager = SecurityManager(this)
        startAsForeground()
        handler.post(monitorRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra("unlocked_pkg")?.let {
            unlockedTempPkg = it
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Lock Protection",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("App Lock Active")
            .setContentText("Protecting your selected apps")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun checkForegroundApp() {
        if (!PermissionHelper.hasUsageStatsPermission(this) || !PermissionHelper.hasOverlayPermission(this)) {
            return
        }

        val currentPkg = getCurrentForegroundPackage() ?: return
        if (currentPkg == packageName) return

        // වෙනත් ඇප් එකකට මාරු වුණොත් කලින් තාවකාලිකව unlock කරපු ඇප් එක reset කරනවා
        if (currentPkg != lastForegroundPkg) {
            if (unlockedTempPkg != null && currentPkg != unlockedTempPkg) {
                unlockedTempPkg = null
            }
            lastForegroundPkg = currentPkg
        }

        val lockedApps = securityManager.getLockedApps()
        if (lockedApps.contains(currentPkg) && currentPkg != unlockedTempPkg) {
            unlockedTempPkg = currentPkg
            val lockIntent = Intent(this, LockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("target_pkg", currentPkg)
            }
            startActivity(lockIntent)
        }
    }

    private fun getCurrentForegroundPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val beginTime = endTime - 5000L

        val events = usm.queryEvents(beginTime, endTime)
        val event = UsageEvents.Event()
        var latestPkg: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    override fun onDestroy() {
        handler.removeCallbacks(monitorRunnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
