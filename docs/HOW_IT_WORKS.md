# Cómo funciona

```
 UI (Compose)  ──►  BoosterViewModel  ──►  Tweaks / PerApp  ──►  ShizukuShell  ──►  sh (permisos ADB)
                          │                      ▲
                          └─►  Capabilities ─────┘   (qué soporta este teléfono)
```

## Capas

| Paquete | Archivo | Responsabilidad |
|---|---|---|
| `shell` | `ShizukuShell.kt` | Estado de Shizuku y ejecución de comandos (`Shizuku.newProcess` por reflexión) |
| `core` | `Capabilities.kt` | Detecta Android, Game Manager, `wm size`, `cmd package` |
| `core` | `Tweaks.kt` | Ajustes globales: animaciones, resolución, liberar RAM, compilar |
| `core` | `PerfMeter.kt` | Graba fotogramas desde el shell y calcula fps, 1 % peor y tirones |
| `core` | `ResolutionGuard.kt` | Reversión programada de la resolución |
| `core` | `PerApp.kt` | Acciones por app: congelar, modo rendimiento, compilar |
| `core` | `Store.kt` | Valores originales y qué está activo (SharedPreferences) |
| `ui` | `BoosterViewModel.kt` | Estado, tareas en segundo plano, monitor de RAM/temperatura |
| `ui` | `MainScreen.kt` | Pantalla única en Compose |

## Detección de capacidades

Al abrir la app (con Shizuku listo) se ejecutan:

- `cmd -l` → ¿existe el servicio `game`? (Game Manager, Android 12+) y `package`.
- `wm size` → resolución física y si se puede cambiar.

Con eso cada ajuste decide con `supported(caps)` si se muestra. **En un teléfono sin Game Manager, esa opción no aparece y el resto funciona igual.**

## Comandos que se usan

| Ajuste | Comando |
|---|---|
| Animaciones | `settings put global window_animation_scale 0.0` (y las otras dos) |
| Resolución | `wm size 540x1200` / `wm size reset` (con `ResolutionGuard`: reversión programada en el shell) |
| Quitar desenfoques | `settings put global disable_window_blurs 1` |
| Limpiar caché | `pm trim-caches <tamaño>` |
| Restringir fondo | `cmd appops set <paquete> RUN_IN_BACKGROUND ignore` / `default` |
| Liberar RAM | `am kill-all` |
| Abrir juego | `monkey -p <paquete> -c android.intent.category.LAUNCHER 1` |
| Medidor de fps | script en el shell: `dumpsys SurfaceFlinger --list` + `--latency "<capa>"` cada segundo, guardado en `/data/local/tmp/lowend_perf.txt` |
| Recompilar todo | `cmd package compile -m speed-profile -a` |
| Recompilar un juego | `cmd package compile -m speed-profile -f <paquete>` |
| Modo rendimiento | `cmd game mode performance <paquete>` / `cmd game reset <paquete>` |
| Congelar | `pm disable-user --user 0 <paquete>` / `pm enable --user 0 <paquete>` |

## Añadir un ajuste nuevo

1. Crea un `object` que extienda `Tweak` en `core/Tweaks.kt`.
2. Implementa `supported`, `apply` y (si es reversible) `revert`; guarda el valor original en `Store`.
3. Añádelo a la lista `Tweaks.all`. La interfaz lo muestra sola.
