package com.ecovolt.app.data.local

import android.content.Context

// Ajustes del teléfono en SharedPreferences (privado de la app)
class SharedPrefsAjustesStorage(context: Context) : AjustesStorage {

    private val prefs = context.getSharedPreferences("ecovolt_ajustes", Context.MODE_PRIVATE)

    override fun leer(clave: String): String? = prefs.getString(clave, null)

    override fun guardar(clave: String, valor: String?) {
        prefs.edit().apply { if (valor == null) remove(clave) else putString(clave, valor) }.apply()
    }
}
