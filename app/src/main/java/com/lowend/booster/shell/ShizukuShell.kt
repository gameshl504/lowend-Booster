package com.lowend.booster.shell

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

data class ShellResult(val code: Int, val out: String, val err: String) {
    val ok get() = code == 0
    val message get() = err.ifBlank { out }.ifBlank { "código $code" }
}

/** Ejecuta comandos con permisos de shell (ADB) a través de Shizuku. */
object ShizukuShell {

    const val REQUEST_CODE = 1001

    enum class State { NOT_RUNNING, NO_PERMISSION, READY }

    fun state(): State = try {
        when {
            !Shizuku.pingBinder() -> State.NOT_RUNNING
            Shizuku.isPreV11() -> State.NOT_RUNNING
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> State.NO_PERMISSION
            else -> State.READY
        }
    } catch (_: Throwable) {
        State.NOT_RUNNING
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Throwable) {
        }
    }

    // Shizuku.newProcess es privado desde la v13: se llama por reflexión.
    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    suspend fun exec(cmd: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val p = newProcess.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            var err = ""
            val errReader = thread { err = p.errorStream.bufferedReader().readText() }
            val out = p.inputStream.bufferedReader().readText()
            errReader.join()
            ShellResult(p.waitFor(), out.trim(), err.trim())
        } catch (e: Throwable) {
            ShellResult(-1, "", e.cause?.message ?: e.message ?: e.toString())
        }
    }
}
