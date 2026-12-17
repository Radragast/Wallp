package com.example.gearwallpaper

import kotlin.random.Random

object CrisisConst {
    const val TECH_MAIN = 12f
    const val TECH_SEC = 5f
    const val INVEST_COEF = 15f
    const val INVEST_LEVEL = 1f
    const val CHANCE_JITTER = 10f
    const val CHANCE_MIN = 5f
    const val CHANCE_MAX = 95f

    const val LOSS_MAIN = 7f
    const val LOSS_SEC = 3f
    const val LOSS_FLAT = 20f
    const val LOSS_MIN = 2f

    const val FAIL_ADD = 25f
    const val FAIL_JITTER = 15f
    const val FAIL_MAX = 99f

    const val REGRESS_LIGHT = 0.3f
    const val REGRESS_HEAVY = 0.6f
    const val REGRESS_TOTAL = 1.0f
}

data class CrisisRoll(val chance: Int, val lossSuccess: Int, val lossFail: Int) {
    fun expectedLoss(): Float =
        chance / 100f * lossSuccess + (1f - chance / 100f) * lossFail
}

object OrreryCrisisMath {
    private fun clamp(v: Float, lo: Float, hi: Float) =
        if (v < lo) lo else if (v > hi) hi else v

    fun chanceBase(baseSuccess: Int, main: Float, sec: Float): Float {
        val raw = baseSuccess +
            main * CrisisConst.TECH_MAIN +
            sec * CrisisConst.TECH_SEC +
            CrisisConst.INVEST_LEVEL * CrisisConst.INVEST_COEF
        return clamp(raw, CrisisConst.CHANCE_MIN, CrisisConst.CHANCE_MAX)
    }

    fun lossOnSuccess(baseLoss: Int, main: Float, sec: Float): Float {
        val raw = baseLoss -
            main * CrisisConst.LOSS_MAIN -
            sec * CrisisConst.LOSS_SEC -
            CrisisConst.LOSS_FLAT
        return clamp(raw, CrisisConst.LOSS_MIN, 100f)
    }

    fun lossOnFail(baseLoss: Int, rnd: Random): Float {
        val raw = baseLoss + CrisisConst.FAIL_ADD + rnd.nextInt(CrisisConst.FAIL_JITTER.toInt() + 1)
        return clamp(raw, 0f, CrisisConst.FAIL_MAX)
    }

    fun roll(baseSuccess: Int, baseLoss: Int, main: Float, sec: Float, rnd: Random): CrisisRoll {
        val j = rnd.nextInt(2 * CrisisConst.CHANCE_JITTER.toInt() + 1) - CrisisConst.CHANCE_JITTER.toInt()
        val ch = clamp(chanceBase(baseSuccess, main, sec) + j,
            CrisisConst.CHANCE_MIN, CrisisConst.CHANCE_MAX)
        return CrisisRoll(
            Math.round(ch),
            Math.round(lossOnSuccess(baseLoss, main, sec)),
            Math.round(lossOnFail(baseLoss, rnd))
        )
    }

    fun succeeds(chance: Int, rnd: Random): Boolean = rnd.nextInt(100) < chance

    fun regress(success: Boolean, severity: Int): Float = when {
        success -> 0f
        severity >= 2 -> CrisisConst.REGRESS_TOTAL
        severity == 1 -> CrisisConst.REGRESS_HEAVY
        else -> CrisisConst.REGRESS_LIGHT
    }
}
