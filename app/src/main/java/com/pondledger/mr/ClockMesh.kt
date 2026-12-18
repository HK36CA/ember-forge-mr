package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** World-facing clock parts lie in XY. The interactive railway lies in the bench's XZ plane. */
internal object ClockMesh{
    const val GOLD=0xE69C24
    const val DARK=0x293D60
    const val COPPER=0xE96227
    const val TURQUOISE=0x0A978A
    const val CREAM=0xFFEAA6
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,DARK to ForgeFinish.BLUED,
        COPPER to ForgeFinish.COPPER,TURQUOISE to ForgeFinish.ENAMEL)
    val center=Point(anvilTarget.x,AnvilDeck.Y+.138f,anvilTarget.z)
    fun orbit(t:Double,r:Float,y:Float)=Point(r*sin(t*PI/4).toFloat(),y,-r*cos(t*PI/4).toFloat())
    val local=List(8){orbit(it.toDouble(),.231f,.017f)}
    val stops=local.map{center+it+Point(0f,.016f,0f)}
    private fun radial(angle:Double,r:Float,z:Float)=Point(r*cos(angle).toFloat(),r*sin(angle).toFloat(),z)
    private fun FurnitureGeometry.rim(inner:Float,outer:Float,z:Float,thick:Float,c:Int,teeth:Int=0){
        val count=if(teeth==0)72 else teeth*4
        fun outer(i:Int)=if(teeth==0 || (i and 3) in 1..2)outer else outer*.86f
        val ring=surfaces.getOrPut(c){FurnitureSurface()}
        for(i in 0 until count){
            val t0=2*PI*i/count
            val t1=2*PI*(i+1)/count
            val a=radial(t0,inner,z)
            val b=radial(t0,outer(i),z)
            val d=radial(t1,inner,z)
            val e=radial(t1,outer(i+1),z)
            val v=Point(0f,0f,thick)
            ring.face(listOf(a,d,e,b))
            ring.face(listOf(a+v,b+v,e+v,d+v))
            ring.face(listOf(b,e,e+v,b+v))
            ring.face(listOf(d,a,a+v,d+v))
        }
    }
    fun dial()=FurnitureGeometry().apply{
        rim(.79f,1.06f,-.125f,.115f,DARK)
        rim(.81f,.86f,-.015f,.04f,GOLD)
        rim(1.01f,1.05f,-.02f,.053f,GOLD)
        rim(.39f,.425f,-.12f,.10f,COPPER)
        for(k in 0..11){
            val t=k*PI/6
            strut(radial(t,.433f,-.067f),radial(t,.814f,-.067f),.029f,.049f,GOLD)
            strut(radial(t,.422f,-.09f),radial(t+PI/6,.81f,-.09f),.023f,.025f,TURQUOISE)
        }
        for(k in 0..3){
            val t=PI*(2*k+1)/4
            strut(radial(t,.36f,-.11f),radial(t+PI,.36f,-.11f),.069f,.068f,COPPER)
        }
        for(s in listOf(-1f,1f)){
            strut(Point(s*.55f,-.82f,-.07f),Point(s*.91f,-1.42f,-.07f),.053f,.067f,GOLD)
            strut(Point(s*.91f,-1.42f,-.07f),Point(s*.74f,-1.78f,-.07f),.041f,.042f,TURQUOISE)
            strut(Point(s*.74f,-1.78f,-.07f),Point(0f,-2.02f,-.07f),.047f,.047f,GOLD)
        }
    }
    fun ticks()=FurnitureGeometry().apply{
        for(k in 0..59){
            val t=PI*k/30
            val main=k%5==0
            val w=if(main).039f else .013f
            strut(radial(t,if(main).86f else .932f,.036f),radial(t,.997f,.036f),w,.016f,
                if(main)0xFFDB59 else 0x6BFFF7)
        }
    }
    fun cog(r:Float,teeth:Int,color:Int)=FurnitureGeometry().apply{
        rim(r*.645f,r,0f,r*.19f,color,teeth)
        rim(r*.12f,r*.27f,-.02f,r*.21f+.02f,GOLD)
        for(k in 0 until 6){
            val t=k*PI/3
            strut(radial(t,.23f*r,r*.095f),radial(t,.7f*r,r*.095f),r*.081f,r*.14f,color)
        }
    }
    fun hand(tall:Boolean)=FurnitureGeometry().apply{
        val h=if(tall).78f else .55f
        val w=if(tall).035f else .052f
        val c=if(tall)0xFFF0A4 else 0x65FFF4
        block(0f,.5f*h-.15f,0f,w,h+.19f,.034f,c)
        for(s in listOf(-1f,1f)){
            val p=Point(s*w*1.47f,h-.110f,0f)
            strut(Point(0f,h-.23f,0f),p,.022f,.024f,c)
            strut(p,Point(0f,h,0f),.022f,.024f,c)
        }
        block(0f,-.235f,0f,2*w,.053f,.037f,c)
    }
    fun track()=FurnitureGeometry().apply{
        for(i in 0 until 32){
            val t=i/4.0
            strut(orbit(t,.082f,0f),orbit(t,.139f,0f),.013f,.009f,DARK)
            if(i%4==0)strut(orbit(t,.029f,-.015f),orbit(t,.231f,-.015f),.024f,.016f,TURQUOISE)
            else if(i%2==0)strut(orbit(t,.060f,-.016f),orbit(t,.121f,-.016f),.010f,.009f,GOLD)
        }
    }
    fun engine(type:Engine)=FurnitureGeometry().apply{
        val c=when(type){Engine.ROBIN->0xF33737;Engine.PINE->0x20E3A1;Engine.AURORA->0x7A53EF}
        block(0f,.011f,0f,.081f,.010f,.034f,DARK)
        rail(.014f,.03f,0f,.048f,.015f,c,12)
        rail(.038f,.03f,0f,.005f,.016f,GOLD,12)
        block(-.021f,.033f,0f,.029f,.039f,.032f,c)
        block(-.021f,.055f,0f,.037f,.006f,.043f,GOLD)
        block(.026f,.052f,0f,.011f,.020f,.012f,DARK)
        block(.026f,.062f,0f,.017f,.005f,.017f,GOLD)
        for(s in listOf(-1f,1f)){
            block(-.021f,.038f,s*.0165f,.018f,.017f,.002f,CREAM)
            for(x in listOf(-.026f,.002f,.026f)){
                val p=Point(x,.010f,s*.017f)
                for(i in 0 until 6){
                    val a=i*PI/3
                    strut(p,p+radial(a,.010f,0f),.006f,.004f,GOLD,.00045f)
                }
            }
        }
    }
    fun number(i:Int)=FurnitureGeometry().apply{
        val digit=listOf("bc","abdeg","abcdg","bcfg","acdfg","acdefg","abc","abcdefg")[i]
        for((j,c) in "agd".withIndex())if(c in digit)block(0f,0f,(j-1)*.018f,.022f,.0025f,.004f,CREAM)
        for((j,c) in "fbec".withIndex())if(c in digit)
            block(if(j%2==0)-.011f else .011f,0f,if(j<2)-.009f else .009f,.004f,.0025f,.018f,CREAM)
    }
}
