plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.googleServices) apply false
}
// Versión web (Kotlin/Wasm): Kotlin guarda una copia del archivo de bloqueo de las herramientas web
// (yarn.lock o package-lock.json de webpack, etc.) en kotlin-js-store/. En algunas computadoras con
// Windows ese archivo no se genera y las tareas que lo copian fallan ("... which doesn't exist").
// Solo sirven para fijar versiones de paquetes npm; la web compila y corre sin ellas.
val tareasDeBloqueo = Regex("kotlin(Wasm|Js)?(Store|Restore|Upgrade)(Yarn|Package)Lock")
tasks.matching { tareasDeBloqueo.matches(it.name) }.configureEach {
    enabled = false
}
