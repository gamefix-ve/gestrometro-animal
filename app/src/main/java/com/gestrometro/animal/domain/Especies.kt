package com.gestrometro.animal.domain

import java.time.LocalDate

/** Hito veterinario sugerido. [desdeMonta] = días tras la monta; si no, días antes del parto. */
data class Hito(val nombre: String, val dias: Int, val desdeMonta: Boolean) {
    fun fecha(monta: LocalDate, partoPromedio: LocalDate): LocalDate =
        if (desdeMonta) monta.plusDays(dias.toLong()) else partoPromedio.minusDays(dias.toLong())

    fun descripcion(): String =
        if (desdeMonta) "~$dias días tras la monta" else "~$dias días antes del parto"
}

data class PerfilGestacion(
    val id: String,
    val nombre: String,
    val emoji: String,
    val promedio: Int,
    val minimo: Int,
    val maximo: Int,
    val hitos: List<Hito>
)

object Especies {

    const val ID_PERSONALIZADA = "personalizada"

    private fun desde(nombre: String, dias: Int) = Hito(nombre, dias, true)
    private fun antes(nombre: String, dias: Int) = Hito(nombre, dias, false)

    val catalogo: List<PerfilGestacion> = listOf(
        PerfilGestacion(
            "vaca", "Vaca", "🐄", 283, 279, 290,
            listOf(
                desde("Chequeo de preñez (palpación o ecografía)", 45),
                antes("Secado de la vaca", 60),
                antes("Preparto: dieta y vigilancia", 21),
                antes("Pasar al potrero o área de parición", 7)
            )
        ),
        PerfilGestacion(
            "caballo", "Caballo (Yegua)", "🐎", 340, 320, 365,
            listOf(
                desde("Primer chequeo de preñez (ecografía)", 15),
                desde("Segundo chequeo de preñez", 45),
                antes("Vacunación y desparasitación preparto", 30),
                antes("Vigilancia estrecha y área de parto limpia", 14)
            )
        ),
        PerfilGestacion(
            "burra", "Burra", "🐴", 374, 365, 395,
            listOf(
                desde("Primer chequeo de preñez (ecografía)", 15),
                desde("Segundo chequeo de preñez", 45),
                antes("Vacunación y desparasitación preparto", 30),
                antes("Vigilancia estrecha y área de parto limpia", 14)
            )
        ),
        PerfilGestacion(
            "cerda", "Cerda", "🐖", 114, 112, 116,
            listOf(
                desde("Chequeo de preñez (ecografía)", 28),
                antes("Vacunación y desparasitación preparto", 21),
                antes("Pasar a la maternidad limpia y desinfectada", 7)
            )
        ),
        PerfilGestacion(
            "oveja", "Oveja", "🐑", 147, 144, 152,
            listOf(
                desde("Chequeo de preñez (ecografía)", 45),
                antes("Vacunación y refuerzo alimenticio", 30),
                antes("Preparar el área de parición", 7)
            )
        ),
        PerfilGestacion(
            "cabra", "Cabra / Chiva", "🐐", 150, 145, 155,
            listOf(
                desde("Chequeo de preñez (ecografía)", 45),
                antes("Vacunación y refuerzo alimenticio", 30),
                antes("Preparar el área de parición", 7)
            )
        ),
        PerfilGestacion(
            "coneja", "Coneja", "🐇", 31, 28, 35,
            listOf(
                desde("Palpación de preñez", 12),
                antes("Colocar el nidal con material", 3)
            )
        ),
        PerfilGestacion(
            "perra", "Perra", "🐕", 63, 58, 68,
            listOf(
                desde("Ecografía de confirmación", 28),
                desde("Radiografía para contar cachorros", 50),
                antes("Preparar el área de parto", 7)
            )
        ),
        PerfilGestacion(
            "gata", "Gata", "🐈", 65, 60, 70,
            listOf(
                desde("Ecografía de confirmación", 21),
                antes("Preparar el nido tranquilo", 7)
            )
        ),
        PerfilGestacion(
            "hamster", "Hámster", "🐹", 16, 15, 18,
            listOf(
                desde("Separar al macho de la hembra", 1),
                antes("No manipular y dejar material de nido", 3)
            )
        ),
        PerfilGestacion(
            "bufala", "Búfala", "🐃", 310, 300, 320,
            listOf(
                desde("Chequeo de preñez", 60),
                antes("Secado", 60),
                antes("Preparto: dieta y vigilancia", 21)
            )
        ),
        PerfilGestacion(
            "cuy", "Cuy", "🐭", 68, 59, 72,
            listOf(
                desde("Palpación de preñez", 30),
                antes("Preparar el área de parto", 7)
            )
        ),
        PerfilGestacion(
            "alpaca", "Alpaca", "🦙", 345, 335, 360,
            listOf(
                desde("Prueba de receptividad (rechazo al macho)", 14),
                desde("Ecografía de confirmación", 45),
                antes("Vigilancia y área de parto limpia", 14)
            )
        )
    )

    /** Opción para elegir en el selector; los valores reales los pone el usuario. */
    val personalizada = PerfilGestacion(ID_PERSONALIZADA, "Personalizada", "✏️", 0, 0, 0, emptyList())

    val opciones: List<PerfilGestacion> = catalogo + personalizada

    fun porId(id: String): PerfilGestacion = opciones.firstOrNull { it.id == id } ?: catalogo.first()

    fun porNombre(nombre: String): PerfilGestacion? = catalogo.firstOrNull { it.nombre == nombre }

    fun emojiDe(nombre: String): String = porNombre(nombre)?.emoji ?: "🐾"

    /** Hitos genéricos para especies personalizadas, según la duración de su gestación. */
    fun hitosGenericos(promedio: Int): List<Hito> {
        val antesDias = (promedio / 10).coerceIn(1, 21)
        return listOf(
            Hito("Chequeo de preñez", (promedio * 0.4).toInt().coerceAtLeast(1), true),
            Hito("Preparar el área de parto", antesDias, false)
        )
    }

    /** Hitos de un animal registrado (la especie puede ser del catálogo o personalizada). */
    fun hitosDe(nombreEspecie: String, promedio: Int): List<Hito> =
        porNombre(nombreEspecie)?.hitos ?: hitosGenericos(promedio)
}
