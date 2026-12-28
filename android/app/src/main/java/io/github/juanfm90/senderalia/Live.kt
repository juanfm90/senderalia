package io.github.juanfm90.senderalia

import android.content.Context
import android.location.Location

/**
 * Cómo va la grabación, para la notificación y la voz mientras la web duerme. Las cifras buenas son las de la web,
 * que las manda aquí cada vez que guarda; entre medias, el servicio suma por su cuenta con el mismo filtro.
 */
class Live(c: Context) {
    // Los mismos ajustes que en index.html: MAX_ACC, MIN_STEP, GAP_S y GAP_M
    private val maxAcc = 30f; private val minStep = 3.0; private val gapS = 30; private val gapM = 80

    private val prefs = c.getSharedPreferences("vivo", Context.MODE_PRIVATE)
    private var ms = 0L
    private var since = 0L
    private var meters = 0.0
    private var maxSpeed = 50.0
    private var every = 0
    private var told = 0
    private var last: Location? = null
    private var lastFix = 0L
    var name = "Actividad"; private set
    var wheels = false; private set
    val distance @Synchronized get() = meters
    val elapsed @Synchronized get() = ms + maxOf(0L, System.currentTimeMillis() - since)

    init { load() }

    @Synchronized
    private fun load() {
        ms = prefs.getLong("ms", 0); since = prefs.getLong("since", System.currentTimeMillis())
        meters = prefs.getFloat("m", 0f).toDouble(); every = prefs.getInt("every", 0)
        maxSpeed = prefs.getFloat("max", 50f).toDouble()
        name = prefs.getString("name", null) ?: "Actividad"; wheels = prefs.getBoolean("wheels", false)
        told = if (every > 0) (meters / 1000 / every).toInt() else 0
    }

    /** La web acaba de contar cómo va: se toma su cifra sin repetir avisos ya dados */
    @Synchronized
    fun sync() { val before = told; val had = every; load(); if (had == every) told = maxOf(told, before) }

    /** Suma un punto. Devuelve los kilómetros que toca decir en voz alta, o 0. */
    @Synchronized
    fun add(l: Location): Int {
        if (!l.hasAccuracy() || l.accuracy > maxAcc) return 0
        val now = System.currentTimeMillis(); val prev = last; val gap = (now - lastFix) / 1000
        if (prev == null) { last = l; lastFix = now; return 0 }
        val d = prev.distanceTo(l).toDouble()
        val dt = maxOf((l.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1e9, .5)
        when {
            gap > gapS && d > gapM -> last = l
            d < maxOf(minStep, l.accuracy * .35) -> Unit
            d / dt > maxSpeed -> return 0
            else -> { meters += d; last = l; prefs.edit().putFloat("m", meters.toFloat()).apply() }
        }
        lastFix = now
        val n = if (every > 0) (meters / 1000 / every).toInt() else 0
        if (n <= told) return 0
        told = n
        return n * every
    }

    companion object {
        private fun prefs(c: Context) = c.getSharedPreferences("vivo", Context.MODE_PRIVATE)

        fun base(c: Context, ms: Long, meters: Double, name: String, wheels: Boolean, every: Int, max: Double) {
            prefs(c).edit().putLong("ms", ms).putLong("since", System.currentTimeMillis()).putFloat("m", meters.toFloat())
                .putString("name", name).putBoolean("wheels", wheels).putInt("every", every).putFloat("max", max.toFloat()).commit()
        }

        /** Hora a la que se pausó desde la notificación; 0 si no se ha hecho */
        fun pausedAt(c: Context) = prefs(c).getLong("paused", 0)
        fun setPaused(c: Context, at: Long) { prefs(c).edit().putLong("paused", at).commit() }
    }
}
