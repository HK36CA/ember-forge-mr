package com.pondledger.mr

import kotlin.math.abs

/** Longitudinal sections of a forged display piece, in real bench metres. The upper
 * faces are shared with swept hammer contact, including the curved sabre's spine. */
internal class GallerySword private constructor(private val sections:List<Row>,
                                                private val grooved:Boolean=true,private val rimY:Float=0f) {
    private data class Row(val x:Float,val center:Float,val left:Float,val right:Float,val ridge:Float)
    // Each groove has a near wall, a recessed flat and a far wall. The hammer sees these same facets.
    private val fractions=if(grooved)listOf(-1f,-.48f,-.40f,-.29f,-.22f,0f,.22f,.29f,.40f,.48f,1f)
        else listOf(-1f,0f,1f)
    private val stride=fractions.size+1
    private fun bevel(s:Row,f:Float):Point{
        val depth=if(grooved && abs(f) in .29f.. .40f)minOf(.00145f,s.ridge*.19f) else 0f
        return Point(s.x,rimY+(s.ridge-rimY)*(1f-abs(f))-depth,
            s.center+1.18f*f*(if(f>=0)s.right else s.left))
    }
    val vertices=sections.flatMap{s->fractions.map{bevel(s,it)}+Point(s.x,-.004f,s.center)}
    val top=buildList {
        for(i in 0 until sections.lastIndex)for(j in 0 until fractions.lastIndex){
            val a=i*stride+j
            addAll(listOf(a,a+1,a+stride,a+stride,a+1,a+stride+1))
        }
    }
    val indices=top+buildList {
        for(i in 0 until sections.lastIndex){
            val a=i*stride;val r=a+fractions.lastIndex;val bottom=r+1
            addAll(listOf(bottom,a,bottom+stride,bottom+stride,a,a+stride,r,bottom,r+stride,r+stride,bottom,bottom+stride))
        }
        val k=vertices.size-stride
        for(j in 0 until fractions.lastIndex)addAll(listOf(j,stride-1,j+1,k+j,k+j+1,k+stride-1))
    }
    val uvs=vertices.map{(it.x+.337f)/.455f to .5f-it.z*6.5f}
    val heatUvs by lazy {
        val start=sections.first().x
        val span=sections.last().x-start
        vertices.mapIndexed{index,p->(p.x-start)/span to (1f+fractions.getOrElse(index%stride){0f})*.5f}
    }
    private fun sample(x:Float):Row{
        val right=sections.indexOfFirst{it.x>=x}.let{if(it<0)sections.lastIndex else it.coerceAtLeast(1)}
        val a=sections[right-1];val b=sections[right]
        val t=((x-a.x)/(b.x-a.x)).coerceIn(0f,1f)
        fun lerp(v:Float,w:Float)=v+(w-v)*t
        return Row(x,lerp(a.center,b.center),lerp(a.left,b.left),lerp(a.right,b.right),lerp(a.ridge,b.ridge))
    }
    fun topPoint(x:Float,fraction:Float=0f):Point{
        val s=sample(x)
        val next=fractions.indexOfFirst{it>=fraction}.let{if(it<0)fractions.lastIndex else it.coerceAtLeast(1)}
        val a=fractions[next-1];val b=fractions[next]
        val t=((fraction-a)/(b-a)).coerceIn(0f,1f)
        return bevel(s,a)*(1f-t)+bevel(s,b)*t
    }
    companion object{
        private val x=floatArrayOf(-.326f,-.262f,-.207f,-.132f,-.060f,.019f,.066f,.091f,.109f)
        private val spans=listOf(
            floatArrayOf(.0006f,.018f,.024f,.027f,.030f,.033f,.036f,.026f,.022f),
            floatArrayOf(.0006f,.024f,.040f,.047f,.039f,.028f,.029f,.036f,.025f),
            floatArrayOf(.0007f,.016f,.032f,.035f,.034f,.030f,.029f,.029f,.024f),
            floatArrayOf(.0008f,.028f,.025f,.037f,.027f,.041f,.048f,.031f,.024f))
        const val BLANK_ID=4
        private val profiles=spans.mapIndexed { shape,widths -> x.indices.map{i->
            val center=if(shape==2)listOf(-.045f,-.032f,-.020f,-.010f,-.003f,0f,.001f,.001f,0f)[i] else 0f
            val left=widths[i]*if(shape==2).61f else 1f
            val right=widths[i]*if(shape==2)1.42f else 1f
            Row(x[i],center,left,right,if(i==0).0007f else .0055f+.0043f*i/8f)
        } }
        val shapes=profiles.map{GallerySword(it)}
        // Hammered bar with broad blunt ends; all future products start from exactly this mesh.
        private val blank=GallerySword(listOf(
            Row(-.213f,0f,.022f,.022f,.0083f),Row(-.202f,0f,.035f,.035f,.012f),
            Row(-.165f,0f,.037f,.037f,.0128f),Row(.061f,0f,.037f,.037f,.0128f),
            Row(.100f,0f,.035f,.035f,.012f),Row(.111f,0f,.023f,.023f,.0083f)),false,.0068f)
        val surfaces=shapes+blank+profiles.map{GallerySword(it,false)}
        fun surfaceId(stage:BladeStage,shape:Int)=when{
            stage==BladeStage.BLANK->BLANK_ID
            stage<BladeStage.FULLER->BLANK_ID+1+shape
            else->shape
        }
        fun workpiece(stage:BladeStage,shape:Int)=surfaces[surfaceId(stage,shape)]
    }

    fun fittings(shape:Int,motif:Int,stage:BladeStage=BladeStage.FINISHED)=FurnitureGeometry().apply{
        if(stage==BladeStage.BLANK)return@apply
        if(stage<BladeStage.FITTED){
            // A plain exposed tang carries no clue about the hilt that will eventually be fitted.
            block(.150f,0f,0f,.083f,.006f,.013f,IRON_TANG,.0015f)
        }else{
        // An oval leather grip with shaped ferrules and a faceted pommel. Rail axes match the blade.
        rail(.164f,.002f,0f,.090f,.0115f,HIDE,12)
        for(i in 0..8)if(i==0 || i==8 || stage==BladeStage.FINISHED)
            rail(.125f+.0095f*i,.002f,0f,if(i==0 || i==8).005f else .0018f,
                if(i==0 || i==8).014f else .0121f,if(i==0 || i==8)TRIM else INK,12)
        rail(.112f,.002f,0f,.016f,.019f,TRIM,10)
        rail(.218f,.002f,0f,.018f,if(shape==1 || shape==3).024f else .019f,TRIM,if(shape==3)6 else 10)
        if(stage==BladeStage.FINISHED)rail(.229f,.002f,0f,.0065f,.0135f,GEM,8)
        for(sign in listOf(-1,1)){
            val endX=listOf(.097f,.081f,.146f,.073f)[shape]
            val span=listOf(.072f,.081f,.066f,.092f)[shape]
            val root=Point(.112f,.002f,sign*.006f)
            val joint=Point(.108f,.002f,sign*.041f)
            val tip=Point(endX,.005f,sign*span)
            strut(root,joint,.015f,.014f,TRIM)
            strut(joint,tip,.010f,.010f,TRIM)
            if((shape==1 || shape==3) && stage==BladeStage.FINISHED)strut(joint,Point(.093f,.004f,sign*(span-.009f)),.004f,.005f,GEM)
            if(shape==2 && sign==1){
                val knuckle=Point(.186f,.003f,.049f)
                strut(tip,knuckle,.007f,.008f,TRIM)
                strut(knuckle,Point(.212f,.003f,.013f),.006f,.008f,TRIM)
            }
        }}
        if(stage<BladeStage.EDGED)return@apply
        // Inlays follow each bevel rather than floating over the active target.
        fun stripe(x0:Float,f0:Float,x1:Float,f1:Float,half:Float,role:Int=ENGRAVING){
            val surface=surfaces.getOrPut(role){FurnitureSurface()}
            val rise=Point(0f,.00019f,0f)
            val corners=listOf(topPoint(x0,f0-half),topPoint(x0,f0+half),topPoint(x1,f1+half),topPoint(x1,f1-half)).map{it+rise}
            surface.face(corners)
        }
        for(s in listOf(-1,1))for((a,b) in sections.zipWithNext()){
            stripe(a.x,s*.909f,b.x,s*.909f,.083f,POLISHED_EDGE)
            if(stage>=BladeStage.FULLER && a.x>=-.262f && b.x<=.091f)
                stripe(a.x,s*.346f,b.x,s*.346f,.048f,FULLER_STEEL)
        }
        if(stage<BladeStage.PATTERNED)return@apply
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
internal const val POLISHED_EDGE=0xBCC8D0
internal const val FULLER_STEEL=0x384350
internal const val IRON_TANG=0x4E4745
internal const val ENGRAVING=0xB6D1B2
