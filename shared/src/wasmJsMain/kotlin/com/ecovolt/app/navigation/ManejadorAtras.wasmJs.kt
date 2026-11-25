package com.ecovolt.app.navigation

import androidx.compose.runtime.Composable

// En la web no hay botón físico de "atrás": cada pantalla ya tiene su flecha para regresar.
@Composable
actual fun ManejadorAtras(habilitado: Boolean, alPresionar: () -> Unit) = Unit
