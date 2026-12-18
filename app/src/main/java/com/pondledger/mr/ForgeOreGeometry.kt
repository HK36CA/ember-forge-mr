package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A complete specimen is carried as one pickable object. The second batch contains exposed veins. */
internal object ForgeOreGeometry {
    private class Specimen {
        val rock = FurnitureSurface()
        val seam = FurnitureSurface()

        /** Slanted crystal with a worn foot, straight prism and a broken crown.
         * Endpoints, radii and the uneven bedding are authored in specimen millimetres. */
        fun grow(
            bottom: Point, top: Point, radius: Float, sides: Int, turn: Float,
            shoulder: Float, flatness: Float = 1f, seamFace: Int = -1
        ) {
            val p = bottom * .001f
            val stride = (top - bottom) * .001f
            fun section(t: Float, scale: Float) = List(sides) { i ->
                val angle = 2 * PI * (i + turn) / sides
                val r = .001f * radius * scale * (1f + .055f * sin(3 * angle + turn).toFloat())
                p + stride * t + Point(cos(angle).toFloat() * r, 0f, sin(angle).toFloat() * r * flatness)
            }

            val foot = section(0f, .64f)
            val flare = section(shoulder * .24f, 1f)
            val edge = section(shoulder, .92f)
            val crown = section(1f, .13f)
            val levels = listOf(foot, flare, edge, crown)
            val heights = listOf(0f, shoulder * .24f, shoulder, 1f)
            rock.face(foot)
            rock.face(crown.asReversed())
            for (band in 0 until levels.lastIndex) {
                val a = levels[band]
                val b = levels[band + 1]
                for (i in a.indices) {
                    val j = (i + 1) % sides
                    val u = i.toFloat() / sides
                    val v = (i + 1f) / sides
                    val y0 = 1 - heights[band]
                    val y1 = 1 - heights[band + 1]
                    rock.face(listOf(a[i], b[i], b[j], a[j]),
                        listOf(u to y0, u to y1, v to y1, v to y0))
                }
            }

            if (seamFace < 0) return
            // A fractured glint on the crown descends into two thin striae on the same facet.
            val i = seamFace % sides
            val j = (i + 1) % sides
            fun ribbon(a: List<Point>, b: List<Point>, knots: List<Pair<Float, Float>>, width: Float) {
                val normal = (b[i] - a[i]).cross(a[j] - a[i]).unit() ?: return
                fun point(t: Float, u: Float): Point {
                    val left = a[i] * (1 - t) + b[i] * t
                    val right = a[j] * (1 - t) + b[j] * t
                    return left * (1 - u) + right * u + normal * .00014f
                }
                for ((lo, hi) in knots.zipWithNext()) {
                    seam.face(listOf(point(lo.first, lo.second - width), point(hi.first, hi.second - width),
                        point(hi.first, hi.second + width), point(lo.first, lo.second + width)))
                }
            }
            ribbon(flare, edge, listOf(.32f to .39f, .65f to .41f, .79f to .27f, 1f to .28f), .051f)
            ribbon(flare, edge, listOf(.64f to .68f, .83f to .73f, .95f to .68f), .023f)
            ribbon(edge, crown, listOf(0f to .28f, .40f to .36f, .80f to .64f), .083f)
        }

        fun magnetite() {
            // Intergrown truncated octahedra. The central mass seats in the tray ring.
            grow(Point(0f, -30.3f, 0f), Point(-4f, 14f, -1f), 32f, 8, .6f, .59f, .83f)
            grow(Point(-5f, -17f, -7f), Point(-10f, 30f, -9f), 24f, 4, .31f, .51f, 1f, 0)
            grow(Point(10f, -14f, 1f), Point(18f, 23f, 7f), 19f, 4, .73f, .62f, .96f, 3)
            grow(Point(-9f, -19f, 10f), Point(-19f, 14f, 19f), 16f, 4, .51f, .63f, .86f, 0)
            grow(Point(-1f, -14f, 15f), Point(4f, 17f, 23f), 13f, 5, .4f, .46f, .81f, 1)
            grow(Point(17f, -15f, -10f), Point(22f, 11f, -17f), 11f, 4, .24f, .69f)
            grow(Point(-18f, -13f, -10f), Point(-28f, 11f, -12f), 11f, 4, .63f, .60f)
        }

        fun silver() {
            // Flat twin blades spread like a fan from the raw silver matrix.
            grow(Point(0f, -30.3f, 0f), Point(1f, 4f, 2f), 32f, 8, .28f, .72f, .81f)
            grow(Point(-3f, -13f, -5f), Point(5f, 38f, -8f), 14f, 5, .54f, .77f, .67f, 1)
            grow(Point(-8f, -17f, -4f), Point(-24f, 26f, -1f), 13f, 5, .31f, .70f, .62f, 0)
            grow(Point(6f, -17f, 1f), Point(29f, 24f, 4f), 12f, 5, .57f, .72f, .72f, 0)
            grow(Point(1f, -14f, 5f), Point(-5f, 25f, 15f), 15f, 5, .44f, .77f, .62f, 1)
            grow(Point(-16f, -13f, 5f), Point(-26f, 12f, 15f), 10f, 5, .58f, .67f, .74f, 0)
            grow(Point(12f, -19f, 6f), Point(21f, 10f, 20f), 13f, 5, .62f, .71f, .76f)
            grow(Point(2f, -12f, -14f), Point(13f, 17f, -22f), 11f, 5, .45f, .68f, .70f)
        }

        fun dragon() {
            // A high hexagonal core flanked by progressively shorter, outward-leaning crystals.
            grow(Point(0f, -30.3f, 0f), Point(-1f, -3f, 1f), 27f, 7, .45f, .66f, .86f)
            grow(Point(0f, -22f, -4f), Point(4f, 42f, -10f), 17f, 6, .69f, .72f, .90f, 1)
            grow(Point(-9f, -21f, 0f), Point(-27f, 29f, -1f), 13f, 6, .34f, .71f, .88f, 1)
            grow(Point(11f, -22f, -1f), Point(28f, 22f, 6f), 12f, 6, .87f, .77f, .91f, 0)
            grow(Point(-2f, -20f, 9f), Point(-4f, 21f, 23f), 14f, 6, .60f, .66f, .82f, 0)
            grow(Point(5f, -20f, 9f), Point(16f, 8f, 24f), 10f, 6, .44f, .68f, .94f, 1)
            grow(Point(-11f, -20f, 6f), Point(-23f, 13f, 18f), 9f, 6, .23f, .62f, .81f)
            grow(Point(-5f, -22f, -12f), Point(-9f, 17f, -24f), 10f, 6, .85f, .67f, .94f)
        }
    }

    /** Same supporting matrix and pivot as the stock specimens. Each tile has a UV gutter
     * so the lower mip levels mix striations inside a mineral, not across its neighbours. */
    fun cut(k:Mineral):Pair<FurnitureSurface,FurnitureSurface>{
        val sample=Specimen()
        val column=k.ordinal%4
        with(sample){
            val y=listOf(5f,1f,-3f)[k.family]
            grow(Point(0f,-30.3f,0f),Point(-.5f,y,0f),30f,8,.31f,.63f,.84f)
            fun crystal(x:Float,z:Float,h:Float,r:Float,n:Int,t:Float,f:Float=1f){
                val shoulder=if(k.family==0).57f else .68f+.04f*(column%3)
                grow(Point(x*.38f,-18f,z*.38f),Point(x,h,z),r,n,t,shoulder,f,
                    (if(x<0)0 else 1).coerceAtMost(n-1))
            }
            when(k.family){
                0->{ // Compact cubes, layered fans, studded nodules and a rosette.
                    val count=listOf(4,7,6,8)[column]
                    crystal(-2f,-4f,if(column==1)36f else 30f,17f+column%2,4+column,.35f)
                    for(i in 0 until count){
                        val a=(i+.23*column)*2*PI/count
                        val dx=cos(a).toFloat()
                        val dz=sin(a).toFloat()
                        val low=if(column==0)14f else 10f
                        val dist=if(column==3)26f else 23f
                        crystal(dist*dx,dist*.93f*dz,low+(i*11+column*3)%16,if(column==0)15f else 11f,
                            listOf(4,6,8,5)[column],i*.13f,if(column==1).48f else .92f)
                    }
                }
                1->{ // Two overlapping arcs of narrow platelets.
                    val n=column+3
                    for(layer in 0..1){
                        val count=n-layer
                        for(i in 0 until count){
                            val q=(i.toFloat()/(count-1)-.5f)*2
                            val h=39f-14f*q*q-11f*layer+if(column==2 && i%2==0)3f else 0f
                            val z=if(layer==0)-10f+column*2 else 15f
                            crystal(q*(26f-3f*layer),z,h,14f-column,4+column,.2f+i*.13f,.49f+.09f*column)
                        }
                    }
                    if(column==1 || column==3)crystal(1f,22f,17f,10f,5,.76f,.62f)
                }
                else->{ // Split towers, side sprays and spiral quartz spires.
                    val n=listOf(3,5,6,8)[column]
                    crystal(if(column==0)-8f else 4f,-6f,42f,if(column==0)14f else 16f,6,.32f)
                    if(column==0)crystal(11f,3f,38f,13f,6,.65f)
                    for(i in 0 until n){
                        val a=(i+.16)*PI*2/n
                        val dx=cos(a).toFloat()
                        val dz=sin(a).toFloat()
                        val height=if(column==3)12f+i*3f else 16f+((i*11+column)%19)
                        crystal(27f*dx,23f*dz,height,if(column<2)12f else 9f,5+column%3,.67f+i*.13f,.91f)
                    }
                }
            }
            for(i in rock.uvs.indices){
                val (u,v)=rock.uvs[i]
                rock.uvs[i]=(column+.064f+.872f*u.coerceIn(0f,1f))/4f to
                    (k.family+.064f+.872f*v.coerceIn(0f,1f))/3f
            }
        }
        return sample.rock to sample.seam
    }

    private val samples by lazy {
        listOf(Specimen().apply { magnetite() }, Specimen().apply { silver() }, Specimen().apply { dragon() })
    }

    fun core(kind: Int) = samples[kind].rock
    fun inclusions(kind: Int) = samples[kind].seam
    fun seamColor(kind: Int) = when (kind) {
        0 -> 0xE0AB5D
        1 -> 0xA3E7FF
        else -> 0xFF902F
    }
}
