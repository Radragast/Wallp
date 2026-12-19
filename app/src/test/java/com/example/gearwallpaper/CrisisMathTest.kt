package com.example.gearwallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CrisisMathTest {
    private val ast = 30
    private val astLoss = 65

    @Test fun chanceNeutralWithMediumInvest() {
        assertEquals(45f, OrreryCrisisMath.chanceBase(ast, 0f, 0f), 0.001f)
    }

    @Test fun chanceSaturatesAt95() {
        assertEquals(95f, OrreryCrisisMath.chanceBase(ast, 4f, 4f), 0.001f)
    }

    @Test fun chanceFloorAt5() {
        assertEquals(5f, OrreryCrisisMath.chanceBase(-100, 0f, 0f), 0.001f)
    }

    @Test fun successLossFloorAt2() {
        // Для астероида (65) при макс. техе: 65 - 28 - 12 - 20 = 5
        assertEquals(5f, OrreryCrisisMath.lossOnSuccess(astLoss, 4f, 4f), 0.001f)
        // А вот для пандемии (baseLoss 20) при макс. техе сработает пол в 2%: 20 - 40 - 20 < 2 -> 2
        assertEquals(2f, OrreryCrisisMath.lossOnSuccess(20, 4f, 4f), 0.001f)
    }

    @Test fun failCapAt99() {
        val r = Random(1)
        repeat(200) {
            assertTrue(OrreryCrisisMath.lossOnFail(astLoss, r) <= 99f)
        }
    }

    @Test fun asteroidBalanceLadder() {
        assertEquals(45f, OrreryCrisisMath.lossOnSuccess(astLoss, 0f, 0f), 0.001f)
        assertEquals(28f, OrreryCrisisMath.lossOnSuccess(astLoss, 2f, 1f), 0.001f)
        assertEquals(18f, OrreryCrisisMath.lossOnSuccess(astLoss, 3f, 2f), 0.001f)
        assertEquals(74f, OrreryCrisisMath.chanceBase(ast, 2f, 1f), 0.001f)
    }

    @Test fun expectedLossDropsWithTech() {
        val a = CrisisRoll(45, 45, 95).expectedLoss()
        val b = CrisisRoll(74, 28, 95).expectedLoss()
        val c = CrisisRoll(95, 18, 95).expectedLoss()
        assertTrue(a > b && b > c)
        assertEquals(72.25f, a, 0.5f)
    }

    @Test fun sameSeedSameRoll() {
        val x = OrreryCrisisMath.roll(ast, astLoss, 2f, 1f, Random(42))
        val y = OrreryCrisisMath.roll(ast, astLoss, 2f, 1f, Random(42))
        assertEquals(x, y)
    }

    @Test fun jitterStaysInBounds() {
        val r = Random(7)
        repeat(500) {
            val roll = OrreryCrisisMath.roll(ast, astLoss, 0f, 0f, r)
            assertTrue(roll.chance in 35..55)
            assertTrue(roll.lossFail in 90..99)
        }
    }

    @Test fun traitsNeutralWhenFlat() {
        val t = FloatArray(6) { 2f }
        val out = FloatArray(5)
        OrreryTechProfile.traits(t, out)
        assertEquals(0.5f, out[0], 0.001f)
        assertEquals(0.35f, out[2], 0.001f)
        assertEquals(0.4f, out[3], 0.001f)
    }

    @Test fun astroProfileIsAggressive() {
        val t = FloatArray(6); t[TechBranch.ASTRO] = 4f
        val out = FloatArray(5)
        OrreryTechProfile.traits(t, out)
        assertEquals(1f, out[0], 0.001f)
        assertEquals(1f, out[2], 0.001f)
        assertEquals(0f, out[3], 0.001f)
    }

    @Test fun civicsProfileIsPeaceful() {
        val t = FloatArray(6); t[TechBranch.CIVICS] = 4f
        val out = FloatArray(5)
        OrreryTechProfile.traits(t, out)
        assertEquals(0f, out[2], 0.001f)
        assertTrue(out[3] > 0.9f)
    }

    @Test fun socialBranchesLockedBeforeSapience() {
        assertEquals(0f, TechBranch.cap(TechBranch.CIVICS, 2), 0.001f)
        assertEquals(1f, TechBranch.cap(TechBranch.CIVICS, 3), 0.001f)
        assertEquals(1f, TechBranch.cap(TechBranch.BIO, 2), 0.001f)
    }

@Test fun tierOneFailIsSofter() {
        val a = OrreryCrisisMath.lossOnFail(40, Random(5), 0)
        val b = OrreryCrisisMath.lossOnFail(40, Random(5), 1)
        assertEquals(10f, a - b, 0.001f)
    }

    @Test fun growthRespectsCap() {
        val t = FloatArray(6)
        OrreryTechProfile.grow(t, 2, 0, 100000f, 1f, 2400f)
        assertEquals(1f, t[TechBranch.BIO], 0.001f)
        assertEquals(0f, t[TechBranch.CIVICS], 0.001f)
    }
}
