package com.stellarorion.strategy.network

import com.stellarorion.strategy.domain.model.RaceId
import kotlinx.serialization.Serializable

/** A directly-hosted Orion room found on the local network (NSD/mDNS/UDP). */
@Serializable
data class DiscoveredHost(
    val serviceName: String,
    val hostIp: String,
    val port: Int
)

@Serializable
enum class NetMsgType {
    HELLO,
    LOBBY_STATE,
    CHAT,
    START_CAMPAIGN,
    TURN_COMMIT,
    STATE_SYNC,
    RELAY_JOIN,
    RESYNC_REQUEST,
    INVITATION,
    ERROR
}

/** Roadmap release-security: multiplayer wire protocol version (breaking changes bump this). */
const val MP_PROTOCOL_VERSION = 3

@Serializable
data class NetPlayerInfo(
    val playerId: String,
    val name: String,
    val raceId: RaceId = RaceId.TERRAN,
    val ready: Boolean = false,
    val platform: String = "Android"
)

@Serializable
data class NetLobbySnapshot(
    val roomName: String,
    val players: List<NetPlayerInfo> = emptyList(),
    val hostIp: String = "",
    val port: Int = 49490
)

@Serializable
data class NetEnvelope(
    val type: NetMsgType,
    val protocolVersion: Int = MP_PROTOCOL_VERSION,
    val senderId: String = "",
    val senderName: String = "",
    val payload: String = "",
    val turn: Int = 1,
    /** Player currently allowed to commit the next turn (round-robin turn token). */
    val activePlayerId: String = "",
    /** Human empire id assigned to the receiving peer (network hotseat seat). */
    val assignedEmpireId: String = "",
    val checksum: String = ""
)

/** Payload for [NetMsgType.RELAY_JOIN] sent by clients to a dedicated relay server. */
@Serializable
data class NetRoomJoin(
    val roomCode: String,
    val player: NetPlayerInfo
)

/**
 * Deterministic CRC32 checksum over the serialized GameState payload.
 * Guards against truncated or divergent state transmissions.
 */
object NetChecksum {
    fun of(payload: String): String {
        val crc = java.util.zip.CRC32()
        val bytes = payload.toByteArray(Charsets.UTF_8)
        crc.update(bytes, 0, bytes.size)
        return java.lang.Long.toHexString(crc.value).padStart(8, '0')
    }
}
