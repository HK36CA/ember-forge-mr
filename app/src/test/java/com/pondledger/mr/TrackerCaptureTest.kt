package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TrackerCaptureTest {
    private val boot=1_810_000_000_000L
    private fun raw(y:Float)=HammerPose(Point(.3f,y,-.5f),HammerRotation.pitch(-90f))

    @Test fun assignmentSurvivesFocusChangesAndConsumesOnlyOneResult(){
        val cancelled=TrackerCapture(1)
        cancelled.clear(70L)
        assertTrue(cancelled.awaiting)
        assertFalse(cancelled.unassigned)
        cancelled.complete(emptyList(),90L)
        cancelled.clear(100L)
        cancelled.complete(listOf(2L),110L)
        assertFalse(cancelled.awaiting)
        assertTrue(cancelled.unassigned)
        assertEquals(TrackerCapture.UNASSIGNED,cancelled.drain(110L).status)

        val feed=TrackerCapture(2)
        feed.battery(2L,.3f)
        feed.battery(3L,.8f)
        feed.connection(3L,false,60L)
        feed.clear(70L)
        feed.complete(listOf(2L,3L),90L)
        feed.frame(boot+100L,boot+100L,100L){raw(.9f)}
        feed.complete(emptyList(),110L)
        val devices=feed.drain(110L).devices
        assertFalse(feed.unassigned)
        assertEquals(.3f,devices.first().battery)
        assertNotNull(devices.first().pose)
        assertFalse(devices.last().connected)
        assertNull(devices.last().battery)
        assertNull(devices.last().pose)
    }

    @Test fun simultaneousArrivalsUseSensorTimeAndKeysOnlyIdentifyAssignedDevices(){
        val feed=TrackerCapture(2)
        feed.assign(listOf(9876543210L,9876543210L,5L,8L),90L)
        for(t in listOf(100L,112L,123L,123L,120L)){
            feed.frame(boot+t,boot+130,130L){id->raw(if(id==5L)1f else 1f-(t-100)*.01f)}
        }
        feed.frame(boot+20L,boot+134L,134L){error("obsolete sample")}
        feed.battery(5L,.43f)
        feed.key(5L)
        feed.key(8L)
        val snap=feed.drain(135L)
        assertEquals(listOf(9876543210L,5L),snap.devices.map{it.id})
        assertEquals(5L,snap.pressed)
        assertEquals(.43f,snap.devices.last().battery)
        val a=snap.devices.first()
        assertEquals(listOf(100L,112L),a.path.intermediate.map{it.at})
        assertEquals(123L,a.at)
        assertEquals(.77f,a.pose!!.position.y,.001f)
        val again=feed.drain(136L)
        assertNull(again.pressed)
        assertTrue(again.devices.all{it.path.intermediate.isEmpty()})
    }

    @Test fun disconnectMissingPoseAndReassignmentCannotBridgeASwing(){
        val feed=TrackerCapture(2)
        feed.assign(listOf(2L,3L),50L)
        fun send(t:Long,now:Long=t,missing:Long?=null){
            feed.frame(boot+t,boot+now,now){id->if(id==missing)null else raw(.9f)}
        }
        send(100L)
        val initial=feed.drain(100L).devices
        feed.key(2L)
        feed.connection(2L,false,108L)
        send(110L)
        val lost=feed.drain(110L)
        assertNull(lost.pressed)
        assertFalse(lost.devices[0].connected)
        assertNull(lost.devices[0].pose)
        assertEquals(initial[1].path.epoch,lost.devices[1].path.epoch)
        feed.connection(2L,true,125L)
        send(120L,130L)
        assertNull(feed.drain(130L).devices[0].pose)
        send(136L,missing=3L)
        val next=feed.drain(136L).devices
        assertNotNull(next[0].pose)
        assertNull(next[1].pose)
        for(i in 0..1)assertNotEquals(initial[i].path.epoch,next[i].path.epoch)
        feed.assign(listOf(7L),140L)
        send(150L)
        assertEquals(7L,feed.drain(150L).devices.single().id)
    }

    @Test fun aDelayedLiftFromBeforeTimeoutCannotArmTheNextStrike(){
        val feed=TrackerCapture(1)
        feed.assign(listOf(1L),90L)
        feed.frame(boot+100L,boot+100L,100L){raw(.9f)}
        val first=feed.drain(100L).devices.single()
        val lost=feed.drain(197L).devices.single()
        assertNull(lost.pose)
        assertNotEquals(first.path.epoch,lost.path.epoch)
        // This sample is still within the 96 ms age limit, but predates the observed loss.
        feed.frame(boot+110L,boot+198L,198L){raw(1.2f)}
        assertNull(feed.drain(198L).devices.single().pose)
        feed.frame(boot+200L,boot+202L,202L){raw(.88f)}
        val recovered=feed.drain(202L).devices.single()
        assertEquals(200L,recovered.at)
        assertEquals(lost.path.epoch,recovered.path.epoch)
        assertTrue(recovered.path.intermediate.isEmpty())
    }

    @Test fun expirationClockChangesAndRelocationDiscardThePreviousTrajectory(){
        val feed=TrackerCapture(1)
        feed.assign(listOf(1L),90L)
        fun send(t:Long,y:Float,offset:Long=boot){
            feed.frame(offset+t,offset+t,t){raw(y)}
        }
        fun read(t:Long)=feed.drain(t).devices.single()
        send(100L,.96f)
        val first=read(100L)
        send(110L,.15f)
        val jumped=read(110L)
        assertNotEquals(first.path.epoch,jumped.path.epoch)
        assertNull(jumped.pose)
        assertTrue(jumped.path.intermediate.isEmpty())
        send(120L,.94f)
        val recovered=read(120L)
        assertNotNull(recovered.pose)
        assertTrue(recovered.path.intermediate.isEmpty())
        assertNull(read(217L).pose)
        send(221L,.92f)
        feed.clear(230L)
        feed.frame(boot+228L,boot+232L,232L){raw(.82f)}
        assertNull(read(233L).pose)
        send(240L,.86f)
        send(250L,.76f,boot-2000)
        assertNull(read(250L).pose)
        send(260L,.75f,boot-2000)
        assertTrue(read(260L).path.intermediate.isEmpty())
    }
}
