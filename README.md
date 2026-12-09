# NutriControl

[![Android CI](https://github.com/LCJ355/NutriControl/actions/workflows/android.yml/badge.svg)](https://github.com/LCJ355/NutriControl/actions/workflows/android.yml)

Aplicación Android de apoyo a la lectura de etiquetas alimentarias mediante OCR
y código de barras. No es una herramienta diagnóstica: las valoraciones son
orientativas y deben contrastarse con un profesional sanitario.

## Descargar

Los APK firmados se publican en
[Releases](https://github.com/LCJ355/NutriControl/releases/latest):
`NutriControl-arm64-v8a.apk` (móviles modernos), `NutriControl-armeabi-v7a.apk`
(equipos antiguos) y `NutriControl-x86_64.apk` (emuladores).

## Requisitos

- JDK 21
- Android SDK con compileSdk 37
- Un dispositivo o emulador Android 10+ (API 29)

## Compilar

```powershell
git clone https://github.com/LCJ355/NutriControl.git
cd NutriControl
.\gradlew.bat :app:assembleDebug
```

El APK queda en:

```text
app\build\outputs\apk\debug\NutriControl-arm64-v8a.apk
```

Para release se necesitan las credenciales de firma. Se leen de
`keystore/keystore.properties` (ignorado por Git) o de variables de entorno:

```powershell
# opcion recomendada: keystore/keystore.properties con storePassword/keyPassword
.\gradlew.bat :app:assembleRelease
```

El APK firmado queda en:

```text
app\build\outputs\apk\release\NutriControl-arm64-v8a.apk
```

La keystore y sus contraseñas no deben subirse nunca al repositorio. Si se
pierden, no se podrán publicar actualizaciones que se instalen encima de la
versión anterior.

## Release 1.2.0

- `versionCode`: 5
- `versionName`: 1.2.0
- Android mínimo: 10 (API 29)
- Firma: `CN=NutriControl` (certificado propio; no es la clave de depuración)
- APKs para `arm64-v8a`, `armeabi-v7a` y `x86_64`.

Las APKs firmadas se publican en
[Releases](https://github.com/LCJ355/NutriControl/releases).

## Instalar

```powershell
adb install -r app\build\outputs\apk\debug\NutriControl-arm64-v8a.apk
```

Una instalación limpia (borra los datos locales) es:

```powershell
adb uninstall com.nutricontrol.app
adb install app\build\outputs\apk\debug\NutriControl-arm64-v8a.apk
```

## Tests

Unitarios:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Instrumentación (requiere dispositivo/emulador):

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

## Datos clínicos

- La app no incluye analíticas de ninguna persona.
- El historial se importa manualmente con `perfil_personal.json` desde el
  proyecto Estudio Clínico.
- `android:allowBackup="false"`: la base de datos clínica no se envía a la nube.
- La base de datos local es `nutricontrol_database` y contiene perfil, historial
  de escaneos, ajustes del semáforo e historial clínico importado.

## Copia de seguridad

En **Perfil → Copia de seguridad**:

- **Exportar copia**: genera un JSON con perfil, historial de escaneos,
  historial clínico, ajustes del semáforo y caché de productos.
- **Restaurar copia**: valida el esquema y reemplaza los datos de forma
  transaccional. Si algo falla, la base anterior queda intacta.
- El archivo contiene datos clínicos: guárdalo en un lugar seguro.

## Open Food Facts

La consulta de códigos de barras usa la API **v3** de Open Food Facts:
`https://world.openfoodfacts.org/api/v3/product/{barcode}`.

Si el código no está en Open Food Facts, la pantalla de resultado ofrece
**“Escanear etiqueta de todos modos”**: se conserva el código y se continúa con
el OCR de la etiqueta para obtener los datos nutricionales del envase.

## Inicio e historial

**Inicio** solo contiene las acciones de escaneo y el acceso a la carta QR. No
muestra análisis ni historiales.

Al terminar un análisis de producto (OCR o código de barras), la pantalla de
resultado pregunta **¿Guardar este análisis en el historial?**:

- **Guardar**: se almacena y aparece en **Historial → Productos**.
- **Eliminar**: no se almacena; el resultado sigue visible hasta salir.

En **Historial** se muestran los productos y las cartas guardados. Cada elemento
tiene su botón de borrado con confirmación, y **Vaciar** elimina todo el
historial. Los análisis ya guardados también se pueden eliminar.

## Escaneo OCR

La captura de etiqueta usa ML Kit y recorta la foto a la banda del recuadro que
se ve en pantalla, teniendo en cuenta el recorte `FILL_CENTER` de la vista
previa y la orientación EXIF de la foto. Así solo se lee el texto que el usuario
ha encuadrado; el resto de la imagen se descarta antes del reconocimiento.

## Código de barras

El escáner de barras solo acepta un código cuando su centro cae dentro del
recuadro verde. Las detecciones de fuera se ignoran. El marco se calcula sobre
la imagen ya recortada al área de la vista previa (`ViewPort`) y se corrige la
rotación del sensor.

## Carta QR

Inicio → **Carta QR** permite leer el QR de la carta de un restaurante:

- Solo acepta QR que contengan una URL **HTTPS**; el resto se rechaza sin
  salir del escáner. Se bloquean localhost, IPs privadas, link-local, multicast
  y redirecciones hacia esos destinos.
- **Web**: descarga la página (máx. 6 MB) y extrae el texto visible con Jsoup.
- **PDF**: descarga el documento, renderiza hasta 6 páginas con `PdfRenderer` y
  las pasa por el OCR de ML Kit.
- El motor `MenuEngine` separa platos y avisa por alérgenos, ingredientes
  prohibidos, aditivos y condiciones del perfil (diabetes, ácido úrico,
  hipertensión, colesterol), además de frituras y rebozados.
- Es un análisis **orientativo**: una carta no trae la composición exacta de
  cada plato, así que no se calculan calorías ni macros. Siempre se ofrece
  **Abrir carta original** y se recomienda confirmar los alérgenos con el
  restaurante.
- Al terminar, la app **pregunta si guardar la carta en el historial**. Si se
  guarda, aparece en **Historial → Cartas analizadas** y se puede reabrir sin
  volver a descargarla. También se incluye en las copias de seguridad.

## Información y ayuda

La pestaña **Info** de la barra inferior reúne la guía de uso, actualizaciones,
privacidad, verificación de firma, novedades, sugerencias, compartir y créditos.
La etiqueta **V-x.x** de la cabecera es solo informativa: la guía se abre desde
**Info → Cómo usar**.

## Tema

La app usa siempre el **tema oscuro**, con fondo casi negro y acentos en naranja
Harley, para reducir el consumo en pantallas OLED y mejorar la legibilidad.
Los botones y textos principales usan blanco o naranja según su función.
El título de Inicio usa **Great Vibes** (SIL Open Font License), en naranja
Harley, centrado, con trazo más grueso y tamaño ajustado al ancho; el resto de la
interfaz mantiene una tipografía de sistema legible.

## Versión

- `versionCode`: 5
- `versionName`: 1.2.0

Los esquemas de Room se guardan en `app/schemas/`.
