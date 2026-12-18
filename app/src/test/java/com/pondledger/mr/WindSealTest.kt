package com.pondledger.mr

import com.pondledger.mr.content.guideById
import org.junit.Assert.*
import org.junit.Test

class WindSealTest {
    @Test fun finishThreeRegionsOnOneBladeAndDeliverOnce(){
        val initial=FirstKiln.start(SmithCourse.HEAT).game.copy(frenzyMs=4000,charge=0)
        val archive=ForgeAccount().archive
        for(form in WindSeal.forms){
            val blank=initial.copy(look=BladeLook(660L,form=form))
            assertSame(GallerySword.workpiece(BladeStage.BLANK,0),GallerySword.workpiece(blank.bladeStage,form))
            assertTrue(GallerySword.shapes[form].fittings(form,form%4).surfaces.isNotEmpty())
            val first=blank.copy(spotLane=1).strike(true)
            val middle=first.copy(spotLane=2).strike(true,true)
            assertEquals(3,middle.windMask)
            val guided=middle.copy(verse=HammerVerse(HammerArt.LINE.ordinal,2)).recite()
            assertEquals(3,guided.spotLane)
            val final=guided.strike(true)
            assertTrue(final.ward && final.windMask==WindSeal.ALL)
            val wallet=ForgeAccount(archive=archive)
            assertSame(wallet,wallet.windDelivery(final,final,Delivery.TRIBUTE))
            assertEquals(1,wallet.windDelivery(final,final.offer(),Delivery.TRIBUTE).archive.windWorks)
        }
        val flower=HammerVerse(HammerArt.FLOWER.ordinal,1,1,1)
        val lot=Lot(listOf(1,2,3,4,5))
        assertSame(lot,flower.modify(lot,false,true))
        assertEquals(listOf(0,2,4,4,5),flower.modify(lot,true).weights)
        assertEquals(listOf(0,2,3,4,6),flower.modify(lot,true,true).weights)
        assertTrue(listOf("kite","wind","kiteTools","kiteArt").all{it in guideById})
    }
}
