# Velas L'amour: launcher para Android

La pantalla (assets/index.html) es la misma de la demo web; dentro de la app se conecta con el celular
a través de `Bridge.java` (apps instaladas, abrir por tipo, linterna, bloqueo, avisos).

- Se compila solo en GitHub Actions al subir cambios a la rama `velas-lamour` (`.github/workflows/velas.yml`).
- El APK queda en Releases con el nombre `velas-lamour.apk`.
- Firma fija opcional: crea los secretos `VELAS_KEYSTORE_B64` (archivo .jks en base64) y
  `VELAS_KEYSTORE_PASSWORD` (alias `velas`). Sin ellos cada versión usa una llave de pruebas distinta
  y para actualizar hay que desinstalar la anterior.
