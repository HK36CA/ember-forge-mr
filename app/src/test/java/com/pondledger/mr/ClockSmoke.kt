package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class ClockSmoke{
    @Test fun wholeTripWithStopsAndNoRepeatRewards(){
        var b=ClockBook().launch(Engine.ROBIN,314159L)
        for(stop in 1..16){
            assertEquals(stop,b.trip!!.stop)
            b=b.change{it.prepare(if(stop%3==0)1 else 0)}
            while(b.trip!!.onTrack){
                val t=b.trip!!
                val step=t.copy(board=t.board.copy(scans=1)).scan().board.suggested
                assertTrue(step in t.jumps())
                b=b.change{it.move(step)}
            }
            assertTrue("stop $stop: ${b.trip}",b.trip!!.win)
            val count=b.stars
            b=b.change{it.repair()}.change{it.buy(ClockKit.SHIELD)}
            assertEquals(count,b.stars)
            if(stop==12)assertEquals(RailPhase.CROWN,b.trip!!.phase)
            b=b.change{it.depart()}
        }
        assertEquals(16,b.farthest)
        assertEquals(1,b.winners)
        val other=b.close().launch(Engine.PINE,100)
        assertEquals(9,other.trip!!.body)
        assertEquals(other.stars,b.stars)
        assertEquals(b.stars,b.learn(RailLesson.DELAY).stars)
    }
    @Test fun confirmByHandAndByController(){
        val bench=BenchPlacement()
        val train=ClockBook().launch(Engine.ROBIN,333).trip!!.prepare(0)
        val config=ForgeSceneState(active=true,rail=train,eyeEnabled=true)
        for(input in listOf(0,2))for(i in train.jumps()){
            val pick=ForgePicking()
            val hits=mutableListOf<ForgePress>()
            val origin=bench.world(ClockMesh.stops[i]+Point(0f,.50f,0f))
            val ray=Aim(origin,Point(0f,-1f,0f))
            for(t in 20L..460L step 40L){
                val p=Pointer(if(input==0)ray else null,origin,if(t<420L)0f else 1f,input)
                pick.acceptFrame(bench,config,t,if(input==0)null else ray,listOf(p),.82f,.40f,{},hits::add,{})
                if(t<420L)assertTrue(hits.isEmpty())
            }
            assertEquals(i,hits.single().lane)
        }
    }
}
