# Auditoría del prototipo (v0.3.0)

Estado honesto de lo que es real, lo que no se ha probado y lo que es solo un marcador.

## Qué se verificó y qué no

| Verificación | Resultado |
|---|---|
| Estructura Gradle (`settings`, `build`, `app/build`) alineada | ✅ Revisado a mano |
| `AndroidManifest.xml` ↔ recursos (`@mipmap/ic_launcher`, `@style/Theme.LowEndBooster`, `@string/app_name`) | ✅ Todos existen; los XML son válidos |
| `proguard-rules.pro` referenciado y presente | ✅ (no se usa: `isMinifyEnabled = false`) |
| Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) | ✅ Añadido (Gradle 8.9). **Faltaba en el primer ZIP** |
| Raíz del ZIP | ✅ Corregido: antes estaba anidada bajo `LowEnd-Booster/` |
| **Compilación del APK** | ⚠️ **No ejecutada.** El entorno donde se creó no tiene Android SDK ni acceso a `dl.google.com`. La primera compilación real será la de GitHub Actions |
| **Ejecución en un teléfono** | ⚠️ **No probada.** Ningún comando se ha corrido sobre un dispositivo real |

## Código: real vs. marcador

No hay *stubs* ni simulaciones: todo lo que la UI dispara ejecuta un comando real a través de Shizuku. Lo que **no** significa que esté probado.

| Función | Comando real | Probado en dispositivo |
|---|---|---|
| `ShizukuShell.exec` | `Shizuku.newProcess` (reflexión) + `sh -c` | ❌ |
| `ShizukuShell.state` / `requestPermission` | API de Shizuku | ❌ |
| `Capabilities.detect` | `cmd -l`, `wm size` | ❌ |
| `AnimationsTweak` | `settings get/put/delete global …` | ❌ |
| `ResolutionTweak` | `wm size WxH` / `wm size reset` | ❌ |
| `KillBackgroundTweak` | `am kill-all` | ❌ |
| `CompileAllTweak` | `cmd package compile -m speed-profile -a` | ❌ |
| `PerApp.freeze/unfreeze` | `pm disable-user --user 0` / `pm enable --user 0` | ❌ |
| `PerApp.gamePerformanceMode/gameReset` | `cmd game mode performance` / `cmd game reset` | ❌ |
| `PerApp.compile` | `cmd package compile -m speed-profile -f` | ❌ |
| `DisableBlurTweak` | `settings put/delete global disable_window_blurs` | ❌ |
| `TrimCachesTweak` | `pm trim-caches` | ❌ |
| `PerApp.restrictBackground/allowBackground` | `cmd appops set … RUN_IN_BACKGROUND` | ❌ |
| `ResolutionGuard` | `sh` en segundo plano con `sleep` + `wm size reset` | ❌ |
| `BoosterViewModel.restoreAll` | Revierte todo lo anterior | ❌ |
| `PerfMeter` | script `sh` en segundo plano: `dumpsys SurfaceFlinger --list` / `--latency` | ❌ |
| `PerApp.launch` | `monkey -p <paquete> -c android.intent.category.LAUNCHER 1` | ❌ |
| `BoosterViewModel.sampleMonitor` | `ActivityManager.MemoryInfo`, intent de batería | ❌ |

### Marcadores y cosas que **no** existen todavía

- Enlace a *Releases*: no hay ninguna release publicada aún.
- Sin capturas de pantalla.
- Icono: un rayo vectorial simple, sin diseño final.
- **Medidor de fps: no existe** (está en la hoja de ruta).
- La temperatura mostrada es la **de la batería**, no la del procesador.
- La interfaz está solo en español.

## Puntos que podrían romper la compilación

| Zona | Riesgo | Mitigación |
|---|---|---|
| Versiones AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9 | Combinación estándar y compatible, pero no se ha ejecutado | Si falla, el log de Actions dirá la línea exacta |
| `LinearProgressIndicator(progress = { })` | Requiere Material 3 ≥ 1.2 (el BOM 2024.10.01 trae 1.3) | Versión fijada en el BOM |
| `Shizuku.newProcess` | Es **privado** desde Shizuku 13; se llama por reflexión. No rompe la compilación, pero podría romper en ejecución si cambia la API | Fijado en `13.1.5` |
| `Shizuku.isPreV11`, `add/removeBinder*Listener` | Existen en `api:13.1.5` | Fijado |
| `kotlinOptions {}` | Marcado como obsoleto en versiones nuevas de Kotlin, solo da *warning* | — |
| `queryIntentActivities(intent, 0)` | *Deprecated* en API 33, solo *warning* | — |

## Riesgos en tiempo de ejecución (gama baja)

Ver la tabla de riesgos en el README del repositorio y en [SAFETY.md](SAFETY.md).
