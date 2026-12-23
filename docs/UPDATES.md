# Actualizaciones dentro de la app

## Cómo funciona

```
 App instalada ──► GET api.github.com/repos/gameshl504/lowend-Booster/releases/latest
        │
        ├─ ¿tag_name (v0.5.0) > versión instalada?  no → "Estás al día"
        │
        └─ sí → descarga LowEnd-Booster-0.5.0.apk  →  verifica SHA-256 (.apk.sha256)
                      │
                      └─ PackageInstaller (sesión) → ventana de confirmación de Android → instalada
```

- La app **solo** acepta descargas de `https://github.com/gameshl504/lowend-Booster/releases/download/…`.
- Se comprueba la huella **SHA-256** del archivo contra la publicada en la misma release.
- Lo más importante: **Android solo instala la actualización si está firmada con la misma llave** que la app instalada. Si no, la rechaza (la app lo explica).
- En Android 12+ y a partir de la segunda actualización, el sistema puede instalarla sin pedir confirmación (la app lo solicita; el sistema decide).
- No hay servicios en segundo plano ni comprobaciones automáticas continuas: se busca al abrir la app y cuando pulsas el botón.

## Publicar una versión nueva (para quien mantiene el repo)

1. Sube los cambios a `main` y añade una sección `## [x.y.z] - fecha` a `CHANGELOG.md` (es el texto que verá el usuario).
2. Crea y sube la etiqueta:

   ```bash
   git tag v0.5.0
   git push origin v0.5.0
   ```

3. El workflow `release` compila el APK firmado y crea la release con el `.apk` y su `.sha256`. Tarda unos 5 minutos.

El número de versión interno se calcula de la etiqueta: `v0.5.0` → `versionCode 500`.

## La llave de firma (importante)

Las actualizaciones solo funcionan si **todas** las versiones se firman con **la misma llave**. Esa llave vive únicamente en los *Secrets* del repositorio (nunca en el código):

| Secret | Contenido |
|---|---|
| `KEYSTORE_B64` | El archivo `release.jks` codificado en base64 |
| `KEYSTORE_PASSWORD` | Contraseña del almacén |
| `KEY_ALIAS` | Alias de la llave (`lowend`) |
| `KEY_PASSWORD` | Contraseña de la llave |

Se añaden en *Settings → Secrets and variables → Actions → New repository secret*.

> **Guarda una copia de la llave en un lugar seguro.** Si se pierde y hay que crear otra, las apps ya instaladas no podrán actualizarse y habrá que desinstalarlas e instalar de nuevo.

## Problemas frecuentes

| Síntoma | Causa y solución |
|---|---|
| «Todavía no hay versiones publicadas» | Aún no se ha subido ninguna etiqueta `v*` |
| «La firma no coincide» | La versión instalada se firmó con otra llave (por ejemplo, un `app-debug`). Desinstala una vez e instala la última release |
| No pasa nada al pulsar Instalar | Falta permitir «Instalar apps desconocidas» para LowEnd Booster; la app te lleva a esa pantalla |
| «No coincide con su huella SHA-256» | Descarga corrupta; vuelve a intentarlo |
