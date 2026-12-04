package com.pondledger.mr

import kotlin.math.abs

/** Longitudinal sections of a forged display piece, in real bench metres. The upper
 * faces are shared with swept hammer contact, including the curved sabre's spine. */
internal class GallerySword private constructor(private val sections:List<Row>) {
    private data class Row(val x:Float,val center:Float,val left:Float,val right:Float,val ridge:Float)
    val vertices=sections.flatMap { s -> listOf(Point(s.x,0f,s.center-s.left),
        Point(s.x,s.ridge,s.center),Point(s.x,0f,s.center+s.right),Point(s.x,-.004f,s.center)) }
    val top=buildList {
        for(i in 0 until sections.lastIndex){
            val a=i*4
            addAll(listOf(a,a+1,a+4,a+4,a+1,a+5,a+1,a+2,a+5,a+5,a+2,a+6))
        }
    }
    val indices=top+buildList {
        for(i in 0 until sections.lastIndex){
            val a=i*4
            addAll(listOf(a+3,a,a+7,a+7,a,a+4,a+2,a+3,a+6,a+6,a+3,a+7))
        }
        val k=vertices.size-4
        addAll(listOf(0,3,1,1,3,2,k,k+1,k+3,k+1,k+2,k+3))
    }
    val uvs=vertices.map{(it.x+.337f)/.455f to .5f-it.z*6.5f}
    private fun sample(x:Float):Row{
        val right=sections.indexOfFirst{it.x>=x}.coerceAtLeast(1)
        val a=sections[right-1];val b=sections[right]
        val t=((x-a.x)/(b.x-a.x)).coerceIn(0f,1f)
        fun lerp(v:Float,w:Float)=v+(w-v)*t
        return Row(x,lerp(a.center,b.center),lerp(a.left,b.left),lerp(a.right,b.right),lerp(a.ridge,b.ridge))
    }
    fun topPoint(x:Float,fraction:Float=0f):Point{
        val s=sample(x)
        val z=s.center+fraction*if(fraction>0)s.right else s.left
        return Point(x,s.ridge*(1-abs(fraction)),z)
    }
    companion object{
        private val x=floatArrayOf(-.326f,-.262f,-.207f,-.132f,-.060f,.019f,.066f,.091f,.109f)
        private val spans=listOf(
            floatArrayOf(.0006f,.018f,.024f,.027f,.030f,.033f,.036f,.026f,.022f),
            floatArrayOf(.0006f,.024f,.040f,.047f,.039f,.028f,.029f,.036f,.025f),
            floatArrayOf(.0007f,.016f,.032f,.035f,.034f,.030f,.029f,.029f,.024f),
            floatArrayOf(.0008f,.028f,.025f,.037f,.027f,.041f,.048f,.031f,.024f))
        val shapes=spans.mapIndexed { shape,widths -> GallerySword(x.indices.map{i->
            val center=if(shape==2)listOf(-.045f,-.032f,-.020f,-.010f,-.003f,0f,.001f,.001f,0f)[i] else 0f
            val left=widths[i]*if(shape==2).61f else 1f
            val right=widths[i]*if(shape==2)1.42f else 1f
            Row(x[i],center,left,right,if(i==0).0007f else .0055f+.0043f*i/8f)
        }) }
    }

    fun fittings(shape:Int,motif:Int)=FurnitureGeometry().apply{
        // An oval leather grip with shaped ferrules and a faceted pommel. Rail axes match the blade.
        rail(.164f,.002f,0f,.090f,.0115f,HIDE,12)
        for(i in 0..8)rail(.125f+.0095f*i,.002f,0f,if(i==0 || i==8).005f else .0018f,
            if(i==0 || i==8).014f else .0121f,if(i==0 || i==8)TRIM else INK,12)
        rail(.112f,.002f,0f,.016f,.019f,TRIM,10)
        rail(.218f,.002f,0f,.018f,if(shape==1 || shape==3).024f else .019f,TRIM,if(shape==3)6 else 10)
        rail(.229f,.002f,0f,.0065f,.0135f,GEM,8)
        for(sign in listOf(-1,1)){
            val endX=listOf(.097f,.081f,.146f,.073f)[shape]
            val span=listOf(.072f,.081f,.066f,.092f)[shape]
            val root=Point(.112f,.002f,sign*.006f)
            val joint=Point(.108f,.002f,sign*.041f)
            val tip=Point(endX,.005f,sign*span)
            strut(root,joint,.015f,.014f,TRIM)
            strut(joint,tip,.010f,.010f,TRIM)
            if(shape==1 || shape==3)strut(joint,Point(.093f,.004f,sign*(span-.009f)),.004f,.005f,GEM)
            if(shape==2 && sign==1){
                val knuckle=Point(.186f,.003f,.049f)
                strut(tip,knuckle,.007f,.008f,TRIM)
                strut(knuckle,Point(.212f,.003f,.013f),.006f,.008f,TRIM)
            }
        }
        // Inlays follow each bevel rather than floating over the active target.
        fun stripe(x0:Float,f0:Float,x1:Float,f1:Float,half:Float){
            val surface=surfaces.getOrPut(INK){FurnitureSurface()}
            val rise=Point(0f,.00038f,0f)
            val corners=listOf(topPoint(x0,f0-half),topPoint(x0,f0+half),topPoint(x1,f1+half),topPoint(x1,f1-half)).map{it+rise}
            surface.face(corners)
        }
        for(s in listOf(-1,1))for(i in 0..7){
            val x0=-.223f+i*.036f
            val x1=x0+.032f
            when(motif){
                0->stripe(x0,s*.48f,x1,s*.48f,.049f)
                1->stripe(x0,s*.70f,x1,s*.15f,.060f)
                2->{stripe(x0,s*.28f,x0+.015f,s*.67f,.050f);stripe(x0+.015f,s*.67f,x1,s*.28f,.050f)}
                else->{stripe(x0+.009f,s*.63f,x0+.016f,s*.26f,.075f);stripe(x0+.016f,s*.26f,x0+.024f,s*.62f,.070f)}
            }
        }
    }
}

// Fixed material role IDs, independent of the item's seed.
internal const val HIDE=0x503736
internal const val TRIM=0xA8844F
internal const val INK=0xCBC1A4
internal const val GEM=0x6FE3C4
