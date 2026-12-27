package io.github.juanfm90.senderalia

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

/** Graba el GPS con el móvil bloqueado. La notificación fija es lo que evita que Android lo cierre. */
class RecorderService : Service(), LocationListener {
    private val thread = HandlerThread("gps")
    private var wake: PowerManager.WakeLock? = null
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        thread.start()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Grabación", NotificationManager.IMPORTANCE_LOW)
        )
    }

    @SuppressLint("MissingPermission", "WakelockTimeout")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            ServiceCompat.startForeground(this, 1, note("Grabando tu recorrido"), type)
            if (!running) {
                getSystemService(LocationManager::class.java)
                    .requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, thread.looper)
                wake = getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "senderalia:gps").apply { setReferenceCounted(false); acquire() }
                running = true
            }
            Track.setOn(this, true)
        } catch (e: Exception) { // sin permiso, sin GPS o reinicio no permitido por Android
            Track.setOn(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onLocationChanged(l: Location) = Track.add(this, l)
    override fun onProviderDisabled(provider: String) = notify("La ubicación está apagada")
    override fun onProviderEnabled(provider: String) = notify("Grabando tu recorrido")
    @Deprecated("Lo llaman los Android antiguos") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}

    override fun onDestroy() {
        getSystemService(LocationManager::class.java).removeUpdates(this)
        wake?.release()
        thread.quitSafely()
        super.onDestroy()
    }

    private fun notify(text: String) = getSystemService(NotificationManager::class.java).notify(1, note(text))

    private fun note(text: String): Notification = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_note)
        .setColor(getColor(R.color.rojo))
        .setContentTitle(text)
        .setContentText("Toca para abrir Senderalia")
        .setOngoing(true)
        .setSilent(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        .build()

    companion object {
        private const val CHANNEL = "grabacion"
        fun start(c: Context) { c.startForegroundService(Intent(c, RecorderService::class.java)) }
        fun stop(c: Context) { Track.setOn(c, false); c.stopService(Intent(c, RecorderService::class.java)) }
    }
}
