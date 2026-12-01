package io.appfactory.loomtag

import android.app.Application
import io.appfactory.loomtag.platform.LaundryTimerNotificationHelper

class LoomTagApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        LaundryTimerNotificationHelper.ensureChannel(this)
    }

    override fun onTerminate() {
        container.ocrEngine.close()
        super.onTerminate()
    }
}
