package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The bow faces +X. The two paddle wheels turn as a single unit around the local Z axis. */
internal object SkyShip{
    private const val DECK=0x99502A
    private const val GILT=0xF9B334
    private const val HULL=0x372347
    private const val BEAM=0x6C3330
    private const val LIGHT=0xFFE38B
    private val silk=listOf(0xF14220,0x08D6D9,0x9F4EFF)
    val finish=mapOf(DECK to ForgeFinish.OAK,BEAM to ForgeFinish.HICKORY,HULL to ForgeFinish.BLUED,
        GILT to ForgeFinish.BRASS)+silk.associateWith{ForgeFinish.EMBROIDERY}
    private fun FurnitureGeometry.face(rgb:Int,points:List<Point>,double:Boolean=false){
        val skin=surfaces.getOrPut(rgb){FurnitureSurface()}
        skin.face(points)
        if(double)skin.face(points.asReversed())
    }
    private fun FurnitureGeometry.trim(a:Point,b:Point,w:Float=.003f,rgb:Int=GILT)=strut(a,b,w,w,rgb,w*.1f)
    private data class Frame(val x:Float,val y:Float,val z:Float,val h:Float)
    private fun Frame.contour(s:Float)=listOf(
        Point(x,y-h,0f),
        Point(x,y-h*.83f,z*.65f*s),
        Point(x,y-h*.44f,z*s),
        Point(x,y-h*.37f,z*1.04f*s),
        Point(x,y-.012f,z*.96f*s),
        Point(x,y,z*s)
    )
    fun hull()=FurnitureGeometry().apply{
        val stations=listOf(Frame(-.255f,.084f,.042f,.059f),Frame(-.209f,.051f,.064f,.080f),
            Frame(-.148f,.035f,.076f,.087f),Frame(-.038f,.026f,.082f,.089f),
            Frame(.081f,.030f,.078f,.087f),Frame(.157f,.047f,.063f,.078f),
            Frame(.224f,.085f,.032f,.060f), Frame(.262f,.122f,.004f,.039f))
        for(side in listOf(-1f,1f)){
            val rows=stations.map{it.contour(side)}
            for((a,b) in rows.zipWithNext()){
                for(i in 0..4){
                    val pts=listOf(a[i],b[i],b[i+1],a[i+1])
                    face(when(i){0,4->BEAM;2->GILT;else->HULL},if(side<0)pts.asReversed() else pts)
                }
                trim(a.last(),b.last(),.006f)
                trim(a.last()+Point(0f,.018f,0f),b.last()+Point(0f,.018f,0f))
                trim(a.last(),a.last()+Point(0f,.018f,0f),.004f,BEAM)
            }
        }
        for((a,b)in stations.zipWithNext())
            face(DECK,listOf(Point(a.x,a.y,-a.z),Point(a.x,a.y,a.z),Point(b.x,b.y,b.z),Point(b.x,b.y,-b.z)))
        for(f in listOf(stations.first(),stations.last()))
            face(BEAM,f.contour(1f)+f.contour(-1f).drop(1).asReversed(),true)
        // A recurved prow with a gilt cloud scroll.
        val scroll=List(16){i->
            val r=.037f-i*.0018f
            val t=i*.39-1.9
            Point(.249f+r*cos(t).toFloat(),.141f+r*sin(t).toFloat(),0f)
        }
        for((a,b)in scroll.zipWithNext())trim(a,b,.011f)
        block(-.146f,.072f,0f,.132f,.073f,.094f,BEAM)
        for(s in listOf(-1f,1f)){
            for(i in 0..5){
                val x= -.198f+.021f*i
                block(x,.080f,.048f*s,.014f,.028f,.005f,LIGHT)
                block(x,.080f,.052f*s,.0016f,.028f,.002f,BEAM)
            }
            for(j in 0..5){
                val u=j/6f
                val v=(j+1)/6f
                fun roof(t:Float,x:Float)=Point(-.146f+x*(.061f+.025f*t),
                    .157f-.057f*t+.011f*t*t+sqr(x)*.014f*t,.073f*s*t)
                for(k in -3..2){
                    val row=listOf(roof(u,k/3f),roof(v,k/3f),roof(v,(k+1)/3f),roof(u,(k+1)/3f))
                    face(HULL,row,true)
                    if(j==5)trim(row[1],row[2],.004f)
                }
            }
        }
        rail(-.146f,.157f,0f,.152f,.004f,GILT)
        trim(Point(-.18f,-.001f,0f),Point(-.18f,-.001f,.101f),.014f)
        trim(Point(-.18f,-.001f,0f),Point(-.18f,-.001f,-.101f),.014f)
    }
    private fun sqr(t:Float)=t*t

    fun sails(kind:Int)=FurnitureGeometry().apply{
        fun sail(x:Float,y:Float,h:Float,w:Float,steps:Int){
            trim(Point(x,.025f,0f),Point(x,y+h+.022f,0f),.009f,BEAM)
            trim(Point(x,y+h+.013f,0f),Point(x,y+h+.029f,0f),.012f)
            trim(Point(x,y+h+.004f,0f),Point(x+w*.37f,.061f,.046f),.0017f)
            fun at(t:Float,s:Float):Point{
                val swell=sin(t*PI).toFloat()
                val u=(s-.78f)*w*(.84f+.2f*swell-.25f*t)
                return Point(x+u+.011f*swell,y+t*h+(s-.5f)*(.024f-.084f*t),
                    .008f+sin(s*PI).toFloat()*(.032f+.012f*swell))
            }
            for(j in 0..steps){
                val a=j.toFloat()/steps
                for(k in 0..5){
                    val p=k/6f
                    val q=(k+1)/6f
                    val l=at(a,p)
                    val r=at(a,q)
                    trim(l,r,if(j==0 || j==steps).004f else .0025f)
                    if(j<steps){
                        val b=(j+1f)/steps
                        // Keep each stitched emblem continuous across the battens and inside its atlas cell.
                        fun uv(t:Float,s:Float)=((kind+.012f+.976f*s)/3f) to
                            (if(steps==6).813f-.65f*t else .213f-.20f*t)
                        val patch=listOf(l,r,at(b,q),at(b,p))
                        val coords=listOf(uv(a,p),uv(a,q),uv(b,q),uv(b,p))
                        surfaces.getOrPut(silk[kind]){FurnitureSurface()}.apply{
                            face(patch,coords)
                            face(patch.asReversed(),coords.asReversed())
                        }
                        if(k==0)trim(l,at(b,p),.002f)
                        if(k==5)trim(r,at(b,q),.002f)
                    }
                }
            }
            val top=Point(x,y+h+.011f,0f)
            face(if(kind==0)0xF64C22 else if(kind==1)0x28EFF7 else 0xC488FF,listOf(top,top+Point(-.085f,.017f,.017f),top+Point(-.024f,-.012f,.005f)),true)
        }
        sail(.018f,.125f,.237f,.224f,6)
        sail(.172f,.115f,.167f,.150f,5)
    }
    fun wheel()=FurnitureGeometry().apply{
        for(s in listOf(-1f,1f)){
            fun at(i:Int,r:Float,d:Float=.103f)=Point(r*cos(i*PI/12).toFloat(),r*sin(i*PI/12).toFloat(),s*d)
            for(i in 0..23){
                trim(at(i,.068f),at(i+1,.068f),.006f)
                trim(at(i,.053f),at(i+1,.053f),.003f,BEAM)
                if(i%3==0){
                    trim(at(i,0f),at(i,.063f),.005f)
                    trim(at(i,.067f,.09f),at(i,.067f,.118f),.012f,BEAM)
                }
            }
            block(0f,0f,.105f*s,.026f,.026f,.025f,GILT,.006f)
            block(0f,0f,.121f*s,.013f,.013f,.010f,LIGHT,.003f)
        }
    }
}
