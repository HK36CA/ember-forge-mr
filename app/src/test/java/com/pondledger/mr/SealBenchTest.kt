package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SealBenchTest {
    private val old = CollectedSword("trial:z","暮雪",9, 3400.toBigInteger(),1,
        BladeLook(44L, form = 2, print = 3, inset = 741), favorite = true)
    private val other = old.copy(id = "prism:x")
    private val wallet = ForgeAccount(coins = 133.toBigInteger(), collection = listOf(other, old))

    @Test fun missingDraftPauseAndAbandonCannotSpendOrSign() {
        val desk = SealBench().start(old).choose(SealInk.TIDE)
        val paused = desk.pause()
        val resumed = paused.resume()
        val mark = DojoMark(650, 4, center = true)
        assertSame(paused, paused.accept(desk.round, mark))
        assertSame(resumed, resumed.accept(desk.round, mark))
        val hit = resumed.accept(resumed.round, mark)
        assertEquals(1, hit.run?.hits)
        assertSame(wallet, hit.sign(wallet))
        assertSame(wallet, hit.equip(wallet, 2))
        assertSame(wallet, hit.close().sign(wallet))
        assertSame(old.look, old.showLook)
    }

    @Test fun signingAndRevertingAreLocalToTheSelectedSword() {
        fun sign(prior: ForgeAccount, perfect: Boolean): ForgeAccount {
            var desk = SealBench().start(old)
            for ((stage, ink) in SealInk.entries.withIndex()) {
                desk = desk.choose(ink)
                val id = desk.round
                repeat(4) { i ->
                    desk = desk.accept(id, DojoMark(64L * (1 + stage * 4 + i), i % 2, center = perfect || i <= stage))
                }
                assertEquals(0, desk.round)
            }
            assertEquals(SealStep.FINISH, desk.run?.step)
            assertTrue(desk.preview(desk.sword(prior)!!).masterSeal)
            val missing = prior.copy(collection = listOf(other))
            assertSame(missing, desk.sign(missing))
            assertSame(prior, desk.retry().sign(prior))
            return desk.sign(prior)
        }
        val signed = sign(wallet, true)
        assertSame(signed, sign(signed, false))
        val chosen = signed.displaySword!!
        assertEquals(old.copy(seals = SwordSeals().record(5, 12)), chosen)
        assertSame(other, signed.collection.first())
        assertTrue(chosen.showLook.masterSeal)
        val desk = SealBench().start(chosen)
        assertSame(signed, desk.equip(signed, 25))
        val clean = desk.equip(signed, -1)
        assertEquals(old.look, clean.displaySword!!.showLook)
        assertEquals(signed, desk.equip(clean, 5))
        assertEquals(wallet.coins, signed.coins)
        val earned = clean.recordAchievements(null, inventoryChanged = true).achievements
        assertTrue(earned.containsAll(listOf(ForgeAchievement.SEAL_FIRST, ForgeAchievement.SEAL_MASTER,
            ForgeAchievement.SEAL_RAINBOW)))
        assertFalse(ForgeAchievement.SEAL_SECRET in earned)
        val complete = (0..26).fold(SwordSeals()) { previous, code -> previous.record(code, 8) }
        val album = wallet.copy(collection = listOf(old.copy(seals = complete)))
            .recordAchievements(null, inventoryChanged = true)
        assertTrue(ForgeAchievement.SEAL_SECRET in album.achievements)
        assertTrue(ForgeAchievement.SEAL_ALBUM in album.achievements)
    }
}
