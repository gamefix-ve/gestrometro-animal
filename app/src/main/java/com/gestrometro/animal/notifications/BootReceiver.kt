package com.gestrometro.animal.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gestrometro.animal.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Tras reiniciar el teléfono (o actualizar la app) las alarmas se pierden: aquí se vuelven a programar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activos = AppDatabase.get(context).animalDao().obtenerConRecordatorioActivo()
                AlarmScheduler.reprogramarTodas(context, activos)
            } finally {
                pendiente.finish()
            }
        }
    }
}
