package com.example.gearwallpaper

import android.graphics.Color
import java.util.Random
import kotlin.math.max

class DemiurgeAct(val body: Int, val kind: Int, val label: String) {
    var t = 0f
    var dur = 26f
}

class OrreryDemiurge {
    val acts = ArrayList<DemiurgeAct>()
    val news = ArrayList<String>()
    var requestAll = false

    private val pending = ArrayList<DemiurgeAct>()
    private var releaseT = 0f
    private var autoT = 1200f
    private var newsLock = 0f
    private val rng = Random(8080L)

    private val healLabels = arrayOf(
        "[вмешательство демиурга]",
        "[швы сведены]",
        "[рука извне]",
        "[милость оказана]"
    )
    private val riseLabels = arrayOf(
        "[мир собран заново]",
        "[вмешательство демиурга]",
        "[материя возвращена]",
        "[из обломков — целое]"
    )
    private val seedLabels = arrayOf(
        "[жизнь возвращена]",
        "[вмешательство демиурга]",
        "[семя брошено]",
        "[дыхание извне]"
    )

    private fun labelFor(kind: Int): String {
        val bank = when (kind) { 1 -> riseLabels; 2 -> seedLabels; else -> healLabels }
        return bank[rng.nextInt(bank.size)]
    }

    private fun queue(body: Int, kind: Int) {
        for (a in acts) if (a.body == body) return
        for (a in pending) if (a.body == body) return
        pending.add(DemiurgeAct(body, kind, labelFor(kind)))
        while (pending.size > 13) pending.removeAt(0)
    }

    fun update(dt: Float, sim: OrrerySim, st: OrreryPrefs.Settings) {
        newsLock = max(0f, newsLock - dt)

        if (requestAll) {
            requestAll = false
            for (i in sim.bodies.indices) {
                val b = sim.bodies[i]
                when {
                    b.destroyed -> queue(i, 1)
                    b.ruined || b.scars > 0.2f -> queue(i, 0)
                    b.pop <= 0.0 && b.stage == 0 -> queue(i, 2)
                }
            }
        }

        if (st.events) {
            autoT -= dt
            if (autoT <= 0f) {
                autoT = 1500f + rng.nextFloat() * 1500f
                val cands = ArrayList<Int>()
                for (i in sim.bodies.indices) {
                    val b = sim.bodies[i]
                    if (b.ruined && b.scars > 0.5f && !b.destroyed) cands.add(i)
                }
                if (cands.isNotEmpty()) queue(cands[rng.nextInt(cands.size)], 0)
            }
        }

        releaseT -= dt
        if (releaseT <= 0f && acts.size < 2 && pending.isNotEmpty()) {
            acts.add(pending.removeAt(0))
            releaseT = 7f
        }

        var i = acts.size - 1
        while (i >= 0) {
            val a = acts[i]
            a.t += dt
            val b = sim.bodies.getOrNull(a.body)
            if (b == null) { acts.removeAt(i); i--; continue }
            val k = (a.t / a.dur).coerceIn(0f, 1f)
            if (a.kind == 1) b.rebuild = k
            else b.scars = max(0f, b.scars - dt * 0.05f)
            if (k >= 1f) { finish(a, sim); acts.removeAt(i) }
            i--
        }
    }

    private fun finish(a: DemiurgeAct, sim: OrrerySim) {
        val b = sim.bodies.getOrNull(a.body) ?: return
        b.destroyed = false
        b.rebuild = 0f
        b.scars = 0f
        b.ruined = false
        b.flash = 1f
        b.flashColor = Color.rgb(232, 202, 128)
        when (a.kind) {
            1, 2 -> { b.stage = 1; b.pop = 1e3 }
            else -> {
                if (b.pop <= 0.0) { b.stage = max(1, b.stage); b.pop = 1e3 }
                b.prog += 0.15f
            }
        }
        if (newsLock <= 0f) {
            newsLock = 110f
            news.add(b.name + " " + a.label)
            if (sim.cardBody < 0 && sim.cardLock <= 0f) {
                sim.cardBody = a.body
                sim.cardTitle = b.name.uppercase()
                sim.cardText = when (a.kind) {
                    1 -> "Мир собран заново из обломков"
                    2 -> "Жизнь возвращена на стерильный мир"
                    else -> "Шрамы сведены, руины очищены"
                }
                sim.cardTag = "ВМЕШАТЕЛЬСТВО ДЕМИУРГА"
                sim.cardAge = 0f
            }
        }
    }
}
