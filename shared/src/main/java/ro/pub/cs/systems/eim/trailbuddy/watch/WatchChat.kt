package ro.pub.cs.systems.eim.trailbuddy.watch

enum class QuickReplyCode(val label: String) {
    OK("Sunt OK"),
    HELP("Am nevoie de ajutor"),
    RETURNING("Ma intorc"),
    BREAK("Fac o pauza"),
    ;

    companion object {
        fun fromCode(code: String): QuickReplyCode? = entries.firstOrNull { it.name == code }
    }
}

object WatchTexts {
    val PRESETS = listOf("Pauza 10 min", "Ne vedem la cabana", "Bea apa", "Ajung in 15 min", "Mergi mai incet")

    // ecranul ceasului e mic, nu trimitem romane
    const val MAX_LENGTH = 160

    // pe fir un mesaj e o linie, deci rupturile de rand devin spatii
    fun sanitize(text: String): String? {
        val collapsed = text.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return null
        return if (collapsed.length <= MAX_LENGTH) collapsed else collapsed.take(MAX_LENGTH - 1).trimEnd() + "…"
    }
}

enum class ChatDirection { OUT, IN }

data class ChatEntry(
    val id: Long,
    val direction: ChatDirection,
    val text: String,
    val at: Long,
    val delivered: Boolean = false,
)

// ultimele mesaje, cele mai noi primele; apelat si de pe thread-urile Bluetooth, deci sincronizat
class WatchMessageLog(private val capacity: Int = 50) {
    private val entries = ArrayDeque<ChatEntry>()
    private var lastId = 0L

    @Synchronized
    fun nextId(nowMs: Long): Long {
        lastId = maxOf(nowMs, lastId + 1)
        return lastId
    }

    @Synchronized
    fun outgoing(id: Long, text: String, at: Long) = add(ChatEntry(id, ChatDirection.OUT, text, at))

    // acelasi id primit de doua ori (retrimis dupa reconectare) nu se adauga iar
    @Synchronized
    fun incoming(id: Long, text: String, at: Long): ChatEntry? {
        if (entries.any { it.direction == ChatDirection.IN && it.id == id }) return null
        return add(ChatEntry(id, ChatDirection.IN, text, at))
    }

    @Synchronized
    fun markDelivered(id: Long): Boolean {
        val index = entries.indexOfFirst { it.direction == ChatDirection.OUT && it.id == id }
        if (index < 0 || entries[index].delivered) return false
        entries[index] = entries[index].copy(delivered = true)
        return true
    }

    @Synchronized
    fun snapshot(): List<ChatEntry> = entries.toList()

    private fun add(entry: ChatEntry): ChatEntry {
        entries.addFirst(entry)
        while (entries.size > capacity) entries.removeLast()
        return entry
    }
}
