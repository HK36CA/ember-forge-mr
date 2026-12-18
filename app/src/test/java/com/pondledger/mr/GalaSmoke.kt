package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class GalaSmoke {
    @Test fun aFullSeasonIncludesEighteenDifferentChoicesAndAllSixTrials(){
        var ledger=ForgeLedger(ForgeGame.start(18,951).takeRelic(0),ForgeAccount())
        for(b in Brief.entries){
            val before=ledger.game
            assertEquals(b,before.brief)
            assertTrue(before.pickingCard)
            assertSame(before,before.grab(0))
            val pool=before.gala.deal()
            assertEquals(3,pool.distinct().size)
            assertTrue(before.swapCards().gala.deal().none{it in pool})
            ledger=ledger.pickCard(pool.first())
            var g=ledger.game
            while(g.phase==Phase.MATERIAL && g.blanks>0){
                val method=when(b){
                    Brief.CALM->ForgeMethod.STEADY
                    Brief.RED,Brief.DAWN->ForgeMethod.BRIGHT
                    else->ForgeMethod.CLASSIC
                }
                val ore=when(b){
                    Brief.SILVER,Brief.CROWN->1
                    Brief.GLOW->2
                    else->0
                }
                val cold=g.methodForNextBlade(method).grab(ore).place()
                assertSame(cold,cold.offer())
                val ready=cold.copy(strikes=8,bladePrecisionHits=8,chain=8,grade=12,frenzyCount=1,charge=10)
                val piece=ready.quench(if(b==Brief.SEA)Temper.TIDE else Temper.SUN)
                assertTrue(b.accepts(piece))
                assertTrue(piece.judgement.score<=g.galaCap)
                g=piece.offer()
            }
            assertTrue(g.qualified)
            val paid=ForgeLedger(g,ledger.account).bell()
            assertSame(paid,paid.bell())
            ledger=paid
        }
        val book=ledger.account.archive.gala
        assertEquals(Phase.WON,ledger.game.phase)
        assertEquals(18,ledger.game.gala.deck.distinct().size)
        assertEquals(54,book.total)
        assertTrue(Judge.entries.all{ledger.account.archive.unlocked(it.glaze)})
        var study=book
        for(s in GalaStudy.entries)repeat(3){study=study.study(s)}
        assertEquals(0,study.credits)
        assertEquals(27,study.ranks.sum())
    }

    @Test fun retryPreservesCardsAndARequiredWorkCannotBeSkipped(){
        val game=ForgeGame.start(18,714).takeRelic(0)
        val l=ForgeLedger(game,ForgeAccount()).pickCard(game.gala.deal().first())
        var g=l.game.grab(0).place().copy(frenzyMs=2000)
        repeat(12){g=g.strike(true)}
        assertSame(g,g.strike(true))
        val final=g.copy(day=3,phase=Phase.DUSK,blanks=0,tribute=999.toBigInteger(),
            gala=g.gala.copy(wins=listOf(2,2),deck=listOf(0,5,10)))
        assertFalse(final.qualified)
        val retry=ForgeLedger(final,l.account).bell()
        assertEquals(l.account,retry.account)
        assertEquals(3,retry.game.blanks)
        assertEquals(1,retry.game.anger)
        assertEquals(final.gala.deck,retry.game.gala.deck)
        assertFalse(retry.game.pickingCard)
        assertEquals(Phase.LOST,ForgeLedger(final.copy(anger=2),l.account).bell().game.phase)
    }
}
