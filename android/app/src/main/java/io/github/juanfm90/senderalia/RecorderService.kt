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
import java.util.Locale

/**
 * Graba el GPS con el móvil bloqueado. La notificación fija es lo que evita que Android lo cierre; además
 * enseña cómo va la actividad en la pantalla bloqueada y permite pausarla sin abrir la app.
 */
class RecorderService : Service(), LocationListener {
    private val thread = HandlerThread("gps")
    private var wake: PowerManager.WakeLock? = null
    private var running = false
    private lateinit var live: Live
    private var voice: Voice? = null
    private var shown = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        thread.start()
        live = Live(this)
        self = this
        channel(this)
    }

    @SuppressLint("MissingPermission", "WakelockTimeout")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == PAUSE) {
            Live.setPaused(this, System.currentTimeMillis())
            Track.setOn(this, false)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            manager(this).notify(2, builder(this).setContentTitle("${km()} km, en pausa").setContentText("Toca para seguir o terminar").setAutoCancel(true).build())
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            ServiceCompat.startForeground(this, 1, note(), type)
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

    override fun onLocationChanged(l: Location) {
        if (!Track.isOn(this)) return // acaba de pausarse
        Track.add(this, l)
        val n = live.add(l)
        if (n > 0) (voice ?: Voice(this).also { voice = it }).say(spoken(n))
        val t = System.currentTimeMillis()
        if (n > 0 || t - shown >= 3000) { shown = t; manager(this).notify(1, note()) }
    }
    override fun onProviderDisabled(provider: String) = manager(this).notify(1, note("La ubicación está apagada"))
    override fun onProviderEnabled(provider: String) = manager(this).notify(1, note())
    @Deprecated("Lo llaman los Android antiguos") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}

    override fun onDestroy() {
        getSystemService(LocationManager::class.java).removeUpdates(this)
        wake?.release()
        voice?.close()
        self = null
        thread.quitSafely()
        super.onDestroy()
    }

    private fun km() = String.format(ES, "%.2f", live.distance / 1000)
    /** Segundos por kilómetro, o null si aún es pronto para saberlo */
    private fun pace(): Int? = if (live.distance < 50) null else (live.elapsed / live.distance).toInt().takeIf { it < 6000 }
    private fun speed() = String.format(ES, "%.1f", live.distance / maxOf(live.elapsed, 1L) * 3600)

    private fun spoken(n: Int): String {
        val p = pace() ?: 0
        return "$n ${if (n > 1) "kilómetros" else "kilómetro"}. " +
            if (live.wheels) "Media, ${speed()} kilómetros por hora." else "Ritmo, ${p / 60} minutos ${p % 60}."
    }

    private fun note(problem: String? = null): Notification {
        val how = when {
            problem != null -> problem
            live.distance < 50 -> "Grabando"
            live.wheels -> "${speed()} km/h de media"
            else -> pace()?.let { "${it / 60}:${"%02d".format(it % 60)} min/km" } ?: "Grabando"
        }
        val pause = PendingIntent.getService(this, 1, Intent(this, RecorderService::class.java).setAction(PAUSE), PendingIntent.FLAG_IMMUTABLE)
        return builder(this)
            .setContentTitle("${km()} km")
            .setContentText(how)
            .setSubText(live.name)
            .setWhen(System.currentTimeMillis() - live.elapsed)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Pausar", pause)
            .build()
    }

    companion object {
        private const val CHANNEL = "en_vivo"
        private const val PAUSE = "pausar"
        private val ES = Locale("es", "ES")
        @Volatile private var self: RecorderService? = null

        private fun manager(c: Context) = c.getSystemService(NotificationManager::class.java)

        // Importancia normal, pero sin sonido ni vibración: muchos móviles esconden las silenciosas en la pantalla bloqueada
        private fun channel(c: Context) = manager(c).run {
            deleteNotificationChannel("grabacion")
            createNotificationChannel(NotificationChannel(CHANNEL, "Actividad en curso", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            })
        }

        private fun builder(c: Context) = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_note)
            .setColor(c.getColor(R.color.coral))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))

        fun start(c: Context) { Live.setPaused(c, 0); hidePaused(c); c.startForegroundService(Intent(c, RecorderService::class.java)) }
        fun stop(c: Context) { Track.setOn(c, false); c.stopService(Intent(c, RecorderService::class.java)) }
        fun sync() { self?.live?.sync() }
        fun hidePaused(c: Context) = manager(c).cancel(2)
    }
}
