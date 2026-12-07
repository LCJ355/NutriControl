# NutriControl — instrucciones para OpenCode

## Objetivo

Construir y depurar una aplicación Android llamada NutriControl.

La primera versión es un MVP offline para fotografiar una etiqueta alimentaria, reconocer su texto mediante ML Kit y hacer una valoración orientativa de dos áreas:

1. hidratos de carbono/azúcares/fibra como indicadores nutricionales relacionados con glucosa;
2. detección inicial de alimentos/ingredientes asociados a purinas.

## Restricciones importantes

- Kotlin.
- Jetpack Compose.
- CameraX.
- Google ML Kit Text Recognition.
- Android mínimo API 23.
- Sin backend.
- Sin conexión necesaria para el análisis OCR.
- El motor de reglas debe estar separado conceptualmente del OCR.
- No presentar la aplicación como herramienta diagnóstica.
- No afirmar que un producto es médicamente seguro.
- Los criterios de esta versión son provisionales y deberán sustituirse por criterios configurables y validados antes de cualquier uso real.

## Versiones iniciales

- Android Gradle Plugin: 9.3.0
- Kotlin: 2.3.21
- compileSdk: 37
- targetSdk: 37
- Compose BOM: 2026.08.00
- CameraX: 1.6.1
- ML Kit Text Recognition bundled: 16.0.1
- Activity Compose: 1.13.0
- Lifecycle: 2.11.0

## Tareas para OpenCode

1. Abrir el proyecto.
2. Ejecutar `./gradlew :app:assembleDebug`.
3. Corregir todos los errores de compilación.
4. Ejecutar tests si existen y añadir tests unitarios para `NutritionAnalyzer`.
5. Revisar imports y APIs obsoletas.
6. Comprobar que la cámara funciona en un dispositivo físico.
7. Comprobar que una fotografía de una etiqueta española produce texto OCR.
8. Comprobar que los valores de hidratos, azúcares y fibra se extraen correctamente en formatos españoles.
9. No cambiar la arquitectura sin documentarlo.
10. No introducir servicios de IA online en esta fase.

## Semáforo de alimentos (integrado desde ESTUDIO CLINICO)

La app incorpora una relación de **alimentos, aditivos, colorantes y
edulcorantes** valorada en tres niveles (verde / amarillo / rojo) que **no
calcula ella misma**: la produce el proyecto `G:\-IA-\ESTUDIO CLINICO`, y cada
usuario importa su propio historial clínico para personalizarla.

| Pieza | Ubicación |
| --- | --- |
| Asset del catálogo (neutro) | `app/src/main/assets/food_semaphore.json` |
| Modelos | `data/FoodSemaphoreModels.kt`, `data/ClinicalProfileSuggestions.kt` |
| Lectura y validación | `data/FoodSemaphoreRepository.kt`, `data/ClinicalProfileRepository.kt` |
| Catálogo de aditivos | `data/AdditiveCatalog.kt` + `data/ENumberMatcher.kt` |
| Ajustes locales | `data/SemaphoreOverrideEntity.kt`, `data/SemaphoreResolver.kt` |
| Historial importado | `data/ClinicalHistoryEntity.kt` (tabla `clinical_history`) |
| Estado y acciones | `viewmodel/EstudioClinicoViewModel.kt` |
| Pantalla del semáforo | `ui/SemaphoreScreen.kt` (Perfil → Semáforo de alimentos) |
| Importación del historial | `ui/HistorialClinicoCard.kt` |
| Importación de sugerencias | `ui/RestrictionsScreen.kt` y la sección de condiciones de `NutriControlApp.kt` |
| Pruebas | `FoodSemaphoreRepositoryTest`, `SemaphoreResolverTest`, `ClinicalProfileImportTest`, `HistorialClinicoImportTest`, `ENumberMatcherTest` |

Para regenerar los archivos:

```bash
cd "G:\-IA-\ESTUDIO CLINICO"
python semaforo/exportar.py
```

### El APK no lleva datos clínicos de nadie

El proyecto se comparte, así que los assets **no contienen analíticas ni rasgos de
ninguna persona**:

- `food_semaphore.json` es un catálogo neutro (`"personalizado": false`), sin
  bloque `profile` y con los motivos redactados en términos generales.
- El historial clínico se importa a parte, con `perfil_personal.json`, que genera
  cada usuario desde su propio Estudio Clínico. Ese archivo **no se copia a los
  assets de la app**.

Sin historial la aplicación funciona igual, pero lo dice: el semáforo muestra
"Sin historial importado" y aclara que los niveles no son el resultado de las
analíticas de quien mira. Con historial, los niveles y los rasgos pasan a ser
suyos, y aparecen las condiciones y restricciones sugeridas.

### Una sola lista de aditivos

`EAdditiveData.kt` (la lista fija de 84 aditivos en Kotlin) ya **no existe**. El
catálogo único es el del estudio (147 entradas con nivel y motivo), y se consulta
por `AdditiveCatalog`. Motivo: las dos listas se contradecían — E471 aparecía como
seguro en una y como "evitar" en la otra — y el usuario veía un nivel distinto
según la pantalla.

Para añadir o revalorar un aditivo, se hace en `semaforo/datos_aditivos.py` del
proyecto ESTUDIO CLINICO y se regenera el asset. No se vuelve a hardcodear aquí.

La detección de códigos E en el texto de una etiqueta vive en `ENumberMatcher` y
es lógica pura, comprobable en pruebas JVM: tolera `E102`, `E 102` y `E-102`,
reconoce variantes como `E150d` y no confunde `E102` con `E1020`.

### Cómo se actualizan los datos del estudio

El estudio **no escribe** en el perfil del usuario. Lo que hace la app es
ofrecerle lo detectado para que lo confirme, y solo después de que haya importado
su historial:

- **Historial clínico**: botón de importación en Perfil, en Restricciones y en el
  semáforo. Sin él no hay rasgos, ni condiciones, ni personalización. "Olvidar"
  borra el historial y vuelve al catálogo general sin tocar el perfil.
- **Enfermedades conocidas**: aparece un bloque "Detectado en tus analíticas" con
  una casilla por hallazgo. El texto describe el dato analítico, nunca afirma una
  enfermedad. Al pulsar el botón se añaden solo las casillas marcadas, como
  condición del enum (si el export trae `enumKey`) o como condición personalizada.
- **Restricciones alimentarias**: un bloque "Desde el estudio clínico" ofrece los
  alimentos, aditivos y alérgenos que el semáforo sitúa en **rojo**. Los amarillos
  no se ofrecen: serían una prohibición donde el estudio recomienda moderación.
- **Semáforo**: el usuario puede quitar entradas de su lista o añadir las propias
  (con motivo obligatorio). Esos ajustes van a la tabla `semaphore_overrides`, se
  aplican al mostrar y se pueden deshacer con "Deshacer todos mis ajustes".

Reglas que deben respetarse al tocar esta parte:

- La app **no reclasifica** alimentos ni aditivos: presenta el nivel, el motivo y
  la cantidad que le llegan. Cualquier cambio de criterio clínico se hace en el
  proyecto ESTUDIO CLINICO y se vuelve a exportar.
- **Ningún asset puede llevar datos clínicos de una persona.** El historial entra
  solo por importación explícita del usuario.
- La importación de sugerencias **nunca es automática**: requiere marcar y confirmar.
- Si un archivo declara un `schemaVersion` superior a la constante
  `SUPPORTED_SCHEMA_VERSION` de su repositorio, la app debe ignorarlo antes que
  mostrar niveles mal interpretados.
- **Nada de scroll vertical dentro de otro scroll vertical.** `RestrictionsScreen`
  y `SemaphoreScreen` usan un `LazyColumn` como contenedor raíz: cualquier lista
  que se dibuje dentro de un `item` debe ser un `Column` normal. Anidar un
  `LazyColumn` hace que Compose lo mida con altura infinita y lanza
  `IllegalStateException` al abrir la pantalla (ocurrió en la sección de aditivos,
  que además se despliega por grupos para no construir 70+ filas de golpe).
- **El botón atrás del sistema lo gestiona la app**, no Android. Hay un
  `BackHandler` en `NutriControlApp` que recorre la navegación:

  | Pantalla | Atrás lleva a |
  | --- | --- |
  | Restricciones, Semáforo | Perfil (pestaña 3) |
  | Escanear, Historial, Perfil | Inicio |
  | Escáner, OCR, Análisis, Resultado, Código de barras | el paso anterior recordado en `volverA` |
  | Inicio | avisa "Pulsa atras otra vez para salir"; la segunda pulsación cierra |

  `volverA` existe porque `Result` se alcanza desde Inicio **y** desde Historial, y
  una regla fija devolvería al usuario al sitio equivocado. Si se añade una
  pantalla nueva, hay que decidir explícitamente a dónde vuelve.
- Los `id` de alérgeno del export deben coincidir con `AllergenData.kt`.
- El semáforo es orientativo y no sustituye la indicación médica.

### Icono

El icono de la aplicación es una **granada abierta** mostrando sus arilos.

| Pieza | Ubicación |
| --- | --- |
| Icono adaptativo (API 26+) | `res/mipmap-anydpi-v26/ic_launcher.xml` |
| Fondo con degradado | `res/drawable/ic_launcher_background.xml` |
| Granada (vectorial) | `res/drawable/ic_launcher_foreground.xml` |
| Versión monocroma (iconos temáticos) | `res/drawable/ic_launcher_monochrome.xml` |
| PNG para API 23-25 | `res/mipmap-*dpi/ic_launcher(.round).png` |
| Generador de los PNG | `herramientas/generar_icono.py` |

Los PNG son necesarios porque el icono adaptativo solo lo entienden Android 8.0 o
superior, y la aplicación admite desde API 23. Para rehacerlos tras cambiar el
diseño:

```bash
cd NutriControl
python herramientas/generar_icono.py
```

El script dibuja a 4× y reduce con LANCZOS, así que no hace falta ninguna
biblioteca de gráficos vectoriales: solo Pillow. Mantener el vectorial y el script
en sintonía es responsabilidad manual, porque son dos implementaciones de la misma
figura.

### Consumo de batería

El gasto de la aplicación está concentrado en la cámara. Lo medido en un OPPO A5
(8 núcleos, 100 ticks/s por núcleo) leyendo `/proc/<pid>/stat`:

| Situación | CPU en el proceso |
| --- | --- |
| En Inicio, sin cámara | ~0,3 ticks/s (inapreciable) |
| Escáner de códigos abierto, **antes** | **111,4 ticks/s** — más de un núcleo entero, continuo |
| Escáner de códigos abierto, **después** | **38,4 ticks/s** |

Qué se cambió en `camera/CameraComponents.kt`:

- **Analizar como máximo 4 fotogramas por segundo** en vez de ~30
  (`LimitadorDeFotogramas`, con pruebas). Un código de barras se lee igual con una
  fracción de ese ritmo; los fotogramas descartados se cierran de inmediato.
- **El análisis ya no corre en el hilo principal.** `barcodeScanner.process` se
  ejecutaba con `ContextCompat.getMainExecutor`, así que ML Kit competía con el
  dibujado de la interfaz en el hilo de UI. Ahora usa su propio hilo único.
- **La cámara se desvincula cuando el escaneo se desactiva**, no solo se descartan
  los fotogramas: antes seguía encendida durante la consulta del producto.
- Límite de resolución del análisis y `ViewPort` común para no reescalar fotogramas
  del sensor, y vista previa acotada a 30 fps.

Al medir hay que tener cuidado: el escáner detecta un código en el primer
fotograma, así que una medición hecha con un producto delante mide la pantalla de
resultado (cámara ya cerrada), no el escaneo. Para reproducir la cifra hay que
apuntar a una superficie sin códigos.

No se añadieron servicios en segundo plano, ni alarmas, ni `WakeLock`: la
aplicación no consume nada con la pantalla apagada.

## Versión distribuible

Los APK para instalar se generan con un solo comando y quedan en
`G:\-IA-\QUE COMER\Nutri-Control\APKs`, junto a un `LEEME.md` para quien los
recibe:

```powershell
cd NutriControl
.\herramientas\crear_apk_distribuible.ps1
```

Qué hace la configuración de release (`app/build.gradle.kts`):

- **Firma con clave propia** (`keystore/nutricontrol-release.jks`). Las
  contraseñas se leen de `NUTRICONTROL_STORE_PASSWORD` y
  `NUTRICONTROL_KEY_PASSWORD`: no están en el repositorio, y `keystore/` está en
  `.gitignore`. **Si se pierde la clave, no se pueden publicar actualizaciones que
  se instalen encima de las ya repartidas.**
- **Reduce código y recursos** (R8 + `shrinkResources`). `proguard-rules.pro`
  conserva lo que se resuelve por reflexión: modelos de Gson, entidades de Room y
  las clases de ML Kit. Romper esto no falla al compilar, sino en tiempo de
  ejecución y en silencio, así que **tras cambiar esos modelos hay que probar la
  importación del historial y el escáner de códigos en la versión de release**.
- **Un APK por arquitectura**: 20,5 MB (arm64), 14,8 MB (armeabi-v7a) y 22 MB
  (x86_64), frente a los 86,5 MB de un único APK con todo. No se genera APK
  universal. El nombre de archivo **no lleva la versión** a propósito: repetirla
  obligaría a mantenerla en dos sitios.

La versión se declara solo en `app/build.gradle.kts` (`versionCode` y
`versionName`). De ahí salen el rótulo `V-1.0` de la pantalla de inicio, el
`User-Agent` con el que la app se identifica ante Open Food Facts y el nombre que
aparece en las instrucciones.

### Las instrucciones van dentro de la aplicación

Pulsando el número de versión de la pantalla de inicio se abre
`ui/InstruccionesScreen.kt`. Están ahí y no solo en el `LEEME.md` porque quien
recibe el APK no tiene el archivo a mano: cubren qué hace la app, que no trae
analíticas de nadie, cómo importar las propias, cómo se lee el semáforo y el
aviso médico.

La primera compilación de release necesita red, porque descarga
`compose-group-mapping`, que usa R8 al reducir Compose.

Un APK de release **no se instala encima de uno de debug**: la firma es distinta.
Hay que desinstalar antes, y eso borra los datos de la aplicación.

## Próximas fases

### Fase 2
- Editor de datos reconocidos para que el usuario pueda corregir errores OCR.
- Base de datos local Room.
- Historial de análisis.
- Perfil del usuario.
- Reglas configurables.

### Fase 3
- Base de datos de alimentos y purinas.
- Código de barras.
- Reconocimiento de nombres de alimentos e ingredientes.
- Mejor tratamiento de fructosa y azúcares añadidos.

### Fase 4
- Mejoras de OCR.
- Detección de tablas nutricionales.
- Importación de bases de datos externas.
- Estadísticas e historial avanzado.

## Origen de los datos nutricionales

El análisis debe dar el mismo resultado leyendo el código de barras que leyendo la etiqueta con el OCR. Para eso, los dos caminos llegan a `NutritionEngine.analyze` con el mismo mapa de nutrientes:

- **Código de barras**: `OpenFoodFactsApi` rellena `nutrimentsPer100g`.
- **OCR**: `NutritionEngine.extraerNutrientesDeOcr` lee la tabla nutricional de la etiqueta.

Claves y unidades, iguales en los dos caminos:

- claves de Open Food Facts: `carbohydrates`, `sugars`, `fiber`, `proteins`, `fat`, `saturated-fat`, `trans-fat`, `salt`, `sodium`, `energy-kcal`;
- todo en gramos, salvo **sodio en miligramos** (así está expresado su límite diario) y **energía en kilocalorías** (la API se convierte de kJ si hace falta);
- `NutrientLimitData` nombra los límites en camelCase (`energy`, `protein`, `saturatedFat`, `transFat`); `RestrictionsEngine.valorDeNutriente` hace de puente con las claves anteriores.

Al leer la etiqueta solo se acepta un valor si entre la etiqueta y el número no hay letras (evita que la "sal" de los ingredientes arrastre un número) y, para sodio y energía, si la unidad está escrita. La letra del Nutri-Score se lee con `extraerNutriScoreDeOcr`, que solo acepta una A–E aislada muy cerca del texto "Nutri-Score".

Tests: `OcrNutrientesTest`, `RestrictionsEngineTest`.

## Criterio de calidad

Ante una duda entre "parece funcionar" y "se puede verificar", elegir siempre la segunda opción.

El OCR puede equivocarse. El análisis nunca debe ocultar que un dato fue reconocido con incertidumbre o que falta información.

## Nota médica

La aplicación debe ser una herramienta informativa. Las reglas médicas reales, límites personales y recomendaciones deben definirse posteriormente con fuentes clínicas adecuadas y, si se pretende publicar, revisarse profesionalmente.
