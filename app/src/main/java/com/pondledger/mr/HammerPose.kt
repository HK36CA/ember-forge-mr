package com.pondledger.mr

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal fun Point.unit():Point? {
    val n=sqrt(dot(this))
    return if(n.isFinite() && n>.00001f) this*(1f/n) else null
}
internal fun Point.cross(other:Point)=Point(y*other.z-z*other.y,z*other.x-x*other.z,x*other.y-y*other.x)
internal data class HammerRotation(val x:Float,val y:Float,val z:Float,val w:Float) {
    fun rotate(v:Point):Point {
        val q=Point(x,y,z)
        val twice=q.cross(v)*2f
        return v+twice*w+q.cross(twice)
    }
    operator fun times(o:HammerRotation)=HammerRotation(w*o.x+x*o.w+y*o.z-z*o.y,
        w*o.y-x*o.z+y*o.w+z*o.x,w*o.z+x*o.y-y*o.x+z*o.w,w*o.w-x*o.x-y*o.y-z*o.z)
    fun reachableFrom(last:HammerRotation,elapsedMs:Long):Boolean{
        val alignment=abs(x*last.x+y*last.y+z*last.z+w*last.w)
        val maxTurn=(.35f+.030f*elapsedMs.coerceIn(0L,120L)).coerceAtMost(2.45f)
        return alignment>=cos(maxTurn*.5f)
    }
    fun blend(other:HammerRotation,t:Float):HammerRotation {
        val sign=if(x*other.x+y*other.y+z*other.z+w*other.w<0f) -1 else 1
        return normalized(x*(1-t)+other.x*t*sign,y*(1-t)+other.y*t*sign,
            z*(1-t)+other.z*t*sign,w*(1-t)+other.w*t*sign) ?: this
    }
    companion object {
        fun normalized(x:Float,y:Float,z:Float,w:Float):HammerRotation?{
            val n=sqrt(x*x+y*y+z*z+w*w)
            return if(n.isFinite()&&n>.00001f)HammerRotation(x/n,y/n,z/n,w/n) else null
        }
        fun pitch(deg:Float):HammerRotation {
            val h=Math.toRadians(deg.toDouble())*.5
            return HammerRotation(sin(h).toFloat(),0f,0f,cos(h).toFloat())
        }
        fun yaw(radians:Float)=HammerRotation(0f,sin(radians*.5f),0f,cos(radians*.5f))
        /** Convert the orthonormal right/up/back basis to a unit orientation, including near half-turn poses. */
        fun basis(r:Point,u:Point,b:Point):HammerRotation? {
            val trace=r.x+u.y+b.z
            return when {
                trace>0f -> {val s=sqrt(trace+1f)*2;normalized((u.z-b.y)/s,(b.x-r.z)/s,(r.y-u.x)/s,.25f*s)}
                r.x>u.y && r.x>b.z -> {val s=sqrt(1+r.x-u.y-b.z)*2;normalized(.25f*s,(u.x+r.y)/s,(b.x+r.z)/s,(u.z-b.y)/s)}
                u.y>b.z -> {val s=sqrt(1+u.y-r.x-b.z)*2;normalized((u.x+r.y)/s,.25f*s,(b.y+u.z)/s,(b.x-r.z)/s)}
                else -> {val s=sqrt(1+b.z-r.x-u.y)*2;normalized((b.x+r.z)/s,(b.y+u.z)/s,.25f*s,(r.y-u.x)/s)}
            }
        }
    }
}
internal data class HammerPose @JvmOverloads constructor(
    val position:Point,val rotation:HammerRotation,val calibration:HammerCalibration?=null
){
    val face:Point get()=position+rotation.rotate(hammerFaceLocal)
    val faceNormal:Point get()=rotation.rotate(Point(0f,0f,-1f))
    val trackedOrigin:Point get()=calibration?.let{position+rotation.rotate(it.pivot)} ?: position
    fun inBench(bench:BenchPlacement)=HammerPose(bench.localPoint(position),HammerRotation.yaw(-bench.yaw)*rotation,calibration)
    fun blend(o:HammerPose,t:Float):HammerPose {
        val q=rotation.blend(o.rotation,t)
        // Interpolating two reconstructed handles would swing the virtual head
        // through an arc even when a head-mounted tracker has not moved at all.
        if(calibration!=null && calibration==o.calibration){
            val p=trackedOrigin
            return atTracker(p+(o.trackedOrigin-p)*t,q,calibration)
        }
        return HammerPose(position+(o.position-position)*t,q)
    }
    companion object {
        val gripOffset=HammerRotation.pitch(-52f)
        /** Fingers curl around a power grip across the palm, with the shaft exiting by the index knuckle. */
        fun fromHand(palm:Point,wrist:Point,middle:Point,index:Point,little:Point,left:Boolean):HammerPose?{
            if(!palm.valid())return null
            val thumbward=(index-little).unit() ?: return null
            val knuckles=middle-wrist
            val forward=(knuckles-thumbward*knuckles.dot(thumbward)).unit() ?: return null
            val right=forward.cross(thumbward)
            val basis=HammerRotation.basis(right,thumbward,forward*-1f) ?: return null
            val inward=right*(if(left)1f else -1f)
            return HammerPose(palm+inward*.012f+forward*.008f,basis*handPitch)
        }
        private val handPitch=HammerRotation.pitch(-20f)
        fun atTracker(origin:Point,rotation:HammerRotation,calibration:HammerCalibration)=
            HammerPose(origin-rotation.rotate(calibration.pivot),rotation,calibration)
        @JvmOverloads
        fun atFace(contact:Point,rotation:HammerRotation,calibration:HammerCalibration?=null)=
            HammerPose(contact-rotation.rotate(hammerFaceLocal),rotation,calibration)
        val docked=atFace(Point(-.11f,.24f,.135f),HammerRotation.pitch(-36f))
    }
}

internal data class HammerSample(val at:Long, val pose:HammerPose)
internal data class HammerPath(val epoch:Long, val intermediate:List<HammerSample>)

/** One small inbox per controller. The tracker lock pairs the trace with its visible end pose. */
internal class ControllerMotion {
    private val pending = ArrayDeque<HammerSample>(24)
    private var epoch = 0L
    private var latest:HammerSample?=null

    fun capture(at:Long, pose:HammerPose?) {
        if (pose==null || !pose.position.valid()) {
            if(latest!=null)epoch++
            pending.clear()
            latest=null
            return
        }
        val old=latest
        if(old!=null && at<old.at)return
        if(old!=null && at-old.at>96L){
            epoch++
            pending.clear()
        }
        if(pending.lastOrNull()?.at==at)pending.removeLast()
        val sample=HammerSample(at,pose)
        latest=sample
        if(pending.size==24)pending.removeFirst()
        pending.addLast(sample)
    }

    fun drain():HammerPath {
        // Current pose is passed separately, including on a display refresh with no new callback.
        val trace=if(pending.size>1)pending.dropLast(1) else emptyList()
        pending.clear()
        return HammerPath(epoch,trace)
    }
}

/** The display can miss two distinct taps while tracking continues. Keep only real,
 * unjudged local poses. The next frame supplies the post-hit blade and its new target.
 * Never store an eye lock, point award or synthetic strike in this buffer. */
internal class SwingCarry(
    private val state:ForgeSceneState,
    private val started:Long,
    bench:BenchPlacement
) {
    private val center=bench.center
    private val yaw=bench.yaw
    private val tail=ArrayDeque<HammerSample>(8)
    val through get()=tail.lastOrNull()?.at ?: Long.MIN_VALUE
    fun awaiting(next:ForgeSceneState)=next.strikeSerial==state.strikeSerial
    fun valid(next:ForgeSceneState,now:Long,bench:BenchPlacement):Boolean {
        val first=tail.firstOrNull() ?:return false
        return now-started in 0L..96L && now-first.at<=190L &&
            (!awaiting(next) || now-started<=52L) &&
            next.strikeSerial-state.strikeSerial in 0..1 &&
            state.boardRevision==next.boardRevision && state.recenterSerial==next.recenterSerial &&
            state.dojoId==next.dojoId && state.trial==next.trial && state.etching==next.etching &&
            state.concert==next.concert && state.hasWorkpiece==next.hasWorkpiece &&
            state.bladeLook?.seed==next.bladeLook?.seed && state.forgedOre==next.forgedOre &&
            state.precisionOn==next.precisionOn && bench.center==center && bench.yaw==yaw
    }
    fun append(pose:HammerPose,at:Long){
        if(at<=through)return
        if(tail.size==24)tail.removeFirst()
        tail.addLast(HammerSample(at,pose))
    }
    fun replay(deliver:(HammerPose,Long)->Unit) {
        for(sample in tail)deliver(sample.pose,sample.at)
    }
}

internal object ForgeCadence {
    const val MIN_STRIKE_MS = 64L
    const val ASSIST_INTERVAL_MS = 90L
    const val ASSIST_RAISED_MS = 30L
    const val ASSIST_CONTACT_MS = 52L
    const val ASSIST_HOLD_MS = 65L
    const val ASSIST_END_MS = 88L
}

/** The optional seated-assist echo has the same working face as the tool in the player's hand. */
internal class RemoteHammer(val start:HammerPose,val contact:Point,val precision:Boolean,val source:Int,
                           val started:Long,val serial:Int,val targetT:Float,val initialLift:Float,
                           val lane:Int= -1,val gazePicked:Boolean=false){
    var delivered=false
    private val raised=HammerPose.atFace(contact+Point(.012f,.074f,.018f),HammerRotation.pitch(-46f))
    private val hit=HammerPose.atFace(contact,HammerRotation.pitch(-90f))
    fun contactAt(lift:Float)=contact.copy(y=contact.y+lift-initialLift)
    fun pose(now:Long,rest:HammerPose,lift:Float):HammerPose {
        val dt=(now-started).coerceAtLeast(0L)
        val pose=when {
            dt<ForgeCadence.ASSIST_RAISED_MS -> start.blend(raised,smooth(dt/ForgeCadence.ASSIST_RAISED_MS.toFloat()))
            dt<ForgeCadence.ASSIST_CONTACT_MS -> {
                val t=(dt-ForgeCadence.ASSIST_RAISED_MS).toFloat()/(ForgeCadence.ASSIST_CONTACT_MS-ForgeCadence.ASSIST_RAISED_MS)
                raised.blend(hit,t*t)
            }
            dt<=ForgeCadence.ASSIST_HOLD_MS -> hit
            else -> {
                val t=(dt-ForgeCadence.ASSIST_HOLD_MS).toFloat()/(ForgeCadence.ASSIST_END_MS-ForgeCadence.ASSIST_HOLD_MS)
                hit.blend(rest,smooth(t.coerceIn(0f,1f)))
            }
        }
        return pose.copy(position=pose.position.copy(y=pose.position.y+lift-initialLift))
    }
    private fun smooth(t:Float)=t*t*(3-2*t)
}
