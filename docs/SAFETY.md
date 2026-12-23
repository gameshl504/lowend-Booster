# Seguridad

LowEnd Booster v0.4 **no modifica ajustes del sistema** ni archivos de otras apps. Eso reduce mucho el riesgo.

## Qué puede hacer la app y cómo deshacerlo

| Acción | Efecto | Cómo deshacerlo |
|---|---|---|
| Liberar RAM | Android cierra procesos en segundo plano; algunas apps tardarán más en volver a abrir | No hay nada que deshacer; se reabren solas |
| No molestar | Solo suenan alarmas | Apaga el interruptor (se restaura tu modo anterior) o desde Ajustes → No molestar |
| Limpiar caché | La hace el sistema, con su propia ventana | — |
| Atajos | Solo abren pantallas de Ajustes; los cambios los haces tú | — |
| Actualizar | Instala una versión nueva de esta misma app | Desinstalar |

## Permisos que usa y para qué

| Permiso | Para qué |
|---|---|
| `INTERNET` | Consultar y descargar actualizaciones de GitHub |
| `REQUEST_INSTALL_PACKAGES` / `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Instalar la actualización de esta app |
| `KILL_BACKGROUND_PROCESSES` | Liberar RAM |
| `QUERY_ALL_PACKAGES` | Listar tus apps para elegir el juego y saber qué cerrar |
| `ACCESS_NOTIFICATION_POLICY` | Poder pedirte acceso a «No molestar» |

No pide cámara, micrófono, ubicación, contactos, mensajes ni almacenamiento.

## Recomendaciones

- Instala actualizaciones solo desde la propia app o desde las Releases oficiales del repositorio.
- «No molestar» (solo alarmas) silencia también llamadas y mensajes: apágalo si esperas algo importante.
- Software provisto «tal cual», sin garantías (ver [LICENSE](../LICENSE)).
