package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A material per layer, animated by moving a single pre-built mesh around the anvil. */
internal enum class FireLayer(val tint:Int) {
    COALS(0xFF3521), TONGUES(0xFF8419), CORE(0xFFE357), WAKE(0xFF3465), UPDRAFT(0xFFF89B),
    WAVE(0xFFBE32), FLASH(0xFFFFD0), SPARKS(0xFF9E36)
}

internal data class FirePose(val radius:Float,val height:Float,val y:Float,val turn:Float)
internal data class ForgeFireFrame(val elapsed:Int,val left:Int,val ignition:Boolean) {
    private val t = elapsed / 1000f
    private val end = (1f - left/1050f).coerceIn(0f,1f)
    private val tighten = end*end*(3f-2f*end)
    private val breathe = sin(2f*PI.toFloat()*(1.16f*t+.65f*tighten))
    private val pulse = FrenzyRhythm.pulse(left)
    private val attack = if (ignition && elapsed in 0..440) sin(PI.toFloat()*elapsed/440f) else 0f
    private val swell = .96f + .19f*attack + .2f*pulse - .33f*tighten
    private val radius = 1f + .052f*attack - .048f*tighten + .022f*pulse

    fun pose(layer:FireLayer):FirePose? {
        return when(layer){
            FireLayer.COALS -> FirePose(radius+.013f*breathe,swell+.1f*breathe,.013f,2.5f*breathe)
            FireLayer.TONGUES -> FirePose(radius-.013f*breathe,swell+.16f*breathe,
                .015f,3.4f*sin(4.5f*t))
            FireLayer.CORE -> FirePose(radius+.01f*sin(10.7f*t),swell+.17f*sin(9.5f*t),
                .016f,2.6f*sin(4.5f*t+.83f))
            FireLayer.WAKE -> FirePose(radius+.018f*sin(6.1f*t),swell-.2f*breathe,
                .02f+.009f*sin(4.23f*t),-5.9f*sin(3.2f*t))
            FireLayer.UPDRAFT -> {
                val p=(elapsed%830)/830f
                // Let the flecks vanish between gusts so a looping rise never teleports a visible sprite.
                if(p<.035f || p>.965f)return null
                FirePose(radius+.085f*p,sin(PI.toFloat()*p),.022f+.115f*p*p,9f*p-4.5f)
            }
            FireLayer.WAVE -> {
                if(!ignition || elapsed>=540)return null
                val tail=1f-elapsed/540f
                FirePose(1.27f-.36f*tail*tail,.05f+1.14f*tail*tail,.018f,0f)
            }
            FireLayer.FLASH -> {
                if(!ignition || elapsed>=235)return null
                val p=elapsed/235f
                FirePose(.92f+.16f*p,.09f+1.04f*(1f-p),.032f+.019f*sin(p*PI.toFloat()),2.4f*p)
            }
            FireLayer.SPARKS -> {
                if(!ignition || elapsed>=660)return null
                val p=elapsed/660f
                FirePose(.87f+.36f*p,1.17f*(1f-p),.022f+.085f*4f*p*(1f-p),4.6f*p)
            }
        }
    }
}

/** Game time owns the effect. Interpolation only fills the gap between two 100 ms game ticks. */
internal class ForgeFireClock {
    private var observed=false
    private var previousStrike=0
    private var previousLeft=0
    private var sampleAt=0L
    private var ignition=false
    fun suspend(){observed=false;ignition=false}
    fun frame(visible:Boolean,remaining:Int,duration:Int,strike:Int,now:Long):ForgeFireFrame? {
        if(!visible || duration<=0){suspend();return null}
        val left=remaining.coerceIn(0,duration)
        if(!observed || previousLeft!=left || now<sampleAt)sampleAt=now
        if(left==0)ignition=false
        else if(!observed || previousLeft==0)ignition=observed && previousLeft==0 && strike>previousStrike
        observed=true
        previousStrike=strike
        previousLeft=left
        if(left==0)return null
        val displayLeft=(left-(now-sampleAt).coerceIn(0L,100L).toInt()).coerceAtLeast(1)
        return ForgeFireFrame(duration-displayLeft,displayLeft,ignition)
    }
}

/** Rounded rectangular orbits follow the footprint of the casting, leaving the steel deck clear. */
internal fun forgeFireGeometry(layer:FireLayer):FurnitureGeometry=FurnitureGeometry().apply {
    val skin=FurnitureSurface()
    surfaces[layer.tint]=skin
    fun face(points:List<Point>,inside:Point){
        val a=points[0]
        val normal=(points[1]-a).cross(points[2]-a)
        val outward=normal.dot(a-inside)>0f
        skin.face(if(outward)points else points.asReversed(),List(points.size){0f to 0f})
    }
    fun orbit(degrees:Float,y:Float,expand:Float=0f):Point{
        val angle=degrees*PI.toFloat()/180f
        val c=cos(angle)
        val s=sin(angle)
        val scale=1f/sqrt(sqrt(c*c*c*c+s*s*s*s))
        return Point(c*scale*(.311f+expand),y,s*scale*(.168f+expand*.76f))
    }
    // Keep the foreground lower beneath the floating signal and the countdown.
    fun clearance(degrees:Float):Float{
        val front=sin(degrees*PI.toFloat()/180f)
        return if(front>0f) 1.45f-1.02f*front*front*front*front else 1.45f-.47f*front
    }
    fun join(a:List<Point>,b:List<Point>,inside:Point){
        for(i in a.indices){
            val j=(i+1)%a.size
            face(listOf(a[i],a[j],b[j],b[i]),inside)
        }
    }
    fun ribbon(start:Float,arc:Float,height:Float,thick:Float,spread:Float,rise:Float=0f){
        val pieces=if(rise>0f)12 else 6
        var previous:List<Point>?=null
        for(i in 0..pieces){
            val u=i.toFloat()/pieces
            val taper=.08f+.92f*sin(PI.toFloat()*u)
            val a=start+u*arc
            val y=rise*u*clearance(a)
            val radius=spread+.37f*rise*u
            val ring=listOf(orbit(a,y,radius-thick*taper),orbit(a,y,radius+thick*taper),
                orbit(a,y+height*taper,radius))
            previous?.let{old->
                val inside=(old[0]+old[1]+old[2]+ring[0]+ring[1]+ring[2])*(1f/6f)
                join(old,ring,inside)
                if(i==1)face(old,inside)
                if(i==pieces)face(ring,inside)
            }
            previous=ring
        }
    }
    /** Lean to one side and then uncurl over a pointed shoulder. Cores move independently. */
    fun tongue(a:Float,height:Float,girth:Float,rake:Float,spread:Float) {
        val radial=orbit(a,0f).unit()!!
        val tangent=Point(-radial.z,0f,radial.x)
        val start=orbit(a,0f,spread)
        val belly=orbit(a+rake*.18f,height*.27f,spread+.009f)
        val bend=orbit(a+rake*.75f,height*.68f,spread+.015f)
        val tip=orbit(a+rake*.55f,height,spread+.024f)
        fun ring(at:Point,r:Float)=listOf(at+tangent*r,at+radial*(r*.61f),at-tangent*r,at-radial*(r*.61f))
        val low=ring(belly,girth)
        val high=ring(bend,.48f*girth)
        join(low,high,(belly+bend)*.5f)
        for(j in low.indices){
            val k=(j+1)%low.size
            face(listOf(start,low[j],low[k]),belly)
            face(listOf(high[k],high[j],tip),bend)
        }
    }
    fun dart(base:Point,tip:Point,girth:Float){
        val along=(tip-base).unit() ?:return
        val right=along.cross(base.copy(y=0f)).unit() ?:return
        val across=right.cross(along)*girth
        val midpoint=base+(tip-base)*.29f
        val bevel=right*(girth*.74f)
        val waist=listOf(midpoint+across,midpoint+bevel,midpoint-across,midpoint-bevel)
        for(j in waist.indices){
            val k=(j+1)%waist.size
            face(listOf(base,waist[j],waist[k]),midpoint)
            face(listOf(waist[k],waist[j],tip),midpoint)
        }
    }
    when(layer){
        FireLayer.COALS -> repeat(10){ i ->
            ribbon(i*36f+2f,34f,.023f+(i%3)*.004f,.008f,-.003f)
        }
        FireLayer.TONGUES, FireLayer.CORE -> repeat(20){ i ->
            val a=i*18f+2f
            val height=(.056f+(i*7%9)*.0057f)*clearance(a)
            val width=.014f+(i%3)*.0024f
            val rake=7.3f+(i%3)*1.7f
            if(layer==FireLayer.CORE) tongue(a+1.2f,height*.69f,width*.64f,rake*.86f,.008f)
            else tongue(a,height,width,rake,-.003f)
        }
        FireLayer.WAKE -> repeat(4){ i ->
            ribbon(i*90f+82f,-74f,.011f,.0041f,.017f,.095f)
            ribbon(i*90f+60f,-43f,.005f,.0025f,.027f,.051f)
        }
        FireLayer.UPDRAFT -> repeat(21){ i ->
            val a=i*(360f/21f)+(i%3)*4f
            val spread=.009f+.006f*(i*7%5)
            val y=.005f+.007f*(i*5%7)
            dart(orbit(a,y,spread),orbit(a+1.3f,y+.012f+(i%3)*.004f,spread+.003f),.0029f)
        }
        FireLayer.WAVE -> repeat(8){ i ->
            ribbon(i*45f+2f,41f,.041f,.0048f,0f)
        }
        FireLayer.FLASH -> repeat(16){ i ->
            val a=i*22.5f+4f
            val even=i%2==0
            val lift=if(even).115f else .076f
            dart(orbit(a,0f,-.018f),orbit(a+1.5f,lift*clearance(a),if(even).092f else .055f),
                if(even).009f else .005f)
        }
        FireLayer.SPARKS -> repeat(25){ i ->
            val a=i*(360f/25f)+(i%3)*3.5f
            val spread=-.048f+.011f*(i*5%8)
            val y=.004f+.006f*(i*3%7)
            dart(orbit(a,y,spread),orbit(a+1.6f,y+.018f+(i%4)*.004f,spread+.028f),.003f+(i%2)*.001f)
        }
    }
}
