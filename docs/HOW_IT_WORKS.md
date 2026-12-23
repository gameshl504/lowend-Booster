# Cómo funciona

Esta versión usa **solo APIs públicas de Android y permisos normales**. No hay procesos con privilegios, ni ADB, ni Shizuku.

```
 UI (Compose) ──► BoosterViewModel ──► core/   SystemInfo · Advice · Booster · Shortcuts
                        │
                        └──────────► update/ Updater · InstallReceiver
```

| Archivo | Responsabilidad |
|---|---|
| `core/SystemInfo.kt` | Lee RAM (`ActivityManager`), almacenamiento (`StatFs`), batería/temperatura, **estado térmico** (`PowerManager.currentThermalStatus`, API 29+) y margen térmico (`getThermalHeadroom`, API 30+) |
| `core/Advice.kt` | Convierte esas lecturas en consejos concretos |
| `core/Booster.kt` | Liberar RAM, abrir el juego, No molestar |
| `core/Booster.kt` → `Shortcuts` | Intents a pantallas del sistema |
| `update/Updater.kt` | Consulta GitHub, descarga, verifica y entrega el APK a `PackageInstaller` |
| `update/InstallReceiver.kt` | Recibe el resultado del instalador |
| `ui/*` | Pantalla única y estado |

## Qué hace cada acción

| Acción | API usada | Notas |
|---|---|---|
| Liberar RAM | `ActivityManager.killBackgroundProcesses(pkg)` | Permiso normal `KILL_BACKGROUND_PROCESSES`. Solo afecta a procesos **ya en segundo plano**; se omiten apps del sistema, el launcher, el teclado y la propia app. Android puede reiniciar algunos procesos después |
| Abrir juego | `getLaunchIntentForPackage` | — |
| No molestar | `NotificationManager.setInterruptionFilter(ALARMS)` | Requiere que el usuario conceda «Acceso a No molestar» en Ajustes. Se guarda y se restaura el modo anterior |
| Limpiar caché | `StorageManager.ACTION_CLEAR_APP_CACHE` | Abre la ventana del sistema; la app no borra nada por su cuenta |
| Actualizar | `PackageInstaller` + `REQUEST_INSTALL_PACKAGES` | Ver [UPDATES.md](UPDATES.md) |

## Qué no se puede hacer (y por qué)

Estas cosas existían en la versión con Shizuku y **se quitaron** porque Android las reserva a procesos con permisos de shell/ADB:

- Cambiar la resolución (`wm size`) y las escalas de animación (`settings put global …`).
- Congelar o restringir el fondo de **otras** apps (`pm disable-user`, `appops`).
- Modo rendimiento de Game Manager para otra app.
- Medir los fps de otro juego (`dumpsys SurfaceFlinger`).

Las animaciones sí se pueden cambiar a mano desde *Opciones de desarrollador* (basta con tenerlas activas; no hace falta la depuración): la app incluye el atajo.

## Compatibilidad

- **Android 8.0+** (API 26).
- El estado térmico requiere Android 10+; el margen térmico, Android 11+ y que el fabricante lo informe. Si no hay dato, la app muestra «No disponible» y no inventa nada.
