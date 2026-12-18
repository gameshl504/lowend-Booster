# Cómo activar Shizuku

Shizuku le presta a las apps el mismo nivel de permisos que ADB, **sin root**. Hay que reactivarlo cada vez que se reinicia el teléfono (salvo que uses root).

## Android 11 o superior (sin PC)

1. Instala **Shizuku** desde Play Store o [GitHub](https://github.com/RikkaApps/Shizuku/releases).
2. Ajustes → *Acerca del teléfono* → *Información de software* → toca **Número de compilación** 7 veces.
3. Ajustes → *Opciones de desarrollador* → activa **Depuración inalámbrica**.
4. Conéctate a una red Wi-Fi (no hace falta internet).
5. En Shizuku: *Iniciar mediante depuración inalámbrica* → sigue el asistente de emparejamiento (código de 6 dígitos).
6. Cuando Shizuku diga **"Shizuku se está ejecutando"**, abre LowEnd Booster y concede el permiso.

## Android 8 – 10 (necesita PC una vez por reinicio)

1. Activa **Depuración USB** en Opciones de desarrollador y conecta el teléfono al PC.
2. Ejecuta:

   ```bash
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   ```

3. Abre LowEnd Booster y concede el permiso.

## Problemas frecuentes

| Síntoma | Solución |
|---|---|
| La app dice "Shizuku no está activo" | Reinicia el servicio desde la app de Shizuku |
| Se detiene al apagar el Wi-Fi | En algunos equipos Samsung la depuración inalámbrica se apaga sin Wi-Fi; mantén una red conectada |
| Dejó de funcionar tras reiniciar | Es normal: hay que volver a iniciar Shizuku |
