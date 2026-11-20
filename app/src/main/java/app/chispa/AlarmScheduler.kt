package app.chispa

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

/** Programa una alarma exacta para cada hueco (9:00, 14:00, 19:00 y 22:00). */
object AlarmScheduler {
    const val ACTION_SLOT = "app.chispa.action.SLOT"
    const val EXTRA_SLOT = "slot"

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun scheduleAll(context: Context) {
        Schedule.slots.forEach { schedule(context, it) }
    }

    /** Programa la próxima ocurrencia de [slot] posterior a [after]. */
    fun schedule(context: Context, slot: Slot, after: ZonedDateTime = ZonedDateTime.now()) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMillis = Schedule.nextTrigger(slot, after).toInstant().toEpochMilli()
        val pi = pendingIntent(context, slot)
        try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun pendingIntent(context: Context, slot: Slot): PendingIntent {
        val intent = Intent(context, IdeaReceiver::class.java)
            .setAction(ACTION_SLOT)
            .putExtra(EXTRA_SLOT, slot.index)
        return PendingIntent.getBroadcast(
            context,
            slot.index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
