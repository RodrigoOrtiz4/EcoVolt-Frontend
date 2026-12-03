import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Firebase (notificaciones push) solo se activa si ya pusiste google-services.json en esta carpeta
// (androidApp/). Sin el archivo la app compila y funciona igual, solo que sin notificaciones.
// Ver docs/NOTIFICACIONES_PUSH.md.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.googleServices.get().pluginId)
} else {
    logger.warn("EcoVolt: falta androidApp/google-services.json; las notificaciones push estarán desactivadas.")
}

// Dirección del backend Ktor (el que reenvía a la API PHP). Es fija: la app no permite cambiarla.
// Se escribe en gradle.properties (en esta carpeta del proyecto):
//   ecovolt.urlServidor     versión final; tiene que ser HTTPS o no se compila
//   ecovolt.urlDesarrollo   versión de desarrollo; por defecto la computadora vista desde el emulador.
//                           Para probar en un celular, la IP de la computadora: http://192.168.1.50:3000
fun propiedad(nombre: String): String =
    providers.gradleProperty(nombre).orNull?.trim()?.trimEnd('/').orEmpty()
val urlServidor: String = propiedad("ecovolt.urlServidor")
val urlDesarrollo: String = propiedad("ecovolt.urlDesarrollo").ifEmpty { "http://10.0.2.2:3000" }

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    // Inyección de dependencias (el módulo de Android se arranca en EcoVoltApp)
    implementation(libs.koin.android)
    // Recordatorios programados en el teléfono (RecordatoriosWorker)
    implementation(libs.work.runtime.ktx)
    // OCR en el celular (sin internet): reconoce el número del medidor en la foto
    implementation(libs.mlkit.text.recognition)
    // Notificaciones push con Firebase Cloud Messaging (las versiones las fija el BoM)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.installations)
    // Inicio de sesión con Google (Credential Manager + Sign in with Google)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServices)
    implementation(libs.googleid)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.ecovolt.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.ecovolt.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        // Dirección del backend Ktor: ver urlServidor y urlDesarrollo arriba
        debug {
            buildConfigField("String", "URL_SERVIDOR", "\"$urlDesarrollo\"")
        }
        release {
            buildConfigField("String", "URL_SERVIDOR", "\"$urlServidor\"")
            // Firmada con la llave de depuración de esta computadora (%USERPROFILE%\.android\debug.keystore):
            // su SHA-1 ya está registrada en Google Cloud. Las actualizaciones solo se instalan encima si se
            // firman con esa misma llave: respáldala. Play Store no acepta esta llave.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// La versión final no se arma sin la dirección HTTPS del servidor (ver urlServidor arriba)
tasks.configureEach {
    if (name.endsWith("Release") && (name.startsWith("assemble") || name.startsWith("bundle"))) {
        val url = urlServidor
        doFirst {
            check(url.startsWith("https://")) {
                "Falta la dirección HTTPS del servidor: escribe ecovolt.urlServidor=https://... en gradle.properties"
            }
        }
    }
}
