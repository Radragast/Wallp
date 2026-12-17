package com.example.gearwallpaper

import android.app.Activity
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager

class InteractiveActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var holder: SurfaceHolder
    private lateinit var camera: OrreryCamera
    @Volatile private var running = false
    @Volatile private var sw = 0f
    @Volatile private var sh = 0f
    private var t = 0.0
    private var lastT = 0L
    private var thread: Thread? = null
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        camera = OrreryCamera(this)
        hint.textSize = 40f
        hint.color = Color.rgb(200, 220, 240)
        val sv = SurfaceView(this)
        holder = sv.holder
        holder.addCallback(this)
        setContentView(sv)
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        camera.interactive = true
        running = true
        lastT = System.nanoTime()
        thread = Thread { loop() }.also { it.start() }
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {
        sw = w.toFloat(); sh = hh.toFloat()
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        running = false
        thread?.join(500)
        thread = null
    }

    override fun onTouchEvent(e: MotionEvent): Boolean = camera.onTouch(e)

    override fun onPause() {
        super.onPause()
        OrreryBridge.engine?.persist()
    }

    private fun loop() {
        while (running) {
            val now = System.nanoTime()
            val dt = ((now - lastT) / 1e9).coerceIn(0.0, 0.05)
            lastT = now
            t += dt
            val eng = OrreryBridge.engine
            val c = try { holder.lockCanvas() } catch (_: Exception) { null }
            if (c != null) {
                try {
                    if (eng != null && sw > 0f && sh > 0f) {
                        eng.renderExternal(c, t, sw, sh, camera)
                    } else {
                        c.drawColor(Color.rgb(3, 5, 11))
                        c.drawText("Сначала установи обои, затем открой режим", 40f, sh / 2f, hint)
                    }
                } finally {
                    try { holder.unlockCanvasAndPost(c) } catch (_: Exception) {}
                }
            }
            try { Thread.sleep(16) } catch (_: InterruptedException) {}
        }
    }
}
