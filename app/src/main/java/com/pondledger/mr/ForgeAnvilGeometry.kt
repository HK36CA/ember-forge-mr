package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** The cast face and input share this horizontal plane, measured from the bench origin. */
internal object AnvilDeck {
    const val SCALE_X=3.30f
    const val SCALE_Y=1.85f
    const val SCALE_Z=3.35f
    const val CAST_TOP=.0985f
    const val CAST_X=-.005f
    const val CAST_HALF_X=.0858f
    const val CAST_HALF_Z=.0420f
    const val Y=CAST_TOP*SCALE_Y
    const val HALF_X=CAST_HALF_X*SCALE_X
    const val HALF_Z=CAST_HALF_Z*SCALE_Z

    fun covers(p:Point,margin:Float=0f):Boolean {
        val x=abs(p.x-anvilTarget.x-CAST_X*SCALE_X)
        val z=abs(p.z-anvilTarget.z)
        // The rounded casting corners meet the two straight sides 11 mm before the ends.
        val corner=.011f
        val dx=(x-HALF_X-margin+corner).coerceAtLeast(0f)
        val dz=(z-HALF_Z-margin+corner).coerceAtLeast(0f)
        return dx*dx+dz*dz<=corner*corner
    }
    fun dropPoint(point:Point)=covers(point,.022f) && point.y-Y in -.035f.. .265f

    fun intersect(ray:Aim):Point?{
        // The carried ore has volume. A seated horizontal aim can catch the rim as well as the top.
        var start=.001f
        var end=4.5f
        fun clip(origin:Float,direction:Float,low:Float,high:Float):Boolean {
            if(abs(direction)<.00001f)return origin in low..high
            val a=(low-origin)/direction
            val b=(high-origin)/direction
            start=maxOf(start,minOf(a,b))
            end=minOf(end,maxOf(a,b))
            return start<=end
        }
        val x=anvilTarget.x+CAST_X*SCALE_X
        val z=anvilTarget.z
        if(!clip(ray.origin.y,ray.forward.y,Y-.022f,Y+.035f) ||
            !clip(ray.origin.x,ray.forward.x,x-HALF_X,x+HALF_X) ||
            !clip(ray.origin.z,ray.forward.z,z-HALF_Z,z+HALF_Z))return null
        val first=ray.origin+ray.forward*start
        if(covers(first))return first
        val flatSpeed=sqrt(ray.forward.x*ray.forward.x+ray.forward.z*ray.forward.z)
        if(flatSpeed<.001f)return null
        return (ray.origin+ray.forward*minOf((start+end)*.5f,start+.016f/flatSpeed)).takeIf{covers(it)}
    }
}

/** The casting is authored in furnace-local coordinates and then fitted to AnvilDeck. */
internal object ForgeAnvilGeometry {
    private const val CAST = 0x485561
    private const val BLUE_IRON = 0x323F47
    private const val GROUND = 0xABB7BC
    private const val GOLD = 0xC39B5F

    private const val WINDING = 0xB67D55
    val finishes = mapOf(CAST to ForgeFinish.IRON, BLUE_IRON to ForgeFinish.BLUED, GROUND to ForgeFinish.STEEL,
        GOLD to ForgeFinish.BRASS, WINDING to ForgeFinish.COPPER)

    private class Section(val points:List<Point>,val finish:Int)
    private fun length(v:Point)=sqrt(v.dot(v))

    /** All sections have the same winding and vertex order. The longitudinal seam unwraps once. */
    private fun FurnitureGeometry.shell(sections:List<Section>) {
        val middle=sections[sections.size/2].points
        val width=FloatArray(middle.size+1)
        for(i in middle.indices)width[i+1]=width[i]+length(middle[(i+1)%middle.size]-middle[i])
        val height=FloatArray(sections.size)
        for(i in 1 until sections.size) {
            var span=0f
            for(j in middle.indices)span+=length(sections[i].points[j]-sections[i-1].points[j])
            height[i]=height[i-1]+span/middle.size
        }
        fun cap(index:Int,reverse:Boolean) {
            val s=sections[index]
            surfaces.getOrPut(s.finish){FurnitureSurface()}.face(if(reverse)s.points.asReversed() else s.points)
        }
        cap(0,true)
        for(i in 0 until sections.lastIndex) {
            val a=sections[i]
            val b=sections[i+1]
            val surface=surfaces.getOrPut(a.finish){FurnitureSurface()}
            val v0=height[i]/height.last()
            val v1=height[i+1]/height.last()
            for(j in middle.indices){
                val next=(j+1)%middle.size
                val u0=width[j]/width.last()
                val u1=width[j+1]/width.last()
                surface.face(listOf(a.points[j],a.points[next],b.points[next],b.points[j]),
                    listOf(u0 to v0,u1 to v0,u1 to v1,u0 to v1))
            }
        }
        cap(sections.lastIndex,false)
    }

    /** Rounded horizontal casting section with real straight edges and three facets at each corner. */
    private fun slab(y:Float,x:Float,hx:Float,hz:Float,corner:Float,finish:Int):Section {
        val points=mutableListOf<Point>()
        for(k in 0..3) {
            val theta= -k*PI/2
            val cx=x+(hx-corner)*if(k==0 || k==3)1 else -1
            val cz=(hz-corner)*if(k<2)-1 else 1
            for(j in 0..3) {
                val a=theta-j*PI/6
                points+=Point(cx+corner*cos(a).toFloat(),y,cz+corner*sin(a).toFloat())
            }
        }
        return Section(points,finish)
    }

    private fun xSection(x:Float,cy:Float,cz:Float,ry:Float,rz:Float,sides:Int,finish:Int,
                         flatten:Float=1f):Section = Section(List(sides){j->
        val a=2*PI*j/sides
        val c=cos(a).toFloat()
        Point(x,cy+ry*sign(c)*abs(c).pow(flatten),cz+rz*sin(a).toFloat())
    },finish)

    /** Interpolate along the waist only. The sole, face and bevels retain their hard transitions. */
    private fun sweepWaist(profile:List<Section>):List<Section> = buildList {
        for(i in 0 until profile.lastIndex){
            val a=profile[i]
            val b=profile[i+1]
            add(a)
            if(i !in 3..11)continue
            val before=profile[i-1]
            val after=profile[i+2]
            val dy=b.points.first().y-a.points.first().y
            for(step in 1..3){
                val t=step*.25f
                val t2=t*t
                val t3=t2*t
                val points=a.points.indices.map{j->
                    val p=a.points[j]
                    val q=b.points[j]
                    val incoming=(q-before.points[j])*(dy/(q.y-before.points[j].y))
                    val outgoing=(after.points[j]-p)*(dy/(after.points[j].y-p.y))
                    p*(2*t3-3*t2+1)+incoming*(t3-2*t2+t)+q*(-2*t3+3*t2)+outgoing*(t3-t2)
                }
                add(Section(points,a.finish))
            }
        }
        add(profile.last())
    }

    fun casting() = FurnitureGeometry().apply {
        // The waist is shorter at the front and leans towards the horn. A dark shoe,
        // two polished lands and a hot-worked rolled rim surround the original bearing plane.
        shell(sweepWaist(listOf(
            slab(.0023f, .001f, .071f, .041f, .011f, BLUE_IRON),
            slab(.0050f, .001f, .074f, .043f, .009f, GROUND),
            slab(.0090f, .001f, .074f, .043f, .009f, CAST),
            slab(.0145f, .001f, .067f, .040f, .010f, CAST),
            slab(.0195f, .000f, .058f, .036f, .011f, CAST),
            slab(.0264f, -.001f, .045f, .030f, .012f, CAST),
            slab(.0360f, -.003f, .037f, .024f, .011f, CAST),
            slab(.0477f, -.006f, .035f, .022f, .010f, CAST),
            slab(.0550f, -.007f, .037f, .023f, .010f, CAST),
            slab(.0648f, -.006f, .046f, .028f, .010f, CAST),
            slab(.0714f, -.006f, .056f, .032f, .009f, CAST),
            slab(.0750f, -.005f, .067f, .035f, .008f, CAST),
            slab(.0776f, -.005f, .080f, .039f, .005f, BLUE_IRON),
            slab(.0803f, -.005f, .086f, .042f, .004f, GOLD),
            slab(.0820f, -.005f, .086f, .042f, .004f, BLUE_IRON),
            slab(.0858f, -.005f, .087f, .043f, .0035f, CAST),
            slab(.0915f, -.005f, .087f, .043f, .0035f, GROUND),
            slab(.0935f, -.005f, .088f, .044f, .0035f, GROUND),
            slab(.0968f, -.005f, .088f, .044f, .0035f, GROUND),
            slab(AnvilDeck.CAST_TOP, AnvilDeck.CAST_X, AnvilDeck.CAST_HALF_X,
                AnvilDeck.CAST_HALF_Z, .0033f, BLUE_IRON)
        )))

        for (sx in listOf(-1f, 1f)) for (sz in listOf(-1f, 1f)) {
            val x = sx * .063f
            val z = sz * .0365f
            fun lug(scale: Float, y: Float, finish: Int) = Section(List(10) { i ->
                val a = 2 * PI * i / 10
                Point(x + scale * .0155f * cos(a).toFloat(), y, z - scale * .0128f * sin(a).toFloat())
            }, finish)
            shell(listOf(lug(.93f, .0023f, BLUE_IRON), lug(1f, .0047f, GROUND),
                lug(1f, .0085f, CAST), lug(.86f, .014f, CAST), lug(.69f, .0161f, BLUE_IRON)))
            turn(x, .0158f, z, 12, Turn(0f, .0064f, WINDING), Turn(.0016f, .0064f, GOLD),
                Turn(.0023f, .0055f, GOLD))
            turn(x, .0178f, z, 6, Turn(0f, .0045f, BLUE_IRON), Turn(.0030f, .0045f, GROUND),
                Turn(.0040f, .0035f, CAST))

            // Four curved reinforcing ribs carry a narrow bright arris from the foot to the upper ledge.
            val ribs = listOf(
                slab(.012f, x * .90f, .0063f, .004f, .0014f, BLUE_IRON),
                slab(.021f, sx * .048f, .0057f, .004f, .0014f, BLUE_IRON),
                slab(.035f, sx * .0335f - .003f, .0045f, .0038f, .0014f, BLUE_IRON),
                slab(.045f, sx * .031f - .005f, .0043f, .0035f, .0014f, BLUE_IRON),
                slab(.054f, sx * .033f - .006f, .0047f, .0036f, .0014f, BLUE_IRON),
                slab(.065f, sx * .043f - .006f, .0054f, .0036f, .0014f, BLUE_IRON),
                slab(.074f, sx * .057f - .005f, .0064f, .0037f, .0014f, BLUE_IRON),
                slab(.078f, sx * .065f - .005f, .007f, .004f, .0015f, BLUE_IRON)
            )
            val offsets = listOf(.034f, .030f, .023f, .020f, .0215f, .026f, .033f, .037f)
            shell(ribs.mapIndexed { i, ring ->
                Section(ring.points.map { p -> p.copy(z = p.z + sz * offsets[i]) }, ring.finish)
            })
        }

        // The horn is a progressive ellipse with a bright stepped ferrule and a dark root.
        fun horn(x: Float, y: Float, r: Float, w: Float, finish: Int, flatness: Float = 1f) =
            xSection(x, y, 0f, r, w, 20, finish, flatness)
        shell(listOf(
            horn(-.144f, .089f, .0012f, .0017f, GROUND),
            horn(-.142f, .088f, .0023f, .0037f, GROUND),
            horn(-.132f, .085f, .0058f, .0095f, GROUND),
            horn(-.118f, .082f, .010f, .016f, GROUND, .89f),
            horn(-.108f, .080f, .013f, .021f, CAST, .82f),
            horn(-.104f, .0797f, .014f, .023f, GOLD, .80f),
            horn(-.102f, .079f, .0148f, .024f, BLUE_IRON, .78f),
            horn(-.098f, .078f, .0159f, .026f, BLUE_IRON, .76f),
            horn(-.094f, .077f, .0167f, .029f, CAST, .74f),
            horn(-.088f, .076f, .017f, .033f, CAST, .69f),
            horn(-.072f, .076f, .017f, .035f, CAST, .65f)
        ))
        for (side in listOf(-1f, 1f)) hallmark(side)
    }

    /** A maker's mark sits below the deck on both cheeks, framed by a raised octagonal bezel. */
    private fun FurnitureGeometry.hallmark(side: Float) {
        val x = -.005f
        val y = .047f
        fun ring(z: Float, radius: Float, finish: Int, points: Int = 12): Section =
            Section(List(points) { i ->
                val a = side * 2 * PI * i / points + PI / points
                Point(x + radius * cos(a).toFloat(), y + radius * 1.70f * sin(a).toFloat(), side * z)
            }, finish)
        shell(listOf(ring(.021f, .0165f, CAST), ring(.0270f, .0168f, BLUE_IRON),
            ring(.0283f, .0159f, GOLD), ring(.0291f, .0146f, GOLD), ring(.0288f, .0134f, BLUE_IRON)))
        val rays = surfaces.getOrPut(GOLD) { FurnitureSurface() }
        val shade = surfaces.getOrPut(WINDING) { FurnitureSurface() }
        fun polar(angle: Double, r: Float, z: Float) = Point(x + r * cos(angle).toFloat(),
            y + r * 1.70f * sin(angle).toFloat(), side * z)
        val center = Point(x, y, .0318f * side)
        for (i in 0 until 8) {
            val angle = side * i * PI / 4
            val tip = polar(angle, if (i % 2 == 0) .012f else .008f, .0291f)
            val a = polar(angle - side * PI / 8, .0037f, .0294f)
            val b = polar(angle + side * PI / 8, .0037f, .0294f)
            rays.face(listOf(center, a, tip))
            shade.face(listOf(center, tip, b))
        }
        shell(listOf(ring(.0310f, .0029f, BLUE_IRON, 8), ring(.032f, .0027f, GROUND, 8),
            ring(.033f, .0018f, GROUND, 8)))
    }
}
