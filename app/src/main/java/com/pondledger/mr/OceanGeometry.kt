package com.pondledger.mr

import com.pondledger.mr.HearthGeometry.oval
import com.pondledger.mr.SeaLife.*
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** A miniature sculpted aquarium. Local +X points forward and +Y is dorsal. */
internal object OceanGeometry{
    const val PEARL=0xFFF4CC
    const val GILT=0xFFB92F
    const val DARK=0x13132E
    const val ICE=0x6BFFFF
    const val LILAC=0xFF8DE4
    const val DEEP=0x30268B
    const val EMERALD=0x007E72
    const val ROSE=0xFF543A

    private fun p(x:Int,y:Int,z:Int)=Point(x*.001f,y*.001f,z*.001f)
    private fun FurnitureGeometry.fin(color:Int,apex:Point,vararg outline:Point){
        for(i in outline.indices){
            val a=outline[i]
            val b=outline[(i+1)%outline.size]
            val m=surfaces.getOrPut(if(i==1)GILT else color){FurnitureSurface()}
            m.face(listOf(apex,a,b))
            m.face(listOf(apex,b,a))
        }
    }
    private fun FurnitureGeometry.cord(rgb:Int,points:List<Point>,start:Float,end:Float){
        val skin=surfaces.getOrPut(rgb){FurnitureSurface()}
        fun ring(i:Int):List<Point>{
            val axis=(points[minOf(i+1,points.lastIndex)]-points[maxOf(0,i-1)]).unit()!!
            val side=axis.cross(Point(0f,0f,1f)).unit() ?: axis.cross(Point(0f,1f,0f)).unit()!!
            val up=axis.cross(side)
            val r=.001f*(start+(end-start)*i/points.lastIndex)
            return List(7){k->
                val a=k*2*PI/7
                points[i]+side*(cos(a).toFloat()*r)+up*(sin(a).toFloat()*r)
            }
        }
        var a=ring(0)
        skin.face(a.asReversed())
        for(k in 1..points.lastIndex){
            val b=ring(k)
            for(i in a.indices){
                val j=(i+1)%a.size
                skin.face(listOf(a[i],a[j],b[j],b[i]))
            }
            a=b
        }
        skin.face(a)
    }
    private fun FurnitureGeometry.eye(x:Int,y:Int,z:Int,w:Int){
        for(s in listOf(-1,1)){
            oval(GILT,x,y,z*s,w+4,w+4,9,n=11,rings=5)
            oval(DARK,x+1,y,(z+5)*s,w,w,9,n=11,rings=5)
            oval(PEARL,x+w/3,y+w/3,(z+13)*s,w/3,w/3,3,n=7,rings=4)
        }
    }

    fun body(life:SeaLife)=FurnitureGeometry().apply{
        val c=life.hue
        when(life){
            WHALE->{
                oval(c,95,9,0,229,126,116,n=18,rings=9)
                oval(PEARL,132,-42,0,183,83,109,n=16)
                oval(c,-96,9,0,166,73,78,n=14)
                cord(c,listOf(p(-115,8,0),p(-195,3,0),p(-255,2,0),p(-297,8,0)),74f,23f)
                fin(c,p(-43,90,5),p(-117,65,0),p(-93,139,0),p(-48,121,0),p(16,94,0),p(-38,62,0))
                eye(209,17,98,18)
                for(s in listOf(-1,1)){
                    cord(DEEP,listOf(p(316,-18,24*s),p(288,-31,64*s),p(244,-34,88*s),p(195,-28,103*s)),5f,4f)
                    for(i in 0..6){
                        val x=137-35*i
                        val y=if(i%2==0)68-i*6 else 54-i*5
                        val z=listOf(101,107,105,102,88,83,78)[i]
                        oval(if(i%2==0)ICE else GILT,x,y,z*s,10,9,7,n=7,rings=4)
                    }
                    fin(c,p(39,-47,147*s),p(146,-34,94*s),p(63,-68,174*s),p(-45,-84,200*s),p(-28,-63,130*s),p(11,-42,78*s))
                }
            }
            RAY->{
                oval(c,27,7,0,168,51,103)
                oval(PEARL,42,-12,0,142,35,99)
                for(s in listOf(-1,1)){
                    cord(c,listOf(p(117,3,s*41),p(162,16,s*57),p(217,39,s*53),p(231,41,s*25)),30f,8f)
                    oval(GILT,104,31,s*57,18,13,16,n=9)
                    oval(DARK,110,39,s*60,12,10,12,n=9)
                    oval(ICE,114,46,s*62,5,5,6,n=6,rings=4)
                }
                cord(DEEP,listOf(p(-76,3,0),p(-178,4,0),p(-256,18,13),p(-325,42,18),p(-401,69,21)),16f,4f)
                oval(ICE,-397,68,20,14,7,7,tilt=-18,n=9)
            }
            TURTLE->{
                oval(EMERALD,-23,19,0,196,109,148,n=15)
                oval(GILT,-26,-5,0,203,42,153,n=15)
                oval(PEARL,-19,-29,0,182,46,131,n=14)
                for(i in -1..1){
                    val y=if(i==0)121 else 106
                    oval(c,-30+96*i,y,0,58,17,55,-18*i,n=6,rings=4)
                    for(s in listOf(-1,1)){
                        oval(c,-32+98*i,y-41,s*90,55,30,42,-18*i,n=6,rings=4)
                        oval(ICE,-35+98*i,29,s*(if(i==0)146 else 124),21,9,11,n=7,rings=4)
                    }
                }
                oval(c,172,-15,0,83,46,52)
                oval(c,232,8,0,77,62,69,n=14)
                oval(PEARL,250,-16,0,60,31,57)
                eye(259,21,57,16)
                for(s in listOf(-1,1))oval(c,-172,-43,s*112,74,19,42,tilt=21,n=10)
            }
            LANTERN->{
                oval(c,0,79,0,166,136,166,taper=.27f,n=16,rings=10)
                oval(LILAC,0,26,0,180,47,180,taper=.15f,n=20)
                oval(PEARL,0,17,0,180,10,180,n=20,rings=5)
                for(i in 0..9){
                    val a=i*PI/5
                    val x=cos(a)
                    val z=sin(a)
                    oval(ICE,(x*141).toInt(),133,(z*141).toInt(),11,10,11,n=7,rings=4)
                    oval(c,(x*141).toInt(),2,(z*141).toInt(),36,24,36,n=9,rings=5)
                }
                eye(58,78,155,18)
            }
            HORSE->{
                // A continuous curled tail with a tapered tip and a raised crest.
                val curve=List(22){i->
                    val a=PI*(.12+i*.079)
                    val r=108-i*3.6
                    p((-37+cos(a)*r).toInt(),(-135-sin(a)*r).toInt(),0)
                }
                cord(c,listOf(p(17,16,0),p(51,-52,0),p(65,-103,0))+curve,52f,9f)
                oval(c,11,-2,0,95,115,76,tilt=21)
                oval(PEARL,48,-17,0,61,91,67,tilt=18)
                cord(c,listOf(p(-21,29,0),p(-70,87,0),p(-59,162,0),p(5,186,0)),66f,42f)
                oval(c,9,168,0,102,74,71)
                oval(c,132,143,0,73,27,26,tilt=-17)
                oval(ROSE,197,124,0,10,26,24,tilt=-17)
                for(i in 0..3)oval(ROSE,-99+31*i,191+13*i,0,14,44,17,tilt=32,n=8)
                eye(42,177,64,17)
                for(s in listOf(-1,1))for(i in 0..4)
                    oval(GILT,-8+6*i,60-33*i,s*70,13,6,7,n=6,rings=4)
            }
            ANGLER->{
                oval(c,9,0,0,194,146,122,n=17,rings=9)
                oval(LILAC,36,-49,0,158,99,110,n=16)
                oval(DEEP,179,-29,0,25,56,83,n=14)
                oval(PEARL,197,-39,0,11,18,63)
                cord(GILT,listOf(p(40,112,0),p(71,175,0),p(135,215,0),p(211,210,0),p(257,176,0),p(263,125,0)),13f,6f)
                oval(GILT,263,109,0,43,48,43)
                oval(ICE,263,98,0,42,43,42)
                eye(123,39,90,29)
                for(s in listOf(-1,1)){
                    fin(LILAC,p(-63,8,s*138),p(32,6,s*108),p(-63,65,s*158),p(-121,17,s*174),p(-79,-48,s*148),p(-38,-46,s*95))
                    for(i in 0..3)oval(ICE,77-50*i,1-i*8,s*(if(i==0 || i==3)112 else 123),11,11,9,n=7,rings=4)
                }
                fin(c,p(-87,143,0),p(-29,117,0),p(-122,181,0),p(-109,123,0),p(-154,83,0))
            }
        }
    }
    fun hinge(life:SeaLife,side:Int):Point=when(life){
        WHALE->p(-279,8,0)
        RAY->p(0,0,66*side)
        TURTLE->p(104,-29,83*side)
        HORSE->p(-66,12,0)
        ANGLER->p(-154,0,0)
        LANTERN->p(0,0,0)
    }
    fun appendage(life:SeaLife,s:Int)=FurnitureGeometry().apply{
        val c=life.hue
        when(life){
            WHALE->{
                for(d in listOf(-1,1)){
                    fin(c,p(-64,7,95*d),p(28,0,0),p(-14,0,106*d),p(-83,3,170*d),p(-167,0,216*d),
                        p(-134,0,150*d),p(-117,0,84*d),p(-74,1,0))
                    oval(ICE,-88,11,d*133,15,5,17,n=8,rings=4)
                }
            }
            TURTLE->{
                fin(c,p(-47,4,85*s),p(46,0,-12*s),p(51,0,74*s),p(11,0,140*s),
                    p(-75,3,191*s),p(-151,0,212*s),p(-125,1,159*s),p(-76,0,81*s),p(-63,0,-10*s))
                oval(EMERALD,0,-6,s*26,53,19,60,n=9,rings=5)
            }
            RAY->{
                fin(c,p(-46,13,123*s),p(154,3,-24*s),p(109,5,87*s),p(19,10,207*s),p(-106,45,322*s),
                    p(-88,14,235*s),p(-98,0,156*s),p(-162,0,45*s),p(-135,2,-36*s))
                for(i in 0 until 5){
                    oval(if(i%2==0)ICE else GILT,45-28*i,9+i*4,(66+i*44)*s,11,7,14,n=7,rings=4)
                }
            }
            LANTERN->{
                for(i in 0..7){
                    val a=PI*i/4
                    val path=List(10){k->
                        val q=a+k*.14
                        val r=118-k*4
                        p((r*cos(q)+sin(k*.87)*16).toInt(),-k*(if(i%2==0)25 else 32),(r*sin(q)).toInt())
                    }
                    cord(if(i%2==0)GILT else LILAC,path,13f,4f)
                    val end=path.last()
                    oval(ICE,(1000*end.x).toInt(),(1000*end.y).toInt(),(1000*end.z).toInt(),9,14,9,n=7,rings=4)
                }
            }
            HORSE->fin(ROSE,p(-50,18,6),p(3,85,0),p(-65,71,0),p(-118,23,0),p(-86,-32,0),p(-9,-58,0))
            ANGLER->fin(c,p(-94,0,6),p(41,0,0),p(-48,54,0),p(-155,99,0),p(-120,17,0),
                p(-133,-79,0),p(-42,-63,0))
        }
    }
}
