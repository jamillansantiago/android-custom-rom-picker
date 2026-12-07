# Android Custom ROM Picker

Aplicación Android con estética **negra sólida** + **Material Design 3** que reúne las
publicaciones de canales públicos de Telegram. Incluye **GinkgoUpdates**, **RN9Update** y
**VinceUpdate**, y permite añadir cualquier otro canal público pegando su enlace.
Detecta enlaces de descarga, permite descargar archivos con el gestor de Android y abrir
páginas de descarga en Google Chrome.

## APK de release

- `Android-Custom-ROM-Picker-1.1.0-release.apk` (raíz del proyecto)
- `app/build/outputs/apk/release/app-release.apk` (salida de Gradle)

- Paquete: `com.rompicker.glass`
- Versión: `1.1.0` (`versionCode 2`)
- Android mínimo: 8.0 (API 26) · objetivo: API 36
- Firma: APK Signature Scheme v2 con keystore propio
- SHA-256 del APK: `8592558fcd2ae42b5fb6b9237308d56a79c9ac3b19cb5ff8fe3af1e311933cfd`

### Instalar

```bash
adb install -r Android-Custom-ROM-Picker-1.1.0-release.apk
```

El APK de release se puede instalar junto al APK de debug (`com.rompicker.glass.debug`).

## Canales personalizados

En **Ajustes → Añadir canal** o con el botón **+ Añadir** de los filtros del feed puedes
pegar cualquiera de estos formatos:

- `https://t.me/s/Canal`
- `https://t.me/Canal`
- `@Canal`
- `Canal`

El canal se valida contra la vista pública de Telegram, se guarda en las preferencias,
se activa automáticamente y muestra nombre, descripción y avatar. Los canales privados o
los enlaces de invitación (`t.me/+...`) se rechazan con un mensaje claro. Los canales
añadidos se pueden eliminar desde Ajustes, borrando también sus builds en caché.

## Compilar

```bash
export JAVA_HOME=$HOME/.local/jdk17
export ANDROID_HOME=$HOME/.android-sdk
$HOME/.gradle/wrapper/dists/gradle-8.14.3-all/10utluxaxniiv4wxiphsi49nj/gradle-8.14.3/bin/gradle :app:assembleRelease
```

La firma de release se configura desde `keystore.properties` y
`keystore/rompicker-release.jks`. Consulta `KEYSTORE_INFO.txt` y guarda ambos archivos:
son necesarios para publicar futuras actualizaciones que Android acepte como actualización.

## Notas de esta versión

- Nuevo diseño: fondo negro puro, tarjetas gris oscuro sólido y dock gris sólido con
  píldora verde únicamente en la sección activa. Se eliminó Liquid Glass y el fondo animado.
- Canales personalizados con validación, metadatos, persistencia y borrado con limpieza de caché.
- Corrección del cierre provocado al formatear fechas (`UnsupportedTemporalTypeException`).
- Registro de cierres inesperados en `files/last_crash.txt` (almacenamiento privado de la app).
- Consultas de descargas protegidas para que un fallo del gestor de Android no cierre la app.
- Sincronización inicial rápida: una página por canal y tiempos de red cortos.
- Caché limitada a 700 publicaciones para reducir consumo de memoria en dispositivos antiguos.
