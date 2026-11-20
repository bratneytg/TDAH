package app.chispa

import android.app.Application

class ChispaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        AlarmScheduler.scheduleAll(this)
    }
}
