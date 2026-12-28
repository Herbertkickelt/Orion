package com.stellarorion.strategy.network.table

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.GameSettings
import com.stellarorion.strategy.domain.model.GameState
import com.stellarorion.strategy.domain.model.RaceId
import com.stellarorion.strategy.domain.order.Order
import com.stellarorion.strategy.domain.view.GuestSeat
import com.stellarorion.strategy.domain.view.Seat
import com.stellarorion.strategy.domain.view.SeatProjector
import com.stellarorion.strategy.network.GuestFrame
import com.stellarorion.strategy.network.HostFrame
import com.stellarorion.strategy.network.HostPhase
import com.stellarorion.strategy.network.LobbyPlayer
import com.stellarorion.strategy.network.GuestPhase
import com.stellarorion.strategy.network.PlayerProfile
import com.stellarorion.strategy.network.TableChat
import com.stellarorion.strategy.network.TableWire
import com.stellarorion.strategy.network.WireResult
import com.stellarorion.strategy.network.transport.Packet
import com.stellarorion.strategy.network.validChat
import kotlinx.serialization.json.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ProtocolException

class TableWireTest {
    @Test
    fun guestFramesRejectLegacyStateWrongVersionUnknownFieldsWrongPhaseAndKindMismatch() {
        val legacy = TableWire.json.encodeToString(GameState.serializer(), GameState()).toByteArray()
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(Packet(TableWire.SUBMIT, legacy), GuestPhase.PLAYING, direct = true)
        }
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(
                Packet(TableWire.PONG, """{"kind":"pong","version":2}""".toByteArray()),
                GuestPhase.LOBBY,
                direct = true
            )
        }
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(
                Packet(TableWire.PONG, """{"kind":"pong","version":3,"sender":"two"}""".toByteArray()),
                GuestPhase.LOBBY,
                direct = true
            )
        }
        val submit = TableWire.guest(GuestFrame.Submit(1, 1, Order.EndStrategyTurn))
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(submit, GuestPhase.PREAUTH, direct = true)
        }
        val pong = TableWire.guest(GuestFrame.Pong())
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(Packet(TableWire.SUBMIT, pong.body), GuestPhase.PLAYING, direct = true)
        }
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeGuest(Packet(99, byteArrayOf(1)), GuestPhase.PLAYING, direct = true)
        }
    }

    @Test
    fun everyFrameRequiresAnExplicitVersionThreeIncludingThePresentationBeforeAdmission() {
        fun check(packet: Packet, decode: (Packet) -> Unit) {
            val body = TableWire.json.parseToJsonElement(packet.body.decodeToString()).jsonObject
            assertEquals(JsonPrimitive(3), body["version"])
            decode(packet)
            for (version in listOf(null, 2, 4)) {
                val changed = if (version == null) body - "version" else body + ("version" to JsonPrimitive(version))
                val altered = Packet(packet.kind, JsonObject(changed).toString().toByteArray(), packet.route)
                assertThrows("Frame ${packet.kind} accepted version $version", ProtocolException::class.java) { decode(altered) }
            }
        }
        val profile = PlayerProfile("Guest", RaceId.TERRAN)
        val guests = listOf(
            GuestFrame.Present(ByteArray(32), profile) to GuestPhase.PREAUTH,
            GuestFrame.Submit(1, 1, Order.EndStrategyTurn) to GuestPhase.PLAYING,
            GuestFrame.Chat("Hello") to GuestPhase.LOBBY,
            GuestFrame.Pong() to GuestPhase.PENDING
        )
        for ((frame, phase) in guests) check(TableWire.guest(frame)) { TableWire.decodeGuest(it, phase, direct = true) }
        val world = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 0), EngineRuntime.seeded(31))
        val view = SeatProjector.project(world, Seat.HOST, mapOf(Seat.HOST to world.playerEmpireId), emptyMap())
        val hosts = listOf(
            HostFrame.Admitted(GuestSeat.TWO) to HostPhase.AWAITING,
            HostFrame.Lobby("Table", listOf(LobbyPlayer(Seat.HOST, profile))) to HostPhase.ADMITTED,
            HostFrame.Position(1, view) to HostPhase.ADMITTED,
            HostFrame.Reply(1, WireResult.Accepted(1, null), 1, view) to HostPhase.PLAYING,
            HostFrame.Chat(TableChat(Seat.TWO, profile.name, "Hello")) to HostPhase.PLAYING,
            HostFrame.Closed() to HostPhase.AWAITING,
            HostFrame.Ping() to HostPhase.AWAITING
        )
        for ((frame, phase) in hosts) check(TableWire.host(frame)) { TableWire.decodeHost(it, phase, direct = true) }
    }

    @Test
    fun hostFramesRejectLobbyAfterPlayBegins() {
        val lobby = TableWire.host(HostFrame.Lobby(
            "Orion",
            listOf(LobbyPlayer(Seat.HOST, PlayerProfile("Host", RaceId.TERRAN)))
        ))
        assertThrows(ProtocolException::class.java) {
            TableWire.decodeHost(lobby, HostPhase.PLAYING, direct = true)
        }
    }

    @Test
    fun profilesAndChatEnforcePrintableBoundsAndUtf8Bytes() {
        assertThrows(IllegalArgumentException::class.java) { PlayerProfile(" ", RaceId.TERRAN) }
        assertThrows(IllegalArgumentException::class.java) { PlayerProfile("bad\nname", RaceId.TERRAN) }
        assertThrows(IllegalArgumentException::class.java) { PlayerProfile("Custom", RaceId.CUSTOM) }
        assertThrows(IllegalArgumentException::class.java) { PlayerProfile("x".repeat(49), RaceId.TERRAN) }
        assertTrue(validChat("é".repeat(128)))
        assertFalse(validChat("é".repeat(129)))
        assertFalse(validChat("line\nbreak"))
        assertFalse(validChat(" "))
    }
}
