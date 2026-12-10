package com.example.gearwallpaper

import java.util.Random
import kotlin.math.max
import kotlin.math.sqrt

class TrafficShip(
    val kind: Int,
    val from: Int,
    val to: Int,
    val dur: Float,
    val bowF: Float
) {
    var t = 0f
    var x = 0f
    var y = 0f
    var tx1 = 0f
    var ty1 = 0f
    var tx2 = 0f
    var ty2 = 0f
    var flash = 0f
    var dead = false
}

class OrreryTraffic {
    val ships = ArrayList<TrafficShip>()
    private val rng = Random(7717L)
    private var tradeT = 8f
    private var warT = 12f

    private fun bez(a: Float, c: Float, b: Float, u: Float): Float {
        val inv = 1f - u
        return inv * inv * a + 2f * inv * u * c + u * u * b
    }

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions) {
        var i = ships.size - 1
        while (i >= 0) {
            val s = ships[i]
            val a = sim.bodies.getOrNull(s.from)
            val b = sim.bodies.getOrNull(s.to)
            if (a == null || b == null || a.destroyed || b.destroyed) {
                ships.removeAt(i); i--; continue
            }
            if (s.flash > 0f) {
                s.flash -= dt
                if (s.flash <= 0f) { ships.removeAt(i); i--; continue }
                i--; continue
            }
            s.t += dt / s.dur
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = max(1f, sqrt(dx * dx + dy * dy))
            val nx = -dy / len
            val ny = dx / len
            val off = s.bowF * len
            val cx = (a.x + b.x) * 0.5f + nx * off
            val cy = (a.y + b.y) * 0.5f + ny * off

            val limit = if (s.kind == 1) 0.5f else 1f
            val u = s.t.coerceIn(0f, limit)
            s.tx2 = bez(a.x, cx, b.x, max(0f, u - 0.10f))
            s.ty2 = bez(a.y, cy, b.y, max(0f, u - 0.10f))
            s.tx1 = bez(a.x, cx, b.x, max(0f, u - 0.05f))
            s.ty1 = bez(a.y, cy, b.y, max(0f, u - 0.05f))
            s.x = bez(a.x, cx, b.x, u)
            s.y = bez(a.y, cy, b.y, u)

            if (s.t >= limit) {
                if (s.kind == 1) s.flash = 0.7f else s.dead = true
            }
            if (s.dead) { ships.removeAt(i); i--; continue }
            i--
        }

        tradeT -= dt
        if (tradeT <= 0f && ships.count { it.kind == 0 && it.flash <= 0f } < 8) {
            tradeT = 22f + rng.nextFloat() * 26f
            val routes = ArrayList<IntArray>()
            for (k in sim.bodies.indices) {
                val c = sim.bodies[k].colonyOf
                if (c >= 0 && !sim.bodies[k].destroyed && sim.bodies[c].pop > 1e3) {
                    routes.add(intArrayOf(c, k))
                }
            }
            for (a in 0 until f.count()) for (b in a + 1 until f.count()) {
                if (f.aliveOf(a) && f.aliveOf(b) && f.relation(a, b) > 0.25f) {
                    routes.add(intArrayOf(f.homeOf(a), f.homeOf(b)))
                }
            }
            if (routes.isNotEmpty()) {
                val r = routes[rng.nextInt(routes.size)]
                val flip = rng.nextFloat() < 0.5f
                val from = if (flip) r[1] else r[0]
                val to = if (flip) r[0] else r[1]
                ships.add(TrafficShip(0, from, to,
                    30f + rng.nextFloat() * 30f, (rng.nextFloat() - 0.5f) * 0.4f))
            }
        }

        warT -= dt
        if (warT <= 0f && ships.count { it.kind == 1 && it.flash <= 0f } < 4) {
            warT = 16f + rng.nextFloat() * 22f
            val pairs = ArrayList<IntArray>()
            for (a in 0 until f.count()) for (b in a + 1 until f.count()) {
                if (f.aliveOf(a) && f.aliveOf(b) && f.relation(a, b) < -0.35f) {
                    pairs.add(intArrayOf(f.homeOf(a), f.homeOf(b)))
                }
            }
            if (pairs.isNotEmpty()) {
                val r = pairs[rng.nextInt(pairs.size)]
                ships.add(TrafficShip(1, r[0], r[1],
                    12f + rng.nextFloat() * 10f, (rng.nextFloat() - 0.5f) * 0.25f))
            }
        }
    }
}
