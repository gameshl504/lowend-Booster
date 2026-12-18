# Contribuir a LowEnd Booster

¡Gracias por querer ayudar! 🙌

## Reglas de oro

1. **Todo ajuste debe ser reversible** o ser `oneShot` y seguro.
2. **Nada de root ni exploits.** Solo lo que Shizuku permite.
3. **Detecta antes de usar:** si un comando no existe en todos los Android, decide en `supported(caps)`.
4. **No tocar juegos ni anticheat.** Solo ajustes del sistema.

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
