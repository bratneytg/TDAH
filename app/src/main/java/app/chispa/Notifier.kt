package app.chispa

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Notifier {
    const val CHANNEL_ID = "ideas"
    const val ACTION_SAVE = "app.chispa.action.SAVE"
    const val EXTRA_IDEA_ID = "idea_id"

    private const val NOTIF_BASE = 2000
    private const val NOTIF_TEST = 9000
    private const val BRAND_COLOR = 0xFF5B5BD6.toInt()

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "Ideas nuevas", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Aviso cuando hay una nueva idea de negocio disponible"
        }
        nm.createNotificationChannel(channel)
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Permiso concedido y notificaciones no silenciadas en los ajustes del sistema. */
    fun canNotify(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showIdea(context: Context, idea: Idea) {
        if (!canNotify(context)) return
        ensureChannel(context)

        val slotLabel = Schedule.slots.getOrNull(idea.slot)?.label ?: ""
        val kindLabel = if (idea.kind == Kind.DIGITAL) "Idea app/web" else "Idea diversa"
        val subText = if (idea.saved) "$kindLabel · $slotLabel · Guardada ✓" else "$kindLabel · $slotLabel"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_IDEA_ID, idea.id)
        }
        val openPi = PendingIntent.getActivity(
            context, 100 + idea.slot, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(idea.title)
            .setContentText(idea.pitch)
            .setStyle(NotificationCompat.BigTextStyle().bigText(idea.pitch + "\n\nPrimer paso: " + idea.firstStep))
            .setSubText(subText)
            .setColor(BRAND_COLOR)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            // Al actualizar tras pulsar «Guardar» no debe volver a sonar.
            .setOnlyAlertOnce(idea.saved)
            .setContentIntent(openPi)

        if (!idea.saved) {
            val saveIntent = Intent(context, IdeaReceiver::class.java)
                .setAction(ACTION_SAVE)
                .putExtra(EXTRA_IDEA_ID, idea.id)
            val savePi = PendingIntent.getBroadcast(
                context, 200 + idea.slot, saveIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Guardar idea", savePi)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_BASE + idea.slot, builder.build())
        } catch (e: SecurityException) {
            // Sin permiso: no hay nada más que hacer.
        }
    }

    fun showTest(context: Context) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val openPi = PendingIntent.getActivity(
            context, 99, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "Así te avisaré cuando haya una idea nueva: a las 9:00, 14:00, 19:00 y 22:00."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Chispa funciona ✨")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(BRAND_COLOR)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_TEST, notification)
        } catch (e: SecurityException) {
            // Sin permiso: no hay nada más que hacer.
        }
    }
}
