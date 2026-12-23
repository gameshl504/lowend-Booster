# Contribuir a LowEnd Booster

¡Gracias por querer ayudar! 🙌

## Reglas de oro

1. **Nada que necesite ADB, root, Shizuku ni depuración.** Solo APIs públicas y permisos normales de Android.
2. **Nada de exploits.** Y todo cambio debe poder deshacerse o ser una acción de un solo uso y segura.
3. **Comprueba el nivel de Android** (`Build.VERSION.SDK_INT`) antes de usar una API reciente y muestra «No disponible» en vez de inventar datos.
4. **No tocar juegos ni anticheat.** La app nunca lee ni modifica archivos de otras apps.

## Cómo proponer un cambio

1. Haz un fork y crea una rama: `git checkout -b feat/mi-ajuste`.
2. Compila: `./gradlew assembleDebug`.
3. Prueba en un teléfono real y anota modelo + versión de Android en el PR.
4. Abre el Pull Request explicando qué mide y qué mejora.

## Estilo

- Kotlin oficial (`kotlin.code.style=official`).
- Commits cortos en imperativo: `feat: añadir densidad`, `fix: restaurar animaciones`.

## Reportar resultados

Aunque no programes, ayudas mucho abriendo un issue con: modelo, Android, juego y fps antes/después.
