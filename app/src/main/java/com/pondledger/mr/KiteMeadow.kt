package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.exp

/** A bowed swallow, painted on both sides. Local +Z is the painted front facing the terrace.
 * The paper panels and battens use the same stations; the tail anchors are the outer tips. */
internal object KiteMeadow {
    const val BLUE=0x103159
    const val TEAL=0x00B79E
    const val RUBY=0xE62249
    const val GOLD=0xFFBF31
    const val CREAM=0xFFF3C7
    const val PINK=0xFF6890
    const val BAMBOO=0x965B3C
    const val BRASS=0xF6AF38
    const val LINK=.314f
    val pivot=Point(0f,4.12f,-7.48f)
    val spool=Point(0f,1.06f,-4.405f)
    fun tip(side:Float)=Point(.84f*side,-.96f,-.096f)
    private fun FurnitureGeometry.fabric(rgb:Int,vararg corners:Point){
        val face=surfaces.getOrPut(rgb){FurnitureSurface()}
        face.face(corners.toList())
        face.face(corners.reversed())
    }
    private fun FurnitureGeometry.oval(p:Point,w:Float,h:Float,ink:Int,angle:Double=0.0,n:Int=16){
        val u=Point(cos(angle).toFloat(),sin(angle).toFloat(),0f)
        val v=Point(-u.y,u.x,0f)
        fabric(ink,*Array(n){i->
            val a=i*PI*2/n
            p+u*(cos(a).toFloat()*w)+v*(sin(a).toFloat()*h)
        })
    }
    private val reach=floatArrayOf(.06f,.36f,.72f,1.08f,1.45f,1.76f,1.98f)
    private val high=floatArrayOf(.39f,.60f,.74f,.81f,.89f,1.04f,1.24f)
    private val low=floatArrayOf(-.16f,-.12f,-.07f,.006f,.202f,.562f,1.24f)
    private fun wing(side:Float,i:Int,t:Float,front:Float=0f)=
        Point(side*reach[i],low[i]+(high[i]-low[i])*t,front-.062f*reach[i]*reach[i]+.038f*t)
    fun paper()=FurnitureGeometry().apply {
        for(side in listOf(-1f,1f)){
            for(i in 0 until reach.lastIndex){
                fun p(t:Float)=wing(side,i,t)
                fun q(t:Float)=wing(side,i+1,t)
                fun stripe(a:Float,b:Float,ink:Int){
                    if(i==reach.lastIndex-1)fabric(ink,p(a),q(.5f),p(b))
                    else fabric(ink,p(a),q(a),q(b),p(b))
                }
                stripe(.91f,1f,BLUE)
                stripe(.83f,.91f,GOLD)
                stripe(.43f,.83f,if(i==0 || i==5)RUBY else TEAL)
                stripe(.12f,.43f,if(i%2==1)BLUE else RUBY)
                stripe(0f,.12f,CREAM)
                if(i in 1..4){
                    val bottom=wing(side,i,.18f,.013f)
                    val other=wing(side,i+1,.43f,.013f)
                    val peak=wing(side,i,.84f,.013f)
                    val a=wing(side,i,.50f,.013f)
                    fabric(GOLD,bottom,other,peak,a)
                    fabric(BLUE,a,other,wing(side,i+1,.55f,.015f))
                }
            }
            // Split swallow tail. Both broad outer feathers connect back at the keel.
            val start=Point(side*.29f,-.052f,.022f)
            val root=Point(0f,-.36f,.02f)
            val top=Point(0f,.05f,.04f)
            val bend=Point(side*.69f,-.51f,-.042f)
            val end=tip(side)
            fabric(BLUE,top,start,bend,root)
            fabric(BLUE,root,bend,end)
            val offset=Point(0f,0f,.012f)
            fabric(TEAL,root+offset,start+offset,bend+offset)
            fabric(RUBY,root+offset,bend+offset,end+offset)
            fabric(GOLD,start+offset*2f,(bend+root)*.5f+offset*2f,end+offset*2f)
            // Scalloped plum blossoms, placed around the span's shallow camber.
            for((x,y,r) in listOf(Triple(.53f,.37f,.147f),Triple(1.21f,.51f,.123f))){
                val p=Point(side*x,y,.087f-.062f*x*x)
                for(j in 0..4){
                    val a=2*PI*j/5+PI/2
                    val ctr=p+Point(cos(a).toFloat()*.56f*r,sin(a).toFloat()*.56f*r,j*.0007f)
                    oval(ctr,r*.54f,r*.38f,CREAM,a,9)
                }
                oval(p+Point(0f,0f,.008f),r*.315f,r*.315f,RUBY)
            }
        }
        oval(Point(0f,.025f,.113f),.275f,.462f,BLUE)
        oval(Point(0f,-.016f,.125f),.218f,.355f,CREAM)
        oval(Point(0f,.124f,.139f),.193f,.167f,RUBY)
        oval(Point(0f,.435f,.147f),.324f,.286f,BLUE)
        for(d in listOf(-1f,1f)){
            oval(Point(d*.148f,.46f,.159f),.115f,.131f,GOLD)
            oval(Point(d*.148f,.46f,.169f),.089f,.098f,CREAM)
            oval(Point(d*.132f,.444f,.178f),.056f,.068f,BLUE)
            oval(Point(d*.119f,.478f,.185f),.018f,.020f,CREAM)
        }
        fabric(GOLD,Point(0f,.213f,.187f),Point(-.109f,.355f,.183f),Point(0f,.326f,.28f))
        fabric(RUBY,Point(0f,.213f,.187f),Point(0f,.326f,.28f),Point(.109f,.355f,.183f))
        oval(Point(0f,-.112f,.159f),.115f,.114f,TEAL)
        oval(Point(0f,-.112f,.168f),.073f,.073f,GOLD)
    }

    fun frame()=FurnitureGeometry().apply {
        strut(Point(0f,-.41f,-.025f),Point(0f,.66f,.046f),.045f,.055f,BAMBOO)
        for(d in listOf(-1f,1f)){
            for(i in 0 until reach.lastIndex){
                for(t in listOf(.05f,.93f)){
                    val a=wing(d,i,t,-.012f)
                    val b=wing(d,i+1,t,-.012f)
                    strut(a,b,.023f,.03f,if(t<.5f)BAMBOO else BRASS,.003f)
                }
            }
            strut(Point(0f,.02f,-.02f),tip(d),.037f,.037f,BAMBOO)
            val fastening=tip(d)
            rail(fastening.x,fastening.y,fastening.z,.142f,.039f,BRASS,12)
            strut(Point(d*.04f,.33f,.078f),wing(d,4,.75f,-.05f),.03f,.034f,BAMBOO)
            strut(Point(d*.52f,.22f,.04f),Point(0f,0f,.263f),.009f,.009f,BRASS,.001f)
        }
    }

    fun silk(left:Boolean)=FurnitureGeometry().apply{
        val ink=if(left)RUBY else TEAL
        fun p(x:Float,y:Float)=Point(x,-LINK*y,.018f*sin(y*PI).toFloat())
        for(i in 0..2){
            val a=i/3f
            val b=(i+1)/3f
            fabric(ink,p(-.054f,a),p(-.054f,b),p(.054f,b),p(.054f,a))
            fabric(GOLD,p(-.054f,a),p(-.067f,a),p(-.067f,b),p(-.054f,b))
            fabric(GOLD,p(.054f,a),p(.067f,a),p(.067f,b),p(.054f,b))
        }
        rail(0f,-.004f,0f,.132f,.013f,GOLD,8)
        val glint=Point(0f,-LINK*.50f,.024f)
        oval(glint,.029f,.042f,CREAM,PI/4,4)
    }
    fun bell()=FurnitureGeometry().apply {
        fun point(i:Int,y:Float,r:Float)=Point(r*cos(i*PI/6).toFloat(),y,r*sin(i*PI/6).toFloat())
        val profile=listOf(.01f to .016f,-.042f to .058f,-.098f to .088f,-.112f to .098f)
        for((a,b) in profile.zipWithNext())for(i in 0..11){
            fabric(if(b.first<-.10f)CREAM else GOLD,point(i,a.first,a.second),point(i+1,a.first,a.second),
                point(i+1,b.first,b.second),point(i,b.first,b.second))
        }
        block(0f,-.132f,0f,.045f,.06f,.045f,RUBY,.012f)
    }
    fun post()=FurnitureGeometry().apply{
        block(0f,-.531f,0f,.121f,1.07f,.144f,BAMBOO,.01f)
        rail(0f,-.043f,0f,.32f,.087f,BRASS,16)
        for(d in listOf(-1f,1f))rail(.143f*d,-.043f,0f,.04f,.14f,BAMBOO,14)
    }
    fun line()=FurnitureGeometry().apply{
        val c=Point(0f,.48f,.054f)
        strut(Point(0f,0f,0f),c,.008f,.009f,CREAM,.001f)
        strut(c,Point(0f,1f,0f),.008f,.009f,CREAM,.001f)
    }
}

/** The velocity is damped independently of render cadence and never moves the camera. */
internal class KiteFlight {
    private var at=0L
    private var gust=0f
    private var lean=0f
    private var travel=0f
    var phase=0.0
        private set
    var bank=0f
        private set
    var cross=0f
        private set
    var climb=0f
        private set
    fun touch(x:Float,precise:Boolean){
        lean=((x-.013f)/.135f).coerceIn(-1f,1f)
        gust=(gust+if(precise).63f else .27f).coerceAtMost(1f)
    }
    fun update(now:Long,quiet:Boolean,photo:Boolean,chain:Int){
        val dt=if(at==0L)0f else (now-at).coerceIn(0L,100L)*.001f
        at=now
        if(quiet || photo){
            gust=0f;lean=0f;travel=0f;cross=0f
            bank=if(photo)6f else 0f
            climb=if(photo).18f else 0f
            return
        }
        phase=(phase+dt*(.67+gust*.34))%(PI*2)
        travel+=(lean-travel)*(1-exp(-dt*3.6f))
        lean*=exp(-dt*.61f)
        gust*=exp(-dt*1.13f)
        bank=-travel*11f+3.1f*cos(phase).toFloat()
        cross=.77f*sin(phase).toFloat()+travel*1.02f
        val target=.124f*sin(2*phase).toFloat()+gust*.33f+chain.coerceIn(0,4)*.093f
        climb+=(target-climb)*(1-exp(-dt*4.6f))
    }
}
