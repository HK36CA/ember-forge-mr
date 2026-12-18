package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TwinStrokeTest {
    private val bench=BenchPlacement(Point(.14f,.78f,-.50f),.31f)
    private val base=ForgeSceneState(active=true,precisionOn=true,spotT=0f,dojoId=7,
        bladeLook=BladeLook(650L,form=0),bladeStrikes=6)
    private val first=BladeSpot.onBlade(base,0f,0f)
    private val last=BladeSpot.onBlade(base,1f,.012f)
    private fun pointer(id:Int,spot:BladeSpot,t:Long,h:Float,vararg trace:Pair<Long,Float>,epoch:Long=0L):Pointer {
        fun world(y:Float):HammerPose {
            val p=HammerPose.atFace(spot.center+Point(0f,y,0f),HammerRotation.pitch(-90f))
            return HammerPose(bench.world(p.position),HammerRotation.yaw(bench.yaw)*p.rotation)
        }
        val pose=world(h)
        return Pointer(null,pose.position,1f,id,1f,pose,t,HammerPath(epoch,trace.map{HammerSample(it.first,world(it.second))}))
    }

    @Test fun stalledDisplayPreservesBothNotesAndRejudgesTheSecondOnTheRaisedBlade(){
        for(id in listOf(0,2)){
            val twin=TwinStroke()
            val faults=mutableListOf<DojoMark>()
            fun draw(t:Long,s:ForgeSceneState,side:Int,pointers:List<Pointer>):TwinContact? {
                val spot=if(side==0)first else last
                return twin.update(bench,s,t,pointers,spot,spot.lift,side){faults+=it}
            }
            fun raised(t:Long)=listOf(pointer(id,first,t,.09f),pointer(id+1,last,t,.09f))
            assertNull(draw(100,base,0,raised(100)))
            val a=requireNotNull(draw(246,base,0,listOf(
                pointer(id+1,last,246,.032f,125L to .08f,166L to .10f,199L to .082f,226L to -.010f),
                pointer(id,first,246,.09f,124L to .06f,144L to -.011f,180L to .04f,220L to .10f))))
            assertEquals(id,a.source)
            assertTrue(a.impact.centered && !a.buffered && a.at in 124L..144L)
            assertNull(draw(257,base,0,raised(257)))
            val next=base.copy(strikeSerial=1,spotT=1f)
            val b=requireNotNull(draw(266,next,1,raised(266)))
            assertEquals(id+1,b.source)
            assertTrue(b.impact.centered && b.buffered && b.at in 199L..226L)
            assertTrue(b.at-a.at>=ForgeCadence.MIN_STRIKE_MS)
            assertNull(draw(277,base.copy(strikeSerial=2),0,raised(277)))
            assertTrue(faults.isEmpty())
        }
    }

    @Test fun incorrectHandAndWrongEndConsumeTheSwingWithoutBlockingTheCorrectOne(){
        val twin=TwinStroke()
        val faults=mutableListOf<DojoFault?>()
        fun draw(t:Long,left:BladeSpot,h:Float,r:Float)=twin.update(bench,base,t,
            listOf(pointer(2,left,t,h),pointer(1,first,t,r)),first,0f,0){faults+=it.fault}
        assertNull(draw(100,last,.08f,.08f))
        assertNull(draw(130,last,.08f,-.01f))
        assertNull(draw(166,last,-.025f,.08f))
        assertNull(draw(204,first,.07f,.08f))
        assertEquals(2,draw(236,first,-.01f,.08f)?.source)
        assertEquals(listOf(DojoFault.SIDE,DojoFault.TARGET),faults)
    }

    @Test fun freeModeUsesOneSourcePerSideAndEnforcesACrossHandCooldown(){
        val twin=TwinStroke()
        fun draw(t:Long,n:Int,left:Float,right:Float)=twin.update(bench,base.copy(dojoId=0,strikeSerial=n),t,
            listOf(pointer(2,first,t,-.01f),pointer(0,first,t,left),pointer(3,first,t,right)),first,0f,-1){fail()}
        assertNull(draw(100,0,.08f,.08f))
        assertEquals(.08f,twin.left!!.face.y-first.center.y,.0001f)
        assertEquals(.08f,twin.right!!.face.y-first.center.y,.0001f)
        assertEquals(3,draw(130,0,.08f,-.01f)?.source)
        assertNull(draw(152,1,-.01f,-.01f))
        assertNull(draw(180,1,.08f,-.01f))
        assertEquals(0,draw(214,1,-.01f,-.01f)?.source)
    }

    @Test fun anUntrackedGripOrAStalePoseCannotFinishASwing(){
        val twin=TwinStroke()
        fun draw(t:Long,p:Pointer)=twin.update(bench,base,t,listOf(p),first,0f,-1){fail()}
        val held=pointer(2,first,100,.09f)
        assertNull(draw(100,held))
        assertNull(draw(197,held))
        assertNull(twin.left)
        assertNull(draw(210,pointer(2,first,210,-.01f)))
        assertNull(draw(242,pointer(2,first,242,.09f)))
        val fist=Pointer(null,bench.world(first.contact),1f,2,1f)
        assertNull(draw(266,fist))
        assertNull(twin.left)
        assertNull(draw(278,pointer(2,first,278,-.01f)))
        assertNull(draw(310,pointer(2,first,310,.09f)))
        assertEquals(2,draw(341,pointer(2,first,341,-.01f))?.source)
    }

    @Test fun stageRoutesTwelveAlternatingStrikesAndRemovesLostTools(){
        for(source in listOf(0,2)){
            val picker=ForgePicking()
            var lesson=DojoRun(DojoCourse.DUET,DojoSetup(hammer=84))
            fun draw(t:Long,left:Float?,right:Float?){
                val s=base.copy(twinHammers=true,hasWorkpiece=true,strikeSerial=lesson.hits,
                    duetSide=if(lesson.leftNext)0 else 1,spotT=lesson.spot*.25f)
                val pts=listOfNotNull(left?.let{pointer(source,first,t,it)},
                    right?.let{pointer(source+1,BladeSpot.onBlade(s,1f,0f),t,it)})
                picker.acceptFrame(bench,s,t,null,pts,.82f,.4f,{},{
                    val note=requireNotNull(it.drill)
                    assertEquals(lesson.leftNext,note.left)
                    assertTrue(it.precise && !it.eyeHammer)
                    lesson=lesson.record(note)
                },{})
                assertEquals(left!=null,picker.partnerPose!=null)
                assertEquals(right!=null,picker.hammerPose!=null)
            }
            repeat(12){i->
                val t=100L+i*100L
                draw(t,.086f,.086f)
                if(i%2==0)draw(t+32,-.011f,.086f) else draw(t+32,.086f,-.011f)
                assertEquals(i+1,lesson.hits)
            }
            assertTrue(lesson.ended && lesson.leftCenters==6 && lesson.rightCenters==6)
            draw(1260L,null,.08f)
            draw(1270L,.08f,null)
            picker.reset()
            assertNull(picker.partnerPose)
            assertNull(picker.hammerPose)
        }
    }

    @Test fun aBufferedStrikeCannotSurviveALostSideOrNewRound(){
        repeat(7){mode->
            val twin=TwinStroke()
            fun draw(t:Long,state:ForgeSceneState,vararg p:Pointer)=
                twin.update(bench,state,t,p.toList(),first,0f,-1){}
            assertNull(draw(100,base,pointer(0,first,100,.08f),pointer(1,first,100,.08f)))
            val hit=draw(221,base,pointer(0,first,221,-.01f,171L to .08f),
                pointer(1,first,221,.08f,130L to -.01f,175L to .08f))
            assertEquals(1,hit?.source)
            var next=base.copy(strikeSerial=1)
            when(mode){
                0->twin.clear()
                1->next=next.copy(dojoId=8)
                2->next=next.copy(bladeLook=BladeLook(651L,form=0))
                3->next=next.copy(recenterSerial=1)
                4->assertNull(draw(225,base,pointer(1,first,225,.08f)))
            }
            val p=pointer(if(mode==5)2 else 0,first,236,.08f,epoch=if(mode==6)1L else 0L)
            assertNull(draw(236,next,p))
            assertNotNull(twin.left)
            assertNull(twin.right)
        }
    }
}
