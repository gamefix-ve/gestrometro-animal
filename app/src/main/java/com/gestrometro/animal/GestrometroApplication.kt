package com.gestrometro.animal

import android.app.Application
import com.gestrometro.animal.notifications.Notifier

class GestrometroApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.crearCanal(this)
    }
}
