package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class HammerVerseSmoke{
    private val g=ForgeGame.start(7,11).takeRelic(0).grab(1).place()
        .copy(strikes=4,bladePrecisionHits=3,dents=2,charge=3,spotLane=4)

    @Test fun familyProgressAndCrossEquippingAreSeparateFromCurrentPiece(){
        val bench=HammerBench(training=List(33){i->if(i>=30)4 else 0})
        assertNull(bench.technique(0).art)
        val learned=bench.copy(artId=10)
        val set=learned.technique(0)
        assertEquals(HammerVerse(10,3),set)
        var start=g.copy(verse=set)
        repeat(3){
            val next=start.recite()
            assertEquals(start.advance(),next.rng)
            assertEquals(start.totalStrikes,next.totalStrikes)
            start=next
        }
        assertSame(start,start.recite())
        assertEquals(HammerVerse(),start.offer().verse)
    }

    @Test fun lampAwardsAreRetroactiveAndTheNewArtsRespectPlacementAndMisses(){
        val before=ForgeAccount(archive=StarArchive(spirits=65535,relay=RelayBook(crests=0x7ffe),
            tales=TaleBook(pages=List(16){3},ranks=List(16){3})))
        val after=before.claimJourneyTools()
        assertEquals(12,after.ownedSkins.size-before.ownedSkins.size)
        assertSame(after,after.claimJourneyTools())
        val painted=g.copy(look=BladeLook(31,12,27,3),verse=HammerVerse(HammerArt.PAINT.ordinal,3))
        assertEquals(painted.look.copy(print=0),painted.recite().look)
        val locked=painted.copy(seasonOrder=1)
        assertSame(locked,locked.recite())
        val next=g.copy(verse=HammerVerse(HammerArt.GUIDE.ordinal,2),lantern=TaleRun(1),strikes=3,
            hammerVariant=67,frenzyMs=900).recite().strike(false)
        assertEquals(1,next.lantern.lit)
        assertTrue(next.ward)
        assertEquals(3,next.verse.left)
        val pair=g.copy(lantern=TaleRun(stamp=3 or (3 shl 30)),hammerVariant=71,verse=HammerVerse(HammerArt.OMEN.ordinal,3))
        assertEquals(800,pair.mythSpan)
        assertEquals(3,pair.recite().copy(frenzyMs=1000).strike(false).verse.left)
    }

    @Test fun journeyBonusesUseTheActualStonesAndOnlyConsumeEligibleHits(){
        val old=ForgeAccount()
        val prize=old.copy(archive=old.archive.copy(rail=ClockBook(farthest=6))).claimJourneyTools()
        assertTrue("hammer-45" in prize.ownedSkins && "hammer-46" in prize.ownedSkins)
        assertFalse("hammer-47" in prize.ownedSkins)
        assertSame(prize,prize.claimJourneyTools())
        val piece=g.copy(frenzyMs=1200,chain=2,verse=HammerVerse(HammerArt.REPEAT.ordinal,1)).recite()
        val twice=piece.strike(true).strike(true)
        assertEquals(4,twice.spotLane)
        assertEquals(0,twice.verse.left)
        assertNotEquals(4,twice.strike(true).spotLane)
        assertEquals(2,piece.strike(false).verse.left)
        val spring=piece.copy(verse=HammerVerse(HammerArt.SPRING.ordinal,1)).recite()
        assertEquals(2,spring.strike(false).chain)
        val run=listOf(0,1,2,1,0).foldIndexed(JewelRun(0)){i,r,c->r.set(i,c)}
        val book=JewelBook()
        val pay=book.payoff(run)
        assertEquals(pay.gain+4,g.copy(hammerVariant=39).estimateGems(book,run).gain)
        assertEquals(pay.charge+2,g.copy(hammerVariant=40).estimateGems(book,run).charge)
        assertEquals(pay.stamp+1,g.copy(hammerVariant=41).estimateGems(book,run).stamp)
        val prism=g.copy(value=100.toBigInteger(),verse=HammerVerse(HammerArt.REFRACT.ordinal,3),look=g.look.copy(inset=run.code))
        assertEquals(127.toBigInteger(),prism.recite().value)
    }

    @Test fun fourSchoolsGrantToolsAndEachArtHasItsOwnTiming(){
        val rich=ForgeAccount(archive=StarArchive(circuit=CircuitBook(List(36){2}),
            garden=BloomGarden(orders=List(24){2}),cases=Museum(records=List(6){3}),songs=VerseBook(seen=1023)))
        val gift=rich.claimJourneyTools()
        assertTrue((48..59).all{"hammer-$it" in gift.ownedSkins})
        assertSame(gift,gift.claimJourneyTools())
        assertEquals(rich.coins,gift.coins)
        val lit=g.copy(glowSeal=CircuitArt.HEART.ordinal*4+2,verse=HammerVerse(HammerArt.LIGHT.ordinal,2)).recite()
        assertEquals(4,lit.verse.left)
        assertTrue(lit.strikeLot(false).weights[4]>g.strikeLot(false).weights[4])
        val orbit=g.copy(verse=HammerVerse(HammerArt.ORBIT.ordinal,2)).recite()
        assertEquals(g.strikeLot(false),orbit.strikeLot(false))
        assertEquals(listOf(0,0),orbit.strikeLot(true).weights.take(2))
        assertEquals(2,orbit.copy(frenzyMs=200).strike().verse.left)
        val song=g.copy(stanza=Stanza(beat=3),verse=HammerVerse(HammerArt.CADENCE.ordinal,2)).recite()
        assertEquals(g.grade+5,song.grade)
        assertEquals(2,song.stanza?.credits)
        val petals=g.copy(value=100.toBigInteger(),bonus=2,perfume=4,verse=HammerVerse(HammerArt.PETAL.ordinal,3))
        assertEquals(0,petals.recite().bonus)
        assertEquals(petals.value+petals.quota.min(petals.value).percent(28),petals.recite().value)
    }

    @Test fun fixedLaneAndProtectionExpireAndTechniqueTicketsPreserveTotals(){
        for(art in HammerArt.entries){
            val piece=g.copy(bonus=2,verse=HammerVerse(art.ordinal,2),frenzyMs=if(art==HammerArt.CHIME)900 else 0,
                chain=if(art==HammerArt.CAPACITOR)3 else 0)
            val next=piece.recite()
            assertEquals(1,next.verse.uses)
            if(art==HammerArt.CAPACITOR){
                val empty=piece.copy(chain=0)
                assertSame(empty,empty.recite())
                assertTrue(next.ward)
                assertEquals(5,next.bonus)
            }
            if(art==HammerArt.THUNDER){
                assertEquals(2,next.verse.progress(false).left)
                assertEquals(1,next.verse.progress(true).left)
                assertEquals(listOf(0,0),next.strikeLot(true).weights.slice(1..2))
            }
            val repeatable=art==HammerArt.WEAVE || art==HammerArt.PAINT
            val spent=if(repeatable)next.recite() else next
            assertEquals(if(repeatable)2 else 1,spent.verse.uses)
            assertSame(spent,spent.recite())
            val plain=next.copy(verse=HammerVerse())
            for(precise in listOf(true,false))
                assertEquals(plain.strikeLot(precise).weights.sum(),next.strikeLot(precise).weights.sum())
            if(art==HammerArt.GUARD)assertEquals(listOf(0,0),next.strikeLot(false).weights.take(2))
            if(art==HammerArt.CHIME)assertEquals(0,next.tick(2300).verse.time)
            if(art==HammerArt.CENTER){
                var frozen=next.copy(frenzyMs=1000)
                repeat(4){assertEquals(2,frozen.spotLane);frozen=frozen.strike(true)}
                assertTrue(frozen.spotLane!=2)
            }
        }
    }
}
