package com.pondledger.mr

import kotlin.math.*

/** The observation reticle and hit test use the exact positions last submitted to the scene. */
internal data class MarinePose(
    val id:Int,val center:Point,val yaw:Float,val beat:Float,val bearing:Float,val gold:Boolean,val survey:Boolean
){
    val kind get()=SeaLife.entries[id]
    val scale get()=when(kind){SeaLife.WHALE->1.18f;SeaLife.RAY->1.15f;SeaLife.LANTERN->.94f;else->1f}*
        if(survey)1.18f else 1f
}

internal object ReefMotion{
    // The least common period restarts at an identical pose, even on long-running headsets.
    fun swim(id:Int,now:Long,quiet:Boolean,route:Int):MarinePose{
        val slot=if(route>=0)order(route).indexOf(id) else id
        val t=if(quiet)0.0 else (now%84000L)*(2*PI/84000)
        val wave=sin(7*t+id)
        val visible=route>=0
        val angle=if(visible) (slot-2.5)*.438+.047*wave else t+id*PI/3
        val radius=if(visible)3.02+.17*cos(7*t+id) else 3.54+.16*wave
        val rise=.11*sin((6+id)*t+1.2*id)
        val y=if(visible)2.51+.14*(slot%2)+rise else 1.53+id*.25+rise
        val center=Point((sin(angle)*radius).toFloat(),y.toFloat(),(-cos(angle)*radius).toFloat())
        val beat=if(quiet)0f else sin(t*(32+id*3)+id).toFloat()
        val facing=(-angle*180/PI).toFloat()
        val turn=if(visible) (if(slot<3)20f else 160f)+9f*wave.toFloat() else 0f
        // Keep the study windows independent from animation. Quiet mode can earn every star.
        return MarinePose(id,center,facing+turn,beat,facing,(now+id*1100L)%6000L<2700L,visible)
    }
    private val formations=List(ReefTrip.routes.size){i->
        SeaLife.entries.indices.shuffled(kotlin.random.Random(71496+i))
    }
    fun order(route:Int)=formations[route]
}
