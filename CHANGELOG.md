# Changelog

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
