package com.lowend.booster.core

data class Tip(val text: String, val important: Boolean)

/** Consejos según el estado real del teléfono (todo se calcula con datos medidos). */
object Advice {
    fun from(s: Snapshot): List<Tip> {
        val tips = mutableListOf<Tip>()

        if (s.thermalStatus >= 2) {
            tips += Tip(
                "El sistema está limitando la velocidad por calor (${SystemInfo.thermalName(s.thermalStatus)}). " +
                    "Es la causa más común de caídas de fps: déjalo enfriar, quita la funda y no juegues cargando.",
                true
            )
        } else if (s.tempC >= 40f) {
            tips += Tip("La batería está a %.0f °C. Si sigue subiendo, el teléfono bajará la velocidad.".format(s.tempC), true)
        }

        if (s.charging && s.tempC >= 35f) {
            tips += Tip("Cargar mientras juegas calienta más el teléfono. Si puedes, juega sin cargador.", false)
        }

        if (s.powerSave) {
            tips += Tip("El ahorro de batería está activado y limita el rendimiento. Desactívalo para jugar.", true)
        }

        if (s.ramTotalMb > 0 && s.ramUsedMb * 100 / s.ramTotalMb >= 85) {
            tips += Tip("Casi no queda RAM libre (${s.ramFreeMb} MB). Usa «Liberar RAM» antes de abrir el juego.", true)
        }

        if (s.storageTotalGb > 0f && s.storageFreeGb < 8f) {
            tips += Tip(
                "Queda poco almacenamiento (%.1f GB). Con poco espacio los juegos dan más tirones: libera al menos 8–10 GB."
                    .format(s.storageFreeGb),
                true
            )
        }

        if (tips.isEmpty()) {
            tips += Tip("Todo se ve bien ahora mismo. Libera RAM antes de jugar y vigila la temperatura durante la partida.", false)
        }
        return tips
    }
}
