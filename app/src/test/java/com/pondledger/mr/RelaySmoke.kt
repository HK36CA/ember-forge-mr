package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class RelaySmoke{
    private val start=ForgeGame.start(7,20491).takeRelic(0)
    private fun ForgeLedger.piece(t:RelayTrial):ForgeLedger{
        val seed=(0L..1000L).first{t in game.relay.drawn(it)}
        val draw=game.copy(look=game.look.copy(seed=seed)).selectRelay(t)
        assertEquals(t,draw.relay.trial)
        val active=copy(game=draw.grab(0).place()).beginRelay()
        return active.copy(game=active.game.copy(strikes=6,chain=6,bladePrecisionHits=6,grade=12,dents=0))
    }

    @Test fun carryAcrossDifferentDisposalsAndBankOnTheThird(){
        val first=ForgeLedger(start,ForgeAccount()).piece(RelayTrial.HEAT)
        val a=first.sell().finishRelay(first.game)
        assertEquals(2,a.game.relay.pending)
        val second=a.piece(RelayTrial.IRON)
        assertTrue(second.game.charge>=2)
        val open=second.game.openRelics()
        assertEquals(second.game.relay,second.copy(game=open).finishRelay(second.game).game.relay)
        val b=second.copy(game=open.takeRelic(0)).finishRelay(open)
        assertEquals(5,b.game.relay.pending)
        val third=b.piece(RelayTrial.BEAM)
        assertTrue(third.game.ward)
        val result=third.collect().finishRelay(third.game)
        assertEquals(Phase.DUSK,result.game.phase)
        assertEquals(0,result.game.relay.pending)
        assertTrue(result.account.archive.relay.badge(11))
        assertEquals(3+5+9+6+5,result.account.archive.relay.coal)
        val dawn=result.bell().finishRelay(result.game)
        val next=dawn.copy(game=dawn.game.grab(1).place()).beginRelay()
        assertEquals(2,next.game.relay.centered)
        assertNull(next.game.relay.waiting)
        assertEquals(2,next.game.spotLane)
        assertEquals(2,next.game.copy(frenzyMs=1200).strike(true).spotLane)
    }

    @Test fun redrawPreviewRecoveryAndStoppingAreSeparate(){
        val rerolled=start.shuffleRelay(RelayBook())
        assertNotEquals(start.relay.drawn(start.look.seed),rerolled.relay.drawn(start.look.seed))
        assertEquals(start.rng,rerolled.rng)
        val first=ForgeLedger(start.copy(blanks=1),ForgeAccount()).piece(RelayTrial.BEAM)
        val a=first.copy(game=first.game.offer()).finishRelay(first.game)
        val next=a.bell().finishRelay(a.game)
        assertEquals(7,next.game.relay.pending)
        val bank=next.bankRelay()
        assertSame(bank,bank.bankRelay())
        assertEquals(8,bank.account.archive.relay.coal)
        assertEquals(Guardian.STAR,bank.game.relay.waiting)
        val piece=next.piece(RelayTrial.IRON)
        val preview=piece.copy(game=piece.game.copy(tribute=piece.game.quota).prepareBell()).finishRelay(piece.game)
        assertEquals(piece.game.relay,preview.game.relay)
        assertEquals(0,preview.bell().finishRelay(preview.game).game.relay.pending)
        val refunded=piece.copy(game=piece.game.copy(totalStrikes=piece.game.totalStrikes+1,phase=Phase.MATERIAL))
            .finishRelay(piece.game)
        assertEquals(0,refunded.game.relay.pending)
        assertEquals(1,refunded.account.archive.relay.coal)
    }
}
