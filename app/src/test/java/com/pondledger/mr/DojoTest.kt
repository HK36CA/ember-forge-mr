package com.pondledger.mr

import com.pondledger.mr.content.guideById
import org.junit.Assert.*
import org.junit.Test

class DojoTest {
    @Test fun delayedDisplayUsesFaceContactTimeOnBothInputPaths(){
        val bench=BenchPlacement(Point(.15f,.75f,-.64f),.31f)
        for(id in 0..3){
            val state=ForgeSceneState(active=true,precisionOn=true,dojoId=7,bladeLook=BladeLook(650L,form=0),bladeStrikes=6)
            val spot=requireNotNull(BladeSpot.from(state))
            val picker=ForgePicking()
            val motion=ControllerMotion()
            val marks=mutableListOf<DojoMark>()
            val tips=mutableListOf<DojoMark>()
            fun sample(t:Long,h:Float,z:Float=0f):HammerPose{
                val p=HammerPose.atFace(spot.center+Point(0f,h,z),HammerRotation.pitch(-90f))
                val pose=HammerPose(bench.world(p.position),HammerRotation.yaw(bench.yaw)*p.rotation)
                motion.capture(t,pose)
                return pose
            }
            fun draw(t:Long,h:Float,display:Long=t,z:Float=0f){
                val p=sample(t,h,z)
                picker.acceptFrame(bench,state.copy(strikeSerial=marks.size),display,null,
                    listOf(Pointer(null,p.position,0f,id,hammer=p,hammerSampleAt=t,path=motion.drain())),
                    .82f,.4f,{},{marks+=it.drill!!},{},spot,onAdvice={tips+=it})
            }
            draw(100,.12f)
            sample(112,.057f)
            sample(123,-.010f)
            draw(139,.025f,167)
            sample(180,.067f)
            draw(193,-.010f,200)
            assertEquals(2,marks.size)
            assertTrue(marks.all{it.center && it.source==id && !it.eye})
            assertTrue(marks[1].at-marks[0].at in 66L..74L)
            assertTrue(tips.isEmpty())
            draw(235,.10f,z=.14f)
            draw(260,-.012f,z=.14f)
            draw(275,.048f,z=.14f)
            assertEquals(2,marks.size)
            assertEquals(DojoFault.EDGE,tips.single().fault)
        }
    }

    @Test fun eyeOnlyDoesNotMoveTheDialAndRecordsStayIndependent(){
        for(c in DojoCourse.entries){
            var r=DojoRun(c,DojoSetup())
            repeat(if(c.count==0)20 else c.count){i->
                assertTrue(r.spot in 0..4)
                val at=if(r.paired)400L+(i/2)*1800L+(i%2)*300L else 400L+i*600L
                r=r.record(DojoMark(at,i%4,center=true,eye=true))
            }
            assertEquals(3,r.sources)
            assertEquals(100,r.pct)
            assertEquals(if(r.paired)300 else 600,r.interval)
            if(r.paired)assertEquals(6,r.together)
            assertTrue(r.tail.size<=12)
            if(c.count>0){
                assertEquals(3,r.stars)
                assertEquals(100,r.mark)
                assertEquals(r,r.record(DojoMark(23000,1,center=true)))
            }else assertFalse(r.ended)
        }
        val a=DojoRun(DojoCourse.CENTER,DojoSetup()).record(DojoMark(300,1,x=.040f,eye=true))
        assertEquals(0,a.centers)
        assertEquals(1,a.watched)
        assertEquals(40,a.average)
        assertEquals(1,a.record(DojoMark(320,1,center=true)).hits)
        assertNotEquals(a.recordKey,a.copy(sources=2).recordKey)
        assertEquals(0,DojoSetup().shapeShift(-1).shapeShift(1).form)
        assertEquals(0,DojoSetup().toolShift(-10).toolShift(10).hammer)
        assertTrue(listOf("dojo","dojo_map","dojo_miss","dojo_kit","dojo_meter","dojo_pair","dojo_duet","dojo_medals").all{it in guideById})
    }

    @Test fun duetRequiresBothSidesAndTheirOwnEnds(){
        val start=DojoRun(DojoCourse.DUET,DojoSetup())
        assertTrue(start.leftNext)
        for(source in 0..5){
            var oneHand=start
            repeat(24){i->oneHand=oneHand.record(DojoMark(500L+i*500L,source,center=true))}
            assertFalse(oneHand.ended)
            assertEquals(if(source%2==0)1 else 0,oneHand.hits)
            assertEquals(DojoFault.SIDE,oneHand.advice)
            assertEquals(0,oneHand.chain)
        }
        val left=start.record(DojoMark(100,0,center=true))
        assertEquals(4,left.spot)
        val wrong=left.record(DojoMark(200,2,center=true,eye=true))
        assertEquals(DojoFault.SIDE,wrong.advice)
        assertEquals(left.copy(advice=DojoFault.SIDE,chain=0),wrong)
        assertEquals(wrong,left.record(DojoMark(200,2,fault=DojoFault.SIDE)))
        for(miss in listOf(DojoMark(300,3,x=-.25f),DojoMark(300,1,x=.033f,z=.033f),
            DojoMark(300,3,fault=DojoFault.TARGET))){
            assertEquals(left.copy(advice=DojoFault.TARGET,chain=0),left.record(miss))
        }
        assertEquals(left,left.record(DojoMark(100,1,center=true)))
        assertEquals(left,left.record(DojoMark(300,6,center=true)))
        assertEquals(left,left.record(DojoMark(300,-1,center=true)))
        assertEquals(wrong,left.record(DojoMark(300,4,center=true)))
        assertEquals(left,left.record(DojoMark(300,1,x=Float.NaN)))
        assertEquals(DojoFault.DOUBLE,left.record(DojoMark(140,1,center=true)).advice)
        val retried=wrong.record(DojoMark(350,3,center=true))
        assertNull(retried.advice)
        assertTrue(retried.leftNext)
        assertEquals(1,retried.chain)
        assertEquals(1,retried.bestChain)
        assertEquals(90,retried.mark)
        assertEquals(3,retried.sources)
        assertEquals(0,retried.watched)
    }

    @Test fun duetHasNoTempoBonusAndKeepsItsOddNoteOnPause(){
        for(left in listOf(0,2,4))for(right in listOf(1,3,5)){
            var r=DojoRun(DojoCourse.DUET,DojoSetup(tempo=150))
            repeat(12){i->
                assertFalse(r.ended)
                assertEquals(i%2==0,r.leftNext)
                assertEquals(if(i%2==0)0 else 4,r.spot)
                val source=if(i%2==0)left else right
                r=r.record(DojoMark(200L+(i/2)*91000L+(i%2)*100L,source,center=true))
                if(i==4)r=r.breakTiming()
            }
            assertTrue(r.ended)
            assertFalse(r.leftNext)
            assertEquals(6,r.leftHits)
            assertEquals(6,r.rightHits)
            assertEquals(6,r.leftCenters)
            assertEquals(6,r.rightCenters)
            assertEquals(12,r.bestChain)
            assertEquals(100,r.mark)
            assertTrue(r.splits.isEmpty())
            val group=when{
                left==0 && right==1->1
                left==2 && right==3->2
                left==4 && right==5->4
                left==4 || right==5->5
                else->3
            }
            assertEquals("dojo_duet_0_$group",r.recordKey)
            assertEquals(r.recordKey,r.copy(setup=DojoSetup(tempo=80)).recordKey)
            assertEquals(r,r.record(DojoMark(700000L,left,center=true)))
        }
    }

    @Test fun onlyAcceptedTrackerHitsChangeTheScoreGroup(){
        val start=DojoRun(DojoCourse.PAIR,DojoSetup(tempo=120))
        val first=start.record(DojoMark(100,4,center=true))
        assertEquals("左追踪器",first.last?.label)
        assertEquals("dojo_pair_120_4",first.recordKey)
        assertEquals(start,first.breakTiming())
        val pair=first.record(DojoMark(350,5,center=true))
        assertEquals("右追踪器",pair.last?.label)
        assertEquals(pair.recordKey,pair.record(DojoMark(500,0,fault=DojoFault.AIR)).recordKey)
        val switch=pair.record(DojoMark(600,3,center=true))
        assertEquals(pair.recordKey,switch.breakTiming().recordKey)
        val mixed=switch.record(DojoMark(850,0,center=true))
        assertEquals("dojo_pair_120_5",mixed.recordKey)
        assertEquals("追踪器混用",mixed.controls)
        assertEquals(mixed.recordKey,mixed.record(DojoMark(1200,2,center=true)).recordKey)
    }

    @Test fun duetScoresPrecisionAndOnlyTheLongestChain(){
        var r=DojoRun(DojoCourse.DUET,DojoSetup())
        repeat(12){i->
            val distance=when(i%3){0->.009f;1->.018f;else->.045f}
            r=r.record(DojoMark(300L+i*500L,i%2,x=distance,center=distance<=BladeSpot.RADIUS))
        }
        assertTrue(r.ended)
        assertEquals(4,r.leftCenters)
        assertEquals(4,r.rightCenters)
        assertEquals(2,r.bestChain)
        assertEquals(4*(80+68+40)+20*2,r.points)
        assertEquals(66,r.mark)
        assertEquals(1,r.stars)
    }
}
