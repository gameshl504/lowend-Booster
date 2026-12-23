# Changelog

## [0.4.0] - 2026-12-23
### Cambiado (importante)
- **Se elimina Shizuku y todo lo que necesitaba ADB / depuración inalámbrica.** Muchos juegos bloquean la depuración, así que esta versión usa solo permisos normales de Android.
- Ya no cambia la resolución, no quita animaciones por sí sola, no congela apps ni mide fps de otros juegos (Android lo reserva a ADB).
### Añadido
- **Actualización dentro de la app**: busca versiones en GitHub Releases, descarga, verifica el SHA-256 e instala con el instalador del sistema.
- **Monitor real**: RAM, almacenamiento, temperatura, estado térmico y cercanía al límite de calor.
- **Consejos en vivo** según el estado del teléfono (calor, ahorro de batería, poca RAM, poco almacenamiento).
- **Liberar RAM** con `killBackgroundProcesses`, mostrando la RAM libre antes y después.
- **No molestar para jugar** (solo alarmas) con restauración del modo anterior.
- Atajos guiados: animaciones (Opciones de desarrollador), optimización de batería, ajustes de la app y almacenamiento.
- Firma de release estable para que las actualizaciones se instalen encima de la versión anterior.

## [0.3.0] - 2026-12-22
### Añadido
- **Medidor de fps** (`PerfMeter`): graba 60 s desde el shell de Shizuku (sobrevive si Android congela la app) y calcula fps promedio, fps del 1 % peor y tirones. Etiqueta cada medición como *con ajustes* / *sin ajustes* para comparar.
- **Liberar RAM y abrir juego** en un toque.
- Restringir fondo ahora también marca la app como *restringida* en el sistema (opcional, si el teléfono lo soporta).
### Corregido
- **Limpiar caché ya no forma parte del perfil Jugar**: borraba los shaders de los juegos y podía aumentar los tirones. Ahora es solo una acción manual con aviso.

## [0.2.0] - 2026-12-22
### Añadido
- **Quitar desenfoques** (`disable_window_blurs`, Android 12+): menos carga de GPU.
- **Limpiar caché** (`pm trim-caches`): libera almacenamiento sin tocar datos.
- **Restringir en segundo plano** por app (`appops RUN_IN_BACKGROUND`): alternativa segura a congelar.
- **Nivel de resolución elegible**: 85 %, 75 % o 60 %.
- **Red de seguridad de resolución**: confirmación de 15 s y reversión automática desde el shell a los 20 s, aunque Android cierre la app.
- **Botón "Restaurar todo"** que deshace cada cambio hecho por la app.

## [0.1.0] - 2026-12-18
### Añadido
- Integración con Shizuku y detección de capacidades del teléfono.
- Ajustes reversibles: quitar animaciones, resolución al 75 %.
- Acciones de un toque: liberar RAM, recompilar apps.
- Por app: modo rendimiento (si hay Game Manager), compilar, congelar/reactivar.
- Monitor de RAM y temperatura.
- Perfiles *Jugar* y *Normal*.
