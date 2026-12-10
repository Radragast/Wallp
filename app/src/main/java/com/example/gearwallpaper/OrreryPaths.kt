package com.example.gearwallpaper

import java.util.Random

class OrreryPaths {
    val news = ArrayList<String>()
    private val rng = Random(6161L)
    private var prevStage = IntArray(0)

    val names = arrayOf("биологический", "машинный", "роевой", "созерцательный")
    val colors = arrayOf(
        intArrayOf(140, 240, 190),
        intArrayOf(150, 205, 245),
        intArrayOf(235, 205, 140),
        intArrayOf(200, 170, 255)
    )

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions) {
        if (prevStage.size != sim.bodies.size) {
            prevStage = IntArray(sim.bodies.size) { sim.bodies[it].stage }
        }
        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            if (b.stage == 4 && prevStage[i] == 3 && b.path < 0) {
                b.path = choose(i, sim, f)
                news.add("Мир " + b.name + " избрал путь: " + names[b.path])
                while (news.size > 6) news.removeAt(0)
            }
            if (b.stage < 4 && b.path >= 0 && b.pop <= 0.0) b.path = -1
            prevStage[i] = b.stage
        }
    }

    private fun ownerOf(i: Int, sim: OrrerySim, f: OrreryFactions): Int {
        val owner = IntArray(sim.bodies.size) { -1 }
        for (k in 0 until f.count()) if (f.aliveOf(k)) owner[f.homeOf(k)] = k
        repeat(4) {
            for (j in sim.bodies.indices) {
                val c = sim.bodies[j].colonyOf
                if (owner[j] < 0 && c in sim.bodies.indices && owner[c] >= 0) owner[j] = owner[c]
            }
        }
        return owner[i]
    }

    private fun choose(i: Int, sim: OrrerySim, f: OrreryFactions): Int {
        val o = ownerOf(i, sim, f)
        var bio = 0.4f; var sci = 0.4f; var exp = 0.4f; var cau = 0.4f
        if (o >= 0) {
            bio = f.bioOf(o); sci = f.scienceOf(o)
            exp = f.expansionOf(o); cau = f.cautionOf(o)
        }
        val w = floatArrayOf(bio, sci, exp, cau)
        var best = 0
        var bv = -1f
        for (k in w.indices) {
            val v = w[k] + rng.nextFloat() * 0.25f
            if (v > bv) { bv = v; best = k }
        }
        return best
    }
}
