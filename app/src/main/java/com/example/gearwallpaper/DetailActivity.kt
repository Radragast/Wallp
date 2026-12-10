package com.example.gearwallpaper

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailActivity : Activity() {
    private lateinit var col: LinearLayout
    private var d = 1f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        d = resources.displayMetrics.density
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(40))
            setBackgroundColor(Color.rgb(6, 9, 16))
        }
        setContentView(ScrollView(this).apply { addView(col) })
        render()
    }

    private fun dp(v: Int) = (v * d).toInt()
    private fun pct(v: Float) = (v * 100).toInt().toString() + "%"
    private fun f2(v: Float) = String.format(Locale.US, "%.2f", v)

    private fun bar(v: Float): String {
        val n = (v.coerceIn(0f, 1f) * 10).toInt()
        val sb = StringBuilder()
        for (i in 0 until 10) sb.append(if (i < n) '█' else '░')
        return sb.toString()
    }

    private fun head(s: String) {
        col.addView(TextView(this).apply {
            text = s
            textSize = 13f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.rgb(201, 162, 39))
            setPadding(0, dp(20), 0, dp(6))
        })
    }

    private fun line(s: String, dim: Boolean = false) {
        col.addView(TextView(this).apply {
            text = s
            textSize = if (dim) 12f else 14f
            setTextColor(if (dim) Color.rgb(150, 172, 196) else Color.rgb(232, 240, 248))
            setPadding(0, dp(2), 0, dp(2))
        })
    }

    private fun button(s: String, act: () -> Unit) {
        col.addView(Button(this).apply {
            text = s
            isAllCaps = false
            setOnClickListener { act() }
        })
    }
    private fun addSpark(data: List<Float>, ep: List<Int>, label: String, value: String, color: Int) {
        col.addView(SparkView(this, data, ep, label, value, color, 72))
        col.addView(TextView(this).apply { height = dp(8) })
    }
    
    private val pathNames = arrayOf("био", "маш", "рой", "созерц")
    private fun render() {
        col.removeAllViews()
        val s = OrrerySnapshot.read(this)

        col.addView(TextView(this).apply {
            text = "Подробная сводка"
            textSize = 22f
            setTextColor(Color.rgb(228, 199, 124))
        })

        if (!s.exists) {
            line("Снимок ещё не создан. Включи обои на несколько секунд и вернись.", true)
            button("Обновить") { render() }
            return
        }

        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(s.time))
        line("Эпоха " + s.epoch + " · K " + f2(s.k))
        line("Рой " + pct(s.swarm) + " · инженерия " + pct(s.mega) + " · наследие " + s.level, true)
        line("Снимок от " + stamp + " · обновляется раз в 30 секунд", true)

        head("СИСТЕМА")
        line("Население — " + OrrerySnapshot.popText(s.totalPop))
        line("Колоний " + s.colonies + " · фракций " + s.factions.size +
            " · сутки " + s.days.toInt(), true)

        head("МЕГАПРОЕКТ")
        val megaNames = arrayOf(
            "Рой Дайсона", "Добыча гелия-3", "Разбор пояса", "Разбор Меркурия",
            "Двигатель Шкадова", "Подъём вещества", "Искусственная дыра", "Врата",
            "Вычислительный рой", "Кольцо системы", "Кузница звезды", "Карманная вселенная",
            "Хронохранилище", "Живой рой", "Луч Николла-Дайсона"
        )
        if (s.megaPending) {
            line("Система предлагает выбрать проект:", true)
            for (i in s.megaCandidates) {
                if (i in megaNames.indices) {
                    col.addView(Button(this).apply {
                        text = megaNames[i]
                        isAllCaps = false
                        setOnClickListener {
                            OrreryMegaPicker.pick(i)
                            render()
                        }
                    })
                    col.addView(TextView(this).apply { height = dp(4) })
                }
            }
            line("Если не выбрать, система решит сама через 20 минут.", true)
        } else {
            val kind = OrreryMegaPicker.currentKind()
            line(if (kind in megaNames.indices) "Активен: " + megaNames[kind]
                else "Проект ещё не выбран", true)
        }

        head("ГРАФИКИ")
        val h = OrreryHistory.read(this)
        if (h.pop.size < 2) {
            line("История накапливается: снимок раз в 30 секунд.", true)
        } else {
            line("Окно " + (h.pop.size * h.stepSec / 60) + " мин · шаг " + h.stepSec +
                " с · пунктир — смена эпохи", true)
            addSpark(h.pop, h.epochs, "НАСЕЛЕНИЕ · log",
                OrrerySnapshot.popText(s.totalPop), Color.rgb(140, 230, 255))
            addSpark(h.k, h.epochs, "ИНДЕКС K", f2(s.k), Color.rgb(228, 199, 124))
            addSpark(h.colonies, h.epochs, "КОЛОНИИ",
                s.colonies.toString(), Color.rgb(150, 240, 190))
            addSpark(h.factions, h.epochs, "ФРАКЦИИ",
                s.factions.size.toString(), Color.rgb(200, 170, 255))
        }

        head("МИРЫ")
        for (b in s.bodies) {
            var t = b.name + " — " + OrrerySnapshot.stages[b.stage]
            if (b.destroyed) t += " · уничтожен"
            else if (b.ruined) t += " · руины"
            if (b.colonyOf >= 0) t += " · колония"
            line(t)
            if (b.pop > 0.0 || b.stage > 0) {
                var sub = OrrerySnapshot.popText(b.pop) + " из " +
                    OrrerySnapshot.popText(b.cap) + " · рост " + pct(b.prog) +
                    " · шрамы " + pct(b.scars)
                if (b.owner >= 0 && b.owner < s.factions.size) sub += " · " + s.factions[b.owner].name
                if (b.ring) sub += " · кольцо"
                if (b.elevator) sub += " · лифт"
                if (b.path in pathNames.indices) sub += " · " + pathNames[b.path]
                line(sub, true)
            }
        }

        head("УКЛАДЫ")
        line("био — выше предел, мягче · маш — наука, ниже предел · рой — быстрые колонии · созерц — тихо и мало", true)

        head("ФРАКЦИИ")
        if (s.factions.isEmpty()) line("Пока ни одной.", true)
        for (i in s.factions.indices) {
            val f = s.factions[i]
            var t = f.name + " · " + OrrerySnapshot.intents[f.intent]
            if (!f.alive) t += " · вымерла"
            line(t)
            line("экспансия    " + bar(f.expansion) + "  " + f2(f.expansion), true)
            line("наука        " + bar(f.science) + "  " + f2(f.science), true)
            line("агрессия     " + bar(f.aggression) + "  " + f2(f.aggression), true)
            line("осторожность " + bar(f.caution) + "  " + f2(f.caution), true)
            line("биосфера     " + bar(f.bio) + "  " + f2(f.bio), true)
            val rel = StringBuilder("отношения:")
            for (j in s.factions.indices) {
                if (j == i) continue
                rel.append(" ").append(s.factions[j].name).append(" ").append(f2(s.relations[i][j]))
            }
            if (s.factions.size > 1) line(rel.toString(), true)
        }

        head("ФРОНТИР")
        line("Ковчегов " + s.arksSent + " · освоено " + s.settled + " · зондов потеряно " + s.probesLost)
        if (s.stars.isEmpty()) line("Целей пока не найдено.", true)
        for (st in s.stars) {
            line(st.star + " · " + f2(st.ly) + " св. лет · " +
                (if (st.settled) "освоена" else "цель"), true)
        }

        head("НАСЛЕДИЕ")
        line("Уровень " + s.level + " · эпоха " + s.epoch)
        if (s.artifacts.isEmpty()) line("Артефактов нет.", true)
        for (a in s.artifacts) {
            line(OrrerySnapshot.names[a.body] + " — " +
                (if (a.found) "найден" else "не найден"), true)
        }
        if (s.chronicle.isNotEmpty()) {
            head("ЛЕТОПИСЬ")
            for (c in s.chronicle) line(c, true)
        }

        col.addView(TextView(this).apply { height = dp(20) })
        button("Обновить") { render() }
        button("Летопись эпох") { startActivity(Intent(this, StoryActivity::class.java)) }
    }
}
