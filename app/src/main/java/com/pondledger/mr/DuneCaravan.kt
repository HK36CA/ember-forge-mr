package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** One travelling merchant's stall, in metres. All modules share the room-floor frame. */
internal object DuneCaravan{
    private const val BRASS=0xF1A42B
    private const val WEAVE=0xF42C4D
    private const val COPPER=0xBF4F15
    private const val BLUE=0x2969C4
    private const val GREEN=0x08ACAA
    private const val RED=0xC92A4D
    private const val WOOD=0x71373E
    private const val JEWEL=0x4FFFF4
    val finishes=mapOf(BRASS to ForgeFinish.BRASS,WEAVE to ForgeFinish.BAZAAR_SILK,
        BLUE to ForgeFinish.LAPIS,WOOD to ForgeFinish.OAK,GREEN to ForgeFinish.ENAMEL,COPPER to ForgeFinish.COPPER)
    val colors=listOf(0xFF721D,0x569AFF,0x4CFF85,0xFF6AAB,0x03EFFF,0xFFC519,0xB065FF,0xFFF497)
    val hinge=Point(0f,.395f,-.266f)
    fun lantern(i:Int)=Point((i-1.5f)*.432f,2.107f,.27f)

    private fun FurnitureGeometry.skin(c:Int)=surfaces.getOrPut(c){FurnitureSurface()}
    private fun FurnitureGeometry.turn(p:Point,c:Int,count:Int,vararg profile:Pair<Float,Float>){
        val mesh=skin(c)
        val rings=profile.map{(h,r)->List(count){j->
            val a=2*PI*j/count
            p+Point(r*sin(a).toFloat(),h,r*cos(a).toFloat())
        }}
        mesh.face(rings.first().asReversed())
        mesh.face(rings.last())
        for((lo,hi)in rings.zipWithNext())for(i in 0 until count){
            val j=(i+1)%count
            mesh.face(listOf(lo[i],lo[j],hi[j],hi[i]))
        }
    }
    private fun FurnitureGeometry.dome(p:Point,r:Float){
        turn(p,BRASS,16,-.080f to r,.004f to r,.040f to r*.91f)
        turn(p,BLUE,24,.022f to r*.85f,r*.25f to r*.98f,r*.55f to r*.91f,r*.76f to r*.70f,
            r*.98f to r*.37f,r*1.22f to r*.070f)
        turn(p,BRASS,10,r*1.11f to r*.23f,r*1.23f to r*.10f,r*1.34f to r*.16f,r*1.52f to .007f)
    }
    fun kiosk()=FurnitureGeometry().apply{
        block(0f,.078f,0f,2.17f,.156f,.863f,BLUE,.022f)
        block(0f,.165f,0f,2.14f,.054f,.864f,BRASS,.007f)
        block(0f,.534f,0f,1.92f,.684f,.718f,WOOD,.017f)
        block(0f,.91f,0f,2.05f,.088f,.807f,COPPER,.016f)
        for(i in 0..3){
            val x=lantern(i).x
            block(x,.546f,.365f,.377f,.486f,.036f,GREEN,.006f)
            for(side in listOf(-1f,1f)){
                strut(Point(x,.329f,.39f),Point(x+side*.151f,.548f,.39f),.023f,.018f,BRASS)
                strut(Point(x,.767f,.39f),Point(x+side*.151f,.548f,.39f),.023f,.018f,BRASS)
            }
            val at=lantern(i)
            turn(at,BRASS,7,.156f to .010f,.507f to .010f)
            turn(at,BRASS,10,.114f to .126f,.152f to .129f,.199f to .024f)
            turn(at,BRASS,10,-.194f to .026f,-.140f to .117f,-.111f to .128f)
            turn(at,GREEN,10,-.120f to .093f,0f to .115f,.12f to .093f)
            turn(at,RED,6,-.315f to .035f,-.237f to .021f,-.19f to .009f)
            for(k in 0..3){
                val a=k*PI/2+PI/4
                val stem=at+Point(.126f*sin(a).toFloat(),0f,.126f*cos(a).toFloat())
                turn(stem,BRASS,5,-.128f to .009f,.128f to .009f)
            }
            val jar=Point(x,.954f,0f)
            val height=.28f+if(i%2==0).16f else 0f
            turn(jar,if(i%2==0)BLUE else GREEN,12,0f to .081f,.07f to .122f,.18f to .108f,
                height*.81f to .05f,height to .052f)
            turn(jar,BRASS,12,height-.024f to .065f,height+.008f to .065f)
        }
        for(d in listOf(-1f,1f)){
            for(z in listOf(-.26f,.26f)){
                val base=Point(d*.935f,.954f,z)
                turn(base,BRASS,10,0f to .106f,.074f to .10f,.155f to .073f)
                turn(base,GREEN,12,.155f to .073f,1.44f to .063f,1.50f to .091f)
                turn(base,BRASS,12,1.49f to .102f,1.56f to .122f,1.60f to .125f)
            }
            dome(Point(d*.882f,2.79f,0f),.22f)
        }
        block(0f,2.595f,0f,2.17f,.095f,.826f,BRASS,.013f)
        block(0f,2.698f,0f,2.133f,.14f,.786f,RED,.01f)
        dome(Point(0f,2.839f,0f),.567f)
        // Scallops sweep across the top of each lantern, below the overhanging canopy.
        for(i in 0..3){
            val x=lantern(i).x
            val pts=List(13){j->
                val t=(j-6)/6f
                Point(x+.216f*t,2.445f+.117f*(1f-t*t)+.06f*(1f-abs(t)),.406f)
            }
            for((a,b) in pts.zipWithNext()){
                val u=a.copy(y=2.74f)
                val v=b.copy(y=2.74f)
                skin(if(i%2==0)BLUE else GREEN).face(listOf(a,b,v,u))
                strut(a,b,.017f,.021f,BRASS)
            }
        }
    }
    fun glow()=FurnitureGeometry().apply{
        for(i in 0..3){
            val x=lantern(i).x
            val c=if(i%2==0)0xFFB221 else JEWEL
            block(x,.546f,.402f,.078f,.078f,.032f,c,.008f)
        }
        block(0f,2.756f,0f,2.165f,.017f,.793f,0xFFE581)
    }
    fun lamp(c:Int)=FurnitureGeometry().apply{
        turn(Point(0f,0f,0f),c,12,-.115f to .104f,0f to .137f,.115f to .104f)
    }

    /** Both faces carry uninterrupted full-range UVs. The central part is the supporting plane. */
    fun rug()=FurnitureGeometry().apply{
        val cols=28
        val rows=16
        fun corner(i:Int,j:Int):Point{
            val x=i*2f/cols-1f
            val z=j*2f/rows-1f
            val curl=((abs(x)-.43f)/.57f).coerceAtLeast(0f)
            val rim=((abs(z)-.42f)/.58f).coerceAtLeast(0f)
            return Point(1.16f*x,.181f*curl*curl-.076f*rim*rim+.068f*curl*z*x,.695f*z)
        }
        fun uv(i:Int,j:Int)=i.toFloat()/cols to j.toFloat()/rows
        val down=Point(0f,-.023f,0f)
        for(i in 0 until cols)for(j in 0 until rows){
            val p=listOf(corner(i,j),corner(i,j+1),corner(i+1,j+1),corner(i+1,j))
            val tex=listOf(uv(i,j),uv(i,j+1),uv(i+1,j+1),uv(i+1,j))
            skin(WEAVE).face(p,tex)
            skin(WEAVE).face(p.reversed().map{it+down},tex.reversed())
            for(k in 0..3){
                if(!when(k){0->i==0;1->j==rows-1;2->i==cols-1;else->j==0})continue
                val a=p[k]
                val b=p[(k+1)%4]
                skin(BRASS).face(listOf(a,a+down,b+down,b))
            }
        }
        for(d in listOf(-1,1))for(i in 0..rows step 2){
            val p=corner(if(d<0)0 else cols,i)+down*.5f
            val q=p+Point(.113f*d,-.062f,0f)
            strut(p,q,.016f,.017f,BRASS)
            turn(q,if(i%4==0)BRASS else RED,7,-.122f to .037f,-.054f to .02f,-.023f to .011f,0f to .024f)
        }
    }
    fun cargo()=FurnitureGeometry().apply{
        block(0f,.032f,0f,.952f,.064f,.552f,BRASS,.012f)
        block(0f,.21f,0f,.906f,.305f,.508f,WOOD,.019f)
        block(0f,.376f,0f,.933f,.038f,.532f,BRASS,.008f)
        for(d in listOf(-1f,1f)){
            block(0f,.215f,.259f*d,.813f,.213f,.019f,BLUE,.006f)
            for(side in listOf(-1f,1f)){
                block(.349f*side,.21f,.267f*d,.063f,.303f,.02f,BRASS)
                block(.442f*side,.207f,.249f*d,.049f,.314f,.058f,BRASS)
                strut(Point(.095f*side,.157f,.274f*d),Point(.279f*side,.277f,.274f*d),.031f,.025f,GREEN)
            }
            block(.457f*d,.216f,0f,.019f,.191f,.387f,GREEN)
            block(.489f*d,.218f,0f,.055f,.043f,.16f,BRASS,.008f)
        }
        block(0f,.307f,.279f,.134f,.151f,.034f,BRASS,.006f)
        block(0f,.297f,.303f,.071f,.085f,.017f,GREEN)
        rail(hinge.x,hinge.y,hinge.z,.937f,.018f,BRASS)
    }
    fun lid()=FurnitureGeometry().apply{
        fun arch(radius:Float)=List(17){i->
            val t=i*PI/16
            (.79f*radius*sin(t).toFloat()) to (.266f-radius*cos(t).toFloat())
        }
        cheek(0f,.921f,arch(.266f),BLUE)
        for(side in listOf(-1f,1f)){
            cheek(side*.349f,.064f,arch(.278f),BRASS)
            cheek(side*.451f,.031f,arch(.271f),COPPER)
        }
        block(0f,.031f,.526f,.907f,.063f,.029f,BRASS)
    }
    fun riches()=FurnitureGeometry().apply{
        for(i in -3..3){
            val p=Point(i*.103f,.395f,if(i%2==0).053f else -.064f)
            val h=if(i==0).22f else .149f-.021f*abs(i)
            turn(p,if(i%2==0)0xFFE668 else JEWEL,6,0f to .062f,h*.63f to .057f,h to .006f)
        }
    }
}
