import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Versión web de EcoVolt: la misma app de `shared` dibujada en el navegador con WebAssembly.
//   Probar en la computadora:  ./gradlew :webApp:wasmJsBrowserDevelopmentRun   (abre http://localhost:8080)
//   Archivos para publicar:    ./gradlew :webApp:wasmJsBrowserDistribution
//                              → webApp/build/dist/wasmJs/productionExecutable/
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "ecovolt.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
        }
    }
}

// Fuentes de respaldo de la web (emojis y flechas) en composeResources/files
compose.resources {
    packageOfResClass = "com.ecovolt.web.resources"
}
