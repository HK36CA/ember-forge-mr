package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class MuseumSmoke{
    @Test fun oneTimeGuardianCraftDoesNotOverwriteAnyOtherFormChoice(){
        val archive=StarArchive(focus=1,patterns=1 shl 4,relay=RelayBook(trials=0xffffff))
        val g=ForgeGame.start(3,765L).takeRelic(0).copy(relay=RelayRun(gift=3))
        val request=g.planRegalia(archive,3,true)
        assertEquals(3,request.relay.imprint)
        assertTrue(request.relay.matching)
        assertNull(request.regalia(archive.copy(cases=Museum(draft=2))))
        assertNull(request.copy(seasonOrder=1).regalia(archive))
        val look=request.regalia(archive)!!
        val placed=request.grab(1).place().copy(look=look)
        val game=ForgeLedger(placed,ForgeAccount(archive=archive)).beginRelay().game
        assertEquals(27,game.look.form)
        assertEquals(StarGlaze.PANTHER.ordinal,game.look.glaze)
        assertEquals(placed.bonus+2,game.bonus)
        assertEquals(-2,game.relay.imprint)
        assertEquals(1,archive.decorate(BladeLook(876)).form)
        assertTrue(archive.learned(look).known(111))
        assertFalse(archive.learned(look).known(95))
    }
    @Test fun astronomySetsUseThreeDistinctWorksAndReserveExactlyOneOrdinaryPiece(){
        var archive=StarArchive(cases=Museum(index=5))
        val works=List(16){i->
            val look=BladeLook(117L+i,form=20+i/4,print=i%4,inset=441)
            archive=archive.learned(look)
            CollectedSword("piece$i","展品",3,(15-i).toBigInteger(),2,look)
        }
        assertEquals(16,archive.volume(5))
        assertEquals(0,archive.volume(4))
        for(shape in 20 until BladeLook.FORM_COUNT)for(stage in BladeStage.entries){
            val body=GallerySword.workpiece(stage,shape)
            val skin=body.fittings(shape,3,stage)
            assertTrue(skin.surfaces.values.all{it.points.all(Point::valid)})
            assertTrue((0..4).all{body.topPoint(-.179f+.063f*it).valid()})
        }
        val best=Cabinet.MOON.best(works)
        assertEquals(3,Cabinet.MOON.rating(best))
        val a=ForgeAccount(collection=works,archive=archive)
        val paid=a.curate(archive.cases.fill(best.map{it.id})).certify()
        assertEquals(750.toBigInteger(),paid.coins)
        assertSame(paid,paid.certify())
        assertTrue(paid.archive.unlocked(StarGlaze.MILKYWAY.ordinal))
        val r=paid.reserveForm(23)
        assertEquals(4,r.guild.stamps)
        assertEquals(paid,r.reserveForm(-1))
        val g=ForgeGame.start(3,162L).takeRelic(0).grab(0).place()
        val season=ForgeLedger(g.copy(seasonOrder=1),r)
        assertSame(season,season.useDraft())
        val plain=ForgeLedger(g,r).useDraft()
        assertEquals(23,plain.game.look.form)
        assertEquals(-1,plain.account.archive.cases.draft)
        assertSame(plain,plain.useDraft())
    }
}
