package io.github.juanfm90.senderalia

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.view.ViewGroup.LayoutParams
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.location.LocationManagerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

/** Muestra Senderalia (la misma web, incluida en la app) y le presta la grabación nativa. */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var afterPermission: ((Boolean) -> Unit)? = null
    private var pickFile: ValueCallback<Array<Uri>>? = null
    private var toSave: ByteArray? = null

    private val askPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        afterPermission?.invoke(hasFine()); afterPermission = null
    }
    private val askPulse = registerForActivityResult(ActivityResultContracts.RequestPermission()) { js("pulseReady($it)") }
    private val openFile = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        pickFile?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(it.resultCode, it.data)); pickFile = null
    }
    private val createFile = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val uri = it.data?.data
        val bytes = toSave
        toSave = null
        if (uri == null || bytes == null) return@registerForActivityResult
        val ok = runCatching { contentResolver.openOutputStream(uri, "wt")!!.use { o -> o.write(bytes) } }.isSuccess
        Toast.makeText(this, if (ok) "Guardado" else "No se ha podido guardar", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val assets = WebViewAssetLoader.Builder().addPathHandler("/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        WebView.setWebContentsDebuggingEnabled(true)
        web = WebView(this).apply {
            setBackgroundColor(getColor(R.color.tinta))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setGeolocationEnabled(true)
            settings.allowFileAccess = false
            settings.textZoom = 100
            // Los servidores de mapas piden que cada app se identifique
            settings.userAgentString += " Senderalia/1.0 (+https://github.com/juanfm90/senderalia)"
            addJavascriptInterface(Bridge(), "SenderaliaNative")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) = assets.shouldInterceptRequest(r.url)
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                    if (r.url.host == HOST) return false
                    try { startActivity(Intent(Intent.ACTION_VIEW, r.url)) } catch (e: ActivityNotFoundException) { /* no hay navegador */ }
                    return true
                }
                override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean { recreate(); return true }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) =
                    withPermission { cb.invoke(origin, it, false) }
                override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                    pickFile?.onReceiveValue(null); pickFile = cb
                    openFile.launch(Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
                    return true
                }
            }
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(getColor(R.color.tinta))
            addView(web, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, w ->
            val i = w.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(i.left, i.top, i.right, i.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            // La web cierra lo que tenga abierto; si no hay nada, la app pasa a segundo plano
            override fun handleOnBackPressed() = web.evaluateJavascript("window.nativeBack ? nativeBack() : false") { if (it != "true") moveTaskToBack(true) }
        })
        web.loadUrl("https://$HOST/index.html")
    }

    override fun onStart() { super.onStart(); web.onResume(); RecorderService.hidePaused(this) }
    override fun onStop() { web.onPause(); super.onStop() }
    override fun onDestroy() { (web.parent as? FrameLayout)?.removeView(web); web.destroy(); super.onDestroy() }

    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    private fun hasFine() = has(ACCESS_FINE_LOCATION)

    private fun withPermission(then: (Boolean) -> Unit) {
        val ask = mutableListOf<String>()
        if (!hasFine()) ask += listOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33 && !has(POST_NOTIFICATIONS)) ask += POST_NOTIFICATIONS
        if (hasFine() && ask.isEmpty()) return then(true)
        val before = afterPermission // si ya se está preguntando, avisa a los dos
        afterPermission = { ok -> before?.invoke(ok); then(ok) }
        if (before == null) askPermission.launch(ask.toTypedArray())
    }

    private fun js(code: String) = web.evaluateJavascript(code, null)

    private class Export(val name: String, val mime: String)
    private var export: Export? = null
    private val part get() = File(cacheDir, "exportar")

    private fun toGallery() {
        val e = export!!
        val v = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, e.name); put(MediaStore.Video.Media.MIME_TYPE, e.mime) }
        if (Build.VERSION.SDK_INT >= 29) {
            v.put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Senderalia")
            v.put(MediaStore.Video.Media.IS_PENDING, 1)
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v)!!
            try {
                contentResolver.openOutputStream(uri)!!.use { o -> part.inputStream().use { it.copyTo(o) } }
                contentResolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            } catch (x: Exception) { contentResolver.delete(uri, null, null); throw x }
        } else { // sin permiso de almacenamiento, los Android antiguos solo dejan escribir en la carpeta propia de la app
            val to = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES)!!, e.name)
            part.copyTo(to, overwrite = true)
            MediaScannerConnection.scanFile(this, arrayOf(to.path), arrayOf(e.mime), null)
        }
    }

    /** Lo que la web puede pedir a la app */
    inner class Bridge {
        /** Empieza a grabar o sigue tras una pausa. Con reset borra los puntos de la grabación anterior. */
        @JavascriptInterface
        fun start(reset: Boolean) {
            if (reset) Track.clear(this@MainActivity)
            runOnUiThread {
                withPermission { ok ->
                    when {
                        !ok -> js("nativeError('permiso')")
                        !LocationManagerCompat.isLocationEnabled(getSystemService(LocationManager::class.java)) -> js("nativeError('apagada')")
                        else -> runCatching { RecorderService.start(this@MainActivity) }.onFailure { js("nativeError('servicio')") }
                    }
                }
            }
        }

        @JavascriptInterface fun stop() = RecorderService.stop(this@MainActivity)
        /** Cómo va la actividad, para la pantalla bloqueada y los avisos por voz cada tantos kilómetros (0: callada) */
        @JavascriptInterface
        fun base(ms: Double, meters: Double, name: String, wheels: Boolean, every: Int, max: Double) {
            Live.base(this@MainActivity, ms.toLong(), meters, name, wheels, every, max); RecorderService.sync()
        }
        @JavascriptInterface fun pausedAt() = Live.pausedAt(this@MainActivity).toDouble()
        @JavascriptInterface fun recording() = Track.isOn(this@MainActivity)
        @JavascriptInterface fun startedAt() = Track.start(this@MainActivity).toDouble()
        @JavascriptInterface fun read(from: Double) = Track.read(this@MainActivity, from.toLong())

        /** Guarda un archivo donde elija el usuario */
        @JavascriptInterface
        fun save(name: String, mime: String, base64: String) {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            runOnUiThread {
                toSave = bytes
                val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name)
                try { createFile.launch(i) } catch (e: ActivityNotFoundException) { toSave = null; Toast.makeText(this@MainActivity, "Este móvil no puede guardar archivos", Toast.LENGTH_LONG).show() }
            }
        }

        /** Vídeos: llegan a trozos, porque enteros no caben en una llamada, y acaban en la galería */
        @JavascriptInterface
        fun saveOpen(name: String, mime: String) { export = Export(name, mime); part.delete() }
        @JavascriptInterface
        fun savePart(base64: String) = runCatching { FileOutputStream(part, true).use { it.write(Base64.decode(base64, Base64.DEFAULT)) } }.isSuccess
        @JavascriptInterface
        fun saveClose() { thread { val ok = runCatching { toGallery() }.isSuccess; part.delete(); runOnUiThread { js("videoSaved($ok)") } } }

        /** Pone la pantalla en horizontal, aunque el giro automático esté apagado */
        @JavascriptInterface
        fun rotate(on: Boolean) = runOnUiThread {
            requestedOrientation = if (on) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        @JavascriptInterface
        fun unrestricted() = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

        /** Pantalla encendida mientras la app guía una sesión en interior */
        @JavascriptInterface
        fun keepScreen(on: Boolean) = runOnUiThread {
            val f = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (on) window.addFlags(f) else window.clearFlags(f)
        }

        /** Pulso del reloj, a través de Health Connect */
        @JavascriptInterface fun pulseState() = Pulse.state(this@MainActivity)
        @JavascriptInterface fun askPulse() = runOnUiThread { this@MainActivity.askPulse.launch(Pulse.PERMISSION) }
        @JavascriptInterface
        fun readPulse(id: Double, from: Double, to: Double) = runOnUiThread {
            val send = { rows: String? -> js("pulseData(${id.toLong()},$rows)") }
            if (Build.VERSION.SDK_INT < 34) send(null) else Pulse.read(this@MainActivity, from.toLong(), to.toLong(), send)
        }

        /** Ruta y pulso del reloj, a través de Garmin Connect. Cada llamada contesta a la web cuando termina. */
        @JavascriptInterface fun garminState() = if (Garmin.connected(this@MainActivity)) "ok" else "no"
        @JavascriptInterface
        fun garminConnect(key: String) = background({ Garmin.connect(this@MainActivity, key.trim()); "ok" }) { r, why -> "garminReady(${JSONObject.quote(r ?: why)})" }
        @JavascriptInterface fun garminForget() = Garmin.forget(this@MainActivity)
        @JavascriptInterface
        fun garminFetch(id: Double, from: Double, to: Double) = background({
            val a = Garmin.fetch(this@MainActivity, from.toLong(), to.toLong())
            JSONObject().put("state", "ok").put("act", a.act).put("kcal", a.kcal).put("fit", Base64.encodeToString(a.fit, Base64.NO_WRAP)).toString()
        }) { r, why -> "garminData(${id.toLong()},${r ?: JSONObject().put("state", why)})" }

        private fun background(work: () -> String, answer: (String?, String) -> String) {
            thread {
                val r = runCatching(work); val why = (r.exceptionOrNull() as? Garmin.Problem)?.why ?: "red"
                val code = answer(r.getOrNull(), why)
                runOnUiThread { if (!isDestroyed) js(code) }
            }
        }

        /** Permisos de Senderalia en Health Connect */
        @JavascriptInterface
        fun pulseSettings() = runOnUiThread {
            val i = Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            try { startActivity(i) } catch (e: Exception) { runCatching { startActivity(Intent("android.health.connect.action.HEALTH_HOME_SETTINGS")) } }
        }

        /** Ajustes de la app, donde se quita la restricción de batería */
        @JavascriptInterface
        fun batterySettings() = runOnUiThread {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    companion object { private const val HOST = "appassets.androidplatform.net" }
}
