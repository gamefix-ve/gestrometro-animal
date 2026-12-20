package com.gestrometro.animal.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Resultado(
    val fechaPromedio: LocalDate,
    val fechaMinima: LocalDate,
    val fechaMaxima: LocalDate,
    val diasRestantes: Long,
    val diaActual: Long,
    val progreso: Float,
    val superaMaximo: Boolean
)

fun calcular(perfil: PerfilGestacion, monta: LocalDate, hoy: LocalDate): Resultado {
    val promedio = monta.plusDays(perfil.promedio.toLong())
    val maxima = monta.plusDays(perfil.maximo.toLong())
    val transcurridos = ChronoUnit.DAYS.between(monta, hoy)
    return Resultado(
        fechaPromedio = promedio,
        fechaMinima = monta.plusDays(perfil.minimo.toLong()),
        fechaMaxima = maxima,
        diasRestantes = ChronoUnit.DAYS.between(hoy, promedio),
        diaActual = transcurridos.coerceAtLeast(0),
        progreso = (transcurridos.toFloat() / perfil.promedio).coerceIn(0f, 1f),
        superaMaximo = hoy.isAfter(maxima)
    )
}
