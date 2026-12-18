package com.pondledger.mr

import com.pondledger.mr.HearthGeometry.oval
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** All positions belong to the bench. The UI and 3D guide share the very same sequence. */
data class MoonCue(val run:TaleRun,val chapter:Int,val deliver:Boolean=false){
    fun ready(strikes:Int)=run.canCatch(strikes)
    fun glyph()=when{
        deliver->4
        run.next>=0->run.next
        else->3
    }
    companion object{
        internal fun from(g:ForgeGame?,book:TaleBook,choice:Int):MoonCue?{
            if(g==null || g.phase!=Phase.FORGE || !book.available(g.lantern.id))return null
            val task=g.lantern.task ?:return null
            val ready=task.missing(g).isEmpty() && (!book.cleared(g.lantern.id) || g.bladePrecisionHits>=task.starGoal)
            val tint=choice.takeIf{it in 0..7 && book.passed(it)} ?: (g.lantern.id/6)
            return MoonCue(g.lantern,tint,ready)
        }
    }
}

/** Handmade lantern with an elliptical, continuously unwrapped silk shade.
 * This uses millimetres like HearthGeometry, +Z faces the visitor. */
internal object MoonRabbit{
    val origin=Point(-.443f,.320f,-.118f)
    val targets=listOf(origin+Point(.015f,.030f,.038f),origin+Point(.025f,-.021f,.070f))
    val colors=listOf(0xFF631F,0x0EF4FF,0xF455FF,0xFFD338,0x66FF77)
    val chapters=listOf(0xF52143,0x08CDC7,0xFF9514,0x96F521,0x248CFF,0xAD49FF,0x20E2FF,0xFF398F)
    val names=listOf("灯市红","碧水蓝","金钟橙","玉兰青","云车蓝","晶塔紫","鲸波碧","霞光粉")
    private const val CREAM=0xFFF3C9
    private const val EYE=0x281032
    private const val ROSE=0xFF7691
    private const val GOLD=0xFFBC34
    private const val RED=0xE1232C
    private const val SILK=0xEB220E
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,SILK to ForgeFinish.MOON_SILK)
    fun shade()=FurnitureGeometry().apply{
        val part=surfaces.getOrPut(SILK){FurnitureSurface()}
        val rows=listOf(-98 to 31,-93 to 46,-84 to 58,-68 to 68,-50 to 71,
            -31 to 68,-17 to 61,-6 to 46,-3 to 33)
        fun point(a:Int,i:Int,extra:Float=0f):Point{
            val t=2*PI*a/32-PI*.5
            val r=rows[i].second+extra
            return Point(r*cos(t).toFloat(),rows[i].first.toFloat(),r*.83f*sin(t).toFloat())*.001f
        }
        for(i in 0 until rows.lastIndex)for(j in 0 until 32){
            val v=1f-i/8f
            val u=j/32f
            part.face(listOf(point(j,i),point(j,i+1),point(j+1,i+1),point(j+1,i)),
                listOf(u to v,u to v-.125f,u+.03125f to v-.125f,u+.03125f to v))
            if(j%4==2)strut(point(j,i,.5f),point(j,i+1,.5f),.0025f,.0025f,GOLD,.0005f)
        }
        oval(GOLD,0,-97,0,43,5,37,n=20)
        oval(GOLD,0,-6,0,55,6,46,n=20)
        oval(EYE,0,-51,58,39,39,8,n=24)
        oval(GOLD,0,-51,56,43,43,7,n=24)
        for(s in listOf(-1,1)){
            oval(CREAM,s*55,-27,39,15,24,13,-s*19)
            oval(ROSE,s*54,-32,51,6,6,2,n=8)
        }
        oval(CREAM,0,-34,-59,27,22,21)
    }
    fun head()=FurnitureGeometry().apply{
        oval(CREAM,0,0,0,68,52,52,taper=.085f,n=24,rings=14)
        for(s in listOf(-1,1)){
            oval(ROSE,42*s,-12,39,11,5,3,s*8)
            oval(0xFFFDF4,s*10,-13,51,12,9,5)
            oval(RED,s*9,34,37,6,14,3,-s*33)
        }
        oval(GOLD,0,29,47,10,11,3)
        oval(RED,0,30,49,6,7,3)
        oval(EYE,0,-23,47,5,4,2)
        oval(ROSE,0,-8,57,5,4,3,taper=-.16f)
    }
    fun eyes()=FurnitureGeometry().apply{
        for(s in listOf(-1,1)){
            oval(0x762C40,s*26,0,47,9,12,5,-s*6)
            oval(EYE,s*26,1,49,8,10,4)
            oval(0xFFFFFF,s*26-2,5,53,3,3,2,n=8)
            oval(GOLD,s*26+2,-6,53,2,2,1,n=6)
        }
    }
    fun ear()=FurnitureGeometry().apply{
        oval(CREAM,0,31,0,17,46,13,taper=.07f,n=14,rings=10)
        oval(ROSE,0,33,10,10,34,5,taper=.08f)
        oval(GOLD,0,10,0,19,4,15)
    }

    fun ribbon()=FurnitureGeometry().apply{
        for(s in listOf(-1,1)){
            oval(RED,s*27,-7,40,28,11,11,-s*14)
            oval(RED,s*51,74,19,14,8,11,-s*22)
            oval(RED,s*69,-55,5,7,20,30)
        }
        oval(RED,0,-8,52,12,10,10)
    }
    fun tail()=FurnitureGeometry().apply{
        strut(Point(0f,0f,0f),Point(0f,-.041f,0f),.004f,.004f,RED,.0007f)
        oval(GOLD,0,-23,0,9,9,9)
        oval(RED,0,-48,0,10,18,9,taper=.22f)
        oval(GOLD,0,-35,0,10,3,10)
    }
    /** A dark unlit edge makes the colour readable in both sunlight and camera passthrough. */
    fun beads()=FurnitureGeometry().apply{
        block(0f,0f,0f,.152f,.023f,.013f,EYE,.004f)
        for(s in listOf(-1,1)){
            strut(Point(s*.06f,.001f,0f),Point(s*.032f,.052f,-.034f),.003f,.003f,GOLD,.0006f)
            oval(GOLD,76*s,0,0,6,10,7)
        }
        for(i in -2..2)oval(GOLD,i*28,0,6,11,11,5,n=12,rings=5)
    }
    fun drop()=FurnitureGeometry().apply{oval(0xFFFFFF,0,0,0,8,8,5,n=10,rings=5)}
    fun icon(n:Int)=FurnitureGeometry().apply{
        val color=colors[n]
        fun stroke(x:Int,y:Int,a:Int,b:Int,w:Int){
            strut(Point(x.toFloat(),y.toFloat(),0f)*.001f,Point(a.toFloat(),b.toFloat(),0f)*.001f,w*.001f,.004f,color,.0008f)
        }
        when(n){
            0->{
                oval(color,-4,0,0,15,26,4,-12,.37f)
                oval(color,13,-6,0,8,19,4,-19,.31f)
                oval(0xFFF083,-3,-12,5,7,12,3,-10,.21f)
            }
            1->for(dy in listOf(-10,8)){
                stroke(-26,dy-4,-12,dy+6,7)
                stroke(-13,dy+6,10,dy-5,7)
                stroke(9,dy-5,25,dy+6,7)
            }
            2->{
                val top=Point(0f,0f,.007f)
                val star=List(10){i->
                    val r=if(i%2==0).031f else .013f
                    Point(r*cos(PI*(.5+i/5.0)).toFloat(),r*sin(PI*(.5+i/5.0)).toFloat(),0f)
                }
                repeat(10){i->surfaces.getOrPut(color){FurnitureSurface()}.face(listOf(top,star[i],star[(i+1)%10]))}
            }
            3->{
                oval(color,0,0,0,20,21,4,n=16)
                stroke(0,-25,0,26,6)
                stroke(-14,22,14,22,7)
            }
            else->{
                stroke(-23,-1,-6,-17,9)
                stroke(-9,-17,23,19,9)
            }
        }
    }
}
