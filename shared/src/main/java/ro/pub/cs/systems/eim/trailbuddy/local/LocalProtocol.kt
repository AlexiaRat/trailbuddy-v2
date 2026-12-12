package ro.pub.cs.systems.eim.trailbuddy.local

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

@Serializable
sealed interface LocalMessage {
    @Serializable
    @SerialName("hello")
    data class Hello(val peerId: String, val name: String) : LocalMessage

    @Serializable
    @SerialName("chat")
    data class Chat(
        val id: Long,
        val text: String,
        val sentAt: Long,
        val origin: String = "",
        val originName: String = "",
        val ttl: Int = LocalProtocol.DEFAULT_TTL,
        val hops: Int = 0,
    ) : LocalMessage

    @Serializable
    @SerialName("ack")
    data class Ack(val id: Long) : LocalMessage

    @Serializable
    @SerialName("sos")
    data class Sos(
        val id: Long,
        val lat: Double?,
        val lon: Double?,
        val sentAt: Long,
        val origin: String = "",
        val originName: String = "",
        val ttl: Int = LocalProtocol.DEFAULT_TTL,
        val hops: Int = 0,
    ) : LocalMessage

    @Serializable
    @SerialName("sos_cancel")
    data class SosCancel(
        val id: Long,
        val sentAt: Long,
        val origin: String = "",
        val originName: String = "",
        val ttl: Int = LocalProtocol.DEFAULT_TTL,
        val hops: Int = 0,
    ) : LocalMessage
}

object LocalProtocol {
    const val SERVICE_TYPE = "_trailbuddy._tcp."

    const val PORT = 47821

    const val DEFAULT_TTL = 6

    const val CARRY_MS = 2 * 60 * 60 * 1000L

    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val serializer: KSerializer<LocalMessage> = serializer()

    fun encode(message: LocalMessage): String = json.encodeToString(serializer, message)

    fun decode(line: String): LocalMessage? = runCatching { json.decodeFromString(serializer, line.trim()) }.getOrNull()

    fun cleanText(text: String, maxLength: Int = 500): String? {
        val collapsed = text.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return null
        return collapsed.take(maxLength)
    }
}
