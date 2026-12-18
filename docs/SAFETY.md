# Seguridad y cómo deshacer todo

Cada ajuste de LowEnd Booster es reversible. La app guarda el valor original antes de cambiarlo.

## Deshacer desde la app

- Pulsa el perfil **Normal**: revierte animaciones y resolución.
- En *Congelar bloatware* pulsa **Reactivar** en cada app congelada.
- En *Un juego en concreto* pulsa **Restaurar** para quitar el modo rendimiento.

## Si algo sale mal: comandos de rescate

Se ejecutan con ADB (PC) o desde la app de Shizuku/terminal con permisos de shell.

```bash
# Pantalla rara o interfaz demasiado grande
adb shell wm size reset

# Animaciones
adb shell settings put global window_animation_scale 1.0
adb shell settings put global transition_animation_scale 1.0
adb shell settings put global animator_duration_scale 1.0

# Reactivar una app congelada
adb shell pm enable --user 0 nombre.del.paquete

# Quitar el modo rendimiento de un juego
adb shell cmd game reset nombre.del.paquete
```

> La resolución (`wm size`) **sobrevive a los reinicios**. Si la interfaz queda inutilizable, usa el comando de rescate desde un PC.

## Qué nunca hace la app

- No modifica archivos de otras apps ni de juegos.
- No usa root ni exploits.
- No ofrece congelar el launcher, Ajustes, Teléfono, SystemUI, Google Play Services, teclados, ni a sí misma ni a Shizuku.
- No toca nada relacionado con el anticheat de los juegos.

## Aviso

Congelar apps del sistema que no conoces puede causar fallos. Usa la lista con criterio y congela de una en una. Software provisto "tal cual", sin garantías (ver [LICENSE](../LICENSE)).
