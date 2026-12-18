package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class FrameHitchTest {
    @Test fun rejudgeSecondContactOnNextMarkOrDiscardOnTrackingLoss(){
        val bench=BenchPlacement(Point(.14f,.8f,-.5f),.31f)
        val state=ForgeSceneState(active=true,precisionOn=true,spotT=.50f,bladeLook=BladeLook(670L,form=0),bladeStrikes=6)
        val here=requireNotNull(BladeSpot.from(state))
        for(id in 0..3)for(interruption in 0..3){
            val motion=ControllerMotion()
            val picker=ForgePicking()
            val hits=mutableListOf<ForgePress>()
            fun sample(t:Long,h:Float):HammerPose{
                val local=HammerPose.atFace(here.center+Point(0f,h,0f),HammerRotation.pitch(-90f))
                val pose=HammerPose(bench.world(local.position),HammerRotation.yaw(bench.yaw)*local.rotation)
                motion.capture(t,pose)
                return pose
            }
            fun draw(t:Long,h:Float,frame:ForgeSceneState){
                val p=sample(t,h)
                picker.acceptFrame(bench,frame,t,null,
                    listOf(Pointer(null,p.position,0f,id,hammer=p,hammerSampleAt=t,path=motion.drain())),
                    .82f,.4f,{},{hits+=it},{})
            }
            draw(156,.105f,state)
            sample(180,.085f);sample(200,-.009f);sample(216,.035f)
            sample(230,.061f);sample(251,.081f);sample(270,-.01f)
            draw(283,.022f,state)
            assertEquals(1,hits.size)
            assertTrue(hits.single().precise)
            draw(292,.054f,state) // Compose has not advanced the blade yet.
            assertEquals(1,hits.size)
            when(interruption){
                1 -> motion.capture(294,null)
                2 -> picker.reset()
            }
            val next=state.copy(strikeSerial=1,spotT=.75f,bladeLook=if(interruption==3)BladeLook(680L,form=1) else state.bladeLook)
            draw(302,.084f,next)
            draw(310,.094f,next.copy(strikeSerial=hits.size))
            if(interruption==0){
                assertEquals(2,hits.size)
                assertFalse(hits.last().precise)
                assertTrue(picker.lastImpact in 255L..270L)
            }else assertEquals(1,hits.size)
        }
    }

    @Test fun pauseCancelsOnlyTheIncompletePair(){
        val start=DojoRun(DojoCourse.PAIR,DojoSetup(tempo=120))
        val one=start.record(DojoMark(100,1,center=true))
        assertTrue(one.answering)
        assertEquals(start,one.breakTiming())
        val done=one.record(DojoMark(350,1,center=true))
        val restart=done.record(DojoMark(3500,2,x=.03f)).breakTiming()
        assertEquals(1,restart.sources)
        assertEquals(2,restart.hits)
        val next=restart.record(DojoMark(18000,1,center=true)).record(DojoMark(18250,1,center=true))
        assertEquals(listOf(250,250),next.splits)
        assertEquals(100,next.mark)
        assertEquals(2,next.together)
        assertNotEquals(start.recordKey,start.copy(setup=DojoSetup(tempo=80)).recordKey)
    }
}
