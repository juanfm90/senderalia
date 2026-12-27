package io.github.juanfm90.senderalia

import android.content.Context
import android.location.Location
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile

/**
 * Puntos de la grabación en curso. El servicio los añade a un archivo, uno por línea, y la web los lee
 * desde la posición en la que se quedó. Así no se pierde nada aunque Android cierre la pantalla de la app.
 */
object Track {
    private const val MAX = 256 * 1024
    private fun file(c: Context) = File(c.filesDir, "grabacion.jsonl")
    private fun prefs(c: Context) = c.getSharedPreferences("grabacion", Context.MODE_PRIVATE)

    fun isOn(c: Context) = prefs(c).getBoolean("on", false)
    fun setOn(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on).commit()

    @Synchronized
    fun clear(c: Context) {
        file(c).writeText("")
        prefs(c).edit().putLong("start", System.currentTimeMillis()).commit()
    }

    fun start(c: Context) = prefs(c).getLong("start", 0)

    @Synchronized
    fun add(c: Context, l: Location) {
        val p = JSONArray()
            .put(System.currentTimeMillis()).put(l.latitude).put(l.longitude)
            .put(if (l.hasAltitude()) l.altitude else JSONObject.NULL)
            .put(if (l.hasAccuracy()) l.accuracy.toDouble() else 999.0)
            .put(if (l.hasSpeed()) l.speed.toDouble() else JSONObject.NULL)
            .put(if (l.hasBearing()) l.bearing.toDouble() else JSONObject.NULL)
        file(c).appendText("$p\n")
    }

    /** Líneas completas a partir de un byte: {"to": nueva posición, "rows": [...], "more": quedan más} */
    @Synchronized
    fun read(c: Context, from: Long): String {
        val f = file(c)
        val size = f.length()
        if (from < 0 || from >= size) return """{"to":${minOf(maxOf(from, 0), size)},"rows":[],"more":false}"""
        val bytes = ByteArray(minOf(MAX.toLong(), size - from).toInt())
        RandomAccessFile(f, "r").use { it.seek(from); it.readFully(bytes) }
        val end = bytes.lastIndexOf('\n'.code.toByte()) + 1
        val rows = String(bytes, 0, end, Charsets.UTF_8).trim().replace('\n', ',')
        return """{"to":${from + end},"rows":[$rows],"more":${end > 0 && from + end < size}}"""
    }
}
