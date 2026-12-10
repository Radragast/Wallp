package com.example.gearwallpaper

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder
import java.util.Calendar
import java.util.Locale
import java.util.Random
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class OrreryStar(val x: Float, val y: Float, val r: Float, val ph: Float, val a: Int)

class OrreryWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = OrreryEngine()

    inner class OrreryEngine : Engine(), Choreographer.FrameCallback {
        private val minFrameNanos = 33_000_000L
        @Volatile private var visible = false
        @Volatile private var surfaceValid = false
        @Volatile private var surfaceW = 0
        @Volatile private var surfaceH = 0
        @Volatile private var layoutDirty = true
        @Volatile private var xOffset = 0.5f
        @Volatile private var pages = 1
        @Volatile private var settings = OrreryPrefs.Settings()

        private val startTime = System.nanoTime()
        private var lastT = 0.0
        private val threadLock = Any()
        private var renderThread: HandlerThread? = null
        private var renderHandler: Handler? = null
        private var choreographer: Choreographer? = null
        private var frameScheduled = false
        private var lastFrameNanos = 0L

        private val prefs = this@OrreryWallpaperService.getSharedPreferences(OrreryPrefs.NAME, MODE_PRIVATE)
        private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                OrreryPrefs.FORCE_RANDOM -> sim.pendingRandom = true
                OrreryPrefs.FORCE_CAT -> sim.pendingCat = true
                OrreryPrefs.FORCE_RESTORE -> demiurge.requestAll = true
                OrreryPrefs.FORCE_WIPE -> pendingWipe = true
                OrreryPrefs.FORCE_FINALE -> legacy.forceNow = true
            }
            settings = OrreryPrefs.read(prefs)
            layoutDirty = true
            updateSensor()
        }

        private val sensorManager =
            this@OrreryWallpaperService.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        private val tiltSensor: Sensor? =
            sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        @Volatile private var tiltX = 0f
        @Volatile private var tiltY = 0f
        private var sensorRegistered = false
        private val sensorListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val nx = (e.values[0] / 9.81f).coerceIn(-1f, 1f)
                val ny = (e.values[1] / 9.81f).coerceIn(-1f, 1f)
                tiltX += (-nx - tiltX) * 0.12f
                tiltY += (ny - tiltY) * 0.12f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        private var charging = false
        private var batteryLevel = 1f
        private var batteryTimer = 0f
        private var saveTimer = 0f
        private var stateLoaded = false
        private val factions = OrreryFactions()
        private val frontier = OrreryFrontier()
        private val panel = OrreryPanel()
        private val news = OrreryNews()
        private val traffic = OrreryTraffic()
        private var pendingWipe = false
        private val legacy = OrreryLegacy()
        private val mega = OrreryMega()
        private val demiurge = OrreryDemiurge()

        private val sim = OrrerySim()
        private val rng = Random(7L)
        private var stars = emptyList<OrreryStar>()
        private val tex = HashMap<Int, Bitmap>()
        private val tints = HashMap<Int, PorterDuffColorFilter>()
        private var shadeBmp: Bitmap? = null
        private var glowBmp: Bitmap? = null

        private var density = 1f
        private var baseScale = 1f
        private var sw = 0f
        private var sh = 0f
        private var yScale = 0.6f
        private var s = 1f
        private var pageShift = 0f
        private var camX = 0f
        private var camY = 0f
        private var camZoom = 1f
        private var shotT = 0f
        private var targetIdx = 2
        private var closeZ = 4f
        private val wideZ = 1f
        private val inDur = 7f
        private val holdDur = 5f
        private val outDur = 13f
        private val wideDur = 9f

        private val bg = Paint()
        private val nebA = Paint()
        private val nebB = Paint()
        private val vig = Paint()
        private val orb = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
        private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val cardFill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val cardEdge = Paint(Paint.ANTI_ALIAS_FLAG)
        private val title = Paint(Paint.ANTI_ALIAS_FLAG)
        private val body = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tag = Paint(Paint.ANTI_ALIAS_FLAG)
        private val small = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val cal = Calendar.getInstance()

        init {
            // Явно разрешить экрану гаснуть
            try {
                val method = WallpaperService.Engine::class.java.getDeclaredMethod("setWakeLockEnabled", Boolean::class.javaPrimitiveType)
                method.isAccessible = true
                method.invoke(this, false)
            } catch (_: Exception) {}
            settings = OrreryPrefs.read(prefs)
            prefs.registerOnSharedPreferenceChangeListener(listener)
            orb.style = Paint.Style.STROKE
            stroke.style = Paint.Style.STROKE
            stroke.strokeCap = Paint.Cap.ROUND
            cardEdge.style = Paint.Style.STROKE
            title.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            body.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            tag.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            small.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) start() else stop()
        }
        override fun onSurfaceCreated(h: SurfaceHolder) { super.onSurfaceCreated(h); surfaceValid = true }
        override fun onSurfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {
            super.onSurfaceChanged(h, f, w, hh)
            surfaceW = w; surfaceH = hh; layoutDirty = true
            if (visible) start()
        }
        override fun onSurfaceDestroyed(h: SurfaceHolder) { super.onSurfaceDestroyed(h); surfaceValid = false; stop() }
        override fun onDestroy() {
            super.onDestroy()
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
            if (sensorRegistered) {
                sensorManager.unregisterListener(sensorListener)
                sensorRegistered = false
            }
            visible = false
            stop()
        }
        override fun onOffsetsChanged(xo: Float, yo: Float, xs: Float, ys: Float, xp: Int, yp: Int) {
            xOffset = xo.coerceIn(0f, 1f)
            val p = if (xs > 0.0001f) (1f / xs).toInt() + 1 else 1
            val c = p.coerceIn(1, 9)
            if (c != pages) { pages = c; layoutDirty = true }
        }

        private fun updateSensor() {
            val want = visible && settings.sensorTilt && tiltSensor != null
            if (want && !sensorRegistered) {
                sensorManager.registerListener(sensorListener, tiltSensor, SensorManager.SENSOR_DELAY_UI)
                sensorRegistered = true
            } else if (!want && sensorRegistered) {
                sensorManager.unregisterListener(sensorListener)
                sensorRegistered = false
                tiltX = 0f
                tiltY = 0f
            }
        }

        private fun readBattery() {
            val i = this@OrreryWallpaperService.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (i != null) {
                charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 100)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                batteryLevel = if (scale > 0) level.toFloat() / scale else 1f
            }
        }

        private fun start() {
            updateSensor()
            readBattery()
            synchronized(threadLock) {
                val ex = renderHandler
                if (ex != null) ex.post { schedule() }
                else {
                    val th = HandlerThread("OrreryRender", Process.THREAD_PRIORITY_DISPLAY)
                    th.start()
                    val h = Handler(th.looper)
                    renderThread = th; renderHandler = h
                    h.post { choreographer = Choreographer.getInstance(); schedule() }
                }
            }
        }

        private fun stop() {
            if (stateLoaded) {
                OrreryState.store(this@OrreryWallpaperService, sim)
                factions.store(this@OrreryWallpaperService)
                frontier.store(this@OrreryWallpaperService)
                legacy.store(this@OrreryWallpaperService)
            }
            if (sensorRegistered) {
                sensorManager.unregisterListener(sensorListener)
                sensorRegistered = false
            }
            synchronized(threadLock) {
                val h = renderHandler ?: return
                val th = renderThread
                renderHandler = null; renderThread = null
                h.post {
                    choreographer?.removeFrameCallback(this)
                    choreographer = null; frameScheduled = false
                    th?.quitSafely()
                }
            }
        }

        private fun schedule() {
            if (frameScheduled || !visible || !surfaceValid) return
            frameScheduled = true
            choreographer?.postFrameCallback(this)
        }

        override fun doFrame(fn: Long) {
            frameScheduled = false
            if (!visible || !surfaceValid) return
            if (surfaceW > 0 && surfaceH > 0 && fn - lastFrameNanos >= minFrameNanos) {
                lastFrameNanos = fn
                if (layoutDirty) rebuild()
                render((System.nanoTime() - startTime) / 1e9)
            }
            schedule()
        }

        private fun dp(v: Float) = v * density
        private fun smooth(p: Float) = p * p * (3f - 2f * p)
        private fun px(x: Float) = (x - camX) * s + sw / 2f + pageShift
        private fun py(y: Float) = (y * yScale - camY) * s + sh / 2f
        private fun rad(b: SimBody) = max(1.2f, b.radius * s * settings.planetSize * mega.scaleFor(b))

        private fun rebuild() {
            val w = surfaceW.toFloat()
            val h = surfaceH.toFloat()
            if (w <= 0f || h <= 0f) return
            layoutDirty = false
            sw = w; sh = h
            density = resources.displayMetrics.density
            baseScale = min(w, h) / 1700f
            yScale = 1f - 0.6f * settings.tilt
            if (tex.isEmpty()) {
                for (i in sim.bodies.indices) {
                    val b = sim.bodies[i]
                    val size = if (b.parent >= 0) 192 else 288
                    tex[i] = OrreryTextures.body(b.name, b.c1, b.c2, size, 1000L + i * 37L)
                    tints[i] = PorterDuffColorFilter(b.c1, PorterDuff.Mode.SRC_IN)
                }
                shadeBmp = OrreryTextures.shade(256)
                glowBmp = OrreryTextures.glow(128)
            }
            if (!stateLoaded) {
                stateLoaded = true
                OrreryState.restore(this@OrreryWallpaperService, sim, factions, frontier, legacy, settings)
            }
            val r = Random(42L)
            stars = List((150 * settings.stars).toInt().coerceAtLeast(30)) {
                OrreryStar(r.nextFloat() * w, r.nextFloat() * h,
                    dp(0.5f + r.nextFloat() * 1.3f), r.nextFloat() * 6.28f, 50 + r.nextInt(150))
            }
            bg.shader = LinearGradient(0f, 0f, 0f, h,
                intArrayOf(Color.rgb(3, 5, 11), Color.rgb(9, 15, 32)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            nebA.shader = RadialGradient(w * 0.28f, h * 0.3f, max(w, h) * 0.75f,
                intArrayOf(Color.argb(24, 46, 108, 200), Color.argb(0, 0, 0, 0)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            nebB.shader = RadialGradient(w * 0.78f, h * 0.74f, max(w, h) * 0.65f,
                intArrayOf(Color.argb(18, 110, 60, 180), Color.argb(0, 0, 0, 0)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            vig.shader = RadialGradient(w / 2f, h / 2f, max(w, h) * 0.74f,
                intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(180, 0, 0, 0)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            orb.strokeWidth = dp(0.8f)
            title.textSize = dp(10.5f)
            title.letterSpacing = 0.16f
            body.textSize = dp(11.5f)
            tag.textSize = dp(8.5f)
            tag.letterSpacing = 0.2f
            small.textSize = dp(10f)
            cardEdge.strokeWidth = dp(0.9f)
        }

        private fun pickTarget() {
            val live = ArrayList<Int>()
            for (i in sim.bodies.indices) {
                val b = sim.bodies[i]
                if (b.pop > 1e3 || b.destroyed || b.scars > 0.3f) live.add(i)
            }
            targetIdx = if (live.isNotEmpty() && rng.nextFloat() < 0.65f) live[rng.nextInt(live.size)]
            else rng.nextInt(sim.bodies.size)
            val b = sim.bodies[targetIdx]
            val want = min(sw, sh) * (if (b.parent >= 0) 0.075f else 0.115f)
            closeZ = (want / max(0.5f, b.radius * settings.planetSize * baseScale)).coerceIn(2.5f, 26f)
        }

        private fun render(t: Double) {
            val holder = surfaceHolder
            val canvas = try { holder.lockHardwareCanvas() } catch (e: Exception) {
                try { holder.lockCanvas() } catch (e2: Exception) { null }
            } ?: return
            try {
                val dt = if (lastT == 0.0) 0.016f else (t - lastT).toFloat().coerceIn(0f, 0.05f)
                lastT = t
                batteryTimer += dt
                if (batteryTimer >= 2f) { batteryTimer = 0f; readBattery() }
                if (pendingWipe) {
                    pendingWipe = false
                    OrreryState.wipe(this@OrreryWallpaperService)
                    factions.reset()
                    frontier.discoveries.clear()
                    frontier.probe = null
                    frontier.ark = null
                    frontier.arksSent = 0
                    frontier.settled = 0
                    frontier.probesLost = 0
                    sim.events.clear()
                    sim.simDays = 0.0
                    sim.swarm = 0f
                    sim.megaLevel = 0f
                    sim.cardBody = -1
                    sim.cardLock = 0f
                    for (b in sim.bodies) {
                        b.stage = 0; b.pop = 0.0; b.prog = 0f; b.scars = 0f
                        b.ruined = false; b.destroyed = false; b.rebuild = 0f
                        b.colonyOf = -1; b.ringBuilt = false; b.elevator = false
                        b.flash = 0f; b.colonyTimer = 40f; b.aggression = 0.5f
                    }
                    sim.bodies[2].stage = 4
                    sim.bodies[2].pop = 8.1e9
                    sim.bodies[2].aggression = 0.7f
                    legacy.wipe(this@OrreryWallpaperService)
                }
                val boost = settings.chargeReaction && charging
                legacy.update(dt, sim, factions, frontier, settings)
                legacy.news.clear()
                panel.forecast = legacy.forecast
                panel.chronicle = legacy.chronicleLines()
                panel.epochTitle = legacy.epochTitle()
                val frozen = legacy.phase >= 3
                sim.capMul = legacy.capMul()
                factions.allowSeed = legacy.phase == 0
                sim.civSpeed = if (frozen) 0f else settings.civSpeed * legacy.speedMul() * (if (boost) 1.6f else 1f)
                sim.moonSpeed = settings.moonSpeed
                sim.eventRate = settings.rate * (if (boost) 1.35f else 1f)
                sim.eventsOn = settings.events && legacy.phase == 0
                sim.catOn = settings.catastrophes
                sim.update(dt, settings.speed)
                if (!frozen) {
                    mega.update(dt, sim, factions, legacy, this@OrreryWallpaperService)
                    factions.update(dt, sim, settings)
                    traffic.update(dt, sim, factions)
                    frontier.update(dt, sim, factions, settings)
                OrreryStory.update(dt, sim, factions, frontier, legacy, this@OrreryWallpaperService)
                    demiurge.update(dt, sim, settings)
                    while (demiurge.news.isNotEmpty()) panel.push(demiurge.news.removeAt(0))
                }
                news.update(dt, sim, factions, frontier, legacy, this@OrreryWallpaperService)
                while (news.out.isNotEmpty()) panel.push(news.out.removeAt(0))
                OrreryHistory.update(dt, sim, factions, legacy, this@OrreryWallpaperService)
                panel.update(dt, this@OrreryWallpaperService, sim, factions, frontier, settings)
                saveTimer += dt
                if (saveTimer >= 30f) {
                    saveTimer = 0f
                    OrreryState.store(this@OrreryWallpaperService, sim)
                    factions.store(this@OrreryWallpaperService)
                    frontier.store(this@OrreryWallpaperService)
                    legacy.store(this@OrreryWallpaperService)
                }

                if (settings.camera) {
                    shotT += dt
                    val total = inDur + holdDur + outDur + wideDur
                    if (shotT >= total) { shotT = 0f; pickTarget() }
                    val k = when {
                        shotT < inDur -> smooth(shotT / inDur)
                        shotT < inDur + holdDur -> 1f
                        shotT < inDur + holdDur + outDur -> 1f - smooth((shotT - inDur - holdDur) / outDur)
                        else -> 0f
                    }
                    val b = sim.bodies[targetIdx]
                    camX = b.x * k + sin(t * 0.07).toFloat() * 5f
                    camY = b.y * yScale * k + cos(t * 0.05).toFloat() * 4f
                    camZoom = wideZ + (closeZ - wideZ) * k
                } else {
                    camX = 0f; camY = 0f; camZoom = wideZ
                }
                val ts = if (settings.sensorTilt) settings.tiltStrength else 0f
                camX += tiltX * 55f * ts
                camY += tiltY * 38f * ts
                camX += mega.driftX
                s = baseScale * camZoom * settings.systemScale
                pageShift = if (settings.multiScreen) -(xOffset - 0.5f) * sw * (pages - 1) * 0.5f else 0f

                canvas.drawRect(0f, 0f, sw, sh, bg)
                canvas.drawRect(0f, 0f, sw, sh, nebA)
                canvas.drawRect(0f, 0f, sw, sh, nebB)
                drawLegacyStar(canvas)
                drawStars(canvas, t, ts)
                drawOrbits(canvas)
                drawSwarm(canvas, t)
                val order = sim.bodies.indices.sortedBy { sim.bodies[it].y }
                for (i in order) if (sim.bodies[i].y < 0f) drawBody(canvas, i)
                drawSun(canvas, t)
                for (i in order) if (sim.bodies[i].y >= 0f) drawBody(canvas, i)
                for (e in sim.events) drawEvent(canvas, e, t)
                drawFactions(canvas)
                drawFrontier(canvas, t)
                drawTraffic(canvas)
                mega.draw(MegaEnv(canvas, s, yScale, sw, sh, density, t.toFloat(),
                camX, camY, pageShift, dot, stroke, glow, disc, small, path), sim)
                drawLegacy(canvas, t)
                drawDemiurge(canvas, t)
                panel.drawTicker(canvas, sw, sh, density)
                if (settings.facts) drawCard(canvas)
                drawHud(canvas)
                canvas.drawRect(0f, 0f, sw, sh, vig)
                if (legacy.dimAll > 0.01f) {
                    dot.color = Color.argb((150 * legacy.dimAll).toInt().coerceIn(0, 255), 0, 0, 0)
                    canvas.drawRect(0f, 0f, sw, sh, dot)
                }
                if (legacy.flash > 0.01f) {
                    dot.color = Color.argb((210 * legacy.flash).toInt().coerceIn(0, 255),
                        Color.red(legacy.tint), Color.green(legacy.tint), Color.blue(legacy.tint))
                    canvas.drawRect(0f, 0f, sw, sh, dot)
                }
            } finally {
                try { holder.unlockCanvasAndPost(canvas) } catch (_: IllegalArgumentException) {}
            }
        }

        private fun drawStars(canvas: Canvas, t: Double, ts: Float) {
            val off = -camX * 0.02f * s + pageShift * 0.3f + tiltX * dp(16f) * ts
            for (st in stars) {
                var x = (st.x + off) % sw
                if (x < 0f) x += sw
                val tw = 0.55f + 0.45f * sin(t * 0.6 + st.ph).toFloat()
                dot.color = Color.argb((st.a * tw).toInt().coerceIn(0, 255), 208, 228, 250)
                canvas.drawCircle(x, st.y, st.r, dot)
            }
        }

        private fun drawOrbits(canvas: Canvas) {
            val cx = px(0f); val cy = py(0f)
            orb.color = Color.argb(44, 120, 180, 225)
            for (b in sim.bodies) {
                if (b.parent >= 0) continue
                val r = b.orbit * s
                canvas.drawOval(RectF(cx - r, cy - r * yScale, cx + r, cy + r * yScale), orb)
            }
            if (s > 2.2f) {
                orb.color = Color.argb(36, 140, 200, 235)
                for (b in sim.bodies) {
                    if (b.parent < 0) continue
                    val p = sim.bodies[b.parent]
                    val mx = px(p.x); val my = py(p.y)
                    val r = b.orbit * s
                    canvas.drawOval(RectF(mx - r, my - r * yScale, mx + r, my + r * yScale), orb)
                }
            }
            val cr = 800f * s
            orb.color = Color.argb(38, 150, 200, 235)
            canvas.drawOval(RectF(cx - cr, cy - cr * yScale, cx + cr, cy + cr * yScale), orb)
            stroke.strokeWidth = dp(1f)
            stroke.color = Color.argb(65, 150, 205, 240)
            for (i in 0 until 24) {
                val a = Math.toRadians((i * 15 - 90).toDouble())
                val r2 = cr - dp(if (i % 6 == 0) 9f else 4f)
                canvas.drawLine(cx + (cr * cos(a)).toFloat(), cy + (cr * yScale * sin(a)).toFloat(),
                    cx + (r2 * cos(a)).toFloat(), cy + (r2 * yScale * sin(a)).toFloat(), stroke)
            }
            cal.timeInMillis = System.currentTimeMillis()
            val hf = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
            val ha = Math.toRadians((hf / 24f * 360f - 90f).toDouble())
            dot.color = Color.argb(215, 201, 162, 39)
            canvas.drawCircle(cx + (cr * cos(ha)).toFloat(), cy + (cr * yScale * sin(ha)).toFloat(), dp(3f), dot)
        }

                private fun drawSwarm(canvas: Canvas, t: Double) {
            if (sim.swarm <= 0.001f) return
            val cx = px(0f); val cy = py(0f)
            val total = (sim.swarm * 96).toInt()
            stroke.strokeWidth = dp(0.8f)
            for (r0 in 0 until 4) {
                val rr = (74f + r0 * 9f) * s
                stroke.color = Color.argb((26 * sim.swarm).toInt(), 235, 200, 130)
                canvas.drawOval(RectF(cx - rr, cy - rr * yScale, cx + rr, cy + rr * yScale), stroke)
            }
            var k = 0
            for (r0 in 0 until 4) {
                val rr = (74f + r0 * 9f) * s
                val dir = if (r0 % 2 == 0) 1f else -1f
                for (j in 0 until 24) {
                    if (k >= total) break
                    val a = (j / 24f) * 6.2832f + t.toFloat() * 0.06f * dir + r0 * 0.4f
                    dot.color = Color.argb(200, 238, 205, 140)
                    canvas.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr * yScale, dp(1.1f), dot)
                    k++
                }
            }
        }

        private fun drawSun(canvas: Canvas, t: Double) {
            val cx = px(0f); val cy = py(0f)
            val r = max(2f, 34f * s)
            val boost = settings.chargeReaction && charging
            val power = if (settings.chargeReaction) 0.7f + 0.3f * batteryLevel else 1f
            val dim = ((1f - sim.swarm * 0.12f) * power).coerceIn(0.3f, 1f)
            val breath = (1.0 + 0.04 * sin(t * 0.7)).toFloat() * (if (boost) 1.18f else 1f)
            glow.shader = RadialGradient(cx, cy, max(1f, r * 6f * breath),
                intArrayOf(Color.argb((150 * dim).toInt().coerceIn(0, 255), 150, 215, 255),
                    Color.argb((55 * dim).toInt().coerceIn(0, 255), 70, 140, 235), Color.argb(0, 30, 80, 190)),
                floatArrayOf(0f, 0.32f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r * 6f * breath, glow)
            glow.shader = null
            if (sim.swarm > 0.05f) {
                glow.shader = RadialGradient(cx, cy, max(1f, r * 9f),
                    intArrayOf(Color.argb((70 * sim.swarm).toInt(), 255, 150, 70), Color.argb(0, 120, 40, 0)),
                    floatArrayOf(0.3f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, r * 9f, glow)
                glow.shader = null
            }
            if (sim.megaLevel > 0.01f && mega.kind == 0) {
                stroke.strokeWidth = max(1f, dp(1.6f))
                stroke.color = Color.argb(150, 255, 214, 150)
                val rr = r * 3.4f
                canvas.drawArc(RectF(cx - rr, cy - rr * yScale, cx + rr, cy + rr * yScale),
                    -90f, 360f * sim.megaLevel, false, stroke)
            }
            if (boost) {
                stroke.strokeWidth = dp(1.2f)
                stroke.color = Color.argb(120, 255, 210, 120)
                stroke.pathEffect = DashPathEffect(floatArrayOf(dp(6f), dp(10f)), -t.toFloat() * dp(20f))
                canvas.drawCircle(cx, cy, r * 2.2f, stroke)
                stroke.pathEffect = null
            }
            dot.color = Color.rgb(
                (255f * (0.58f + 0.42f * dim)).toInt().coerceIn(0, 255),
                (250f * (0.46f + 0.54f * dim)).toInt().coerceIn(0, 255),
                (255f * (0.32f + 0.68f * dim)).toInt().coerceIn(0, 255)
            )
            canvas.drawCircle(cx, cy, r, dot)
        }

        private fun ringArcs(canvas: Canvas, cx: Float, cy: Float, r: Float, front: Boolean) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(-16f)
            val inner = floatArrayOf(1.34f, 1.70f, 2.02f)
            val outer = floatArrayOf(1.62f, 1.96f, 2.20f)
            val alpha = intArrayOf(120, 165, 95)
            for (k in 0 until 3) {
                val rr = r * (inner[k] + outer[k]) / 2f
                stroke.strokeWidth = max(0.8f, r * (outer[k] - inner[k]))
                stroke.color = Color.argb(if (front) alpha[k] else alpha[k] * 3 / 5, 228, 214, 178)
                val oval = RectF(-rr, -rr * 0.34f, rr, rr * 0.34f)
                canvas.drawArc(oval, if (front) 0f else 180f, 180f, false, stroke)
            }
            canvas.restore()
        }

        private fun drawBody(canvas: Canvas, i: Int) {
            val b = sim.bodies[i]
            val cx = px(b.x); val cy = py(b.y)
            val r = rad(b)
            if (cx + r * 4f < 0f || cx - r * 4f > sw || cy + r * 4f < 0f || cy - r * 4f > sh) return

            if (b.destroyed) {
                stroke.strokeWidth = dp(1f)
                stroke.color = Color.argb(120, 150, 120, 110)
                val rr = r * 1.5f
                canvas.drawOval(RectF(cx - rr, cy - rr * yScale, cx + rr, cy + rr * yScale), stroke)
                val rb = b.rebuild
                if (rb > 0f) {
                    val nr = max(1f, r * rb)
                    glow.shader = RadialGradient(cx, cy, max(1f, r * 3f),
                        intArrayOf(Color.argb((150 * rb).toInt(), 130, 255, 210), Color.argb(0, 40, 160, 130)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, r * 3f, glow)
                    glow.shader = null
                    val tb0 = tex[i]
                    if (tb0 != null) canvas.drawBitmap(tb0, null, RectF(cx - nr, cy - nr, cx + nr, cy + nr), bmpPaint)
                    val rnd = Random(i * 31L + 5L)
                    for (k in 0 until 24) {
                        val a = rnd.nextFloat() * 6.283f
                        val d = r * (3.2f - 2.4f * rb) * (0.5f + rnd.nextFloat())
                        dot.color = Color.argb(190, 160, 255, 220)
                        canvas.drawCircle(cx + cos(a) * d, cy + sin(a) * d * yScale, dp(1.2f), dot)
                    }
                }
                return
            }

            val sb = shadeBmp
            val gb = glowBmp
            val tb = tex[i]
            val sx = px(0f); val sy = py(0f)
            val dx = sx - cx; val dy = sy - cy
            val dist = max(1f, sqrt(dx * dx + dy * dy))
            val ang = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

            if (gb != null && settings.glow > 0.05f && r > 2f) {
                glowPaint.alpha = (settings.glow * 150f).toInt().coerceIn(0, 255)
                glowPaint.colorFilter = tints[i]
                val gr = r * 2.5f
                canvas.drawBitmap(gb, null, RectF(cx - gr, cy - gr, cx + gr, cy + gr), glowPaint)
            }
            if (b.ring) ringArcs(canvas, cx, cy, r, false)
            if (tb != null) canvas.drawBitmap(tb, null, RectF(cx - r, cy - r, cx + r, cy + r), bmpPaint)
            if (sb != null) {
                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(ang)
                canvas.drawBitmap(sb, null, RectF(-r, -r, r, r), bmpPaint)
                canvas.restore()
            }
            if (b.ring) ringArcs(canvas, cx, cy, r, true)

            if (b.pop > 1e3 && b.stage >= 4 && r > 5f) {
                val n = min(40, max(4, ((log10(b.pop) - 3.0) * 6.0).toInt()))
                val rnd = Random(i * 7919L)
                val alpha = if (b.ruined) 55 else 215
                for (k in 0 until n) {
                    val a = rnd.nextFloat() * 6.283f
                    val rr = sqrt(rnd.nextFloat()) * r * 0.9f
                    val ox = cos(a) * rr; val oy = sin(a) * rr
                    if (ox * dx + oy * dy < 0f) {
                        dot.color = Color.argb(alpha, 255, 196, 110)
                        canvas.drawCircle(cx + ox, cy + oy, max(0.6f, r * 0.03f), dot)
                    }
                }
            }
            if (b.ruined && r > 4f) {
                val rnd = Random(i * 104729L)
                for (k in 0 until 6) {
                    val a = rnd.nextFloat() * 6.283f
                    val rr = rnd.nextFloat() * r * 0.8f
                    dot.color = Color.argb(150, 220, 80, 50)
                    canvas.drawCircle(cx + cos(a) * rr, cy + sin(a) * rr, max(0.6f, r * 0.05f), dot)
                }
            }
            if (b.scars > 0.02f) {
                dot.color = Color.argb((90 * b.scars).toInt(), 60, 20, 12)
                canvas.drawCircle(cx + r * 0.2f, cy + r * 0.15f, r * 0.72f, dot)
            }
            if (b.ringBuilt && settings.markRings) {
                stroke.strokeWidth = max(0.8f, dp(1f))
                stroke.color = Color.argb(170, 130, 235, 255)
                val rr = r * 1.5f
                canvas.drawOval(RectF(cx - rr, cy - rr * 0.34f, cx + rr, cy + rr * 0.34f), stroke)
            }
            if (b.elevator && settings.markRings) {
                stroke.strokeWidth = max(0.6f, dp(0.7f))
                stroke.color = Color.argb(150, 150, 245, 255)
                canvas.drawLine(cx, cy - r, cx, cy - r * 2.3f, stroke)
                dot.color = Color.argb(200, 180, 250, 255)
                canvas.drawCircle(cx, cy - r * 2.3f, max(1f, dp(1.6f)), dot)
            }
            if (b.colonyOf >= 0) {
                dot.color = Color.argb(200, 201, 162, 39)
                canvas.drawCircle(cx + r * 1.3f, cy - r * 0.85f, max(1f, dp(1.8f)), dot)
            }
            if (b.flash > 0.01f) {
                dot.color = Color.argb((160 * b.flash).toInt(),
                    Color.red(b.flashColor), Color.green(b.flashColor), Color.blue(b.flashColor))
                canvas.drawCircle(cx, cy, r * (1f + b.flash * 0.5f), dot)
            }
            if (settings.labels && r > 3f) {
                small.color = Color.argb(150, 175, 210, 240)
                canvas.drawText(b.name, cx + r + dp(5f), cy - dp(3f), small)
            }
        }

        private fun wrap(text: String, paint: Paint, maxW: Float): List<String> {
            val out = ArrayList<String>()
            var line = StringBuilder()
            for (w in text.split(" ")) {
                val probe = if (line.isEmpty()) w else line.toString() + " " + w
                if (paint.measureText(probe) > maxW && line.isNotEmpty()) {
                    out.add(line.toString())
                    line = StringBuilder(w)
                } else {
                    if (line.isNotEmpty()) line.append(" ")
                    line.append(w)
                }
            }
            if (line.isNotEmpty()) out.add(line.toString())
            return out
        }

        private fun drawCard(canvas: Canvas) {
            val idx = sim.cardBody
            if (idx < 0 || idx >= sim.bodies.size) return
            val b = sim.bodies[idx]
            if (b.destroyed) return
            val fade = min(1f, min(sim.cardAge / 0.7f, (sim.cardDur - sim.cardAge) / 0.9f)).coerceIn(0f, 1f)
            if (fade <= 0.01f) return
            val a = (fade * 255f).toInt().coerceIn(0, 255)

            val cw = min(dp(214f), sw - dp(28f))
            val pad = dp(11f)
            val lines = wrap(sim.cardText, body, cw - pad * 2f)
            val lh = dp(15f)
            val ch = pad * 2f + dp(13f) + lines.size * lh + dp(12f)
            val bx = px(b.x); val by = py(b.y)
            val r = rad(b)
            val right = bx < sw * 0.52f
            var x = if (right) bx + r + dp(26f) else bx - r - dp(26f) - cw
            x = x.coerceIn(dp(12f), max(dp(12f), sw - cw - dp(12f)))
            var y = by - ch / 2f
            y = y.coerceIn(dp(58f), max(dp(58f), sh - ch - dp(76f)))

            val anchorX = if (right) x else x + cw
            val anchorY = y + ch / 2f
            stroke.strokeWidth = dp(0.8f)
            stroke.color = Color.argb((a * 0.55f).toInt(), 201, 162, 39)
            canvas.drawLine(bx + (if (right) r * 0.75f else -r * 0.75f), by, anchorX, anchorY, stroke)
            dot.color = Color.argb((a * 0.8f).toInt(), 201, 162, 39)
            canvas.drawCircle(anchorX, anchorY, dp(1.8f), dot)

            val rect = RectF(x, y, x + cw, y + ch)
            cardFill.color = Color.argb((a * 0.82f).toInt(), 7, 10, 17)
            canvas.drawRoundRect(rect, dp(5f), dp(5f), cardFill)
            cardEdge.color = Color.argb(a, 201, 162, 39)
            canvas.drawRoundRect(rect, dp(5f), dp(5f), cardEdge)
            stroke.color = Color.argb((a * 0.35f).toInt(), 228, 199, 124)
            stroke.strokeWidth = dp(0.6f)
            canvas.drawLine(x + pad, y + pad + dp(11f), x + cw - pad, y + pad + dp(11f), stroke)

            title.color = Color.argb(a, 228, 199, 124)
            canvas.drawText(sim.cardTitle, x + pad, y + pad + dp(7f), title)
            body.color = Color.argb(a, 236, 240, 246)
            var ty = y + pad + dp(13f) + dp(11f)
            for (l in lines) {
                canvas.drawText(l, x + pad, ty, body)
                ty += lh
            }
            tag.color = Color.argb((a * 0.75f).toInt(), 150, 175, 200)
            canvas.drawText(sim.cardTag, x + pad, y + ch - pad + dp(2f), tag)
            if (b.pop > 1e3) {
                tag.color = Color.argb((a * 0.75f).toInt(), 201, 162, 39)
                tag.textAlign = Paint.Align.RIGHT
                canvas.drawText(sim.popText(b.pop), x + cw - pad, y + ch - pad + dp(2f), tag)
                tag.textAlign = Paint.Align.LEFT
            }
        }

        private fun edgeMark(canvas: Canvas, x: Float, y: Float, col: Int, label: String) {
            val m = dp(26f)
            if (x > m && x < sw - m && y > m && y < sh - m) return
            val cx = x.coerceIn(m, sw - m)
            val cy = y.coerceIn(m, sh - m)
            stroke.strokeWidth = dp(1.2f)
            stroke.color = col
            val a = Math.toDegrees(atan2((y - cy).toDouble(), (x - cx).toDouble())).toFloat()
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(a)
            path.rewind()
            path.moveTo(dp(6f), 0f)
            path.lineTo(-dp(4f), -dp(4f))
            path.lineTo(-dp(4f), dp(4f))
            path.close()
            canvas.drawPath(path, stroke)
            canvas.restore()
            small.color = col
            small.textAlign = Paint.Align.CENTER
            canvas.drawText(label, cx, cy + dp(14f), small)
            small.textAlign = Paint.Align.LEFT
        }

        private fun drawFrontier(canvas: Canvas, t: Double) {
            if (!settings.markFrontier && !settings.markConvoy) return
            for (k in 0 until frontier.linkN) {
                if (!settings.markConvoy) break
                val a = sim.bodies[factions.homeOf(frontier.linkA[k])]
                val b = sim.bodies[factions.homeOf(frontier.linkB[k])]
                val ax = px(a.x); val ay = py(a.y)
                val bx = px(b.x); val by = py(b.y)
                val n = 2 + (frontier.linkVol[k] * 2f).toInt()
                for (i in 0 until n) {
                    val u = ((t * 0.018 + i.toDouble() / n) % 1.0).toFloat()
                    dot.color = Color.argb(140, 226, 190, 110)
                    canvas.drawCircle(ax + (bx - ax) * u, ay + (by - ay) * u, max(0.8f, dp(1.1f)), dot)
                }
            }
            if (!settings.markFrontier) return

            for (d in frontier.discoveries) {
                val r = 900f
                val x = px(cos(d.angle) * r)
                val y = py(sin(d.angle) * r)
                if (x < -40f || x > sw + 40f || y < -40f || y > sh + 40f) continue
                dot.color = if (d.settled) Color.argb(220, 150, 240, 200)
                else Color.argb(190, 228, 199, 124)
                canvas.drawCircle(x, y, dp(2f), dot)
                small.color = Color.argb(140, 190, 205, 225)
                canvas.drawText(d.star, x + dp(6f), y - dp(4f), small)
            }

            val pr = frontier.probe
            if (pr != null) {
                val x = px(pr.x); val y = py(pr.y)
                stroke.strokeWidth = dp(0.8f)
                stroke.color = Color.argb(90, 150, 210, 245)
                stroke.pathEffect = DashPathEffect(floatArrayOf(dp(3f), dp(7f)), -t.toFloat() * dp(14f))
                canvas.drawLine(px(pr.sx), py(pr.sy), x, y, stroke)
                stroke.pathEffect = null
                dot.color = Color.argb(230, 190, 235, 255)
                canvas.drawCircle(x, y, dp(2.2f), dot)
                edgeMark(canvas, x, y, Color.argb(170, 150, 210, 245), "ЗОНД")
            }

            val ak = frontier.ark
            if (ak != null && ak.phase == 0) {
                val x = px(ak.x); val y = py(ak.y)
                stroke.strokeWidth = dp(1.1f)
                stroke.color = Color.argb(110, 228, 199, 124)
                stroke.pathEffect = DashPathEffect(floatArrayOf(dp(5f), dp(9f)), -t.toFloat() * dp(18f))
                canvas.drawLine(px(ak.sx), py(ak.sy), x, y, stroke)
                stroke.pathEffect = null
                glow.shader = RadialGradient(x, y, max(1f, dp(12f)),
                    intArrayOf(Color.argb(170, 255, 225, 160), Color.argb(0, 255, 180, 80)),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(x, y, dp(12f), glow)
                glow.shader = null
                dot.color = Color.argb(255, 255, 240, 210)
                canvas.drawCircle(x, y, dp(3f), dot)
                edgeMark(canvas, x, y, Color.argb(190, 228, 199, 124), "КОВЧЕГ")
            }
        }

        private fun drawFactions(canvas: Canvas) {
            if (factions.count() == 0) return
            if (settings.markOwners) {
                for (i in sim.bodies.indices) {
                    val o = factions.ownerOf(i)
                    if (o < 0) continue
                    val b = sim.bodies[i]
                    if (b.destroyed) continue
                    val r = rad(b)
                    if (r < 2f) continue
                    val cx = px(b.x); val cy = py(b.y)
                    if (cx < -60f || cx > sw + 60f || cy < -60f || cy > sh + 60f) continue
                    stroke.strokeWidth = max(0.7f, dp(0.9f))
                    stroke.color = factions.colorOf(o)
                    val rr = r * 1.3f
                    canvas.drawArc(RectF(cx - rr, cy - rr, cx + rr, cy + rr), 30f, 300f, false, stroke)
                }
            }
            if (settings.markLinks) {
                var links = 0
                for (i in 0 until factions.count()) {
                    for (j in i + 1 until factions.count()) {
                        if (links >= 4) break
                        val v = factions.relation(i, j)
                        if (v > 0.35f || v < -0.35f) {
                            val a = sim.bodies[factions.homeOf(i)]
                            val b = sim.bodies[factions.homeOf(j)]
                            stroke.strokeWidth = dp(0.8f)
                            stroke.color = if (v > 0f) Color.argb(80, 201, 162, 39)
                            else Color.argb(85, 200, 70, 55)
                            canvas.drawLine(px(a.x), py(a.y), px(b.x), py(b.y), stroke)
                            links++
                        }
                    }
                }
            }
            if (settings.markLegend) {
                var lx = dp(16f)
                val ly = dp(64f)
                for (i in 0 until factions.count()) {
                    dot.color = factions.colorOf(i)
                    canvas.drawCircle(lx + dp(3f), ly - dp(3.5f), dp(3f), dot)
                    small.color = Color.argb(170, 195, 215, 235)
                    val nm = factions.nameOf(i)
                    canvas.drawText(nm, lx + dp(10f), ly, small)
                    lx += dp(10f) + small.measureText(nm) + dp(14f)
                }
            }
        }
        private fun drawLegacyStar(canvas: Canvas) {
            if (legacy.starBright <= 0.01f) return
            val x = px(legacy.starX); val y = py(legacy.starY)
            if (x < -200f || x > sw + 200f || y < -200f || y > sh + 200f) return
            val b = legacy.starBright
            val r = dp(6f) + dp(40f) * b
            glow.shader = RadialGradient(x, y, max(1f, r),
                intArrayOf(Color.argb((235 * b).toInt().coerceIn(0, 255), 255, 250, 240),
                    Color.argb((120 * b).toInt().coerceIn(0, 255),
                        Color.red(legacy.tint), Color.green(legacy.tint), Color.blue(legacy.tint)),
                    Color.argb(0, 40, 60, 120)),
                floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, r, glow)
            glow.shader = null
            stroke.strokeWidth = dp(1f)
            stroke.color = Color.argb((150 * b).toInt().coerceIn(0, 255), 255, 250, 240)
            val fl = r * 1.8f
            canvas.drawLine(x - fl, y, x + fl, y, stroke)
            canvas.drawLine(x, y - fl, x, y + fl, stroke)
            dot.color = Color.argb((255 * b).toInt().coerceIn(0, 255), 255, 255, 250)
            canvas.drawCircle(x, y, dp(2f) + dp(3f) * b, dot)
        }

        private fun drawLegacy(canvas: Canvas, t: Double) {
            val cx = px(0f); val cy = py(0f)
            if (legacy.frontR > 1f) {
                val rr = legacy.frontR * s
                stroke.strokeWidth = dp(2f)
                stroke.color = Color.argb(90, Color.red(legacy.tint),
                    Color.green(legacy.tint), Color.blue(legacy.tint))
                canvas.drawOval(RectF(cx - rr, cy - rr * yScale, cx + rr, cy + rr * yScale), stroke)
            }
            if (legacy.wave > 0.01f) {
                val rr = legacy.wave * 2600f * s
                stroke.strokeWidth = dp(2.4f)
                stroke.color = Color.argb((140 * (1f - legacy.wave)).toInt().coerceIn(0, 255), 255, 226, 160)
                canvas.drawOval(RectF(cx - rr, cy - rr * yScale, cx + rr, cy + rr * yScale), stroke)
            }
            for (i in sim.bodies.indices) {
                val b = sim.bodies[i]
                val r = rad(b)
                if (r < 2f) continue
                val x = px(b.x); val y = py(b.y)
                if (x < -60f || x > sw + 60f || y < -60f || y > sh + 60f) continue
                if (legacy.burn > 0.02f) {
                    dot.color = Color.argb((130 * legacy.burn).toInt().coerceIn(0, 255), 190, 60, 25)
                    canvas.drawCircle(x, y, r, dot)
                }
                if (legacy.freeze > 0.02f) {
                    dot.color = Color.argb((150 * legacy.freeze).toInt().coerceIn(0, 255), 214, 238, 252)
                    canvas.drawCircle(x, y, r * (0.6f + 0.4f * legacy.freeze), dot)
                }
                if (legacy.fade > 0.02f) {
                    dot.color = Color.argb((120 * legacy.fade).toInt().coerceIn(0, 255), 4, 6, 12)
                    canvas.drawCircle(x, y, r, dot)
                }
                if (legacy.debris > 0.02f) {
                    val rnd = Random(i * 6151L)
                    val n = (26 * legacy.debris).toInt()
                    for (k in 0 until n) {
                        val a = rnd.nextFloat() * 6.283f + t.toFloat() * 0.12f
                        val d = r * (1.4f + rnd.nextFloat() * 1.1f)
                        dot.color = Color.argb(170, 205, 195, 175)
                        canvas.drawCircle(x + cos(a) * d, y + sin(a) * d * yScale, max(0.6f, dp(0.9f)), dot)
                    }
                }
            }
            for (a in legacy.artifacts) {
                val b = sim.bodies.getOrNull(a.body) ?: continue
                val r = rad(b)
                if (r < 2f) continue
                val x = px(b.x) + r * 1.6f; val y = py(b.y) + r * 0.9f
                if (x < -20f || x > sw + 20f || y < -20f || y > sh + 20f) continue
                val sz = dp(3.2f)
                path.rewind()
                path.moveTo(x, y - sz)
                path.lineTo(x + sz, y)
                path.lineTo(x, y + sz)
                path.lineTo(x - sz, y)
                path.close()
                dot.color = if (a.found) Color.argb(130, 180, 160, 110)
                else Color.argb(230, 232, 202, 128)
                canvas.drawPath(path, dot)
            }
        }
                private fun drawDemiurge(canvas: Canvas, t: Double) {
            for (a in demiurge.acts) {
                val b = sim.bodies.getOrNull(a.body) ?: continue
                val k = (a.t / a.dur).coerceIn(0f, 1f)
                val fade = min(1f, min(k / 0.15f, (1f - k) / 0.2f)).coerceIn(0f, 1f)
                if (fade <= 0.01f) continue
                val cx = px(b.x); val cy = py(b.y)
                if (cx < -120f || cx > sw + 120f || cy < -120f || cy > sh + 120f) continue
                val r = max(3f, rad(b))
                val al = (200 * fade).toInt().coerceIn(0, 255)
                val top = cy - sh * 0.55f

                glow.shader = LinearGradient(cx, top, cx, cy,
                    intArrayOf(Color.argb(0, 255, 226, 160),
                        Color.argb((al * 0.45f).toInt().coerceIn(0, 255), 255, 226, 160)),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                val cw = r * (0.45f + 0.35f * k)
                canvas.drawRect(cx - cw, top, cx + cw, cy, glow)
                glow.shader = null

                val ry = top + (cy - top) * k
                stroke.strokeWidth = dp(1.4f)
                stroke.color = Color.argb(al, 255, 232, 176)
                canvas.drawOval(RectF(cx - r * 1.7f, ry - r * 0.42f, cx + r * 1.7f, ry + r * 0.42f), stroke)

                glow.shader = RadialGradient(cx, cy, max(1f, r * 3f),
                    intArrayOf(Color.argb((al * 0.55f).toInt().coerceIn(0, 255), 255, 236, 190),
                        Color.argb(0, 200, 150, 60)),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, r * 3f, glow)
                glow.shader = null

                if (k > 0.7f) {
                    val e = ((k - 0.7f) / 0.3f).coerceIn(0f, 1f)
                    stroke.strokeWidth = dp(1.6f)
                    stroke.color = Color.argb((al * (1f - e)).toInt().coerceIn(0, 255), 255, 240, 200)
                    canvas.drawCircle(cx, cy, r * (1.4f + e * 3.2f), stroke)
                }

                val rnd = Random(a.body * 977L)
                for (j in 0 until 12) {
                    val ph = (k + rnd.nextFloat()) % 1f
                    val ax = cx + (rnd.nextFloat() - 0.5f) * r * 2.2f
                    val ay = cy - ph * r * 3f
                    dot.color = Color.argb((al * (1f - ph)).toInt().coerceIn(0, 255), 255, 236, 190)
                    canvas.drawCircle(ax, ay, max(0.6f, dp(1f)), dot)
                }

                small.color = Color.argb(al, 236, 210, 150)
                small.textAlign = Paint.Align.CENTER
                canvas.drawText(a.label, cx, cy + r * 2.4f + dp(12f), small)
                small.textAlign = Paint.Align.LEFT
            }
        }
                        private fun drawTraffic(canvas: Canvas) {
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
        }
        private fun drawHud(canvas: Canvas) {
            if (!settings.markHud) return
            small.color = Color.argb(150, 150, 190, 225)
            var line = "K " + String.format(Locale.US, "%.2f", sim.kIndex)
            if (sim.colonies > 0) line += "  ·  КОЛОНИЙ " + sim.colonies
            if (sim.swarm > 0.01f) line += "  ·  РОЙ " + (sim.swarm * 100).toInt() + "%"
            if (charging && settings.chargeReaction) line += "  ·  ЭНЕРГИЯ+"
            canvas.drawText(line, dp(16f), dp(48f), small)
        }

        private fun drawEvent(canvas: Canvas, e: SimEvent, t: Double) {
            val p = (e.t / e.dur).coerceIn(0f, 1f)
            val fade = min(1f, min(p / 0.12f, (1f - p) / 0.15f))
            val a = (200 * fade).toInt().coerceIn(0, 255)
            when (e.type) {
                0, 1 -> {
                    val cx = px(e.x); val cy = py(e.y)
                    val sx = px(0f); val sy = py(0f)
                    val rw = sqrt(e.x * e.x + e.y * e.y)
                    val bright = ((1500f - rw) / 1100f).coerceIn(0.05f, 1f)
                    val aa = (235 * bright).toInt().coerceIn(0, 255)
                    val dx = cx - sx; val dy = cy - sy
                    val d = max(1f, sqrt(dx * dx + dy * dy))
                    val ux = dx / d; val uy = dy / d
                    val ionL = dp(60f) + dp(210f) * bright
                    stroke.shader = LinearGradient(cx, cy, cx + ux * ionL, cy + uy * ionL,
                        intArrayOf(Color.argb(aa, 170, 225, 255), Color.argb(0, 90, 170, 255)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    stroke.strokeWidth = dp(2.6f)
                    canvas.drawLine(cx, cy, cx + ux * ionL, cy + uy * ionL, stroke)
                    stroke.shader = null
                    val ta = e.rot + e.nu + 1.5708f
                    val tx = -cos(ta); val ty = -sin(ta) * yScale
                    val tl = max(0.001f, sqrt(tx * tx + ty * ty))
                    val ddx = ux * 0.55f + tx / tl * 0.75f
                    val ddy = uy * 0.55f + ty / tl * 0.75f
                    val dl = max(0.001f, sqrt(ddx * ddx + ddy * ddy))
                    val dustL = ionL * 0.75f
                    val ex = cx + ddx / dl * dustL
                    val ey = cy + ddy / dl * dustL
                    path.rewind()
                    path.moveTo(cx, cy)
                    path.quadTo(cx + ux * dustL * 0.45f, cy + uy * dustL * 0.45f, ex, ey)
                    stroke.shader = LinearGradient(cx, cy, ex, ey,
                        intArrayOf(Color.argb((aa * 0.7f).toInt(), 255, 226, 170), Color.argb(0, 255, 190, 110)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    stroke.strokeWidth = dp(5f)
                    canvas.drawPath(path, stroke)
                    stroke.shader = null
                    glow.shader = RadialGradient(cx, cy, max(1f, dp(14f)),
                        intArrayOf(Color.argb(aa, 235, 250, 255), Color.argb(0, 120, 210, 255)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, dp(14f), glow)
                    glow.shader = null
                    dot.color = Color.argb(aa, 255, 255, 255)
                    canvas.drawCircle(cx, cy, dp(2.2f), dot)
                }
                2 -> {
                    val A = sim.bodies[e.a]; val B = sim.bodies[e.b]
                    val ax = px(A.x); val ay = py(A.y)
                    val bx = px(B.x); val by = py(B.y)
                    val mx = (ax + bx) / 2f; val my = (ay + by) / 2f
                    val sx = px(0f); val sy = py(0f)
                    val dx = mx - sx; val dy = my - sy
                    val d = max(1f, sqrt(dx * dx + dy * dy))
                    val qx = mx + dx / d * d * 0.3f
                    val qy = my + dy / d * d * 0.3f
                    path.rewind()
                    path.moveTo(ax, ay)
                    path.quadTo(qx, qy, bx, by)
                    stroke.strokeWidth = dp(1.2f)
                    stroke.color = Color.argb((a * 0.7f).toInt(), 201, 162, 39)
                    stroke.pathEffect = DashPathEffect(floatArrayOf(dp(6f), dp(8f)), -e.t * dp(22f))
                    canvas.drawPath(path, stroke)
                    stroke.pathEffect = null
                    val u = p; val iu = 1f - u
                    val rx = iu * iu * ax + 2 * iu * u * qx + u * u * bx
                    val ry = iu * iu * ay + 2 * iu * u * qy + u * u * by
                    val tx = 2 * iu * (qx - ax) + 2 * u * (bx - qx)
                    val ty = 2 * iu * (qy - ay) + 2 * u * (by - qy)
                    canvas.save()
                    canvas.translate(rx, ry)
                    canvas.rotate(Math.toDegrees(atan2(ty.toDouble(), tx.toDouble())).toFloat())
                    path.rewind()
                    path.moveTo(dp(6f), 0f)
                    path.lineTo(-dp(4f), -dp(2.6f))
                    path.lineTo(-dp(4f), dp(2.6f))
                    path.close()
                    dot.color = Color.argb(255, 235, 245, 255)
                    canvas.drawPath(path, dot)
                    dot.color = Color.argb((180 * fade).toInt(), 255, 170, 90)
                    canvas.drawCircle(-dp(5f), 0f, dp(2f), dot)
                    canvas.restore()
                }
                3 -> {
                    val b = sim.bodies[e.a]
                    val bx = px(b.x); val by = py(b.y)
                    val r = max(2f, rad(b))
                    val hx = bx; val hy = by - r * 2.4f
                    val startX = bx + sw * 0.6f; val startY = by - sh * 0.4f
                    val ux: Float; val uy: Float
                    if (p < 0.3f) {
                        val k = smooth(p / 0.3f)
                        ux = startX + (hx - startX) * k; uy = startY + (hy - startY) * k
                    } else if (p < 0.75f) {
                        ux = hx; uy = hy + sin(t * 2.0).toFloat() * dp(3f)
                    } else {
                        val k = smooth((p - 0.75f) / 0.25f)
                        ux = hx + (startX - hx) * k; uy = hy + (startY - hy) * k
                    }
                    if (p > 0.33f && p < 0.72f) {
                        path.rewind()
                        path.moveTo(ux - r * 0.35f, uy)
                        path.lineTo(ux + r * 0.35f, uy)
                        path.lineTo(bx + r * 0.8f, by)
                        path.lineTo(bx - r * 0.8f, by)
                        path.close()
                        disc.shader = LinearGradient(ux, uy, bx, by,
                            intArrayOf(Color.argb((110 * fade).toInt(), 150, 255, 210), Color.argb(0, 120, 255, 200)),
                            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                        canvas.drawPath(path, disc)
                        disc.shader = null
                    }
                    dot.color = Color.argb(255, 190, 205, 220)
                    canvas.drawOval(RectF(ux - r * 0.9f, uy - r * 0.22f, ux + r * 0.9f, uy + r * 0.22f), dot)
                    dot.color = Color.argb(230, 150, 230, 255)
                    canvas.drawOval(RectF(ux - r * 0.4f, uy - r * 0.5f, ux + r * 0.4f, uy + r * 0.1f), dot)
                    for (k in 0 until 5) {
                        val lx = ux - r * 0.7f + r * 1.4f * k / 4f
                        val on = ((t * 4.0 + k).toInt() % 5) == 0
                        dot.color = Color.argb(if (on) 255 else 90, 255, 210, 120)
                        canvas.drawCircle(lx, uy + r * 0.12f, max(0.8f, dp(1.2f)), dot)
                    }
                }
                15 -> {
                    val b = sim.bodies[e.a]
                    val bx = px(b.x); val by = py(b.y)
                    val sx = px(0f); val sy = py(0f)
                    stroke.strokeWidth = dp(1.6f)
                    stroke.color = Color.argb((a * 0.6f).toInt(), 130, 255, 210)
                    stroke.pathEffect = DashPathEffect(floatArrayOf(dp(4f), dp(10f)), -e.t * dp(30f))
                    canvas.drawLine(sx, sy, bx, by, stroke)
                    stroke.pathEffect = null
                    val k = (p * 1.2f).coerceIn(0f, 1f)
                    dot.color = Color.argb(255, 180, 255, 230)
                    canvas.drawCircle(sx + (bx - sx) * k, sy + (by - sy) * k, dp(3f), dot)
                }
                4 -> {
                    val b = sim.bodies[e.a]
                    val cx = px(b.x) + dp(120f); val cy = py(b.y) - dp(150f)
                    val rr = dp(20f) + smooth(p) * max(sw, sh) * 0.7f
                    glow.shader = RadialGradient(cx, cy, max(1f, rr),
                        intArrayOf(Color.argb((220 * (1f - p) * fade).toInt(), 255, 250, 235),
                            Color.argb((110 * (1f - p) * fade).toInt(), 130, 200, 255),
                            Color.argb(0, 40, 90, 200)),
                        floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, rr, glow)
                    glow.shader = null
                }
                5 -> {
                    val b = sim.bodies[e.a]
                    val bx = px(b.x); val by = py(b.y)
                    if (p < 0.55f) {
                        val k = 1f - p / 0.55f
                        stroke.strokeWidth = dp(2.4f)
                        stroke.color = Color.argb(a, 255, 190, 120)
                        canvas.drawLine(bx + dp(420f) * k, by - dp(300f) * k, bx, by, stroke)
                    } else {
                        val k = smooth(((p - 0.55f) / 0.45f).coerceIn(0f, 1f))
                        stroke.strokeWidth = dp(2f)
                        stroke.color = Color.argb((220 * (1f - k) * fade).toInt(), 255, 150, 80)
                        canvas.drawCircle(bx, by, dp(10f) + k * dp(90f), stroke)
                    }
                }
                6 -> {
                    val cx = px(0f); val cy = py(0f)
                    val fp = smooth(p)
                    stroke.strokeWidth = dp(2f)
                    stroke.color = Color.argb((200 * fade).toInt(), 255, 195, 100)
                    for (k in 0 until 3) {
                        val ang = e.rot + k * 2.1f
                        val r0 = 34f * s
                        val r1 = r0 + dp(130f) * fp
                        path.rewind()
                        path.moveTo(cx + cos(ang) * r0, cy + sin(ang) * r0 * yScale)
                        path.quadTo(cx + cos(ang + 0.5f) * r1 * 0.8f, cy + sin(ang + 0.5f) * r1 * 0.8f * yScale,
                            cx + cos(ang) * r1, cy + sin(ang) * r1 * yScale)
                        canvas.drawPath(path, stroke)
                    }
                }
                7 -> {
                    val rnd = Random(e.seed)
                    for (k in 0 until 14) {
                        val sp = (p * 1.7f - k * 0.06f).coerceIn(0f, 1f)
                        if (sp <= 0f || sp >= 1f) continue
                        val x = rnd.nextFloat() * sw; val y = rnd.nextFloat() * sh * 0.7f
                        val len = dp(80f) * (1f - sp)
                        stroke.strokeWidth = dp(1.3f)
                        stroke.color = Color.argb((170 * (1f - sp)).toInt(), 205, 230, 255)
                        canvas.drawLine(x + len, y + len * 0.4f, x, y, stroke)
                    }
                }
                8 -> {
                    val b = sim.bodies[e.a]
                    val bx = px(b.x); val by = py(b.y)
                    val rr = dp(26f)
                    glow.shader = RadialGradient(bx, by, rr * 4f,
                        intArrayOf(Color.argb(0, 0, 0, 0), Color.argb((150 * fade).toInt(), 255, 170, 80), Color.argb(0, 0, 0, 0)),
                        floatArrayOf(0.34f, 0.5f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(bx, by, rr * 4f, glow)
                    glow.shader = null
                    dot.color = Color.BLACK
                    canvas.drawCircle(bx, by, rr, dot)
                    stroke.strokeWidth = dp(1.6f)
                    stroke.color = Color.argb((210 * fade).toInt(), 255, 200, 120)
                    canvas.drawCircle(bx, by, rr * 1.5f, stroke)
                }
                9 -> {
                    val cx = px(0f); val cy = py(0f)
                    val len = max(sw, sh) * 1.2f
                    canvas.save()
                    canvas.translate(cx, cy)
                    canvas.rotate(e.rot * 57.3f + smooth(p) * 25f)
                    glow.shader = LinearGradient(0f, 0f, len, 0f,
                        intArrayOf(Color.argb(0, 120, 220, 255), Color.argb((200 * fade).toInt(), 170, 245, 255), Color.argb(0, 120, 220, 255)),
                        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
                    val rw = dp(9f) * (1f + smooth(p))
                    canvas.drawRect(-len, -rw, len, rw, glow)
                    glow.shader = null
                    canvas.restore()
                }
                10 -> {
                    stroke.strokeWidth = dp(1.4f)
                    stroke.color = Color.argb((150 * fade).toInt(), 201, 162, 39)
                    path.rewind()
                    var first = true
                    for (b in sim.bodies) {
                        if (b.parent >= 0) continue
                        if (first) { path.moveTo(px(b.x), py(b.y)); first = false }
                        else path.lineTo(px(b.x), py(b.y))
                    }
                    canvas.drawPath(path, stroke)
                }
                11 -> {
                    val b = sim.bodies[2]
                    val bx = px(b.x); val by = py(b.y)
                    val r = max(3f, rad(b))
                    for (k in 0 until 3) {
                        val rr = r * (1.5f + k * 0.4f)
                        stroke.strokeWidth = dp(1.5f)
                        stroke.color = Color.argb((150 * fade * (1f - k * 0.3f)).toInt(), 90, 255, 175)
                        canvas.drawArc(RectF(bx - rr, by - rr, bx + rr, by + rr), 200f + k * 18f, 140f, false, stroke)
                    }
                }
                12 -> {
                    val cx = sw * 0.5f; val cy = sh * 0.32f
                    val r = dp(30f) + smooth(p) * dp(55f)
                    for (k in 0 until 6) {
                        val rr = r * (1f - k * 0.13f)
                        stroke.strokeWidth = dp(1.3f)
                        stroke.color = Color.argb((160 * fade * (1f - k * 0.14f)).toInt(), if (k % 2 == 0) 130 else 205, 165, 255)
                        canvas.save()
                        canvas.translate(cx, cy)
                        canvas.rotate((t * 18.0 + k * 15.0).toFloat())
                        canvas.drawOval(-rr, -rr * 0.6f, rr, rr * 0.6f, stroke)
                        canvas.restore()
                    }
                }
                13 -> {
                    val rnd = Random(e.seed)
                    for (k in 0 until 3) {
                        val nx = rnd.nextFloat() * sw; val ny = rnd.nextFloat() * sh
                        val rr = max(sw, sh) * (0.25f + 0.1f * k)
                        val c = when (k) { 0 -> Color.rgb(60, 140, 255); 1 -> Color.rgb(160, 80, 255); else -> Color.rgb(60, 220, 200) }
                        glow.shader = RadialGradient(nx, ny, rr,
                            intArrayOf(Color.argb((40 * fade).toInt(), Color.red(c), Color.green(c), Color.blue(c)), Color.argb(0, 0, 0, 0)),
                            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                        canvas.drawCircle(nx, ny, rr, glow)
                        glow.shader = null
                    }
                }
                14 -> {
                    val bx = sw * (p * 1.4f - 0.2f); val by = sh * 0.2f
                    val rr = dp(10f)
                    glow.shader = RadialGradient(bx, by, rr * 6f,
                        intArrayOf(Color.argb((200 * fade).toInt(), 255, 215, 145), Color.argb(0, 255, 140, 60)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(bx, by, rr * 6f, glow)
                    glow.shader = null
                    dot.color = Color.rgb(255, 238, 205)
                    canvas.drawCircle(bx, by, rr, dot)
                }
                16 -> {
                    val b = sim.bodies[10]
                    val bx = px(b.x); val by = py(b.y)
                    val r = max(3f, rad(b))
                    for (k in 0 until 3) {
                        val rr = r * (2.1f + k * 0.4f) + smooth(p) * dp(8f)
                        stroke.strokeWidth = dp(1.1f)
                        stroke.color = Color.argb((140 * fade * (1f - k * 0.25f)).toInt(), 228, 199, 124)
                        canvas.save()
                        canvas.translate(bx, by)
                        canvas.rotate(-16f + k * 7f * smooth(p))
                        canvas.drawOval(-rr, -rr * 0.4f, rr, rr * 0.4f, stroke)
                        canvas.restore()
                    }
                }
            }
        }
    }
}
