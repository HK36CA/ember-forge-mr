package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class VerseSmoke{
    @Test fun chainingDraftsDifferentEndingsAndPaysOnce(){
        val b=VerseBook()
        val st=Stanza(seed=531)
        assertNotEquals(st.deck(),st.reroll(1,b).deck())
        assertEquals(3,st.deck().distinct().size)
        val endings=mutableSetOf<VerseEnding>()
        for(a in VerseMove.entries)for(z in VerseMove.entries)for(c in VerseMove.entries)
            if(a!=z && z!=c && a!=c)endings.add(VerseEnding.of(listOf(a,z,c)))
        assertEquals(VerseEnding.entries.toSet(),endings)
        val switched=st.slot(0,st.moves[2])
        assertEquals(st,switched.slot(0,st.moves[0]))
        val plain=ForgeGame.start(7,252).takeRelic(0).grab(0).place().copy(frenzyMs=3100,frenzyCount=1,charge=0)
        var g=plain.copy(stanza=st.start(b))
        var w=ForgeAccount()
        fun hit(p:Boolean){
            val last=g
            val reward=ForgeLedger(g.strike(p,p),w).verseReward(last)
            g=reward.game
            w=reward.account
        }
        hit(true)
        assertEquals(plain.strike(true,true).rng,g.rng)
        hit(true)
        hit(false)
        assertEquals(3,g.stanza!!.beat)
        assertEquals(9,w.archive.songs.ink)
        assertEquals(1,w.archive.songs.tests)
        assertEquals(2,g.stanza!!.credits)
        val paid=w
        repeat(4){hit(false)}
        assertEquals(paid,w)
        assertEquals(3,g.stanza!!.credits)
        val next=g.offer()
        assertEquals(0,next.stanza!!.beat)
        assertEquals(1,next.stanza!!.passed)
        g=next.grab(0).place().copy(stanza=next.stanza!!.copy(strict=true),frenzyMs=3100,frenzyCount=1)
        hit(false)
        assertEquals(0,g.stanza!!.beat)
        repeat(3){hit(true)}
        assertEquals(13,w.archive.songs.ink)
        assertEquals(1,w.archive.songs.tests)
        assertEquals(1,w.archive.songs.strict)
        assertEquals(4,g.stanza!!.credits)
    }
}
