package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Physical decor relative to the room's floor. Positive Z points towards the player. */
internal object GalleryWorkshop {
    const val SLATE=0x465060
    const val WOOD=0x68422E
    const val DARK=0x383D43
    const val BRONZE=0xB08450
    const val BRICK=0x76503F
    const val JADE=0x28655E
    const val GLASS=0x315369
    const val EMBERS=0xFF964F
    const val DAYLIGHT=0x68DDF4
    val finishes=mapOf(SLATE to ForgeFinish.SLATE,WOOD to ForgeFinish.OAK,DARK to ForgeFinish.BLUED,
        BRONZE to ForgeFinish.BRASS,BRICK to ForgeFinish.FIREBRICK,JADE to ForgeFinish.JADE)

    fun room()=FurnitureGeometry().apply {
        val w=6.9f;val d=7.2f;val h=3.5f
        // Overlapping returns prevent the MR background showing through at the corners.
        block(0f,-.082f,0f,w+.3f,.16f,d+.3f,SLATE)
        for(side in listOf(-1,1)){
            block(side*(w/2+.04f),h*.5f,0f,.14f,h+.06f,d+.22f,SLATE)
            block(0f,h*.5f,side*(d/2+.04f),w+.20f,h+.06f,.14f,SLATE)
            block(side*(w/2-.035f),.58f,0f,.09f,.075f,d,WOOD)
            block(0f,.58f,side*(d/2-.035f),w,.075f,.09f,WOOD)
            // A continuous physical tile size keeps individual masonry courses around 20 cm tall.
            val rock=surfaces.getValue(SLATE)
            for(axis in 0..1)for(row in 0 until 3)for(col in 0 until 6){
                val along=if(axis==0)w else d
                val a=-along/2+col*along/6
                val b=a+along/6
                val y=row*h/3;val yy=(row+1)*h/3
                fun pos(t:Float,v:Float)=if(axis==0)Point(t,v,side*(d/2-.034f)) else Point(side*(w/2-.034f),v,t)
                val corners=listOf(pos(a,y),pos(b,y),pos(b,yy),pos(a,yy))
                val uv=listOf(0f to 1f,1f to 1f,1f to 0f,0f to 0f)
                if((axis==0 && side<0) || (axis==1 && side>0))rock.face(corners,uv)
                else rock.face(corners.reversed(),uv.reversed())
            }
        }
        block(0f,h+.055f,0f,w+.22f,.15f,d+.22f,WOOD)
        // Broad pavers are individual raised stones, with the floor slab visible in their joints.
        for(z in -3..3)for(x in -3..3){
            val p=x*.96f+if(z%2==0)0f else .22f
            block(p,.001f,z*.99f,.951f,.014f,.979f,if((x+z)%4==0)DARK else SLATE,.002f)
        }
        // Arched ribs and brass keystones span the room at four bays.
        for(z in listOf(-3.39f,-1.55f,.64f,3.33f)){
            for(s in listOf(-1,1)){
                block(s*3.32f,1.35f,z,.22f,2.7f,.24f,WOOD,.022f)
                block(s*3.32f,.19f,z,.31f,.38f,.33f,SLATE,.023f)
                block(s*3.32f,2.37f,z,.28f,.11f,.28f,BRONZE,.014f)
                val spring=Point(s*3.32f,2.52f,z)
                val mid=Point(s*2.66f,3.04f,z)
                val crown=Point(s*.90f,3.40f,z)
                strut(spring,mid,.18f,.21f,WOOD,.015f)
                strut(mid,crown,.18f,.21f,WOOD,.015f)
                strut(crown,Point(0f,3.42f,z),.16f,.20f,WOOD,.015f)
            }
        }
        // High blue leaded lights shape the silhouette above the furniture.
        for(side in listOf(-1,1))for(x in listOf(-2.31f,0f,2.31f)){
            val z=side*3.535f
            block(x,2.18f,z,1.34f,1.05f,.065f,DARK,.015f)
            block(x,2.17f,z-side*.045f,1.18f,.88f,.039f,GLASS)
            for(n in -1..1)block(x+n*.31f,2.17f,z-side*.074f,.033f,.91f,.026f,BRONZE)
            block(x,2.17f,z-side*.074f,1.20f,.037f,.027f,BRONZE)
        }
        // Recessed forge mouth, a stepped hood and tapered chimney against the rear wall.
        val hx=.85f;val hz=-3.0f
        block(hx,.36f,hz,1.65f,.7f,.74f,BRICK,.042f)
        block(hx,.72f,hz,1.82f,.13f,.87f,SLATE,.017f)
        for(s in listOf(-1,1)){
            block(hx+s*.65f,1.03f,hz,.23f,.58f,.61f,BRICK,.023f)
            strut(Point(hx+s*.65f,1.3f,hz),Point(hx+s*.32f,1.61f,hz),.25f,.60f,BRICK,.025f)
        }
        block(hx,1.54f,hz,.71f,.19f,.57f,BRICK,.02f)
        block(hx,2.39f,hz-.12f,.52f,1.57f,.41f,DARK,.014f)
        for(y in listOf(1.73f,2.18f,2.74f))block(hx,y,hz-.12f,.55f,.039f,.44f,BRONZE)
        block(hx,1.04f,hz-.23f,1.16f,.59f,.10f,DARK)
        for(i in -4..4){
            strut(Point(hx+i*.115f,.782f,hz+.19f),Point(hx+i*.115f,.793f,hz-.11f),.014f,.024f,DARK)
            block(hx+i*.115f,.812f,hz+.11f,.096f,.053f,.092f,DARK,.008f)
        }
        block(hx,.81f,hz+.224f,1.14f,.040f,.035f,DARK)
    }
    fun lights()=FurnitureGeometry().apply{
        fun flame(x:Float,z:Float,h:Float,w:Float,lean:Float,color:Int){
            val s=surfaces.getOrPut(color){FurnitureSurface()}
            fun ring(dx:Float,y:Float,r:Float)=List(7){i->
                val angle=i*2.0*PI/7
                Point(x+dx+w*r*cos(angle).toFloat(),.796f+h*y,z+w*r*.57f*sin(angle).toFloat())
            }
            val rings=listOf(ring(0f,0f,.76f),ring(0f,.27f,1f),
                ring(lean*.28f,.54f,.58f),ring(lean,.79f,.25f),ring(lean*.70f,1f,.019f))
            for((a,b) in rings.zipWithNext())for(i in a.indices){
                val j=(i+1)%a.size
                s.face(listOf(a[i],b[i],b[j],a[j]))
            }
        }
        for(i in -5..5){
            val x=.85f+i*.089f
            val h=.14f+.066f*((i+6)*7%5)
            val bend=if(i%2==0).047f else -.048f
            flame(x,-2.99f,h,.056f,bend,0xFF733F)
            flame(x-.008f,-2.946f,h*.60f,.034f,-bend*.54f,0xFFD674)
        }
        for(side in listOf(-1,1))for(i in -1..1){
            val x=i*2.31f
            block(x,2.59f,side*3.449f,1.10f,.034f,.018f,DAYLIGHT)
            val jewel=if(i==0)0xFF8E3A else 0x16A8CC
            for(s in listOf(-1,1)){
                strut(Point(x,2.47f,side*3.441f),Point(x+s*.107f,2.30f,side*3.441f),.021f,.016f,jewel)
                strut(Point(x+s*.107f,2.30f,side*3.441f),Point(x,2.13f,side*3.441f),.021f,.016f,jewel)
            }
        }
    }
    val rackX=List(6){(it-2.5f)*.151f}
    const val rackY=1.19f
    fun rack()=FurnitureGeometry().apply {
        block(0f,1.18f,-.067f,1.08f,.84f,.066f,WOOD,.018f)
        block(0f,1.18f,-.025f,1.005f,.77f,.024f,DARK,.014f)
        for(side in listOf(-1,1)){
            block(side*.544f,.83f,-.069f,.085f,1.64f,.105f,WOOD,.012f)
            block(side*.544f,.046f,-.028f,.19f,.09f,.41f,SLATE,.013f)
            block(side*.544f,1.61f,-.069f,.112f,.086f,.137f,BRONZE,.009f)
            strut(Point(side*.54f,.37f,-.055f),Point(side*.54f,.063f,.15f),.041f,.037f,BRONZE)
        }
        for(y in listOf(.753f,1.61f)){
            block(0f,y,-.010f,1.13f,.068f,.117f,WOOD,.012f)
            block(0f,y,.053f,1.08f,.012f,.007f,BRONZE)
        }
        for(x in rackX){
            for(s in listOf(-1,1)){
                val base=Point(x+s*.043f,rackY+.085f,.0f)
                val elbow=Point(base.x,base.y,.061f)
                strut(base,elbow,.009f,.011f,BRONZE)
                strut(elbow,elbow+Point(0f,.018f,0f),.009f,.010f,BRONZE)
            }
            block(x,.842f,.010f,.095f,.035f,.014f,BRONZE)
        }
    }
    /** Front apron applique includes raised metalwork and a repeatable, visibly different motif. */
    fun enamelBand(width:Float,height:Float,style:ForgeAppearance)=FurnitureGeometry().apply{
        block(0f,0f,0f,width,height,.007f,style.secondary,.0018f)
        block(0f,0f,.005f,width-.014f,height-.008f,.004f,style.body,.0014f)
        for(s in listOf(-1,1))block(0f,s*(height/2-.002f),.006f,width,.004f,.003f,style.trim,.0005f)
        val repeat=maxOf(3,(width/(height*1.6f)).toInt())
        for(i in 0 until repeat){
            val x=width*((i+.5f)/repeat-.5f)
            val dx=minOf(height*.34f,width/repeat*.30f);val dy=height*.24f;val z=.0088f
            fun stroke(x0:Float,y0:Float,x1:Float,y1:Float)=strut(Point(x+x0,y0,z),Point(x+x1,y1,z),.0035f,.0025f,style.trim,.0004f)
            stroke(-dx,0f,0f,dy);stroke(0f,dy,dx,0f)
            if(style.shape==2){stroke(dx,0f,0f,-dy);stroke(0f,-dy,-dx,0f)}
            block(x,if(style.shape==1)-dy*.43f else 0f,z+.001f,.005f,.005f,.003f,style.glow)
        }
    }
}
