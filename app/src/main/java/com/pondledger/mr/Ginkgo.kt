package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Geometry in metres. All animals face local +X. The skull pivots where it meets the neck. */
internal object Ginkgo{
    const val GOLD=0xF6BC48
    const val BARK=0x76412A
    const val TEAL=0x12857C
    const val BRONZE=0xB45625
    const val WHITE=0xFFF1D2
    const val EYE=0x201326
    const val BASE=0x18345B
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,BARK to ForgeFinish.HICKORY,
        BRONZE to ForgeFinish.COPPER,TEAL to ForgeFinish.JADE,BASE to ForgeFinish.LAPIS)
    val colors=listOf(0xFF4421,0x20FFF9,0xC5FF2A,0xFC44FF)
    val joint=Point(.411f,1.183f,0f)
    private fun FurnitureGeometry.skin(c:Int)=surfaces.getOrPut(c){FurnitureSurface()}
    private fun FurnitureGeometry.join(c:Int,lo:List<Point>,hi:List<Point>){
        val s=skin(c)
        for(i in lo.indices){
            val j=(i+1)%lo.size
            s.face(listOf(lo[i],lo[j],hi[j],hi[i]),listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f))
        }
    }
    private fun FurnitureGeometry.stem(a:Point,b:Point,r:Float,t:Float,c:Int,n:Int=7){
        val w=(b-a).unit() ?:return
        val u=w.cross(if(abs(w.z)<.89f)Point(0f,0f,1f) else Point(1f,0f,0f)).unit() ?:return
        val v=w.cross(u)
        val ring=List(n){i->val f=i*2*PI/n;u*cos(f).toFloat()+v*sin(f).toFloat()}
        val lo=ring.map{a+it*r}
        val hi=ring.map{b+it*t}
        join(c,lo,hi)
        skin(c).face(lo.asReversed())
        skin(c).face(hi)
    }
    private fun FurnitureGeometry.oval(p:Point,x:Float,y:Float,z:Float,c:Int,n:Int=9,m:Int=6){
        val layers=List(m-1){j->
            val theta=(j+1)*PI/m
            val r=sin(theta).toFloat()
            List(n){i->
                val a=(i+.5*(j%2))*2*PI/n
                p+Point(x*r*cos(a).toFloat(),-y*cos(theta).toFloat(),-z*r*sin(a).toFloat())
            }
        }
        val s=skin(c)
        for(i in 0 until n){
            val j=(i+1)%n
            s.face(listOf(p-Point(0f,y,0f),layers.first()[j],layers.first()[i]))
            s.face(listOf(p+Point(0f,y,0f),layers.last()[i],layers.last()[j]))
        }
        for((a,b)in layers.zipWithNext())join(c,a,b)
    }
    fun deer()=FurnitureGeometry().apply{
        oval(Point(-.026f,.691f,0f),.461f,.207f,.145f,WHITE,14,8)
        oval(Point(.248f,.728f,0f),.187f,.217f,.155f,WHITE)
        oval(Point(-.319f,.708f,0f),.186f,.223f,.167f,WHITE)
        stem(Point(-.433f,.749f,0f),Point(-.588f,.84f,0f),.065f,.019f,GOLD)
        stem(Point(.227f,.745f,0f),joint,.167f,.087f,WHITE,12)
        stem(Point(.351f,1.007f,0f),Point(.363f,1.049f,0f),.128f,.12f,TEAL,12)
        stem(Point(.366f,1.045f,0f),Point(.371f,1.067f,0f),.125f,.117f,GOLD,12)
        stem(Point(.471f,1.006f,0f),Point(.493f,.93f,0f),.006f,.006f,GOLD)
        oval(Point(.493f,.915f,0f),.032f,.037f,.033f,GOLD)
        for(d in listOf(-1f,1f)){
            for(back in listOf(false,true)){
                val x=if(back)-.308f else .258f
                val z=d*.091f
                val top=Point(x,.68f,z)
                val knee=Point(x+(if(back).065f else -.024f)+.031f*d,.426f,z*1.1f)
                val ankle=Point(x+(if(back)-.066f else -.012f)+.052f*d,.237f,z*1.23f)
                val foot=Point(ankle.x+.015f,.078f,z*1.29f)
                stem(top,knee,if(back).115f else .08f,.047f,WHITE)
                stem(knee,ankle,.049f,.031f,WHITE)
                stem(ankle,foot,.034f,.022f,WHITE)
                stem(foot,foot+Point(0f,.041f,0f),.028f,.032f,GOLD)
                stem(foot+Point(.018f,-.078f,0f),foot,.049f,.027f,EYE)
            }
            for(i in 0..5){
                val x= -.344f+.091f*i
                val y=.755f+.036f*sin(i*2f)
                val z=d*(if(i<2).14f else .133f)
                oval(Point(x,y,z),.024f,.024f,.016f,GOLD,5,4)
            }
        }
    }

    fun head()=FurnitureGeometry().apply{
        oval(Point(.062f,.033f,0f),.151f,.129f,.104f,WHITE,12,8)
        stem(Point(.115f,.026f,0f),Point(.267f,-.038f,0f),.098f,.053f,WHITE,10)
        oval(Point(.268f,-.039f,0f),.036f,.039f,.056f,EYE)
        oval(Point(.178f,.113f,0f),.022f,.049f,.024f,TEAL)
        for(d in listOf(-1f,1f)){
            val iris=Point(.129f,.053f,.094f*d)
            oval(iris,.033f,.032f,.023f,EYE)
            oval(iris+Point(.009f,.011f,d*.018f),.011f,.011f,.008f,0xFFFFFF,6,4)
            val base=Point(-.016f,.099f,.061f*d)
            val peak=Point(-.141f,.226f,.205f*d)
            val ear=base*.52f+peak*.48f
            stem(base,ear,.026f,.054f,WHITE)
            stem(ear,peak,.054f,.008f,WHITE)
            stem(ear+Point(.028f,0f,.027f*d),peak,.032f,.002f,0xFC9A77)
            val root=Point(.012f,.109f,.053f*d)
            val low=Point(.018f,.241f,.093f*d)
            val bend=Point(-.091f,.365f,.157f*d)
            val end=Point(-.221f,.404f,.224f*d)
            stem(root,low,.035f,.024f,GOLD)
            stem(low,bend,.026f,.023f,GOLD)
            stem(bend,end,.022f,.014f,GOLD)
            stem(end,Point(-.238f,.516f,.245f*d),.015f,.003f,GOLD)
            stem(bend,Point(-.057f,.525f,.209f*d),.021f,.003f,GOLD)
            stem(low,Point(.122f,.338f,.128f*d),.018f,.011f,GOLD)
            stem(Point(.122f,.338f,.128f*d),Point(.135f,.411f,.146f*d),.012f,.003f,GOLD)
            stem(end,Point(-.326f,.462f,.237f*d),.012f,.003f,GOLD)
            oval(bend,.032f,.032f,.032f,TEAL,7,5)
        }
    }

    fun perch()=FurnitureGeometry().apply{
        block(0f,.059f,0f,1.38f,.117f,.81f,BASE,.036f)
        block(0f,.15f,0f,1.28f,.072f,.72f,GOLD,.017f)
        block(0f,.288f,0f,1.19f,.204f,.677f,TEAL,.023f)
        block(0f,.41f,0f,1.29f,.04f,.735f,GOLD,.009f)
        block(0f,.455f,0f,1.368f,.05f,.795f,BASE,.013f)
        for(i in -3..3)for(d in listOf(-1f,1f)){
            oval(Point(.155f*i,.283f,d*.341f),.034f,.07f,.022f,GOLD,6,4)
        }
    }
    private val autumn=listOf(0xFFB000,0xFFDA25,0xFC7023,0xFFE965,0xF5881D)
    private fun FurnitureGeometry.leaf(anchor:Point,tip:Point,tint:Int,tilt:Float){
        val s=skin(tint)
        val up=tip-anchor
        val len=kotlin.math.sqrt(up.dot(up))
        val cross=up.cross(Point(sin(tilt),.23f,cos(tilt))).unit() ?:return
        val fold=up.cross(cross)*.11f
        val mid=anchor+up*.17f
        val edge=List(9){i->
            val theta=(i-4)*.227f
            val r=if(i==4).80f else if(i%2==0)1f else .943f
            mid+up*(.82f*r*cos(theta))+cross*(r*len*.74f*sin(theta))+fold*if(i%2==0)1f else .12f
        }
        for((l,r)in edge.zipWithNext()){
            s.face(listOf(anchor,l,r))
            s.face(listOf(anchor,r,l))
        }
    }
    fun single()=FurnitureGeometry().apply{leaf(Point(0f,-.048f,0f),Point(0f,.059f,0f),0xFFDA25,0f)}

    fun tree()=FurnitureGeometry().apply{
        val root=Point(0f,0f,0f)
        val bend=Point(.13f,1.184f,.034f)
        val trunk=Point(-.18f,2.02f,.019f)
        stem(root,bend,.255f,.183f,BARK,11)
        stem(bend,trunk,.183f,.145f,BARK,10)
        for(i in 0..5){
            val a=i*PI/3
            val foot=Point(.477f*sin(a).toFloat(),.024f,.477f*cos(a).toFloat())
            stem(foot,Point(0f,.382f,0f),.032f,.143f,BARK)
        }
        stem(Point(.042f,.416f,0f),Point(.057f,.483f,.006f),.247f,.244f,GOLD,11)
        val rng=java.util.Random(70751L)
        for(i in 0..12){
            val a=i*2.4
            val width=if(i<7)1.34f else if(i<11).86f else .53f
            val aim=Point(cos(a).toFloat(),0f,sin(a).toFloat())
            val h=2.714f+.114f*i
            val fork=aim*(width*.62f)+Point(0f,h-.715f,0f)
            val crown=aim*width+Point(0f,h,0f)
            stem(if(i<4)bend else trunk,fork,if(i<4).086f else .106f,.046f,BARK)
            stem(fork,crown,.055f,.018f,BARK)
            oval(crown,.683f,.366f,.65f,autumn[i%5],8,5)
            for(j in 0..25){
                val az=j*2.399
                val pos=Point(cos(az).toFloat(),0f,sin(az).toFloat())
                val start=crown+pos*(.33f+.23f*rng.nextFloat())+Point(0f,(rng.nextFloat()-.5f)*.32f,0f)
                val slope=if(j%3==0)-.23f else .19f
                leaf(start,start+pos*(.154f+.145f*rng.nextFloat())+Point(0f,slope,0f),autumn[(i+j/2)%5],j*3.47f)
            }
            if(i%4==1){
                val low=crown-Point(0f,1.038f,0f)
                stem(crown,low,.009f,.008f,GOLD,5)
                oval(low,.076f,.128f,.076f,BRONZE)
                stem(low-Point(0f,.083f,0f),low-Point(0f,.316f,0f),.02f,.055f,0xF23527)
            }
        }
    }

    fun socket(i:Int):Point{
        val a=PI*i/6
        return Point(.496f*sin(a).toFloat(),.496f*cos(a).toFloat(),.018f)
    }
    fun seals()=FurnitureGeometry().apply{
        for(i in 0..11){
            val here=socket(i)
            val dir=Point(here.x,here.y,0f)
            val rim=here-Point(0f,0f,.018f)
            stem(rim,rim+Point(0f,0f,.041f),.102f,.092f,GOLD,10)
            stem(here,here+Point(0f,0f,.032f),.085f,.077f,BASE,10)
            val next=socket((i+1)%12)
            stem(here,next,.022f,.022f,GOLD)
            val outer=here+dir*.325f
            stem(rim,outer,.029f,.005f,GOLD)
            val mid=(here+next)*.5f
            stem(here,mid*.77f,.016f,.008f,TEAL)
            stem(next,mid*.77f,.016f,.008f,TEAL)
            val inner=mid*.345f
            val tip=mid*.72f
            leaf(inner,tip,if(i%2==0)0xFBB336 else 0xFFDD74,0f)
        }
        oval(Point(0f,0f,.016f),.136f,.136f,.05f,TEAL,12,7)
        for(i in -1..1){
            val top=socket(6-i)
            val bottom=top-Point(0f,if(i==0).423f else .31f,0f)
            stem(top,bottom,.006f,.006f,GOLD)
            oval(bottom,.048f,.086f,.048f,BRONZE,6,4)
        }
    }
}
