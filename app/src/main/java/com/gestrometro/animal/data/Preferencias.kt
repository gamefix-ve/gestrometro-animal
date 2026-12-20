package com.gestrometro.animal.data

import android.content.Context

/** Ajustes simples guardados en el teléfono (SharedPreferences). */
object Preferencias {
    private const val ARCHIVO = "ajustes"
    private const val K_DIAS = "dias_anticipacion"
    private const val K_COLOR = "color_tema"
    const val DIAS_POR_DEFECTO = 5

    fun diasAnticipacion(context: Context): Int =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getInt(K_DIAS, DIAS_POR_DEFECTO)

    /** Color elegido por el usuario (ARGB). `null` = verde predeterminado. */
    fun colorTema(context: Context): Int? {
        val p = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        return if (p.contains(K_COLOR)) p.getInt(K_COLOR, 0) else null
    }

    fun guardarColorTema(context: Context, color: Int?) {
        val e = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit()
        if (color == null) e.remove(K_COLOR) else e.putInt(K_COLOR, color)
        e.apply()
    }

    fun guardarDiasAnticipacion(context: Context, dias: Int) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putInt(K_DIAS, dias).apply()
    }
}
