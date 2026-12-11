package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Permanent rear fittings, in the unscaled furniture frame. The working side faces positive Z. */
internal object ForgeStationLandmarks {
    private const val IRON = 0x44545B
    private const val RECESS = 0x201D25
    private const val COPPER = 0xAD794F
    private const val GOLD = 0xE8C882
    private const val JADE = 0x63BBA9
    private const val GLASS = 0xA1CFD6
    private const val CABINET_BACK = 0x345453
    private const val TIMBER = 0x775138
    private const val LID = 0x6A4C3D
    val finishes = mapOf(IRON to ForgeFinish.BLUED, COPPER to ForgeFinish.COPPER, GOLD to ForgeFinish.BRASS,
        CABINET_BACK to ForgeFinish.ENAMEL, TIMBER to ForgeFinish.OAK, LID to ForgeFinish.IRON)

    private const val EYE_X = -.122f
    private const val EYE_Y = .201f

    /** A bronze seal carried on a pair of forked standards behind the scale. */
    fun tributeWindow() = FurnitureGeometry().apply {
        val x=EYE_X
        val y=EYE_Y
        val z=-.166f
        for(s in listOf(-1,1)) {
            val post=x+s*.089f
            cutPanel(post,z,.012f,.041f,.044f,.015f,IRON,.012f,true)
            turn(post,0f,z,8,Turn(.010f,.015f,COPPER),Turn(.025f,.014f,GOLD),Turn(.030f,.011f,IRON),
                Turn(.117f,.008f,COPPER),Turn(.129f,.013f,COPPER),Turn(.135f,.012f,IRON),
                Turn(.221f,.008f,COPPER),Turn(.231f,.011f,GOLD),Turn(.249f,.003f,GOLD))
            pin(Point(post,.063f,z),Point(x+s*.040f,.138f,z),.006f,COPPER)
            val f=x+s*.065f
            relief(listOf(f to y-.016f,post to y-.039f,post+s*.014f to y+.048f,f to y+.030f),
                -.155f,.028f,IRON)
            relief(listOf(f to y,post+s*.012f to y+.039f,post-s*.004f to y-.004f),
                -.153f,.004f,COPPER)
        }
        turn(x,y,-.184f,24,Turn(0f,.074f,IRON),Turn(.020f,.080f,COPPER),Turn(.026f,.074f,GOLD),
            Turn(.027f,.068f,IRON),Turn(.022f,.062f,RECESS),facesFront=true)
        arcade(x,y,-.155f,.080f,.081f,.0045f,.015f,GOLD,24,end=2*PI)
        arcade(x,y,-.151f,.062f,.038f,.006f,.013f,COPPER,24,end=2*PI)
        for(s in listOf(-1,1)) {
            // Heavy eyelids and bronze teeth framing an unobstructed central pupil.
            relief(listOf(x+s*.006f to y+.043f,x+s*.060f to y+.014f,
                x+s*.041f to y+.050f,x+s*.022f to y+.056f),-.150f,.013f,LID)
            pin(Point(x+s*.046f,y-.058f,-.155f),Point(x+s*.046f,y+.055f,-.155f),.003f,IRON)
            for(i in 0..2) {
                val a=PI*(.621+i*.080)
                val dx=s*.070f*cos(a).toFloat()
                val dy=.068f*sin(a).toFloat()
                turn(x+dx,y-dy,-.160f,7,Turn(0f,.0042f,IRON),Turn(.008f,.003f,GOLD),facesFront=true)
            }
        }
        relief(listOf(x-.0065f to y,x to y-.021f,x+.0065f to y,x to y+.021f),-.145f,.007f,RECESS)
        relief(listOf(x-.011f to y+.058f,x to y+.044f,x+.011f to y+.058f,x to y+.078f),
            -.149f,.013f,GOLD)
    }

    fun tributeEye() = FurnitureGeometry().apply {
        val x=EYE_X
        val y=EYE_Y
        val lens=List(16) { i ->
            val a=2*PI*i/16
            x+.055f*cos(a).toFloat() to y+.029f*sin(a).toFloat()
        }
        relief(lens,-.157f,.006f,0xC75020)
        turn(x,y,-.160f,16,Turn(0f,.025f,0xE56C23),Turn(.008f,.024f,0xFF9925),
            Turn(.011f,.016f,0xFFBA44),facesFront=true)
        relief(listOf(x-.016f to y+.010f,x-.013f to y+.006f,x-.009f to y+.010f,x-.013f to y+.014f),
            -.145f,.006f,0xFFE6A3)
    }

    private fun FurnitureGeometry.hourglass(x:Float,z:Float) {
        for(y in listOf(.175f,.252f))
            turn(x,y,z,12,Turn(0f,.023f,COPPER),Turn(.004f,.030f,GOLD),
                Turn(.008f,.029f,GOLD),Turn(.010f,.024f,COPPER))
        for(i in 0..2) {
            val angle=(i*2f/3f+.5f)*PI
            val u=x+cos(angle).toFloat()*.025f
            val v=z-sin(angle).toFloat()*.025f
            pin(Point(u,.181f,v),Point(u,.257f,v),.0024f,COPPER)
        }
        turn(x,0f,z,12,Turn(.184f,.016f,GLASS),Turn(.191f,.019f,GLASS),Turn(.200f,.018f,GLASS),
            Turn(.215f,.004f,GOLD),Turn(.221f,.004f,GLASS),Turn(.238f,.018f,GLASS),
            Turn(.246f,.019f,GLASS),Turn(.253f,.016f,GLASS))
        arcade(x,z,.198f,.0198f,.0198f,.003f,.003f,GOLD,12,end=2*PI,horizontal=true)
    }

    private fun FurnitureGeometry.scarab(z:Float) {
        val y=.232f
        pin(Point(0f,.189f,z),Point(0f,.233f,z-.007f),.003f,COPPER)
        for(s in listOf(-1,1)) {
            fun wing(color:Int,front:Float,vararg points:Pair<Float,Float>) {
                relief(points.map { (u,v) -> s*u to y+v },front,.006f,color)
            }
            wing(GOLD,z,.004f to .009f,.046f to .047f,.054f to .018f,.036f to -.005f,.009f to -.013f)
            wing(JADE,z+.002f,.010f to .011f,.044f to .041f,.048f to .017f,.034f to .000f,.011f to -.008f)
            wing(COPPER,z,.006f to -.013f,.041f to -.005f,.036f to -.028f,.022f to -.036f)
            wing(GLASS,z+.002f,.012f to -.015f,.035f to -.010f,.032f to -.025f,.022f to -.030f)
            pin(Point(s*.008f,y+.006f,z+.003f),Point(s*.048f,y+.017f,z+.003f),.0016f,GOLD,5)
            pin(Point(s*.003f,y+.007f,z+.004f),Point(s*.015f,y+.036f,z+.001f),.0016f,COPPER,5)
            turn(s*.035f,y+.023f,z+.001f,8,Turn(0f,.007f,GOLD),Turn(.005f,.005f,CABINET_BACK),facesFront=true)
        }
        turn(0f,y,z+.0015f,8,Turn(-.029f,.002f,GOLD),Turn(-.007f,.011f,JADE),
            Turn(.004f,.010f,GOLD),Turn(.012f,.008f,GOLD),Turn(.016f,.004f,GLASS))
    }

    private fun FurnitureGeometry.orrery(x:Float,z:Float) {
        val y=.219f
        pin(Point(x,.175f,z),Point(x,.184f,z),.005f,COPPER)
        arcade(x,y,z+.004f,.041f,.041f,.004f,.008f,GOLD,20,end=2*PI)
        arcade(x,y,z+.006f,.023f,.037f,.004f,.005f,COPPER,16,end=2*PI)
        arcade(x,z,y+.004f,.041f,.019f,.004f,.005f,GOLD,16,end=2*PI,horizontal=true)
        pin(Point(x-.025f,y-.030f,z),Point(x+.025f,y+.030f,z),.002f,IRON)
        turn(x,y,z,10,Turn(-.016f,.003f,JADE),Turn(-.007f,.013f,GOLD),
            Turn(-.003f,.015f,JADE),Turn(.006f,.015f,JADE),Turn(.017f,.002f,GLASS))
    }

    /** Three arched vitrines on a stepped shelf. All objects are modelled in depth. */
    fun relicCabinet() = FurnitureGeometry().apply {
        for(s in listOf(-1,1)) {
            val x=s*.211f
            cutPanel(x,-.189f,.013f,.044f,.067f,.014f,IRON,.010f,true)
            turn(x,0f,-.192f,8,Turn(.010f,.018f,IRON),Turn(.027f,.016f,COPPER),
                Turn(.034f,.013f,TIMBER),Turn(.121f,.009f,COPPER),Turn(.153f,.014f,IRON),
                Turn(.251f,.011f,COPPER),Turn(.273f,.014f,COPPER),Turn(.293f,.004f,GOLD))
            pin(Point(x,.079f,-.191f),Point(s*.168f,.150f,-.191f),.006f,COPPER)
        }
        cutPanel(0f,.158f,-.157f,.441f,.031f,.066f,TIMBER,.011f)
        rail(0f,.164f,-.156f,.418f,.003f,GOLD,8)
        for(i in -1..1) {
            val x=i*.14f
            val apex=if(i==0) .319f else .299f
            val spring=apex-.067f
            val drop=if(i==0) .015f else 0f
            val arch=List(11) { j ->
                val a=PI*j/10
                x+.068f*cos(a).toFloat() to spring+.066f*sin(a).toFloat()
            }
            relief(arch+listOf(x-.068f to .166f,x+.068f to .166f),-.209f,.017f,CABINET_BACK)
            arcade(x,spring,-.164f,.071f,.067f,.013f,.061f,TIMBER,14)
            arcade(x,spring,-.160f,.068f,.064f,.005f,.010f,GOLD,14)
            turn(x,0f,-.181f,12,Turn(.172f,.029f,COPPER),Turn(.175f+drop,.026f,GOLD),
                Turn(.176f+drop,.021f,COPPER))
        }
        for(s in listOf(-1,1)) {
            val x=s*.07f
            val base=.253f
            cutPanel(x,.206f,-.164f,.017f,.105f,.057f,TIMBER,.005f)
            pin(Point(x,.170f,-.163f),Point(x,base,-.163f),.0046f,COPPER)
            turn(x,base,-.170f,8,Turn(0f,.011f,COPPER),Turn(.014f,.007f,GOLD),facesFront=true)
        }
        hourglass(-.14f,-.181f)
        scarab(-.179f)
        orrery(.14f,-.181f)
        // Recessed intake and a short brass chute below the left display.
        cutPanel(-.140f,.117f,-.168f,.151f,.074f,.043f,IRON,.015f)
        cutPanel(-.140f,.114f,-.165f,.119f,.019f,.005f,RECESS,.005f)
        for(y in listOf(.101f,.127f)) rail(-.140f,y,-.165f,.132f,.0045f,COPPER,8)
        cheek(-.14f,.121f,listOf(.087f to -.162f,.097f to -.165f,.090f to -.132f,.083f to -.132f),GOLD)
    }
}
