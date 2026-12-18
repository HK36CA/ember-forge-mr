package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Coordinates are local to the crystal. The structure lives beyond the terrace railing. */
internal object StormIsle {
    const val BLUE=0x2074C1
    const val INDIGO=0x453449
    const val ICE=0x6AB0DE
    const val GOLD=0xF6AF38
    const val SPARK=0x5CFCFF
    const val WARM=0xFFDD54
    private fun spoke(a:Double,r:Float,z:Float)=Point(r*cos(a).toFloat(),r*sin(a).toFloat(),z)

    fun gate()=FurnitureGeometry().apply{
        // Twin floating pylons, tapered keels, segmented eaves and a gold interlocking crown.
        for(d in listOf(-1f,1f)){
            val x=2.46f*d
            fun post(y:Float,w:Float,h:Float,rgb:Int,z:Float=0f)=block(x,y,z,w,h,w*.83f,rgb,.048f)
            post(-3.48f,.55f,1.13f,INDIGO)
            post(-3.12f,1.02f,.22f,GOLD)
            post(-2.86f,1.27f,.36f,BLUE)
            post(-2.58f,1.04f,.24f,ICE)
            post(-2.37f,.84f,.19f,GOLD)
            post(-.8f,.58f,3.04f,INDIGO)
            block(x,-.82f,.251f,.34f,3.12f,.09f,BLUE,.015f)
            for(q in listOf(-1f,1f)){
                block(x+q*.223f,-.79f,.244f,.057f,3.10f,.071f,GOLD,.01f)
                strut(Point(x+q*.45f,-2.64f,.31f),Point(x+q*.24f,-1.81f,.24f),.11f,.14f,ICE,.016f)
                strut(Point(x+q*.20f,.12f,.04f),Point(x+q*.99f,1.01f,.04f),.17f,.24f,GOLD,.02f)
            }
            for(y in listOf(-1.86f,-.91f,.04f))post(y,.71f,.084f,GOLD)
            post(.66f,.83f,.21f,ICE)
            post(.83f,1.13f,.19f,GOLD)
            post(1.28f,.64f,.48f,BLUE)
            post(1.60f,.46f,.17f,GOLD)
            post(1.93f,.23f,.57f,ICE)
            for(q in listOf(-1f,1f)){
                strut(Point(x+q*.26f,1.64f,0f),Point(x,2.60f,0f),.125f,.19f,GOLD,.023f)
            }
            // Offset counterweights with a diamond void.
            val pendant=3.56f*d
            block(pendant,.49f,.07f,.035f,1.31f,.035f,GOLD)
            for(q in listOf(-1f,1f)){
                val corner=Point(pendant+q*.22f,-.44f,.07f)
                strut(Point(pendant,-.12f,.07f),corner,.058f,.09f,GOLD)
                strut(corner,Point(pendant,-.78f,.07f),.058f,.09f,GOLD)
            }
            block(pendant,-.90f,.07f,.11f,.29f,.11f,BLUE,.02f)
            for(i in 0..3) {
                val a=Point(d*(.04f+i*.96f),1.21f+.034f*i*i,-.014f)
                val b=Point(d*(.04f+(i+1)*.96f),1.21f+.034f*(i+1)*(i+1),-.014f)
                strut(a,b,.265f,.78f,BLUE,.032f)
                val up=Point(0f,.158f,0f)
                strut(a+up,b+up,.08f,.84f,GOLD,.018f)
            }
            strut(Point(d*3.35f,1.73f,0f),Point(d*4.24f,2.19f,0f),.145f,.40f,GOLD,.02f)
            strut(Point(d*1.83f,.96f,0f),Point(d*2.27f,-.03f,0f),.114f,.23f,BLUE)
        }
        block(0f,.982f,0f,7.58f,.23f,.53f,INDIGO,.043f)
        block(0f,.84f,.24f,7.74f,.073f,.14f,GOLD,.013f)
        block(0f,1.18f,.26f,.68f,.63f,.41f,GOLD,.075f)
        block(0f,1.18f,.48f,.55f,.5f,.10f,INDIGO,.018f)
    }

    fun beacons()=FurnitureGeometry().apply{
        for(s in listOf(-1f,1f)){
            val x=2.46f*s
            for(i in 0..2)block(x,-1.39f+.945f*i,.30f,.074f,.62f,.035f,SPARK)
            block(x,2.51f,0f,.128f,.27f,.13f,WARM,.02f)
            block(3.56f*s,-.44f,.07f,.15f,.24f,.12f,SPARK,.023f)
            strut(Point(x+.59f*s,1.29f,.404f),Point(x+1.24f*s,1.53f,.404f),.068f,.05f,WARM)
        }
        block(0f,1.18f,.54f,.152f,.32f,.038f,WARM)
    }

    fun ring(outer:Boolean)=FurnitureGeometry().apply{
        val r=if(outer).79f else .55f
        val steps=if(outer)24 else 12
        for(i in 0 until steps){
            val a=2*PI*i/steps
            val b=2*PI*(i+1)/steps
            val hue=if(outer)GOLD else SPARK
            strut(spoke(a,r,0f),spoke(b,r,0f),if(outer).054f else .025f,.067f,hue)
            if(i%3==0){
                val tip=spoke(a,r+.146f,.013f)
                strut(spoke(a-.14,r,.013f),tip,.036f,.076f,hue)
                strut(spoke(a+.14,r,.013f),tip,.036f,.076f,hue)
            }
        }
    }

    // Contrast comes from the facets themselves. Even in front of sunlit clouds the
    // crystal must remain readable when the comfort setting stops the rotation.
    fun crystal()=FurnitureGeometry().apply{
        val dark=0x181166
        val blue=0x074CDB
        val sky=0x00CBFF
        val white=0xBDFFFF
        val gold=0xFFD354
        fun facet(color:Int,vararg points:Point){
            surfaces.getOrPut(color){FurnitureSurface()}.face(points.toList())
        }
        fun band(y:Float,r:Float)=List(8){i->
            val a=i*PI/4
            Point(r*cos(a).toFloat(),y,-r*sin(a).toFloat())
        }
        val bottom=Point(0f,-1.13f,0f)
        val top=Point(0f,1.21f,0f)
        val lower=band(-.27f,.92f)
        val equator=band(.24f,1.04f)
        val collar=band(.31f,1.055f)
        for(i in lower.indices){
            val j=(i+1)%8
            facet(if(i%2==1)dark else blue,bottom,lower[j],lower[i])
            facet(if(i%2==1)blue else sky,lower[i],lower[j],equator[j])
            facet(if(i%2==1)sky else white,lower[i],equator[j],equator[i])
            facet(gold,equator[i],equator[j],collar[j],collar[i])
            facet(if(i%2==1)white else blue,collar[i],collar[j],top)
            if(i%2==0){
                strut(bottom,lower[i],.047f,.047f,dark)
                strut(lower[i],collar[i],.042f,.042f,dark)
                strut(collar[i],top,.045f,.045f,dark)
            }
        }
    }

    fun lightning(side:Int)=FurnitureGeometry().apply{
        val s=side.toFloat()
        val path=listOf(Point(.18f*s,.02f,.10f),Point(.54f*s,.15f,.12f),
            Point(.78f*s,-.035f,.14f),Point(1.24f*s,.19f,.18f),Point(1.09f*s,-.125f,.24f),
            Point(1.58f*s,.015f,.26f),Point(1.97f*s,-.21f,.31f),Point(2.46f*s,-.18f,.34f))
        for((a,b) in path.zipWithNext()){
            strut(a,b,.083f,.049f,0x3411B9)
            val near=Point(0f,0f,.031f)
            strut(a+near,b+near,.033f,.018f,0xEDFFFF)
        }
        for(i in listOf(2,5)){
            val a=path[i]
            val d=if(i==2)-1f else 1f
            val b=a+Point(.25f*s,.24f*d,.01f)
            val c=b+Point(.18f*s,-.06f*d,.01f)
            strut(a,b,.031f,.025f,SPARK)
            strut(b,c,.026f,.024f,SPARK)
            strut(c,c+Point(.29f*s,.24f*d,0f),.018f,.022f,SPARK)
        }
    }
}
