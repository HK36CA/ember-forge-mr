package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SparkSmoke {
    @Test fun eachCourseCompletesAndOrdinaryCraftsFeedTheNursery(){
        var b=SpiritBook().feed(3)
        assertEquals(3,b.pet)
        for(i in 0 until SparkCourses.COUNT){
            assertTrue(b.unlocked(i))
            val start=SparkTrip(i)
            var current=start
            start.notes.forEach{w->
                assertNotEquals(w.other,w.target)
                assertEquals(CatchLine.sockets[w.target],CatchLine.falling(w.target,w.shift,1f))
                current=current.take(w.target)
            }
            assertEquals(3,current.grade)
            val (next,receipt)=b.reward(current)!!
            assertEquals(3,receipt.stars)
            assertEquals(0,next.reward(current)!!.second.stars)
            b=next
        }
        assertEquals(108,b.stars)
        val fresh=ForgeGame.start(3,82L).takeRelic(0).grab(0).place().copy(strikes=5,charge=10,bladePrecisionHits=3)
        val wallet=ForgeAccount()
        assertEquals(4,wallet.tend(fresh,fresh.strike(true)).spirits.fruit)
        assertEquals(wallet,wallet.tend(fresh,fresh.offer()))
        assertTrue(b.add(500).feed(3).feed(3).feed(3).feed(3).feed(3).bond.rank==6)
    }
    @Test fun hammerFaceSelectsThreeLanesAndPauseKeepsResolvedWaves(){
        val bench=BenchPlacement()
        val pick=ForgePicking()
        val state=ForgeSceneState(active=true,catching=true)
        val events=mutableListOf<ForgePress>()
        for(id in listOf(1,3)) for(i in 0..2){
            val pose=HammerPose.atFace(bench.world(CatchLine.sockets[i]),HammerRotation.pitch(-90f))
            pick.acceptFrame(bench,state,(id*3+i)*70L,null,listOf(Pointer(null,pose.position,0f,id,hammer=pose)),
                .82f,.40f,{},{events+=it},{})
            assertEquals(i,pick.catchLane)
        }
        assertTrue(events.isEmpty())
        var wallet=ForgeAccount()
        val desk=SparkDesk({wallet},{wallet=it},null)
        desk.start(false)
        desk.go()
        var now=0L
        repeat(70){
            desk.frame(now,-1,false){}
            now+=80
        }
        assertTrue(desk.waitingForHammer)
        assertEquals(0,desk.trip!!.moves.length)
        while((desk.trip?.moves?.length ?: 0)<4 && now<16000L){
            desk.move(desk.trip!!.notes[desk.trip!!.moves.length].target)
            desk.frame(now,-1){}
            now+=40
        }
        desk.pause()
        assertEquals(4,wallet.spirits.resting?.moves?.length)
        assertTrue(desk.start(true))
        desk.go()
        while(desk.trip!=null && now<61000L){
            val current=desk.trip!!
            desk.frame(now,current.notes[current.moves.length].target){}
            now+=40
        }
        assertEquals(3,desk.result!!.trip.grade)
        assertNull(wallet.spirits.resting)
        assertEquals(1,wallet.spirits.trips)
    }
}
