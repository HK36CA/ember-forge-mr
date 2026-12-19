package com.pondledger.mr

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToLong

internal data class HammerImpact(val point:Point,val centered:Boolean,val face:Point=point,val fraction:Float=1f)

// A hand can drive the head by rotating the grip. A tracker on the head must
// itself travel down, even with a non-zero calibration offset.
private fun HammerPose.headDescendsTo(next:HammerPose):Boolean =
    calibration?.mount!=TrackerMount.HEAD || trackedOrigin.y-next.trackedOrigin.y>.0001f

internal fun nearestGlyph(face:Point,centres:List<Point>):Int? {
    fun miss(i:Int):Float {
        val d=centres[i]-face
        return d.x*d.x+d.z*d.z
    }
    return centres.indices.minByOrNull(::miss)?.takeIf { miss(it)<=.040f*.040f }
}

/** The blade model, visible target and hit plane all use this one placement in bench metres. */
internal data class BladeSpot(val center:Point,val lift:Float=0f,val shape:Int=-1) {
    val contact get()=center.copy(y=center.y-MARKER_CLEARANCE)
    fun contains(point:Point):Boolean = withinRadius(point,RADIUS)

    private fun withinRadius(point:Point,r:Float):Boolean {
        val x=point.x-center.x
        val z=point.z-center.z
        return x*x+z*z<=r*r
    }

    fun gazed(ray:Aim,radiusScale:Float=1f):Boolean {
        if(ray.forward.y>=-.035f) return false
        val distance=(center.y-ray.origin.y)/ray.forward.y
        return distance in 0f..2.25f && withinRadius(ray.origin+ray.forward*distance,GAZE_RADIUS*radiusScale)
    }

    companion object {
        const val RADIUS=.018f
        private const val MARKER_CLEARANCE=.0012f
        const val GAZE_RADIUS=(RADIUS+.006f)*GAZE_RADIUS_MULTIPLIER
        const val YAW_DEGREES=18f
        val scale=Point(2.10f,1.40f,1.85f)
        val base=Point(.061f,AnvilDeck.Y+.004f,0f)
        private val yaw=Math.toRadians(YAW_DEGREES.toDouble())
        private val c=cos(yaw).toFloat()
        private val s=sin(yaw).toFloat()
        val profile=listOf(Point(-.145f,0f,0f),Point(-.100f,0f,-.013f),Point(.041f,0f,-.019f),
            Point(.051f,0f,-.012f),Point(.051f,0f,.012f),Point(.041f,0f,.019f),Point(-.100f,0f,.013f),
            Point(-.098f,.004f,0f),Point(.045f,.007f,0f),Point(.035f,-.004f,0f)).map{Point(it.x*scale.x,it.y*scale.y,it.z*scale.z)}
        private val upper=listOf(0,7,1,0,6,7,1,7,8,1,8,2,2,8,3,3,8,4,4,8,5,5,8,7,5,7,6)
        val meshIndices=upper+listOf(0,1,9,1,2,9,2,3,9,3,4,9,4,5,9,5,6,9,6,0,9)
        private val upperFaces=upper.chunked(3).map{(a,b,c)->BladeTriangle(profile[a],profile[b],profile[c])}
        private val galleryFaces=GallerySword.surfaces.map{mesh->mesh.top.chunked(3).map{(a,b,c)->
            BladeTriangle(mesh.vertices[a],mesh.vertices[b],mesh.vertices[c])}}
        private val samples=listOf(hammerFaceLocal)+hammerFaceOutline+hammerFaceOutline.indices.map{i->
            (hammerFaceOutline[i]+hammerFaceOutline[(i+1)%hammerFaceOutline.size])*.5f
        }
        private val faceReach=kotlin.math.sqrt(hammerFaceOutline.maxOf{val p=it-hammerFaceLocal;p.dot(p)})
        // The rendered rim is convex and counterclockwise in the hammer's local XY plane.
        private val rimPlanes=hammerFaceOutline.indices.map{i->
            val a=hammerFaceOutline[i]
            val edge=hammerFaceOutline[(i+1)%hammerFaceOutline.size]-a
            val n=Point(edge.y,-edge.x,0f)
            Point(n.x,n.y,n.dot(a-hammerFaceLocal))
        }

        private fun inBlade(p:Point,lift:Float):Point{
            val x=p.x-anvilTarget.x-base.x
            val z=p.z-anvilTarget.z-base.z
            return Point(c*x-s*z,p.y-base.y-lift,s*x+c*z)
        }

        /** Sweep the polished face against the same upper bevel triangles that are drawn. */
        fun impact(a:HammerPose,b:HammerPose,spot:BladeSpot?,shape:Int=spot?.shape ?: -1):HammerImpact? =
            trace(a,b,spot,shape,measured=true)

        fun trace(a:HammerPose,b:HammerPose,spot:BladeSpot?,shape:Int,measured:Boolean):HammerImpact?{
            if(a.calibration!=b.calibration || a.calibration?.ready==false)return null
            if(measured && !a.headDescendsTo(b))return null
            // Rotation traces an arc about the tracked point. Bound each chord to about 0.2 radians,
            // avoiding both the cost of a fixed subdivision and a shortcut through the blade.
            val r=a.rotation
            val q=b.rotation
            val dot=kotlin.math.abs(r.x*q.x+r.y*q.y+r.z*q.z+r.w*q.w).coerceAtMost(1f)
            val steps=if(dot>.995f)1 else kotlin.math.ceil(10f*kotlin.math.acos(dot)).toInt().coerceIn(2,16)
            var start=a
            for(i in 1..steps){
                val end=if(i==steps)b else a.blend(b,i.toFloat()/steps)
                if(end.face.y<start.face.y){
                    val hit=sweep(start,end,spot,shape,measured)
                    if(hit!=null)return if(steps==1)hit else hit.copy(fraction=(i-1+hit.fraction)/steps)
                }
                start=end
            }
            return null
        }

        private fun sweep(a:HammerPose,b:HammerPose,spot:BladeSpot?,shape:Int,measured:Boolean):HammerImpact?{
            val lift=spot?.lift ?: 0f
            if(b.face.y>base.y+lift+.045f || a.face.y<base.y+lift-.032f)return null
            val surfaces=galleryFaces.getOrNull(shape) ?: upperFaces
            var earliest=Float.POSITIVE_INFINITY
            var contact:Point?=null
            for(local in samples){
                val from=a.position+a.rotation.rotate(local)
                val to=b.position+b.rotation.rotate(local)
                val start=inBlade(from,lift)
                val end=inBlade(to,lift)
                if(end.y>=start.y-.0001f)continue
                for(surface in surfaces){
                    val t=surface.crossing(start,end) ?: continue
                    if(t<earliest){
                        earliest=t
                        contact=from+(to-from)*t
                    }
                }
            }
            // Never combine a fitted rebound and a fitted rim location. A glancing contact
            // between face samples is only evidence on a measured descent.
            if(contact==null)return if(measured)edgeImpact(a,b,spot,lift,surfaces) else null
            val downward=a.faceNormal.y+(b.faceNormal.y-a.faceNormal.y)*earliest
            if(downward>-.55f)return null
            val face=a.face+(b.face-a.face)*earliest
            return HammerImpact(contact,spot?.contains(face)==true,face,earliest)
        }

        /** A thin tip can pass between all the sampled points. Project each blade edge along
         * the face travel and clip it to the actual octagon. Mid-interval orientation is only
         * a search hint: the candidate must cross the triangle with the two tracked rotations. */
        private fun edgeImpact(a:HammerPose,b:HammerPose,spot:BladeSpot?,lift:Float,
                               surfaces:List<BladeTriangle>):HammerImpact? {
            val start=inBlade(a.face,lift)
            val end=inBlade(b.face,lift)
            val travel=end-start
            val rotation=HammerRotation.yaw(-yaw.toFloat())*a.rotation.blend(b.rotation,.5f)
            val normal=rotation.rotate(Point(0f,0f,-1f))
            val depth=travel.dot(normal)
            if(depth<=.0001f || normal.y>-.55f)return null
            val time=normal*(1f/depth)
            fun project(axis:Point)=axis-time*axis.dot(travel)
            val x=project(rotation.rotate(Point(1f,0f,0f)))
            val y=project(rotation.rotate(Point(0f,1f,0f)))
            var best:HammerImpact?=null
            fun edge(surface:BladeTriangle,p:Point,q:Point) {
                val offset=p-start
                val dir=q-p
                val t=offset.dot(time)
                val dt=dir.dot(time)
                if(maxOf(t,t+dt)<=0f || minOf(t,t+dt)>1f)return
                var lo=0f
                var hi=1f
                if(dt!=0f){
                    val first=-t/dt
                    val last=(1f-t)/dt
                    lo=maxOf(lo,minOf(first,last))
                    hi=minOf(hi,maxOf(first,last))
                }
                val u=offset.dot(x)
                val v=offset.dot(y)
                val du=dir.dot(x)
                val dv=dir.dot(y)
                for(n in rimPlanes){
                    val margin=n.z-u*n.x-v*n.y
                    val rate=du*n.x+dv*n.y
                    if(rate>0f)hi=minOf(hi,margin/rate)
                    else if(rate<0f)lo=maxOf(lo,margin/rate)
                    else if(margin<0f)return
                    if(lo>hi)return
                }
                val k=(lo+hi)*.5f
                val local=hammerFaceLocal+Point(u+du*k,v+dv*k,0f)
                val from=a.position+a.rotation.rotate(local)
                val to=b.position+b.rotation.rotate(local)
                if(to.y>=from.y-.0001f)return
                val hit=surface.crossing(inBlade(from,lift),inBlade(to,lift)) ?:return
                if(hit>=(best?.fraction ?: Float.POSITIVE_INFINITY))return
                if(a.faceNormal.y+(b.faceNormal.y-a.faceNormal.y)*hit>-.55f)return
                val face=a.face+(b.face-a.face)*hit
                best=HammerImpact(from+(to-from)*hit,spot?.contains(face)==true,face,hit)
            }
            val x0=minOf(start.x,end.x)-faceReach
            val x1=maxOf(start.x,end.x)+faceReach
            val z0=minOf(start.z,end.z)-faceReach
            val z1=maxOf(start.z,end.z)+faceReach
            for(surface in surfaces){
                if(surface.x1<x0 || surface.x0>x1 || surface.z1<z0 || surface.z0>z1)continue
                edge(surface,surface.a,surface.b)
                edge(surface,surface.b,surface.c)
                edge(surface,surface.c,surface.a)
            }
            return best
        }
        fun from(state:ForgeSceneState,lift:Float=0f):BladeSpot? {
            if(!state.active || !state.precisionOn || state.dragon || state.materialMode) return null
            return onBlade(state,state.spotT,lift)
        }
        // Keep the whole row level above the highest inlaid gems. The hammer still
        // touches the mesh surface returned by onBlade, including during recoil.
        fun glyph(state:ForgeSceneState,lane:Int,lift:Float):Point =
            onBlade(state,lane*.25f,lift).center.copy(y=base.y+lift+.024f)

        fun onBlade(state:ForgeSceneState,t:Float,lift:Float):BladeSpot {
            val x=(-.179f+.252f*t.coerceIn(0f,1f))/scale.x
            val shape=state.contactShape
            val mesh=GallerySword.surfaces.getOrNull(shape)
            if(mesh!=null){
                val p=mesh.topPoint(x*scale.x)
                return BladeSpot(Point(anvilTarget.x+base.x+c*p.x+s*p.z,
                    base.y+lift+p.y+MARKER_CLEARANCE,anvilTarget.z+base.z-s*p.x+c*p.z),lift,shape)
            }
            // Raised ridge runs from (-.098, .004) to (.045, .007) in blade-local coordinates.
            val ridge=(.004f+(x+.098f)*(.003f/.143f))*scale.y
            val station=anvilTarget
            return BladeSpot(Point(station.x+base.x+cos(yaw).toFloat()*x*scale.x,
                base.y+lift+ridge+MARKER_CLEARANCE,station.z+base.z-sin(yaw).toFloat()*x*scale.x),lift)
        }
    }
}

private class BladeTriangle(val a:Point,val b:Point,val c:Point){
    private val ab=b-a
    private val ac=c-a
    private val normal=ab.cross(ac)
    private val determinant=ab.x*ac.z-ac.x*ab.z
    val x0=minOf(a.x,b.x,c.x)-.00001f
    val x1=maxOf(a.x,b.x,c.x)+.00001f
    val z0=minOf(a.z,b.z,c.z)-.00001f
    val z1=maxOf(a.z,b.z,c.z)+.00001f

    fun crossing(from:Point,to:Point):Float?{
        if((from.x<x0 && to.x<x0) || (from.x>x1 && to.x>x1) ||
            (from.z<z0 && to.z<z0) || (from.z>z1 && to.z>z1))return null
        val h0=(from-a).dot(normal)
        val h1=(to-a).dot(normal)
        if(h0<=0f || h1>0f)return null
        val t=h0/(h0-h1)
        val p=from+(to-from)*t-a
        val u=(p.x*ac.z-p.z*ac.x)/determinant
        val v=(ab.x*p.z-ab.z*p.x)/determinant
        return t.takeIf{u>=-.0001f && v>=-.0001f && u+v<=1.0001f}
    }
}

/** One downward stroke per lift; interpolate the crossing even if no sampled pose falls on the plane. */
internal class ForgeStroke {
    private var previous:HammerPose?=null
    private var sampled=0L
    // All debounce and scoring use the same instant on the sampled path. A render stall
    // cannot compress the separation of two distinct swings when the frames catch up.
    var contactAt=0L
        private set
    var interrupted=false
        private set
    private var approach:HammerPose?=null
    private var approachMs=0L
    private var lead:HammerPose?=null
    private var leadMs=0L
    private var leadSettled=false
    private var armedAt:Long?=null
    private var spent=false
    private var returnedLow=false
    val primed:Boolean get()=armedAt!=null && !spent
    val tracking:Boolean get()=previous!=null
    fun reset() { previous=null;lead=null;leadSettled=false;approach=null;armedAt=null;spent=false;returnedLow=false }
    fun consume() { armedAt=null;lead=null;leadSettled=false;approach=null;spent=true;returnedLow=false }

    /** A short tap can bottom out between two tracking ticks. Fit the local turn to three
     * observed face centres, only within those ticks and only close to the actual steel.
     * Verify the descending portion against the same mesh; no added strike volume. */
    private fun rebound(a:HammerPose,b:HammerPose,c:HammerPose,dt0:Long,dt1:Long,
                        plane:Float,spot:BladeSpot?,shape:Int):HammerImpact? {
        if(dt0 !in 5L..22L || dt1 !in 5L..22L || b.face.y-plane !in -.012f.. .014f)return null
        val ab=(b.face-a.face)*(1f/dt0)
        val bc=(c.face-b.face)*(1f/dt1)
        if(ab.y>-.00065f || bc.y<.00065f || minOf(ab.y,-bc.y)>-.0022f)return null
        val curve=(bc-ab)*(1f/(dt0+dt1))
        val tangent=ab+curve*dt0.toFloat()
        val t=-tangent.y/(2f*curve.y)
        if(t < -dt0.toFloat() || t>dt1.toFloat())return null
        val low=b.face+tangent*t+curve*(t*t)
        val correction=b.face.y-low.y
        if(correction !in .0001f.. .013f)return null
        val tilt=if(t<0f)a.rotation.blend(b.rotation,1f+t/dt0)
                 else b.rotation.blend(c.rotation,t/dt1)
        if(!a.headDescendsTo(b) || !c.headDescendsTo(b))return null
        val bottom=HammerPose.atFace(low,tilt,b.calibration)
        val hit=BladeSpot.trace(if(t<0f)a else b,bottom,spot,shape,measured=false) ?: return null
        val start=if(t<0f)-dt0.toFloat() else 0f
        contactAt=sampled-dt1+(start+(t-start)*hit.fraction).roundToLong()
        return hit
    }

    /** At lower sample rates the two closest poses can straddle the whole turn.
     * Estimate the inner arc only with a separate measured approach and exit.
     * Cubic Hermite interpolation between b and c uses those two edge velocities.
     * A contact still needs a down-facing face sweeping through a real blade triangle. */
    private fun shortArc(a:HammerPose,b:HammerPose,c:HammerPose,d:HammerPose,
                         l:Long,m:Long,r:Long,plane:Float,spot:BladeSpot?,shape:Int):HammerImpact?{
        if(l !in 6L..19L || m !in 7L..19L || r !in 6L..19L)return null
        if(!a.headDescendsTo(b) || !d.headDescendsTo(c))return null
        val p=b.face
        val q=c.face
        val y0=p.y-plane
        val y1=q.y-plane
        val closest=minOf(y0,y1)
        if(closest !in -.003f.. .027f || maxOf(y0,y1)>.054f)return null
        val ab=(p-a.face)*(1f/l)
        val cd=(d.face-q)*(1f/r)
        if(ab.y !in -.011f..-.0018f || cd.y !in .0018f.. .011f)return null
        // Reject a last-millimetre graze: even the two straight, unbraked edges
        // must predict a full sensor tick on the far side of the surface. Reserve
        // that time for slowing down and reversing before trusting a fitted arc.
        val reserve=m-y0/(-ab.y)-y1/cd.y
        if(reserve<7f || b.faceNormal.y>-.67f || c.faceNormal.y>-.67f)return null
        val delta=q-p
        if(delta.x*delta.x+delta.z*delta.z>.0016f)return null
        // The three measured intervals share rounded, millisecond timestamps. Test the
        // shallow arc: the inner interval can be 1 ms shorter while BOTH outer intervals
        // are 1 ms longer. This reduces the inferred dip most on short, fast turns.
        val incoming=ab*((m-1f)*l/(l+1f))
        val outgoing=cd*((m-1f)*r/(r+1f))
        val second=delta*3f-incoming*2f-outgoing
        val third=incoming+outgoing-delta*2f
        var lo=0f
        var hi=1f
        repeat(8){
            val t=(lo+hi)*.5f
            if(incoming.y+(2f*second.y+3f*third.y*t)*t<0f)lo=t else hi=t
        }
        val t=(lo+hi)*.5f
        if(t !in .16f.. .84f)return null
        val low=p+(incoming+(second+third*t)*t)*t
        if(closest-(low.y-plane) !in .0002f.. .027f)return null
        // A straight chord to the minimum cuts across diagonal swings and biases the
        // impact time late. Follow the descending half only, including the face tilt.
        var last=b
        for(i in 1..4){
            val u=t*i*.25f
            val face=p+(incoming+(second+third*u)*u)*u
            val next=HammerPose.atFace(face,b.rotation.blend(c.rotation,u),b.calibration)
            val hit=BladeSpot.trace(last,next,spot,shape,measured=false)
            if(hit!=null){
                contactAt=sampled-r-m+(t*m*(i-1+hit.fraction)*.25f).roundToLong()
                return hit
            }
            last=next
        }
        return null
    }

    /** A fast return to the same raised rest height can clip both outside velocities.
     * Only use this fallback with a measured pause before a, regular sampling and two
     * fast, near-vertical legs. A quintic Hermite turn with zero end acceleration has
     * midpoint (b+c)/2 + 5/32 * (incoming - outgoing) in sample units. Only trace to
     * that midpoint, never to a deeper off-centre minimum inferred from the fit. */
    private fun clippedTurn(a:HammerPose,b:HammerPose,c:HammerPose,d:HammerPose,
                            l:Long,m:Long,r:Long,plane:Float,spot:BladeSpot?,shape:Int):HammerImpact?{
        val shortest=minOf(l,m,r)
        if(shortest<6L || maxOf(l,m,r)>minOf(19L,shortest+1L))return null
        if(abs(a.face.y-d.face.y)>.003f || a.face.y-plane<.038f)return null
        if(!a.headDescendsTo(b) || !d.headDescendsTo(c))return null
        if(b.faceNormal.y>-.67f || c.faceNormal.y>-.67f)return null
        val p=b.face
        val q=c.face
        val fall=a.face-p
        val rise=d.face-q
        if(fall.y/l !in .0045f.. .011f || rise.y/r !in .0045f.. .011f)return null
        val span=q-p
        if(span.x*span.x+span.z*span.z>.0004f ||
            fall.x*fall.x+fall.z*fall.z>.0016f || rise.x*rise.x+rise.z*rise.z>.0016f)return null
        // Use the mean interval to suppress timestamp rounding. Bound the missing
        // sag by a*t²/8 (1.25 m/s per ms) and cap it at 30 mm even on a slow device.
        val dt=(l+m+r)/3f
        val sag=minOf((fall.y+rise.y)*(5f/32f),.00125f*dt*dt/8f,.030f)
        val mid=(p+q)*.5f-Point(0f,sag,0f)
        if(mid.y>(spot?.contact?.y ?: plane))return null
        val bottom=HammerPose.atFace(mid,b.rotation.blend(c.rotation,.5f),b.calibration)
        val hit=BladeSpot.trace(b,bottom,spot,shape,measured=false) ?: return null
        contactAt=sampled-r-m+(m*.5f*hit.fraction).roundToLong()
        return hit
    }

    /** Contact requires a real lift and the down-facing tool, including on a single 90/120 Hz tick. */
    fun update(pose:HammerPose,now:Long,spot:BladeSpot?,shape:Int=spot?.shape ?: -1):HammerImpact? {
        interrupted=false
        val anchor=anvilTarget
        val plane=spot?.center?.y ?: (BladeSpot.base.y+.006f)
        val point=pose.face
        val last=previous
        val elapsed=now-sampled
        if(last!=null && elapsed<=0L)return null
        if(!point.valid() || pose.calibration?.ready==false){reset();return null}
        previous=pose
        sampled=now
        val h=point.y-plane
        val overWork=kotlin.math.abs(point.x-anchor.x)<=.46f && kotlin.math.abs(point.z-anchor.z)<=.31f
        val lifted=overWork && h in .038f.. .46f
        val maxTravel=minOf(.46f,.026f+.0105f*elapsed.coerceIn(0L,96L))
        val jump=last?.let{pose.trackedOrigin-it.trackedOrigin}
        if(last==null || last.calibration!=pose.calibration || elapsed>96L || !pose.rotation.reachableFrom(last.rotation,elapsed) ||
            (jump!=null && jump.dot(jump)>maxTravel*maxTravel)){
            interrupted=last!=null
            lead=null
            leadSettled=false
            approach=null
            armedAt=if(lifted && !spent)now else null
            if(h<.018f)returnedLow=true
            return null
        }
        val before=approach
        val dt0=approachMs
        val start=lead
        val earlier=leadMs
        val settled=leadSettled
        leadSettled=start!=null && before!=null && earlier in 6L..19L && abs(start.face.y-before.face.y)<=.003f
        lead=before
        leadMs=dt0
        approach=last
        approachMs=elapsed
        val down=(last.face.y-point.y)*1000f/elapsed
        val ready=armedAt
        if(!spent && ready!=null && now-ready<=550 && down<-.65f && before!=null){
            val recovered=rebound(before,last,pose,dt0,elapsed,plane,spot,shape) ?: start?.let {
                shortArc(it,before,last,pose,earlier,dt0,elapsed,plane,spot,shape)
                    ?: if(settled)clippedTurn(it,before,last,pose,earlier,dt0,elapsed,plane,spot,shape) else null
            }
            if(recovered!=null){
                consume()
                returnedLow=!lifted
                if(lifted){spent=false;armedAt=now}
                return recovered
            }
        }
        if(h<.018f)returnedLow=true
        if(lifted){
            if(returnedLow){spent=false;returnedLow=false}
            if(!spent)armedAt=now
        }
        val raised=armedAt ?:return null
        if(now-raised>550){armedAt=null;return null}
        // Evaluate before discarding an endpoint outside the work zone. A fast diagonal
        // swing may enter and leave it in one interval. A lifted pose is already sufficient
        // evidence of intent, so no minimum dwell is imposed on the downswing.
        val hit=if(!spent && down>=.18f)BladeSpot.impact(last,pose,spot,shape) else null
        if(!overWork)armedAt=null
        if(hit==null)return null
        contactAt=now-elapsed+(elapsed*hit.fraction).roundToLong()
        consume()
        returnedLow=true
        return hit
    }
}
