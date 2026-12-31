package io.github.juanfm90.senderalia

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Trae de Garmin Connect el archivo original que grabó el reloj, con la API personal de Garmin: cada persona crea su clave
 * y solo ve sus propios datos. La clave se guarda cifrada en este móvil, con una llave que no puede salir de él.
 * https://developer.garmin.com/gc-developer-program/personal/personal-api/
 */
object Garmin {
    private const val BASE = "https://personal.connectapi.garmin.com"
    private const val ALIAS = "garmin"
    private const val MAX = 25_000_000

    /** why: clave, limite, red, nada o archivo. La web lo cuenta con palabras. */
    class Problem(val why: String) : IOException(why)

    private var token: String? = null
    private var tokenAt = 0L

    private fun prefs(c: Context) = c.getSharedPreferences("garmin", Context.MODE_PRIVATE)
    fun connected(c: Context) = prefs(c).contains("clave")

    private fun secret(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    private fun key(c: Context): String {
        val saved = prefs(c).getString("clave", null) ?: throw Problem("clave")
        return try {
            val (iv, data) = saved.split(".").map { Base64.decode(it, Base64.NO_WRAP) }
            Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, iv)); String(doFinal(data)) }
        } catch (e: Exception) { throw Problem("clave") } // la llave del móvil ha cambiado: hay que volver a escribirla
    }

    /** Comprueba la clave con Garmin y, si vale, la guarda */
    @Synchronized
    fun connect(c: Context, key: String) {
        val t = login(key)
        val (iv, data) = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, secret()); iv to doFinal(key.toByteArray()) }
        prefs(c).edit().putString("clave", Base64.encodeToString(iv, Base64.NO_WRAP) + "." + Base64.encodeToString(data, Base64.NO_WRAP)).commit()
        token = t; tokenAt = System.currentTimeMillis()
    }

    @Synchronized
    fun forget(c: Context) {
        prefs(c).edit().clear().commit(); token = null
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
    }

    /** kcal: las totales que enseña Garmin Connect, o 0 si no las da */
    class Found(val act: Long, val kcal: Double, val fit: ByteArray)

    /** La actividad que coincide con esas horas, con su archivo FIT */
    @Synchronized
    fun fetch(c: Context, from: Long, to: Long): Found {
        val key = key(c)
        if (token == null || System.currentTimeMillis() - tokenAt > 20 * 3600_000L) renew(key) // dura 24 horas
        return try { find(from, to) } catch (e: Problem) { if (e.why != "clave") throw e; renew(key); find(from, to) }
    }

    private fun renew(key: String) { token = null; token = login(key); tokenAt = System.currentTimeMillis() }

    private fun login(key: String): String =
        String(call("POST", "/personalapitoken-service/personal-api/personal-api-key/token", "ApiKey $key", "*/*")).trim().ifEmpty { throw Problem("red") }

    private fun find(from: Long, to: Long): Found {
        // Las fechas son las del lugar donde se hizo la actividad: un día de margen por cada lado
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US); val d = 24 * 3600_000L
        val list = String(call("GET", "/activitylist-service/activities/search/activities?start=0&limit=50&startDate=${day.format(Date(from - d))}&endDate=${day.format(Date(to + d))}", "Bearer $token", "application/json"))
        val all = try { JSONArray(list.ifBlank { "[]" }) } catch (e: Exception) { throw Problem("red") }
        val gmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("GMT") }
        var best = 0L; var kcal = 0.0; var most = 0.3 // al menos un 30 % de la más corta tiene que coincidir
        for (i in 0 until all.length()) {
            val a: JSONObject = all.optJSONObject(i) ?: continue
            val s = runCatching { gmt.parse(a.getString("startTimeGMT").replace('T', ' ')) }.getOrNull()?.time ?: continue
            val ms = (maxOf(a.optDouble("elapsedDuration", 0.0).orZero(), a.optDouble("duration", 0.0).orZero()) * 1000).toLong()
            val over = (minOf(to, s + ms) - maxOf(from, s)).toDouble() / maxOf(1L, minOf(ms, to - from))
            if (over > most) { most = over; best = a.optLong("activityId"); kcal = a.optDouble("calories", 0.0).orZero() }
        }
        if (best == 0L) throw Problem("nada")
        return Found(best, kcal, fit(call("GET", "/download-service/files/activity/$best", "Bearer $token", "application/zip, application/x-zip-compressed, application/octet-stream")))
    }

    private fun Double.orZero() = if (isNaN()) 0.0 else this

    private fun fit(b: ByteArray): ByteArray {
        if (b.size > 12 && String(b, 8, 4, Charsets.ISO_8859_1) == ".FIT") return b
        ZipInputStream(ByteArrayInputStream(b)).use { z ->
            while (true) { val e = z.nextEntry ?: break; if (e.name.endsWith(".fit", true)) return z.upTo(MAX) }
        }
        throw Problem("archivo")
    }

    private fun InputStream.upTo(max: Int): ByteArray {
        val o = ByteArrayOutputStream(); val part = ByteArray(16384)
        while (true) { val n = read(part); if (n < 0) return o.toByteArray(); o.write(part, 0, n); if (o.size() > max) throw Problem("archivo") }
    }

    private fun call(method: String, path: String, auth: String, accept: String): ByteArray {
        val h = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            h.requestMethod = method; h.connectTimeout = 20000; h.readTimeout = 30000; h.instanceFollowRedirects = false // la clave no sale hacia otra dirección
            h.setRequestProperty("Authorization", auth); h.setRequestProperty("Accept", accept)
            h.setRequestProperty("User-Agent", "Senderalia/1.0 (+https://github.com/juanfm90/senderalia)")
            if (method == "POST") { h.doOutput = true; h.setFixedLengthStreamingMode(0); h.outputStream.close() }
            return when (h.responseCode) {
                200 -> h.inputStream.use { it.upTo(MAX) }
                204 -> ByteArray(0)
                400, 401, 403 -> throw Problem(if (method == "GET" && h.responseCode == 400) "red" else "clave")
                404 -> throw Problem(if (path.startsWith("/download")) "archivo" else "red")
                429 -> throw Problem("limite")
                else -> throw Problem("red")
            }
        } catch (e: Problem) { throw e } catch (e: IOException) { throw Problem("red") } finally { h.disconnect() }
    }
}
