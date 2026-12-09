import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Clave de firma de la version distribuible.
//
// Las credenciales se leen primero de variables de entorno y, si no existen,
// de keystore/keystore.properties (ignorado por Git). Si no hay credenciales,
// el release se genera sin firmar: nunca se guardan contraseñas en el repo.
val propiedadesFirma = Properties().apply {
    val archivo = file("${rootDir}/keystore/keystore.properties")
    if (archivo.exists()) {
        archivo.inputStream().use { load(it) }
    }
}
val claveFirma = System.getenv("NUTRICONTROL_KEYSTORE")
    ?: propiedadesFirma.getProperty("storeFile")?.let { rootDir.resolve(it).absolutePath }
    ?: "${rootDir}/keystore/nutricontrol-release.jks"
val claveAlias = System.getenv("NUTRICONTROL_KEY_ALIAS")
    ?: propiedadesFirma.getProperty("keyAlias")
    ?: "nutricontrol"
val claveStorePass = System.getenv("NUTRICONTROL_STORE_PASSWORD")
    ?: propiedadesFirma.getProperty("storePassword")
val claveKeyPass = System.getenv("NUTRICONTROL_KEY_PASSWORD")
    ?: propiedadesFirma.getProperty("keyPassword")

android {
    namespace = "com.nutricontrol.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nutricontrol.app"
        minSdk = 29
        targetSdk = 37
        // versionCode es un entero que solo puede subir: Android lo usa para saber
        // si una actualizacion es mas nueva. versionName es el que se muestra.
        versionCode = 5
        versionName = "1.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (claveStorePass != null && claveKeyPass != null && file(claveFirma).exists()) {
                storeFile = file(claveFirma)
                storePassword = claveStorePass
                keyAlias = claveAlias
                keyPassword = claveKeyPass
                // v1 y v2: v1 lo necesitan Android 6, v2 es obligatorio desde
                // Android 11 para instalar por primera vez.
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Solo se firma si hay credenciales; sin ellas el APK queda sin firmar
            // y el aviso aparece al intentar instalarlo, no de forma silenciosa.
            signingConfig = if (claveStorePass != null && claveKeyPass != null) {
                signingConfigs.getByName("release")
            } else {
                null
            }
        }
    }

    // Un APK por arquitectura: incluir las cuatro multiplicaba el tamano sin
    // aportar nada, porque un telefono solo usa la suya.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        // Los esquemas exportados por Room se usan en los tests de migración.
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Nombre de archivo con la arquitectura, que es lo que permite saber cual instalar.
// No se incluye la version a proposito: repetirla aqui obligaria a mantenerla en
// dos sitios y acabarian discrepando. La version va dentro del APK y se muestra en
// la propia aplicacion. En AGP 9 el bloque `applicationVariants` ya no existe, se
// usa `androidComponents`.
androidComponents {
    onVariants { variante ->
        variante.outputs.forEach { salida ->
            val arquitectura = salida.filters
                .firstOrNull { it.filterType == com.android.build.api.variant.FilterConfiguration.FilterType.ABI }
                ?.identifier
            if (arquitectura != null) {
                salida.outputFileName.set("NutriControl-$arquitectura.apk")
            }
        }
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.mlkit.vision)

    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.gson)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.truth)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
