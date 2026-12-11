package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The two sets share the seat positions and attachment points of the workshop's oak furniture.
 * Only trestles scale with the floor height. All other fittings are specified in local metres. */
internal object WorkshopJoinery {
    private class Kit(a: ForgeAppearance) {
        val jade = a.shape == 1
        val panel = a.body
        val timber = a.secondary
        val metal = a.trim
        val jewel = a.glow
    }

    fun finishes(a: ForgeAppearance) = mapOf(
        a.body to if(a.shape==1) ForgeFinish.JADE else ForgeFinish.LAPIS,
        a.secondary to if(a.shape==1) ForgeFinish.HICKORY else ForgeFinish.BLUED,
        a.trim to if(a.shape==1) ForgeFinish.BRASS else ForgeFinish.STEEL
    )

    /** Five cloisonné feathers, each with a raised metal cell and a separate drop of glass. */
    private fun FurnitureGeometry.plume(x: Float, base: Float, z: Float, w: Float, h: Float, k: Kit) {
        for (i in -2..2) {
            val t = i * .566
            val u = sin(t).toFloat()
            val v = cos(t).toFloat()
            fun p(r: Float, lateral: Float) = x+.5f*w*(u*r+v*lateral) to base+h*(v*r-u*lateral)
            val peak = 1f-.039f*abs(i)
            val level=z-.0008f*abs(i)
            fun petal(b: Float, d: Float) = listOf(p(.10f+d,0f),p(.68f,-b),
                p(.832f,-b*.68f),p(peak-d,0f),p(.832f,b*.68f),p(.68f,b))
            relief(petal(.161f,0f),level,.016f,k.metal)
            relief(petal(.129f,.024f),level+.0018f,.003f,k.panel)
            relief(listOf(p(.35f,0f),p(.68f,-.065f),p(.80f,0f),p(.68f,.065f)),level+.003f,.002f,k.jewel)
        }
        turn(x,base+h*.082f,z-.011f,10,Turn(0f,h*.18f,k.metal),
            Turn(.015f,h*.173f,k.metal),Turn(.017f,h*.10f,k.jewel),facesFront=true)
    }

    /** Silver astrolabe. The pointer is a raised, two-tone hand crossing a graduated dial. */
    private fun FurnitureGeometry.astrolabe(x: Float, y: Float, z: Float, r: Float, k: Kit) {
        turn(x,y,z-.016f,16,Turn(0f,r,k.timber),Turn(.013f,r,k.metal),
            Turn(.015f,r*.91f,k.metal),Turn(.016f,r*.84f,k.panel),facesFront=true)
        for (i in 0..7) {
            val t=i*PI/4
            val u=cos(t).toFloat()
            val v=sin(t).toFloat()
            fun p(length: Float, breadth: Float) = x+r*(u*length-v*breadth) to y+r*(v*length+u*breadth)
            relief(listOf(p(.77f,-.076f),p(if(i%2==0) .30f else .59f,0f),p(.77f,.076f)),
                z+.0014f,.002f,if(i%2==0) k.metal else k.jewel)
        }
        val a=x-.175f*r to y+.103f*r
        val b=x+.175f*r to y-.103f*r
        relief(listOf(a,b,x+.50f*r to y+.866f*r),z+.004f,.003f,k.jewel)
        relief(listOf(b,a,x-.50f*r to y-.866f*r),z+.004f,.003f,k.metal)
        turn(x,y,z,8,Turn(0f,r*.151f,k.metal),Turn(.006f,r*.115f,k.timber),facesFront=true)
    }

    private fun FurnitureGeometry.table(k: Kit, id: FurnitureId) {
        val e = furnitureEnvelope(id)
        val w=2*e.halfX
        val z=e.halfZ
        val clip=if(k.jade) .011f else .023f
        val plateWidth=if(id==FurnitureId.BENCH) .052f else .035f
        for (s in listOf(-1,1)) {
            val x=s*(e.halfX-plateWidth*.54f)
            cutPanel(x,0f,.0055f,plateWidth,z*2-.034f,.020f,k.metal,clip,true)
            cutPanel(x,0f,.007f,plateWidth-.010f,z*2-.050f,.003f,k.panel,clip,true)
            for (v in listOf(-1,1)) {
                val end = s*(e.halfX-.039f)
                val offset = v*(z-.044f)
                if (k.jade) {
                    arcade(end,offset,.0086f,.041f,.041f,.007f,.010f,k.metal,10,
                        if(v==1)0.0 else PI,if(v==1)PI else 2*PI,true)
                } else {
                    cutPanel(end,offset,.0085f,.066f,.064f,.018f,k.metal,.020f,true)
                    cutPanel(end,offset,.010f,.047f,.048f,.003f,k.panel,.014f,true)
                }
            }
            val door=s*w*.299f
            val bw=w*.28f
            cutPanel(door,-.040f,z+.011f,bw,.068f,.036f,k.metal,clip)
            cutPanel(door,-.040f,z+.014f,bw-.010f,.058f,.005f,k.panel,clip)
            if(k.jade) plume(door,-.064f,z+.018f,bw*.76f,.054f,k)
            else astrolabe(door,-.041f,z+.020f,.031f,k)
        }
        cutPanel(0f,-.040f,z+.004f,w*.443f,.059f,.021f,k.timber,.014f)
        for (y in listOf(-.015f,-.065f)) rail(0f,y,z+.004f,w*.40f,.0023f,k.metal,6)
    }

    private fun FurnitureGeometry.header(k: Kit) {
        val u = BOARD_TRIM_WIDTH*.5f
        val v = BOARD_TRIM_HEIGHT*.5f
        for (s in listOf(-1,1)) {
            val x=s*(u+.014f)
            cutPanel(x,0f,.004f,.020f,2*v+.033f,.026f,k.metal,.006f)
            cutPanel(x,0f,.009f,.012f,2*v-.013f,.008f,k.panel,.005f)
            cutPanel(0f,s*(v+.011f),.005f,2*u+.028f,.011f,.021f,k.metal,.004f)
            if (k.jade) {
                plume(x,v+.012f,.013f,.080f,.039f,k)
                continue
            }
            for (corner in listOf(-1,1)) {
                val y=corner*(v+.019f)
                pin(Point(x-s*.064f,y,.005f), Point(x,v*corner,.005f),.005f,k.panel)
                pin(Point(x,y,.005f),Point(x+s*.017f,corner*(v-.041f),.005f),.005f,k.metal)
            }
        }
        if(k.jade) {
            arcade(0f,v+.011f,.009f,.349f,.034f,.006f,.016f,k.panel,16)
            plume(0f,v+.012f,.017f,.243f,.069f,k)
        }
        else {
            cutPanel(0f,v+.016f,.008f,.343f,.025f,.027f,k.panel,.011f)
            astrolabe(0f,v+.049f,.019f,.045f,k)
        }
    }

    private fun FurnitureGeometry.gallery(k: Kit) {
        for (x in GalleryWorkshop.rackX) {
            // Scabbard-shaped bays never extend into the blade plane or the selection plaques.
            val outline = listOf(x-.067f to 1.51f,x to 1.557f,x+.067f to 1.51f,
                x+.061f to .928f,x to .875f,x-.061f to .928f)
            relief(outline,-.008f,.016f,k.panel)
            for (s in listOf(-1,1)) {
                pin(Point(x+s*.062f,.935f,-.007f),Point(x+s*.068f,1.515f,-.007f),.0033f,k.metal,6)
            }
            if(k.jade) plume(x,1.458f,-.002f,.136f,.082f,k)
            else astrolabe(x,1.487f,-.002f,.043f,k)
        }
        for(s in listOf(-1,1)) {
            val x=s*.531f
            cutPanel(x,1.16f,.018f,.066f,.719f,.045f,k.metal,.022f)
            cutPanel(x,1.16f,.023f,.051f,.683f,.012f,k.panel,.019f)
            if(k.jade) {
                plume(x,1.602f,.048f,.163f,.141f,k)
            } else {
                val apex = Point(x+s*.059f,1.292f,-.038f)
                strut(Point(x,.735f,-.038f),apex,.041f,.068f,k.timber,.004f)
                strut(apex,Point(x,1.602f,-.038f),.037f,.066f,k.metal,.004f)
            }
        }
        cutPanel(0f,1.593f,.045f,.989f,.078f,.025f,k.panel,.026f)
        if(k.jade) {
            arcade(0f,1.597f,.018f,.497f,.147f,.014f,.027f,k.metal,24)
            plume(0f,1.593f,.053f,.589f,.176f,k)
        } else {
            for(s in listOf(-1,1)) {
                pin(Point(s*.406f,1.612f,.038f),Point(0f,1.731f,.038f),.010f,k.metal,8)
                astrolabe(s*.412f,1.595f,.056f,.043f,k)
            }
            astrolabe(0f,1.673f,.052f,.103f,k)
        }
    }

    private fun FurnitureGeometry.cradles(k: Kit) {
        for (p in trayOreTargets) {
            val x=p.x
            cutPanel(x,.067f,-.116f,.182f,.091f,.026f,k.panel,if(k.jade) .015f else .027f)
            val n=if(k.jade) 16 else 8
            for ((r,level,finish) in listOf(Triple(.091f,.0338f,k.metal),Triple(.086f,.035f,k.panel))) {
                arcade(x,0f,level,r,r,.007f,.014f,finish,n,end=2*PI,horizontal=true)
            }
            if(k.jade) plume(x,.040f,-.110f,.154f,.078f,k)
            else astrolabe(x,.071f,-.109f,.040f,k)
        }
        for(s in listOf(-1,1)) {
            val x=s*.31f
            pin(Point(x,.079f,-.133f),Point(x,.109f,-.132f),.0054f,k.metal)
            pin(Point(x,.026f,.12f),Point(x,.059f,.12f),.0054f,k.metal)
            pin(Point(x,.109f,-.132f),Point(x,.059f,.12f),.0054f,k.metal)
        }
    }

    fun casing(slot: SkinSlot,a: ForgeAppearance) = FurnitureGeometry().apply {
        val k = Kit(a)
        when(slot) {
            SkinSlot.BOARD -> header(k)
            SkinSlot.RACK -> gallery(k)
            SkinSlot.TRAY -> cradles(k)
            SkinSlot.BENCH, SkinSlot.TRIBUTE, SkinSlot.RELIC -> table(k,FurnitureId.valueOf(slot.name))
            SkinSlot.HAMMER -> Unit
        }
    }

    fun trestle(id: FurnitureId,a: ForgeAppearance) = FurnitureGeometry().apply {
        val k=Kit(a)
        val pad=requireNotNull(furnitureFootprint(id))
        val r=if(id==FurnitureId.BENCH) .046f else .034f
        val x=pad.halfWidth-r
        val z=pad.halfDepth-r
        for(s in listOf(-1,1)) {
            val u=s*x
            block(u,-.036f,0f,r*2,.072f,pad.halfDepth*2,k.timber,.006f)
            block(u,-.958f,0f,r*2,.084f,pad.halfDepth*2,k.timber,.006f)
            if(k.jade) {
                // Hourglass supports with a bronze binding, splayed knees and broad feet.
                turn(u,0f,0f,10,Turn(-.931f,r*1.46f,k.metal),Turn(-.853f,r*1.20f,k.panel),
                    Turn(-.786f,r*.92f,k.timber),Turn(-.574f,r*.83f,k.metal),Turn(-.548f,r*1.23f,k.panel),
                    Turn(-.412f,r*1.23f,k.metal),Turn(-.388f,r*.83f,k.timber),Turn(-.186f,r*.98f,k.panel),
                    Turn(-.111f,r*1.24f,k.metal),Turn(-.044f,r*1.47f,k.timber))
                for (d in listOf(-1,1)) {
                    val outer=d*z
                    val neck=d*.018f
                    pin(Point(u,-.371f,neck),Point(u,-.062f,outer),.58f*r,k.panel,8)
                    pin(Point(u,-.617f,neck),Point(u,-.941f,outer),.65f*r,k.panel,8)
                }
                plume(u,-.521f,r*1.24f,2*r,.101f,k)
            } else {
                // Two different planes permit the crossed braces to meet at a through-pin.
                for(v in listOf(-1,1)) {
                    val axis=u+v*r*.37f
                    strut(Point(axis,-.943f,-v*z),Point(axis,-.049f,v*z),r*.745f,r*1.10f,k.timber,.004f)
                    pin(Point(axis,-.727f,-v*z*.53f),Point(axis,-.247f,v*z*.56f),r*.56f,k.panel)
                }
                rail(u,-.496f,0f,r*2.2f,r*1.27f,k.metal,10)
                pin(Point(u,-.492f,0f),Point(u,-.492f,r*1.33f),.022f,k.timber)
                astrolabe(u,-.492f,r*1.45f,r*1.16f,k)
            }
        }
        val shelf=id==FurnitureId.TRAY || id==FurnitureId.RELIC
        // Tie the end frames together above the knees, including on the narrow ore table.
        block(0f,-.038f,0f,2*x,.065f,r*1.62f,k.timber,.004f)
        cutPanel(0f,0f,-.69f,x*2+.035f,z*(if(shelf)1.55f else 1.16f),.046f,k.timber,.021f,true)
        for(s in listOf(-1,1)) {
            val edge=if(shelf) .726f else .534f
            rail(0f,-.690f,s*z*edge,2*x,.008f,k.metal,8)
            val knee=if(k.jade) -.366f else -.496f
            pin(Point(s*x*.58f,-.057f,0f),Point(s*x,knee,0f),r*.58f,k.timber,8)
        }
    }
}
