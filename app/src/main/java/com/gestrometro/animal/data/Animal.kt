package com.gestrometro.animal.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Animal registrado en el rebaño. Todas las fechas son timestamps (ms) al inicio del día local. */
@Entity(tableName = "animales")
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val areteIdNombre: String,
    val nombre: String? = null,
    val especie: String,
    val fechaMonta: Long,
    val fechaProbableParto: Long,
    val tipoServicio: String = TIPO_NO_ESPECIFICADO,
    val corralNumero: String? = null,
    val peso: Double? = null,
    val condicionCorporal: Int? = null,
    val fotoUri: String? = null,
    val notas: String? = null,
    val etiquetas: String? = null,
    val complicaciones: String? = null,
    /** true = en gestación (activo); false = parida. */
    val estadoGestacion: Boolean = true,
    val recordatorioActivo: Boolean = true,
    val diasAnticipacionRecordatorio: Int = 5,
    val fechaRegistro: Long = 0
) {
    /** Texto para mostrar: "Arete · Nombre" o solo el arete. */
    val titulo: String
        get() = if (nombre.isNullOrBlank()) areteIdNombre else "$areteIdNombre · $nombre"

    companion object {
        const val TIPO_INSEMINACION = "Inseminación Artificial"
        const val TIPO_MONTA = "Monta Natural"
        const val TIPO_NO_ESPECIFICADO = "No especificado"
        val TIPOS_SERVICIO = listOf(TIPO_INSEMINACION, TIPO_MONTA, TIPO_NO_ESPECIFICADO)
    }
}
