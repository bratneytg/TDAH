package app.chispa

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class IdeaReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmScheduler.ACTION_SLOT ->
                IdeaEngine.onSlotFired(context, intent.getIntExtra(AlarmScheduler.EXTRA_SLOT, -1))

            Notifier.ACTION_SAVE -> {
                val id = intent.getStringExtra(Notifier.EXTRA_IDEA_ID) ?: return
                val saved = IdeaStore.get(context).setSaved(id, true)
                // Vuelve a pintar la notificación ya como «Guardada».
                if (saved != null) Notifier.showIdea(context, saved)
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                Notifier.ensureChannel(context)
                AlarmScheduler.scheduleAll(context)
                // Si el móvil estuvo apagado a la hora de alguna idea, avisa ahora de las que faltan.
                IdeaEngine.catchUp(context, notify = true)
            }

            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            -> AlarmScheduler.scheduleAll(context)
        }
    }
}
