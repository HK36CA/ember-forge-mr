package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class FestivalTourSmoke {
    @Test fun exhibitsUseDistinctOwnedPiecesAndPayOnlyForNewStars(){
        val pieces=listOf(0,1,2).map { i->
            CollectedSword("art$i","Test",8,100.toBigInteger(),i,BladeLook(63L+i,-1,8+i),3,2)
        }
        var t=TourBook().seat(0,"art0").seat(1,"art1").seat(2,"art2")
        var a=ForgeAccount(collection=pieces,archive=StarArchive(tour=t))
        val invalid=t.copy(seats=listOf("art0","art0","art1"))
        assertEquals(0,invalid.starsOf(invalid.lineup(pieces)))
        assertEquals(0,t.starsOf(t.lineup(pieces.take(2))))
        assertFalse(t.unlocked(1))
        a=a.openExhibit()
        assertTrue(a.archive.tour.unlocked(1))
        assertEquals(200.toBigInteger(),a.coins)
        assertSame(a,a.openExhibit())
        t=a.archive.tour.seat(1,"art0")
        assertEquals(listOf("art1","art0","art2"),t.seats)
        a=a.copy(archive=a.archive.copy(tour=t)).openExhibit()
        assertEquals(300.toBigInteger(),a.coins)
        assertEquals(pieces,a.collection)
        assertEquals(3,a.archive.tour.stars)
        assertSame(a,a.openExhibit())
        val study=GalleryStudy.entries.fold(t.copy(medals=List(12){3})){b,c->
            b.study(c).study(c).study(c)
        }
        assertEquals(0,study.unspent)
        assertTrue(study.ranks.all{it==3})
        val one=StarArchive(tour=study,focus=11,print=3).learned(BladeLook(101L,form=11,print=0))
        assertTrue(one.imprint(11))
        assertEquals(3,one.decorate(BladeLook.roll(738)).appearance.motif)
        assertTrue(one.unlocked(StarGlaze.KITE.ordinal))
        assertFalse(one.unlocked(StarGlaze.ECLIPSE.ordinal))
    }

    @Test fun festivalProgressDoesNotOverwriteOldBitMasksOrRevealTheBlank(){
        var atlas=StarArchive(patterns= -1)
        for(i in 8..11)for(m in 0..3){
            val look=BladeLook(234,17+i%4,i,m)
            atlas=atlas.learned(look)
            assertTrue(atlas.known(i*4+m))
            assertEquals(32+4*(i-8)+m+1,atlas.discoveries)
            assertTrue(atlas.unlocked(StarGlaze.ECLIPSE.ordinal))
            assertSame(GallerySword.workpiece(BladeStage.BLANK,0),GallerySword.workpiece(BladeStage.BLANK,i))
            val mesh=GallerySword.workpiece(BladeStage.FINISHED,i)
            for(t in 0..4)assertTrue(mesh.topPoint(-.179f+.063f*t).valid())
            val trim=mesh.fittings(i,m)
            assertTrue(trim.surfaces.values.all{surface->surface.points.all{p->p.valid() && kotlin.math.abs(p.z)<.11f}})
        }
        assertTrue(atlas.unlocked(StarGlaze.NEBULA.ordinal))
        assertEquals(16,atlas.volume(2))
        assertEquals(-1,atlas.patterns)
    }
}
