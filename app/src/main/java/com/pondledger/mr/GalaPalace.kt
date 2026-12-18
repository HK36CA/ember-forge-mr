package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Bits 0..17 hold three keepsakes per judge, bits 18..20 the central crown, bits 21..23 trophies. */
internal fun GalaBook.courtLights(run:ForgeGame?):Int{
    var lamps=0
    for(j in Judge.entries){
        val n=badge(j)
        val mark=when{n>=7->7;n>=5->3;n>0->1;else->0}
        lamps=lamps or (mark shl (j.ordinal*3))
    }
    val stars=when{
        run?.tournament==true->run.galaStars
        else->this.stars.maxOrNull() ?: 0
    }
    lamps=lamps or (((1 shl stars)-1) shl 18)
    for(d in Division.entries)if(track(d).last()>0)lamps=lamps or (1 shl (21+d.ordinal))
    return lamps
}

internal object GalaPalace{
    private const val GOLD=0xF9B839
    private const val SILK=0xFFFFFF
    private const val TEAL=0x088E94
    private const val RED=0xA20F36
    private const val WOOD=0x8A4633
    private const val BLACK=0x302344
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,SILK to ForgeFinish.DAMASK,TEAL to ForgeFinish.JADE,
        WOOD to ForgeFinish.OAK,BLACK to ForgeFinish.BLUED)
    val bearings=listOf(-45f,45f,-90f,90f,-135f,135f)
    val jewels=listOf(0xFFA036,0x4DFFD3,0xFF502E,0x42C3FF,0xD076FF,0xFF4987)
    val metals=listOf(0xE5934A,0xD7F0FF,0xFFDB31)
    private fun FurnitureGeometry.face(c:Int,p:List<Point>){
        val s=surfaces.getOrPut(c){FurnitureSurface()}
        s.face(p)
        s.face(p.asReversed())
    }
    private fun radial(a:Double,r:Float,y:Float)=Point(r*sin(a).toFloat(),y,r*cos(a).toFloat())
    private fun FurnitureGeometry.turn(c:Int,n:Int,vararg pairs:Pair<Float,Float>){
        val s=surfaces.getOrPut(c){FurnitureSurface()}
        val rows=pairs.map{(y,r)->List(n){radial(it*2*PI/n,r,y)}}
        for((u,v)in rows.zipWithNext())for(i in 0 until n){
            val j=(i+1)%n
            s.face(listOf(u[i],u[j],v[j],v[i]),listOf(0f to 1f,1f to 1f,1f to 0f,0f to 0f))
        }
        s.face(rows.first().asReversed())
        s.face(rows.last())
    }

    /** Each sash hangs in the gap between two roof supports. Only the cloth pivots at its top edge. */
    fun standard()=FurnitureGeometry().apply{
        turn(BLACK,8,-.006f to .22f,.22f to .195f,.32f to .11f,1.17f to .096f)
        turn(GOLD,8,1.15f to .112f,1.28f to .167f,1.34f to .14f)
        turn(RED,10,1.28f to .079f,2.84f to .057f,3.08f to .092f)
        turn(GOLD,10,2.9f to .082f,3.03f to .084f,3.16f to .038f,3.28f to .012f)
        rail(0f,2.91f,.106f,1.36f,.034f,GOLD,12)
        for(sign in listOf(-1,1)){
            rail(.63f*sign,2.91f,.106f,.074f,.062f,TEAL,10)
            strut(Point(0f,2.56f,.01f),Point(.44f*sign,2.91f,.095f),.04f,.042f,GOLD)
        }
    }
    fun banner(id:Int)=FurnitureGeometry().apply{
        val damask=surfaces.getOrPut(SILK){FurnitureSurface()}
        fun textile(u:Double,v:Double):Point{
            val x=(u-.5)*.99+.025*v*v
            val y= -v*(1.04+.22*(1.0-abs(2*u-1)))
            val z=(.031*sin(5*PI*u+2.8*v)+.045*sin(PI*v)+.070*v+.015*sin(PI*u))*v
            return Point(x.toFloat(),y.toFloat(),z.toFloat())
        }
        fun uv(u:Double,v:Double)=((id%3+.02+.96*u)/3).toFloat() to ((id/3+.02+.96*v)/2).toFloat()
        for(i in 0..11)for(k in 0..7){
            val a=i/12.0
            val b=(i+1)/12.0
            val t=k/8.0
            val u=(k+1)/8.0
            val panel=listOf(textile(a,t),textile(a,u),textile(b,u),textile(b,t))
            val mapping=listOf(uv(a,t),uv(a,u),uv(b,u),uv(b,t))
            damask.face(panel,mapping)
            damask.face(panel.asReversed(),mapping.asReversed())
            if(k==7){
                val e=Point(0f,-.034f,0f)
                face(GOLD,listOf(panel[1],panel[2],panel[2]+e,panel[1]+e))
            }
        }
        for(sign in listOf(-1,1)){
            val u=if(sign<0)0.0 else 1.0
            var p=textile(u,0.0)
            for(k in 1..8){
                val q=textile(u,k/8.0)
                val e=Point(sign*.026f,0f,0f)
                face(GOLD,listOf(p,q,q+e,p+e))
                p=q
            }
            for(j in 0..2){
                val a=p+Point(j*.022f*sign,0f,0f)
                val b=a+Point(sign*(.008f+.021f*j),-.26f+.034f*j,.073f)
                face(if(j==1)GOLD else RED,listOf(a,a+Point(.021f,0f,0f),b+Point(.037f,0f,0f),b))
            }
        }
    }

    fun crown()=FurnitureGeometry().apply{
        turn(GOLD,24,-.18f to .40f,-.13f to .44f,-.07f to .438f)
        turn(TEAL,24,-.092f to .433f,.027f to .467f,.062f to .468f)
        turn(GOLD,24,.036f to .466f,.063f to .491f,.083f to .485f)
        for(i in 0..11){
            val a=i*PI/6
            val p=radial(a,.483f,.07f)
            val r=radial(a,.554f,.18f)
            val h=if(i%2==0).46f else .30f
            val top=radial(a,.633f,h)
            val vertex=radial(a,.591f,.244f)
            for(sign in listOf(-1,1)){
                val side=radial(a+sign*.218,.539f,.181f)
                val edge=radial(a+sign*.249,.482f,.066f)
                face(GOLD,listOf(p,edge,side,r))
                face(GOLD,listOf(r,side,vertex))
                face(if(i%2==0)RED else TEAL,listOf(side,vertex,top))
                strut(side,top,.017f,.017f,GOLD)
            }
        }
        for(x in -1..1)rail(x*.247f,-.026f,.455f,.135f,.063f,BLACK,10)
    }
    fun plinth()=FurnitureGeometry().apply{
        turn(BLACK,10,0f to .28f,.22f to .26f,.36f to .18f,.88f to .135f)
        turn(GOLD,10,.86f to .16f,.93f to .22f,.976f to .25f)
        turn(TEAL,10,.954f to .27f,1.02f to .27f)
    }
    fun trophy(index:Int)=FurnitureGeometry().apply{
        val hue=metals[index]
        turn(hue,12,0f to .169f,.066f to .155f,.131f to .065f,.232f to .042f,.29f to .127f,.36f to .162f,.46f to .198f,.488f to .20f)
        turn(RED,12,.088f to .13f,.14f to .091f)
        turn(BLACK,12,.488f to .165f,.496f to .17f)
        for(sign in listOf(-1,1)){
            val tip=Point(sign*.272f,.512f,0f)
            strut(Point(sign*.087f,.269f,0f),tip,.037f,.045f,hue)
            strut(Point(sign*.153f,.431f,0f),tip,.038f,.036f,hue)
        }
    }
}
