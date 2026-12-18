package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class RelicLoomSmoke{
    @Test fun familiesAndTargetedRedrawPreserveFairChoices(){
        val schools=RelicHouse.entries
        val flat=schools.flatMap{it.pieces.toList()}
        assertEquals(Relic.entries.size,flat.size)
        assertEquals(Relic.entries.toSet(),flat.toSet())
        for(h in schools){
            val opening=ForgeGame.start(7,h.ordinal+20L)
            val next=opening.refreshShelf(h)
            assertEquals(3,next.shelf.toSet().size)
            assertTrue(next.shelf.none{it in opening.shelf})
            assertTrue(next.shelf.take(2).all{Relic.entries[it].house==h})
            assertTrue(next.shelf.any{!Relic.entries[it].needsEyes})
            assertSame(next,next.refreshShelf())
        }
    }
    @Test fun forgeFromSandThenChooseHowToPlayBeforePickingUpOre(){
        var g=ForgeGame.start(7,44).takeRelic(0).copy(relics=List(Relic.entries.size){0},loom=RelicLoom(6))
        val seed=g.rng
        g=g.synthesize(Relic.CINDER).synthesize(Relic.PLUME)
        assertTrue(g.needsChoice)
        assertSame(g,g.synthesize(Relic.RING))
        assertEquals(seed,g.rng)
        val slow=g.tune(RelicPath.SUSTAIN)
        val fast=slow.tune(RelicPath.IGNITE)
        assertEquals(700,slow.frenzyDurationMs-fast.frenzyDurationMs)
        val ready=fast.grab(0).place().copy(charge=10)
        assertSame(ready,ready.tune(RelicPath.SUSTAIN))
        val hot=ready.strike(true)
        assertTrue(hot.isFrenzy)
        assertEquals(2,hot.bonus)
        assertEquals(1,hot.tick(hot.frenzyMs).charge)
        val sunset=hot.copy(phase=Phase.DUSK,tribute=g.quota,commissionPaidDay=g.day)
        assertEquals(2,sunset.ringBell().loom.sand)
    }
}
