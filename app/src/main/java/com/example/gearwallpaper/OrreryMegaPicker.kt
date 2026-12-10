package com.example.gearwallpaper

import android.content.Context

object OrreryMegaPicker {
    private var mega: OrreryMega? = null
    private var ctx: Context? = null

    fun bind(m: OrreryMega, c: Context) {
        mega = m
        ctx = c
    }

    fun pick(i: Int) {
        mega?.pickCandidate(i)
    }

    fun currentKind(): Int = mega?.kind ?: -1
}
