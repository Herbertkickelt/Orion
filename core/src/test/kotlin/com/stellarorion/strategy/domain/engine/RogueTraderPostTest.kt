package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 3.10: neutral rogue trader posts sell strategic resources at a 25%
 * discount vs. the galactic market — one deal per empire per post per turn.
 */
class RogueTraderPostTest {

    private fun newGame(): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false)
        )
        engineRandom = Random
        return state
    }

    @Test
    fun `posts are placed deterministically`() {
        val state = newGame()
        val posts = state.systems.filter { it.traderPost != null }
        assertTrue(posts.size >= 3, "expected at least 3 posts, found ${posts.size}")
        posts.forEach { sys ->
            val post = sys.traderPost!!
            assertTrue(GameEngine.MARKET_BASE.containsKey(post.resource), "resource ${post.resource} must be a market resource")
            assertTrue(post.name.isNotBlank() && post.nameDe.isNotBlank(), "post names must not be blank")
            assertTrue(post.buyersThisTurn.isEmpty(), "posts start with empty buyer lists")
            assertTrue(sys.planets.none { it.owner != null }, "no post on a homeworld system (${sys.name})")
            assertTrue(sys.guardian == null, "no post on a guardian-held system (${sys.name})")
        }
    }

    @Test
    fun `buying applies the discount and grants resources`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val postSys = state.systems.first { it.traderPost != null }
        val post = postSys.traderPost!!
        // Make sure the player can actually reach the counter.
        val explored = if (postSys.exploredBy.contains(player.id)) state
        else state.copy(systems = state.systems.map { if (it.id == postSys.id) it.copy(exploredBy = it.exploredBy + player.id) else it })

        val marketCost = GameEngine.marketBuyCost(post.resource, explored.market)
        val cost = (marketCost * 0.75).roundToInt().coerceAtLeast(1)
        val qty = GameEngine.MARKET_BASE.getValue(post.resource).third

        val result = GameEngine.tradeAtRoguePost(explored, player.id, postSys.id)
        assertTrue(result.ok, result.message)

        val after = result.state
        val afterPlayer = after.empires.first { it.isPlayer }
        val afterSys = after.systems.first { it.id == postSys.id }
        assertEquals(player.bc - cost, afterPlayer.bc, "discounted cost is 75% of market price")
        when (post.resource) {
            "alloys" -> assertEquals(player.alloys + qty, afterPlayer.alloys)
            "neutronium" -> assertEquals(player.neutronium + qty, afterPlayer.neutronium)
            "xenon" -> assertEquals(player.xenon + qty, afterPlayer.xenon)
            "antimatter" -> assertEquals(player.antimatter + qty, afterPlayer.antimatter)
        }
        assertTrue(afterSys.traderPost!!.buyersThisTurn.contains(player.id), "player recorded as buyer this turn")
    }

    @Test
    fun `one deal per post per turn`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val postSys = state.systems.first { it.traderPost != null }
        val explored = if (postSys.exploredBy.contains(player.id)) state
        else state.copy(systems = state.systems.map { if (it.id == postSys.id) it.copy(exploredBy = it.exploredBy + player.id) else it })

        val first = GameEngine.tradeAtRoguePost(explored, player.id, postSys.id)
        assertTrue(first.ok, first.message)
        val bcAfterFirst = first.state.empires.first { it.isPlayer }.bc

        val second = GameEngine.tradeAtRoguePost(first.state, player.id, postSys.id)
        assertFalse(second.ok, "second deal at the same post must fail")
        assertEquals(bcAfterFirst, second.state.empires.first { it.isPlayer }.bc, "no BC changes on a rejected deal")
        assertEquals(first.state, second.state, "state unchanged on a rejected deal")
    }

    @Test
    fun `insufficient funds fails gracefully`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val postSys = state.systems.first { it.traderPost != null }
        val explored = if (postSys.exploredBy.contains(player.id)) state
        else state.copy(systems = state.systems.map { if (it.id == postSys.id) it.copy(exploredBy = it.exploredBy + player.id) else it })
        val broke = explored.copy(empires = explored.empires.map { if (it.isPlayer) it.copy(bc = 2) else it })

        val result = GameEngine.tradeAtRoguePost(broke, player.id, postSys.id)
        assertFalse(result.ok, "broke empires cannot trade")
        assertEquals(broke, result.state, "state unchanged when funds are insufficient")
    }

    @Test
    fun `buyers reset on next turn`() {
        var state = newGame()
        val player = state.empires.first { it.isPlayer }
        val postSys = state.systems.first { it.traderPost != null }
        if (!postSys.exploredBy.contains(player.id)) {
            state = state.copy(systems = state.systems.map { if (it.id == postSys.id) it.copy(exploredBy = it.exploredBy + player.id) else it })
        }

        val first = GameEngine.tradeAtRoguePost(state, player.id, postSys.id)
        assertTrue(first.ok, first.message)
        state = first.state
        assertTrue(state.systems.first { it.id == postSys.id }.traderPost!!.buyersThisTurn.contains(player.id))

        state = GameEngine.processNextTurn(state).nextState
        state = state.copy(
            activeEvent = null,
            pendingProposal = null,
            storyArc = state.storyArc.copy(completed = true)
        )
        val resetPost = state.systems.first { it.id == postSys.id }.traderPost
        assertTrue(resetPost != null && resetPost.buyersThisTurn.isEmpty(), "deal slots refresh each turn")

        val again = GameEngine.tradeAtRoguePost(state, player.id, postSys.id)
        assertTrue(again.ok, "a new turn allows a new deal: ${again.message}")
    }

    @Test
    fun `unknown system or no post fails`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val noPostSys = state.systems.first { it.traderPost == null && it.exploredBy.contains(player.id) }

        val noPost = GameEngine.tradeAtRoguePost(state, player.id, noPostSys.id)
        assertFalse(noPost.ok, "systems without a post reject trade")

        val unknown = GameEngine.tradeAtRoguePost(state, player.id, "sys_does_not_exist")
        assertFalse(unknown.ok, "unknown system ids reject trade")
    }

    @Test
    fun `unexplored system blocks trade`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val post = state.systems.first { it.traderPost != null }.traderPost!!
        val unexplored = state.systems.first { !it.exploredBy.contains(player.id) }
        // Inject a post into an unexplored system (no natural one may exist).
        val injected = state.copy(systems = state.systems.map {
            if (it.id == unexplored.id) it.copy(traderPost = post) else it
        })

        val result = GameEngine.tradeAtRoguePost(injected, player.id, unexplored.id)
        assertFalse(result.ok, "unexplored systems block trade")
        assertEquals(injected, result.state, "state unchanged when the system is unexplored")
    }
}
