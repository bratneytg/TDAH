package app.chispa

import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

enum class Kind { DIGITAL, DIVERSE }

/** Un hueco horario del día en el que llega una idea nueva. */
data class Slot(val index: Int, val hour: Int, val minute: Int, val kind: Kind) {
    val label: String get() = String.format(Locale.ROOT, "%02d:%02d", hour, minute)
}

object Schedule {
    /** 9:00, 14:00 y 19:00 -> ideas de app/web. 22:00 -> idea de naturaleza diversa. */
    val slots: List<Slot> = listOf(
        Slot(0, 9, 0, Kind.DIGITAL),
        Slot(1, 14, 0, Kind.DIGITAL),
        Slot(2, 19, 0, Kind.DIGITAL),
        Slot(3, 22, 0, Kind.DIVERSE),
    )

    fun dayKey(date: LocalDate): String = date.toString()

    fun triggerAt(slot: Slot, date: LocalDate, zone: ZoneId): ZonedDateTime =
        date.atTime(slot.hour, slot.minute).atZone(zone)

    /** Próxima vez (estrictamente posterior a [after]) que toca este hueco. */
    fun nextTrigger(slot: Slot, after: ZonedDateTime): ZonedDateTime {
        val today = triggerAt(slot, after.toLocalDate(), after.zone)
        return if (today.isAfter(after)) today else triggerAt(slot, after.toLocalDate().plusDays(1), after.zone)
    }
}

data class Idea(
    val id: String,
    val dayKey: String,
    val slot: Int,
    val kind: Kind,
    val title: String,
    val format: String,
    val pitch: String,
    val problem: String,
    val money: String,
    val firstStep: String,
    val effort: String,
    val twist: String,
    val createdAt: Long,
    val saved: Boolean = false,
    val savedAt: Long = 0L,
    val notified: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("dayKey", dayKey)
        put("slot", slot)
        put("kind", kind.name)
        put("title", title)
        put("format", format)
        put("pitch", pitch)
        put("problem", problem)
        put("money", money)
        put("firstStep", firstStep)
        put("effort", effort)
        put("twist", twist)
        put("createdAt", createdAt)
        put("saved", saved)
        put("savedAt", savedAt)
        put("notified", notified)
    }

    companion object {
        fun fromJson(o: JSONObject): Idea = Idea(
            id = o.getString("id"),
            dayKey = o.getString("dayKey"),
            slot = o.getInt("slot"),
            kind = runCatching { Kind.valueOf(o.optString("kind", "DIGITAL")) }.getOrDefault(Kind.DIGITAL),
            title = o.optString("title"),
            format = o.optString("format"),
            pitch = o.optString("pitch"),
            problem = o.optString("problem"),
            money = o.optString("money"),
            firstStep = o.optString("firstStep"),
            effort = o.optString("effort"),
            twist = o.optString("twist"),
            createdAt = o.optLong("createdAt"),
            saved = o.optBoolean("saved", false),
            savedAt = o.optLong("savedAt", 0L),
            notified = o.optBoolean("notified", false),
        )
    }
}
