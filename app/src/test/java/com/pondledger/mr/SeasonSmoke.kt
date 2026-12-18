package com.pondledger.mr
import org.junit.Assert.*
import org.junit.Test

class SeasonSmoke{
    @Test fun dayAndNightStampOnceAndFitBothSeals(){
        val g=ForgeGame.start(7,212).takeRelic(0)
        var a=ForgeAccount(archive=StarArchive(patterns= -1,festival=65535,marine=65535))
        val song=TideSong.entries.first()
        val tide=g.grab(0).place().copy(strikes=6).startTide(song,TideBook())
        var music=ForgeLedger(tide,a)
        for(line in song.lines)for(n in song.rule.reply(line))music=music.playTide(n-'1')
        for(q in SeasonOrder.all){
            val before=a.archive.seasons
            assertTrue(before.open(q.id))
            val w=g.copy(seasonOrder=q.id,method=q.method).grab(q.ore.ordinal).place().seasonStart(before)
            assertEquals(q.season.form,w.look.appearance.shape)
            val entry=ForgeLedger(w,a)
            assertSame(entry,entry.signSeason())
            val ok=w.copy(strikes=6,bladePrecisionHits=5,temper=Temper.SUN,tune=music.game.tune,
                frenzyCount=1,look=w.look.copy(inset=441))
            val got=ForgeLedger(ok,a).signSeason()
            assertEquals(q.id+1,got.account.archive.seasons.count)
            assertEquals(441,got.game.look.inset)
            assertSame(got,got.signSeason())
            assertEquals(got.account,ForgeLedger(ok,got.account).signSeason().account)
            a=got.account
            if(q.chapter==0 && q.id%2==0)assertTrue(a.archive.seasons.open(q.id+2))
        }
        assertEquals(80,a.archive.discoveries)
        val book=a.archive.seasons.equip(0,SeasonSeal.SNOW).equip(1,SeasonSeal.MOON)
        assertTrue(SeasonSeal.entries.all{book.rank(it)==4})
        val hot=g.grab(0).place().seasonStart(book)
        assertEquals(2,hot.spotLane)
        assertEquals(84,hot.gazeDwellPercent)
        assertEquals(0,hot.offer().seasonInk)
        assertTrue((40..44).all(a.archive::unlocked))
        for(i in 16..19)for(stage in BladeStage.entries){
            val shape=GallerySword.workpiece(stage,i)
            val mesh=shape.fittings(i,3,stage)
            assertTrue(mesh.surfaces.values.all{it.points.all(Point::valid)})
            assertTrue((0..4).all{shape.topPoint(-.179f+.063f*it).valid()})
        }
    }
}
