package com.gestrometro.animal.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val LOCALE_ES: Locale = Locale.forLanguageTag("es")

private val FORMATO_LARGO = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", LOCALE_ES)
private val FORMATO_CORTO = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ES)

fun LocalDate.largo(): String = format(FORMATO_LARGO).replaceFirstChar { it.titlecase(LOCALE_ES) }

fun LocalDate.corto(): String = format(FORMATO_CORTO)

/** Timestamp (ms) del inicio del día en la zona horaria del teléfono. */
fun LocalDate.aMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.aFecha(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun textoDias(n: Long): String = if (n == 1L) "1 día" else "$n días"
