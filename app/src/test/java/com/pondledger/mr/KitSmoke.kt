package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class KitSmoke{
    @Test fun oneUseAcrossPiecesAndRetriesAndNoRerollFromPreview(){
        val g=ForgeGame.start(7,363).takeRelic(0).grab(0).place().strike(true)
        val full=ForgeAccount(achievements=ForgeAchievement.entries.toSet(),kit=TravelKit(List(8){3}))
        val start=ForgeLedger(g,full)
        val choices=g.dyes(3)
        assertEquals(4,choices.distinct().size)
        assertEquals((0..3).toSet(),choices.map{it.appearance.motif}.toSet())
        assertEquals(choices,g.dyes(3))
        assertSame(start,start.useSupply(Supply.DYE))
        val dyed=start.useSupply(Supply.DYE,2)
        assertEquals(g.look.appearance.shape,dyed.game.look.appearance.shape)
        assertEquals(g.value,dyed.game.value)
        assertEquals(g.rng,dyed.game.rng)
        assertSame(dyed,dyed.useSupply(Supply.NORTH))
        val second=dyed.game.offer().grab(0).place()
        assertTrue(second.kitSpent)
        assertFalse(second.copy(day=2).kitSpent)
        val repeat=g.copy(days=18,phase=Phase.DUSK,blanks=0,supply=dyed.game.supply)
        assertTrue(ForgeLedger(repeat,full).bell().game.kitSpent)
        var focused=start.useSupply(Supply.NORTH).game.copy(frenzyMs=2000)
        repeat(4){
            assertEquals(2,focused.spotLane)
            focused=focused.strike(true)
        }
        assertNotEquals(2,focused.spotLane)
        val initial=ForgeAccount()
        assertSame(initial,initial.improveSupply(Supply.NORTH))
        val a=initial.copy(achievements=ForgeAchievement.entries.take(2).toSet()).improveSupply(Supply.NORTH)
        assertEquals(listOf(0,Supply.NORTH.ordinal),a.kit.quick)
        assertEquals(0,a.freeKitPoints)
        assertEquals(listOf(Supply.NORTH.ordinal,0),a.kit.choose(0,Supply.NORTH).quick)
    }
}
