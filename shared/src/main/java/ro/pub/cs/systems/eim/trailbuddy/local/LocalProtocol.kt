package ro.pub.cs.systems.eim.trailbuddy.local

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

// Mesajele dintre telefoanele din grupul local; pe socket fiecare mesaj e o linie JSON.
@Serializable
sealed interface LocalMessage {
    // primul mesaj dupa conectare: cine sunt (id-ul e unic pe instalare)
    @Serializable
    @SerialName("hello")
    data class Hello(val peerId: String, val name: String) : LocalMessage

    // Mesajele de mai jos trec din telefon in telefon (mesh): origin = cine l-a scris,
    // ttl = cate telefoane il mai pot da mai departe, hops = prin cate telefoane a trecut deja.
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

    // confirmarea primirii unui Chat sau Sos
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
    // tipul serviciului anuntat prin NSD (mDNS), ca la laboratorul 9
    const val SERVICE_TYPE = "_trailbuddy._tcp."

    // portul fix pe care asculta ServerSocket-ul fiecarui telefon
    const val PORT = 47821

    // un mesaj trece prin cel mult atatea telefoane, ca sa nu circule la nesfarsit
    const val DEFAULT_TTL = 6

    // cat timp tine un telefon mesajele ca sa le dea celor pe care ii intalneste mai tarziu
    const val CARRY_MS = 2 * 60 * 60 * 1000L

    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val serializer: KSerializer<LocalMessage> = serializer()

    fun encode(message: LocalMessage): String = json.encodeToString(serializer, message)

    fun decode(line: String): LocalMessage? = runCatching { json.decodeFromString(serializer, line.trim()) }.getOrNull()

    // un mesaj = o linie, deci textul nu are voie sa contina rupturi de rand
    fun cleanText(text: String, maxLength: Int = 500): String? {
        val collapsed = text.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return null
        return collapsed.take(maxLength)
    }
}
