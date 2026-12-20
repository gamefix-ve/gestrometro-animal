package com.gestrometro.animal.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gestrometro.animal.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Se ejecuta cuando llega la hora del aviso: muestra la notificación si el animal sigue gestando. */
class PartoAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ANIMAL_ID, -1L)
        if (id < 0) return
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val animal = AppDatabase.get(context).animalDao().obtener(id)
                if (animal != null && animal.estadoGestacion && animal.recordatorioActivo) {
                    Notifier.mostrarParto(context, animal)
                }
            } finally {
                pendiente.finish()
            }
        }
    }
}
