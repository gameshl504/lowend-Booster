# Auditoría (v0.4.0)

Estado honesto de lo que está verificado, lo que no, y lo que falta.

## Verificado

| Qué | Cómo |
|---|---|
| El proyecto **compila** y genera un APK | GitHub Actions (`build`): ejecución correcta sobre el commit `ad214fa` |
| Manifest y recursos XML bien formados y alineados | Revisión + el propio build |
| No quedan referencias a Shizuku en el código | Búsqueda en `app/src` |
| El Gradle Wrapper es el oficial | `gradle/actions/wrapper-validation` en cada ejecución |

## NO verificado (hay que probarlo en un teléfono)

| Función | Qué podría fallar |
|---|---|
| Liberar RAM | La RAM libre que se recupera depende del teléfono; algunas apps se reinician solas. El número mostrado (antes → después) es el real medido |
| Estado térmico / margen térmico | Algunos fabricantes no informan estos datos: la app mostrará «No disponible» |
| No molestar | Requiere conceder el acceso en Ajustes; los nombres de las pantallas varían por fabricante |
| Atajos a Ajustes | Una pantalla puede no existir en un modelo concreto; la app lo avisa en el registro |
| **Actualización dentro de la app** | Nunca se ha probado una actualización real de extremo a extremo. El primer ciclo (instalar v0.4.0 → publicar v0.4.1 → actualizar) es la prueba definitiva |
| Instalación silenciosa (Android 12+) | Android decide si omite la confirmación; es normal que la pida |

## Limitaciones conocidas

- Sin ADB, **no se puede** cambiar la resolución, congelar apps ni medir fps de otros juegos (ver [HOW_IT_WORKS.md](HOW_IT_WORKS.md)).
- La temperatura mostrada es la de la **batería**, no la del procesador.
- La llave de firma está en los *Secrets* del repositorio. Si se pierde, las apps instaladas no podrán actualizarse (ver [UPDATES.md](UPDATES.md)).
- La interfaz está solo en español; el icono es un rayo vectorial simple y no hay capturas de pantalla.
