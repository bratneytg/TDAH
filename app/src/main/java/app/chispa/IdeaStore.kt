package app.chispa

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * Guarda las ideas generadas (y cuáles has guardado) en SharedPreferences como JSON.
 * Es un singleton: la app, el receptor de alarmas y las notificaciones comparten el mismo estado.
 */
class IdeaStore private constructor(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _ideas = MutableStateFlow(load())
    val ideas: StateFlow<List<Idea>> = _ideas.asStateFlow()

    /** Devuelve la idea de ese día y hueco; si no existía la crea. El Boolean indica si se acaba de crear. */
    @Synchronized
    fun ensure(dayKey: String, slot: Slot): Pair<Idea, Boolean> {
        val id = "$dayKey-s${slot.index}"
        val existing = _ideas.value.firstOrNull { it.id == id }
        if (existing != null) return existing to false

        val seeds = if (slot.kind == Kind.DIGITAL) IdeaBank.digital else IdeaBank.diverse
        val twists = if (slot.kind == Kind.DIGITAL) IdeaBank.digitalTwists else IdeaBank.diverseTwists
        val seed = seeds[nextSeedIndex(slot.kind, seeds.size)]
        val idea = Idea(
            id = id,
            dayKey = dayKey,
            slot = slot.index,
            kind = slot.kind,
            title = seed.title,
            format = seed.format,
            pitch = seed.pitch,
            problem = seed.problem,
            money = seed.money,
            firstStep = seed.firstStep,
            effort = seed.effort,
            twist = twists.random(),
            createdAt = System.currentTimeMillis(),
        )
        persist(trim(_ideas.value + idea))
        return idea to true
    }

    @Synchronized
    fun setSaved(id: String, saved: Boolean): Idea? {
        val current = _ideas.value
        val target = current.firstOrNull { it.id == id } ?: return null
        val updated = target.copy(saved = saved, savedAt = if (saved) System.currentTimeMillis() else 0L)
        persist(current.map { if (it.id == id) updated else it })
        return updated
    }

    @Synchronized
    fun markNotified(id: String) {
        val current = _ideas.value
        if (current.none { it.id == id && !it.notified }) return
        persist(current.map { if (it.id == id) it.copy(notified = true) else it })
    }

    fun find(id: String): Idea? = _ideas.value.firstOrNull { it.id == id }

    /** Baraja de ideas: se recorre entera antes de repetir ninguna. */
    private fun nextSeedIndex(kind: Kind, size: Int): Int {
        val key = "bag_${kind.name}"
        val stored = runCatching { JSONArray(prefs.getString(key, "[]")) }.getOrDefault(JSONArray())
        val bag = ArrayList<Int>()
        for (i in 0 until stored.length()) {
            val n = stored.optInt(i, -1)
            if (n in 0 until size) bag.add(n)
        }
        if (bag.isEmpty()) bag.addAll((0 until size).shuffled())
        val next = bag.removeAt(0)
        prefs.edit().putString(key, JSONArray(bag).toString()).commit()
        return next
    }

    private fun load(): List<Idea> {
        val raw = prefs.getString(KEY_IDEAS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching { Idea.fromJson(arr.getJSONObject(i)) }.getOrNull()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persist(list: List<Idea>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_IDEAS, arr.toString()).commit()
        _ideas.value = list
    }

    /** Mantiene el historial acotado, pero nunca borra las ideas guardadas. */
    private fun trim(list: List<Idea>): List<Idea> {
        if (list.size <= MAX_HISTORY) return list
        var toDrop = list.size - MAX_HISTORY
        val sorted = list.sortedBy { it.createdAt }
        val drop = HashSet<String>()
        for (idea in sorted) {
            if (toDrop == 0) break
            if (!idea.saved) {
                drop.add(idea.id)
                toDrop--
            }
        }
        return list.filter { it.id !in drop }
    }

    companion object {
        private const val PREFS = "chispa"
        private const val KEY_IDEAS = "ideas"
        private const val MAX_HISTORY = 300

        @Volatile
        private var instance: IdeaStore? = null

        fun get(context: Context): IdeaStore =
            instance ?: synchronized(this) {
                instance ?: IdeaStore(context.applicationContext).also { instance = it }
            }
    }
}
