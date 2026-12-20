package com.gestrometro.animal.data

import android.content.Context

/** Ajustes simples guardados en el teléfono (SharedPreferences). */
object Preferencias {
    private const val ARCHIVO = "ajustes"
    private const val K_DIAS = "dias_anticipacion"
    const val DIAS_POR_DEFECTO = 5

    fun diasAnticipacion(context: Context): Int =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getInt(K_DIAS, DIAS_POR_DEFECTO)

    fun guardarDiasAnticipacion(context: Context, dias: Int) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putInt(K_DIAS, dias).apply()
    }
}
