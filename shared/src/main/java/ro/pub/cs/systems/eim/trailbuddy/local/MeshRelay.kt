package ro.pub.cs.systems.eim.trailbuddy.local

class MeshRelay(
    private val myId: String,
    private val seenCapacity: Int = 500,
    private val carryCapacity: Int = 50,
    private val carryMs: Long = LocalProtocol.CARRY_MS,
) {
    private val seen = LinkedHashSet<String>()
    private val carried = ArrayDeque<Pair<LocalMessage, Long>>()

    @Synchronized
    fun accept(origin: String, id: Long): Boolean {
        if (origin == myId) return false
        return markSeen(origin, id)
    }

    @Synchronized
    fun markSeen(origin: String, id: Long): Boolean {
        if (!seen.add("$origin:$id")) return false
        while (seen.size > seenCapacity) seen.remove(seen.first())
        return true
    }

    fun forwardCopy(message: LocalMessage): LocalMessage? = when (message) {
        is LocalMessage.Chat -> if (message.ttl > 1) message.copy(ttl = message.ttl - 1, hops = message.hops + 1) else null
        is LocalMessage.Sos -> if (message.ttl > 1) message.copy(ttl = message.ttl - 1, hops = message.hops + 1) else null
        is LocalMessage.SosCancel -> if (message.ttl > 1) message.copy(ttl = message.ttl - 1, hops = message.hops + 1) else null
        else -> null
    }

    @Synchronized
    fun carry(message: LocalMessage, nowMs: Long) {
        carried.addLast(message to nowMs)
        prune(nowMs)
        while (carried.size > carryCapacity) carried.removeFirst()
    }

    @Synchronized
    fun carried(nowMs: Long): List<LocalMessage> {
        prune(nowMs)
        return carried.map { it.first }
    }

    private fun prune(nowMs: Long) {
        while (carried.isNotEmpty() && nowMs - carried.first().second > carryMs) carried.removeFirst()
    }
}
