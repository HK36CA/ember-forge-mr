package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Small in-world indicators share solid facets so the marks are visible from a seated position too. */
internal object ForgeSigils {
    private const val TAU = (PI * 2).toFloat()
    private const val GOLD = 0xFFC85C
    private const val PEARL = 0xFFF1AA
    private fun polar(a: Float, r: Float, y: Float) = Point(r*cos(a), y, r*sin(a))

    private fun FurnitureGeometry.crystal(center: Point, half: Point, color: Int) {
        val surface=surfaces.getOrPut(color) { FurnitureSurface() }
        val top=center.copy(y=center.y+half.y)
        val bottom=center.copy(y=center.y-half.y)
        val rim=listOf(center.copy(x=center.x+half.x),center.copy(z=center.z+half.z),
            center.copy(x=center.x-half.x),center.copy(z=center.z-half.z))
        for (i in rim.indices) {
            val a=rim[i]
            val b=rim[(i+1)%4]
            surface.face(listOf(a,top,b))
            surface.face(listOf(b,bottom,a))
        }
    }

    private fun FurnitureGeometry.ribbon(from: Float, to: Float, radius: Float, width: Float, y: Float,
                                          rise: Float, color: Int, steps: Int = 12) {
        val surface=surfaces.getOrPut(color) { FurnitureSurface() }
        fun edge(i: Int, side: Float): Point {
            val t=i.toFloat()/steps
            val a=from+(to-from)*t
            val w=width*(.27f+.73f*sin(PI.toFloat()*t))
            return polar(a,radius+side*w,y+rise*t)
        }
        for (i in 0 until steps) {
            val corners=listOf(edge(i,-1f),edge(i+1,-1f),edge(i+1,1f),edge(i,1f))
            surface.face(corners)
            surface.face(corners.asReversed())
        }
    }

    fun oreHalo()=FurnitureGeometry().apply {
        repeat(4) { i ->
            val a=TAU*i/4
            ribbon(a+.12f,a+1.45f,.066f,.002f,-.031f,0f,GOLD)
            ribbon(a+.28f,a+1.29f,.066f,.0014f,.032f,0f,PEARL)
            val base=polar(a,.066f,-.034f)
            val tip=polar(a,.066f,.033f)
            strut(base,base.copy(y=-.018f),.0025f,.0025f,GOLD)
            strut(tip,tip.copy(y=.022f),.0025f,.0025f,PEARL)
            crystal(tip,Point(.004f,.008f,.004f),GOLD)
        }
    }

    /** The points start outside the contact circle, clear of both existing reticles. */
    fun gateStar()=FurnitureGeometry().apply{
        for(i in 0..7){
            val a=TAU*(i+.5f)/8
            val long=i%2==0
            val foot=BladeSpot.RADIUS+.0039f
            val tip=if(long).038f else .033f
            fun kite(w:Float,h:Float,y:Float,color:Int){
                val path=listOf(polar(a,foot,y),polar(a-w,.026f,y),polar(a,h,y),polar(a+w,.026f,y))
                val tile=surfaces.getOrPut(color){FurnitureSurface()}
                tile.face(path)
                tile.face(path.asReversed())
            }
            kite(.21f,tip+.0022f,.0013f,0x331744)
            kite(.153f,tip,.0022f,0xFFE600)
            crystal(polar(a,.026f,.003f),Point(.0019f,.0012f,.0019f),PEARL)
        }
    }

    fun sight(tint: Int)=FurnitureGeometry().apply {
        repeat(4) { i ->
            val a=TAU*i/4
            val offset=BladeSpot.RADIUS+.005f
            crystal(polar(a,offset,.0014f),
                if (i%2==0) Point(.0037f,.0015f,.0017f) else Point(.0017f,.0015f,.0037f),tint)
        }
    }

    fun blessing(solar: Boolean)=FurnitureGeometry().apply {
        val n=if(solar)8 else 4
        val tint=if(solar)0xFF7832 else 0x23F4FF
        val edge=if(solar)PEARL else 0xB4FFFA
        val step=TAU/n
        repeat(n) { i ->
            val a=i*step
            ribbon(a+.07f,a+step-.07f,.115f,.0024f,0f,.002f,tint)
            ribbon(a+.13f,a+step-.12f,.123f,.0013f,.002f,if(solar)0f else .009f,edge)
            crystal(polar(a,.119f,.003f),Point(.003f,.005f,.003f),edge)
        }
    }

    fun charge(color: Int)=FurnitureGeometry().apply {
        crystal(Point(0f,0f,0f),Point(.008f,.006f,.008f),color)
    }
    fun fleck()=FurnitureGeometry().apply {
        crystal(Point(0f,0f,0f),Point(.00165f,.0085f,.00165f),PEARL)
    }
    fun impact(color: Int)=FurnitureGeometry().apply {
        repeat(5) { i ->
            val a=TAU*i/5
            ribbon(a,a+.86f,.05f,.0018f,0f,.003f,color,7)
        }
    }
}
