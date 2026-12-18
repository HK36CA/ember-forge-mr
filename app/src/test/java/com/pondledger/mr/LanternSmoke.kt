package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class LanternSmoke {
    private val start=ForgeLedger(ForgeGame.start(7,44).takeRelic(0),ForgeAccount())
    private fun ForgeLedger.move(next:ForgeGame,event:Delivery?=null)=copy(game=next).nextLight(game,event)

    @Test fun gesturesAdvanceOnceAndUnclaimedProgressEndsAtDawn(){
        val w=start.hang(3)
        assertSame(start,start.hang(1))
        val pickup=w.move(w.game.grab(0))
        val lit=pickup.move(pickup.game.place())
        assertEquals(1,lit.game.wish.light)
        assertSame(lit,lit.hang(0))
        var last=lit.copy(game=lit.game.copy(frenzyMs=1200))
        for(i in 2..5){
            last=last.move(last.game.strike(true))
            assertEquals(i,last.game.wish.light)
            if(i==4){
                val cash=last.bankLights()
                assertEquals(2,cash.account.lanterns.petals)
                assertSame(cash,cash.bankLights())
                assertTrue(cash.game.wish.settled)
            }
        }
        assertTrue(last.game.wish.settled)
        assertEquals(4,last.account.lanterns.petals)
        assertTrue(last.account.lanterns.open(4))
        assertEquals(2,last.account.guild.stamps)
        assertSame(last,last.bankLights())
        assertEquals(LanternRun(),last.game.copy(phase=Phase.DUSK).ringBell().wish)
    }

    @Test fun fifthLampOnLastPiecePaysExactlyOnce(){
        val book=LanternBook(2,1 shl 6).study(LanternArt.SHARE)
        val g=start.game.grab(0).place().copy(blanks=1,wish=LanternRun(6,4,false,book.ranks))
        val a=ForgeLedger(g,start.account.copy(lanterns=book))
        val accepted=a.move(g.offer(),Delivery.TRIBUTE)
        assertEquals(Phase.DUSK,accepted.game.phase)
        assertEquals(1,accepted.account.spirits.fruit-a.account.spirits.fruit)
        assertEquals(0,accepted.account.guild.stamps)
        assertEquals(4,accepted.account.lanterns.petals)
        assertSame(accepted,accepted.bankLights())
        assertEquals(4,a.move(g.offer(),Delivery.SELL).game.wish.light)
        assertEquals(listOf(1,1,1,1,1,1,1,2,3,1,2,2),LanternRoute.all.map{it.blanks})
    }
}
