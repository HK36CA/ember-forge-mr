package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A koi swims nose-first along local +X. The caudal fan pivots at the tail stock. */
internal object GardenKoi {
    const val HINGE= -.259f
    private const val PEARL=0xFFF1D2
    private const val GOLD=0xFFB737
    private const val INK=0x171F3F
    private data class Ring(val x:Float,val center:Float,val h:Float,val w:Float)
    private fun FurnitureGeometry.skin(rgb:Int)=surfaces.getOrPut(rgb){FurnitureSurface()}
    private fun FurnitureGeometry.fin(rgb:Int,base:Point,crest:Point,rim:List<Point>){
        val edge=listOf(base)+rim+base
        for(i in 0 until edge.lastIndex){
            val tri=listOf(crest,edge[i],edge[i+1])
            skin(if(i%4==0)GOLD else rgb).apply{face(tri);face(tri.asReversed())}
        }
    }
    fun body(flame:Int)=FurnitureGeometry().apply{
        val radii=listOf(
            Ring(-.276f,.016f,.029f,.017f),Ring(-.221f,.009f,.038f,.023f),Ring(-.155f,0f,.066f,.042f),
            Ring(-.062f,.002f,.088f,.064f),Ring(.025f,.005f,.099f,.077f),Ring(.103f,.006f,.096f,.080f),
            Ring(.171f,.003f,.078f,.069f),Ring(.216f,-.003f,.052f,.052f),
            Ring(.246f,-.013f,.031f,.034f),Ring(.254f,-.015f,.017f,.022f))
        val sides=16
        val circles=radii.map{r->List(sides){n->
            val a=n*2*PI/sides
            Point(r.x,r.center+r.h*cos(a).toFloat(),r.w*sin(a).toFloat())
        }}
        for(k in 0 until circles.lastIndex){
            val row=circles[k]
            val next=circles[k+1]
            for(i in 0 until sides){
                val j=(i+1)%sides
                val d=minOf(i,15-i)
                val red=when(k){
                    0,1->d<=3
                    3->d<=4
                    4->d<=if(i<8)2 else 1
                    5->d in 3..4 && i<8
                    6,7->d<=1
                    else->false
                }
                skin(if(red)flame else if(k==8)GOLD else PEARL).face(listOf(row[i],row[j],next[j],next[i]))
            }
        }
        skin(PEARL).face(circles.first().asReversed())
        skin(flame).face(circles.last())
        for(s in listOf(-1f,1f)){
            block(.177f,.019f,.065f*s,.035f,.036f,.013f,GOLD,.006f)
            block(.182f,.019f,.072f*s,.024f,.027f,.009f,INK,.004f)
            block(.187f,.026f,.076f*s,.009f,.009f,.004f,PEARL,.001f)
            fin(flame,Point(.104f,-.019f,.066f*s),Point(.023f,-.042f,.118f*s),
                listOf(Point(.056f,-.026f,.119f*s),Point(-.004f,-.012f,.166f*s),
                    Point(-.068f,-.036f,.176f*s),Point(-.03f,-.062f,.103f*s),Point(.05f,-.046f,.06f*s)))
            strut(Point(.231f,-.02f,.023f*s),Point(.25f,-.031f,.062f*s),.005f,.005f,GOLD,.0006f)
            strut(Point(.25f,-.031f,.062f*s),Point(.218f,-.054f,.109f*s),.004f,.004f,GOLD,.0005f)
        }
        fin(PEARL,Point(.079f,.082f,0f),Point(-.039f,.09f,.005f),
            listOf(Point(.02f,.13f,0f),Point(-.055f,.158f,0f),Point(-.113f,.113f,0f),
                Point(-.175f,.101f,0f),Point(-.147f,.048f,0f)))
    }
    fun tail(flame:Int)=FurnitureGeometry().apply{
        for(s in listOf(-1f,1f)){
            fin(flame,Point(.019f,0f,0f),Point(-.063f,.038f*s,.006f),
                listOf(Point(-.021f,.045f*s,0f),Point(-.087f,.082f*s,.013f),
                    Point(-.165f,.099f*s,0f),Point(-.129f,.048f*s,-.006f),Point(-.097f,.004f*s,0f)))
        }
    }
}
