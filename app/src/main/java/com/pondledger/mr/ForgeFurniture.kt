package com.pondledger.mr

/** Physical extent of the load-bearing pads, in the furniture's local metres. */
internal data class FurnitureFootprint(val bottom: Float, val halfWidth: Float, val halfDepth: Float)

internal fun furnitureFootprint(id: FurnitureId): FurnitureFootprint? = when (id) {
    FurnitureId.BENCH -> FurnitureFootprint(-.116f, .464f, .252f)
    FurnitureId.TRAY -> FurnitureFootprint(-.03848f, .288f, .1415f)
    FurnitureId.TRIBUTE -> FurnitureFootprint(-.087f, .218f, .168f)
    FurnitureId.RELIC -> FurnitureFootprint(-.105f, .248f, .207f)
    FurnitureId.BOARD -> null
}

internal data class FurnitureEnvelope(val halfX:Float,val halfZ:Float,val bottom:Float,val top:Float)
internal fun furnitureEnvelope(id:FurnitureId):FurnitureEnvelope=when(id){
    FurnitureId.BENCH->FurnitureEnvelope(.49f,.28f,-.116f,.204f)
    FurnitureId.TRAY->FurnitureEnvelope(.322f,.17f,-.03848f,.119f)
    FurnitureId.TRIBUTE->FurnitureEnvelope(.24f,.19f,-.087f,.285f)
    FurnitureId.RELIC->FurnitureEnvelope(.27f,.23f,-.105f,.322f)
    FurnitureId.BOARD->FurnitureEnvelope(BOARD_TRIM_WIDTH/2+.009f,.025f,-BOARD_TRIM_HEIGHT/2-.009f,BOARD_TRIM_HEIGHT/2+.009f)
}

internal const val BOARD_TRIM_WIDTH = .82f
internal const val BOARD_TRIM_HEIGHT = .40f
private const val OAK = 0x87553B
private const val CUT_WOOD = 0xB48154
private const val BLACK_IRON = 0x344048
private const val COPPER = 0xC78D54
private const val LEATHER = 0x744631
private const val SEAM = 0xC49769
private const val END_CAP = 0x986849
private const val STEEL = 0x8296A5
private const val WROUGHT = 0x4D5359
private const val FELT = 0x694246
private const val BRASS = 0xB79555
private const val PATINA = 0x647B73
private const val SLATE = 0x393D40

internal object ForgeFurniture {
    val finishes = mapOf(
        OAK to ForgeFinish.OAK, CUT_WOOD to ForgeFinish.OAK, END_CAP to ForgeFinish.HICKORY,
        BLACK_IRON to ForgeFinish.BLUED, WROUGHT to ForgeFinish.IRON, STEEL to ForgeFinish.STEEL,
        COPPER to ForgeFinish.COPPER, BRASS to ForgeFinish.BRASS, LEATHER to ForgeFinish.LEATHER,
        FELT to ForgeFinish.FELT, PATINA to ForgeFinish.ENAMEL, SLATE to ForgeFinish.SLATE
    )

    /** These four pads are also the upper joints for the floor trestles. */
    private fun FurnitureGeometry.feet(kind: FurnitureId, shoulder: Float) {
        val footprint = requireNotNull(furnitureFootprint(kind))
        val r = if (kind == FurnitureId.BENCH) .029f else .020f
        val bottom = footprint.bottom
        for (u in listOf(-1,1)) for (v in listOf(-1,1)) {
            val x = u*(footprint.halfWidth-r)
            val z = v*(footprint.halfDepth-r)
            turn(x,0f,z,8,Turn(bottom,r,BLACK_IRON),Turn(bottom+(shoulder-bottom)*.42f,r,COPPER),
                Turn(shoulder,r*.79f,BLACK_IRON))
        }
    }

    fun benchTop() = FurnitureGeometry().apply {
        // Edge-grain work block with transverse breadboard ends and a split tool well.
        cutPanel(0f,0f,-.028f,.959f,.541f,.036f,BLACK_IRON,.049f,true)
        repeat(7) { i ->
            val x = (i-3)*.122f
            block(x,-.015f,0f,.1208f,.030f,.527f,if(i%2==0) OAK else CUT_WOOD,.003f)
        }
        for (s in listOf(-1,1)) {
            cutPanel(.451f*s,0f,.001f,.077f,.558f,.048f,END_CAP,.018f,true)
            cutPanel(.452f*s,0f,.0021f,.039f,.398f,.004f,BLACK_IRON,.016f,true)
            for (z in listOf(-.117f,.0f,.117f)) {
                turn(.452f*s,.001f,z,8,Turn(0f,.009f,BRASS),Turn(.003f,.007f,BRASS))
            }
            block(0f,-.021f,s*.269f,.842f,.043f,.019f,OAK,.003f)
            block(0f,-.019f,s*.278f,.795f,.008f,.003f,BRASS,.0005f)
            for (v in listOf(-1,1)) {
                val x = s*.433f
                val z = v*.226f
                cutPanel(x,z,.0029f,.073f,.078f,.005f,BLACK_IRON,.015f,true)
                block(x,-.071f,z,.078f,.030f,.079f,OAK,.004f)
            }
        }
        cutPanel(0f,0f,-.054f,.922f,.504f,.030f,OAK,.030f,true)
        // A recessed iron tool rest behind the anvil. The tong hinge lands at x=.221, z=-.180.
        cutPanel(.264f,-.191f,.003f,.333f,.094f,.004f,BLACK_IRON,.018f,true)
        for (x in listOf(.14f,.376f)) block(x,.005f,-.18f,.010f,.007f,.077f,BRASS)
        feet(FurnitureId.BENCH,-.080f)
    }

    fun benchTrim() = FurnitureGeometry().apply {
        cutPanel(0f,-.056f,.264f,.904f,.064f,.055f,BLACK_IRON,.016f)
        cutPanel(0f,-.055f,.272f,.454f,.058f,.024f,OAK,.012f)
        cutPanel(0f,-.055f,.277f,.383f,.042f,.010f,CUT_WOOD,.011f)
        for (s in listOf(-1,1)) {
            val x = s*.331f
            cutPanel(x,-.054f,.269f,.189f,.057f,.029f,END_CAP,.010f)
            cutPanel(x,-.054f,.275f,.137f,.037f,.013f,BLACK_IRON,.016f)
            arcade(x,-.053f,.287f,.041f,.013f,.005f,.014f,BRASS,8,start=kotlin.math.PI,end=2*kotlin.math.PI)
            for (v in listOf(-1,1)) {
                turn(x+v*.038f,-.053f,.271f,8,
                    Turn(0f,.009f,BRASS),Turn(.017f,.006f,COPPER),facesFront=true)
                cutPanel(s*.448f,-.041f,v*.267f+.010f,.074f,.081f,.022f,WROUGHT,.017f)
                turn(s*.438f,-.045f,v*.276f-.004f,8,
                    Turn(0f,.012f,BLACK_IRON),Turn(.009f,.008f,BRASS),facesFront=true)
            }
        }
    }

    fun benchTongs() = FurnitureGeometry().apply {
        // One rein passes above the other at the brass rivet.
        for (side in listOf(-1f,1f)) {
            val joint = Point(.221f,.013f+side*.003f,-.180f)
            val bend = Point(.306f,.013f,-.180f+side*.021f)
            val grip = Point(.399f,.013f,-.180f+side*.027f)
            val knee = Point(.173f,.013f,-.180f-side*.025f)
            val tooth = Point(.135f,.013f,-.180f-side*.008f)
            pin(joint,bend,.0055f,WROUGHT,8)
            pin(bend,grip,.005f,STEEL,8)
            pin(bend+(grip-bend)*.14f,grip,.0072f,LEATHER,8)
            pin(joint,knee,.006f,BLACK_IRON,8)
            strut(knee,tooth,.011f,.013f,WROUGHT)
            pin(tooth,Point(.125f,.012f,-.180f-side*.003f),.005f,STEEL)
        }
    }

    fun tray() = FurnitureGeometry().apply {
        // Three brass-lined octagonal assay cups with open, low front rims.
        cutPanel(0f,0f,.002f,.637f,.329f,.031f,OAK,.029f,true)
        cutPanel(0f,0f,.006f,.609f,.297f,.012f,BLACK_IRON,.033f,true)
        feet(FurnitureId.TRAY,-.027f)
        for (s in listOf(-1,1)) {
            val flank = listOf(-.014f to .133f,-.014f to -.147f,.092f to -.147f,
                .090f to -.099f,.044f to .105f,.031f to .139f)
            cheek(s*.308f,.026f,flank,END_CAP)
            pin(Point(s*.309f,.093f,-.125f),Point(s*.309f,.041f,.123f),.005f,BRASS)
        }
        block(0f,.043f,-.142f,.590f,.092f,.030f,OAK,.005f)
        block(0f,.023f,.147f,.599f,.048f,.030f,OAK,.004f)
        for ((i,p) in trayOreTargets.withIndex()) {
            val x=p.x
            val cloth = listOf(LEATHER,FELT,BLACK_IRON)[i]
            cutPanel(x,0f,.017f,.186f,.241f,.014f,END_CAP,.033f,true)
            turn(x,0f,0f,12,Turn(.015f,.084f,BLACK_IRON),Turn(.022f,.087f,COPPER),
                Turn(.032f,.084f,BRASS),Turn(.033f,.077f,BLACK_IRON),
                Turn(.021f,.068f,cloth),Turn(.021f,.064f,cloth))
            cutPanel(x,.068f,-.122f,.176f,.080f,.024f,BLACK_IRON,.022f)
            arcade(x,.066f,-.117f,.059f,.044f,.006f,.010f,BRASS,10)
            cutPanel(x,.024f,.166f,.134f,.046f,.008f,BLACK_IRON,.012f)
            for (j in 0..i) {
                val cx=x+(j-i*.5f)*.025f
                relief(listOf(cx-.009f to .024f,cx to .012f,cx+.009f to .024f,cx to .036f),
                    .169f,.005f,listOf(STEEL,BRASS,PATINA)[i])
            }
        }
        for (x in listOf(-.099f,.099f)) {
            cheek(x,.012f,listOf(.004f to .136f,.004f to -.143f,.084f to -.143f,.040f to .136f),WROUGHT)
            pin(Point(x,.080f,-.125f),Point(x,.042f,.136f),.0045f,COPPER)
        }
    }

    fun sideTable(kind: FurnitureId) = FurnitureGeometry().apply {
        val env = furnitureEnvelope(kind)
        val w = env.halfX*2
        val d = env.halfZ*2
        val relic = kind==FurnitureId.RELIC
        val top = if (relic) SLATE else OAK
        val clip = if (relic) .060f else .032f
        cutPanel(0f,0f,-.046f,w-.018f,d-.015f,.023f,END_CAP,clip,true)
        cutPanel(0f,0f,-.035f,w-.007f,d-.008f,.016f,BRASS,clip,true)
        cutPanel(0f,0f,-.004f,w,d,.035f,top,clip,true)
        cutPanel(0f,0f,-.0016f,w-.030f,d-.030f,.005f,COPPER,clip*.78f,true)
        cutPanel(0f,0f,0f,w-.043f,d-.043f,.004f,top,clip*.69f,true)
        for (s in listOf(-1,1)) {
            cutPanel(s*w*.297f,-.037f,env.halfZ+.001f,w*.258f,.044f,.022f,BLACK_IRON,.014f)
            for (j in -1..1)
                turn(s*w*.298f+j*.024f,-.037f,env.halfZ+.0005f,8,
                    Turn(0f,.006f,BRASS),Turn(.005f,.005f,BRASS),facesFront=true)
        }
        if (relic) {
            for (s in listOf(-1,1)) {
                val x=s*.206f
                cutPanel(x,0f,.005f,.040f,.344f,.012f,BLACK_IRON,.017f,true)
                for (i in -2..2) {
                    val z = i*.055f
                    relief(listOf(x-.011f to z,x to z-.019f,x+.011f to z,x to z+.019f),
                        .007f,.004f,PATINA,true)
                }
            }
            arcade(0f,0f,.002f,.181f,.181f,.006f,.005f,BRASS,40,end=2*kotlin.math.PI,horizontal=true)
        } else {
            cutPanel(0f,.015f,.0015f,.331f,.322f,.004f,LEATHER,.063f,true)
            arcade(0f,.015f,.003f,.157f,.157f,.003f,.003f,BRASS,32,end=2*kotlin.math.PI,horizontal=true)
            for (i in -3..3) {
                val t=i*.253f
                val u=kotlin.math.sin(t)
                val v=kotlin.math.cos(t)
                pin(Point(u*.145f,.0035f,.015f+v*.145f),Point(u*.157f,.0035f,.015f+v*.157f),.001f,COPPER,5)
            }
        }
        feet(kind,-.063f)
    }

    /** Unit-height timber trestles, sized to the floor by the room owner. */
    fun stand(kind: FurnitureId) = FurnitureGeometry().apply {
        val pad = requireNotNull(furnitureFootprint(kind))
        val big = kind==FurnitureId.BENCH
        val r = if (big) .044f else .032f
        val x = pad.halfWidth-r
        val z = pad.halfDepth-r
        for (s in listOf(-1,1)) {
            val u=s*x
            block(u,-.044f,0f,r*2.17f,.088f,pad.halfDepth*2,END_CAP,.008f)
            block(u,-.942f,0f,r*2.14f,.092f,pad.halfDepth*2,OAK,.008f)
            for (v in listOf(-1,1)) {
                val w=v*z
                // Pinned oak frame with waisted posts and individual boots.
                turn(u,0f,w,8,Turn(-1f,r*1.09f,BLACK_IRON),Turn(-.925f,r*1.09f,BRASS),
                    Turn(-.914f,r*1.09f,OAK),Turn(-.81f,r*.9f,END_CAP),Turn(-.763f,r*1.05f,OAK),
                    Turn(-.31f,r*.75f,BRASS),Turn(-.282f,r*.78f,END_CAP),
                    Turn(-.204f,r*1.02f,OAK),Turn(-.071f,r*1.02f,BLACK_IRON))
                strut(Point(u,-.345f,w),Point(u*.60f,-.088f,w),r*.78f,r*1.05f,OAK,.004f)
                pin(Point(u,-.283f,w),Point(u,-.283f,w+v*r*.93f),.009f,BRASS)
            }
            block(0f,-.064f,s*z,x*2,.080f,r*1.38f,OAK,.005f)
            block(u,-.688f,0f,r*1.35f,.069f,z*2,END_CAP,.005f)
        }
        val shelf = kind==FurnitureId.TRAY || kind==FurnitureId.RELIC
        if (shelf) {
            for (j in -1..1) block(0f,-.663f,j*z*.65f,x*2,.038f,z*.62f,OAK,.003f)
            // Two shallow drawers hang from a shared carcass under the shelf.
            cutPanel(0f,-.737f,z*.84f,x*1.54f,.113f,z*1.68f,END_CAP,.018f)
            for (s in listOf(-1,1)) {
                cutPanel(s*x*.363f,-.741f,z*.86f,x*.677f,.089f,.022f,BLACK_IRON,.012f)
                turn(s*x*.363f,-.741f,z*.86f,8,Turn(0f,.014f,BRASS),Turn(.017f,.009f,COPPER),
                    Turn(.027f,.016f,BRASS),facesFront=true)
            }
        } else {
            block(0f,-.688f,-z*.55f,2*x+.043f,.084f,r*1.46f,END_CAP,.006f)
            for (s in listOf(-1,1)) {
                strut(Point(s*x,-.688f,-z*.55f),Point(s*x*.53f,-.092f,-z),r*.81f,r*.82f,OAK,.004f)
                cutPanel(s*x,-.688f,-z*.55f+r,.070f,.098f,.028f,BLACK_IRON,.013f)
            }
        }
    }

    fun boardTrim() = FurnitureGeometry().apply {
        val u = BOARD_TRIM_WIDTH*.5f
        val v = BOARD_TRIM_HEIGHT*.5f
        cutPanel(0f,0f,-.014f,2*u+.018f,2*v+.018f,.011f,END_CAP,.008f)
        for (s in listOf(-1,1)) {
            val x = s*(u+.0048f)
            val y = s*(v+.0048f)
            block(x,0f,-.006f,.008f,2*v+.010f,.023f,BLACK_IRON)
            block(0f,y,-.006f,2*u+.010f,.008f,.023f,BLACK_IRON)
            rail(0f,y,.0056f,2*u-.018f,.0027f,BRASS,8)
            pin(Point(x,-v+.014f,.0056f),Point(x,v-.014f,.0056f),.0027f,BRASS)
            for (vs in listOf(-1,1)) {
                val sy = vs*(v+.0045f)
                cutPanel(x-s*.015f,sy,.008f,.039f,.008f,.012f,BRASS,.003f)
                cutPanel(x,sy-vs*.015f,.0088f,.008f,.039f,.012f,BRASS,.003f)
                turn(x,sy,.0085f,8,Turn(0f,.0037f,BLACK_IRON),Turn(.003f,.0027f,COPPER),facesFront=true)
            }
        }
    }

    fun handle(kind: FurnitureId) = FurnitureGeometry().apply {
        val board = kind==FurnitureId.BOARD
        val span = when (kind) { FurnitureId.BENCH->.20f; FurnitureId.BOARD->.144f; else->.16f }
        val r = if (board) .008f else .010f
        val offset = when(kind) {
            FurnitureId.BENCH -> .046f
            FurnitureId.TRAY -> .045f
            else -> .033f
        }
        val centerY = if (board) .030f else -.003f
        for (s in listOf(-1,1)) {
            val x = s*span*.5f
            cutPanel(x,centerY,-offset+.006f,.030f,.035f,.010f,BLACK_IRON,.009f)
            val step = Point(x+s*.005f,centerY*.35f,-offset*.52f)
            pin(Point(x,centerY,-offset+.002f),step,r*.73f,COPPER)
            pin(step,Point(x,0f,0f),r*.71f,COPPER)
            rail(x,0f,0f,.020f,r+.003f,BRASS,10)
            rail(x-s*.015f,0f,0f,.005f,r+.0016f,BLACK_IRON,10)
        }
        rail(0f,0f,0f,span,r,LEATHER,12)
        for (i in -2..2) rail(i*span*.117f,0f,0f,.0015f,r+.0006f,SEAM,8)
    }

    fun outline(kind: FurnitureId) = FurnitureGeometry().apply {
        val env=furnitureEnvelope(kind)
        val board=kind==FurnitureId.BOARD
        val dz=if(board) BOARD_TRIM_HEIGHT/2+.016f else env.halfZ+.012f
        val length=if(kind==FurnitureId.TRAY) .029f else .044f
        for (s in listOf(-1,1)) for (v in listOf(-1,1)) {
            val x=s*(env.halfX+.013f)
            val bend=if(board) Point(x,v*dz,.010f) else Point(x,-.017f,v*dz)
            val end=if(board) Point(x,v*(dz-length),.010f) else Point(x,-.017f,v*(dz-length))
            pin(bend+Point(-s*length,0f,0f),bend,.0025f,0x7BE4CD,6)
            pin(bend,end,.0025f,0x7BE4CD,6)
            pin(bend,bend+Point(0f,.012f,.004f),.0038f,0xFFDA84,6)
        }
    }
}
