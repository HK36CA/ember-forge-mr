package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Workshop metal profiles. A point on the section owns the finish of the strip above it. */
internal data class Turn(val y: Float, val radius: Float, val color: Int)

internal fun FurnitureGeometry.turn(
    x: Float, y: Float, z: Float, sides: Int, vararg profile: Turn, facesFront: Boolean = false, capStart:Boolean=true
) {
    fun ring(s: Turn) = List(sides) { i ->
        val theta = 2 * PI * i / sides
        val dx = s.radius * cos(theta).toFloat()
        val dz = s.radius * sin(theta).toFloat()
        if (facesFront) Point(x + dx, y - dz, z + s.y) else Point(x + dx, y + s.y, z + dz)
    }
    var lower = ring(profile.first())
    if(capStart) surfaces.getOrPut(profile.first().color) { FurnitureSurface() }.face(lower)
    // Preserve the grain around the full circumference and through changes of radius at the lip.
    val path = profile.asList().zipWithNext { a,b -> hypot(b.y-a.y,b.radius-a.radius) }
    val length = path.sum().coerceAtLeast(.00001f)
    var distance=0f
    for (j in 1 until profile.size) {
        val upper = ring(profile[j])
        val mat = surfaces.getOrPut(profile[j-1].color) { FurnitureSurface() }
        val bottomV=distance/length
        distance+=path[j-1]
        val topV=distance/length
        repeat(sides) { i ->
            val next = (i + 1) % sides
            val left=i.toFloat()/sides
            val right=(i+1f)/sides
            mat.face(listOf(lower[i], upper[i], upper[next], lower[next]),
                listOf(left to bottomV,left to topV,right to topV,right to bottomV))
        }
        lower = upper
    }
    surfaces.getOrPut(profile.last().color) { FurnitureSurface() }.face(lower.asReversed())
}

/** Small cast rods and braces have a hexagonal or octagonal section, independent of orientation. */
internal fun FurnitureGeometry.pin(a: Point, b: Point, radius: Float, color: Int, sides: Int = 7) {
    val shaft = (b-a).unit() ?: return
    val ref = if (abs(shaft.y) > .85f) Point(1f,0f,0f) else Point(0f,1f,0f)
    val u = shaft.cross(ref).unit() ?: return
    val v = shaft.cross(u)
    val foot = List(sides) { i ->
        val t = 2*PI*i/sides
        a + u * (radius*cos(t).toFloat()) + v * (radius*sin(t).toFloat())
    }
    val head = foot.map { it + (b-a) }
    val mat = surfaces.getOrPut(color) { FurnitureSurface() }
    mat.face(foot.asReversed())
    mat.face(head)
    repeat(sides) { i ->
        val n = (i+1)%sides
        mat.face(listOf(foot[i],foot[n],head[n],head[i]))
    }
}

internal object ForgeStationVessels {
    const val IRON = 0x46545D
    const val OXIDE = 0x303940
    const val BRASS = 0xB27F48
    const val EDGE = 0xD7AF70
    const val VELVET = 0x793944
    const val STONE = 0x705247
    private const val INSET = 0x202C31
    private const val MARK = 0x4C372A
    private const val ENAMEL = 0x426761
    private const val DIAL_TICK = 0xF1DCB0
    val finishes = mapOf(IRON to ForgeFinish.IRON, OXIDE to ForgeFinish.BLUED,
        BRASS to ForgeFinish.BRASS, EDGE to ForgeFinish.BRASS, VELVET to ForgeFinish.FELT,
        STONE to ForgeFinish.FIREBRICK, ENAMEL to ForgeFinish.ENAMEL)

    /** Raised gold, a square punch and a rolled edge on the top coin of each stack. */
    private fun FurnitureGeometry.money(x:Float, z:Float, count:Int) {
        for(i in 0 until count) {
            val u=x+if(i%2==0) .0007f else -.0009f
            turn(u,.061f+i*.0039f,z,14,Turn(0f,.0155f,BRASS),Turn(.003f,.0155f,EDGE),
                Turn(.0039f,.0142f,if(i%2==0) EDGE else BRASS))
        }
        val y=.061f+count*.0039f
        val u=x+if(count%2==1) .0007f else -.0009f
        arcade(u,z,y+.0006f,.012f,.012f,.0011f,.001f,BRASS,14,end=2*PI,horizontal=true)
        relief(listOf(u-.005f to z,u to z-.005f,u+.005f to z,u to z+.005f),y+.0007f,.001f,MARK,true)
    }

    private fun FurnitureGeometry.gauge() {
        // Offset to the right of the tax seal. Two bent brass pipes link the balance to the gauge.
        val x=.047f
        val y=.111f
        val z=-.087f
        cutPanel(x,z,.008f,.072f,.038f,.008f,IRON,.009f,true)
        for(s in listOf(-1,1)) {
            val boot=Point(x+s*.023f,.006f,z)
            val elbow=Point(boot.x,.033f,z)
            val neck=Point(x+s*.016f,.079f,z)
            pin(boot,elbow,.006f,OXIDE,8)
            pin(elbow,neck,.0047f,BRASS,8)
            pin(elbow,Point(s*.013f,.020f,-.028f),.0031f,IRON)
        }
        turn(x,y,z,28,Turn(-.009f,.036f,IRON),Turn(-.006f,.042f,OXIDE),
            Turn(.004f,.042f,BRASS),Turn(.008f,.040f,EDGE),Turn(.009f,.035f,BRASS),
            Turn(.006f,.033f,ENAMEL),facesFront=true)
        arcade(x,y,z+.0067f,.031f,.031f,.0025f,.0015f,EDGE,12,start=.24*PI,end=1.17*PI)
        for(i in -6..6) {
            val angle=i*PI*.119
            val u=sin(angle).toFloat()
            val v=cos(angle).toFloat()
            val r=if(i%2==0) .021f else .024f
            val face=z+.0068f
            pin(Point(x+u*r,y+v*r,face),Point(x+u*.028f,y+v*.028f,face),
                if(i%2==0) .0011f else .00072f,if(i>=3) 0xFF7950 else DIAL_TICK,5)
        }
        relief(listOf(x-.009f to y-.004f,x+.012f to y+.025f,x-.002f to y-.010f),
            z+.0095f,.0015f,0xFA8150)
        turn(x,y,z+.005f,10,Turn(0f,.0047f,OXIDE),Turn(.006f,.0047f,EDGE),
            Turn(.007f,.0031f,BRASS),facesFront=true)
        for(i in 0..2) {
            val r=.009f+i*.0013f
            val h=.015f+i*.004f
            turn(.102f,0f,.041f-i*.033f,10,
                Turn(0f,r,IRON),Turn(.003f,r+.001f,BRASS),Turn(h,r*.84f,BRASS),
                Turn(h+.001f,r*.33f,OXIDE),Turn(h+.005f,r*.33f,EDGE),Turn(h+.0065f,r*.64f,EDGE))
        }
    }

    fun balance() = FurnitureGeometry().apply {
        // Flush against the leather mat (.0015 m in the unscaled station frame).
        for(i in 0..2) {
            val a=2*PI*i/3
            val u=sin(a).toFloat()
            val v=cos(a).toFloat()
            val x=.055f*u
            val z=.055f*v
            turn(x,0f,z,8,Turn(.0008f,.012f,OXIDE),Turn(.006f,.012f,BRASS),Turn(.010f,.009f,BRASS))
            pin(Point(x,.009f,z),Point(.023f*u,.020f,.023f*v),.007f,IRON)
            pin(Point(u*.024f,.021f,v*.024f),Point(u*.048f,.051f,v*.048f),.003f,BRASS)
        }
        turn(0f,0f,0f,18,Turn(.002f,.036f,OXIDE),Turn(.009f,.044f,BRASS),Turn(.013f,.044f,IRON),
            Turn(.021f,.032f,BRASS),Turn(.023f,.021f,EDGE),Turn(.031f,.015f,ENAMEL),
            Turn(.039f,.015f,BRASS),Turn(.049f,.029f,IRON))
        turn(0f,0f,0f,32,Turn(.046f,.024f,OXIDE),Turn(.050f,.050f,BRASS),Turn(.061f,.079f,BRASS),
            Turn(.065f,.085f,EDGE),Turn(.070f,.086f,BRASS),Turn(.0715f,.083f,EDGE),
            Turn(.071f,.079f,BRASS),Turn(.067f,.075f,VELVET),Turn(.061f,.061f,VELVET))
        arcade(0f,0f,.0616f,.058f,.058f,.0015f,.001f,EDGE,26,end=2*PI,horizontal=true)
        money(-.024f,.021f,3)
        money(.014f,.023f,2)
        money(.029f,-.018f,5)
        money(-.014f,-.022f,1)
        gauge()
    }

    fun kiln() = FurnitureGeometry().apply {
        // A cauldron carried on four claw-shaped shoes. The asymmetric thickness at the
        // crown leaves a visible dark refractory wall between the gems and the brass lip.
        for(i in 0..3) {
            val t=i*PI/2+PI/4
            val u=cos(t).toFloat()
            val v=sin(t).toFloat()
            val toe=Point(.073f*u,.008f,.073f*v)
            val knee=Point(.065f*u,.025f,.065f*v)
            turn(toe.x,0f,toe.z,8,Turn(0f,.011f,IRON),Turn(.005f,.013f,BRASS),Turn(.010f,.010f,BRASS))
            pin(toe,knee,.008f,IRON,8)
            pin(knee,Point(.036f*u,.023f,.036f*v),.008f,BRASS)
        }
        turn(0f,0f,0f,32,Turn(.002f,.041f,OXIDE),Turn(.008f,.050f,IRON),Turn(.016f,.044f,BRASS),
            Turn(.020f,.048f,BRASS),Turn(.026f,.058f,IRON),Turn(.044f,.074f,IRON),
            Turn(.053f,.077f,ENAMEL),Turn(.064f,.077f,BRASS),Turn(.068f,.079f,EDGE),
            Turn(.072f,.075f,IRON),Turn(.079f,.068f,BRASS),Turn(.086f,.080f,BRASS),
            Turn(.0915f,.080f,EDGE),Turn(.093f,.071f,STONE),Turn(.089f,.066f,OXIDE),
            Turn(.078f,.063f,STONE),Turn(.063f,.050f,INSET))
        for(i in 0..7) {
            val theta=2*PI*i/8
            val u=cos(theta).toFloat()
            val v=sin(theta).toFloat()
            fun node(r: Float, y: Float)=Point(u*r,y,v*r)
            pin(node(.050f,.020f),node(.078f,.050f),.004f,BRASS)
            pin(node(.078f,.050f),node(.078f,.067f),.004f,BRASS)
            pin(node(.077f,.058f),node(.083f,.058f),.0061f,IRON,8)
            pin(node(.082f,.058f),node(.084f,.058f),.0034f,EDGE,6)
        }
        for(s in listOf(-1,1)) {
            val x=s*.083f
            arcade(x,.064f,.0065f,.024f,.024f,.006f,.013f,BRASS,16,end=2*PI)
            arcGrip(x)
        }
    }

    private fun FurnitureGeometry.arcGrip(x:Float) {
        val side=if(x<0f) -1f else 1f
        val z=.006f
        val a=Point(x+side*.013f,.046f,z)
        val b=Point(x+side*.022f,.064f,z)
        val c=Point(a.x,.082f,z)
        pin(a,b,.004f,OXIDE,6)
        pin(b,c,.004f,OXIDE,6)
        turn(b.x,b.y,z-.002f,8,Turn(0f,.0065f,IRON),Turn(.006f,.005f,EDGE),facesFront=true)
    }

    fun kilnLight() = FurnitureGeometry().apply {
        // Distinct blue and turquoise facets remain readable when the emissive material blooms.
        val palette=listOf(0x1DA7A2,0x68ECCC,0x3677BD,0xB4FFF0)
        turn(0f,0f,0f,22,Turn(.0625f,.050f,0x218C99),Turn(.069f,.055f,0x269497))
        fun crystal(angle: Double, r: Float, width: Float, top: Float, tilt: Float, phase:Int) {
            val dx=cos(angle).toFloat()
            val dz=sin(angle).toFloat()
            val base=Point(dx*r,.067f,dz*r)
            val tip=Point(dx*(r+tilt),top,dz*(r+tilt))
            fun rim(center: Point, side: Float) = List(5) { j ->
                val t=2*PI*j/5+angle
                center+Point(cos(t).toFloat()*side,0f,sin(t).toFloat()*side)
            }
            val root=rim(base,width*.78f)
            val shoulder=rim(tip-Point(dx*tilt*.18f,width*.98f,dz*tilt*.18f),width)
            for(i in root.indices) {
                val j=(i+1)%5
                val mat=surfaces.getOrPut(palette[(phase+i)%3]) { FurnitureSurface() }
                mat.face(listOf(root[i],shoulder[i],shoulder[j],root[j]))
                val crown=surfaces.getOrPut(palette[if(i%2==0) 3 else 1]) { FurnitureSurface() }
                crown.face(listOf(shoulder[i],tip,shoulder[j]))
            }
        }
        crystal(-.32,.001f,.019f,.122f,.004f,1)
        repeat(7) { i ->
            val t=2*PI*i/7+.12
            crystal(t,.029f,.010f+(i%2)*.003f,.096f+(i%3)*.007f,.013f,i)
        }
        repeat(8) { i ->
            val t=(i+.5)*PI/4
            val x=.0774f*cos(t).toFloat()
            val z=.0774f*sin(t).toFloat()
            pin(Point(x,.055f,z),Point(x,.062f,z),.0024f,0x37D3BF,6)
        }
    }
}
