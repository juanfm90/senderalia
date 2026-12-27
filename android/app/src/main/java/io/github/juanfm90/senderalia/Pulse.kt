package io.github.juanfm90.senderalia

import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.ReadRecordsRequestUsingFilters
import android.health.connect.ReadRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.HeartRateRecord
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import java.time.Instant

/** Lee de Health Connect el pulso que ha dejado allí el reloj (Garmin Connect u otra app). Solo lectura. */
object Pulse {
    const val PERMISSION = "android.permission.health.READ_HEART_RATE"
    private const val BEFORE = 24 * 3600_000L // Health Connect busca por la hora en que empieza cada registro, y el reloj pudo empezar antes que la ruta
    private const val GARMIN = "com.garmin.android.apps.connectmobile"

    /** no: este móvil no tiene Health Connect integrado. pedir: falta el permiso. ok: se puede leer. */
    fun state(c: Context): String = when {
        Build.VERSION.SDK_INT < 34 || c.getSystemService(HealthConnectManager::class.java) == null -> "no"
        c.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED -> "ok"
        else -> "pedir"
    }

    /** Devuelve [[hora en ms, pulsaciones], ...] en texto, o null si falla. Si hay varias fuentes, usa solo una para no mezclarlas. */
    @RequiresApi(34)
    fun read(c: Context, from: Long, to: Long, done: (String?) -> Unit) {
        val hc = c.getSystemService(HealthConnectManager::class.java) ?: return done(null)
        val found = HashMap<String, MutableList<LongArray>>()
        fun page(token: Long?) {
            val request = ReadRecordsRequestUsingFilters.Builder(HeartRateRecord::class.java)
                .setTimeRangeFilter(TimeInstantRangeFilter.Builder().setStartTime(Instant.ofEpochMilli(from - BEFORE)).setEndTime(Instant.ofEpochMilli(to)).build())
                .setPageSize(1000).apply { if (token != null) setPageToken(token) }.build()
            hc.readRecords(request, c.mainExecutor, object : OutcomeReceiver<ReadRecordsResponse<HeartRateRecord>, HealthConnectException> {
                override fun onResult(r: ReadRecordsResponse<HeartRateRecord>) {
                    for (rec in r.records) {
                        val list = found.getOrPut(rec.metadata.dataOrigin.packageName ?: "") { mutableListOf() }
                        for (s in rec.samples) { val t = s.time.toEpochMilli(); if (t in from..to) list += longArrayOf(t, s.beatsPerMinute) }
                    }
                    if (r.nextPageToken != -1L) page(r.nextPageToken) else done(pick(found))
                }
                override fun onError(e: HealthConnectException) = done(null)
            })
        }
        try { page(null) } catch (e: SecurityException) { done(null) }
    }

    private fun pick(found: Map<String, List<LongArray>>): String {
        val best = found[GARMIN]?.takeIf { it.isNotEmpty() } ?: found.values.maxByOrNull { it.size } ?: emptyList()
        return best.sortedBy { it[0] }.distinctBy { it[0] }.joinToString(",", "[", "]") { "[${it[0]},${it[1]}]" }
    }
}
