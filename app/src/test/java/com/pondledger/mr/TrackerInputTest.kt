package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TrackerInputTest {
    private val bench=BenchPlacement(Point(.14f,.78f,-.5f),.31f)
    private val base=ForgeSceneState(active=true,hasWorkpiece=true,precisionOn=true,spotT=.5f,
        bladeLook=BladeLook(650L,form=0),bladeStrikes=6)
    private val center=requireNotNull(BladeSpot.from(base)).center
    private fun pose(h:Float,point:Point=center)=HammerPose.atFace(bench.world(point+Point(0f,h,0f)),
        HammerRotation.yaw(bench.yaw)*HammerRotation.pitch(-90f))
    private fun tool(id:Int,t:Long,h:Float?,vararg samples:HammerSample)=
        TrackerTool(id,h?.let{pose(it)},t,HammerPath(1L,samples.toList()))
    private fun pointer(id:Int,t:Long,h:Float)=Pointer(null,pose(h).position,0f,id,hammer=pose(h),hammerSampleAt=t)

    @Test fun primaryTrackerReplaysRealSamplesAndOwnsTheToolEvenWhileHidden(){
        val pick=ForgePicking()
        val events=mutableListOf<ForgePress>()
        val state=base.copy(assistedSwing=true,dojoId=2)
        fun draw(t:Long,primary:TrackerTool,other:Float,revision:Int=0){
            val input=HammerInputFrame(listOf(tool(4,t,other),primary),1,revision)
            pick.acceptFrame(bench,state.copy(strikeSerial=events.size,panelStrikeSerial=if(t==100L)0 else 1),
                t,null,listOf(pointer(1,t,other)),.82f,.4f,{},{events+=it},{},hammerInput=input)
            assertNull(pick.echoPose)
        }
        draw(100,tool(5,100,.09f),.09f)
        draw(130,tool(5,130,null),-.011f)
        assertNull(pick.hammerPose)
        draw(150,tool(5,150,-.011f),.09f)
        draw(185,tool(5,185,.09f),-.011f)
        draw(212,tool(5,212,-.011f),.09f,1) // Calibration changed during the downstroke.
        draw(247,tool(5,247,.09f),-.011f,1)
        assertTrue(events.isEmpty())
        draw(297,tool(5,297,.06f,HammerSample(273,pose(-.011f))),.09f,1)
        assertEquals(5,events.single().source)
        assertTrue(events.single().drill!!.center)
        assertTrue(pick.lastImpact in 248L..273L)
        draw(394,tool(5,297,.06f),-.011f,1)
        assertNull(pick.hammerPose)
        assertEquals(1,events.size)
    }

    @Test fun independentLeftToolAndEachRightSourceCanAlternateWithoutSameSideFallback(){
        for(rightId in listOf(1,3,5)){
            val pick=ForgePicking()
            val events=mutableListOf<ForgePress>()
            fun draw(t:Long,left:Float?,right:Float,shadow:Float){
                val tools=mutableListOf(tool(4,t,left))
                val hands=mutableListOf(pointer(0,t,shadow),pointer(2,t,shadow))
                if(rightId==5)tools+=tool(5,t,right) else hands+=pointer(rightId,t,right)
                pick.acceptFrame(bench,base.copy(twinHammers=true,strikeSerial=events.size),t,null,
                    hands,.82f,.4f,{},{events+=it},{},hammerInput=HammerInputFrame(tools,0))
                assertEquals(left!=null,pick.partnerPose!=null)
                assertNotNull(pick.hammerPose)
            }
            draw(100,.09f,.09f,.09f)
            draw(130,.09f,.09f,-.011f) // Controller and palm on the reserved side cannot score.
            draw(160,-.011f,.09f,.09f)
            draw(204,null,.09f,.09f)
            draw(241,null,-.011f,-.011f)
            draw(281,-.011f,.09f,.09f)
            assertEquals(listOf(4,rightId),events.map{it.source})
        }
    }

    @Test fun sparkLaneUsesOnlyTheBoundPrimaryAndReleasesOnLoss(){
        val pick=ForgePicking()
        fun draw(t:Long,p:HammerPose?){
            val input=HammerInputFrame(listOf(TrackerTool(4,p,t,HammerPath(1,emptyList()))),0)
            pick.acceptFrame(bench,base.copy(catching=true),t,null,listOf(pointer(1,t,.08f)),
                .82f,.4f,{},{fail()},{},hammerInput=input)
        }
        draw(100,pose(0f,CatchLine.sockets[2]))
        assertEquals(4,pick.catchOwner)
        assertEquals(2,pick.catchLane)
        draw(130,null)
        assertNull(pick.hammerPose)
        assertEquals(-1,pick.catchOwner)
        assertEquals(-1,pick.catchLane)
    }
}
