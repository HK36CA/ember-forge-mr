package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Furniture fittings use station-local metres. The interchangeable trestles use the same
 * unit-height floor frame as the original legs, so they still disappear on a real table. */
internal object WorkshopJoinery {
    private class Kit(val a:ForgeAppearance) {
        val jade = a.shape == 1
        val panel = a.body
        val timber = a.secondary
        val metal = a.trim
        val jewel = a.glow
    }

    fun finishes(a:ForgeAppearance) = mapOf(a.body to if(a.shape==1) ForgeFinish.JADE else ForgeFinish.LAPIS,
        a.secondary to if(a.shape==1) ForgeFinish.HICKORY else ForgeFinish.BLUED,
        a.trim to if(a.shape==1) ForgeFinish.BRASS else ForgeFinish.STEEL)

    /** Convex panels extruded perpendicular to their display plane, with clockwise/CCW normalized caps. */
    private fun FurnitureGeometry.panel(points:List<Pair<Float,Float>>, depth:Float, thickness:Float,
                                         color:Int, horizontal:Boolean=false) {
        val skin=surfaces.getOrPut(color){FurnitureSurface()}
        val area=points.indices.sumOf { i->
            val p=points[i]; val q=points[(i+1)%points.size]
            (p.first*q.second-q.first*p.second).toDouble()
        }
        val outline=if((area>0.0)==!horizontal)points else points.reversed()
        fun ring(d:Float)=outline.map{(u,v)->if(horizontal)Point(u,d,v) else Point(u,v,d)}
        val bottom=ring(depth-thickness*.5f);val top=ring(depth+thickness*.5f)
        skin.face(bottom.reversed());skin.face(top)
        for(i in top.indices){
            val j=(i+1)%top.size
            skin.face(listOf(bottom[i],bottom[j],top[j],top[i]))
        }
    }
    private fun FurnitureGeometry.facet(x:Float,y:Float,z:Float,w:Float,h:Float,d:Float,
                                         color:Int,horizontal:Boolean=false) {
        val outline=listOf(-.36f to -.5f,.36f to -.5f,.5f to -.30f,.5f to .30f,
            .36f to .5f,-.36f to .5f,-.5f to .30f,-.5f to -.30f)
        panel(outline.map{(u,v)->x+u*w to y+v*h},z,d,color,horizontal)
    }
    /** Seven separate enamel cells share a brass fan hinge. */
    private fun FurnitureGeometry.fan(x:Float,y:Float,z:Float,w:Float,h:Float,k:Kit) {
        fun rim(i:Int,r:Float):Point {
            val t=PI*(1.0-i/7.0)
            return Point(x+w*.5f*r*cos(t).toFloat(),y+h*r*sin(t).toFloat(),z)
        }
        val hinge=Point(x,y,z)
        for(i in 0 until 7){
            val left=rim(i,1f);val right=rim(i+1,1f)
            panel(listOf(x to y,left.x to left.y,right.x to right.y),z,.011f,k.panel)
            strut(left+Point(0f,0f,.007f),right+Point(0f,0f,.007f),.005f,.004f,k.metal,.0005f)
        }
        for(i in 0..7) {
            val tip=rim(i,1f)+Point(0f,0f,.007f)
            strut(hinge+Point(0f,0f,.007f),tip,.0038f,.004f,k.metal,.0005f)
        }
        facet(x,y,z+.010f,w*.10f,h*.29f,.005f,k.jewel)
    }
    /** Eight-point navigator's rose with an alternating long and short ray. */
    private fun FurnitureGeometry.rose(x:Float,y:Float,z:Float,r:Float,k:Kit) {
        facet(x,y,z,r*2.05f,r*2.05f,.010f,k.metal)
        facet(x,y,z+.007f,r*1.85f,r*1.85f,.006f,k.panel)
        for(i in 0..7){
            val t=i*PI/4;val dx=cos(t).toFloat();val dy=sin(t).toFloat()
            val length=if(i%2==0)r*.89f else r*.62f
            panel(listOf(x-dy*r*.135f to y+dx*r*.135f,x+dx*length to y+dy*length,
                x+dy*r*.135f to y-dx*r*.135f),z+.012f,.002f,if(i%2==0)k.metal else k.jewel)
        }
    }
    fun casing(slot:SkinSlot,a:ForgeAppearance)=FurnitureGeometry().apply {
        val k=Kit(a)
        when(slot){
            SkinSlot.BOARD -> {
                val w=BOARD_TRIM_WIDTH;val y=BOARD_TRIM_HEIGHT*.5f
                for(s in listOf(-1,1)){
                    val x=s*(w*.5f+.014f)
                    if(k.jade){
                        block(x,0f,0f,.019f,y*2,.027f,k.timber)
                        fan(x,y+.003f,.010f,.084f,.043f,k)
                    }else{
                        strut(Point(x-s*.011f,-y-.014f,0f),Point(x+s*.016f,-y+.014f,0f),.017f,.023f,k.metal)
                        block(x+s*.014f,0f,0f,.015f,y*2-.022f,.024f,k.panel)
                        strut(Point(x+s*.016f,y-.014f,0f),Point(x-s*.011f,y+.014f,0f),.017f,.023f,k.metal)
                    }
                }
                block(0f,y+.012f,0f,w,.018f,.026f,k.metal)
                block(0f,-y-.012f,0f,w,.018f,.026f,k.timber)
                if(k.jade)fan(0f,y+.015f,.013f,.26f,.068f,k) else rose(0f,y+.044f,.015f,.044f,k)
            }
            SkinSlot.RACK -> {
                for(s in listOf(-1,1)){
                    strut(Point(s*.546f,.24f,.005f),Point(s*(if(k.jade).60f else .635f),1.23f,.005f),.048f,.070f,k.timber)
                    strut(Point(s*(if(k.jade).60f else .635f),1.23f,.005f),Point(s*.54f,1.617f,.005f),.045f,.065f,k.metal)
                }
                for(x in GalleryWorkshop.rackX){
                    facet(x,1.172f,-.006f,.142f,.69f,.008f,k.panel)
                    if(k.jade)fan(x,1.47f,.0005f,.142f,.087f,k)
                    else rose(x,1.47f,.001f,.040f,k)
                }
                if(k.jade){
                    fan(0f,1.64f,.002f,.82f,.16f,k)
                    for(s in listOf(-1,1))fan(s*.43f,1.63f,.002f,.28f,.095f,k)
                }else{
                    facet(0f,1.645f,.010f,1.13f,.14f,.060f,k.panel)
                    rose(0f,1.70f,.049f,.091f,k)
                }
            }
            SkinSlot.TRAY -> {
                for(p in trayOreTargets){
                    // Keep the centre of each ore pocket accessible from above and from the front.
                    if(k.jade){
                        fan(p.x,.081f,-.136f,.197f,.082f,k)
                        facet(p.x,0f,.0213f,.178f,.245f,.002f,k.panel,true)
                    }else{
                        facet(p.x,0f,.022f,.180f,.250f,.003f,k.metal,true)
                        facet(p.x,0f,.0245f,.164f,.228f,.002f,k.panel,true)
                        rose(p.x,.095f,-.131f,.044f,k)
                    }
                }
                for(s in listOf(-1,1)){
                    val y=if(k.jade).042f else .071f
                    strut(Point(s*.312f,y,-.14f),Point(s*.312f,.038f,.13f),.014f,.012f,k.metal)
                }
                block(0f,.023f,.170f,.606f,.024f,.007f,k.panel)
            }
            SkinSlot.BENCH,SkinSlot.RELIC,SkinSlot.TRIBUTE -> {
                val env=furnitureEnvelope(FurnitureId.valueOf(slot.name))
                val w=2*env.halfX;val d=2*env.halfZ;val z=env.halfZ+.008f
                // Outboard rails carry the top finish around the working surface without burying the tools.
                for(s in listOf(-1,1)){
                    val x=s*(env.halfX-.005f)
                    facet(x,0f,-.005f,.042f,d+.021f,.016f,k.metal,true)
                    facet(x,0f,.004f,.032f,d+.007f,.004f,k.panel,true)
                    val spread=if(k.jade).12f else .14f
                    for(v in listOf(-1,1)){
                        val outer=Point(s*(env.halfX+.012f),-.018f,v*(env.halfZ-.018f))
                        val mid=Point(s*(env.halfX-.015f),env.bottom+.025f,v*(env.halfZ-.021f))
                        val lower=Point(s*(env.halfX-w*spread),env.bottom+.004f,v*(env.halfZ-.025f))
                        strut(outer,mid,.024f,.038f,k.timber);strut(mid,lower,.024f,.032f,k.metal)
                    }
                }
                facet(0f,-.040f,z,w*.99f,.075f,.026f,k.timber)
                if(k.jade){
                    for(s in listOf(-1,1))fan(s*w*.30f,-.073f,z+.018f,w*.29f,.077f,k)
                }else{
                    facet(0f,-.038f,z+.017f,w*.91f,.065f,.012f,k.panel)
                    for(s in listOf(-1,1))rose(s*w*.31f,-.037f,z+.023f,.037f,k)
                }
            }
            SkinSlot.HAMMER -> Unit
        }
    }

    fun trestle(id:FurnitureId,a:ForgeAppearance)=FurnitureGeometry().apply{
        val k=Kit(a);val pad=furnitureFootprint(id)!!
        val x=pad.halfWidth-.026f;val z=pad.halfDepth-.021f
        val post=if(id==FurnitureId.BENCH).063f else .043f
        for(s in listOf(-1,1)){
            block(s*x,-.970f,0f,post*1.5f,.060f,z*2+.046f,k.timber,.005f)
            block(s*x,-.027f,0f,post*1.22f,.054f,z*2+.025f,k.metal,.004f)
            if(k.jade){
                // S-curved laminated end frames gather at the waist and flare to two contact feet.
                for(v in listOf(-1,1)){
                    val path=listOf(Point(s*x,-.045f,v*z),Point(s*(x-.018f),-.23f,v*z*.63f),
                        Point(s*(x-.027f),-.48f,v*z*.31f),Point(s*(x-.008f),-.70f,v*z*.49f),
                        Point(s*x,-.945f,v*z*.91f))
                    path.zipWithNext().forEach{(one,two)->strut(one,two,post,post,k.timber,.005f)}
                    block(s*(x-.027f),-.49f,v*z*.31f,post+.008f,.048f,post+.009f,k.metal)
                }
            }else{
                // Silver A-frame triangles are open at both ends of the trestle.
                for(v in listOf(-1,1)){
                    strut(Point(s*x,-.94f,v*z*.92f),Point(s*x,-.08f,0f),post*.82f,post,k.metal,.003f)
                    strut(Point(s*x,-.08f,0f),Point(s*x,-.037f,v*z),post*.7f,post*.69f,k.timber)
                    block(s*x,-.92f,v*z*.91f,post+.006f,.064f,post+.008f,k.panel)
                }
            }
        }
        val shelf=id==FurnitureId.TRAY || id==FurnitureId.RELIC
        facet(0f,0f,-.665f,x*2+.050f,z*(if(shelf)1.42f else .40f),if(shelf).041f else .052f,k.timber,true)
        if(!k.jade)for(s in listOf(-1,1)){
            strut(Point(s*x,-.661f,0f),Point(s*x*.29f,-.067f,0f),post*.57f,post*.58f,k.timber)
        }
    }
}
