# NutriControl

Aplicación Android de apoyo a la lectura de etiquetas alimentarias mediante OCR
y código de barras. No es una herramienta diagnóstica: las valoraciones son
orientativas y deben contrastarse con un profesional sanitario.

## Requisitos

- JDK 21
- Android SDK con compileSdk 37
- Un dispositivo o emulador Android 6.0+ (API 23)

## Compilar

```powershell
cd "G:\-IA-\QUE COMER\Nutri-Control\NutriControl"
.\gradlew.bat :app:assembleDebug
```

El APK queda en:

```text
app\build\outputs\apk\debug\NutriControl-arm64-v8a.apk
```

Para release se necesitan las credenciales de firma:

```powershell
$env:NUTRICONTROL_STORE_PASSWORD = "..."
$env:NUTRICONTROL_KEY_PASSWORD = "..."
.\gradlew.bat :app:assembleRelease
```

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

## Versión

- `versionCode`: 3
- `versionName`: 1.0.1

Los esquemas de Room se guardan en `app/schemas/`.
