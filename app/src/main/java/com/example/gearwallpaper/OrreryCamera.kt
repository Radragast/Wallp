package com.example.gearwallpaper

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class OrreryCamera(ctx: Context) {
    var x = 0f
    var y = 0f
    var zoom = 1f
    var interactive = false

    private var tx = 0f
    private var ty = 0f
    private var tzoom = 1f
    private var zoomMax = 8f
    private var sw = 1f
    private var sh = 1f
    private var shift = 0f
    private var ys = 1f
    private var base = 1f
    private var gesture = false
    private var idle = 0f
    private var snapCd = 0f
    private var consumed = false

    private var focus = -1
    private var ease = 1f
    private var sx0 = 0f
    private var sy0 = 0f

    private val scaleDet = ScaleGestureDetector(ctx,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(d: ScaleGestureDetector): Boolean {
                gesture = true
                focus = -1
                return interactive
            }
            override fun onScaleEnd(d: ScaleGestureDetector) {
                gesture = false
                idle = 0f
            }
            override fun onScale(d: ScaleGestureDetector): Boolean {
                if (!interactive) return false
                val sOld = base * zoom
                val sNew = (base * tzoom * d.scaleFactor).coerceIn(base, base * zoomMax)
                val wx = (d.focusX - sw / 2f - shift) / sOld + x
                val wy = (d.focusY - sh / 2f) / sOld + y
                tx = wx - (d.focusX - sw / 2f - shift) / sNew
                ty = wy - (d.focusY - sh / 2f) / sNew
                tzoom = sNew / base
                clamp()
                return true
            }
        })

    private val gestDet = GestureDetector(ctx,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                gesture = true
                idle = 0f
                return interactive
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                if (!interactive) return false
                focus = -1
                val s = base * zoom
                tx -= dx / s
                ty -= dy / s
                clamp()
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                interactive = !interactive
                focus = -1
                if (!interactive) { tx = 0f; ty = 0f; tzoom = 1f }
                consumed = true
                return true
            }
        })

    fun onTouch(e: MotionEvent): Boolean {
        scaleDet.onTouchEvent(e)
        gestDet.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { gesture = false; idle = 0f }
        }
        val out = interactive || consumed
        consumed = false
        return out
    }

    private fun clamp() {
        if (tzoom < 1.4f) { tx = 0f; ty = 0f }
        val maxPan = max(0f, 820f - 260f / tzoom)
        tx = tx.coerceIn(-maxPan, maxPan)
        ty = ty.coerceIn(-maxPan * ys, maxPan * ys)
        tzoom = tzoom.coerceIn(1f, zoomMax)
    }

    fun frame(dt: Float, sw: Float, sh: Float, shift: Float, ys: Float,
              base: Float, psize: Float, bodies: List<SimBody>) {
        this.sw = sw; this.sh = sh; this.shift = shift
        this.ys = ys; this.base = base
        zoomMax = max(2f, (0.45f * min(sw, sh)) / (24f * base * psize))

        if (!interactive) {
            focus = -1
            tx = 0f; ty = 0f; tzoom = 1f
        }

        idle += dt
        snapCd = max(0f, snapCd - dt)

        if (interactive && focus != -1) {
            if (focus == -2) { tx = 0f; ty = 0f }
            else {
                val b = bodies.getOrNull(focus)
                if (b == null || b.destroyed) focus = -1
                else { tx = b.x; ty = b.y * ys }
            }
        }

        if (interactive && !gesture && focus == -1 && idle > 0.7f && snapCd <= 0f && zoom > 2f) {
            val s = base * zoom
            val cx = sw / 2f + shift
            val cy = sh / 2f
            var bi = -1
            var bx = 0f; var by = 0f
            var bd = Float.MAX_VALUE
            fun consider(idx: Int, wx: Float, wy: Float) {
                val sxp = (wx - x) * s + sw / 2f + shift
                val syp = (wy - y) * s + sh / 2f
                val d = hypot(sxp - cx, syp - cy)
                if (d < bd) { bd = d; bi = idx; bx = wx; by = wy }
            }
            consider(-2, 0f, 0f)
            for (i in bodies.indices) {
                val b = bodies[i]
                if (b.destroyed) continue
                if (b.pop > 1e3 || b.stage >= 5 || b.ringBuilt || b.elevator) consider(i, b.x, b.y * ys)
            }
            if (bd < 0.33f * min(sw, sh) && bd > 4f) {
                focus = bi
                ease = 0f
                sx0 = x; sy0 = y
                tx = bx; ty = by
            }
        }

        if (interactive && focus != -1) {
            if (ease < 1f) {
                ease = min(1f, ease + dt / 0.6f)
                val u = ease * ease * (3f - 2f * ease)
                x = sx0 + (tx - sx0) * u
                y = sy0 + (ty - sy0) * u
            } else {
                x = tx
                y = ty
            }
        } else {
            val k = min(1f, dt * 6f)
            x += (tx - x) * k
            y += (ty - y) * k
        }
        zoom += (tzoom - zoom) * min(1f, dt * 6f)
    }
}
