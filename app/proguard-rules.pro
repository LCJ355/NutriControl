# Reglas de reduccion para la version distribuible (R8).
#
# La aplicacion usa serializacion por reflexion (Gson), carga de modelos de ML Kit
# y entidades de Room, que son los tres sitios donde R8 puede romper algo sin que
# se note al compilar. Todo lo demas se reduce con las reglas optimizadas de
# Android.

# ── Gson ─────────────────────────────────────────────────────────────────────
# Los modelos se construyen por reflexion desde el JSON del Estudio Clinico y de
# Open Food Facts: si R8 renombra sus campos, el parseo devuelve objetos vacios en
# lugar de fallar, asi que hay que conservarlos tal cual.
-keep class com.nutricontrol.app.data.FoodSemaphore { *; }
-keep class com.nutricontrol.app.data.SemaphoreFood { *; }
-keep class com.nutricontrol.app.data.SemaphoreAdditive { *; }
-keep class com.nutricontrol.app.data.SemaphoreTrait { *; }
-keep class com.nutricontrol.app.data.SemaphoreCriterion { *; }
-keep class com.nutricontrol.app.data.ClinicalProfileSuggestions { *; }
-keep class com.nutricontrol.app.data.SuggestedCondition { *; }
-keep class com.nutricontrol.app.data.SuggestedItem { *; }
-keep class com.nutricontrol.app.data.SuggestedAllergen { *; }
-keep class com.nutricontrol.app.data.ClinicalHistoryEntity { *; }
-keep class com.nutricontrol.app.data.SemaphoreOverrideEntity { *; }
-keep class com.nutricontrol.app.data.UserProfileEntity { *; }
-keep class com.nutricontrol.app.data.ProductHistoryEntity { *; }
-keep class com.nutricontrol.app.data.CachedProductEntity { *; }
-keep class com.nutricontrol.app.data.PurineFoodEntity { *; }
-keep class com.nutricontrol.app.data.PurineAliasEntity { *; }
-keep class com.nutricontrol.app.data.Converters { *; }

# Copia de seguridad: Gson lee y escribe estos modelos por reflexión.
-keep class com.nutricontrol.app.backup.** { *; }

# Enumeraciones serializadas por su nombre en la base de datos.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ── Room ─────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# ── ML Kit ───────────────────────────────────────────────────────────────────
# El reconocimiento de texto y de codigos de barras carga clases por nombre.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-dontwarn com.google.mlkit.**

# ── OkHttp ───────────────────────────────────────────────────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ── Varios ───────────────────────────────────────────────────────────────────
# Conserva los nombres de las clases de la aplicacion que aparecen en el manifest.
-keep class com.nutricontrol.app.MainActivity { *; }
