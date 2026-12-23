package com.lowend.booster.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val sha256Url: String?,
    val sizeBytes: Long
)

sealed interface CheckResult {
    data class Available(val info: UpdateInfo) : CheckResult
    object UpToDate : CheckResult
    data class Failed(val reason: String) : CheckResult
}

/** Mensajes que llegan desde el instalador del sistema (ver [InstallReceiver]). */
object UpdateBus {
    val message = MutableStateFlow<String?>(null)
}

/**
 * Actualizaciones desde las *Releases* de GitHub, sin salir de la app.
 *
 * Seguridad: solo se descargan archivos de este mismo repositorio, se comprueba su huella
 * SHA-256 y, sobre todo, **Android solo instala la actualización si está firmada con la
 * misma llave** que la app ya instalada.
 */
object Updater {
    private const val OWNER = "gameshl504"
    private const val REPO = "lowend-Booster"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    private const val DL_PREFIX = "https://github.com/$OWNER/$REPO/releases/download/"

    fun installedVersion(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "LowEnd-Booster")
        }

    suspend fun check(ctx: Context): CheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = open(API)
            try {
                when (conn.responseCode) {
                    200 -> Unit
                    404 -> return@withContext CheckResult.Failed("Todavía no hay versiones publicadas.")
                    else -> return@withContext CheckResult.Failed("GitHub respondió ${conn.responseCode}.")
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val version = json.getString("tag_name").removePrefix("v")

                if (!isNewer(version, installedVersion(ctx))) return@withContext CheckResult.UpToDate

                var apk: JSONObject? = null
                var shaUrl: String? = null
                val assets = json.getJSONArray("assets")
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.getString("name")
                    val url = a.getString("browser_download_url")
                    if (!url.startsWith(DL_PREFIX, ignoreCase = true)) continue
                    if (name.endsWith(".apk")) apk = a
                    else if (name.endsWith(".apk.sha256")) shaUrl = url
                }
                val found = apk ?: return@withContext CheckResult.Failed("La versión $version no incluye un APK.")

                CheckResult.Available(
                    UpdateInfo(
                        version = version,
                        notes = json.optString("body", "").trim(),
                        apkUrl = found.getString("browser_download_url"),
                        sha256Url = shaUrl,
                        sizeBytes = found.optLong("size", 0L)
                    )
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            CheckResult.Failed("No se pudo comprobar (¿hay internet?): ${e.message}")
        }
    }

    internal fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.split('.').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /** Descarga el APK a la caché de la app y verifica su SHA-256. */
    suspend fun download(ctx: Context, info: UpdateInfo, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            require(info.apkUrl.startsWith(DL_PREFIX, ignoreCase = true)) { "Dirección de descarga no permitida." }

            val dir = File(ctx.cacheDir, "update").apply {
                mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            val out = File(dir, "update.apk")

            val conn = open(info.apkUrl)
            try {
                require(conn.responseCode == 200) { "La descarga falló (${conn.responseCode})." }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
                val md = MessageDigest.getInstance("SHA-256")

                conn.inputStream.use { input ->
                    out.outputStream().use { o ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var last = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            o.write(buf, 0, n)
                            md.update(buf, 0, n)
                            done += n
                            if (total > 0) {
                                val p = (done * 100 / total).toInt().coerceIn(0, 100)
                                if (p != last) {
                                    last = p
                                    onProgress(p)
                                }
                            }
                        }
                    }
                }

                val got = md.digest().joinToString("") { "%02x".format(it) }
                info.sha256Url?.let { u ->
                    val c = open(u)
                    try {
                        val text = c.inputStream.bufferedReader().use { it.readText() }
                        val expected = text.trim().split(Regex("\\s+")).first().lowercase()
                        require(expected == got) { "El archivo descargado no coincide con su huella SHA-256." }
                    } finally {
                        c.disconnect()
                    }
                }
                out
            } finally {
                conn.disconnect()
            }
        }

    /** Entrega el APK al instalador del sistema. Android pide confirmar (o instala sin preguntar si puede). */
    fun install(ctx: Context, apk: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("update.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(ctx, InstallReceiver::class.java).setAction(InstallReceiver.ACTION)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(ctx, id, intent, flags)
            session.commit(pending.intentSender)
        }
    }
}
