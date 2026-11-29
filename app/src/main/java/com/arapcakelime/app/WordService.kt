package com.arapcakelime.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/**
 * Arka planda çalışır, ekran kilidi her açıldığında (ACTION_USER_PRESENT)
 * yeni kelime kartını açar. Bu yayın yalnızca çalışma anında kaydedilen
 * bir alıcıya geldiği için ön plan servisi gerekir.
 */
class WordService : Service() {

    private var registered = false

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) showNextWord()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        goForeground(null)
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(unlockReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(unlockReceiver, filter)
        }
        registered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Prefs.isEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) {
            try { unregisterReceiver(unlockReceiver) } catch (e: Exception) {}
            registered = false
        }
        super.onDestroy()
    }

    private fun showNextWord() {
        val index = Prefs.nextIndex(this)
        // Kart açılamasa bile (izin yoksa) kelime bildirimde görünsün
        goForeground(Words.list[index])
        val i = Intent(this, WordActivity::class.java)
            .putExtra(WordActivity.EXTRA_INDEX, index)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        try { startActivity(i) } catch (e: Exception) {}
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, "Kelime kartı", NotificationManager.IMPORTANCE_LOW)
        ch.description = "Kilit açılınca kelime göstermek için arka plan bildirimi"
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    private fun goForeground(word: Word?) {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = word?.let { "${it.arapca}  •  ${Prefs.meaning(this, it)}" } ?: "Arapça Kelime aktif"
        val text = word?.let { "Okunuşu: ${it.okunus}" } ?: "Kilit her açıldığında yeni bir kelime gelecek"
        val n: Notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kitap)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, n)
            }
        } catch (e: Exception) {
            stopSelf()
        }
    }

    companion object {
        private const val CHANNEL_ID = "kelime_karti"
        private const val NOTIF_ID = 1

        fun start(c: Context) {
            try {
                c.startForegroundService(Intent(c, WordService::class.java))
            } catch (e: Exception) {}
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, WordService::class.java))
        }
    }
}
