package com.pondledger.mr

import kotlin.math.*
import com.pondledger.mr.Hearthling.*

/** Enamel miniatures. Each rigid part uses a single surface per color. Local units
 * for the art below are millimetres, with the faces towards +Z. */
internal object HearthGeometry {
    private const val MILK=0xFFF1CC
    private const val DARK=0x171128
    private const val BRASS=0xFFBB44
    private const val ROSE=0xFF7586
    private const val WHITE=0xFFFFFF

    /** A stack of small oval sections, taper and lean measured in the unrotated frame. */
    internal fun FurnitureGeometry.oval(c:Int,x:Int,y:Int,z:Int,
        w:Int,h:Int,d:Int,tilt:Int=0,taper:Float=0f,n:Int=12,rings:Int=7){
        val part=surfaces.getOrPut(c){FurnitureSurface()}
        val rot=tilt*PI/180.0
        val cs=cos(rot).toFloat()
        val sn=sin(rot).toFloat()
        fun band(j:Int):List<Point>{
            val a=PI*(j.toDouble()/rings-.5)
            val scale=sin(a).toFloat()
            val v=h*scale
            val r=cos(a).toFloat()*(1f-scale*taper)
            return List(if(j==0 || j==rings)1 else n){i->
                val angle=i*PI*2/n
                val u=w*r*cos(angle).toFloat()
                Point(x+u*cs-v*sn,y+v*cs+u*sn,z+d*r*sin(angle).toFloat())*.001f
            }
        }
        var prev=band(0)
        for(j in 1..rings) {
            val next=band(j)
            for(i in 0 until n) {
                val k=(i+1)%n
                part.face(when{
                    j==1 -> listOf(prev[0],next[i],next[k])
                    j==rings -> listOf(prev[i],next[0],prev[k])
                    else -> listOf(prev[i],next[i],next[k],prev[k])
                })
            }
            prev=next
        }
    }
    fun egg(t:Hearthling)=FurnitureGeometry().apply{
        oval(t.color,0,0,0,47,60,45,taper=.17f,n=18,rings=11)
        oval(BRASS,0,-12,0,49,6,47,n=18)
        for(s in listOf(-1,1))oval(t.trim,15*s,15,39,6,14,4,-s*36)
        oval(MILK,0,-8,46,11,12,5)
        oval(t.trim,0,-8,50,7,8,3)
    }
    fun body(t:Hearthling)=FurnitureGeometry().apply {
        val c=t.color
        val flat=t==RAY
        oval(c,0,0,0,if(flat)67 else 56,if(flat)37 else 51,45,taper=.04f,n=18,rings=11)
        if(flat){
            oval(MILK,0,-14,6,55,25,41)
            oval(c,0,2,-56,12,8,52,taper=.12f)
            oval(t.trim,0,3,-102,14,6,12)
        }else{
            oval(if(t==BUNNY)WHITE else MILK,0,-19,18,39,33,29)
            for(s in listOf(-1,1)){
                oval(c,22*s,-44,15,17,12,18,-s*15)
                oval(t.trim,22*s,-50,23,11,6,10)
            }
        }
        for(s in listOf(-1,1)) {
            if(t==OWL){
                oval(0x833820,22*s,10,27,29,31,18,s*-13)
                oval(MILK,22*s,8,30,24,26,18)
            }else {
                oval(if(t==CAT)0xB58BFF else MILK,23*s,2,30,21,20,12)
                oval(ROSE,34*s,-7,36,8,4,4,n=8,rings=4)
            }
            if(t==FAWN || t==RAY) {
                oval(MILK,15*s,31,26,4,5,4)
                oval(MILK,28*s,24,25,3,4,4)
            }
            if(t==CAT || t==FOX) {
                for(i in 0..1)oval(if(t==CAT)MILK else DARK,47*s,-6-i*7,31,17,1,2,s*(8-17*i),n=6,rings=4)
            }
        }
        if(t==OWL)oval(BRASS,0,-5,48,9,12,7,taper= -.55f,n=6)
        else {
            oval(if(t==BUNNY)ROSE else DARK,0,-3,46,5,4,4,taper= -.36f)
            for(s in listOf(-1,1))oval(DARK,3*s,-9,46,4,1,1,s*18,n=6,rings=4)
        }
        if(t!=RAY){
            oval(if(t==CAT)0xE23756 else t.trim,0,-31,0,47,7,39,n=16)
            oval(BRASS,0,-34,43,10,10,6)
            oval(t.trim,0,-34,48,6,6,4)
        }
        oval(t.trim,0,29,36,6,10,4,taper=.45f,n=8)
    }
    fun eyes(t:Hearthling)=FurnitureGeometry().apply{
        for(s in listOf(-1,1)){
            val z=if(t==OWL)48 else 42
            val x=if(t==OWL)22*s else 21*s
            oval(DARK,x,0,z,if(t==OWL)15 else 11,if(t==OWL)17 else 14,6)
            oval(t.trim,x,-7,z+4,7,5,2)
            oval(WHITE,x-3,5,z+6,4,5,2,n=8,rings=5)
            oval(WHITE,x+4,-3,z+6,2,2,1,n=6,rings=4)
        }
    }

    fun joint(t:Hearthling,s:Int):Point=when(t){
        RAY->Point(.048f*s,0f,0f)
        OWL->Point(.043f*s,-.004f,0f)
        else->Point(.027f*s,.032f,0f)
    }

    fun fins(t:Hearthling,s:Int)=FurnitureGeometry().apply{
        val c=t.color
        when(t) {
            BUNNY->{
                oval(c,8*s,33,0,16,50,14,-s*15)
                oval(t.trim,10*s,37,11,9,36,5,-s*15)
            }
            FOX,CAT->{
                val h=if(t==FOX)38 else 27
                oval(c,9*s,14,0,21,h,17,-s*21,.57f)
                oval(if(t==FOX)0x67203C else 0x4B224B,11*s,18,12,13,h-10,7,-s*21,.53f)
                oval(t.trim,10*s,12,18,7,h/3,3,-s*21,.44f)
            }
            FAWN->{
                oval(0xB26A32,6*s,27,-4,7,33,6,-s*14,.13f)
                oval(BRASS,21*s,31,-4,5,17,5,-s*42)
                oval(BRASS,8*s,44,-4,4,13,5,s*26)
                oval(t.trim,13*s,57,-4,7,7,7)
                oval(c,23*s,5,4,14,30,11,-s*59,.3f)
                oval(MILK,26*s,6,13,7,20,5,-s*59,.28f)
            }
            RAY->{
                oval(c,20*s,2,0,14,45,42,-s*78,.55f)
                oval(t.trim,24*s,5,28,5,34,12,-s*78,.37f)
                oval(MILK,37*s,8,16,4,10,11,-s*78)
            }
            OWL->{
                oval(0x923B1A,19*s,-6,0,16,37,23,-s*62)
                for(i in 0..2)oval(if(i%2==0) c else t.trim,(28-i*6)*s,-4-i*10,14,
                    7,33-i*3,9,-s*(83+i*13),.32f)
                oval(MILK,7*s,-8,20,11,14,6)
            }
        }
    }
    fun crown(t:Hearthling)=FurnitureGeometry().apply{
        oval(BRASS,0,0,0,23,6,21)
        for(i in -1..1)oval(BRASS,13*i,8,8,7,if(i==0)17 else 12,6,-i*18,.45f,n=7)
        oval(t.trim,0,7,15,6,8,4)
    }
    fun spark(type:Cinder)=FurnitureGeometry().apply{
        val hue=type.hue
        when(type){
            Cinder.SUN->{
                for(i in 0..4){
                    val a=i*2*PI/5
                    oval(hue,(14*sin(a)).roundToInt(),(14*cos(a)).roundToInt(),0,9,20,7,-i*72,.54f,n=6,rings=4)
                }
                oval(0xFFFABA,0,0,6,13,13,7,n=10)
            }
            Cinder.ICE->{
                oval(hue,0,0,0,24,36,22,n=4,rings=2)
                oval(WHITE,0,0,16,9,18,9,n=4,rings=2)
            }
            Cinder.BUD->for(s in listOf(-1,1)){
                oval(hue,11*s,3,0,12,29,10,-s*30,.34f,n=8)
                oval(0xFEFFAA,11*s,3,9,3,18,2,-s*30,.25f,n=6)
            }
            Cinder.ASH->{
                oval(0x331640,0,0,-4,32,32,16,n=9)
                for(s in listOf(-1,1)){
                    oval(hue,0,0,13,8,37,6,45*s,n=8)
                    oval(ROSE,0,0,19,3,29,3,45*s,n=6)
                }
            }
        }
    }
}
