package com.pondledger.mr

internal enum class TrackerMount { HAND, HEAD }
internal enum class HammerVisibility { FULL, GHOST, FACE }

/**
 * Alignment maps a raw tracker orientation to the model. Offset points from
 * the tracker to the grip (HAND) or striking face (HEAD), in metres along
 * right/up/toward the smith while aligned. It stays rigid as the tool turns.
 */
internal data class HammerCalibration(
    val mount:TrackerMount=TrackerMount.HAND,
    val rotation:HammerRotation=HammerRotation(0f,0f,0f,1f),
    val offset:Point=Point(0f,0f,0f),
    val visibility:HammerVisibility=HammerVisibility.FULL,
    val ready:Boolean=false
) {
    // In the reference pose the shaft points away (-Z) and the face down (-Y).
    // Converting the player-space offset to model space is a +90° X rotation.
    private val localOffset=Point(offset.x,-offset.z,offset.y)
    val pivot=if(mount==TrackerMount.HEAD)hammerFaceLocal-localOffset else localOffset * -1f

    fun aligned(raw:HammerPose,bench:BenchPlacement):HammerCalibration {
        val q=raw.rotation
        val inverse=HammerRotation.normalized(-q.x,-q.y,-q.z,q.w)
        if(inverse==null || !raw.position.valid() || !offset.valid() || !bench.yaw.isFinite())
            return copy(ready=false)
        val reference=HammerRotation.yaw(bench.yaw)*HammerRotation.pitch(-90f)
        return copy(rotation=inverse*reference,ready=true)
    }

    /** The preview can use the unconfirmed pose. An unconfirmed tool cannot score. */
    fun pose(raw:HammerPose):HammerPose {
        val q=raw.rotation*rotation
        val facing=HammerRotation.normalized(q.x,q.y,q.z,q.w)
            ?: return HammerPose(Point(Float.NaN,Float.NaN,Float.NaN),q,this)
        return HammerPose.atTracker(raw.position,facing,this)
    }
}
