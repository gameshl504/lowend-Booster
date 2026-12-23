<div align="center">

# ⚡ LowEnd Booster

**Más rendimiento para móviles Android de gama baja — sin root, con [Shizuku](https://shizuku.rikka.app/).**

*More performance for low-end Android phones — no root, powered by Shizuku.*

[![Build](https://img.shields.io/github/actions/workflow/status/gameshl504/LowEnd-Booster/build.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=build)](../../actions)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-compatibilidad)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-00E676?style=for-the-badge)](LICENSE)

[Español](#-español) · [English](#-english)

</div>

---

## 🇪🇸 Español

### ¿Qué es?

Una app pensada para teléfonos como el **Samsung Galaxy A05** (2–4 GB de RAM, GPU modesta). Usa **Shizuku** para dar permisos de nivel ADB y aplica ajustes del sistema que una app normal no puede tocar, **todos reversibles**.

### ✨ Qué hace

| Ajuste | Qué hace | Necesita |
|---|---|---|
| 🎞️ **Quitar animaciones** | Pone las 3 escalas de animación en 0 | Cualquier Android |
| 🖥️ **Bajar resolución** (85 / 75 / 60 %) | Menos píxeles que dibujar → más fps en GPUs débiles. Pide confirmar y se revierte sola | `wm size` |
| 🌫️ **Quitar desenfoques** | Menos trabajo de GPU en cada frame | Android 12+ |
| 🗑️ **Limpiar caché** | Libera almacenamiento sin tocar datos | Cualquier Android |
| 🔒 **Restringir fondo** | La app deja de correr en segundo plano, sin desactivarla | Cualquier Android |
| 🧹 **Liberar RAM** | Cierra procesos en caché antes de jugar | Cualquier Android |
| ⚙️ **Recompilar apps** | `speed-profile` para que carguen más fluido | Android 7+ |
| 🎮 **Modo rendimiento por juego** | Game Manager del sistema | Android 12+ *(opcional)* |
| 🧊 **Congelar bloatware** | Desactiva apps sin desinstalarlas | Cualquier Android |
| 📊 **Monitor** | RAM y temperatura en vivo | — |
| 🎯 **Medidor de fps** | Mide fps, 1 % peor y tirones de un juego, con y sin ajustes | Shizuku |
| ▶️ **Liberar RAM y abrir** | Cierra procesos y lanza el juego | — |
| 🔁 **Perfiles** | *Jugar* y *Normal* con un toque | — |
| ↩️ **Restaurar todo** | Botón que deshace absolutamente todo | — |

> **Sin Game Manager, no pasa nada.** La app prueba qué soporta tu teléfono al abrirse y esconde lo que no existe. Todo lo demás funciona igual.

### 🎯 Expectativas realistas

- En un equipo como el A05 el límite casi siempre es la **GPU**. Bajar la resolución es lo que más fps da.
- Mejora típica: **entre un 20 % y un 50 %** en los mejores casos; casi nada si el cuello de botella es otro.
- **No se comprimen texturas de otros juegos.** Android aísla los datos de cada app y, además, volver a comprimirlas en vivo gastaría más CPU, no menos.
- No toca juegos con anticheat (Fortnite, etc.): solo cambia ajustes **del sistema**.

### 🚀 Instalación

1. Instala **Shizuku** ([Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) o [GitHub](https://github.com/RikkaApps/Shizuku/releases)) y arráncalo → [guía paso a paso](docs/SHIZUKU.md).
2. Descarga `app-debug.apk` desde los *artifacts* de la última ejecución en [Actions](../../actions) (aún no hay *Releases*) e instálalo permitiendo "fuentes desconocidas".
3. Abre **LowEnd Booster**, concede el permiso de Shizuku y pulsa **🎮 Jugar**.

### 🛠️ Compilar desde el código

```bash
git clone https://github.com/gameshl504/LowEnd-Booster.git
cd LowEnd-Booster

./gradlew assembleDebug
# APK → app/build/outputs/apk/debug/app-debug.apk
```

Requisitos: JDK 17 y Android SDK 35 (o simplemente abre la carpeta en **Android Studio**).

### 🗂️ Estructura

```
LowEnd-Booster/
├── app/src/main/java/com/lowend/booster/
│   ├── shell/   → ejecución de comandos vía Shizuku
│   ├── core/    → capacidades, ajustes, respaldo, acciones por app
│   └── ui/      → pantalla Compose y ViewModel
├── docs/        → Shizuku, seguridad y cómo funciona
└── .github/     → CI (compila el APK) y plantillas de issues
```

Más detalle en [docs/HOW_IT_WORKS.md](docs/HOW_IT_WORKS.md).

### 🛡️ Seguridad

Cada ajuste guarda el valor original y se puede deshacer desde la app. Si algo sale mal (por ejemplo, la pantalla quedó rara), lee [docs/SAFETY.md](docs/SAFETY.md): ahí está el comando de rescate.

### ⚠️ Estado del proyecto

Es un **prototipo v0.2**: el código ejecuta comandos reales, pero **todavía no se ha probado en un teléfono físico**. Qué es real y qué es marcador está en [docs/AUDIT.md](docs/AUDIT.md).

### 🗺️ Hoja de ruta

- [ ] Medidor de fps en vivo
- [ ] Perfiles automáticos al abrir un juego
- [ ] Reducir densidad junto con la resolución
- [ ] Traducción de la interfaz al inglés
- [ ] Exportar / importar perfiles

---

## 🇬🇧 English

**LowEnd Booster** applies reversible, system-level tweaks to low-end Android phones (2–4 GB RAM) through **Shizuku** — no root needed.

**Features:** disable animations · lower resolution (85/75/60 % with auto-revert) · free RAM · recompile apps (`speed-profile`) · per-game *performance mode* (only if the phone has Game Manager) · restrict background apps · freeze bloatware · remove blur · trim caches · "Restore all" button · live RAM/temperature monitor · one-tap *Play* / *Normal* profiles.

The app **probes what each phone supports** on launch and hides anything unavailable, so it works on basic devices without Game Manager.

**Honest expectations:** gains are typically 20–50 % in GPU-bound games and close to nothing otherwise. It does **not** compress other apps' textures (Android sandboxing makes that impossible without root) and it never touches game files.

**Install:** set up [Shizuku](https://shizuku.rikka.app/) → grab `app-debug.apk` from the latest [Actions](../../actions) run → grant permission → tap **🎮 Jugar**.

**Build:** `./gradlew assembleDebug` (JDK 17, Android SDK 35).

---

## 🤝 Contribuir

¡Las ideas y los PRs son bienvenidos! Lee [CONTRIBUTING.md](CONTRIBUTING.md). Si lo pruebas en un modelo distinto, abre un issue con el resultado: ayuda a saber en qué teléfonos funciona.

## 📄 Licencia

[MIT](LICENSE) © LowEnd Booster contributors

<div align="center">
<sub>Hecho con ☕ para los móviles que merecen una segunda vida.</sub>
</div>
