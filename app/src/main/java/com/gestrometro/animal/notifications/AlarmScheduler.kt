package com.gestrometro.animal.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.domain.aFecha
import java.time.LocalTime
import java.time.ZoneId

/** Programa con AlarmManager el aviso de parto a las 08:00 de (fecha probable − días de anticipación). */
object AlarmScheduler {

    const val EXTRA_ANIMAL_ID = "animal_id"
    private val HORA_AVISO: LocalTime = LocalTime.of(8, 0)

    /** Momento exacto (ms) en que debe sonar el aviso de este animal. */
    fun momentoAviso(animal: Animal): Long =
        animal.fechaProbableParto.aFecha()
            .minusDays(animal.diasAnticipacionRecordatorio.toLong())
            .atTime(HORA_AVISO)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun pendingIntent(context: Context, id: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, PartoAlarmReceiver::class.java).putExtra(EXTRA_ANIMAL_ID, id)
        return PendingIntent.getBroadcast(context, id.toInt(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    /**
     * @param avisarSiYaPaso si la hora del aviso ya pasó pero el parto aún no ocurrió, avisa en segundos
     * (se usa al guardar o activar el recordatorio; nunca al reprogramar tras un reinicio).
     */
    fun programar(context: Context, animal: Animal, avisarSiYaPaso: Boolean = false) {
        cancelar(context, animal.id)
        if (!animal.estadoGestacion || !animal.recordatorioActivo) return

        val ahora = System.currentTimeMillis()
        var momento = momentoAviso(animal)
        if (momento <= ahora) {
            val partoVigente = !animal.fechaProbableParto.aFecha().isBefore(java.time.LocalDate.now())
            if (avisarSiYaPaso && partoVigente) momento = ahora + 5_000 else return
        }

        val pi = pendingIntent(context, animal.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val alarmas = context.getSystemService(AlarmManager::class.java)
        try {
            val exactaPermitida = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmas.canScheduleExactAlarms()
            if (exactaPermitida) {
                alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pi)
            } else {
                alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pi)
            }
        } catch (e: SecurityException) {
            alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pi)
        }
    }

    fun cancelar(context: Context, id: Long) {
        val pi = pendingIntent(context, id, PendingIntent.FLAG_NO_CREATE) ?: return
        context.getSystemService(AlarmManager::class.java).cancel(pi)
        pi.cancel()
    }

    fun reprogramarTodas(context: Context, animales: List<Animal>) {
        animales.forEach { programar(context, it) }
    }
}
