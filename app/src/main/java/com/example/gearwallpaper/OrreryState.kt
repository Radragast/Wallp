package com.example.gearwallpaper

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.min

object OrreryState {
    const val SCHEMA = 1
    private const val FILE = "orrery_state"
    private const val KEY_TIME = "t"
    private const val KEY_DAYS = "days"
    private const val KEY_SWARM = "swarm"
    private const val KEY_N = "n"
    private const val MAX_CATCHUP = 28800f
    private val FILES = arrayOf(FILE, "orrery_factions", "orrery_frontier", "orrery_legacy", "orrery_story","orrery_news","orrery_history")
    private fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun sp(c: Context, name: String): SharedPreferences =
        c.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun stamp(c: Context) {
        for (n in FILES) sp(c, n).edit().putInt("schema", SCHEMA).apply()
    }

    private fun newerSave(c: Context): Boolean {
        for (n in FILES) if (sp(c, n).getInt("schema", 0) > SCHEMA) return true
        return false
    }

    fun wipe(c: Context) {
        for (n in FILES) sp(c, n).edit().clear().apply()
        OrreryStory.wipe(c)
        OrreryHistory.wipe(c)
    }

    fun store(c: Context, sim: OrrerySim) {
        val e = prefs(c).edit()
        e.putLong(KEY_TIME, System.currentTimeMillis())
        e.putString(KEY_DAYS, sim.simDays.toString())
        e.putFloat(KEY_SWARM, sim.swarm)
        e.putFloat("mega", sim.megaLevel)
        e.putInt(KEY_N, sim.bodies.size)
        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            val s = StringBuilder()
            s.append(b.stage).append('|')
            s.append(b.pop).append('|')
            s.append(b.prog).append('|')
            s.append(b.scars).append('|')
            s.append(if (b.ruined) 1 else 0).append('|')
            s.append(if (b.destroyed) 1 else 0).append('|')
            s.append(b.rebuild).append('|')
            s.append(b.colonyOf).append('|')
            s.append(if (b.ringBuilt) 1 else 0).append('|')
            s.append(if (b.elevator) 1 else 0).append('|')
            s.append(b.aggression).append('|')
            s.append(b.colonyTimer)
            e.putString("b$i", s.toString())
            e.putInt("p$i", b.path)
        }
        e.apply()
        stamp(c)
    }

    fun restore(
        c: Context, sim: OrrerySim, f: OrreryFactions,
        fr: OrreryFrontier, lg: OrreryLegacy, st: OrreryPrefs.Settings
    ) {
        if (newerSave(c)) {
            lg.news.add("Сохранение от более новой версии · начата свежая система")
            return
        }
        val p = prefs(c)
        val n = p.getInt(KEY_N, 0)
        val t = p.getLong(KEY_TIME, 0L)
        val compatible = n == sim.bodies.size && t != 0L

        val count = sim.bodies.size
        val oldStage = IntArray(count)
        val oldColony = IntArray(count)
        val oldDead = BooleanArray(count)

        if (compatible) {
            sim.simDays = (p.getString(KEY_DAYS, "0") ?: "0").toDoubleOrNull() ?: 0.0
            sim.swarm = p.getFloat(KEY_SWARM, 0f)
            sim.megaLevel = p.getFloat("mega", 0f)
            for (i in 0 until count) {
                val line = p.getString("b$i", null) ?: continue
                val parts = line.split('|')
                if (parts.size < 12) continue
                val b = sim.bodies[i]
                b.stage = (parts[0].toIntOrNull() ?: 0).coerceIn(0, 7)
                b.pop = parts[1].toDoubleOrNull() ?: 0.0
                b.prog = parts[2].toFloatOrNull() ?: 0f
                b.scars = parts[3].toFloatOrNull() ?: 0f
                b.ruined = parts[4] == "1"
                b.destroyed = parts[5] == "1"
                b.rebuild = parts[6].toFloatOrNull() ?: 0f
                b.colonyOf = parts[7].toIntOrNull() ?: -1
                b.ringBuilt = parts[8] == "1"
                b.elevator = parts[9] == "1"
                b.aggression = parts[10].toFloatOrNull() ?: 0.5f
                b.colonyTimer = parts[11].toFloatOrNull() ?: 40f
                b.path = p.getInt("p$i", -1)
                oldStage[i] = b.stage
                oldColony[i] = b.colonyOf
                oldDead[i] = b.destroyed
            }
        }

        f.restore(c, sim)
        fr.restore(c, sim, f)
        lg.restore(c, sim, f, fr)

        if (!compatible) { stamp(c); return }
        val elapsed = ((System.currentTimeMillis() - t) / 1000f).coerceIn(0f, MAX_CATCHUP)
        if (elapsed < 60f) { stamp(c); return }

        val startEpoch = lg.epoch
        val startLevel = lg.level
        val catchSt = st.copy(finaleAuto = false)

        sim.moonSpeed = st.moonSpeed
        sim.eventRate = st.rate
        sim.catOn = st.catastrophes
        sim.eventsOn = false
        sim.capMul = lg.capMul()
        sim.civSpeed = st.civSpeed * lg.speedMul()

        var left = elapsed
        while (left > 0f) {
            val d = min(5f, left)
            sim.update(d, st.speed)
            f.allowSeed = lg.phase == 0
            f.update(d, sim, catchSt)
            fr.update(d, sim, f, catchSt)
            lg.update(d, sim, f, fr, catchSt)
            left -= d
        }

        sim.eventsOn = st.events
        sim.pendingRandom = false
        sim.pendingCat = false
        sim.pendingRestore = false
        lg.news.clear()

        for (i in 0 until count) {
            val b = sim.bodies[i]
            if (b.stage > oldStage[i] + 2) {
                b.stage = oldStage[i] + 2
                b.prog = 0f
            }
        }

        var colonies = 0
        var steps = 0
        var lost = 0
        var revived = 0
        for (i in 0 until count) {
            val b = sim.bodies[i]
            if (b.colonyOf >= 0 && oldColony[i] < 0) colonies++
            val d = b.stage - oldStage[i]
            if (d > 0) steps += d
            if (b.destroyed && !oldDead[i]) lost++
            if (!b.destroyed && oldDead[i]) revived++
        }

        val h = (elapsed / 3600f).toInt()
        val m = ((elapsed - h * 3600f) / 60f).toInt()
        val span = if (h > 0) "$h ч $m мин" else "$m мин"

        val parts = ArrayList<String>()
        if (colonies > 0) parts.add("колоний +$colonies")
        if (steps > 0) parts.add("ступеней +$steps")
        if (lost > 0) parts.add("погибло миров: $lost")
        if (revived > 0) parts.add("восстановлено: $revived")
        if (lg.epoch > startEpoch) {
            val last = lg.chronicleLines().lastOrNull() ?: "финал"
            parts.add("эпоха завершена · наследие +" + (lg.level - startLevel))
            lg.news.add(last)
        }
        val tail = if (parts.isEmpty()) "без изменений" else parts.joinToString(" · ")

        sim.cardBody = if (count > 2) 2 else 0
        sim.cardTitle = "СВОДКА"
        sim.cardText = "Тебя не было $span · $tail"
        sim.cardTag = "СИМУЛЯЦИЯ"
        sim.cardAge = 0f
        sim.cardLock = 0f
        stamp(c)
    }
}
