package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class ForgeSevenNightsSmoke {
    @Test fun sevenNightsShareAnEconomyAndEndInPairedSeals() {
        val gift = ForgeGame.start(7, 72)
        val roll = gift.refreshShelf()
        assertTrue(roll.shelf.none { it in gift.shelf })
        assertSame(roll, roll.refreshShelf())
        val run = roll.takeRelic(1).chooseOrder(true).methodForNextBlade(ForgeMethod.BRIGHT)
        assertEquals(7, (1..7).map { run.copy(day=it).tide }.distinct().size)
        val placed = run.grab(Ore.SILVER.ordinal).place()
        assertEquals(2, placed.charge)
        assertEquals(BladeStage.BLANK, placed.bladeStage)
        val first = placed.strike(precise=true)
        assertTrue(first.canQuench)
        val ward = first.quench(Temper.TIDE)
        assertTrue(ward.ward)
        assertSame(ward, ward.quench(Temper.SUN))
        val marks = Relic.entries.map { if (it == Relic.SUNSTONE || it == Relic.SALT) 1 else 0 }
        val linked = first.copy(day=6, relics=marks, charge=1, value=100.toBigInteger())
        assertEquals(135.toBigInteger(), linked.quench(Temper.SUN).value)
        val commission = ward.copy(bladePrecisionHits=2, grade=3, value=100.toBigInteger())
        assertTrue(commission.commissionReady)
        val dusk = commission.offer().copy(phase=Phase.DUSK)
        val dawn = ForgeLedger(dusk,ForgeAccount()).bell()
        assertEquals(2, dawn.account.guild.stamps)
        assertEquals(1, dawn.account.guild.study(CraftStudy.HEARTH).stamps)
        assertEquals(ForgeTide.MARKET, dawn.game.tide)
        assertFalse(dawn.game.express)
        val market = dawn.game.grab(0).place().copy(value=100.toBigInteger(), relics=marks)
        assertEquals(125.toBigInteger(), ForgeLedger(market, ForgeAccount()).sell().account.coins)
        var seals = dawn.game.copy(phase=Phase.WON, day=7, rushOrders=3).faceDragon()
        assertTrue(seals.dragonAwake)
        val echo = seals.hitRune(seals.rune)
        assertTrue(echo.waitingForSeal)
        assertNotEquals(seals.rune,echo.rune)
        val missed = echo.hitRune(seals.rune)
        assertEquals(2,missed.shields)
        assertFalse(missed.waitingForSeal)
        repeat(6) { seals = seals.hitRune(seals.rune) }
        assertEquals(Phase.FREED,seals.phase)
    }
}
