package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SkyRouteSmoke {
    @Test fun nineStopDeliveryCanFinishWithoutAnyTributeAndCannotPayTwice(){
        var g=ForgeGame.start(9,76).takeRelic(0)
        var account=ForgeAccount()
        for(day in 1..9){
            assertEquals(day,g.day)
            assertTrue(g.inHarbor)
            assertSame(g,g.grab(0))
            g=g.pickPort(0)
            while(g.phase==Phase.MATERIAL && !g.air.full){
                val ore=g.air.missing.indices.maxBy{g.air.missing[it]}
                val cold=g.grab(ore).place()
                assertSame(cold,cold.offer())
                g=cold.copy(frenzyMs=1000)
                repeat(6){g=g.strike(true)}
                val load=g.planCargo()
                assertTrue(load.count>0)
                val next=g.offer()
                assertEquals(g.air.total+load.count,next.air.total)
                assertEquals(0,next.tribute.signum())
                g=next
            }
            assertTrue(g.air.full)
            if(g.phase==Phase.MATERIAL){
                assertEquals(g,g.prepareBell().backFromBell())
                g=g.prepareBell()
            }
            assertEquals(Phase.DUSK,g.phase)
            val result=ForgeLedger(g,account).bell()
            assertSame(result,result.bell())
            g=result.game
            account=result.account
        }
        assertEquals(Phase.WON,g.phase)
        assertEquals(9,g.air.seals)
        assertEquals(27,account.sky.stars)
        assertEquals(1,account.sky.crowns)
        assertEquals(33,account.guild.stamps)
    }

    @Test fun damageFinalGateAndShipyardStopConditions(){
        val g=ForgeGame.start(9,18).takeRelic(0).copy(air=SkyTrip(hull=5,bolts=9))
        val fix=g.install(null)
        assertEquals(7,fix.air.hull)
        assertSame(fix,fix.install(fix.air.options().first()))
        val last=g.copy(day=9).pickPort(0).copy(phase=Phase.DUSK)
        val short=last.copy(air=last.air.copy(packed=listOf(3,3,2)))
        assertEquals(1,short.air.damage)
        assertEquals(Phase.LOST,ForgeLedger(short,ForgeAccount()).bell().game.phase)
        val empty=g.pickPort(1).copy(phase=Phase.DUSK)
        assertEquals(5,empty.air.damage)
        assertEquals(Phase.LOST,ForgeLedger(empty,ForgeAccount()).bell().game.phase)
        assertSame(g,g.install(ShipKit.entries.first{it !in g.air.options()}))
    }
}
