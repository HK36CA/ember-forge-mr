package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class HammerCalibrationTest {
    private val spot=BladeSpot.onBlade(ForgeSceneState(),.5f,0f)
    private val down=HammerRotation.pitch(-90f)
    private val head=HammerCalibration(TrackerMount.HEAD,ready=true)

    private fun near(expected:Point,actual:Point){
        val d=actual-expected
        assertTrue("expected $expected, was $actual",d.dot(d)<1e-10f)
    }

    @Test fun alignmentAndOffsetFollowTheToolOnARotatedBench(){
        val bench=BenchPlacement(Point(.42f,.75f,-.24f),.77f)
        val target=Point(.07f,.21f,-.10f)
        val offset=Point(.013f,-.022f,.034f)
        val raw=HammerPose(bench.world(target),HammerRotation.yaw(-.61f)*HammerRotation.pitch(41f))
        for(mount in TrackerMount.entries){
            val profile=HammerCalibration(mount,offset=offset).aligned(raw,bench)
            assertTrue(profile.ready)
            for(angle in listOf(0f,.73f)){
                val turn=HammerRotation.yaw(angle)
                val local=profile.pose(raw.copy(rotation=turn*raw.rotation)).inBench(bench)
                near(target,local.trackedOrigin)
                near(target+turn.rotate(offset),if(mount==TrackerMount.HEAD)local.face else local.position)
                near(Point(0f,-1f,0f),local.faceNormal)
                near(turn.rotate(Point(0f,0f,-1f)),local.rotation.rotate(Point(0f,1f,0f)))
            }
        }
        assertFalse(head.aligned(raw.copy(rotation=HammerRotation(0f,0f,0f,0f)),bench).ready)
    }

    @Test fun rotationAloneCanDriveTheGripButNotAStationaryHead(){
        val a=head.pose(HammerPose(spot.center,HammerRotation.pitch(-68f)))
        val b=head.pose(HammerPose(spot.center,HammerRotation.pitch(-112f)))
        for(i in 0..8)near(spot.center,a.blend(b,i/8f).face)
        val fixture=head.copy(offset=Point(0f,0f,.08f))
        val fixed=spot.center+Point(0f,.016f,-.08f)
        fun tilted(angle:Float)=fixture.pose(HammerPose(fixed,HammerRotation.pitch(angle)))
        val stroke=ForgeStroke()
        assertNull(stroke.update(tilted(-120f),100L,spot))
        assertTrue(stroke.primed)
        assertNull(stroke.update(tilted(-60f),132L,spot))
        assertFalse(stroke.interrupted)
        stroke.reset()
        val hand=head.copy(mount=TrackerMount.HAND)
        val grip=HammerPose.atFace(spot.center-Point(0f,.008f,0f),down).position
        assertNull(stroke.update(hand.pose(HammerPose(grip,HammerRotation.pitch(-74f))),200L,spot))
        assertNotNull(stroke.update(hand.pose(HammerPose(grip,down)),211L,spot))
    }

    @Test fun rapidTurnUsesMeasuredTravelAndRejectsLostOrReboundSources(){
        fun raw(y:Float,angle:Float)=HammerPose(spot.center+Point(0f,y,0f),HammerRotation.yaw(angle)*down)
        val stroke=ForgeStroke()
        val high=raw(.058f,-.32f)
        val low=raw(-.011f,.32f)
        assertNull(stroke.update(head.pose(high),100L,spot))
        val hit=requireNotNull(stroke.update(head.pose(low),111L,spot))
        assertTrue(hit.centered && stroke.contactAt in 101L..111L)
        assertNull(stroke.update(head.pose(low),122L,spot))
        for(profile in listOf(head.copy(ready=false),head.copy(offset=Point(.002f,0f,0f)))){
            stroke.reset()
            assertNull(stroke.update(head.pose(high),200L,spot))
            assertNull(stroke.update(profile.pose(low),211L,spot))
        }
        stroke.reset()
        assertNull(stroke.update(head.pose(high),300L,spot))
        assertNull(stroke.update(head.pose(low.copy(position=low.position+Point(-.15f,0f,0f))),311L,spot))
        assertTrue(stroke.interrupted)
    }
}
