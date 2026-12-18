package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SpireSmoke{
    @Test fun allFloorsAreReachableByDirectPrecisionAndTheSameFloorCannotPayTwice(){
        val start=ForgeGame.start(7,43L).takeRelic(0).grab(1).place().copy(frenzyMs=9000)
        var a=ForgeAccount()
        for(c in SkyCity.entries){
            a=a.withTower(a.archive.spire.enter(c.ordinal))
            repeat(10){step->
                var b=a.archive.spire
                if(b.run!!.choose)b=b.take(b.run!!.options.first())
                b=b.route(true)
                val r=b.run!!
                assertEquals(step,r.step)
                assertEquals(2,r.gold.countOneBits())
                a=a.withTower(b)
                var g=start.atGate(b)
                for(i in 0 until r.limit){
                    assertTrue(g.spotLane in 0..4)
                    assertTrue(b.live(g))
                    val next=ForgeLedger(g.strike(true),a).spireHit(g,true)
                    if(i==r.limit-1){
                        val stale=ForgeLedger(g.strike(true),next.account).spireHit(g,true)
                        assertSame(next.account,stale.account)
                    }
                    a=next.account
                    g=next.game
                }
                assertNull(g.climb)
                assertEquals(3,a.archive.spire.medals[r.floor])
            }
            assertTrue(a.archive.unlocked(StarGlaze.GATE.ordinal+c.ordinal))
        }
        assertEquals(300,a.archive.spire.stars)
        assertEquals(100,a.archive.spire.gales)
        assertEquals(10,a.archive.spire.best)
        val b=SpireBook().enter(0).route(true)
        val g=start.atGate(b)
        assertFalse(b.pause().live(g))
        val miss=ForgeLedger(g.copy(phase=Phase.MATERIAL,totalStrikes=1),ForgeAccount().withTower(b)).spireHit(g,false)
        assertEquals(1,miss.account.archive.spire.run!!.lamps)
        assertEquals(0,miss.account.archive.spire.stars)
    }
}
