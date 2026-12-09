# NutriControl 1.2.0

Aplicación Android para leer etiquetas de alimentos por OCR y códigos de barras,
con análisis orientativo según el perfil y las restricciones del usuario.

## Requisitos

- Android 10 o superior (API 29).
- Conexión a internet para Open Food Facts y para las cartas QR.

## Novedades

- Escaneo OCR de etiquetas y de cartas de restaurante por QR.
- Análisis de cartas web y PDF con avisos por alérgenos, ingredientes y
  condiciones del perfil.
- Tema oscuro con acentos naranja.
- Título de Inicio en naranja Harley, centrado, con letras más gruesas y ajustado al ancho mediante Great Vibes.
- Inicio limpio: solo acciones de escaneo.
- Los análisis se guardan en el historial únicamente si el usuario pulsa
  **Guardar**; **Eliminar** los descarta.
- Historial con borrado individual de productos y cartas, y opción de vaciarlo.
- Menú **Información y ayuda** en la barra inferior (Info): actualizaciones,
  guía, privacidad, verificación de firma, novedades, sugerencias, compartir y
  créditos.
- Copia de seguridad completa y restauración transaccional.

## Instalación

1. Descarga el APK correspondiente a tu dispositivo:
   - `NutriControl-arm64-v8a.apk`: móviles modernos (recomendado).
   - `NutriControl-armeabi-v7a.apk`: móviles antiguos de 32 bits.
   - `NutriControl-x86_64.apk`: emuladores.
2. Permite la instalación desde origen desconocido.
3. Si tenías una versión de depuración, desinstálala antes: la firma es distinta.

## Privacidad

- La app no incluye datos clínicos.
- El perfil y los análisis se guardan solo en el dispositivo.
- `allowBackup=false`: los datos no se envían a la nube de Android.
- El archivo de copia de seguridad contiene datos clínicos si has importado tu
  historial; guárdalo en un lugar seguro.

## Firma

- Certificado: `CN=NutriControl, OU=Personal, O=NutriControl, L=Madrid,
  ST=Madrid, C=ES`.
- SHA-256 del certificado:
  `14:75:48:88:78:DB:C5:50:49:55:C8:15:9E:FA:05:49:82:5C:F2:13:83:0D:5F:06:B5:90:2D:84:21:3B:5F:13`.

## Aviso

Las valoraciones son orientativas y no sustituyen el consejo de un profesional
sanitario. Confirma siempre los alérgenos con el restaurante o el fabricante.
