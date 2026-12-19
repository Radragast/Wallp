package com.example.gearwallpaper

enum class WorldKind { ANY, OCEAN, VOLCANIC, ATMO }

data class Outcome(
    val text: String,
    val pop: Float? = null,
    val tech: Pair<Int, Int>? = null,
    val tech2: Pair<Int, Int>? = null,
    val allTech: Int = 0,
    val severity: Int = 0,
    val aggression: Float = 0f,
    val clearElevator: Boolean = false,
    val clearRing: Boolean = false
)

data class Way(
    val name: String, val main: Int, val sec: Int, val years: Int,
    val win: Outcome, val lose: Outcome
)

data class CrisisEvent(
    val id: Int, val name: String, val desc: String,
    val positive: Boolean, val tier: Int,
    val baseLoss: Int, val baseSuccess: Int,
    val minStage: Int, val worlds: WorldKind,
    val minTech: Pair<Int, Int>?, val minAggression: Float,
    val needElevator: Boolean, val needRing: Boolean,
    val ways: List<Way>
)

class WayBuilder {
    var win: Outcome? = null
    var lose: Outcome? = null

    fun win(text: String, pop: Float? = null,
            tech: Pair<Int, Int>? = null, tech2: Pair<Int, Int>? = null,
            allTech: Int = 0, aggression: Float = 0f,
            clearElevator: Boolean = false, clearRing: Boolean = false) {
        win = Outcome(text, pop, tech, tech2, allTech, 0, aggression, clearElevator, clearRing)
    }

    fun lose(text: String, pop: Float? = null, severity: Int = 1,
             tech: Pair<Int, Int>? = null, aggression: Float = 0f,
             clearElevator: Boolean = false, clearRing: Boolean = false) {
        lose = Outcome(text, pop, tech, null, 0, severity, aggression, clearElevator, clearRing)
    }
}

class EventBuilder(
    private val name: String, private val desc: String,
    private val positive: Boolean, private val tier: Int,
    private val loss: Int, private val success: Int?,
    private val stage: Int, private val worlds: WorldKind,
    private val minTech: Pair<Int, Int>?, private val minAggression: Float,
    private val needElevator: Boolean, private val needRing: Boolean
) {
    private val ways = ArrayList<Way>()

    fun way(name: String, main: Int, sec: Int, years: Int = 1, block: WayBuilder.() -> Unit) {
        val b = WayBuilder().apply(block)
        ways.add(Way(name, main, sec, years,
            b.win ?: Outcome("Исход не описан"),
            b.lose ?: Outcome("Исход не описан", severity = 1)))
    }

    fun build(id: Int) = CrisisEvent(
        id, name, desc, positive, tier, loss,
        success ?: (60 - loss / 3).coerceIn(25, 60),
        stage, worlds, minTech, minAggression, needElevator, needRing, ways
    )
}

class CrisisBook {
    private val list = ArrayList<CrisisEvent>()

    fun crisis(name: String, desc: String, tier: Int, loss: Int, stage: Int,
               success: Int? = null, worlds: WorldKind = WorldKind.ANY,
               minTech: Pair<Int, Int>? = null, minAggression: Float = 0f,
               needElevator: Boolean = false, needRing: Boolean = false,
               block: EventBuilder.() -> Unit) {
        list.add(EventBuilder(name, desc, false, tier, loss, success, stage, worlds,
            minTech, minAggression, needElevator, needRing).apply(block).build(list.size))
    }

    fun boon(name: String, desc: String, tier: Int, success: Int, stage: Int,
             worlds: WorldKind = WorldKind.ANY, minTech: Pair<Int, Int>? = null,
             block: EventBuilder.() -> Unit) {
        list.add(EventBuilder(name, desc, true, tier, 0, success, stage, worlds,
            minTech, 0f, false, false).apply(block).build(list.size))
    }

    fun build(): List<CrisisEvent> = list
}

object Branch {
    const val BIO = TechBranch.BIO
    const val CYBER = TechBranch.CYBER
    const val ENERGY = TechBranch.ENERGY
    const val ASTRO = TechBranch.ASTRO
    const val CIVICS = TechBranch.CIVICS
    const val COHESION = TechBranch.COHESION
}