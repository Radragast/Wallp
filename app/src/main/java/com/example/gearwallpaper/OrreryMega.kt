package com.example.gearwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import java.util.Random
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class MegaEnv(
    val c: Canvas, val s: Float, val ys: Float, val sw: Float, val sh: Float,
    val d: Float, val t: Float, val camX: Float, val camY: Float, val shift: Float,
    val dot: Paint, val stroke: Paint, val glow: Paint, val disc: Paint,
    val small: Paint, val path: Path
)

class OrreryMega {
    var kind = -1
    var driftX = 0f
    var candidates = IntArray(0)
    var pending = false
    private var pendingTimer = 1200f
    private var lastKind = -1
    private var epochSeen = -1
    private var loaded = false
    private var saveT = 0f
    private var beamT = 0f
    private val rng = Random(5150L)
    private val pocketStars = ArrayList<Float>()

    val names = arrayOf(
        "Рой Дайсона", "Добыча гелия-3", "Разбор пояса", "Разбор Меркурия",
        "Двигатель Шкадова", "Подъём вещества", "Искусственная дыра", "Врата",
        "Вычислительный рой", "Кольцо системы", "Кузница звезды", "Карманная вселенная",
        "Хронохранилище", "Живой рой", "Луч Николла-Дайсона"
    )

    fun title(): String = if (kind in names.indices) names[kind] else ""

    fun scaleFor(b: SimBody): Float {
        if (kind == 3 && b.parent < 0 && b.radius == 5f) return 1f - 0.7f * progress
        return 1f
    }

    private var progress = 0f
    private var done = 0f

        private fun pickCandidates(f: OrreryFactions): IntArray {
        val ids = ArrayList<Int>()
        val w = ArrayList<Float>()
        fun add(i: Int, v: Float) {
            if (i == lastKind || v <= 0.02f) return
            ids.add(i); w.add(v)
        }
        var sci = 0f; var exp = 0f; var bio = 0f; var agg = 0f; var cau = 0f
        var best = -1; var bp = -1f
        for (k in 0 until f.count()) {
            if (!f.aliveOf(k)) continue
            val ww = f.scienceOf(k) + f.expansionOf(k)
            if (ww > bp) {
                bp = ww; best = k
                sci = f.scienceOf(k); exp = f.expansionOf(k)
                bio = f.bioOf(k); agg = f.aggressionOf(k); cau = f.cautionOf(k)
            }
        }
        add(0, 0.35f)
        add(1, 0.5f + exp * 0.3f)
        add(2, 0.5f + cau * 0.3f)
        add(3, 0.35f + exp * 0.4f)
        add(4, exp * 1.1f)
        add(5, sci * 0.7f)
        add(6, sci * 0.9f + agg * 0.4f)
        add(7, sci * 1.0f)
        add(8, sci * 1.1f)
        add(9, exp * 0.7f + cau * 0.4f)
        add(10, exp * 0.9f)
        add(11, sci * 0.6f + bio * 0.5f)
        add(12, cau * 1.0f)
        add(13, bio * 1.2f)
        add(14, agg * 1.2f)
        if (ids.isEmpty()) return IntArray(0)
        var total = 0f
        for (v in w) total += v
        val pairs = ArrayList<Pair<Int, Float>>()
        for (k in ids.indices) pairs.add(Pair(ids[k], w[k] / total))
        pairs.sortByDescending { it.second }
        val out = IntArray(min(3, pairs.size))
        for (i in out.indices) out[i] = pairs[i].first
        return out
    }

    fun pickCandidate(i: Int) {
        if (i in candidates) {
            kind = i
            pending = false
            candidates = IntArray(0)
        }
    }
    private fun pick(f: OrreryFactions): Int {
        var sci = 0f; var exp = 0f; var bio = 0f; var agg = 0f; var cau = 0f
        var best = -1; var bp = -1f
        for (k in 0 until f.count()) {
            if (!f.aliveOf(k)) continue
            val w = f.scienceOf(k) + f.expansionOf(k)
            if (w > bp) {
                bp = w; best = k
                sci = f.scienceOf(k); exp = f.expansionOf(k)
                bio = f.bioOf(k); agg = f.aggressionOf(k); cau = f.cautionOf(k)
            }
        }
        val ids = ArrayList<Int>()
        val w = ArrayList<Float>()
        fun add(i: Int, v: Float) {
            if (i == lastKind || v <= 0.02f) return
            ids.add(i); w.add(v)
        }
        add(0, 0.35f)
        add(1, 0.5f + exp * 0.3f)
        add(2, 0.5f + cau * 0.3f)
        add(3, 0.35f + exp * 0.4f)
        add(4, exp * 1.1f)
        add(5, sci * 0.7f)
        add(6, sci * 0.9f + agg * 0.4f)
        add(7, sci * 1.0f)
        add(8, sci * 1.1f)
        add(9, exp * 0.7f + cau * 0.4f)
        add(10, exp * 0.9f)
        add(11, sci * 0.6f + bio * 0.5f)
        add(12, cau * 1.0f)
        add(13, bio * 1.2f)
        add(14, agg * 1.2f)
        if (ids.isEmpty()) return 0
        var total = 0f
        for (v in w) total += v
        var r = rng.nextFloat() * total
        for (k in ids.indices) { r -= w[k]; if (r <= 0f) return ids[k] }
        return ids.last()
    }

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions, lg: OrreryLegacy, ctx: Context) {
        val p = ctx.getSharedPreferences("orrery_mega", Context.MODE_PRIVATE)
        if (!loaded) {
            loaded = true
            kind = p.getInt("kind", -1)
            lastKind = p.getInt("last", -1)
            epochSeen = p.getInt("ep", lg.epoch)
            driftX = p.getFloat("drift", 0f)
            pending = p.getBoolean("pend", false)
            pendingTimer = p.getFloat("ptim", 1200f)
            val cs = p.getString("cand", "") ?: ""
            if (cs.isNotEmpty()) {
                val arr = ArrayList<Int>()
                for (t in cs.split(',')) t.toIntOrNull()?.let { arr.add(it) }
                candidates = arr.toIntArray()
            }
        }
        progress = sim.swarm
        sim.frozenBody = if (kind == 12) 4 else -1
        done = sim.megaLevel
        if (lg.epoch != epochSeen) {
            epochSeen = lg.epoch
            lastKind = kind
            candidates = pickCandidates(f)
            if (candidates.isNotEmpty()) {
                kind = -1
                pending = true
                pendingTimer = 1200f
            } else {
                kind = pick(f)
            }
            driftX = 0f
            pocketStars.clear()
        }
        if (pending) {
            pendingTimer -= dt
            if (pendingTimer <= 0f) {
                kind = pick(f)
                pending = false
                candidates = IntArray(0)
            }
        }
        if (kind == 4) driftX = min(200f, driftX + dt * 0.5f * (0.3f + done))
        if (kind == 14) beamT += dt
        if (kind == 11 && pocketStars.isEmpty()) {
            val r = Random(77L)
            for (i in 0 until 50) {
                pocketStars.add(r.nextFloat()); pocketStars.add(r.nextFloat()); pocketStars.add(r.nextFloat())
            }
        }
        saveT += dt
        if (saveT >= 20f) {
            saveT = 0f
            val e = p.edit()
                .putInt("kind", kind).putInt("last", lastKind)
                .putInt("ep", epochSeen).putFloat("drift", driftX)
                .putBoolean("pend", pending).putFloat("ptim", pendingTimer)
                .putString("cand", candidates.joinToString(","))
            e.apply()
        }
    }

    private fun px(e: MegaEnv, x: Float) = (x - e.camX) * e.s + e.sw / 2f + e.shift
    private fun py(e: MegaEnv, y: Float) = (y * e.ys - e.camY) * e.s + e.sh / 2f
    private fun dp(e: MegaEnv, v: Float) = v * e.d

    fun draw(e: MegaEnv, sim: OrrerySim) {
        if (kind < 0) return
        if (progress <= 0.002f && done <= 0.002f) return
        if (kind == 1 && sim.bodies[5].destroyed) return
        if (kind == 3 && sim.bodies[0].destroyed) return
        when (kind) {
            1 -> helium(e, sim)
            2 -> belt(e)
            3 -> mercury(e, sim)
            4 -> shkadov(e)
            5 -> lifting(e)
            6 -> blackHole(e, sim)
            7 -> gate(e)
            8 -> brain(e)
            9 -> systemRing(e)
            10 -> forge(e, sim)
            11 -> pocket(e)
            12 -> vault(e, sim)
            13 -> living(e)
            14 -> beam(e)
        }
    }

    private fun helium(e: MegaEnv, sim: OrrerySim) {
        val j = sim.bodies[5]
        val cx = px(e, j.x); val cy = py(e, j.y)
        val r = max(3f, j.radius * e.s)
        e.stroke.strokeWidth = dp(e, 0.9f)
        for (k in 0 until 3) {
            val rr = r * (1.5f + k * 0.35f)
            e.stroke.color = Color.argb(90, 200, 220, 255)
            e.c.drawOval(RectF(cx - rr, cy - rr * 0.3f, cx + rr, cy + rr * 0.3f), e.stroke)
        }
        val n = (26 * progress).toInt()
        for (k in 0 until n) {
            val u = ((e.t * 0.05f + k.toFloat() / max(1, n)) % 1f)
            val x = cx + (px(e, 0f) - cx) * u
            val y = cy + (py(e, 0f) - cy) * u - sin(u * 3.14f) * dp(e, 40f)
            e.dot.color = Color.argb(170, 190, 225, 255)
            e.c.drawCircle(x, y, dp(e, 1.1f), e.dot)
        }
        val fx = cx + r * 2.4f; val fy = cy - r * 1.2f
        e.stroke.color = Color.argb(150, 230, 200, 130)
        e.c.drawCircle(fx, fy, dp(e, 5f), e.stroke)
    }

    private fun belt(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val n = ((1f - progress) * 110f).toInt()
        for (k in 0 until n) {
            val a = k * 2.3999f
            val rr = (420f + (k % 7) * 7f) * e.s
            e.dot.color = Color.argb(150, 180, 172, 160)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1f), e.dot)
        }
        val m = (14 * progress).toInt()
        for (k in 0 until m) {
            val u = ((e.t * 0.04f + k.toFloat() / max(1, m)) % 1f)
            val rr = (440f - u * 340f) * e.s
            val a = k * 1.7f + u
            e.dot.color = Color.argb(190, 235, 205, 140)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1.2f), e.dot)
        }
        val sx = cx + 400f * e.s; val sy = cy
        e.stroke.strokeWidth = dp(e, 1f)
        e.stroke.color = Color.argb((170 * progress).toInt(), 150, 235, 255)
        val g = dp(e, 6f) + dp(e, 14f) * done
        for (k in 0 until 3) {
            e.c.drawLine(sx - g, sy - g + k * g, sx + g, sy - g + k * g, e.stroke)
            e.c.drawLine(sx - g + k * g, sy - g, sx - g + k * g, sy + g, e.stroke)
        }
    }

    private fun mercury(e: MegaEnv, sim: OrrerySim) {
        val m = sim.bodies[0]
        val mx = px(e, m.x); val my = py(e, m.y)
        val cx = px(e, 0f); val cy = py(e, 0f)
        val n = (30 * progress).toInt()
        for (k in 0 until n) {
            val u = ((e.t * 0.06f + k.toFloat() / max(1, n)) % 1f)
            val x = mx + (cx - mx) * u
            val y = my + (cy - my) * u + sin(u * 3.14f) * dp(e, 30f)
            e.dot.color = Color.argb(180, 210, 195, 175)
            e.c.drawCircle(x, y, dp(e, 1.1f), e.dot)
        }
        val cnt = (60 * progress).toInt()
        for (k in 0 until cnt) {
            val a = k * 2.3999f + e.t * 0.02f
            val rr = (72f + (k % 4) * 6f) * e.s
            e.dot.color = Color.argb(190, 235, 200, 130)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1.1f), e.dot)
        }
    }

    private fun shkadov(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val r = max(4f, 34f * e.s) * 2.6f
        e.stroke.strokeWidth = dp(e, 3f)
        e.stroke.color = Color.argb((200 * (0.3f + progress * 0.7f)).toInt(), 255, 235, 190)
        e.c.drawArc(RectF(cx - r, cy - r, cx + r, r + cy), 100f, 160f, false, e.stroke)
        val pl = r * 2.4f
        e.glow.shader = LinearGradient(cx, cy, cx - pl, cy,
            intArrayOf(Color.argb((110 * done).toInt(), 255, 210, 140), Color.argb(0, 200, 120, 40)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        e.c.drawRect(cx - pl, cy - r * 0.35f, cx, cy + r * 0.35f, e.glow)
        e.glow.shader = null
    }

    private fun lifting(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val r = max(3f, 34f * e.s)
        val len = r * 4f * progress
        e.glow.shader = LinearGradient(cx, cy - r, cx, cy - r - len,
            intArrayOf(Color.argb(200, 255, 240, 200), Color.argb(0, 255, 170, 80)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        val w = dp(e, 3f) + dp(e, 5f) * progress
        e.c.drawRect(cx - w, cy - r - len, cx + w, cy - r, e.glow)
        e.glow.shader = null
        val rr = (110f + done * 40f) * e.s
        e.stroke.strokeWidth = dp(e, 2f) + dp(e, 4f) * done
        e.stroke.color = Color.argb(160, 255, 200, 130)
        e.c.drawOval(RectF(cx - rr, cy - rr * e.ys * 0.4f, cx + rr, cy + rr * e.ys * 0.4f), e.stroke)
    }

    private fun blackHole(e: MegaEnv, sim: OrrerySim) {
        val bx = px(e, 210f); val by = py(e, -140f)
        val r = dp(e, 8f) + dp(e, 10f) * progress
        e.glow.shader = RadialGradient(bx, by, r * 4f,
            intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(190, 255, 190, 110), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0.33f, 0.5f, 1f), Shader.TileMode.CLAMP)
        e.c.drawCircle(bx, by, r * 4f, e.glow)
        e.glow.shader = null
        e.dot.color = Color.BLACK
        e.c.drawCircle(bx, by, r, e.dot)
        e.stroke.strokeWidth = dp(e, 1.4f)
        e.stroke.color = Color.argb(220, 255, 225, 170)
        e.c.drawCircle(bx, by, r * 1.45f, e.stroke)
        val j = sim.bodies[5]
        val jx = px(e, j.x); val jy = py(e, j.y)
        val n = (16 * progress).toInt()
        for (k in 0 until n) {
            val u = ((e.t * 0.07f + k.toFloat() / max(1, n)) % 1f)
            e.dot.color = Color.argb(160, 255, 205, 150)
            e.c.drawCircle(jx + (bx - jx) * u, jy + (by - jy) * u - sin(u * 3.14f) * dp(e, 26f), dp(e, 1f), e.dot)
        }
    }

    private fun gate(e: MegaEnv) {
        val gx = px(e, -280f); val gy = py(e, 180f)
        val base = dp(e, 18f) + dp(e, 34f) * progress
        for (k in 0 until 6) {
            val rr = base * (1f - k * 0.13f)
            e.stroke.strokeWidth = dp(e, 1.2f)
            e.stroke.color = Color.argb(150 - k * 18, if (k % 2 == 0) 140 else 210, 170, 255)
            e.c.save()
            e.c.translate(gx, gy)
            e.c.rotate(e.t * 14f + k * 15f)
            e.c.drawOval(-rr, -rr * 0.6f, rr, rr * 0.6f, e.stroke)
            e.c.restore()
        }
        for (k in 0 until 8) {
            val u = ((e.t * 0.12f + k * 0.125f) % 1f)
            val rr = base * 2.2f * (1f - u)
            val a = k * 0.785f
            e.dot.color = Color.argb((200 * u).toInt(), 210, 235, 255)
            e.c.drawCircle(gx + cos(a) * rr, gy + sin(a) * rr * 0.6f, dp(e, 1.2f), e.dot)
        }
    }

    private fun brain(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val n = (100 * progress).toInt()
        val xs = FloatArray(n); val ys2 = FloatArray(n)
        for (k in 0 until n) {
            val a = k * 2.3999f
            val rr = (74f + (k % 6) * 7f) * e.s
            xs[k] = cx + cos(a) * rr; ys2[k] = cy + sin(a) * rr * e.ys
        }
        e.stroke.strokeWidth = dp(e, 0.6f)
        e.stroke.color = Color.argb(60, 120, 190, 240)
        var lines = 0
        for (k in 0 until n - 1) {
            if (lines >= 50) break
            e.c.drawLine(xs[k], ys2[k], xs[k + 1], ys2[k + 1], e.stroke)
            lines++
        }
        for (k in 0 until n) {
            e.dot.color = Color.argb(200, 150, 205, 245)
            e.c.drawCircle(xs[k], ys2[k], dp(e, 1f), e.dot)
        }
        for (p in 0 until 2) {
            val u = ((e.t * 0.2f + p * 0.5f) % 1f)
            val idx = (u * max(1, n - 1)).toInt()
            if (idx < n) {
                e.dot.color = Color.argb(230, 220, 245, 255)
                e.c.drawCircle(xs[idx], ys2[idx], dp(e, 2f), e.dot)
            }
        }
    }

    private fun systemRing(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val rr = 1050f * e.s
        e.stroke.strokeWidth = dp(e, 1.6f)
        for (k in 0 until 3) {
            val r2 = rr * (1f + k * 0.02f)
            e.stroke.color = Color.argb(110 - k * 25, 225, 215, 190)
            e.c.drawOval(RectF(cx - r2, cy - r2 * e.ys, cx + r2, cy + r2 * e.ys), e.stroke)
        }
        val n = (40 * progress).toInt()
        for (k in 0 until n) {
            val a = k * 6.2832f / max(1, n) + e.t * 0.01f
            e.dot.color = Color.argb(200, 255, 235, 190)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1.3f), e.dot)
        }
    }

    private fun forge(e: MegaEnv, sim: OrrerySim) {
        val fx = px(e, 1500f); val fy = py(e, -900f)
        val r = dp(e, 3f) + dp(e, 16f) * done
        e.glow.shader = RadialGradient(fx, fy, max(1f, r * 6f),
            intArrayOf(Color.argb(220, 255, 235, 200), Color.argb(70, 255, 170, 90), Color.argb(0, 180, 90, 30)),
            floatArrayOf(0f, 0.3f, 1f), Shader.TileMode.CLAMP)
        e.c.drawCircle(fx, fy, r * 6f, e.glow)
        e.glow.shader = null
        e.dot.color = Color.rgb(255, 246, 226)
        e.c.drawCircle(fx, fy, r, e.dot)
        if (done > 0.2f) {
            for (b in sim.bodies) {
                val bx = px(e, b.x); val by = py(e, b.y)
                val br = max(2f, b.radius * e.s)
                val dx = fx - bx; val dy = fy - by
                val d = max(1f, sqrt(dx * dx + dy * dy))
                e.stroke.strokeWidth = dp(e, 1f)
                e.stroke.color = Color.argb((90 * done).toInt(), 255, 225, 180)
                val ox = dx / d * br * 0.85f; val oy = dy / d * br * 0.85f
                e.c.drawCircle(bx + ox, by + oy, br * 0.35f, e.stroke)
            }
        }
    }

    private fun pocket(e: MegaEnv) {
        val cx = px(e, -420f); val cy = py(e, -320f)
        val r = (180f + 420f * progress) * e.s
        e.c.save()
        e.path.rewind()
        e.path.addCircle(cx, cy, r, Path.Direction.CW)
        e.c.clipPath(e.path)
        e.dot.color = Color.argb(70, 60, 30, 90)
        e.c.drawCircle(cx, cy, r, e.dot)
        var i = 0
        while (i + 2 < pocketStars.size) {
            val a = pocketStars[i] * 6.2832f
            val rr = pocketStars[i + 1] * r
            val br = 0.5f + pocketStars[i + 2] * 1.4f
            e.dot.color = Color.argb(200, 235, 200, 255)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr, dp(e, br), e.dot)
            i += 3
        }
        e.c.restore()
        e.stroke.strokeWidth = dp(e, 1.4f)
        e.stroke.color = Color.argb(150, 200, 160, 255)
        e.c.drawCircle(cx, cy, r, e.stroke)
        e.stroke.color = Color.argb(70, 230, 210, 255)
        e.c.drawCircle(cx, cy, r * 1.03f, e.stroke)
    }

    private fun vault(e: MegaEnv, sim: OrrerySim) {
        val b = sim.bodies[4]
        val cx = px(e, b.x); val cy = py(e, b.y)
        val r = max(3f, b.radius * e.s) * (1.5f + 0.4f * progress)
        e.stroke.strokeWidth = dp(e, 1.2f)
        e.stroke.color = Color.argb(170, 190, 230, 255)
        e.c.drawCircle(cx, cy, r, e.stroke)
        e.c.drawOval(RectF(cx - r, cy - r * 0.4f, cx + r, cy + r * 0.4f), e.stroke)
        for (k in 0 until 6) {
            val a = k * 1.0472f
            e.c.drawLine(cx, cy, cx + cos(a) * r, cy + sin(a) * r, e.stroke)
        }
        e.small.color = Color.argb(160, 190, 230, 255)
        e.small.textAlign = Paint.Align.CENTER
        e.c.drawText("[время остановлено]", cx, cy + r + dp(e, 12f), e.small)
        e.small.textAlign = Paint.Align.LEFT
    }

    private fun living(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val n = (90 * progress).toInt()
        for (k in 0 until n) {
            val a = k * 2.3999f + sin(e.t * 0.3f + k) * 0.12f
            val lob = 1f + 0.22f * sin(a * 3f + e.t * 0.2f)
            val rr = (76f + (k % 5) * 7f) * lob * e.s
            e.dot.color = Color.argb(190, 130, 235, 190)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1.3f), e.dot)
        }
    }

    private fun beam(e: MegaEnv) {
        val cx = px(e, 0f); val cy = py(e, 0f)
        val n = (80 * progress).toInt()
        for (k in 0 until n) {
            val a = k * 2.3999f
            val rr = (72f + (k % 4) * 6f) * e.s
            e.dot.color = Color.argb(190, 235, 200, 130)
            e.c.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * e.ys, dp(e, 1.1f), e.dot)
        }
        if (done < 0.5f) return
        val ph = beamT % 45f
        if (ph > 3f) return
        val k = 1f - ph / 3f
        val a = 0.7f
        val len = max(e.sw, e.sh) * 1.3f
        e.c.save()
        e.c.translate(cx, cy)
        e.c.rotate(a * 57.3f)
        e.glow.shader = LinearGradient(0f, 0f, len, 0f,
            intArrayOf(Color.argb((230 * k).toInt(), 255, 245, 220), Color.argb(0, 255, 190, 90)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        val w = dp(e, 2f) + dp(e, 4f) * k
        e.c.drawRect(0f, -w, len, w, e.glow)
        e.glow.shader = null
        e.c.restore()
    }
}
