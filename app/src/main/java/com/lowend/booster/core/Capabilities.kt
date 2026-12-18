package com.lowend.booster.core

import android.os.Build
import com.lowend.booster.shell.ShizukuShell

/**
 * Lo que este teléfono realmente soporta. La app prueba cada cosa en lugar de
 * suponerla, así en un equipo básico sin Game Manager simplemente se oculta.
 */
data class Capabilities(
    val sdk: Int,
    val gameManager: Boolean,
    val windowSize: Boolean,
    val packageCompile: Boolean,
    val physicalWidth: Int?,
    val physicalHeight: Int?
) {
    companion object {
        private val SIZE = Regex("""Physical size:\s*(\d+)x(\d+)""")

        suspend fun detect(): Capabilities {
            val sdk = Build.VERSION.SDK_INT
            val services = ShizukuShell.exec("cmd -l").out.lines().map { it.trim() }.toSet()
            val size = ShizukuShell.exec("wm size")
            val match = SIZE.find(size.out)
            return Capabilities(
                sdk = sdk,
                gameManager = sdk >= 31 && "game" in services,
                windowSize = size.ok && match != null,
                packageCompile = sdk >= 24 && "package" in services,
                physicalWidth = match?.groupValues?.get(1)?.toIntOrNull(),
                physicalHeight = match?.groupValues?.get(2)?.toIntOrNull()
            )
        }
    }
}
