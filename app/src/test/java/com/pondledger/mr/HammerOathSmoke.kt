package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class HammerOathSmoke {
    @Test fun workshopsShareResearchButRememberTheStartingTool() {
        var a=ForgeAccount(coins=5000000.toBigInteger())
        val line=listOf(HammerCore.EYE,HammerCore.STREAK,HammerCore.INLAY)
        for(c in line)repeat(4){a=a.polish(c)}
        assertEquals(3,a.bench.level(line.first()))
        assertEquals(a,a.mount(line[1]))
        val fifth=ForgeGame.start(7,1243L).copy(phase=Phase.FORGE,strikes=5,
            cores=a.bench.snapshot(0),frenzyMs=1100,hammerVariant=23)
        val sixth=fifth.strike(true)
        repeat(5){a=a.practiceHammer(fifth,sixth)}
        assertEquals(3,a.bench.unlocked(0))
        assertEquals(1,a.bench.unlocked(23))
        for(c in line)a=a.mount(c)
        val first=a.bench.snapshot(0)
        assertEquals(2,first.series)
        assertEquals(-1,a.bench.snapshot(23).series)
        val play=fifth.copy(cores=first,chain=2,bladePrecisionHits=3)
        assertTrue(play.gazeDwellPercent<fifth.gazeDwellPercent)
        assertTrue(play.strike(true).bonus>0)
        val other=a.buy("hammer-23").equip("hammer-23").mount(line[0])
        assertEquals(first,other.bench.snapshot(0))
        assertEquals(3,other.bench.snapshot(23).rank(line[0]))
        assertEquals(-1,other.bench.snapshot(23).series)
    }

    @Test fun oathCapIncludesFeesAndDailyOreUseResetsAtDawn() {
        for(days in listOf(7,24)) {
            val plain=ForgeGame.start(days,72L).takeRelic(0)
            val initial=plain.copy(oath=ForgeOath(OathRule.ALL))
            assertEquals(15,initial.oath.risk)
            assertEquals(plain.quota.percent(180),initial.quota)
            val first=initial.grab(0).place().copy(strikes=6,grade=4,bladePrecisionHits=4,
                temper=Temper.MOON,value=initial.quota*1000.toBigInteger())
            val max=first.quota.percent(60)
            assertTrue(first.commissionReady)
            assertEquals(max,first.totalOfferValue)
            assertEquals(max,first.copy(value=max-1.toBigInteger()).totalOfferValue)
            assertEquals(first.quota.percent(15),first.copy(temper=Temper.NONE).totalOfferValue)
            val once=first.offer()
            assertFalse(once.paid)
            val repeat=once.grab(0).place().copy(strikes=6,bladePrecisionHits=4,temper=Temper.SUN,value=first.value)
            assertEquals(first.quota.percent(15),repeat.totalOfferValue)
            val second=repeat.copy(ore=1).offer()
            assertTrue(second.paid)
            val next=second.copy(phase=Phase.DUSK).ringBell()
            assertEquals(0,next.oath.ores)
            assertEquals(15,next.oath.risk)
            val end=second.copy(day=days,phase=Phase.DUSK)
            val final=end.copy(tribute=end.quota)
            val win=ForgeLedger(final,ForgeAccount()).bell()
            assertEquals(Phase.WON,win.game.phase)
            assertEquals(win,win.bell())
            assertEquals(1,win.account.bench.trials)
            assertEquals(final.oath.premium(days).toBigInteger(),win.account.coins)
            assertTrue(win.account.bench.secured==255)
        }
    }
}
