package com.pondledger.mr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.abs
import kotlin.math.roundToInt

/** Render the sculpt from the guidebook angle. No camera input or user images are used. */
internal fun oceanPortrait(life:SeaLife):Bitmap{
    data class Tile(val corners:List<Point>,val color:Int,val z:Float)
    val tris=ArrayList<Tile>()
    val tilt=when(life){
        SeaLife.RAY->.91f
        SeaLife.TURTLE->.60f
        else->.26f
    }
    val cosine=kotlin.math.sqrt(1f-tilt*tilt)
    fun add(mesh:FurnitureGeometry,origin:Point){
        for((rgb,part) in mesh.surfaces){
            val verts=part.points.map{p->
                val v=p+origin
                val zz=v.z*.96f+v.x*.28f
                Point(v.x*.96f-v.z*.28f,v.y*cosine-zz*tilt,v.y*tilt+zz*cosine)
            }
            for(j in part.triangles.indices step 3){
                val a=verts[part.triangles[j]]
                val b=verts[part.triangles[j+1]]
                val c=verts[part.triangles[j+2]]
                val normal=(b-a).cross(c-a).unit() ?:continue
                if(abs(normal.z)<.005f)continue
                val key=normal*(if(normal.z<0f)-1f else 1f)
                val power=.54f+.60f*(key.x*.36f+key.y*.64f+key.z*.67f).coerceIn(0f,1f)
                fun shade(k:Int)=(((rgb shr k) and 255)*power).roundToInt().coerceIn(0,255)
                tris+=Tile(listOf(a,b,c),android.graphics.Color.rgb(shade(16),shade(8),shade(0)),(a.z+b.z+c.z)/3)
            }
        }
    }
    add(OceanGeometry.body(life),Point(0f,0f,0f))
    for(s in if(life==SeaLife.RAY || life==SeaLife.TURTLE)listOf(-1,1) else listOf(1)){
        add(OceanGeometry.appendage(life,s),OceanGeometry.hinge(life,s))
    }
    val out=Bitmap.createBitmap(640,448,Bitmap.Config.ARGB_8888)
    if(tris.isEmpty())return out
    val verts=tris.flatMap{it.corners}
    val lx=verts.minOf{it.x}
    val rx=verts.maxOf{it.x}
    val by=verts.minOf{it.y}
    val ty=verts.maxOf{it.y}
    val scale=minOf(605f/(rx-lx),415f/(ty-by))
    val canvas=Canvas(out)
    val path=Path()
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        style=Paint.Style.FILL_AND_STROKE
        strokeWidth=1.38f
        strokeJoin=Paint.Join.ROUND
    }
    for(t in tris.sortedBy{it.z}){
        path.rewind()
        paint.color=t.color
        for((i,v) in t.corners.withIndex()){
            val x=320+(v.x-(lx+rx)*.5f)*scale
            val y=224-(v.y-(ty+by)*.5f)*scale
            if(i==0)path.moveTo(x,y) else path.lineTo(x,y)
        }
        path.close()
        canvas.drawPath(path,paint)
    }
    return out
}
