package com.pondledger.mr

/** Calibrated world-space samples in the same elapsed-realtime milliseconds as HammerSample.
 * This is a tool source, never a Pointer. It has no trigger, hand joint or UI ray. */
internal data class TrackerTool(val id:Int,val pose:HammerPose?,val at:Long,val path:HammerPath) {
    fun livePose(now:Long):HammerPose? {
        if(now-at !in 0L..96L)return null
        return pose?.takeIf{it.position.valid() && it.face.valid()}
    }
}

/** 4 = left, 5 = right. A binding stays present with a null pose during tracking loss.
 * Revision changes on rebind/recalibration, not when the tracker moves. */
internal data class HammerInputFrame(
    val tools:List<TrackerTool> = emptyList(),
    val primary:Int=1,
    val revision:Int=0
) {
    val enabled get()=tools.isNotEmpty()
    fun bound(side:Int):TrackerTool?=if(side in 0..1)tools.firstOrNull{it.id==4+side} else null
}
