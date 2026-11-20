package app.chispa

import android.content.Context
import java.time.ZonedDateTime

/** Lógica común: crear la idea de cada hueco y avisar de ella. */
object IdeaEngine {

    /** Se ejecuta cuando suena la alarma de un hueco: crea la idea, notifica y programa la siguiente. */
    fun onSlotFired(context: Context, slotIndex: Int) {
        val slot = Schedule.slots.getOrNull(slotIndex) ?: return
        val now = ZonedDateTime.now()
        val (idea, _) = IdeaStore.get(context).ensure(Schedule.dayKey(now.toLocalDate()), slot)
        notifyIfNeeded(context, idea)
        // +30 s evita reprogramar el mismo instante si la alarma saltara unos milisegundos antes.
        AlarmScheduler.schedule(context, slot, now.plusSeconds(30))
    }

    /**
     * Crea las ideas de hoy cuyo hueco ya ha pasado y que todavía no existen
     * (móvil apagado, alarma retrasada...). Con [notify] además avisa de las que no se habían notificado.
     */
    fun catchUp(context: Context, notify: Boolean) {
        val store = IdeaStore.get(context)
        val now = ZonedDateTime.now()
        for (slot in Schedule.slots) {
            val due = !Schedule.triggerAt(slot, now.toLocalDate(), now.zone).isAfter(now)
            if (!due) continue
            val (idea, _) = store.ensure(Schedule.dayKey(now.toLocalDate()), slot)
            if (notify) notifyIfNeeded(context, idea)
        }
    }

    private fun notifyIfNeeded(context: Context, idea: Idea) {
        if (idea.notified) return
        Notifier.showIdea(context, idea)
        IdeaStore.get(context).markNotified(idea.id)
    }
}
