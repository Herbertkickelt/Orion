package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.GameState
import java.security.SecureRandom
import kotlin.random.Random

/**
 * Campaign-owned source of gameplay draws and entity identifiers.
 *
 * A runtime belongs to exactly one campaign. Its draw stream and id source are copyable, so a
 * transition can be attempted on a fork and installed only when the whole attempt is accepted.
 * Saves and imports create a runtime with [forWorld], which reserves every identifier the world
 * already carries. No state here is shared between campaigns or survives as a process global.
 */
class EngineRuntime private constructor(
    private val draws: CopyableRandom,
    private val ids: EntityIdSource
) {
    val random: Random = draws

    /** Opaque identifier for a newly minted entity; [prefix] is a bounded namespace such as "pop". */
    fun entityId(prefix: String): String = ids.next(prefix)

    /** Candidate runtime for one attempted transition. Rejection simply discards it. */
    fun fork(): EngineRuntime = EngineRuntime(draws.copy(), ids.copy())

    companion object {
        fun fresh(): EngineRuntime = live(emptySet())

        fun seeded(seed: Int): EngineRuntime = EngineRuntime(
            CopyableRandom(mix(seed.toLong())),
            EntityIdSource(CopyableRandom(mix(seed.toLong() xor ID_STREAM_SALT)), emptySet())
        )

        fun seeded(seed: Long): EngineRuntime = EngineRuntime(
            CopyableRandom(mix(seed)),
            EntityIdSource(CopyableRandom(mix(seed xor ID_STREAM_SALT)), emptySet())
        )

        /** Runtime for save loading, imports and ledger adoption; existing ids stay unavailable. */
        fun forWorld(world: GameState): EngineRuntime = live(worldEntityIds(world))

        private fun live(reserved: Set<String>): EngineRuntime {
            val entropy = SecureRandom()
            return EngineRuntime(
                CopyableRandom(entropy.nextLong()),
                EntityIdSource(null, entropy, reserved)
            )
        }

        private const val ID_STREAM_SALT = 0x5DEECE66DL

        private fun mix(seed: Long): Long {
            var z = seed + 0x9E3779B97F4A7C15uL.toLong()
            z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9uL.toLong()
            z = (z xor (z ushr 27)) * 0x94D049BB133111EBuL.toLong()
            return z xor (z ushr 31)
        }
    }
}

/** Copyable SplitMix64 stream; forks replay the parent's remaining draws exactly. */
internal class CopyableRandom(seed: Long) : Random() {
    private var state = seed

    override fun nextBits(bitCount: Int): Int {
        require(bitCount in 0..32)
        if (bitCount == 0) return 0
        state += 0x9E3779B97F4A7C15uL.toLong()
        var z = state
        z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9uL.toLong()
        z = (z xor (z ushr 27)) * 0x94D049BB133111EBuL.toLong()
        z = z xor (z ushr 31)
        return (z ushr (64 - bitCount)).toInt()
    }

    fun copy(): CopyableRandom = CopyableRandom(state)
}

internal class EntityIdSource(
    private val random: CopyableRandom?,
    private val secureRandom: SecureRandom?,
    reserved: Set<String>
) {
    constructor(random: CopyableRandom, reserved: Set<String>) : this(random, null, reserved)

    private val issued = reserved.toMutableSet()

    fun next(prefix: String): String {
        require(PREFIX.matches(prefix)) { "Invalid entity id prefix" }
        while (true) {
            val bytes = ByteArray(16)
            if (secureRandom != null) {
                secureRandom.nextBytes(bytes)
            } else {
                repeat(4) {
                    val word = random!!.nextInt(0, 1 shl 16)
                    bytes[it * 4] = word.toByte()
                    bytes[it * 4 + 1] = (word shr 4).toByte()
                    bytes[it * 4 + 2] = (word shr 8).toByte()
                    bytes[it * 4 + 3] = (word shr 12).toByte()
                }
            }
            val token = bytes.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
            val id = "${prefix}_$token"
            if (issued.add(id)) return id
        }
    }

    fun copy(): EntityIdSource = EntityIdSource(random?.copy(), secureRandom, issued)

    private companion object {
        val PREFIX = Regex("^[a-z][a-z0-9_]{0,15}$")
    }
}

/** Every identifier a world already carries, across all engine-minted kinds. */
internal fun worldEntityIds(world: GameState): Set<String> = buildSet {
    world.empires.forEach { empire ->
        add(empire.id)
        empire.leaders.forEach { add(it.id) }
        empire.availableLeaders.forEach { add(it.id) }
        empire.customDesigns.forEach { add(it.id) }
        empire.tradeRoutes.forEach { add(it.id) }
    }
    world.systems.forEach { system ->
        add(system.id)
        system.planets.forEach { planet ->
            add(planet.id)
            planet.pops.forEach { add(it.id) }
        }
        system.starbase?.let { add(it.id) }
    }
    world.fleets.forEach { fleet ->
        add(fleet.id)
        fleet.admiralId?.let { add(it) }
    }
    world.activeCombat?.units?.forEach { add(it.id) }
}
