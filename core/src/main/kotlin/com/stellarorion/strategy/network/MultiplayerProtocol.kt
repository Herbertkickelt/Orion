package com.stellarorion.strategy.network

import com.stellarorion.strategy.domain.model.RaceId
import kotlinx.serialization.Serializable

@Serializable
enum class NetMsgType {
    HELLO,
    LOBBY_STATE,
    CHAT,
    START_CAMPAIGN,
    TURN_COMMIT,
    STATE_SYNC,
    ERROR
}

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
    val senderId: String = "",
    val senderName: String = "",
    val payload: String = "",
    val turn: Int = 1,
    val checksum: String = ""
)
