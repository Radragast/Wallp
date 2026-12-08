package com.example.gearwallpaper

import android.content.Context
import android.content.Intent
import java.util.Locale
import kotlin.math.max

object OrreryStory {
    data class Story(val epoch: Int, val title: String, val text: String, val time: Long)

    private const val FILE = "orrery_story"
    private var initialized = false
    private var lastEpoch = 1
    private var epochSeconds = 0f
    private var saveTimer = 0f

    private var maxPop = 0.0
    private var maxK = 0f
    private var maxFactions = 0
    private var finaleId = -1
    private var finaleLevel = 0

    private var firstColony = ""
    private var firstIndependence = ""
    private var firstDiscovery = ""
    private var firstArk = ""
    private var firstSettled = ""
    private var firstArtifact = ""
    private var firstSwarm = ""
    private var firstMega = ""
    private var collapseLine = ""
    private var finaleLine = ""

    private var prevStage = IntArray(0)
    private var prevColony = IntArray(0)
    private var prevPop = DoubleArray(0)
    private var prevFactions = 0
    private var prevDiscoveries = 0
    private var prevArks = 0
    private var prevSettled = 0
    private var prevFound = 0
    private var prevSwarm = 0f
    private var prevMega = 0f
    private var prevPhase = 0

    private val names = arrayOf(
        "Меркурий", "Венера", "Земля", "Луна", "Марс", "Юпитер", "Ио",
        "Европа", "Ганимед", "Каллисто", "Сатурн", "Титан", "Энцелад"
    )
    private val prep = arrayOf(
        "Меркурии", "Венере", "Земле", "Луне", "Марсе", "Юпитере", "Ио",
        "Европе", "Ганимеде", "Каллисто", "Сатурне", "Титане", "Энцеладе"
    )
    private val finales = arrayOf(
        "Уход", "Исход", "Унисон", "Великий сон", "Сад", "Сверхновая",
        "Гамма-всплеск", "Супервспышка", "Каскад обломков", "Пепел", "Тишина"
    )

    private fun name(i: Int) = if (i in names.indices) names[i] else "мир"
    private fun prep(i: Int) = if (i in prep.indices) prep[i] else "мире"
    private fun finale(i: Int) = if (i in finales.indices) finales[i] else "финал"

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun list(c: Context): List<Story> {
        val p = sp(c)
        val n = p.getInt("n", 0)
        val out = ArrayList<Story>()
        for (i in 0 until n) {
            val s = p.getString("s$i", null) ?: continue
            val a = s.split('\u0001')
            if (a.size < 4) continue
            out.add(Story(a[0].toIntOrNull() ?: 0, a[1], a[2], a[3].toLongOrNull() ?: 0L))
        }
        return out
    }

    fun shareIntent(text: String): Intent {
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_TEXT, text)
        return Intent.createChooser(i, "Отправить летопись")
    }

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier,
               lg: OrreryLegacy, ctx: Context) {
        if (!initialized) {
            initialized = true
            loadCurrent(ctx, lg)
            baseline(sim, f, fr, lg)
            return
        }
        if (lg.epoch < lastEpoch) resetEpoch(lg.epoch)

        epochSeconds += dt
        maxPop = max(maxPop, sim.totalPop)
        maxK = max(maxK, sim.kIndex)
        maxFactions = max(maxFactions, f.count())

        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            if (b.colonyOf >= 0 && prevColony[i] < 0 && firstColony.isEmpty()) {
                firstColony = "Первая колония — на " + prep(i) + "."
            }
            if (prevPop[i] > 1e6 && b.pop < prevPop[i] * 0.5 && collapseLine.isEmpty()) {
                collapseLine = "Коллапс на " + prep(i) + ": население упало с " +
                    sim.popText(prevPop[i]) + " до " + sim.popText(b.pop) + "."
            }
            prevStage[i] = b.stage
            prevColony[i] = b.colonyOf
            prevPop[i] = b.pop
        }

        if (f.count() > prevFactions && firstIndependence.isEmpty()) {
            val home = f.homeOf(f.count() - 1)
            firstIndependence = name(home) + " отделился и стал независимой фракцией."
        }
        if (fr.discoveries.size > prevDiscoveries && firstDiscovery.isEmpty()) {
            firstDiscovery = "Зонд нашёл цель: " + fr.discoveries.last().star + "."
        }
        if (fr.arksSent > prevArks && firstArk.isEmpty()) {
            firstArk = "Первый ковчег ушёл за пределы системы."
        }
        if (fr.settled > prevSettled && firstSettled.isEmpty()) {
            firstSettled = "Основана первая колония за системой."
        }
        val found = lg.artifacts.count { it.found }
        if (found > prevFound && firstArtifact.isEmpty()) {
            val a = lg.artifacts.lastOrNull { it.found }
            if (a != null) firstArtifact = "На " + prep(a.body) + " найден артефакт предшественников."
        }
        if (sim.swarm >= 1f && prevSwarm < 1f && firstSwarm.isEmpty()) {
            firstSwarm = "Рой Дайсона замкнулся."
        }
        if (sim.megaLevel >= 1f && prevMega < 1f && firstMega.isEmpty()) {
            firstMega = "Мегапроект завершён."
        }
        if (lg.phase == 4 && prevPhase != 4) {
            finaleId = lg.id
            finaleLevel = lg.level
            finaleLine = lg.chronicleLines().lastOrNull()
                ?: ("Финал: " + finale(lg.id) + ".")
        }

        if (lg.epoch != lastEpoch) {
            compose(ctx, sim, lg)
            resetEpoch(lg.epoch)
        }

        prevFactions = f.count()
        prevDiscoveries = fr.discoveries.size
        prevArks = fr.arksSent
        prevSettled = fr.settled
        prevFound = found
        prevSwarm = sim.swarm
        prevMega = sim.megaLevel
        prevPhase = lg.phase

        saveTimer += dt
        if (saveTimer >= 20f) {
            saveTimer = 0f
            saveCurrent(ctx)
        }
    }

    private fun baseline(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier, lg: OrreryLegacy) {
        prevStage = IntArray(sim.bodies.size) { sim.bodies[it].stage }
        prevColony = IntArray(sim.bodies.size) { sim.bodies[it].colonyOf }
        prevPop = DoubleArray(sim.bodies.size) { sim.bodies[it].pop }
        prevFactions = f.count()
        prevDiscoveries = fr.discoveries.size
        prevArks = fr.arksSent
        prevSettled = fr.settled
        prevFound = lg.artifacts.count { it.found }
        prevSwarm = sim.swarm
        prevMega = sim.megaLevel
        prevPhase = lg.phase
    }

    private fun resetEpoch(ep: Int) {
        lastEpoch = ep
        epochSeconds = 0f
        maxPop = 0.0; maxK = 0f; maxFactions = 0
        finaleId = -1; finaleLevel = 0
        firstColony = ""; firstIndependence = ""; firstDiscovery = ""
        firstArk = ""; firstSettled = ""; firstArtifact = ""
        firstSwarm = ""; firstMega = ""; collapseLine = ""; finaleLine = ""
    }

    private fun duration(sec: Float): String {
        val h = (sec / 3600f).toInt()
        val m = ((sec - h * 3600f) / 60f).toInt()
        return if (h > 0) "$h ч $m мин" else "$m мин"
    }

    private fun compose(ctx: Context, sim: OrrerySim, lg: OrreryLegacy) {
        val sb = StringBuilder()
        sb.append("ЭПОХА ").append(lastEpoch).append(" · ").append(finale(finaleId)).append('\n')
        sb.append("Наследие ").append(finaleLevel).append(" · ")
            .append(duration(epochSeconds)).append(" наблюдения\n\n")
        sb.append("Из микробной жизни поднялись ").append(maxFactions).append(" цивилизаций.\n")
        if (firstColony.isNotEmpty()) sb.append(firstColony).append('\n')
        if (firstIndependence.isNotEmpty()) sb.append(firstIndependence).append('\n')
        if (collapseLine.isNotEmpty()) sb.append(collapseLine).append('\n')
        sb.append('\n')
        sb.append("Пик населения — ").append(sim.popText(maxPop))
            .append(", K ").append(String.format(Locale.US, "%.2f", maxK)).append(".\n")
        if (firstSwarm.isNotEmpty()) sb.append(firstSwarm).append('\n')
        if (firstMega.isNotEmpty()) sb.append(firstMega).append('\n')
        if (firstDiscovery.isNotEmpty()) sb.append(firstDiscovery).append('\n')
        if (firstArk.isNotEmpty()) sb.append(firstArk).append('\n')
        if (firstSettled.isNotEmpty()) sb.append(firstSettled).append('\n')
        if (firstArtifact.isNotEmpty()) sb.append(firstArtifact).append('\n')
        sb.append('\n')
        if (finaleLine.isNotEmpty()) sb.append(finaleLine).append('\n')
        sb.append("Эпоха ").append(lastEpoch + 1).append(" началась с артефактов: ")
            .append(lg.artifacts.count { !it.found }).append('.')

        val title = "Эпоха $lastEpoch · ${finale(finaleId)}"
        val story = Story(lastEpoch, title, sb.toString(), System.currentTimeMillis())
        val p = sp(ctx)
        val old = list(ctx)
        val all = ArrayList<Story>()
        all.add(story)
        all.addAll(old)
        while (all.size > 5) all.removeAt(all.size - 1)
        val e = p.edit()
        e.putInt("n", all.size)
        for (i in all.indices) {
            val s = all[i]
            e.putString("s$i", "${s.epoch}\u0001${s.title}\u0001${s.text}\u0001${s.time}")
        }
        e.apply()
    }

    private fun saveCurrent(ctx: Context) {
        sp(ctx).edit()
            .putInt("ep", lastEpoch).putFloat("sec", epochSeconds)
            .putFloat("mp", maxPop.toFloat()).putFloat("mk", maxK).putInt("mf", maxFactions)
            .putInt("fi", finaleId).putInt("fl", finaleLevel)
            .putString("c1", firstColony).putString("c2", firstIndependence)
            .putString("c3", firstDiscovery).putString("c4", firstArk)
            .putString("c5", firstSettled).putString("c6", firstArtifact)
            .putString("c7", firstSwarm).putString("c8", firstMega)
            .putString("c9", collapseLine).putString("c10", finaleLine)
            .apply()
    }

    private fun loadCurrent(ctx: Context, lg: OrreryLegacy) {
        val p = sp(ctx)
        lastEpoch = p.getInt("ep", lg.epoch)
        epochSeconds = p.getFloat("sec", 0f)
        maxPop = p.getFloat("mp", 0f).toDouble()
        maxK = p.getFloat("mk", 0f)
        maxFactions = p.getInt("mf", 0)
        finaleId = p.getInt("fi", -1)
        finaleLevel = p.getInt("fl", 0)
        firstColony = p.getString("c1", "") ?: ""
        firstIndependence = p.getString("c2", "") ?: ""
        firstDiscovery = p.getString("c3", "") ?: ""
        firstArk = p.getString("c4", "") ?: ""
        firstSettled = p.getString("c5", "") ?: ""
        firstArtifact = p.getString("c6", "") ?: ""
        firstSwarm = p.getString("c7", "") ?: ""
        firstMega = p.getString("c8", "") ?: ""
        collapseLine = p.getString("c9", "") ?: ""
        finaleLine = p.getString("c10", "") ?: ""
    }

    fun wipe(ctx: Context) {
        sp(ctx).edit().clear().apply()
        initialized = false
        resetEpoch(1)
    }
}