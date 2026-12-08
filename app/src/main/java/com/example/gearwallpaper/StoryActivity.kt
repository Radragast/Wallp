package com.example.gearwallpaper

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class StoryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(36))
            setBackgroundColor(Color.rgb(6, 9, 16))
        }
        setContentView(ScrollView(this).apply { addView(col) })

        col.addView(TextView(this).apply {
            text = "Летопись эпох"
            textSize = 22f
            setTextColor(Color.rgb(228, 199, 124))
        })
        col.addView(TextView(this).apply { height = dp(16) })

        val stories = OrreryStory.list(this)
        if (stories.isEmpty()) {
            col.addView(TextView(this).apply {
                text = "Пока нет завершённых эпох. История появится после первого финала."
                textSize = 14f
                setTextColor(Color.rgb(190, 210, 230))
            })
            return
        }

        for (s in stories) {
            val b = Button(this).apply {
                text = s.title
                isAllCaps = false
                setOnClickListener { open(s) }
            }
            col.addView(b)
            col.addView(TextView(this).apply { height = dp(8) })
        }
    }

    private fun open(s: OrreryStory.Story) {
        AlertDialog.Builder(this)
            .setTitle(s.title)
            .setMessage(s.text)
            .setPositiveButton("Отправить") { _, _ ->
                startActivity(OrreryStory.shareIntent(s.text))
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }
}