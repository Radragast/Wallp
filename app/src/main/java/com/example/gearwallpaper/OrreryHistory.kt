package com.example.gearwallpaper

import android.content.Context
import kotlin.math.log10
import kotlin.math.max

class HistoryData(
    val pop: List<Float>,
    val k: List<Float>,
    val colonies: List<Float>,
    val factions: List<Float>,
    val epochs: List<Int>,
    val stepSec: Int
)

object OrreryHistory {
    private const val FILE = "orrery_history"
    private const val MAX = 240
    private const val STEP = 30f

    private var loaded = false
    private var timer = 0f
    private val pop = ArrayList<Float>()
    private val kk = ArrayList<Float>()
    private val col = ArrayList<Float>()
    private val fac = ArrayList<Float>()
    private val ep = ArrayList<Int>()

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions, lg: OrreryLegacy, ctx: Context) {
        if (!loaded) { loaded = true; load(ctx) }
        timer -= dt
        if (timer > 0f) return
        timer = STEP
        pop.add(log10(max(1.0, sim.totalPop)).toFloat())
        kk.add(sim.kIndex)
        col.add(sim.colonies.toFloat())
        fac.add(f.count().toFloat())
        ep.add(lg.epoch)
        trim()
        save(ctx)
    }

    private fun trim() {
        while (pop.size > MAX) {
            pop.removeAt(0); kk.removeAt(0); col.removeAt(0); fac.removeAt(0); ep.removeAt(0)
        }
    }

    private fun save(ctx: Context) {
        sp(ctx).edit()
            .putString("pop", pop.joinToString(","))
            .putString("k", kk.joinToString(","))
            .putString("col", col.joinToString(","))
            .putString("fac", fac.joinToString(","))
            .putString("ep", ep.joinToString(","))
            .apply()
    }

    private fun floats(s: String): ArrayList<Float> {
        val out = ArrayList<Float>()
        if (s.isNotEmpty()) for (t in s.split(',')) out.add(t.toFloatOrNull() ?: 0f)
        return out
    }

    private fun ints(s: String): ArrayList<Int> {
        val out = ArrayList<Int>()
        if (s.isNotEmpty()) for (t in s.split(',')) out.add(t.toIntOrNull() ?: 1)
        return out
    }

    private fun load(ctx: Context) {
        val p = sp(ctx)
        pop.clear(); kk.clear(); col.clear(); fac.clear(); ep.clear()
        pop.addAll(floats(p.getString("pop", "") ?: ""))
        kk.addAll(floats(p.getString("k", "") ?: ""))
        col.addAll(floats(p.getString("col", "") ?: ""))
        fac.addAll(floats(p.getString("fac", "") ?: ""))
        ep.addAll(ints(p.getString("ep", "") ?: ""))
        val n = minOf(pop.size, kk.size, col.size, fac.size, ep.size)
        while (pop.size > n) pop.removeAt(pop.size - 1)
        while (kk.size > n) kk.removeAt(kk.size - 1)
        while (col.size > n) col.removeAt(col.size - 1)
        while (fac.size > n) fac.removeAt(fac.size - 1)
        while (ep.size > n) ep.removeAt(ep.size - 1)
        trim()
    }

    fun read(ctx: Context): HistoryData {
        val p = sp(ctx)
        val a = floats(p.getString("pop", "") ?: "")
        val b = floats(p.getString("k", "") ?: "")
        val c = floats(p.getString("col", "") ?: "")
        val d = floats(p.getString("fac", "") ?: "")
        val e = ints(p.getString("ep", "") ?: "")
        val n = minOf(a.size, b.size, c.size, d.size, e.size)
        return HistoryData(
            a.take(n), b.take(n), c.take(n), d.take(n), e.take(n), STEP.toInt()
        )
    }

    fun wipe(ctx: Context) {
        sp(ctx).edit().clear().apply()
        loaded = false
        timer = 0f
        pop.clear(); kk.clear(); col.clear(); fac.clear(); ep.clear()
    }
}
