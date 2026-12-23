package com.lowend.booster.core

import com.lowend.booster.shell.ShellResult
import com.lowend.booster.shell.ShizukuShell
import java.util.TreeSet

data class PerfResult(
    val frames: Int,
    val avgFps: Float,
    val low1Fps: Float,
    val stutters: Int,
    val bigStutters: Int
) {
    fun summary(): String =
        "FPS %.1f · 1%% peor %.1f · tirones >50 ms: %d (>100 ms: %d) · %d fotogramas"
            .format(avgFps, low1Fps, stutters, bigStutters, frames)
}

/**
 * Mide los fps de un juego leyendo `dumpsys SurfaceFlinger --latency`.
 *
 * La grabación la hace un script **dentro del shell de Shizuku**, no la app, así que
 * sigue funcionando aunque Android congele o cierre LowEnd Booster mientras juegas.
 * Después se lee el archivo y se calcula: fps promedio, fps del 1 % peor y tirones.
 */
object PerfMeter {
    private const val FILE = "/data/local/tmp/lowend_perf.txt"
    private const val SCRIPT = "/data/local/tmp/lowend_perf.sh"
    private val PKG = Regex("^[A-Za-z0-9._]+$")

    // § se reemplaza por $ (evita escapar cada $ dentro del string de Kotlin).
    private val BODY = """
P="§1"; D="§2"; F=$FILE
: > "§F"
end=§(( §(date +%s) + §D ))
while [ §(date +%s) -lt §end ]; do
  L=§(dumpsys SurfaceFlinger --list | grep -F "§P" | grep -v Background | grep SurfaceView | head -n 1)
  [ -z "§L" ] && L=§(dumpsys SurfaceFlinger --list | grep -F "§P" | grep -v Background | head -n 1)
  if [ -n "§L" ]; then
    echo "#T" >> "§F"
    dumpsys SurfaceFlinger --latency "§L" >> "§F"
  fi
  sleep 1
done
echo "#END" >> "§F"
""".trim().replace('§', '$')

    suspend fun start(pkg: String, seconds: Int): ShellResult {
        if (!PKG.matches(pkg)) return ShellResult(-1, "", "Nombre de paquete inválido: $pkg")
        val cmd = "cat > $SCRIPT <<'EOS'\n$BODY\nEOS\n" +
            "nohup sh $SCRIPT $pkg $seconds >/dev/null 2>&1 </dev/null &"
        return ShizukuShell.exec(cmd)
    }

    /** ¿Terminó de grabar? (el script escribe #END al acabar). */
    suspend fun finished(): Boolean =
        ShizukuShell.exec("tail -n 1 $FILE").out.trim() == "#END"

    suspend fun result(): PerfResult? {
        val txt = ShizukuShell.exec("cat $FILE").out
        if (txt.isBlank()) return null

        // Cada bloque trae una lista de fotogramas; se juntan sin repetir.
        val stamps = TreeSet<Long>()
        for (line in txt.lines()) {
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            val p = l.split(Regex("\\s+"))
            if (p.size >= 3) {
                val t = p[1].toLongOrNull() ?: continue
                if (t > 0 && t != Long.MAX_VALUE) stamps.add(t)
            }
        }
        if (stamps.size < 10) return null

        // Tiempo entre fotogramas en ms; se descartan pausas largas (>1 s).
        val diffs = stamps.zipWithNext { a, b -> (b - a) / 1_000_000.0 }.filter { it in 1.0..1000.0 }
        if (diffs.size < 5) return null

        val sorted = diffs.sorted()
        val p99 = sorted[((sorted.size - 1) * 0.99).toInt()]
        return PerfResult(
            frames = stamps.size,
            avgFps = (1000.0 / diffs.average()).toFloat(),
            low1Fps = (1000.0 / p99).toFloat(),
            stutters = diffs.count { it > 50.0 },
            bigStutters = diffs.count { it > 100.0 }
        )
    }
}
