package com.pondledger.mr

import android.os.SystemClock
import android.util.Log
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.DataProvider
import com.pico.spatial.tracking.controller.ControllerActionData
import com.pico.spatial.tracking.controller.ControllerTrackingData
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.tracking.hand.HandPose
import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandTrackingData
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.tracking.hmd.HMDTrackingData
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Point(val x:Float, val y:Float, val z:Float) {
    operator fun plus(other:Point) = Point(x+other.x,y+other.y,z+other.z)
    operator fun minus(other:Point) = Point(x-other.x,y-other.y,z-other.z)
    operator fun times(f:Float) = Point(x*f,y*f,z*f)
    fun dot(other:Point) = x*other.x+y*other.y+z*other.z
    fun vector() = Vector3(x,y,z)
    fun valid() = x.isFinite() && y.isFinite() && z.isFinite()
}
internal data class Aim(val origin:Point, val forward:Point)

internal const val worktopBelowEyes=.72f
internal class BenchPlacement(center:Point=Point(0f,.88f,-.70f),yaw:Float=0f) {
    var center = center
        private set
    var yaw = yaw
        private set
    private var c = cos(yaw)
    private var s = sin(yaw)
    fun setPose(center:Point,yaw:Float):Boolean {
        if(!center.valid() || !yaw.isFinite())return false
        this.center=center
        this.yaw=atan2(sin(yaw),cos(yaw))
        c=cos(this.yaw);s=sin(this.yaw)
        return true
    }
    fun place(head:Aim):Boolean {
        val forward = head.forward
        val horizontal = sqrt(forward.x*forward.x+forward.z*forward.z)
        if (horizontal < .25f) return false
        val heading=atan2(-forward.x,-forward.z)
        return setPose(head.origin+Point(-sin(heading)*.70f,-worktopBelowEyes,-cos(heading)*.70f),heading)
    }
    fun localPoint(world:Point) = localDirection(world-center)
    private fun localDirection(v:Point) = Point(c*v.x-s*v.z,v.y,s*v.x+c*v.z)
    fun localAim(aim:Aim) = Aim(localPoint(aim.origin),localDirection(aim.forward))
    fun world(v:Point) = center + Point(c*v.x+s*v.z,v.y,-s*v.x+c*v.z)
}

internal val boardPanel = Point(0f,.53f,-.40f)

private fun Vector3.point() = Point(x,y,z)
internal fun aim(position:Vector3, rotation:Quat):Aim? {
    val origin = position.point()
    val x=rotation.x; val y=rotation.y; val z=rotation.z; val w=rotation.w
    val n=x*x+y*y+z*z+w*w
    if (!origin.valid() || !n.isFinite() || n < .0001f) return null
    return Aim(origin, Point(-2f*(x*z+w*y)/n,2f*(w*x-y*z)/n,2f*(x*x+y*y)/n-1f))
}

private fun Quat.hammerRotation()=HammerRotation.normalized(x,y,z,w)
private fun handGrip(joints:HandPose,left:Boolean):HammerPose? {
    fun p(j:HandJoint.Index)=joints[j].position.point()
    return HammerPose.fromHand(p(HandJoint.Index.PALM),p(HandJoint.Index.WRIST),p(HandJoint.Index.MIDDLE_PROXIMAL),
        p(HandJoint.Index.INDEX_PROXIMAL),p(HandJoint.Index.LITTLE_PROXIMAL),left)
}

private data class Sample<T>(val value:T, val at:Long = SystemClock.elapsedRealtime())
private fun <T> Sample<T>?.fresh(now:Long) = this?.takeIf { (now-at) in 0L..240L }?.value

/** Listeners only publish immutable SDK frames. All decisions and ECS writes run on the Stage thread. */
internal class ForgeTracking : AutoCloseable {
    private val head = HMDTrackingProvider()
    private val hands = HandTrackingProvider()
    private val controllers = ControllerTrackingProvider()
    private val gazeSensor=ForgeEyeSensor()
    @Volatile private var headFrame:Sample<HMDTrackingData>? = null
    private var handFrame:Sample<HandTrackingData>? = null
    private val motion=Array(4){ControllerMotion()}
    private var controllerFrame:Sample<ControllerTrackingData>? = null
    @Volatile private var actions:Sample<ControllerActionData>? = null
    private val headListener = DataProvider.DataListener<HMDTrackingData>{headFrame=Sample(it)}
    private val handListener = DataProvider.DataListener<HandTrackingData>{frame->
        synchronized(motion){
            val current=Sample(frame)
            handFrame=current
            motion[2].capture(current.at,frame.left?.let{handGrip(it,true)})
            motion[3].capture(current.at,frame.right?.let{handGrip(it,false)})
        }
    }
    private val controllerListener = DataProvider.DataListener<ControllerTrackingData>{frame->
        synchronized(motion) {
            val current=Sample(frame)
            controllerFrame=current
            for(index in 0..1){
                val control=if(index==0)frame.left else frame.right
                val pose=control?.let{c->c.rotation.hammerRotation()?.let{
                    HammerPose(c.position.point(),it*HammerPose.gripOffset)
                }}
                motion[index].capture(current.at,pose)
            }
        }
    }
    private val buttonListener = ControllerTrackingProvider.ControllerActionListener{actions=Sample(it)}

    fun start() {
        attempt("hmd"){head.addListener(headListener); head.start()}
        attempt("hands"){hands.addListener(handListener); hands.start()}
        attempt("controllers"){controllers.addListener(controllerListener);controllers.addControllerActionListener(buttonListener);controllers.start()}
    }
    fun eyes(enabled:Boolean) = gazeSensor.enable(enabled)
    fun listener(now:Long):WorkshopListener? {
        val pose=headFrame.fresh(now)?.hmdPose ?:return null
        val right=pose.rotation.hammerRotation()?.rotate(Point(1f,0f,0f)) ?:return null
        return WorkshopListener(pose.position.point(),right)
    }
    fun head(now:Long):Aim? = headFrame.fresh(now)?.hmdPose?.let{aim(it.position,it.rotation)}
    fun gaze(now:Long):EyeReading = gazeSensor.read(now)
    fun pointers(now:Long):List<Pointer> {
        val sampledHand:Sample<HandTrackingData>?
        val sampledController:Sample<ControllerTrackingData>?
        val paths:Array<HammerPath>
        val snapshotAt:Long
        synchronized(motion) {
            sampledHand=handFrame
            sampledController=controllerFrame
            paths=Array(motion.size){motion[it].drain()}
            snapshotAt=maxOf(now,SystemClock.elapsedRealtime())
        }
        val hand=sampledHand.fresh(snapshotAt)
        val controller=sampledController.fresh(snapshotAt)
        val buttons=actions
        // Each action state is persistent until changed. Tracking loss invalidates older buttons.
        if (controller==null) {controllerLostAt=now}
        return (0..3).map { index ->
            val left=index%2==0
            if(index<2) {
                val pose = if(left) controller?.left else controller?.right
                if(pose==null) sideLostAt[index]=now
                val action=buttons?.takeIf{it.at>=maxOf(sideLostAt[index],controllerLostAt)}?.value?.let { if(left)it.left else it.right }
                Pointer(pose?.let { aim(it.position,it.rotation) },pose?.position?.point(),action?.let{if(it.triggerPressed)1f else it.triggerValue},index, action?.let{if(it.gripPressed)1f else it.gripValue},
                    pose?.let{c->c.rotation.hammerRotation()?.let{HammerPose(c.position.point(),it*HammerPose.gripOffset)}},sampledController?.at,paths[index])
            } else {
                val joints=if(left) hand?.left else hand?.right
                val ray=if(left) hand?.leftAim else hand?.rightAim
                val pinch=if(left) hand?.leftPinch else hand?.rightPinch
                Pointer(ray?.takeIf{it.isReady}?.aimPose?.let{aim(it.position,it.rotation)},
                    pinch?.takeIf{it.isReady}?.pinchPose?.position?.point() ?: joints?.get(HandJoint.Index.PALM)?.position?.point(),
                    pinch?.takeIf{it.isReady}?.pinchValue ?: joints?.let { skeleton ->
                        val delta=skeleton[HandJoint.Index.INDEX_TIP].position.point()-skeleton[HandJoint.Index.THUMB_TIP].position.point()
                        ((.052f-sqrt(delta.dot(delta)))/.034f).coerceIn(0f,1f)
                    },index,hammer=joints?.let{handGrip(it,left)},hammerSampleAt=sampledHand?.at,path=paths[index])
            }
        }
    }
    private var controllerLostAt = Long.MIN_VALUE
    private val sideLostAt = LongArray(2){Long.MIN_VALUE}
    override fun close() {
        eyes(false)
        attempt("controller action listener"){controllers.removeControllerActionListener(buttonListener)}
        attempt("controller listener"){controllers.removeListener(controllerListener)}
        attempt("hand listener"){hands.removeListener(handListener)}
        attempt("head listener"){head.removeListener(headListener)}
        attempt("controller stop"){controllers.stop()}
        attempt("hand stop"){hands.stop()}
        attempt("head stop"){head.stop()}
    }
    private inline fun attempt(label:String, block:()->Unit) {
        runCatching(block).onFailure{Log.w("ForgeTracking",label,it)}
    }
}
internal data class Pointer(val ray:Aim?, val joint:Point?, val press:Float?, val id:Int, val grip:Float?=null,
                            val hammer:HammerPose?=null,val hammerSampleAt:Long?=null,val path:HammerPath?=null) {
    fun pressure(grabbing:Boolean):Float? = if(grabbing && grip!=null && press!=null)max(grip,press) else press
}
internal enum class ForgeInputAction { Use, Grab, Place, Drop, Moon }
private const val MOON_GAZE=8 // Stations use 0..2. The five anvil sockets use 3..7.
internal data class ForgePress(val station:Int,val source:Int,val type:ForgeInputAction=ForgeInputAction.Use,
                              val precise:Boolean=false,val eyeHammer:Boolean=false,val lane:Int= -1,val drill:DojoMark?=null)

internal class ForgePicking {
    private val armed=BooleanArray(4)
    private val stroke=ForgeStroke()
    private val pair=TwinStroke()
    private var twinActive=false
    val partnerPose:HammerPose? get()=if(twinActive)pair.left else null
    private val coach=StrokeCoach()
    private var carry:SwingCarry?=null
    private fun clearStroke(){
        carry=null
        stroke.reset()
        coach.clear()
    }
    private var motionEpoch:Long?=null
    private var hammerOwner:Int?=null
    private val handoffReady=BooleanArray(4)
    private val handoffSince=arrayOfNulls<Long>(4)
    var lastImpactPoint:Point?=null
        private set
    var hammerPose:HammerPose?=null
        private set
    var echoPose:HammerPose?=null
        private set
    private var remote:RemoteHammer?=null
    private var seenPanel:Int?=null
    private var boardRevision=0
    private var trackerRevision:Int?=null
    var spotLocked=false
        private set
    var etchFocus= -1
        private set
    var railFocus= -1
        private set
    var catchLane= -1
        private set
    val catchOwner get()=hammerOwner ?: -1
    private var gathering=false
    private val dwell=GazeDwell()
    var gazeMark:GazeMark?=null
        private set
    private var spotKey:Pair<Int,Float>?=null
    private var candidate=-1
    private var since=0L
    private var reported=-1
    private var lastAction=Long.MIN_VALUE/2
    var lastImpact=Long.MIN_VALUE/2
        private set
    private var lastAssistStart=Long.MIN_VALUE/2
    private var previousActive=false
    private var holder:Int?=null
    private var hasMaterial=false
    private var holdLostAt:Long?=null
    private var oldMode:Boolean?=null

    fun reset() {
        armed.fill(false)
        clearStroke()
        motionEpoch=null
        pair.clear();twinActive=false
        hammerOwner=null;handoffReady.fill(false);handoffSince.fill(null)
        hammerPose=null;echoPose=null;remote=null;lastImpactPoint=null;seenPanel=null
        spotLocked=false;etchFocus=-1;railFocus= -1;dwell.reset();gazeMark=null;spotKey=null
        catchLane= -1
        candidate=-1
        reported=-1
        previousActive=false
        holder=null
        hasMaterial=false
        holdLostAt=null
        oldMode=null
    }
    private fun target(ray:Aim,targets:List<Point>,radius:Float):Int? {
        var closest=Float.POSITIVE_INFINITY
        var found:Int?=null
        targets.forEachIndexed{index,center->
            val delta=center-ray.origin
            val t=delta.dot(ray.forward)
            if(t !in 0f..4.5f)return@forEachIndexed
            val error=delta-ray.forward*t
            val score=error.dot(error)
            if(score>=radius*radius)return@forEachIndexed
            val depth=t-sqrt(radius*radius-score)
            if(depth<closest){closest=depth;found=index}
        }
        return found
    }
    fun frame(bench:BenchPlacement,tracking:ForgeTracking?,state:ForgeSceneState,now:Long,panelWidth:Float,panelHeight:Float,
              focus:(Int)->Unit,press:(ForgePress)->Unit,heldPosition:(Point?)->Unit,spot:BladeSpot?,frames:WorkshopFrames=WorkshopFrames(bench,WorkshopLayout())) {
        val reading = if (state.active && state.eyeEnabled) tracking?.gaze(now) else null
        val pointers = if (state.active) tracking?.pointers(now).orEmpty() else emptyList()
        acceptFrame(bench, state, now, reading?.ray, pointers, panelWidth, panelHeight, focus, press, heldPosition,
            spot,frames,reading?.sampledAt ?: now)
    }

    /** One immutable snapshot from the providers, consumed on the same Stage frame. */
    fun acceptFrame(bench:BenchPlacement,state:ForgeSceneState,now:Long,eye:Aim?,pointers:List<Pointer>,
                    panelWidth:Float,panelHeight:Float,focus:(Int)->Unit,
                    press:(ForgePress)->Unit,heldPosition:(Point?)->Unit,spot:BladeSpot?=BladeSpot.from(state),
                    frames:WorkshopFrames=WorkshopFrames(bench,WorkshopLayout()),eyeSampleAt:Long=now,
                    workpieceLift:Float=spot?.lift ?: 0f,onAdvice:(DojoMark)->Unit={},
                    hammerInput:HammerInputFrame=HammerInputFrame()) {
        // Cancel an in-flight assisted hit when the player undoes, restarts or
        // changes the armed technique before its echo reaches the workpiece.
        val revision=hammerInput.revision.takeIf{hammerInput.enabled && state.active &&
            !state.materialMode && !state.dragon && state.garden==null && state.circuit==null && state.rail?.onTrack!=true}
        if(boardRevision!=state.boardRevision || gathering!=state.catching || trackerRevision!=revision){
            reset()
            boardRevision=state.boardRevision
            gathering=state.catching
            trackerRevision=revision
        }
        val twinMode=state.active && state.twinHammers && !state.demonstrating &&
            !state.materialMode && !state.dragon && !state.etching && !state.trial && !state.catching
        if(twinMode!=twinActive){
            reset()
            twinActive=twinMode
        }
        val panelRequest=seenPanel!=null && seenPanel!=state.panelStrikeSerial
        seenPanel=state.panelStrikeSerial
        if(!state.active){if(previousActive)reset();return}
        previousActive=true
        if(oldMode!=state.materialMode) {
            armed.fill(false); clearStroke(); candidate=-1;reported=-1;holder=null;dwell.reset()
            hasMaterial=false;oldMode=state.materialMode
        }
        val orePoints=if(state.materialMode)frames.oreInBench else null
        val localEye=eye?.takeIf{state.eyeEnabled}?.let(bench::localAim)
        val blockingDepth=eye?.let{frames.panelDistance(it,panelWidth,panelHeight)}
        fun canSee(point:Point):Boolean = localEye!=null && (blockingDepth==null ||
            blockingDepth+.025f>=(point-localEye.origin).dot(localEye.forward))
        val ride=state.rail
        val circuit=state.circuit
        val garden=state.garden
        if(garden!=null || circuit!=null || ride?.onTrack==true){
            val stops=when{garden!=null->GardenMesh.centers;circuit!=null->CircuitMesh.centers;else->ClockMesh.stops}
            val options=if(garden!=null)GardenMesh.all else circuit?.board?.editable ?:ride!!.jumps()
            val sight=localEye?.let{a->
                if(garden!=null)GardenMesh.target(a,garden,true,::canSee)
                else if(circuit==null)gazeTarget(a,stops,.077f,::canSee)
                else CircuitMesh.project(a)?.takeIf{canSee(stops[it])}
            }?.takeIf{it in options}
            dwell.update(sight?.plus(BLADE_GAZE),now,eyeSampleAt,state.gazeDwellPercent)
            val locked=sight?.takeIf{dwell.locked}
            gazeMark=sight?.let{i->
                val p=stops[i]
                (localEye.origin-p).unit()?.let{n->GazeMark(p+n*.026f,n,dwell.steps,false)}
            }
            railFocus=locked ?: -1
            hammerPose=null
            echoPose=null
            var sent=false
            for(p in pointers){
                val pressure=p.pressure(true)
                val joint=p.joint?.takeIf{it.valid()}?.let(bench::localPoint)
                val near=joint?.let{a->stops.indices.minByOrNull{val d=stops[it]-a;d.dot(d)}?.takeIf{
                    val d=stops[it]-a
                    d.dot(d)<.072f*.072f
                }}
                val ray=p.ray?.let(bench::localAim)
                val aimed=ray?.let{when{
                    garden!=null->GardenMesh.target(it,garden,false){true}
                    circuit!=null->CircuitMesh.project(it)
                    else->gazeTarget(it,stops,.062f){true}
                }}
                val panel=p.ray?.let{frames.panelDistance(it,panelWidth,panelHeight)}
                val blocked=panel!=null && (aimed==null || panel+.02f<(stops[aimed]-ray.origin).dot(ray.forward))
                val dedicated=(p.grip ?: 0f)>=.68f && (p.press ?: 0f)<=.28f
                val goal=when{
                    circuit?.done==true->null
                    blocked && !dedicated->null
                    near!=null->near
                    locked!=null->locked
                    else->aimed
                }?.takeIf{it in options}
                if(goal!=null && (railFocus<0 || near!=null))railFocus=goal
                if(pressure==null || joint==null)armed[p.id]=false
                else if(pressure<=.28f)armed[p.id]=true
                else if(pressure>=.68f && armed[p.id]){
                    armed[p.id]=false
                    if(!sent && goal!=null){
                        sent=true
                        press(ForgePress(0,p.id,eyeHammer=goal==locked,lane=goal))
                    }
                }
            }
            return
        }
        if(state.catching){
            val rails=CatchLine.sockets
            val sight=localEye?.let { gazeTarget(it,rails,.086f,::canSee) }
            dwell.update(sight?.plus(BLADE_GAZE),now,eyeSampleAt)
            val locked=sight?.takeIf{dwell.locked}
            gazeMark=sight?.let { slot->
                val p=rails[slot]
                (localEye.origin-p).unit()?.let{ facing->GazeMark(p+facing*.012f,facing,dwell.steps,false) }
            }
            val held=singleTool(bench,pointers,hammerInput,now)
            hammerOwner=held?.id
            hammerPose=held?.pose
            catchLane=CatchLine.lane(hammerPose?.face,catchLane)
            for(p in pointers){
                val value=p.press
                if(value==null)armed[p.id]=false
                else if(value<=.28f)armed[p.id]=true
                else if(value>=.68f && armed[p.id]){
                    armed[p.id]=false
                    val ray=p.ray?.let(bench::localAim)
                    val pointed=ray?.let{gazeTarget(it,rails,.078f){true}}
                    val selected=locked ?: pointed ?: continue
                    val panel=p.ray?.let{frames.panelDistance(it,panelWidth,panelHeight)}
                    if(panel!=null && (pointed==null || panel<(rails[pointed]-ray.origin).dot(ray.forward)))continue
                    press(ForgePress(0,p.id,eyeHammer=locked!=null,lane=selected))
                    break
                }
            }
            return
        }
        val centers=orePoints ?: if(state.dragon)frames.runeInBench else frames.stationInBench
        val radius=if(state.materialMode).086f else if(state.dragon).085f else .145f
        val eyeRadius=radius*GAZE_RADIUS_MULTIPLIER*(if(orePoints!=null)state.gazeRadiusScale else 1f)
        val socketMode=state.jeweling && state.heldMaterial in 0..2
        val prism=if(state.etching || socketMode) List(5){BladeSpot.glyph(state,it,workpieceLift)} else emptyList()
        fun prismAt(ray:Aim)=gazeTarget(ray,prism,BladeSpot.GAZE_RADIUS) { true }
        val lampReady=state.moon?.ready(state.bladeStrikes)==true && !state.materialMode && !state.etching &&
            !state.trial && !state.jeweling && !state.dragon
        val atLamp=if(lampReady && localEye!=null)
            gazeTarget(localEye,MoonRabbit.targets,.109f*state.gazeRadiusScale,::canSee) else null
        val gaze=if(state.trial || state.etching || atLamp!=null)null else localEye?.let{gazeTarget(it,centers,eyeRadius,::canSee)}
        fun nearestDirect(pointer:Pointer):Int? {
            if(state.trial || state.etching)return null
            val p=pointer.joint?.takeIf{it.valid()}?.let(bench::localPoint) ?:return null
            return centers.indices.minByOrNull{val d=p-centers[it];d.dot(d)}?.takeIf{
                val d=p-centers[it];d.dot(d)<radius*radius && (orePoints!=null || state.dragon || it!=0)
            }
        }
        val near=if(gaze!=null && orePoints!=null)pointers.firstNotNullOfOrNull(::nearestDirect) else null
        val sight=when {
            socketMode -> localEye?.let { gazeTarget(it,prism,BladeSpot.GAZE_RADIUS*state.gazeRadiusScale,::canSee) }?.plus(BLADE_GAZE)
            state.heldMaterial>=0 -> null
            state.etching -> localEye?.let { gazeTarget(it,prism,BladeSpot.GAZE_RADIUS,::canSee) }?.plus(BLADE_GAZE)
            localEye!=null && spot!=null && canSee(spot.center) && spot.gazed(localEye,state.gazeRadiusScale) -> BLADE_GAZE
            atLamp!=null -> MOON_GAZE
            near==null || near==gaze -> gaze
            else -> null
        }
        val key=spot?.let{state.strikeSerial to state.spotT}
        if(key!=spotKey){dwell.reset();spotKey=key}
        val sightOnBlade=sight!=null && sight in BLADE_GAZE until MOON_GAZE
        val upgradedTarget=sightOnBlade || orePoints!=null
        dwell.update(sight,now,eyeSampleAt,if(upgradedTarget)state.gazeDwellPercent else 100)
        spotLocked=sightOnBlade && dwell.locked
        etchFocus=if((state.etching || socketMode) && spotLocked)dwell.target-BLADE_GAZE else -1
        val marked=sightOnBlade || sight==MOON_GAZE || orePoints!=null || (state.dragon && sight==state.rune)
        gazeMark=if(marked && sight!=null && localEye!=null) {
            val center=when {
                state.etching || socketMode -> prism[sight-BLADE_GAZE]
                sightOnBlade -> spot!!.center
                sight==MOON_GAZE -> MoonRabbit.targets[1]
                else -> centers[sight]
            }
            (localEye.origin-center).unit()?.let{facing->
                val offset=if(socketMode).020f else if(sightOnBlade).007f else if(orePoints!=null).059f else .086f
                GazeMark(center+facing*offset,facing,dwell.steps,sightOnBlade)
            }
        }else null
        val forging=!state.materialMode && !state.dragon
        val carrier=if(forging && !twinMode)singleTool(bench,pointers,hammerInput,now) else null
        val source=carrier?.id
        val path=carrier?.path
        if(source!=hammerOwner || motionEpoch!=path?.epoch){
            val was=hammerOwner
            if(coach.lost() && state.dojoId!=0 && was!=null && (source==was || source==null))
                onAdvice(DojoMark(now,was,fault=DojoFault.BREAK))
            clearStroke()
            hammerOwner=source
            motionEpoch=path?.epoch
        }
        hammerPose=carrier?.pose ?: if(forging && !twinMode && !hammerInput.enabled)HammerPose.docked else null
        if(state.demonstrating){
            // The hand still carries the tool. Playback cannot arm a strike on the first response frame.
            clearStroke()
            remote=null
            echoPose=null
            armed.fill(false)
            return
        }
        if(twinMode){
            val hit=pair.update(bench,state,now,pointers,spot,workpieceLift,state.duetSide,hammerInput,onAdvice)
            hammerPose=pair.right
            if(hit!=null && hit.at-lastImpact>=ForgeCadence.MIN_STRIKE_MS){
                val watched=spotLocked && !hit.buffered && eyeSampleAt-hit.at<=45L
                val mark=if(state.dojoId!=0 && spot!=null)
                    DojoMark.contact(hit.at,hit.source,hit.impact,spot,watched) else null
                lastImpact=hit.at
                lastImpactPoint=hit.impact.point
                val exact=spot!=null && hit.impact.centered
                press(ForgePress(0,hit.source,precise=exact || (watched && mark==null),
                    eyeHammer=watched,drill=mark))
                return
            }
            // Keep station buttons and moon interaction working during formal play.
            if(state.dojoId!=0)return
        }
        val allowAssist=state.assistedSwing && !hammerInput.enabled && !twinMode
        val playing=remote
        if(playing!=null) {
            if(!allowAssist || !forging || (playing.source>=0 && playing.source!=source) ||
                (!playing.delivered && (playing.serial!=state.strikeSerial || playing.targetT!=state.spotT))) {
                remote=null;echoPose=null
            }else {
                val elapsed=now-playing.started
                if(!playing.delivered && elapsed>=ForgeCadence.ASSIST_CONTACT_MS && now-lastImpact>=ForgeCadence.ASSIST_INTERVAL_MS){
                    // Display at least one impact frame even after a delayed display tick.
                    val hit=playing.contactAt(workpieceLift)
                    echoPose=HammerPose.atFace(hit,HammerRotation.pitch(-90f))
                    playing.delivered=true
                    lastImpact=now
                    lastImpactPoint=hit
                    press(ForgePress(0,playing.source,precise=playing.precision,eyeHammer=playing.gazePicked,lane=playing.lane))
                    // A release on the contact frame must arm the next deliberate press.
                    for(p in pointers) if((p.press ?: 1f)<=.28f) armed[p.id]=true
                    return
                }
                if(!playing.delivered || elapsed<ForgeCadence.ASSIST_END_MS){
                    echoPose=playing.pose(now,playing.start,workpieceLift)
                    for(p in pointers) if((p.press ?: 1f)<=.28f) armed[p.id]=true
                    return
                }
                remote=null;echoPose=null;clearStroke()
            }
        }
        if(panelRequest && forging && allowAssist && now-lastAssistStart>=ForgeCadence.ASSIST_INTERVAL_MS){
            val exact=if (state.trial && state.trialLane in 0..4) state.spotT==state.trialLane*.25f else state.panelPrecise
            startRemote(state,spot,exact && spot!=null,-1,now,workpieceLift,if(state.etching)state.trialLane else -1)
            return
        }
        var hover:Int? = null
        var directHover:Int? = null
        var request:ForgePress? = null
        fun panelFirst(ray:Aim?,point:Point?):Boolean{
            val depth=ray?.let{frames.panelDistance(it,panelWidth,panelHeight)} ?: return false
            return point==null || depth+.025f<(bench.world(point)-ray.origin).dot(ray.forward)
        }
        if(state.heldMaterial in 0..2 && state.materialMode){
            hasMaterial=true
            // Resolve proximity, a confirmed gaze, then a pointer, in that order. The panel
            // can never steal a direct placement or inject a second one through its buttons.
            val byEye=etchFocus.takeIf{socketMode && it in prism.indices}
            fun socket(p:Pointer,at:Point?):Int?{
                if(at!=null){
                    val close=prism.indices.minByOrNull{i->
                        val d=at-prism[i]
                        d.x*d.x+d.z*d.z
                    }?.takeIf{i->
                        val d=at-prism[i]
                        d.y in -.065f.. .105f && d.x*d.x+d.z*d.z<=.041f*.041f
                    }
                    if(close!=null)return close
                }
                val aimed=p.ray?.let(bench::localAim)?.let{ray->gazeTarget(ray,prism,.039f){true}}
                val grip=(p.grip ?: 0f)>.60f && (p.press ?: 0f)<.28f
                if(panelFirst(p.ray,aimed?.let{prism[it]}) && !grip)return null
                return byEye ?: aimed
            }
            val id=holder ?: run {
                // Picked in the panel, or restored after focus loss. A fresh station press can still place it.
                for(p in pointers) {
                    val v=p.pressure(true)
                    if(v==null || p.joint==null){armed[p.id]=false;continue}
                    if(v<=.28f)armed[p.id]=true
                    else if(v>=.68f && armed[p.id]){
                        armed[p.id]=false
                        if(socketMode){
                            val lane=socket(p,null) ?:continue
                            press(ForgePress(0,p.id,ForgeInputAction.Place,lane=lane))
                            break
                        }
                        val deck=p.ray?.let(bench::localAim)?.let(AnvilDeck::intersect)
                        if(deck!=null && !panelFirst(p.ray,deck)){
                            press(ForgePress(0,p.id,ForgeInputAction.Place))
                            break
                        }
                    }
                }
                return
            }
            val owner=pointers.firstOrNull{it.id==id} ?: run {
                holder=null;press(ForgePress(-1,id,ForgeInputAction.Drop));return
            }
            val joint=owner.joint?.takeIf{it.valid()}?.let(bench::localPoint)
            val holding=owner.pressure(true)
            if(joint==null || holding==null) {
                val lost=holdLostAt ?: now.also{holdLostAt=it}
                if(now-lost>=300L) {holder=null;press(ForgePress(-1,id,ForgeInputAction.Drop))}
                return
            }
            holdLostAt=null
            heldPosition(joint)
            if(socketMode){
                val lane=socket(owner,joint)
                etchFocus=lane ?: -1
                if(holding<=.28f){
                    holder=null
                    if(lane==null)press(ForgePress(-1,id,ForgeInputAction.Drop))
                    else press(ForgePress(0,id,ForgeInputAction.Place,lane=lane))
                }
                return
            }
            if(holding<=.28f){
                val near=AnvilDeck.dropPoint(joint)
                val deck=owner.ray?.let(bench::localAim)?.let(AnvilDeck::intersect)
                val rayHit=deck!=null && !panelFirst(owner.ray,deck)
                holder=null
                val result=if(near || rayHit) ForgeInputAction.Place else ForgeInputAction.Drop
                press(ForgePress(0,id,result))
            }
            return
        }
        if(hasMaterial) {
            hasMaterial=false;holder=null;armed.fill(false);reported=-1;candidate=-1
        }
        for(pointer in pointers) {
            val localRay=pointer.ray?.let(bench::localAim)
            val pointed=if(state.etching)localRay?.let(::prismAt)?.let{0}
                else localRay?.let{target(it,centers,radius)}?.takeIf { !state.trial || it==0 }
            val value=pointer.pressure(state.materialMode)
            val id=pointer.id
            val joint=pointer.joint?.takeIf{it.valid()}?.let(bench::localPoint)
            val nearOre=nearestDirect(pointer)
            val lampRay=if(lampReady && localRay!=null)gazeTarget(localRay,MoonRabbit.targets,.079f){true} else null
            val moonTarget=lampRay ?: atLamp?.takeIf{sight==MOON_GAZE && dwell.locked}
            val useLamp=moonTarget!=null && nearOre==null && !spotLocked
            val panel=panelFirst(pointer.ray,if(useLamp)MoonRabbit.targets[moonTarget!!] else (nearOre ?: pointed)?.let{centers[it]})
            if(!panel && hover==null)hover=pointed
            if(!panel && directHover==null)directHover=nearOre
            if(value==null || joint==null) armed[id]=false
            else if(value<=.28f) armed[id]=true
            else if(value>=.68f && armed[id]) {
                armed[id]=false
                if(useLamp && !panel){
                    request=ForgePress(-1,id,ForgeInputAction.Moon)
                    continue
                }
                val stableEye=gaze?.takeIf{it==dwell.target && dwell.locked}
                // Grip is a dedicated physical grab, independent of the system panel click.
                val dedicatedGrip=state.materialMode && (pointer.grip ?: 0f)>=.68f && (pointer.press ?: 0f)<=.28f
                if(!panel || (dedicatedGrip && (nearOre!=null || stableEye!=null))) {
                    val chosen=when {
                        panel -> nearOre ?: stableEye
                        nearOre!=null -> nearOre
                        spotLocked -> 0
                        stableEye!=null -> stableEye
                        gaze==null -> pointed
                        pointed==gaze -> pointed
                        else -> null
                    }
                    chosen?.let { request=ForgePress(it,id,if(state.materialMode) ForgeInputAction.Grab else ForgeInputAction.Use) }
                }
            }

        }
        if(carrier!=null){
            val activePose=carrier.pose
            val sampleTime=carrier.at
            val surface=spot ?: BladeSpot.onBlade(state,.5f,workpieceLift)
            var accepted:HammerImpact?=null
            var impactAt=0L
            var issue:DojoFault?=null
            val observing=state.dojoId!=0
            val shape=state.contactShape
            // An accepted hit may change the mesh, mark, drill or even end a contract.
            // Leave the rest of its frame untouched until the new state is observable.
            val waiting=carry?.takeIf{it.valid(state,now,bench)}
            if(carry!=null && waiting==null)clearStroke()
            val awaitCommit=waiting?.awaiting(state)==true
            val priorEnd=waiting?.through ?: Long.MIN_VALUE
            if(!awaitCommit)carry=null
            fun sampleTool(pose:HammerPose,at:Long){
                if(awaitCommit || accepted!=null){
                    val pending=carry ?: SwingCarry(state,now,bench).also{carry=it}
                    pending.append(pose,at)
                    return
                }
                val ready=stroke.primed
                val contact=stroke.update(pose,at,surface,shape)
                if(observing){
                    coach.observe(pose,at,surface,ready,stroke.interrupted,contact)?.let{issue=it}
                }
                if(contact==null)return
                if(stroke.contactAt-lastImpact<ForgeCadence.MIN_STRIKE_MS){
                    if(observing)issue=DojoFault.DOUBLE
                    return
                }
                accepted=contact
                impactAt=stroke.contactAt
            }
            if(!awaitCommit)waiting?.replay(::sampleTool)
            // Never replay pre-menu, pre-handoff or pre-placement poses against a new blade.
            if(stroke.tracking && path!=null){
                for(sample in path.intermediate){
                    if(sample.at<=priorEnd || sampleTime-sample.at !in 1L..144L || now-sample.at>170L)continue
                    sampleTool(sample.pose.inBench(bench),sample.at)
                }
            }
            if(sampleTime>priorEnd)sampleTool(activePose,sampleTime)
            if(awaitCommit)return
            val impact=accepted
            if(impact!=null){
                lastImpact=impactAt
                lastImpactPoint=impact.point
                // A newly acquired gaze cannot retroactively aim a buffered swing.
                val watched=spotLocked && impactAt>priorEnd && eyeSampleAt-impactAt<=45L
                if(observing){
                    val mark=DojoMark.contact(impactAt,carrier.id,impact,surface,watched)
                    press(ForgePress(0,carrier.id,precise=impact.centered,eyeHammer=watched,drill=mark))
                }else if(state.etching) {
                    // Pick the closest glyph under the hammer face, never under the player's fist.
                    val lane=if(watched && etchFocus>=0)etchFocus else nearestGlyph(impact.face,prism) ?: return
                    press(ForgePress(0,carrier.id,precise=true,eyeHammer=watched,lane=lane))
                } else press(ForgePress(0,carrier.id,precise=(spot!=null && impact.centered) || watched,eyeHammer=watched))
                return
            }
            if(observing && issue!=null)onAdvice(DojoMark(sampleTime,carrier.id,fault=issue))
        }
        val next = directHover ?: gaze ?: hover ?: -1
        if(next!=candidate){
            candidate=next;since=now
            if(reported!=-1){reported=-1;focus(-1)}
        }
        val ready=when {
            directHover!=null -> now-since>=40L
            gaze!=null -> dwell.locked && (dwell.target==next || (dwell.target==BLADE_GAZE && next==0))
            else -> now-since>=110L
        }
        if(next>=0 && next!=reported && ready){
            reported=next
            focus(next)
        }
        request?.takeIf{
            if(it.type==ForgeInputAction.Use && it.station==0 && forging) now-lastAssistStart>=ForgeCadence.ASSIST_INTERVAL_MS
            else now-lastAction>=220L
        }?.let{
            if(it.type==ForgeInputAction.Grab) {
                holder=it.source;holdLostAt=null
                if(reported!=it.station){reported=it.station;focus(it.station)}
            }
            if(it.type==ForgeInputAction.Use && it.station==0 && forging) {
                val pose=carrier?.pose ?: return@let
                if(!allowAssist || !state.allowRaySwing || it.source!=hammerOwner)return@let
                // A primed physical swing is judged only when its face crosses the contact plane.
                if(nearAnvil(pose) && stroke.primed && hammerOwner==it.source) return@let
                val aim=pointers.firstOrNull { pointer -> pointer.id==it.source }?.ray?.let(bench::localAim)
                val onMark=state.trial && aim!=null && spot?.gazed(aim)==true
                if(state.etching) {
                    val lane=if(etchFocus>=0)etchFocus else aim?.let(::prismAt) ?: return@let
                    startRemote(state,spot,true,it.source,now,workpieceLift,lane,etchFocus>=0)
                } else startRemote(state,spot,(spotLocked || onMark) && spot!=null,it.source,now,workpieceLift)
            } else {
                lastAction=now
                press(it)
            }
        }
    }
    private class SingleTool(val id:Int,val pose:HammerPose,val at:Long,val path:HammerPath?)

    // Only the sampled endpoint is in bench coordinates. Intermediate samples stay in
    // world space until the stroke consumes them, identically for all three sources.
    private fun singleTool(bench:BenchPlacement,pointers:List<Pointer>,input:HammerInputFrame,now:Long):SingleTool?{
        if(input.enabled){
            val tracker=input.bound(input.primary) ?: return null
            val pose=tracker.livePose(now) ?: return null
            return SingleTool(tracker.id,pose.inBench(bench),tracker.at,tracker.path)
        }
        val poses=pointers.mapNotNull{p->p.hammer?.takeIf{it.position.valid()}?.let{p.id to it.inBench(bench)}}.toMap()
        val held=hammerOwner?.takeIf{it in poses}
        val id=chooseHandoff(pointers,poses,held,now) ?: held ?: selectHammer(poses) ?: return null
        val carrier=pointers.first{it.id==id}
        return SingleTool(id,poses.getValue(id),carrier.hammerSampleAt ?: now,carrier.path)
    }

    private fun nearAnvil(p:HammerPose?):Boolean {
        val v=p?.face ?:return false
        val a=anvilTarget
        return abs(v.x-a.x)<.29f && abs(v.z-a.z)<.18f && v.y-a.y in -.025f.. .27f
    }
    private fun chooseHandoff(pointers:List<Pointer>,poses:Map<Int,HammerPose>,owner:Int?,now:Long):Int?{
        var next:Int?=null
        for(id in handoffReady.indices){
            val p=pointers.firstOrNull{it.id==id}
            val hold=if(id<2)p?.grip else p?.press
            if(id !in poses || hold==null){
                handoffReady[id]=false
                handoffSince[id]=null
            }else if(hold<=.28f){
                handoffReady[id]=true
                handoffSince[id]=null
            }else if(id==owner && hold>=.68f){
                handoffReady[id]=false
                handoffSince[id]=null
            }else if(owner!=null && hold>=.68f && handoffReady[id]){
                val since=handoffSince[id] ?: now.also{handoffSince[id]=it}
                if(now-since>=350L && remote==null){
                    handoffReady[id]=false
                    handoffSince[id]=null
                    next=id
                }
            }else handoffSince[id]=null
        }
        return next
    }
    private fun selectHammer(poses:Map<Int,HammerPose>):Int? {
        if(poses.isEmpty())return null
        val a=anvilTarget+Point(0f,.12f,0f)
        fun score(id:Int):Float {
            val p=poses.getValue(id)
            val delta=p.face-a
            return sqrt(delta.dot(delta))+(if(nearAnvil(p))0f else .22f) - (if(id%2==1).007f else 0f)
        }
        return poses.keys.minByOrNull(::score)
    }
    private fun startRemote(s:ForgeSceneState,spot:BladeSpot?,precise:Boolean,source:Int,now:Long,lift:Float,
                            lane:Int= -1,gazePicked:Boolean=false) {
        val hit=when {
            s.etching && lane in 0..4 -> BladeSpot.onBlade(s,lane*.25f,lift).contact
            s.etching -> return
            s.trial && source<0 && s.trialLane in 0..4 -> BladeSpot.onBlade(s,s.trialLane*.25f,lift).contact
            precise && spot!=null -> spot.contact
            spot!=null -> BladeSpot.onBlade(s,if(s.spotT<.5f)1f else 0f,lift).contact
            else -> BladeSpot.onBlade(s,.5f,lift).contact
        }
        val start=HammerPose.atFace(hit+Point(.019f,.075f,.042f),HammerRotation.pitch(-50f))
        remote=RemoteHammer(start,hit,precise,source,now,s.strikeSerial,s.spotT,lift,lane,gazePicked)
        echoPose=start
        lastAssistStart=now
        carry=null
        stroke.consume()
    }
}
