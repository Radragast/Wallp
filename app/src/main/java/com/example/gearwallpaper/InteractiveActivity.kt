package com.example.gearwallpaper

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class InteractiveActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var surface: SurfaceView
    private lateinit var holder: SurfaceHolder
    private lateinit var sim: OrrerySim
    private lateinit var factions: OrreryFactions
    private lateinit var frontier: OrreryFrontier
    private lateinit var legacy: OrreryLegacy
    private lateinit var mega: OrreryMega
    private lateinit var paths: OrreryPaths
    private lateinit var traffic: OrreryTraffic
    private lateinit var camera: OrreryCamera
    private lateinit var settings: OrreryPrefs.Settings

    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG)

    private var sw = 0f
    private var sh = 0f
    private var density = 1f
    private var running = false
    private var lastT = 0L
    private var t = 0.0
    private val thread = Thread { loop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        density = resources.displayMetrics.density

        sim = OrrerySim()
        factions = OrreryFactions()
        frontier = OrreryFrontier()
        legacy = OrreryLegacy()
        mega = OrreryMega()
        paths = OrreryPaths()
        traffic = OrreryTraffic()
        camera = OrreryCamera(this)
        settings = OrreryPrefs.read(getSharedPreferences(OrreryPrefs.NAME, MODE_PRIVATE))

        OrreryState.restore(this, sim, factions, frontier, legacy, settings)
        sim.capMul = OrreryLegacy().capMul()


        surface = SurfaceView(this)
        holder = surface.holder
        holder.addCallback(this)
        setContentView(surface)
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        running = true
        lastT = System.currentTimeMillis()
        thread.start()
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {
        sw = w.toFloat()
        sh = hh.toFloat()
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        running = false
        thread.join()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return camera.onTouch(event)
    }

    override fun onPause() {
        super.onPause()
        OrreryState.store(this, sim)
    }

    private fun dp(v: Float) = v * density

    private fun loop() {
        while (running) {
            val now = System.currentTimeMillis()
            val dt = ((now - lastT) / 1000f).coerceIn(0f, 0.1f)
            lastT = now
            t += dt

            sim.update(dt, settings.speed)
            factions.update(dt, sim, settings)
            frontier.update(dt, sim, factions, settings)
            legacy.update(dt, sim, factions, frontier, settings)
            mega.update(dt, sim, factions, legacy, this)
            paths.update(dt, sim, factions)
            traffic.update(dt, sim, factions)

            val canvas: Canvas? = holder.lockCanvas()
            if (canvas != null) {
                camera.frame(dt, sw, sh, 0f, 1f,
                    min(sw, sh) / 1700f * settings.systemScale, settings.planetSize, sim.bodies)
                render(canvas)
                holder.unlockCanvasAndPost(canvas)
            }
            Thread.sleep(16)
        }
    }

    private fun px(x: Float) = (x - camera.x) * (min(sw, sh) / 1700f * settings.systemScale * camera.zoom) + sw / 2f
    private fun py(y: Float) = (y - camera.y) * (min(sw, sh) / 1700f * settings.systemScale * camera.zoom) + sh / 2f
    private fun rad(b: SimBody) = max(1.2f, b.radius * (min(sw, sh) / 1700f * settings.systemScale * camera.zoom) * settings.planetSize)

    private fun render(canvas: Canvas) {
        canvas.drawColor(Color.rgb(3, 5, 11))

        for (b in sim.bodies) {
            if (b.destroyed) continue
            val cx = px(b.x)
            val cy = py(b.y)
            val r = rad(b)
            if (cx < -r * 2 || cx > sw + r * 2 || cy < -r * 2 || cy > sh + r * 2) continue

            disc.shader = RadialGradient(cx, cy, r,
                intArrayOf(b.c1, b.c2), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r, disc)
            disc.shader = null

            if (b.ringBuilt) {
                stroke.strokeWidth = dp(1.2f)
                stroke.color = Color.argb(180, 235, 205, 140)
                canvas.drawOval(RectF(cx - r * 1.8f, cy - r * 0.3f, cx + r * 1.8f, cy + r * 0.3f), stroke)
            }
            if (b.elevator) {
                stroke.strokeWidth = dp(1f)
                stroke.color = Color.argb(160, 200, 230, 255)
                canvas.drawLine(cx, cy - r, cx, cy - r * 3.5f, stroke)
            }
        }

        stroke.strokeWidth = dp(0.6f)
        stroke.color = Color.argb(40, 120, 180, 225)
        for (b in sim.bodies) {
            if (b.parent < 0 && !b.destroyed) {
                val r = b.orbit * (min(sw, sh) / 1700f * settings.systemScale * camera.zoom)
                canvas.drawOval(RectF(px(0f) - r, py(0f) - r, px(0f) + r, py(0f) + r), stroke)
            }
        }

        for (s in traffic.ships) {
            val x = px(s.x); val y = py(s.y)
            if (x < -40f || x > sw + 40f || y < -40f || y > sh + 40f) continue
            if (s.kind == 0) {
                stroke.strokeWidth = dp(0.8f)
                stroke.color = Color.argb(60, 235, 205, 140)
                canvas.drawLine(px(s.tx2), py(s.ty2), x, y, stroke)
                dot.color = Color.argb(220, 240, 214, 150)
                canvas.drawCircle(x, y, dp(1.3f), dot)
            } else if (s.flash > 0f) {
                val k = (s.flash / 0.7f).coerceIn(0f, 1f)
                stroke.strokeWidth = dp(1.2f)
                stroke.color = Color.argb((170 * k).toInt(), 255, 120, 80)
                canvas.drawCircle(x, y, dp(3f) + (1f - k) * dp(11f), stroke)
                dot.color = Color.argb((220 * k).toInt(), 255, 195, 150)
                canvas.drawCircle(x, y, dp(1.6f) * k, dot)
            } else {
                stroke.strokeWidth = dp(0.8f)
                stroke.color = Color.argb(70, 255, 110, 80)
                canvas.drawLine(px(s.tx2), py(s.ty2), x, y, stroke)
                dot.color = Color.argb(220, 255, 120, 90)
                canvas.drawCircle(x, y, dp(1.3f), dot)
            }
        }

        small.color = Color.rgb(200, 220, 240)
        small.textSize = dp(14f)
        canvas.drawText("Интерактивный режим · тап назад для выхода", dp(16f), dp(32f), small)
    }
}
