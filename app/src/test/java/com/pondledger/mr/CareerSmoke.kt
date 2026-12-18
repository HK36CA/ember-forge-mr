package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class CareerSmoke {
    private val piece=ForgeGame.start(7,44).takeRelic(0).grab(0).place()
        .copy(strikes=6,grade=8,bladePrecisionHits=6)

    @Test fun oldAchievementsGrantEachLicenseOnceAndShiftsConsumeUses(){
        val veteran=ForgeAccount(achievements=CareerGoal.entries.map{it.badge}.toSet())
        val paid=CraftRole.entries.fold(veteran){a,r->a.claimCareer(r)}
        assertEquals(0xFFFFFF,paid.career.claimed)
        for(r in CraftRole.entries){
            assertEquals(3,paid.career.rank(r))
            assertSame(paid,paid.claimCareer(r))
        }
        val furnace=ForgeLedger(piece.copy(ward=true,shift=CraftShift(0,3)),paid).invokeRole()
        assertEquals(6,furnace.game.shift.left)
        val odds=furnace.game.strikeLot(false)
        assertEquals(0,odds.weights[0]+odds.weights[1])
        assertEquals(piece.strikeLot(false).weights.sum(),odds.weights.sum())
        assertTrue(furnace.game.strike().ward)
        val sky=ForgeLedger(piece.copy(shift=CraftShift(1,2),frenzyMs=500),paid).invokeRole()
        assertEquals(2,sky.game.strike(false).shift.left)
        assertEquals(1,sky.game.strike(true).shift.left)
        assertEquals(0,sky.game.strikeLot(true).weights[Mark.HOLD.ordinal])
        val copy=ForgeLedger(piece.copy(shift=CraftShift(3,1)),paid).invokeRole()
        assertEquals(1,copy.account.collection.size)
        assertEquals(piece.value,copy.game.value)
        assertEquals(piece.blanks,copy.game.blanks)
        assertSame(copy,copy.invokeRole())
    }

    @Test fun secondOrderStillHonorsCapsAndCannotBeTakenTwice(){
        val start=piece.copy(shift=CraftShift(2,2),oath=ForgeOath(OathRule.TWIN.flag))
        assertTrue(start.commissionReady)
        val once=start.offer()
        val wallet=ForgeAccount(career=CareerBook(0xFFFFFF,0))
        val next=ForgeLedger(once,wallet).invokeRole().game
        assertTrue(next.commissionPaid && !next.orderClosed)
        assertNotEquals(start.commission.title,next.commission.title)
        val work=next.grab(next.commission.ore.ordinal).place().copy(grade=4,bladePrecisionHits=5,value=999.toBigInteger())
        assertTrue(work.commissionReady)
        assertEquals(work.quota.percent(60),work.totalOfferValue)
        val done=work.offer()
        assertEquals(2,done.commissionsCompleted)
        assertTrue(done.orderClosed && !done.canInvoke)
        val dawn=ForgeLedger(done.copy(phase=Phase.DUSK),wallet).bell()
        assertEquals(CraftShift(0,3),dawn.game.shift)
    }
}
