package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class FaceSweepTest {
    @Test fun diagonalStrikeCanCatchTheTipBetweenRimSamples() {
        val yaw=HammerRotation.yaw(Math.toRadians(BladeSpot.YAW_DEGREES.toDouble()).toFloat())
        val tilt=yaw*HammerRotation.pitch(-74f)
        val tip=anvilTarget.copy(y=0f)+BladeSpot.base+yaw.rotate(BladeSpot.profile.first())
        fun strike(offset:Float):HammerImpact? {
            val stroke=ForgeStroke()
            fun pose(x:Float,y:Float,z:Float)=HammerPose.atFace(tip+yaw.rotate(Point(x,y,z)),tilt)
            assertNull(stroke.update(pose(offset-.004f,.083f,.012f),100L,null))
            val hit=stroke.update(pose(offset,-.010f,.007f),111L,null)
            assertNull(stroke.update(pose(offset,.05f,.007f),122L,null))
            return hit
        }
        // The tip is 7 mm off the rim midpoint. Only the last millimetre of steel overlaps.
        val hit=requireNotNull(strike(-.019f))
        val d=hit.point-tip
        assertTrue(d.dot(d)<.002f*.002f)
        assertFalse(hit.centered)
        assertNull(strike(-.021f))
    }
}
