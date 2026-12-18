package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class ReefSmoke {
    @Test fun twelveRoutesAwardAllRanksAndKeepTheBest(){
        var book=ReefBook()
        for(i in ReefTrip.routes.indices){
            book=book.start(i)
            assertEquals(6,ReefMotion.order(i).distinct().size)
            repeat(3){
                val target=book.trip!!.target!!.ordinal
                val stamp=(0L..6000L step 100L).first{ReefMotion.swim(target,it,true,i).gold}
                assertTrue(ReefMotion.swim(target,stamp,false,i).gold)
                book=book.observe(target,true)
            }
            assertEquals(3,book.trip!!.stars)
            book=book.copy(trip=null)
        }
        assertEquals(36,book.stars)
        for(life in SeaLife.entries)repeat(3){book=book.study(life)}
        assertEquals(0,book.points)
        assertEquals(6,book.count)
        assertEquals(18,book.ranks.sum())
        val a=ForgeAccount(archive=StarArchive(reef=book.choose(SeaLife.TURTLE.ordinal)))
        val g=ForgeGame.start(7,9L).takeRelic(0).grab(0).place().copy(strikes=5,totalStrikes=5,dents=3)
        val result=ForgeLedger(g.copy(strikes=6,totalStrikes=6),a).reefGift(g,null)
        assertEquals(0,result.game.dents)
        assertSame(result,result.reefGift(result.game,null))
    }

    @Test fun realSceneCoordinatesRequireConfirmationAndReleaseForBothHandsAndControllers(){
        val frames=WorkshopFrames(BenchPlacement(Point(1.1f,.92f,-1f),1.6f),WorkshopLayout())
        val floor=frames.floor()
        val poses=List(6){ReefMotion.swim(it,1000L,true,0)}
        val origin=floor.world(Point(0f,1.57f,.7f))
        val ray=Aim(origin,(floor.world(poses[0].center)-origin).unit()!!)
        for(id in listOf(0,2)){
            var b=ReefBook()
            val desk=ReefDesk({b},{b=it},null)
            desk.start(0)
            fun frame(t:Long,n:Float,eye:Boolean){
                val pointer=Pointer(if(eye)null else ray,origin,n,id)
                desk.frame(t,poses,frames,if(eye)ray else null,t,listOf(pointer),.45f,.21f)
            }
            frame(1000,0f,true)
            frame(1230,0f,true)
            assertTrue(desk.eyes)
            assertEquals(0,b.trip!!.step)
            frame(1250,1f,true)
            assertEquals(1,b.trip!!.step)
            frame(1700,1f,false)
            assertEquals(0,b.trip!!.misses)
            frame(1800,0f,false)
            frame(1850,1f,false)
            assertEquals(1,b.trip!!.misses)
        }
    }
}
