package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Crown, polished girdle and pavilion. Shared mesh, scaled for tray, sockets and collections. */
internal object JewelCuts {
    const val RADIUS=.034f
    val models by lazy { Gem.entries.map(::cut) }
    private fun cut(gem:Gem):FurnitureGeometry{
        val mesh=FurnitureGeometry()
        val n=when(gem){Gem.ROSE->12;Gem.JADE->8;Gem.SUN->10}
        val highlight=when(gem){Gem.ROSE->0xFFADC7;Gem.JADE->0xBEFFFF;Gem.SUN->0xFFFFAC}
        fun point(i:Int,f:Float,y:Float):Point {
            val angle=PI*2*i/n-PI*.5
            val u=when{
                gem==Gem.SUN && i%2==1->.57f
                gem==Gem.JADE && i%2==0->.752f
                else->1f
            }
            val r=RADIUS*f*u
            return Point(r*cos(angle).toFloat(),y*RADIUS,r*sin(angle).toFloat())
        }
        fun face(tone:Int,vararg p:Point)=mesh.surfaces.getOrPut(tone){FurnitureSurface()}.face(p.toList())
        val flat=Point(0f,.44f*RADIUS,0f)
        val keel=Point(0f,-.55f*RADIUS,0f)
        for(i in 0 until n){
            val a=point(i,1f,0f)
            val b=point(i+1,1f,0f)
            val c=point(i,1f,.075f)
            val d=point(i+1,1f,.075f)
            val e=point(i,.56f,.44f)
            val f=point(i+1,.56f,.44f)
            face(if(i%2==0)gem.shade else gem.tone,keel,a,b)
            face(0xFFBB37,a,c,d,b)
            face(if(i%3==2)gem.shade else gem.tone,c,e,d)
            face(if(i%3==1)gem.tone else highlight,e,f,d)
            face(if(i==0 || i==1)highlight else gem.tone,flat,f,e)
        }
        return mesh
    }
}
