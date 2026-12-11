package ro.pub.cs.systems.eim.trailbuddy.watch

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import java.util.UUID

@Serializable
sealed interface WatchMessage {
    @Serializable
    @SerialName("hike_state")
    data class HikeState(

        val status: String,
        val accumulatedMs: Long,

        val runningSinceEpochMs: Long?,
        val distanceMeters: Double,
        val elevationGainMeters: Double,
    ) : WatchMessage

    @Serializable
    @SerialName("command")
    data class Command(val action: String) : WatchMessage {
        companion object {
            const val PAUSE = "PAUSE"
            const val RESUME = "RESUME"
            const val STOP = "STOP"
        }
    }

    @Serializable
    @SerialName("ping")
    data class Ping(val timestamp: Long) : WatchMessage

    // telefon -> ceas: mesaj text afisat pe ceas, cu vibratie
    @Serializable
    @SerialName("text")
    data class TextMessage(val id: Long, val text: String, val sentAt: Long) : WatchMessage

    // ceas -> telefon: raspuns rapid ales pe ceas (code = QuickReplyCode)
    @Serializable
    @SerialName("quick_reply")
    data class QuickReply(val id: Long, val code: String, val text: String, val sentAt: Long) : WatchMessage

    // confirmarea ca un TextMessage / QuickReply a ajuns
    @Serializable
    @SerialName("ack")
    data class Ack(val id: Long) : WatchMessage

    // ceas -> telefon: SOS confirmat pe ceas dupa numaratoare
    @Serializable
    @SerialName("sos")
    data class Sos(val sentAt: Long) : WatchMessage

    // ceas -> telefon: alerta anulata ("Sunt OK")
    @Serializable
    @SerialName("sos_cancel")
    data object SosCancel : WatchMessage
}

object WatchProtocol {
    const val SERVICE_NAME = "TrailBuddyWatchLink"

    val SERVICE_UUID: UUID = UUID.fromString("8f3c2a71-5d4e-4b9a-9c1e-2b7d6f0a4e13")

    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val messageSerializer: KSerializer<WatchMessage> = serializer()

    fun encode(message: WatchMessage): String = json.encodeToString(messageSerializer, message)

    fun decode(line: String): WatchMessage? =
        runCatching { json.decodeFromString(messageSerializer, line.trim()) }.getOrNull()
}
