import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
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
    
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.ktor.client.okhttp)
            // BackHandler: el botón "atrás" de Android regresa a la pantalla anterior de la app
            implementation(libs.androidx.activity.compose)
            // Base local (cola sin conexión): SQLite de Android
            implementation(libs.sqldelight.android.driver)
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
            implementation(libs.ktor.client.core)                    
            implementation(libs.ktor.client.content.negotiation)     
            implementation(libs.ktor.serialization.kotlinx.json)     
            implementation(libs.kotlinx.serialization.json)
            // Inyección de dependencias: repositorios y clientes de red (ver di/Modulos.kt)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            // Cola sin conexión (lecturas y reportes pendientes de envío), ver sqldelight/
            implementation(libs.sqldelight.coroutines)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Base local del teléfono (M5): lecturas y reportes pendientes de envío.
// Las tablas están en src/commonMain/sqldelight/com/ecovolt/app/db/*.sq
sqldelight {
    databases {
        create("EcoVoltDb") {
            packageName.set("com.ecovolt.app.db")
        }
    }
}

// Recursos compartidos (la fuente Nunito en composeResources/font).
// Se fija el paquete de la clase Res para importarla siempre igual: com.ecovolt.app.resources.Res
compose.resources {
    packageOfResClass = "com.ecovolt.app.resources"
}