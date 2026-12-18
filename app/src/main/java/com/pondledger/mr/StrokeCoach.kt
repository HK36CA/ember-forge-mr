package com.pondledger.mr

import kotlin.math.abs

/** Passive, opt-in feedback. Runs after the collision sweep, never authorizes a strike.
 * A near miss is reported only when the face returns upward so the rebound fit gets
 * the first chance to turn the same samples into a real hit. */
internal class StrokeCoach {
    private var at:Long?=null
    private var peak=0f
    private var previous=0f
    private var floor=Float.POSITIVE_INFINITY
    private var armed=false
    private var down=0f
    private var tilt=0f
    private var floorAt=0L
    private var recovery=false
    fun clear(){
        at=null
        peak=0f
        floor=Float.POSITIVE_INFINITY
        down=0f
        armed=false
        recovery=false
    }
    fun lost():Boolean {
        val moving=armed && floor.isFinite()
        clear()
        return moving
    }
    fun observe(pose:HammerPose,time:Long,spot:BladeSpot,primed:Boolean,interrupted:Boolean,
                impact:HammerImpact?):DojoFault? {
        val prev=at
        if(prev!=null && time<=prev)return null
        val face=pose.face
        val h=face.y-spot.center.y
        val near=face.valid() && abs(face.x-spot.center.x)<.34f &&
            abs(face.z-spot.center.z)<.21f && h in -.22f.. .44f
        if(!near){clear();return null}
        if(interrupted || prev!=null && time-prev>96L){
            val flag=lost()
            return DojoFault.BREAK.takeIf{flag}
        }
        at=time
        val fall=previous-h
        previous=h
        if(impact!=null){
            clear()
            recovery=true
            return null
        }
        if(h>=.038f && fall<=0f)recovery=false
        if(recovery){
            if(h>=.020f)recovery=false
            return null
        }
        if(prev!=null && fall>0f && h<.052f && peak-h>=.014f){
            down=maxOf(down,fall*1000f/(time-prev))
            if(h<floor){floor=h;floorAt=time;tilt=pose.faceNormal.y}
            if(primed)armed=true
        }
        if(floor.isFinite() && h-floor>=.009f){
            // Only the fourth sample can disambiguate a shallow, very fast rebound.
            // Keep the possible miss private for that one sample to avoid a false hint.
            if(armed && prev==floorAt && time-prev in 7L..19L && down>=1.8f &&
                floor in -.003f.. .017f && h<=.054f && tilt<=-.67f)return null
            val issue=when{
                !armed && peak<.038f -> DojoFault.LOW
                !armed -> null
                tilt>-.55f -> DojoFault.FLAT
                floor>.006f -> DojoFault.AIR
                down<.18f -> DojoFault.SLOW
                else -> DojoFault.EDGE
            }
            clear()
            at=time
            previous=h
            peak=h
            return issue
        }
        peak=maxOf(peak,h)
        return null
    }
}
