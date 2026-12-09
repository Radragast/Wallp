package com.example.gearwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.View

class SparkView(
    ctx: Context,
    private val data: List<Float>,
    private val epochs: List<Int>,
    private val label: String,
    private val valueText: String,
    private val accent: Int,
    private val heightDp: Int
) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val area = Path()

    init {
        line.style = Paint.Style.STROKE
        line.strokeWidth = 1.6f * d
        line.strokeJoin = Paint.Join.ROUND
        line.color = accent
        fill.style = Paint.Style.FILL
        fill.color = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))
        grid.style = Paint.Style.STROKE
        grid.strokeWidth = 1f
        grid.color = Color.argb(40, 140, 170, 200)
        mark.style = Paint.Style.STROKE
        mark.strokeWidth = 1f
        mark.color = Color.argb(95, 201, 162, 39)
        mark.pathEffect = DashPathEffect(floatArrayOf(3f * d, 4f * d), 0f)
        dot.style = Paint.Style.FILL
        dot.color = accent
        txt.textSize = 11f * d
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (heightDp * d).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val top = 16f * d
        val gh = h - top - 6f * d

        txt.textAlign = Paint.Align.LEFT
        txt.color = Color.rgb(160, 182, 206)
        canvas.drawText(label, 0f, 11f * d, txt)
        txt.textAlign = Paint.Align.RIGHT
        txt.color = accent
        canvas.drawText(valueText, w, 11f * d, txt)
        txt.textAlign = Paint.Align.LEFT

        if (data.size < 2) {
            txt.color = Color.rgb(120, 140, 165)
            canvas.drawText("накапливается…", 0f, top + gh * 0.6f, txt)
            return
        }

        var mn = Float.MAX_VALUE
        var mx = -Float.MAX_VALUE
        for (v in data) {
            if (v < mn) mn = v
            if (v > mx) mx = v
        }
        if (mx - mn < 1e-4f) mx = mn + 1f
        val span = mx - mn

        for (g in 0..2) canvas.drawLine(0f, top + gh * g / 2f, w, top + gh * g / 2f, grid)

        val n = data.size
        val dx = w / (n - 1).toFloat()
        for (i in 1 until n) {
            if (i < epochs.size && epochs[i] != epochs[i - 1]) {
                canvas.drawLine(i * dx, top, i * dx, top + gh, mark)
            }
        }

        path.rewind()
        for (i in 0 until n) {
            val x = i * dx
            val y = top + gh * (1f - (data[i] - mn) / span)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        area.set(path)
        area.lineTo(w, top + gh)
        area.lineTo(0f, top + gh)
        area.close()
        canvas.drawPath(area, fill)
        canvas.drawPath(path, line)
        canvas.drawCircle((n - 1) * dx, top + gh * (1f - (data[n - 1] - mn) / span), 2.2f * d, dot)
    }
}
