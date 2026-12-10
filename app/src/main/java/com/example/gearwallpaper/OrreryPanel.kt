package com.example.gearwallpaper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.util.Locale

class OrreryPanel {
    var forecast = ""
    var epochTitle = ""
    var chronicle: List<String> = emptyList()
    private val queue = ArrayList<String>()
    private var text = ""
    private var x = 0f
    private var place = false
    private var active = false
    private var wait = 45f
    private var notifyTimer = 5f
    private var dens = 1f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG)
    private val intents = arrayOf(
        "колонизация", "наука", "рой Дайсона", "оборона",
        "вооружение", "торговля", "атака", "восстановление"
    )

    init {
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        shade.typeface = paint.typeface
        shade.color = Color.argb(225, 0, 0, 0)
    }

    fun push(s: String) {
        if (s.isEmpty()) return
        if (queue.isNotEmpty() && queue.last() == s) return
        queue.add(s)
        while (queue.size > 10) queue.removeAt(0)
    }

    fun update(dt: Float, ctx: Context, sim: OrrerySim, f: OrreryFactions,
               fr: OrreryFrontier, st: OrreryPrefs.Settings) {
        if (st.ticker) {
            if (active) {
                if (!place) {
                    paint.textSize = 13f * dens
                    x -= dt * 110f * dens
                    if (x < -paint.measureText(text) - 40f * dens) {
                        active = false
                        wait = 140f + (Math.random() * 90f).toFloat()
                    }
                }
            } else {
                wait -= dt
                if (wait <= 0f && queue.isNotEmpty()) {
                    text = queue.removeAt(0)
                    active = true
                    place = true
                }
            }
        } else active = false

        notifyTimer -= dt
        if (notifyTimer <= 0f) {
            notifyTimer = 30f
            if (st.panel) post(ctx, sim, f, fr) else cancel(ctx)
        }
    }

    fun drawTicker(canvas: Canvas, w: Float, h: Float, density: Float) {
        dens = density
        if (!active || text.isEmpty()) return
        paint.textSize = 13f * density
        shade.textSize = paint.textSize
        if (place) {
            x = w
            place = false
        }
        val y = h - 96f * density
        val o = density
        canvas.drawText(text, x - o, y, shade)
        canvas.drawText(text, x + o, y, shade)
        canvas.drawText(text, x, y - o, shade)
        canvas.drawText(text, x, y + o, shade)
        paint.color = Color.rgb(242, 247, 252)
        canvas.drawText(text, x, y, paint)
    }

    private fun cancel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(4101)
    }

    private fun post(ctx: Context, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.areNotificationsEnabled()) return
        val ch = NotificationChannel("orrery_stats", "Состояние системы", NotificationManager.IMPORTANCE_LOW)
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)

        val lines = ArrayList<String>()
        val pm = ctx.getSharedPreferences("orrery_mega", Context.MODE_PRIVATE)
        if (pm.getBoolean("pend", false)) {
            lines.add("Выбери мегапроект → тап на уведомление")
        }
        if (forecast.isNotEmpty()) lines.add(forecast)
        for (i in 0 until f.count()) {
            val home = sim.bodies[f.homeOf(i)]
            val it = f.intentOf(i)
            val goal = if (it in intents.indices) intents[it] else "—"
            lines.add(f.nameOf(i) + " · " + goal + " · " + sim.popText(home.pop))
        }
        lines.add("Целей " + fr.discoveries.size + " · ковчегов " + fr.arksSent +
            " · колоний за системой " + fr.settled)
        val sorted = sim.bodies.sortedByDescending { it.pop }
        var shown = 0
        for (b in sorted) {
            if (b.pop <= 0.0 || shown >= 4) continue
            lines.add(b.name + " — " + sim.popText(b.pop) + " · " + sim.stageName(b.stage))
            shown++
        }
        for (l in chronicle.takeLast(3)) lines.add("Летопись: $l")

        val style = Notification.InboxStyle()
        for (l in lines.take(10)) style.addLine(l)
        style.setSummaryText("Рой " + (sim.swarm * 100).toInt() + "% · инженерия " +
            (sim.megaLevel * 100).toInt() + "% · наследие есть")

        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, DetailActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(ctx, "orrery_stats")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi)
            .setContentTitle((if (epochTitle.isEmpty()) "Система" else epochTitle) +
                " · K " + String.format(Locale.US, "%.2f", sim.kIndex))
            .setContentText("Фракций " + f.count() + " · колоний " + sim.colonies)
            .setStyle(style)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()
        nm.notify(4101, n)
    }
}
