package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A vaulted guildhall, built around the saved floor origin. All elevations face the nave. */
internal object GalleryWorkshop {
    const val SLATE = 0x465060
    const val WOOD = 0x68422E
    const val DARK = 0x383D43
    const val BRONZE = 0xB08450
    const val BRICK = 0x76503F
    const val JADE = 0x28655E
    private const val RACK_BACK = 0x976C48
    private const val COPPER = 0xB36B40
    private const val NIGHT = 0x162436
    private const val SKY = 0x4299AE
    private const val CLOUD = 0xB8EDEF
    private const val RIDGE = 0x23506C
    private const val SUN = 0xFFD37B
    private const val COAL = 0xEB5427
    private const val HOT = 0xFF9E39
    val finishes = mapOf(
        SLATE to ForgeFinish.SLATE, WOOD to ForgeFinish.OAK, RACK_BACK to ForgeFinish.HICKORY,
        DARK to ForgeFinish.BLUED, BRONZE to ForgeFinish.BRASS, BRICK to ForgeFinish.FIREBRICK,
        JADE to ForgeFinish.JADE, COPPER to ForgeFinish.COPPER
    )

    data class Lamp(
        val name: String, val socket: Point, val hue: Int,
        val lumens: Float, val radius: Float, val outletBelow: Float = 0f
    )
    val lamps = listOf(
        Lamp("AmberTaskPendant", Point(-.89f,2.31f,.60f), 0xFFE0AB, 1820f, 6.2f, .265f),
        Lamp("DaylightPendant", Point(1.45f,2.55f,-.16f), 0xD6E8FF, 1630f, 6.4f, .265f),
        Lamp("HearthFire", Point(.85f,1.06f,-2.50f), 0xFF9D56, 830f, 4.6f)
    )

    private fun FurnitureGeometry.lanterns(lit: Boolean) {
        for (lamp in lamps.take(2)) {
            val (x,y,z) = lamp.socket
            if (lit) {
                val glass = lamp.hue
                turn(x,y,z,8,Turn(-.123f,.065f,glass),Turn(-.063f,.143f,glass),
                    Turn(.097f,.146f,glass),Turn(.146f,.097f,glass))
            } else {
                // Chains meet the solid ceiling. The open lower reflector clears the light origin.
                pin(Point(x,y+.215f,z),Point(x,3.63f,z),.010f,DARK)
                turn(x,y,z,8,Turn(.089f,.168f,BRONZE),Turn(.111f,.167f,COPPER),
                    Turn(.184f,.061f,DARK),Turn(.198f,.064f,BRONZE),Turn(.223f,.023f,BRONZE))
                turn(x,y,z,8,Turn(-.174f,.024f,BRONZE),Turn(-.130f,.092f,DARK),
                    Turn(-.065f,.163f,BRONZE),Turn(-.047f,.160f,BRONZE))
                repeat(8) { i ->
                    val t = PI*i/4
                    val u = cos(t).toFloat()
                    val v = sin(t).toFloat()
                    pin(Point(x+.149f*u,y-.059f,z+.149f*v),
                        Point(x+.151f*u,y+.102f,z+.151f*v),.006f,DARK,5)
                }
            }
        }
    }

    private fun FurnitureGeometry.paving() {
        block(0f,-.10f,0f,7.08f,.16f,7.37f,DARK)
        // A staggered run of flagstones fills each course up to the wall.
        for (row in -4..4) for (column in -4..4) {
            val x = column*.86f + if (row % 2 == 0) 0f else .43f
            if (x > 3.52f) continue
            cutPanel(x,row*.806f,-.002f,.852f,.799f,.024f,SLATE,.029f,true)
        }
        // A concentric inlay over the mortar is flush with the feet of the furniture.
        for ((r,width) in listOf(2.21f to .069f,2.10f to .012f,1.83f to .022f)) {
            arcade(0f,0f,-.001f,r,r,width,.004f,if (width>.05f) DARK else BRONZE,
                64,end=2*PI,horizontal=true)
        }
        for (i in 0..31) {
            val a = i*PI/16
            val dx = cos(a).toFloat()
            val dz = sin(a).toFloat()
            val inner = if (i%4==0) 1.37f else 1.69f
            val u = if (i%4==0) .108f else .043f
            fun tip(r: Float, w: Float) = dx*r-dz*w to dz*r+dx*w
            relief(listOf(tip(2.085f,0f),tip(1.95f,u),tip(inner,0f),tip(1.95f,-u)),
                -.0001f,.003f,if (i%4==0) COPPER else BRONZE,true)
        }
    }

    private fun FurnitureGeometry.vault() {
        // The masonry envelope closes every corner. A physical UV tile is about 1.17 m wide.
        for (side in 0..3) {
            val span = if (side%2==0) 6.96f else 7.26f
            val offset = if (side%2==0) 3.59f else 3.44f
            wallBay(side, if (side==1) -offset else if (side==3) offset else 0f, 0f,
                if (side==0) -offset else if (side==2) offset else 0f) {
                block(0f,1.81f,-.071f,span+.12f,3.72f,.14f,SLATE)
                val stones = surfaces.getValue(SLATE)
                for (i in 0..5) for (j in 0..2) {
                    val left = (i-3)*span/6
                    val right = left+span/6
                    val base = j*1.23f
                    stones.face(listOf(Point(left,base,0f),Point(right,base,0f),
                        Point(right,base+1.23f,0f),Point(left,base+1.23f,0f)),
                        listOf(0f to 1f,1f to 1f,1f to 0f,0f to 0f))
                }
                block(0f,.132f,.038f,span,.264f,.09f,DARK,.013f)
                block(0f,.269f,.051f,span,.042f,.098f,BRONZE,.004f)
                block(0f,.799f,.042f,span,.110f,.083f,WOOD,.012f)
                block(0f,.866f,.050f,span,.024f,.094f,COPPER)
                block(0f,2.93f,.067f,span,.134f,.136f,WOOD,.013f)
            }
        }
        block(0f,3.70f,0f,7.10f,.16f,7.39f,RACK_BACK)
        for (z in listOf(-3.34f,-1.59f,.01f,1.67f,3.35f)) {
            arcade(0f,2.26f,z+.105f,3.375f,1.35f,.162f,.21f,WOOD,22)
            arcade(0f,2.26f,z+.118f,3.256f,1.230f,.026f,.026f,BRONZE,22)
            for (sign in listOf(-1,1)) {
                val x = sign*3.296f
                turn(x,0f,z,8,Turn(-.003f,.18f,SLATE),Turn(.21f,.18f,DARK),
                    Turn(.274f,.145f,WOOD),Turn(.315f,.127f,BRONZE),Turn(.352f,.127f,WOOD),
                    Turn(2.088f,.110f,BRONZE),Turn(2.122f,.122f,WOOD),
                    Turn(2.23f,.183f,DARK),Turn(2.285f,.183f,BRONZE))
                strut(Point(sign*3.25f,1.89f,z),Point(sign*2.607f,2.952f,z),.092f,.135f,WOOD,.007f)
            }
            cutPanel(0f,3.511f,z+.136f,.212f,.206f,.26f,BRONZE,.035f)
        }
        for (i in -3..3) {
            val t = i*PI/9
            val x = 3.30f*sin(t).toFloat()
            val y = 2.30f+1.25f*cos(t).toFloat()
            block(x,y,0f,.126f,.115f,7.22f,WOOD,.012f)
        }
    }

    /** A miniature landscape is assembled from glass panes behind the lead ribs of each lancet. */
    private fun FurnitureGeometry.window(glass: Boolean, phase: Int) {
        val spring = 2.13f
        if (glass) {
            val arc = List(17) { i ->
                val a=i*PI/16
                .595f*cos(a).toFloat() to spring+.661f*sin(a).toFloat()
            }
            relief(listOf(-.595f to 1.05f,.595f to 1.05f)+arc,.032f,.014f,SKY)
            turn(0f,2.370f,.037f,24,Turn(0f,.175f,SUN),Turn(.006f,.175f,SUN),facesFront=true)
            if (phase!=0) {
                turn(.069f*phase,2.407f,.044f,20,Turn(0f,.158f,SKY),Turn(.002f,.158f,SKY),facesFront=true)
            }
            fun ridge(x: Float, y: Float, radius: Float, z: Float, color: Int) {
                val right = minOf(.595f,x+radius)
                val left = maxOf(-.595f,x-radius)
                val base = 1.13f
                val slope = (y-base)/radius
                val profile = listOf(left to 1.05f,right to 1.05f,
                    right to y-(right-x)*slope, x to y, left to y-(x-left)*slope)
                relief(profile,z,.0015f,color)
            }
            val peak=-.204f+phase*.226f
            ridge(peak,2.066f,.64f,.048f,RIDGE)
            ridge(.329f-.10f*phase,1.887f,.62f,.051f,RIDGE)
            relief(listOf(peak-.097f to 1.923f,peak to 2.066f,peak+.102f to 1.916f),
                .054f,.0015f,CLOUD)
            ridge(-.012f+.137f*phase,1.714f,.76f,.056f,NIGHT)
            ridge(.53f,1.61f-.13f*phase,.60f,.059f,NIGHT)
            ridge(-.50f,1.56f+.11f*phase,.50f,.062f,NIGHT)
            for (i in -2..2) {
                val cx=i*.227f
                val cy=1.79f+.119f*sin(i*2.1f+phase)
                relief(listOf(cx-.023f to cy,cx to cy-.047f,cx+.023f to cy,cx to cy+.047f),
                    .065f,.0015f,if(i==0) SUN else CLOUD)
            }
            return
        }
        for (s in listOf(-1,1)) {
            block(s*.636f,1.59f,.074f,.115f,1.11f,.15f,SLATE,.009f)
            block(s*.582f,1.59f,.116f,.028f,1.11f,.052f,BRONZE,.004f)
            block(s*.29f,1.879f,.095f,.029f,1.654f,.042f,DARK)
            block(s*.636f,spring,.094f,.175f,.096f,.196f,BRICK,.009f)
        }
        arcade(0f,spring,.146f,.699f,.766f,.126f,.15f,SLATE)
        arcade(0f,spring,.162f,.593f,.660f,.025f,.056f,BRONZE)
        for (i in 1..7) {
            val t=i*PI/8
            arcade(0f,spring,.165f,.702f,.769f,.112f,.031f,
                if(i==4) BRONZE else DARK,1,t-.029,t+.029)
        }
        block(0f,1.035f,.100f,1.51f,.112f,.223f,WOOD,.012f)
        block(0f,1.107f,.097f,1.40f,.034f,.211f,BRONZE,.005f)
        block(0f,1.597f,.099f,1.169f,.031f,.047f,DARK)
        block(0f,spring,.103f,1.169f,.026f,.047f,DARK)
        arcade(0f,2.370f,.124f,.234f,.234f,.025f,.041f,BRONZE,20,end=2*PI)
        pin(Point(0f,2.60f,.101f),Point(0f,2.78f,.101f),.016f,DARK)
    }

    private fun FurnitureGeometry.windows(glass: Boolean) {
        wallBay(0,-2.25f,0f,-3.59f) { window(glass,0) }
        wallBay(0,2.54f,0f,-3.59f) { window(glass,-1) }
        for (s in listOf(-1,1)) {
            wallBay(2,s*2.26f,0f,3.59f) { window(glass,s) }
            wallBay(1,-3.44f,0f,s*2.47f) { window(glass,-s) }
            wallBay(3,3.44f,0f,s*.824f) { window(glass,s) }
        }
        if (glass) return
        wallBay(0,-.625f,0f,-3.59f) { banner() }
        for (s in listOf(-1,1)) {
            wallBay(1,-3.44f,0f,s*.826f) { if (s==1) banner() else stores() }
            wallBay(3,3.44f,0f,s*2.46f) { if (s==1) stores() else banner() }
        }
    }

    private fun FurnitureGeometry.banner() {
        rail(0f,2.695f,.126f,1.106f,.026f,BRONZE,10)
        for (s in listOf(-1,1)) {
            pin(Point(s*.47f,2.695f,0f),Point(s*.47f,2.695f,.15f),.032f,DARK)
            block(s*.317f,2.622f,.124f,.123f,.207f,.068f,JADE)
        }
        relief(listOf(-.436f to 2.58f,-.436f to 1.331f,0f to 1.033f,
            .436f to 1.331f,.436f to 2.58f),.142f,.016f,JADE)
        for (s in listOf(-1,1)) {
            val v=Point(s*.394f,1.353f,.147f)
            pin(Point(s*.394f,2.566f,.147f),v,.009f,BRONZE,5)
            pin(v,Point(0f,1.088f,.147f),.009f,BRONZE,5)
        }
        arcade(0f,1.940f,.158f,.301f,.301f,.021f,.020f,BRONZE,24,end=2*PI)
        for(i in 0..7) {
            val a=i*PI/4
            val u=cos(a).toFloat()
            val v=sin(a).toFloat()
            val length=if(i%2==0) .369f else .205f
            relief(listOf(-.057f*v to 1.94f+.057f*u,u*length to 1.94f+v*length,
                .057f*v to 1.94f-.057f*u),.166f,.019f,if(i%2==0) BRONZE else COPPER)
        }
        turn(0f,1.94f,.156f,8,Turn(0f,.090f,DARK),Turn(.031f,.064f,BRONZE),facesFront=true)
    }

    private fun FurnitureGeometry.stores() {
        for (s in listOf(-1,1)) block(s*.605f,1.54f,.067f,.084f,1.35f,.15f,WOOD)
        for ((i,y) in listOf(.94f,1.403f,1.851f).withIndex()) {
            block(0f,y,.178f,1.361f,.064f,.331f,RACK_BACK,.008f)
            block(0f,y,.343f,1.355f,.026f,.016f,BRONZE)
            for (s in listOf(-1,1)) strut(Point(s*.606f,y-.226f,.068f),
                Point(s*.606f,y-.022f,.298f),.049f,.046f,DARK)
            for (j in -2..2) {
                val x=j*.237f
                val h=.21f+.073f*cos((j+i*3)*2.446f)
                val finish=if ((i+j)%2==0) JADE else BRICK
                turn(x,y+.032f,.205f,9,Turn(0f,.065f,DARK),Turn(.035f,.081f,finish),
                    Turn(.79f*h,.091f,finish),Turn(h,.053f,BRONZE),Turn(h+.027f,.065f,DARK))
            }
        }
    }

    private fun FurnitureGeometry.hearth() {
        val x = .85f
        block(x,.342f,-3.085f,1.825f,.688f,.856f,BRICK,.042f)
        block(x,.057f,-3.018f,1.986f,.122f,1.013f,SLATE,.025f)
        block(x,.720f,-3.029f,2.017f,.106f,.976f,SLATE,.025f)
        block(x,.650f,-2.65f,1.865f,.047f,.107f,COPPER)
        // Chimney flares into the voussoirs of the opening; a recess gives the fire real depth.
        block(x,1.273f,-3.415f,1.44f,1.05f,.137f,DARK,.018f)
        for (s in listOf(-1,1)) {
            block(x+s*.757f,1.031f,-3.046f,.283f,.583f,.785f,BRICK,.019f)
            block(x+s*.756f,1.306f,-3.016f,.358f,.104f,.842f,SLATE,.013f)
            block(x+s*.756f,.844f,-3.013f,.337f,.133f,.831f,SLATE,.010f)
            pin(Point(x+s*.722f,.895f,-2.636f),Point(x+s*.722f,1.283f,-2.636f),.032f,COPPER)
            cutPanel(x+s*.70f,.332f,-2.628f,.280f,.330f,.051f,DARK,.053f)
            for (i in -1..1) block(x+s*.70f,.336f+i*.067f,-2.596f,.198f,.018f,.020f,BRONZE)
        }
        // The arch is built from separate wedge stones with a deeper central keystone.
        for (i in 0..10) {
            val a = PI*i/11
            arcade(x,1.309f,if(i==5)-2.543f else -2.607f,.898f,.726f,.267f,.85f,
                if (i==5) SLATE else BRICK,3,a+.002,a+PI/11-.002)
        }
        arcade(x,1.309f,-2.587f,.647f,.485f,.042f,.08f,BRONZE,24)
        arcade(x,1.309f,-2.584f,.904f,.730f,.035f,.082f,COPPER,24)
        turn(x,1.889f,-3.064f,8,Turn(0f,.502f,DARK),Turn(.113f,.505f,COPPER),
            Turn(.158f,.510f,DARK),Turn(.473f,.287f,BRONZE),Turn(.495f,.301f,DARK),
            Turn(1.691f,.249f,COPPER),Turn(1.755f,.282f,COPPER))
        for (y in listOf(2.69f,3.21f)) turn(x,y,-3.064f,8,
            Turn(0f,.297f,BRONZE),Turn(.042f,.297f,BRONZE))
        // Fire grate, ash cleanout and hinges.
        cutPanel(x,.364f,-2.634f,.856f,.369f,.045f,DARK,.055f)
        cutPanel(x,.364f,-2.622f,.764f,.284f,.019f,BRICK,.034f)
        rail(x,.364f,-2.555f,.401f,.020f,BRONZE)
        for (s in listOf(-1,1))
            pin(Point(x+s*.19f,.364f,-2.631f),Point(x+s*.19f,.364f,-2.55f),.035f,DARK)
        for(i in -5..5) {
            val u=x+i*.104f
            pin(Point(u,.783f,-3.23f),Point(u,.788f,-2.702f),.018f,DARK,6)
            pin(Point(u,.791f,-2.726f),Point(u,.939f,-2.673f),.011f,DARK,6)
        }
        rail(x,.859f,-2.693f,1.159f,.017f,BRONZE)
        // Split wood is visible on the two sides of the fire.
        for (s in listOf(-1,1)) {
            val cx=x+s*1.273f
            block(cx,.070f,-3.092f,.711f,.145f,.748f,WOOD,.017f)
            for (side in listOf(-1,1)) block(cx+side*.331f,.328f,-3.092f,.041f,.584f,.699f,DARK)
            for (level in 0..2) for (j in 0 until 4-level) {
                val u = cx+(j-(3-level)*.5f)*.148f
                pin(Point(u,.215f+level*.121f,-3.382f),Point(u,.218f+level*.121f,
                    -2.776f + .053f*sin(j*2f+level)),.077f,if (j%2==0) RACK_BACK else WOOD,8)
            }
        }
    }

    private fun FurnitureGeometry.coals() {
        // Irregular, twisted tongues share three material batches across the entire hearth.
        fun tongue(x: Float, z: Float, h: Float, w: Float, lean: Float, color: Int) {
            val skin = surfaces.getOrPut(color) { FurnitureSurface() }
            fun section(dx: Float, dy: Float, r: Float) = List(6) { n ->
                val angle = n*PI/3 + dy
                Point(x+dx+w*r*cos(angle).toFloat(),.786f+h*dy,z+w*r*.61f*sin(angle).toFloat())
            }
            val rings = listOf(section(0f,0f,.73f),section(0f,.22f,1f),section(lean,.53f,.64f),
                section(-lean*.28f,.758f,.31f),section(-lean*.7f,1f,.021f))
            for ((lo,hi) in rings.zipWithNext()) for (n in lo.indices) {
                val j=(n+1)%lo.size
                skin.face(listOf(lo[n],hi[n],hi[j],lo[j]))
            }
        }
        for (i in -5..5) {
            val h=.32f+.183f*cos(i*2.64f)+.051f*sin(i*1.52f)
            val dx=.064f*sin(i*1.43f+.24f)
            val x=.85f+i*.099f
            tongue(x,-3.089f,h+.164f,.091f,dx,COAL)
            tongue(x-.028f,-2.970f,h,.066f,-dx,HOT)
            tongue(x+.022f,-2.908f,h*.59f,.052f,dx*.67f,SUN)
            turn(x,0f,-2.842f+i%3*.032f,6,Turn(.779f,.082f,COAL),Turn(.832f,.052f,HOT))
        }
    }

    private fun FurnitureGeometry.entry() {
        wallBay(2,0f,0f,3.59f) {
            for (i in -5..5) {
                val x = i*.136f
                val h = 1.88f+.624f*kotlin.math.sqrt(1f-x*x/.606f)
                block(x,h*.5f,.093f,.133f,h,.091f,WOOD,.007f)
            }
            for (s in listOf(-1,1)) {
                block(s*.787f,.949f,.156f,.149f,1.933f,.234f,SLATE,.015f)
                for (y in listOf(.326f,1.388f)) {
                    cutPanel(s*.466f,y,.166f,.535f,.099f,.046f,DARK,.042f)
                    for (u in listOf(.295f,.642f))
                        turn(s*u,y,.165f,8,Turn(0f,.024f,BRONZE),Turn(.020f,.017f,BRONZE),facesFront=true)
                }
            }
            arcade(0f,1.885f,.231f,.865f,.782f,.183f,.179f,SLATE,24)
            arcade(0f,1.885f,.246f,.739f,.663f,.026f,.054f,BRONZE,24)
            arcade(.251f,.919f,.244f,.084f,.101f,.018f,.026f,BRONZE,20,end=2*PI)
            turn(.251f,1.009f,.124f,8,Turn(0f,.045f,DARK),Turn(.104f,.031f,BRONZE),facesFront=true)
        }
    }

    fun room() = FurnitureGeometry().apply {
        paving()
        vault()
        windows(false)
        hearth()
        entry()
        lanterns(false)
    }

    fun lights() = FurnitureGeometry().apply {
        lanterns(true)
        windows(true)
    }

    /** Distinct from the fixed stained glass and lamps so only the fire breathes. */
    fun flames() = FurnitureGeometry().apply { coals() }

    val rackX = List(6) { (it-2.5f)*.151f }
    const val rackY = 1.19f

    fun rack() = FurnitureGeometry().apply {
        // The slats stop behind z=-.012, leaving a free plane for the interchangeable case.
        for (x in rackX) {
            cutPanel(x,1.193f,-.019f,.149f,.77f,.038f,RACK_BACK,.016f)
            arcade(x,1.487f,-.011f,.071f,.069f,.008f,.014f,BRONZE,10)
            for (s in listOf(-1,1)) {
                block(x+s*.066f,1.179f,-.015f,.008f,.619f,.019f,DARK)
                // Front saddle ends at z=.065; the actual decorated blade lies at z=.043.
                val base = Point(x+s*.043f,rackY+.085f,-.025f)
                val hook = Point(base.x,base.y,.060f)
                pin(base,hook,.0065f,BRONZE,8)
                pin(hook,hook+Point(0f,.019f,.006f),.0065f,BRONZE,8)
            }
            cutPanel(x,.842f,.016f,.118f,.040f,.042f,DARK,.010f)
            cutPanel(x,.842f,.0185f,.105f,.027f,.0035f,BRONZE,.007f)
        }
        for (s in listOf(-1,1)) {
            val x=s*.531f
            block(x,.038f,-.035f,.159f,.076f,.41f,WOOD,.011f)
            for (v in listOf(-1,1))
                block(x,.041f,-.035f+v*.174f,.171f,.082f,.048f,DARK,.007f)
            turn(x,0f,-.055f,8,Turn(.062f,.075f,DARK),Turn(.168f,.065f,BRONZE),
                Turn(.184f,.068f,WOOD),Turn(.668f,.042f,BRONZE),Turn(.709f,.062f,BRONZE),
                Turn(.76f,.062f,WOOD),Turn(1.556f,.057f,BRONZE),Turn(1.618f,.069f,DARK),
                Turn(1.646f,.064f,BRONZE),Turn(1.711f,.011f,BRONZE))
            strut(Point(x,.348f,-.054f),Point(x,.066f,.138f),.032f,.045f,BRONZE)
            strut(Point(x,.390f,-.061f),Point(s*.291f,.719f,-.061f),.043f,.042f,WOOD)
            block(s*.478f,1.190f,-.057f,.081f,.855f,.087f,WOOD,.007f)
            for (y in listOf(.80f,1.551f)) {
                block(s*.479f,y,.005f,.069f,.107f,.033f,BRONZE)
                turn(s*.479f,y,.019f,8,Turn(0f,.016f,DARK),Turn(.009f,.013f,RACK_BACK),facesFront=true)
            }
        }
        cutPanel(0f,.757f,.049f,1.135f,.116f,.157f,WOOD,.025f)
        cutPanel(0f,.757f,.054f,1.015f,.062f,.009f,DARK,.021f)
        for (y in listOf(.716f,.798f)) rail(0f,y,.046f,1.05f,.007f,BRONZE,8)
        cutPanel(0f,1.593f,.036f,1.137f,.092f,.159f,WOOD,.031f)
        arcade(0f,1.597f,-.001f,.497f,.147f,.031f,.083f,WOOD,24)
        arcade(0f,1.597f,.008f,.480f,.126f,.009f,.016f,BRONZE,24)
        for (s in listOf(-1,1)) {
            strut(Point(0f,1.603f,-.060f),Point(s*.239f,1.711f,-.060f),.017f,.027f,DARK)
        }
        turn(0f,1.671f,-.092f,12,Turn(0f,.050f,BRONZE),Turn(.11f,.041f,BRONZE),
            Turn(.116f,.033f,DARK),Turn(.12f,.019f,BRONZE),facesFront=true)
    }
}
