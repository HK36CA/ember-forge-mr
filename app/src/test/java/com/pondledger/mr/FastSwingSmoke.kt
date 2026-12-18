package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class FastSwingSmoke {
    @Test fun fourSamplesCanRecoverATapWithoutCountingAnAirSwing(){
        val spot=BladeSpot.onBlade(ForgeSceneState(),.5f,0f)
        fun taps(bottom:Float):Int{
            val stroke=ForgeStroke()
            var hits=0
            listOf(.075f,bottom,bottom,.075f,.11f).forEachIndexed{i,h->
                val pose=HammerPose.atFace(spot.center+Point(0f,h,0f),HammerRotation.pitch(-90f))
                if(stroke.update(pose,100L+i*14L,spot)!=null){
                    assertTrue(stroke.contactAt in 114L..128L)
                    hits++
                }
            }
            return hits
        }
        assertEquals(1,taps(.007f))
        assertEquals(0,taps(.023f))
    }

    @Test fun shortDownstrokeAndBetweenFrameReboundKeepOneRealContact() {
        val bench=BenchPlacement(Point(.10f,.80f,-.6f),.29f)
        val state=ForgeSceneState(active=true,precisionOn=true,spotT=.41f,bladeLook=BladeLook(8L,form=38),bladeStrikes=5)
        val spot=requireNotNull(BladeSpot.from(state))
        val motion=ControllerMotion()
        val picker=ForgePicking()
        val hits=mutableListOf<ForgePress>()
        fun pose(h:Float):HammerPose {
            val p=HammerPose.atFace(spot.center+Point(0f,h,0f),HammerRotation.pitch(-90f))
            return HammerPose(bench.world(p.position),HammerRotation.yaw(bench.yaw)*p.rotation)
        }
        fun draw(t:Long,h:Float){
            val p=pose(h)
            motion.capture(t,p)
            picker.acceptFrame(bench,state.copy(strikeSerial=hits.size),t,null,
                listOf(Pointer(null,p.position,0f,1,hammer=p,hammerSampleAt=t,path=motion.drain())),
                .82f,.4f,{},{hits.add(it)},{},spot)
        }
        draw(100,.12f);draw(111,.052f);draw(122,-.011f)
        assertEquals(1,hits.size)
        draw(133,.004f);draw(155,-.003f);draw(177,.043f)
        motion.capture(188,pose(.051f))
        motion.capture(196,pose(-.009f))
        draw(207,.028f)
        assertEquals(2,hits.size)
        assertTrue(hits.all{it.source==1 && it.precise})
        draw(236,.004f);draw(275,-.004f)
        assertEquals("resting and wobble",2,hits.size)
        draw(300,.062f);motion.capture(306,null);draw(311,-.010f)
        assertEquals("lost tracking",2,hits.size)
        draw(400,.15f);draw(408,-.015f)
        assertEquals("tracking jump",2,hits.size)
    }
}
