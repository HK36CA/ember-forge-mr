package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The whale points towards local -X. Shoulder, wrist and caudal joints are in metres.
 * The dark mantle and ivory pleats meet at the same lower-jaw seam. */
internal object CloudWhale{
    private const val BLUE=0x335CFF
    private const val BACK=0x462099
    private const val BAND=0x02D0F8
    private const val BELLY=0xFFF4DC
    private const val FOLD=0x8AC7EF
    private const val EYE=0x110D30
    private const val GOLD=0xFFB726
    private const val SUN=0xFFE368
    private const val FOAM=0xAEFFFF
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,BLUE to ForgeFinish.CLOUD_INLAY)
    val tail=Point(1.08f,.014f,0f)
    val flukes=Point(.697f,.118f,0f)
    fun shoulder(side:Int)=Point(-.61f,-.132f,.493f*side)
    val palette=listOf(0xFB551B,0x19EBFF,0x69FF43,0xFF52E2)

    private fun FurnitureGeometry.skin(rgb:Int)=surfaces.getOrPut(rgb){FurnitureSurface()}
    private fun FurnitureGeometry.link(a:List<Point>,b:List<Point>,color:(Int)->Int){
        for(i in a.indices){
            val j=(i+1)%a.size
            skin(color(i)).face(listOf(a[i],a[j],b[j],b[i]))
        }
    }
    private fun FurnitureGeometry.cord(a:Point,b:Point,r:Float,s:Float,c:Int,n:Int=6){
        val axis=(b-a).unit() ?:return
        val u=axis.cross(if(abs(axis.z)<.9f)Point(0f,0f,1f) else Point(1f,0f,0f)).unit() ?:return
        val v=axis.cross(u)
        val edge=List(n){i->u*cos(i*2*PI/n).toFloat()+v*sin(i*2*PI/n).toFloat()}
        val lo=edge.map{a+it*r}
        val hi=edge.map{b+it*s}
        if(c==BLUE){
            for(i in 0 until n){
                val k=(i+1)%n
                val l=i.toFloat()/n
                val h=(i+1f)/n
                skin(c).face(listOf(lo[i],lo[k],hi[k],hi[i]),listOf(l to 1f,h to 1f,h to 0f,l to 0f))
            }
        }else link(lo,hi){c}
        skin(c).face(lo.asReversed())
        skin(c).face(hi)
    }
    private fun FurnitureGeometry.bead(at:Point,x:Float,y:Float,z:Float,c:Int,n:Int=12){
        var prev=emptyList<Point>()
        val rings=if(n<8)3 else 7
        for(j in 1 until rings){
            val a=PI*j/rings
            val r=sin(a).toFloat()
            val row=List(n){i->val t=2*PI*i/n
                at+Point(x*r*cos(t).toFloat(),y*r*sin(t).toFloat(),-z*cos(a).toFloat())}
            if(prev.isNotEmpty())link(prev,row){c}
            val skin=skin(c)
            for(i in row.indices){
                val k=(i+1)%n
                if(j==1)skin.face(listOf(at-Point(0f,0f,z),row[k],row[i]))
                if(j==rings-1)skin.face(listOf(at+Point(0f,0f,z),row[i],row[k]))
            }
            prev=row
        }
    }
    private data class Station(val x:Float,val y:Float,val height:Float,val width:Float){
        fun at(a:Double,offset:Float=0f)=Point(x,y+(height+offset)*cos(a).toFloat(),(width+offset)*sin(a).toFloat())
    }
    private val ribs=listOf(
        Station(-1.961f,.022f,.047f,.077f),Station(-1.918f,.019f,.17f,.25f),
        Station(-1.81f,.008f,.306f,.39f),Station(-1.66f,.002f,.412f,.49f),
        Station(-1.455f,.002f,.518f,.57f),Station(-1.22f,.008f,.591f,.616f),
        Station(-.96f,.009f,.634f,.641f),Station(-.675f,.01f,.637f,.648f),
        Station(-.37f,.026f,.622f,.615f),Station(-.06f,.03f,.572f,.554f),
        Station(.28f,.036f,.49f,.483f),Station(.56f,.016f,.39f,.395f),
        Station(.87f,.004f,.296f,.306f),Station(1.12f,.014f,.232f,.235f)
    )
    private fun FurnitureGeometry.loft(steps:List<Station>){
        val n=36
        fun ring(s:Station)=List(n){s.at(2*PI*it/n)}
        val rows=steps.map(::ring)
        // One continuous strip for the painted mantle. The UV seam sits inside the throat.
        for((a,b)in rows.zipWithNext())for(i in a.indices){
            val j=(i+1)%n
            val c=when(minOf(i,n-1-i)){
                in 0..7->BLUE
                in 8..10->BAND
                else->BELLY
            }
            val p=listOf(a[i],a[j],b[j],b[i])
            if(c!=BLUE)skin(c).face(p) else{
                val v=(if(i<18)i else i-n)/16f+.5f
                val u=.06f+(a[i].x-steps.first().x)*.283f
                val w=.06f+(b[i].x-steps.first().x)*.283f
                skin(c).face(p,listOf(u to v,u to v+.0625f,w to v+.0625f,w to v))
            }
        }
        skin(BAND).face(rows.first().asReversed())
        skin(BELLY).face(rows.last())
    }

    // The lip follows the tapered head. The throat grooves converge at the two ends.
    fun body()=FurnitureGeometry().apply{
        loft(ribs)
        for((i,pair) in ribs.take(11).zipWithNext().withIndex()){
            val (a,b)=pair
            for(j in -6..6){
                val rad=PI+j*.157
                val size=if(abs(j)==6).013f else .006f
                cord(a.at(rad,.002f),b.at(rad,.002f),size,size,if(abs(j)==6)BAND else FOLD,4)
            }
            for(side in listOf(-1,1)){
                val a0=side*(1.62+.255*sin(i*.424))
                val a1=side*(1.62+.255*sin((i+1)*.424))
                if(i<5)cord(a.at(a0,.009f),b.at(a1,.009f),.013f,if(i==4).004f else .013f,EYE)
            }
        }
        for(side in listOf(-1,1)){
            val eye=Point(-1.22f,-.010f,side*.61f)
            bead(eye,.126f,.122f,.048f,GOLD,20)
            bead(eye+Point(0f,0f,side*.026f),.099f,.098f,.054f,EYE,18)
            bead(eye+Point(-.01f,.008f,.060f*side),.066f,.070f,.029f,BAND)
            bead(eye+Point(-.018f,.016f,.071f*side),.051f,.054f,.032f,EYE)
            bead(eye+Point(-.041f,.035f,.098f*side),.022f,.023f,.012f,BELLY,8)
            // Swept dorsal pennant.
            for(j in 0..1){
                val a=Point(.08f+.33f*j,.508f-.096f*j,side*.082f)
                val b=Point(.62f+.16f*j,.398f-.089f*j,side*.054f)
                val c=Point(.52f+.145f*j,.825f-.164f*j,0f)
                val d=Point(.36f+.20f*j,.556f-.108f*j,side*.099f)
                val front=listOf(a,b,d)
                val tip=listOf(a,d,c)
                skin(BLUE).face(if(side>0)front else front.reversed())
                skin(BACK).face(if(side>0)tip else tip.reversed())
                cord(a,c,.022f,.008f,GOLD)
                cord(c,d,.008f,.024f,BAND)
            }
        }
        // A ceremonial collar on the mantle.
        for(j in 1..2){
            val s=ribs[6+j]
            for(i in -7..6)cord(s.at(i*.19,.005f),s.at((i+1)*.19,.005f),.013f,.013f,GOLD)
            for(side in listOf(-1,1))bead(s.at(side*1.33,.012f),.042f,.069f,.029f,SUN,8)
        }
    }
    fun markings()=FurnitureGeometry().apply{
        for(side in listOf(-1,1)){
            for(i in 2..12)for(j in 0..2){
                val a=(.52+j*.376+.14*sin(i*1.3+j*4.1))*side
                val p=ribs[i].at(a,.004f)
                val radius=if(j==1 && i%3==0).038f else .017f
                bead(p,radius*.82f,radius,radius,if(j==1)SUN else FOAM,6)
            }
            val jewel=ribs[8].at(side*1.14,.014f)
            bead(jewel,.049f,.108f,.052f,SUN,6)
            bead(jewel+Point(0f,0f,side*.026f),.073f,.036f,.026f,FOAM,6)
        }
    }
    fun tailStock()=FurnitureGeometry().apply{
        loft(listOf(Station(-.145f,0f,.20f,.209f),Station(.024f,0f,.23f,.234f),
            Station(.192f,.024f,.187f,.184f),Station(.396f,.064f,.14f,.141f),
            Station(.6f,.107f,.116f,.12f),Station(.754f,.129f,.083f,.123f)))
        cord(Point(.443f,.074f,0f),Point(.493f,.085f,0f),.146f,.142f,GOLD,18)
    }
    private data class Ray(val x:Float,val y:Float,val z:Float,val chord:Float,val depth:Float)
    private fun FurnitureGeometry.blade(side:Int,rows:List<Ray>){
        fun ring(row:Ray)=List(12){i->
            val a=i*PI/6
            Point(row.x+row.chord*cos(a).toFloat(),row.y+row.depth*sin(a).toFloat(),side*row.z)
        }
        val layers=rows.map(::ring)
        for((i,pair)in layers.zipWithNext().withIndex()){
            val (a,b)=pair
            fun tint(n:Int)=when{
                i==layers.size-2 || n==5 || n==6->GOLD
                n==0 || n==11->BAND
                n<5->if(i%3==1)BACK else BAND
                else->BELLY
            }
            if(side>0)link(a,b,::tint) else link(b,a,::tint)
        }
        skin(BLUE).face(if(side>0)layers.first().asReversed() else layers.first())
        skin(GOLD).face(if(side>0)layers.last() else layers.last().asReversed())
    }

    fun flukePair()=FurnitureGeometry().apply{
        for(d in listOf(-1,1))blade(d,listOf(
            Ray(.066f,0f,0f,.154f,.098f),Ray(.104f,.015f,.136f,.225f,.092f),
            Ray(.194f,.037f,.326f,.235f,.087f),Ray(.307f,.084f,.542f,.195f,.061f),
            Ray(.412f,.151f,.68f,.12f,.037f),Ray(.512f,.222f,.792f,.053f,.022f),
            Ray(.585f,.246f,.835f,.007f,.008f)))
    }
    fun flipper(d:Int)=FurnitureGeometry().apply{
        blade(d,listOf(Ray(0f,0f,-.086f,.185f,.088f),Ray(.012f,-.041f,.136f,.212f,.108f),
            Ray(.117f,-.122f,.376f,.233f,.094f),Ray(.282f,-.195f,.598f,.234f,.073f),
            Ray(.51f,-.274f,.824f,.171f,.055f),Ray(.736f,-.328f,.98f,.113f,.04f),
            Ray(.905f,-.304f,1.052f,.052f,.024f),Ray(.98f,-.279f,1.088f,.012f,.009f)))
    }

    // Left and right brass astrolabes frame the whale. Seven sockets on each rim.
    fun socket(i:Int):Point{
        val a=PI*.5-2*PI*i/7
        return Point(.646f*cos(a).toFloat(),2.19f+.646f*sin(a).toFloat(),.055f)
    }
    fun portal()=FurnitureGeometry().apply{
        fun post(y:Float,r:Float,y2:Float,r2:Float,c:Int)=
            cord(Point(0f,y,0f),Point(0f,y2,0f),r,r2,c,10)
        post(0f,.266f,.163f,.246f,BACK)
        post(.164f,.261f,.233f,.269f,GOLD)
        post(.233f,.218f,1.317f,.105f,BLUE)
        post(1.302f,.15f,1.415f,.243f,GOLD)
        post(1.41f,.191f,1.602f,.088f,BAND)
        fun arc(a:Double,r:Float,z:Float)=Point(cos(a).toFloat()*r,2.19f+sin(a).toFloat()*r,z)
        for(i in 0 until 42){
            val a=i*PI/21
            val b=(i+1)*PI/21
            cord(arc(a,.632f,0f),arc(b,.632f,0f),.034f,.034f,GOLD)
            cord(arc(a,.767f,-.04f),arc(b,.767f,-.04f),.013f,.013f,GOLD)
            if(i%3==0)cord(arc(a,.626f,0f),arc(a,.812f,-.048f),.026f,.009f,BAND)
        }
        for(i in 0..6){
            val p=socket(i)-Point(0f,0f,.043f)
            bead(p,.119f,.119f,.067f,GOLD,10)
            bead(p+Point(0f,0f,.036f),.098f,.098f,.043f,EYE,10)
        }
        for(d in listOf(-1f,1f)){
            val p=Point(0f,1.11f,0f)
            val q=Point(.457f*d,1.40f,0f)
            cord(p,q,.060f,.044f,BLUE)
            cord(q,Point(.645f*d,1.85f,0f),.041f,.007f,GOLD)
        }
    }
}
