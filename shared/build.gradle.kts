import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)   // ← nuevo
}

kotlin {
    
    android {
       namespace = "com.ecovolt.app.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
    
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    
    // Versión web (WebAssembly). La página que la abre está en el módulo webApp.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            // Las pruebas de commonTest ya corren en Android; así `build` no pide un Chrome instalado
            testTask { enabled = false }
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.ktor.client.okhttp)
            // BackHandler: el botón "atrás" de Android regresa a la pantalla anterior de la app
            implementation(libs.androidx.activity.compose)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.ktor.client.core)                      // ← nuevo
            implementation(libs.ktor.client.content.negotiation)       // ← nuevo
            implementation(libs.ktor.serialization.kotlinx.json)       // ← nuevo
            implementation(libs.kotlinx.serialization.json)            // ← nuevo
        }
        wasmJsMain.dependencies {
            // Motor HTTP del navegador (fetch) para Ktor
            implementation(libs.ktor.client.js)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Recursos compartidos (la fuente Nunito en composeResources/font).
// Se fija el paquete de la clase Res para importarla siempre igual: com.ecovolt.app.resources.Res
compose.resources {
    packageOfResClass = "com.ecovolt.app.resources"
}