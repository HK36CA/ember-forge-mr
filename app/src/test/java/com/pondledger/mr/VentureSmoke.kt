package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class VentureSmoke {
    @Test fun studyAndDraftAreSeparateAndHaveRealCosts() {
        val purse=ForgeAccount(coins=10000.toBigInteger(),guild=Guild().credit(30))
        assertSame(purse,purse.learn(CraftStudy.REPAIR))
        val skilled=purse.learn(CraftStudy.BELLOWS)
        assertEquals(purse.coins-75.toBigInteger(),skilled.coins)
        assertEquals(29,skilled.guild.stamps)
        val day=ForgeGame.start(7,84).withWorkshop(skilled.guild.ranks,0,0).takeRelic(0)
        val weapon=day.grab(0).place().trick(Trick.BELLOWS)
        assertEquals(1,weapon.charge)
        assertSame(weapon,weapon.trick(Trick.BELLOWS))
        val dusk=weapon.copy(tribute=weapon.quota).prepareBell()
        val fresh=dusk.ringBell()
        assertTrue(fresh.draftPending)
        val reroll=fresh.rerollPlans()
        assertTrue(reroll.blueprints().none { it in fresh.blueprints() })
        assertSame(reroll,reroll.rerollPlans())
        val choice=reroll.blueprints().first()
        val upgraded=reroll.choosePlan(choice)
        assertEquals(1,upgraded.path.count(choice))
        assertFalse(upgraded.council)
        assertFalse(upgraded.path.spent(BELLOWS_USED))
        assertSame(upgraded,upgraded.choosePlan(choice))
    }

    @Test fun tributeAloneCannotOpenTheDragonAndEachEndingPaysOnce() {
        val start=ForgeGame.start(12,1999).withWorkshop(Guild().ranks,2,0).takeRelic(0)
        assertSame(start,start.grab(0))
        val day=start.chooseRoad(true)
        assertEquals(4,day.blanks)
        assertEquals(day.ventureQuota(false).percent(135),day.quota)
        val valuable=day.copy(phase=Phase.FORGE,value=1000000.toBigInteger())
        assertEquals(valuable.quota.percent(25),valuable.offerValue)
        assertEquals(valuable.unrestrictedOffer,valuable.copy(strikes=4).offerValue)
        val salt=valuable.copy(day=4)
        assertEquals(salt.quota.percent(60),salt.offerValue)
        assertEquals(valuable.value,salt.value)
        val lake=valuable.copy(day=8)
        assertEquals(lake.unrestrictedOffer,lake.copy(temper=Temper.TIDE).offerValue)
        val peak=valuable.copy(day=11)
        assertEquals(peak.unrestrictedOffer,peak.copy(chain=4).offerValue)
        val missed=day.copy(day=3,tribute=1000000.toBigInteger(),phase=Phase.DUSK)
        assertEquals(1,missed.ringBell().anger)
        assertEquals(0,missed.ringBell().sealCount)
        val banks=missed.copy(phase=Phase.FORGE,day=6,ore=0,strikes=1).offer()
        assertFalse(banks.path.proven)
        assertFalse(banks.grab(0).place().copy(strikes=2).offer().path.proven)
        assertTrue(banks.grab(1).place().copy(strikes=1).offer().path.proven)
        val result=day.copy(phase=Phase.WON,day=12)
        assertSame(result,result.conclude(VoyageEnd.DRAGON))
        val finale=result.copy(commissionsCompleted=4,path=result.path.copy(seals=15))
        var wallet=ForgeAccount()
        for (end in VoyageEnd.entries) {
            var previous=finale
            var next=finale.conclude(end)
            if (end==VoyageEnd.DRAGON) {
                val attempt=next.listen(false)
                val failed=attempt.reply((attempt.chant[0]+1)%3)
                assertEquals(2,failed.shields)
                repeat(3) { round ->
                    val tune=next.chant
                    assertEquals(5+round,tune.size)
                    next=next.listen(round==0)
                    for(i in tune) {
                        previous=next
                        next=next.hitRune(i)
                    }
                }
            }
            assertEquals(Phase.FREED,next.phase)
            assertEquals(end,next.path.ending)
            wallet=wallet.voyageProgress(previous,next)
            assertSame(wallet,wallet.voyageProgress(next,next))
        }
        assertEquals(7,wallet.expeditions.endings)
        assertEquals(3,wallet.expeditions.completed)
        val again=ForgeGame.start(12,7).withWorkshop(wallet.guild.ranks,0,wallet.expeditions.endings)
        assertTrue(again.path.has(ForgePlan.SHELL))
        assertEquals(2,again.path.credits)
        assertEquals(2,again.rerollLimit)
    }
}
