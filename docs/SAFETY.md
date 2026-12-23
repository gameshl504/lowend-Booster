# Seguridad y cómo deshacer todo

Cada ajuste de LowEnd Booster es reversible. La app guarda el valor original antes de cambiarlo.

## Deshacer desde la app

- Pulsa el perfil **Normal**: revierte animaciones y resolución.
- En *Congelar bloatware* pulsa **Reactivar** en cada app congelada.
- En *Un juego en concreto* pulsa **Restaurar** para quitar el modo rendimiento.

## Salvaguardas incluidas

- **Resolución con confirmación:** al bajarla aparece "¿Se ve bien la pantalla?" con cuenta atrás de 15 s. Si no pulsas *Mantener*, vuelve sola. Además, se programa un `wm size reset` **dentro del shell de Shizuku** a los 20 s, así que funciona aunque Android cierre la app por falta de RAM.
- **Restaurar todo:** un botón que revierte resolución, animaciones, desenfoques, apps congeladas, restricciones de fondo y modos de juego.
- **Restringir antes que congelar:** restringir el fondo no desactiva la app, por eso es la opción recomendada.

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

# Desenfoques
adb shell settings delete global disable_window_blurs

# Permitir de nuevo el fondo de una app restringida
adb shell cmd appops set nombre.del.paquete RUN_IN_BACKGROUND default

# Quitar el modo rendimiento de un juego
adb shell cmd game reset nombre.del.paquete
```

> La resolución (`wm size`) **sobrevive a los reinicios**. Si la interfaz queda inutilizable, usa el comando de rescate desde un PC.

## Limpiar caché: cuándo sí y cuándo no

Borra la caché de **todas** las apps, incluidos los shaders ya compilados de los juegos. La primera partida después de limpiarla puede dar más tirones. Por eso **no** forma parte del perfil *Jugar*: úsalo de vez en cuando para recuperar almacenamiento, nunca justo antes de jugar.

## Qué nunca hace la app

- No modifica archivos de otras apps ni de juegos.
- No usa root ni exploits.
- No ofrece congelar el launcher, Ajustes, Teléfono, SystemUI, Google Play Services, teclados, ni a sí misma ni a Shizuku.
- No toca nada relacionado con el anticheat de los juegos.

## Aviso

Congelar apps del sistema que no conoces puede causar fallos. Usa la lista con criterio y congela de una en una. Software provisto "tal cual", sin garantías (ver [LICENSE](../LICENSE)).
