package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TideMusicSmoke {
    private val g=ForgeGame.start(7,42L).takeRelic(0).grab(1).place().copy(strikes=6,value=500.toBigInteger())

    @Test fun threePhrasesPayOnceAndNewVolumeStaysSeparate(){
        var a=ForgeAccount(archive=StarArchive(patterns= -1,festival=65535,glaze=23))
        assertTrue(a.archive.unlocked(StarGlaze.NEBULA.ordinal))
        for(song in TideSong.entries){
            val initial=g.copy(look=BladeLook(66L,form=0,print=song.ordinal%4))
            val started=initial.startTide(song,a.archive.tide)
            var result=ForgeLedger(started,a)
            for(line in song.lines){
                for(n in song.rule.reply(line))result=result.playTide(n-'1')
            }
            assertEquals(3,result.game.tune?.rating)
            assertEquals(530.toBigInteger(),result.game.value)
            assertEquals(g.rng,result.game.rng)
            assertSame(result,result.playTide(0))
            val prize=result.shapeTide(true,song.ordinal%4>0)
            assertTrue(prize.account.archive.known(48+song.ordinal))
            assertSame(prize,prize.shapeTide(true))
            assertNull(prize.game.offer().tune)
            assertEquals(song.form,prize.game.look.appearance.shape)
            val mesh=GallerySword.workpiece(BladeStage.FINISHED,song.form)
            val details=mesh.fittings(song.form,song.ordinal%4)
            assertTrue(details.surfaces.values.all{surface->surface.points.all{it.valid() && kotlin.math.abs(it.z)<.11f}})
            a=prize.account
        }
        assertEquals(64,a.archive.discoveries)
        assertEquals(48,a.archive.tide.shells)
        val book=TideArt.entries.fold(a.archive.tide){b,art->b.learn(art).learn(art).learn(art)}
        assertEquals(0,book.shells)
        assertEquals(24,book.ranks.sum())
    }

    @Test fun wrongNotesAndRepeatedHintsNeverAdvanceTheAnswer(){
        assertEquals("2345",TideRule.BOTH.reply("1234"))
        val t=TideRun(TideSong.SPRAY).hint()
        assertSame(t,t.hint())
        val wrong=t.hit(4)
        assertEquals(0,wrong.index)
        assertEquals(1,wrong.mistakes)
        assertFalse(wrong.hit(0).assisted)
        val desk=TideDesk({null},{TideBook()},null,{fail()},{fail()})
        desk.enter(false)
        desk.begin(TideSong.DAWN)
        desk.hit(2)
        assertEquals(TideRun(TideSong.DAWN),desk.run)
        desk.stop()
        assertNull(desk.run)
    }
}
