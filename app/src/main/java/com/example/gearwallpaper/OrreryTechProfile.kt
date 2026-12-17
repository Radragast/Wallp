package com.example.gearwallpaper

object TechBranch {
    const val BIO = 0
    const val CYBER = 1
    const val ENERGY = 2
    const val ASTRO = 3
    const val CIVICS = 4
    const val COHESION = 5
    const val COUNT = 6
    const val MAX = 4f

    val names = arrayOf("БиоТех", "КиберНет", "ЭнергоЯдро", "АстроИнж", "Управление", "Сплочённость")
    val short = arrayOf("био", "кибер", "энерго", "астро", "управ", "сплоч")

    val capTech = intArrayOf(0, 0, 1, 2, 2, 3, 3, 4)
    val capSocial = intArrayOf(0, 0, 0, 1, 2, 3, 3, 4)

    fun cap(branch: Int, stage: Int): Float {
        val s = stage.coerceIn(0, 7)
        return (if (branch >= CIVICS) capSocial[s] else capTech[s]).toFloat()
    }

    val affinity = arrayOf(
        floatArrayOf(1.6f, 0.9f, 0.8f, 0.8f, 1.0f, 1.2f),
        floatArrayOf(0.8f, 1.6f, 1.0f, 0.9f, 0.9f, 0.7f),
        floatArrayOf(0.8f, 1.0f, 1.6f, 1.3f, 1.0f, 0.9f),
        floatArrayOf(1.2f, 1.2f, 0.7f, 0.7f, 1.3f, 1.4f)
    )

    fun affinityOf(path: Int, branch: Int): Float {
        if (path !in affinity.indices) return 1f
        if (branch !in 0 until COUNT) return 1f
        return affinity[path][branch]
    }
}

object OrreryTechProfile {
    const val EXPANSION = 0
    const val SCIENCE = 1
    const val AGGRESSION = 2
    const val CAUTION = 3
    const val BIO = 4
    const val TRAITS = 5

    private fun c01(v: Float) = if (v < 0f) 0f else if (v > 1f) 1f else v

    fun mean(tech: FloatArray): Float {
        var m = 0f
        for (i in 0 until TechBranch.COUNT) m += tech[i] / TechBranch.MAX
        return m / TechBranch.COUNT
    }

    fun traits(tech: FloatArray, out: FloatArray) {
        val m = mean(tech)
        val d = FloatArray(TechBranch.COUNT) { tech[it] / TechBranch.MAX - m }
        out[EXPANSION] = c01(0.50f + 0.90f * d[TechBranch.ASTRO] + 0.40f * d[TechBranch.ENERGY])
        out[SCIENCE] = c01(0.50f + 0.90f * d[TechBranch.CYBER] + 0.40f * d[TechBranch.BIO])
        out[AGGRESSION] = c01(0.35f + 0.80f * d[TechBranch.ASTRO] - 0.70f * d[TechBranch.CIVICS] - 0.50f * d[TechBranch.COHESION])
        out[CAUTION] = c01(0.40f + 0.70f * d[TechBranch.CIVICS] + 0.50f * d[TechBranch.COHESION] - 0.50f * d[TechBranch.ASTRO])
        out[BIO] = c01(0.50f + 0.90f * d[TechBranch.BIO] + 0.30f * d[TechBranch.COHESION])
    }

    fun blend(into: FloatArray, from: FloatArray, k: Float) {
        val kk = k.coerceIn(0f, 1f)
        for (i in 0 until TRAITS) into[i] += (from[i] - into[i]) * kk
    }

    fun grow(tech: FloatArray, stage: Int, path: Int, dt: Float, civSpeed: Float, secondsPerLevel: Float) {
        if (dt <= 0f || civSpeed <= 0f || secondsPerLevel <= 0f) return
        val step = dt * civSpeed / secondsPerLevel
        for (i in 0 until TechBranch.COUNT) {
            val cap = TechBranch.cap(i, stage)
            if (tech[i] >= cap) { tech[i] = cap; continue }
            tech[i] = minOf(cap, tech[i] + step * TechBranch.affinityOf(path, i))
        }
    }
}
