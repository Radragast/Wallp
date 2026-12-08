package com.example.gearwallpaper

import android.content.Context
import android.graphics.Color
import java.util.Locale
import java.util.Random
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class LegacyArtifact(val body: Int, val kind: Int, var found: Boolean)

class OrreryLegacy {
    private class Def(
        val name: String, val violent: Boolean, val script: Int, val tint: Int,
        val survive: Int, val gain: Float
    )

    private val defs = arrayOf(
        Def("Уход", false, 2, Color.rgb(228, 199, 124), 7, 3.0f),
        Def("Исход", false, 4, Color.rgb(228, 199, 124), 7, 2.5f),
        Def("Унисон", false, 2, Color.rgb(255, 226, 160), 7, 3.5f),
        Def("Великий сон", false, 1, Color.rgb(150, 210, 245), 6, 2.5f),
        Def("Сад", false, 2, Color.rgb(140, 240, 190), 6, 3.0f),
        Def("Сверхновая", true, 0, Color.rgb(255, 170, 90), 1, 2.0f),
        Def("Гамма-всплеск", true, 0, Color.rgb(200, 235, 255), 2, 1.8f),
        Def("Супервспышка", true, 0, Color.rgb(255, 220, 130), 3, 1.8f),
        Def("Каскад обломков", true, 3, Color.rgb(210, 200, 180), 4, 1.5f),
        Def("Пепел", true, 0, Color.rgb(255, 110, 70), 0, 1.0f),
        Def("Тишина", false, 2, Color.rgb(150, 170, 195), 0, 0.8f)
    )

    var level = 0
    var epoch = 1
    var lastViolent = false
    val artifacts = ArrayList<LegacyArtifact>()
    private val chronicle = ArrayList<String>()
    val news = ArrayList<String>()
    var forecast = ""

    var phase = 0
    var id = -1
    private var phaseT = 0f
    private var changed = false
    private var checkT = 20f
    private var newsT = 0f
    private var applied = false
    var forceNow = false

    var script = 0
    var tint = Color.WHITE
    var starX = 0f
    var starY = 0f
    var starBright = 0f
    var frontR = 0f
    var burn = 0f
    var freeze = 0f
    var fade = 0f
    var debris = 0f
    var wave = 0f
    var flash = 0f
    var dimAll = 0f

    private val rng = Random(4242L)
    private val survivors = ArrayList<Int>()
    private val heir = FloatArray(5)

    fun speedMul(): Float = 1f + 0.08f * level
    fun capMul(): Float = 1f + 0.05f * level
    fun epochTitle(): String = "Эпоха " + epoch + if (id >= 0) " · " + defs[id].name else " · развитие"
    fun chronicleLines(): List<String> = chronicle

    private fun say(s: String) {
        if (news.isEmpty() || news.last() != s) news.add(s)
        while (news.size > 8) news.removeAt(0)
    }

    private fun card(sim: OrrerySim, body: Int, title: String, text: String) {
        if (sim.cardBody < 0 && sim.cardLock <= 0f) {
            sim.cardBody = body
            sim.cardTitle = title
            sim.cardText = text
            sim.cardTag = "ЛЕТОПИСЬ"
            sim.cardAge = 0f
        }
    }

    private fun score(i: Int, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier): Float {
        var alive = 0
        var top = 0
        var inhabited = 0
        var maxAgg = 0f
        var domPop = -1.0
        var domCaution = 0f
        var domSci = 0f
        var domExp = 1f
        var domBio = 0f
        for (k in 0 until f.count()) {
            if (!f.aliveOf(k)) continue
            alive++
            maxAgg = max(maxAgg, f.aggressionOf(k))
            val p = sim.bodies[f.homeOf(k)].pop
            if (p > domPop) {
                domPop = p
                domCaution = f.cautionOf(k)
                domSci = f.scienceOf(k)
                domExp = f.expansionOf(k)
                domBio = f.bioOf(k)
            }
        }
        for (b in sim.bodies) {
            if (b.pop > 1e3) inhabited++
            if (b.stage >= 7) top++
        }
        var allTrade = f.count() >= 2
        var allWar = f.count() >= 2
        var anyWar = false
        for (a in 0 until f.count()) for (b in a + 1 until f.count()) {
            val v = f.relation(a, b)
            if (v < 0.7f) allTrade = false
            if (v > -0.6f) allWar = false
            if (v < -0.35f) anyWar = true
        }
        return when (i) {
            0 -> if (sim.megaLevel >= 1f && alive >= 2 && top >= 2) 1f else 0f
            1 -> if (fr.settled >= 5 && sim.megaLevel >= 0.6f) 0.9f else 0f
            2 -> if (allTrade) 1.1f else 0f
            3 -> if (domCaution > 0.6f && domSci > 0.6f && domExp < 0.45f && sim.megaLevel > 0.3f) 0.7f else 0f
            4 -> if (domBio > 0.6f && inhabited >= 6 && !anyWar) 0.8f else 0f
            5 -> if (sim.megaLevel > 0.4f) 0.5f else 0f
            6 -> if (sim.megaLevel > 0.3f) 0.4f else 0f
            7 -> if (sim.swarm > 0.7f && sim.megaLevel > 0.3f) 0.45f else 0f
            8 -> if (sim.megaLevel > 0.5f && maxAgg > 0.6f) 0.5f else 0f
            9 -> if (allWar) 1.2f else 0f
            10 -> if (alive == 0 && sim.totalPop <= 0.0) 2f else 0f
            else -> 0f
        }
    }

    private fun pick(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier): Int {
        val ids = ArrayList<Int>()
        val w = ArrayList<Float>()
        for (i in defs.indices) {
            val s = score(i, sim, f, fr)
            if (s <= 0f) continue
            if (defs[i].violent && lastViolent) continue
            val peaceBias = if (defs[i].violent) 0.4f else 0.6f
            ids.add(i)
            w.add(s * peaceBias)
        }
        if (ids.isEmpty()) return -1
        var total = 0f
        for (v in w) total += v
        var r = rng.nextFloat() * total
        for (k in ids.indices) {
            r -= w[k]
            if (r <= 0f) return ids[k]
        }
        return ids.last()
    }

    private fun begin(i: Int, sim: OrrerySim) {
        id = i
        phase = 1
        phaseT = 0f
        changed = false
        applied = false
        newsT = 300f
        script = defs[i].script
        tint = defs[i].tint
        val a = rng.nextFloat() * 6.2832f
        starX = kotlin.math.cos(a) * 4200f
        starY = kotlin.math.sin(a) * 4200f
        say("Астрономы фиксируют аномалию: возможен " + defs[i].name)
    }

    private fun dur(p: Int, speed: Float): Float {
        val k = max(0.2f, speed)
        return when (p) {
            1 -> 900f / k
            2 -> 600f / k
            3 -> 480f / k
            4 -> 90f
            else -> 180f
        }
    }

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier, st: OrreryPrefs.Settings) {
        for (a in artifacts) {
            if (a.found) continue
            val b = sim.bodies.getOrNull(a.body) ?: continue
            if (b.stage >= 5 && b.pop > 1e4) {
                a.found = true
                b.prog += 0.25f
                b.colonyTimer = 12f
                level = min(12, level + 1)
                say("На " + b.name + " найден артефакт предшественников")
                card(sim, a.body, "АРТЕФАКТ", "Объект возрастом около 40 млн лет · наследие +1")
            }
        }

        if (forceNow) {
            forceNow = false
            if (phase == 0) {
                val i = pick(sim, f, fr)
                if (i >= 0) begin(i, sim) else say("Финал недоступен: эпоха ещё не созрела")
            }
        }

        if (phase == 0) {
            starBright = 0f; frontR = 0f; burn = 0f; freeze = 0f
            fade = 0f; debris = 0f; wave = 0f; flash = 0f; dimAll = 0f
            forecast = ""
            if (!st.finaleAuto) return
            checkT -= dt
            if (checkT <= 0f) {
                checkT = 25f
                val i = pick(sim, f, fr)
                if (i >= 0) begin(i, sim)
            }
            return
        }

        val speed = st.civSpeed * speedMul()
        val d = defs[id]
        phaseT += dt
        val k = (phaseT / dur(phase, speed)).coerceIn(0f, 1f)
        newsT -= dt

        when (phase) {
            1 -> {
                if (script == 0) starBright = k * 0.5f
                if (script == 1) freeze = k * 0.2f
                if (script == 2) fade = k * 0.2f
                if (script == 3) debris = k * 0.2f
                if (newsT <= 0f) {
                    newsT = 300f
                    say("Предзнаменование усиливается · " + d.name)
                }
                if (k >= 1f) {
                    phase = 2; phaseT = 0f
                    forecast = "Прогноз: " + d.name + " · идёт подготовка"
                    say("Прогноз: " + d.name + ". Уцелеют " + surviveName(d.survive))
                    card(sim, 2, "ПРОГНОЗ", d.name + " · уцелеют " + surviveName(d.survive))
                }
            }
            2 -> {
                if (script == 0) starBright = 0.5f + k * 0.4f
                if (script == 1) freeze = 0.2f + k * 0.3f
                if (script == 2) fade = 0.2f + k * 0.3f
                if (script == 3) debris = 0.2f + k * 0.3f
                if (!changed && k > 0.5f) {
                    changed = true
                    val alt = pick(sim, f, fr)
                    if (alt >= 0 && alt != id && score(alt, sim, f, fr) > score(id, sim, f, fr) * 1.4f) {
                        val old = d.name
                        id = alt
                        script = defs[alt].script
                        tint = defs[alt].tint
                        forecast = "Прогноз: " + defs[alt].name + " · идёт подготовка"
                        say("Прогноз изменён: " + old + " → " + defs[alt].name)
                    }
                }
                if (newsT <= 0f) {
                    newsT = 300f
                    say("Подготовка к финалу продолжается · " + defs[id].name)
                }
                if (k >= 1f) { phase = 3; phaseT = 0f }
            }
            3 -> {
                if (script == 0) { starBright = 0.9f + k * 0.1f; frontR = k * 1700f; burn = k }
                if (script == 1) freeze = 0.5f + k * 0.5f
                if (script == 2) fade = 0.5f + k * 0.5f
                if (script == 3) debris = 0.5f + k * 0.5f
                if (script == 4) wave = k
                if (newsT <= 0f) {
                    newsT = 240f
                    say("Миры меняются · финал близко")
                }
                if (k >= 1f) { phase = 4; phaseT = 0f; climax(sim, f, fr) }
            }
            4 -> {
                val up = (phaseT / 3f).coerceIn(0f, 1f)
                val down = ((phaseT - 3f) / 8f).coerceIn(0f, 1f)
                flash = if (phaseT < 3f) up else 1f - down
                burn = 1f; freeze = 1f; fade = 1f; debris = 1f
                if (script == 4) wave = 1f
                dimAll = k * 0.5f
                if (k >= 1f) { phase = 5; phaseT = 0f; flash = 0f }
            }
            else -> {
                dimAll = 0.5f + 0.3f * (1f - k)
                burn = 1f - k; freeze = 1f - k; fade = 1f - k; debris = 1f - k
                starBright = 1f - k
                frontR = 0f
                if (k >= 1f) { newEpoch(sim, f, fr); phase = 0; id = -1; phaseT = 0f; checkT = 40f }
            }
        }
    }

    private fun surviveName(s: Int) = when (s) {
        1 -> "крупные миры"
        2 -> "ледяные миры с океаном"
        3 -> "внешние миры"
        4 -> "миры без структур"
        6 -> "все живые миры"
        7 -> "никто, только артефакты"
        else -> "только артефакты"
    }

    private fun artifactHosts(sim: OrrerySim): ArrayList<Int> {
        val out = ArrayList<Int>()
        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            val reachable = i == 2 || b.name == "Марс" || b.name == "Луна" || b.icy
            if (!reachable) continue
            var busy = false
            for (a in artifacts) if (a.body == i && !a.found) busy = true
            if (!busy) out.add(i)
        }
        return out
    }

    private fun climax(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier) {
        if (applied) return
        applied = true
        val d = defs[id]
        survivors.clear()
        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            if (b.pop <= 0.0) continue
            val ok = when (d.survive) {
                1 -> b.radius >= 4f
                2 -> b.icy
                3 -> i >= 5 || b.parent >= 5
                4 -> !b.ringBuilt && !b.elevator
                6 -> true
                else -> false
            }
            if (ok) survivors.add(i)
        }

        chronicle.add("Эпоха " + epoch + " · K " + String.format(Locale.US, "%.2f", sim.kIndex) +
            " · " + d.name + " · фракций " + f.count() + " · колоний " + sim.colonies)
        while (chronicle.size > 8) chronicle.removeAt(0)

        level = min(12, level + d.gain.roundToInt())
        lastViolent = d.violent

        var best = -1
        var bp = -1.0
        for (k in 0 until f.count()) {
            val p = sim.bodies[f.homeOf(k)].pop
            if (p > bp) { bp = p; best = k }
        }
        if (best >= 0) {
            heir[0] = f.expansionOf(best); heir[1] = f.scienceOf(best)
            heir[2] = f.aggressionOf(best); heir[3] = f.cautionOf(best)
            heir[4] = f.bioOf(best)
            if (d.violent) { heir[3] = min(0.95f, heir[3] + 0.15f); heir[2] = max(0.05f, heir[2] - 0.1f) }
            f.heir = heir.copyOf()
        }

        val hosts = artifactHosts(sim)
        val n = min(3, 1 + level / 4)
        for (k in 0 until n) {
            if (hosts.isEmpty()) break
            val pickIdx = rng.nextInt(hosts.size)
            val body = hosts[pickIdx]
            artifacts.add(LegacyArtifact(body, rng.nextInt(3), false))
            hosts.removeAt(pickIdx)
        }
        while (artifacts.size > 12) artifacts.removeAt(0)

        for (b in sim.bodies) {
            b.pop = 0.0; b.stage = 0; b.prog = 0f
            b.ringBuilt = false; b.elevator = false; b.colonyOf = -1
            if (d.violent) { b.scars = 1f; b.ruined = true }
        }
        sim.swarm = 0f
        sim.megaLevel = 0f
        sim.events.clear()
        say(d.name + " завершён. Наследие " + level + ". Уцелели " + surviveName(d.survive))
        card(sim, 2, d.name.uppercase(), "Эпоха " + epoch + " завершена · наследие " + level)
    }

    private fun newEpoch(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier) {
        epoch++
        for (b in sim.bodies) {
            b.pop = 0.0; b.stage = 0; b.prog = 0f; b.scars = 0f
            b.ruined = false; b.destroyed = false; b.rebuild = 0f
            b.colonyOf = -1; b.ringBuilt = false; b.elevator = false
            b.flash = 0f; b.colonyTimer = 40f; b.aggression = 0.5f
        }
        sim.bodies[2].stage = 1
        sim.bodies[2].pop = 1e3
        for (i in survivors) {
            val b = sim.bodies.getOrNull(i) ?: continue
            b.stage = if (id >= 0 && id == 4) 2 else 1
            b.pop = 1e3
            b.flash = 1f
            b.flashColor = Color.rgb(140, 240, 190)
        }
        if (level >= 3) {
            val c = intArrayOf(4, 7, 11, 8)
            val b = sim.bodies[c[rng.nextInt(c.size)]]
            if (b.pop <= 0.0) { b.stage = 1; b.pop = 1e3 }
        }
        if (level >= 5) {
            val b = sim.bodies[intArrayOf(3, 9, 12)[rng.nextInt(3)]]
            b.ringBuilt = true
        }
        sim.swarm = 0f
        sim.megaLevel = 0f
        sim.cardLock = 0f
        f.reset()
        fr.probe = null
        fr.ark = null
        fr.settled = 0
        for (d in fr.discoveries) { d.settled = false; d.assigned = false }
        say("Началась эпоха " + epoch + " · наследие " + level + " · артефактов " + artifacts.count { !it.found })
        forecast = ""
    }

    fun store(c: Context) {
        val e = c.getSharedPreferences("orrery_legacy", Context.MODE_PRIVATE).edit()
        e.putInt("level", level).putInt("epoch", epoch).putBoolean("viol", lastViolent)
        e.putInt("phase", phase).putInt("id", id).putFloat("pt", phaseT)
        e.putInt("an", artifacts.size)
        for (i in artifacts.indices) {
            val a = artifacts[i]
            e.putString("a$i", "" + a.body + "|" + a.kind + "|" + (if (a.found) 1 else 0))
        }
        e.putInt("cn", chronicle.size)
        for (i in chronicle.indices) e.putString("c$i", chronicle[i])
        e.putString("sur", survivors.joinToString(","))
        e.apply()
    }

    fun restore(c: Context, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier) {
        val p = c.getSharedPreferences("orrery_legacy", Context.MODE_PRIVATE)
        level = p.getInt("level", 0)
        epoch = p.getInt("epoch", 1)
        lastViolent = p.getBoolean("viol", false)
        artifacts.clear()
        val an = p.getInt("an", 0)
        for (i in 0 until an) {
            val s = p.getString("a$i", null) ?: continue
            val a = s.split('|')
            if (a.size < 3) continue
            val b = a[0].toIntOrNull() ?: continue
            if (b in sim.bodies.indices) artifacts.add(LegacyArtifact(b, a[1].toIntOrNull() ?: 0, a[2] == "1"))
        }
        chronicle.clear()
        val cn = p.getInt("cn", 0)
        for (i in 0 until cn) p.getString("c$i", null)?.let { chronicle.add(it) }
        survivors.clear()
        val su = p.getString("sur", "") ?: ""
        if (su.isNotEmpty()) for (t in su.split(',')) t.toIntOrNull()?.let { survivors.add(it) }
        phase = p.getInt("phase", 0)
        id = p.getInt("id", -1)
        phaseT = p.getFloat("pt", 0f)
        if (phase >= 3 || id !in defs.indices) {
            if (id in defs.indices) newEpoch(sim, f, fr)
            phase = 0; id = -1; phaseT = 0f
        } else if (id >= 0) {
            script = defs[id].script
            tint = defs[id].tint
            forecast = "Прогноз: " + defs[id].name + " · идёт подготовка"
        }
        applied = false
        changed = false
    }

    fun wipe(c: Context) {
        c.getSharedPreferences("orrery_legacy", Context.MODE_PRIVATE).edit().clear().apply()
        level = 0; epoch = 1; lastViolent = false
        artifacts.clear(); chronicle.clear(); survivors.clear()
        phase = 0; id = -1; phaseT = 0f; forecast = ""
    }
}