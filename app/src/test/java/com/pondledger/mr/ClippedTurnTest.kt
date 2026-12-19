package com.pondledger.mr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClippedTurnTest {
    private val spot=BladeSpot.onBlade(ForgeSceneState(),.5f,0f)
    private val rotation=HammerRotation.pitch(-90f)

    private fun contacts(heights:List<Float>,dt:Long=14L,z:Float=0f,delay:Long=0L):List<Long> {
        val stroke=ForgeStroke()
        return heights.mapIndexedNotNull { i,height ->
            val pose=HammerPose.atFace(spot.center+Point(0f,height,z),rotation)
            val at=100L+dt*i+if(i>=3)delay else 0L
            stroke.update(pose,at,spot)?.let { stroke.contactAt }
        }
    }

    @Test fun fastTurnUsesMeasuredRestAndCrossesTheActualSteelOnlyOnce(){
        val samples=listOf(.12f,.12f,.0278f,.0271f,.12f,.12f)
        val hits=contacts(samples)
        assertEquals(1,hits.size)
        assertTrue(hits.single() in 128L..142L)
        assertTrue(contacts(samples,z=.14f).isEmpty())
        assertTrue(contacts(samples.map { it+.015f }).isEmpty())
        assertTrue(contacts(samples.drop(1)).isEmpty())
        assertTrue(contacts(samples,dt=11L).isEmpty())
        assertTrue(contacts(samples,delay=3L).isEmpty())
        assertTrue(contacts(listOf(.20f,.20f,.04f,.04f,.20f),dt=19L).isEmpty())
    }
}
