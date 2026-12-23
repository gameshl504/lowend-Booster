<div align="center">

# ⚡ LowEnd Booster

**Ayuda a que los móviles Android de gama baja rindan mejor en juegos — sin root, sin ADB, sin depuración y con actualizaciones dentro de la app.**

*Helps low-end Android phones run games better — no root, no ADB, no debugging, with in-app updates.*

[![Build](https://img.shields.io/github/actions/workflow/status/gameshl504/lowend-Booster/build.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=build)](../../actions)
[![Release](https://img.shields.io/github/v/release/gameshl504/lowend-Booster?style=for-the-badge&color=00E676)](../../releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-compatibilidad)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-00E676?style=for-the-badge)](LICENSE)

</div>

---

## 🧭 Qué es (y qué no es)

Una app pensada para teléfonos con **2–4 GB de RAM**. Muchos juegos detectan la *depuración inalámbrica* y se bloquean, así que esta versión **no usa Shizuku ni ADB**: solo permisos normales de Android.

La consecuencia, dicha sin rodeos: **hace menos** que una app con permisos de ADB. No cambia la resolución, no quita animaciones por sí sola, no congela apps y no mide fps de otros juegos. Lo que sí hace, lo hace de verdad y con datos medidos.

### ✅ Lo que hace

| Función | Cómo funciona | Permiso |
|---|---|---|
| 🧹 **Liberar RAM** | Pide a Android cerrar los procesos en segundo plano de tus apps (nunca la que usas ni música/llamadas). Te muestra la RAM libre antes y después | Normal, automático |
| ▶️ **Liberar RAM y abrir juego** | Lo anterior + abre el juego elegido | — |
| 📊 **Monitor real** | RAM, almacenamiento libre, temperatura, **estado térmico del sistema** y cercanía al límite de calor | — |
| 💡 **Consejos según tu teléfono** | Detecta calor excesivo, ahorro de batería activo, poca RAM o poco almacenamiento | — |
| 🔕 **No molestar para jugar** | Solo permite alarmas; devuelve tu modo anterior al apagarlo | Acceso a «No molestar» (lo concedes tú) |
| 🗑️ **Limpiar caché** | Abre la ventana oficial del sistema | — |
| 🔗 **Atajos guiados** | Te llevan a Opciones de desarrollador (animaciones), optimización de batería, ajustes de la app del juego y almacenamiento | — |
| ⬆️ **Actualización dentro de la app** | Busca versiones nuevas en GitHub, las descarga, verifica y las instala | Instalar apps desconocidas (para esta app) |

### ❌ Lo que NO hace (necesitaría ADB o root)

Cambiar la resolución del sistema · poner animaciones a 0 automáticamente · congelar o restringir apps de otras · medir los fps de otro juego · Modo rendimiento de Game Manager · comprimir texturas.

### 🎯 Expectativas realistas

- En equipos como un Moto G Stylus 5G o un Galaxy A05 el límite suele ser el **calor y el procesador**, no la RAM.
- Lo que más ayuda: **liberar RAM antes de jugar, no cargar el teléfono mientras juegas, quitar la funda, tener 8–10 GB libres y no tener el ahorro de batería activo.** La app te avisa de todo eso en vivo.
- No esperes duplicar los fps. Es un ayudante, no magia.

---

## 🚀 Instalación

1. En el teléfono abre **[Releases](../../releases/latest)** y descarga `LowEnd-Booster-x.y.z.apk`.
2. Ábrelo. Android pedirá permitir instalar desde el navegador: acéptalo solo para esta instalación.
3. Listo. **Desde ahora se actualiza sola**: abre la app → *Actualizaciones* → *Buscar actualización* (también avisa al abrir).

> Si instalaste antes una versión de prueba (`app-debug`), **desinstálala una vez**: usa otra firma y Android no deja actualizarla encima.

Cómo funciona el sistema de actualizaciones y su seguridad: [docs/UPDATES.md](docs/UPDATES.md).

## 🛠️ Compilar desde el código

```bash
git clone https://github.com/gameshl504/lowend-Booster.git
cd lowend-Booster
./gradlew assembleDebug
# APK → app/build/outputs/apk/debug/app-debug.apk
```

Requisitos: JDK 17 y Android SDK 35 (o abre la carpeta en **Android Studio**). GitHub Actions también compila cada *push* y deja el APK en *Artifacts*.

## 🗂️ Estructura

```
lowend-Booster/
├── app/src/main/java/com/lowend/booster/
│   ├── core/     → monitor, consejos, liberar RAM, No molestar, atajos
│   ├── update/   → buscar, descargar, verificar e instalar actualizaciones
│   └── ui/       → pantalla Compose y ViewModel
├── docs/         → cómo funciona, seguridad, actualizaciones, auditoría
└── .github/      → CI (debug) y release (APK firmado)
```

## ⚠️ Estado del proyecto

Prototipo **v0.4**: compila en GitHub Actions, pero **todavía no se ha probado en un teléfono físico**. El detalle de qué es real y qué falta está en [docs/AUDIT.md](docs/AUDIT.md).

## 🗺️ Hoja de ruta

- [ ] Registro de sesión de juego (temperatura y estado térmico minuto a minuto) para ver *cuándo* se limita el teléfono
- [ ] Atajo a «Modo juego» de cada fabricante
- [ ] Interfaz en inglés
- [ ] Modo avanzado opcional (activación única) para quien sí pueda usar ADB

## 🤝 Contribuir · 📄 Licencia

Lee [CONTRIBUTING.md](CONTRIBUTING.md). Licencia [MIT](LICENSE).

---

### 🇬🇧 English summary

LowEnd Booster helps low-end Android phones during gaming **without root, ADB or debugging** (many games block wireless debugging). It frees background RAM, shows real memory / storage / temperature / **thermal-throttling status**, gives live advice, toggles Do-Not-Disturb, links to the right system screens, and **updates itself from GitHub Releases** (SHA-256 checked, installed through Android's PackageInstaller; Android itself enforces the matching signature). It cannot change resolution/animations or measure other apps' fps — that needs ADB. Install the APK from [Releases](../../releases/latest).
