package com.gestrometro.animal.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gestrometro.animal.MainActivity
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Notifier {

    const val CANAL_ID = "partos_recordatorios"
    private const val CANAL_NOMBRE = "Alertas de Parto"

    fun crearCanal(context: Context) {
        val canal = NotificationChannel(CANAL_ID, CANAL_NOMBRE, NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos cuando se acerca la fecha probable de parto"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    @SuppressLint("MissingPermission")
    fun mostrarParto(context: Context, animal: Animal) {
        val manager = NotificationManagerCompat.from(context)
        // Sin el permiso POST_NOTIFICATIONS (Android 13+) simplemente no se muestra.
        if (!manager.areNotificationsEnabled()) return
        crearCanal(context)

        val fechaParto = animal.fechaProbableParto.aFecha()
        val dias = ChronoUnit.DAYS.between(LocalDate.now(), fechaParto)
            .toInt().coerceAtLeast(0)
        val texto = "⚠️ Parto cercano: ${animal.titulo} (${animal.especie}) está a unos " +
            "$dias días de su fecha probable de parto (${fechaParto.corto()}). " +
            "Prepara el área de parición."

        val abrir = PendingIntent.getActivity(
            context,
            animal.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Alertas de Parto")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()

        manager.notify(animal.id.toInt(), notificacion)
    }
}
