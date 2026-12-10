package com.example.gearwallpaper

import android.content.Context
import java.util.Locale
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

class SnapBody(
    val i: Int, val name: String, val stage: Int, val pop: Double, val cap: Double,
    val prog: Float, val scars: Float, val ruined: Boolean, val destroyed: Boolean,
    val colonyOf: Int, val ring: Boolean, val elevator: Boolean, val owner: Int,
    val path: Int
)

class SnapFaction(
    val name: String, val home: Int, val alive: Boolean, val intent: Int,
    val expansion: Float, val science: Float, val aggression: Float,
    val caution: Float, val bio: Float
)

class SnapStar(val star: String, val ly: Float, val settled: Boolean)
class SnapArtifact(val body: Int, val found: Boolean)

class Snapshot(
    val exists: Boolean = false,
    val time: Long = 0L,
    val days: Double = 0.0,
    val swarm: Float = 0f,
    val mega: Float = 0f,
    val k: Float = 0f,
    val totalPop: Double = 0.0,
    val colonies: Int = 0,
    val bodies: List<SnapBody> = emptyList(),
    val factions: List<SnapFaction> = emptyList(),
    val relations: Array<FloatArray> = Array(3) { FloatArray(3) },
    val stars: List<SnapStar> = emptyList(),
    val arksSent: Int = 0,
    val settled: Int = 0,
    val probesLost: Int = 0,
    val level: Int = 0,
    val epoch: Int = 1,
    val artifacts: List<SnapArtifact> = emptyList(),
    val chronicle: List<String> = emptyList(),
    val megaPending: Boolean = false,
    val megaCandidates: IntArray = IntArray(0)
)

object OrrerySnapshot {
    val names = arrayOf(
        "Меркурий", "Венера", "Земля", "Луна", "Марс", "Юпитер", "Ио",
        "Европа", "Ганимед", "Каллисто", "Сатурн", "Титан", "Энцелад"
    )
    val stages = arrayOf(
        "стерильный мир", "микробная жизнь", "сложная жизнь", "разумная жизнь",
        "индустриальная эпоха", "выход в космос", "межпланетная цивилизация", "мегаструктуры"
    )
    val intents = arrayOf(
        "колонизация", "наука", "рой Дайсона", "оборона",
        "вооружение", "торговля", "атака", "восстановление"
    )
    private val radius = floatArrayOf(5f, 8f, 9f, 3f, 6.5f, 24f, 3.2f, 3f, 4.2f, 4f, 20f, 4f, 2.4f)
    private val parent = intArrayOf(-1, -1, -1, 2, -1, -1, 5, 5, 5, 5, -1, 10, 10)
    private val caps = doubleArrayOf(0.0, 1e3, 1e5, 1e7, 1e10, 3e10, 1e11, 3e11)

    fun popText(p: Double): String = when {
        p >= 1e12 -> String.format(Locale.US, "%.1f трлн", p / 1e12)
        p >= 1e9 -> String.format(Locale.US, "%.1f млрд", p / 1e9)
        p >= 1e6 -> String.format(Locale.US, "%.1f млн", p / 1e6)
        p >= 1e3 -> String.format(Locale.US, "%.0f тыс", p / 1e3)
        else -> String.format(Locale.US, "%.0f", p)
    }

    private fun capOf(i: Int, stage: Int, capMul: Float): Double {
        val k = (radius[i] / 9f).toDouble() * (radius[i] / 9f)
        return caps[min(stage + 1, 7)] * k * (if (parent[i] >= 0) 0.0015 else 1.0) * capMul
    }

    fun read(c: Context): Snapshot {
        val ps = c.getSharedPreferences("orrery_state", Context.MODE_PRIVATE)
        val pf = c.getSharedPreferences("orrery_factions", Context.MODE_PRIVATE)
        val pr = c.getSharedPreferences("orrery_frontier", Context.MODE_PRIVATE)
        val pl = c.getSharedPreferences("orrery_legacy", Context.MODE_PRIVATE)

        val n = ps.getInt("n", 0)
        val time = ps.getLong("t", 0L)
        if (n != names.size || time == 0L) return Snapshot()

        val level = pl.getInt("level", 0)
        val capMul = 1f + 0.05f * level
        val stage = IntArray(n)
        val pop = DoubleArray(n)
        val prog = FloatArray(n)
        val scars = FloatArray(n)
        val ruined = BooleanArray(n)
        val dead = BooleanArray(n)
        val colony = IntArray(n) { -1 }
        val ring = BooleanArray(n)
        val path = IntArray(n) { -1 }
        val elev = BooleanArray(n)

        for (i in 0 until n) {
            val line = ps.getString("b$i", null) ?: continue
            val a = line.split('|')
            if (a.size < 12) continue
            stage[i] = (a[0].toIntOrNull() ?: 0).coerceIn(0, 7)
            pop[i] = a[1].toDoubleOrNull() ?: 0.0
            prog[i] = a[2].toFloatOrNull() ?: 0f
            scars[i] = a[3].toFloatOrNull() ?: 0f
            ruined[i] = a[4] == "1"
            dead[i] = a[5] == "1"
            colony[i] = a[7].toIntOrNull() ?: -1
            ring[i] = a[8] == "1"
            elev[i] = a[9] == "1"
            path[i] = ps.getInt("p$i", -1)
        }

        val factions = ArrayList<SnapFaction>()
        val fn = pf.getInt("n", 0)
        for (i in 0 until fn) {
            val line = pf.getString("f$i", null) ?: continue
            val a = line.split('|')
            if (a.size < 14) continue
            val home = a[1].toIntOrNull() ?: continue
            if (home !in 0 until n) continue
            factions.add(
                SnapFaction(
                    names[home], home, a[10] == "1",
                    (a[8].toIntOrNull() ?: 7).coerceIn(0, 7),
                    a[3].toFloatOrNull() ?: 0.5f, a[4].toFloatOrNull() ?: 0.5f,
                    a[5].toFloatOrNull() ?: 0.5f, a[6].toFloatOrNull() ?: 0.5f,
                    a[7].toFloatOrNull() ?: 0.5f
                )
            )
        }

        val owner = IntArray(n) { -1 }
        for (k in factions.indices) if (factions[k].alive) owner[factions[k].home] = k
        repeat(4) {
            for (i in 0 until n) {
                if (owner[i] < 0 && colony[i] in 0 until n && owner[colony[i]] >= 0) {
                    owner[i] = owner[colony[i]]
                }
            }
        }

        val rel = Array(3) { FloatArray(3) }
        for (i in 0 until 3) for (j in 0 until 3) rel[i][j] = pf.getFloat("r$i$j", 0f)

        val stars = ArrayList<SnapStar>()
        val dn = pr.getInt("dn", 0)
        for (i in 0 until dn) {
            val line = pr.getString("d$i", null) ?: continue
            val a = line.split('|')
            if (a.size < 5) continue
            stars.add(SnapStar(a[0], a[1].toFloatOrNull() ?: 0f, a[3] == "1"))
        }

        val arts = ArrayList<SnapArtifact>()
        val an = pl.getInt("an", 0)
        for (i in 0 until an) {
            val line = pl.getString("a$i", null) ?: continue
            val a = line.split('|')
            if (a.size < 3) continue
            val b = a[0].toIntOrNull() ?: continue
            if (b in 0 until n) arts.add(SnapArtifact(b, a[2] == "1"))
        }

        val chron = ArrayList<String>()
        val cn = pl.getInt("cn", 0)
        for (i in 0 until cn) pl.getString("c$i", null)?.let { chron.add(it) }

        var totalPop = 0.0
        var colonies = 0
        for (i in 0 until n) {
            totalPop += pop[i]
            if (colony[i] >= 0) colonies++
        }
        val swarm = ps.getFloat("swarm", 0f)
        val mega = ps.getFloat("mega", 0f)
        val pm = c.getSharedPreferences("orrery_mega", Context.MODE_PRIVATE)
        val megaPending = pm.getBoolean("pend", false)
        val cs = pm.getString("cand", "") ?: ""
        val megaCandidates = if (cs.isNotEmpty()) {
            val arr = ArrayList<Int>()
            for (t in cs.split(',')) t.toIntOrNull()?.let { arr.add(it) }
            arr.toIntArray()
        } else IntArray(0)
        val watts = totalPop * 2e4 + swarm * 3.8e26 * (0.15 + 0.85 * mega)
        val k = ((log10(max(1.0, watts)) - 6.0) / 10.0).toFloat().coerceIn(0f, 2.2f)

        val bodies = ArrayList<SnapBody>()
        for (i in 0 until n) {
            bodies.add(
                SnapBody(
                    i, names[i], stage[i], pop[i], capOf(i, stage[i], capMul),
                    prog[i], scars[i], ruined[i], dead[i], colony[i], ring[i], elev[i], owner[i],
                    path[i]
                )
            )
        }

        return Snapshot(
            true, time, (ps.getString("days", "0") ?: "0").toDoubleOrNull() ?: 0.0,
            swarm, mega, k, totalPop, colonies, bodies, factions, rel, stars,
            pr.getInt("sent", 0), pr.getInt("settled", 0), pr.getInt("lost", 0),
            level, pl.getInt("epoch", 1), arts, chron,
            megaPending, megaCandidates
        )
    }
}
