package com.lowend.booster.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

/** Recibe el resultado del instalador del sistema. */
class InstallReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // El sistema necesita que el usuario confirme: se abre su ventana.
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(confirm)
                    } catch (_: Exception) {
                        UpdateBus.message.value = "Abre LowEnd Booster y vuelve a pulsar Instalar para confirmar."
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS ->
                UpdateBus.message.value = "✔ Actualización instalada."
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                UpdateBus.message.value = "Cancelaste la instalación."
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                UpdateBus.message.value =
                    "✘ Android rechazó la actualización: la firma no coincide con la versión instalada. " +
                        "Desinstala LowEnd Booster una vez e instala la última versión desde GitHub; después se actualizará sola."
            else ->
                UpdateBus.message.value =
                    "✘ No se pudo instalar: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "error desconocido"}"
        }
    }

    companion object {
        const val ACTION = "com.lowend.booster.INSTALL_RESULT"
    }
}
