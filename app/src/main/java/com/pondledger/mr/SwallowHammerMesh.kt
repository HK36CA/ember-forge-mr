package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The three 燕归 heads and their wrapped shafts. Dimensions below are millimetres.
 * Head sections use the strike centre's Y as their origin. The shaft is grip-relative.
 * The caller batches each metal or glaze into one mesh, including the small inlays.
 */
internal class SwallowHammerMesh(
    private val steel: Surface, private val gold: Surface, private val face: Surface,
    private val hide: Surface, private val seam: Surface, private val stone: Surface,
    private val plume: Surface
) {
    fun interface Surface {
        fun triangle(a: Point, b: Point, c: Point)
        fun quad(a: Point, b: Point, c: Point, d: Point) {
            triangle(a, b, c)
            triangle(a, c, d)
        }
    }

    private fun head(x: Float, y: Float, z: Float) =
        Point(x * .001f, hammerFaceLocal.y + y * .001f, z * .001f)

    private fun ring(n: Int, angle: Double = 0.0, at: (Float, Float) -> Point) = List(n) { i ->
        val t = angle + 2 * PI * i / n
        at(cos(t).toFloat(), sin(t).toFloat())
    }

    private fun join(a: List<Point>, b: List<Point>, surface: Surface, bevel: Surface = surface) {
        for (i in a.indices) {
            val j = (i + 1) % a.size
            (if (i % 2 == 0) bevel else surface).quad(a[i], a[j], b[j], b[i])
        }
    }

    private fun cap(center: Point, edge: List<Point>, surface: Surface, front: Boolean = false) {
        for (i in edge.indices) {
            val j = (i + 1) % edge.size
            if (front) surface.triangle(center, edge[j], edge[i])
            else surface.triangle(center, edge[i], edge[j])
        }
    }

    fun build(style: Int) {
        shaft(style)
        when (style) {
            0 -> blueWing()
            1 -> drum()
            else -> nightTail()
        }
    }

    private fun shaft(style: Int) {
        val n = 12
        fun section(y: Float, r: Float) = ring(n) { c, s -> Point(
            r*c*.001f, y*.001f, -(r+3f)*s*.001f) }
        var last = section(-82f, 11f)
        cap(Point(0f, -.082f, 0f), last, gold, front = true)
        fun turn(y: Float, r: Float, surface: Surface) {
            val next = section(y, r)
            join(last, next, surface)
            last = next
        }
        turn(-77f, 17f, gold)
        turn(-74f, 17f, gold)
        turn(-71f, 16f, stone)
        turn(-65f, 15f, steel)
        turn(-62f, 17f, gold)
        turn(-57f, 17f, gold)
        turn(-55f, 14.5f, gold)
        turn(119f, 14.5f, hide)
        turn(121f, 17f, gold)
        turn(126f, 17f, gold)
        turn(128f, 15f, gold)
        turn(132f, 15.8f, steel)
        turn(135f, 16.5f, gold)
        turn(155f, if (style == 2) 13f else 15.5f, steel)
        turn(161f, 17f, steel)
        turn(165f, 18f, gold)
        turn(169f, 18f, gold)
        turn(172f, 17f, stone)
        turn(177f, 19f, gold)
        turn(180f, 19f, gold)
        turn(201f, 20f, steel)
        cap(Point(0f, .201f, 0f), last, steel)

        // The two opposing leather folds rise and dip where they cross. Their ends
        // disappear into the ferrules. No separate objects or per-frame deformation.
        val steps = (if (style == 1) 5 else 6) * n
        for (hand in intArrayOf(-1, 1)) {
            fun fold(i: Int): List<Point> {
                val a = 2 * PI * i / n
                val c = cos(a).toFloat()
                val s = sin(a).toFloat()
                val y = 31f + hand * (179f * i / steps - 89.5f)
                val lift = .95f + hand * .40f * c
                fun at(dy: Float, h: Float) =
                    Point((14.5f+h)*c*.001f, (y+dy)*.001f, (17.5f+h)*s*.001f)
                return listOf(at(-1.8f,-.1f), at(-.2f,lift), at(2.2f,-.1f))
            }
            var a = fold(0)
            for (i in 1..steps) {
                val b = fold(i)
                seam.quad(a[0], a[1], b[1], b[0])
                hide.quad(a[1], a[2], b[2], b[1])
                a = b
            }
        }
        // A swallow's wings follow the first two flats on each side of the socket.
        // Match the taper of the twelve-sided ferrule so both tips stay seated.
        for (side in intArrayOf(-1, 1)) {
            val cuff = Plate(side > 0) { u, v, d ->
                val radius = 16.5f - (v+10f)*.05f*(if (style==2) 3.5f else 1f)
                val flat = radius - abs(u)*.26795f*radius/(radius+3f)
                Point(side*(flat+d)*.001f, (145f+v)*.001f, u*.001f)
            }
            with(cuff) {
                feather(0f,-7.5f, -2f,1f, -8f,8.5f, 2f)
                feather(0f,-7.5f, 2f,1f, 8f,8.5f, 2f)
                jewel(0f,-3f,3.7f,6)
            }
        }
    }

    private fun chamfer(z: Float, w: Float, h: Float, y: Float = 0f): List<Point> {
        val u = w * .76f
        val v = h * .79f
        return listOf(head(w,y+v,z), head(u,y+h,z), head(-u,y+h,z), head(-w,y+v,z),
            head(-w,y-v,z), head(-u,y-h,z), head(u,y-h,z), head(w,y-v,z))
    }

    /** The physical polygon itself closes the front. No separate cosmetic striking disc. */
    private inner class Head {
        private var last = hammerFaceOutline
        init {
            cap(hammerFaceLocal, last, face, front = true)
            level(-69f, 26f, 26f, gold)
            level(-60f, 27f, 28f, gold)
            level(-58f, 26f, 27f, gold)
        }

        fun level(z: Float, w: Float, h: Float, metal: Surface, edge: Surface = metal) {
            val next = chamfer(z, w, h)
            join(last, next, metal, edge)
            last = next
        }

        fun close(metal: Surface) = cap(Point(0f, hammerFaceLocal.y, last[0].z), last, metal)
    }

    /** An oriented cheek or rear plate. Positive lift always faces the observer,
     * even on the reflected side of the tool. */
    private inner class Plate(val reverse: Boolean, val at: (Float, Float, Float) -> Point) {
        private fun tri(s: Surface, a: Point, b: Point, c: Point) {
            if (reverse) s.triangle(a,c,b) else s.triangle(a,b,c)
        }

        private fun band(a: List<Point>, b: List<Point>, metal: Surface) {
            for (i in a.indices) {
                val j = (i + 1) % a.size
                tri(metal, a[i], a[j], b[j])
                tri(metal, a[i], b[j], b[i])
            }
        }

        fun drumRim() {
            fun row(r: Float, d: Float) = ring(24) { x,y -> at(r*x,9f+r*y,d) }
            val lip = row(39f,2f)
            band(row(40f,0f),lip,gold)
            band(lip,row(37f,0f),gold)
            val line = row(31f,1.25f)
            band(row(32f,0f),line,gold)
            band(line,row(30f,0f),gold)
        }

        // Rolled bezel, inset girdle, offset crown facets and a flat polished table.
        fun jewel(u: Float, v: Float, r: Float, n: Int) {
            fun row(scale: Float, lift: Float, phase: Double = 0.0) = ring(n, phase) { c,s ->
                at(u+r*scale*c, v+r*scale*s, r*lift)
            }
            val base = row(1f, -.035f)
            val lip = row(.98f, .19f)
            val rim = row(.84f, .27f)
            val bed = row(.77f, .22f)
            val crown = row(.56f, .42f, PI/n)
            val table = row(.35f, .48f)
            band(base, lip, gold)
            band(lip, rim, gold)
            band(rim, bed, gold)
            val center = at(u,v,r*.48f)
            for (i in 0 until n) {
                val j = (i+1)%n
                // The crown is turned half a facet. Split the two rows along
                // opposite diagonals so the six-sided cuts stay convex as well.
                tri(stone, bed[i], bed[j], crown[i])
                tri(stone, bed[j], crown[j], crown[i])
                tri(if (i==n/3) face else stone, crown[i], crown[j], table[j])
                tri(stone, crown[i], table[j], table[i])
                tri(stone, center, table[i], table[j])
            }
        }

        /** Sweep a folded vane around a quadratic spine. The ridged gold wire
         * and both enamel cells share their edges. A narrow stroke is plain wire. */
        fun feather(ax: Float, ay: Float, cx: Float, cy: Float, bx: Float, by: Float, width: Float) {
            val foil = width > 2f
            val steps = if (foil) 10 else 6
            fun row(i: Int): List<Point> {
                val t = i.toFloat()/steps
                val s = 1f-t
                val u = s*s*ax + 2*s*t*cx + t*t*bx
                val v = s*s*ay + 2*s*t*cy + t*t*by
                val dx = s*(cx-ax) + t*(bx-cx)
                val dy = s*(cy-ay) + t*(by-cy)
                val len = sqrt(dx*dx+dy*dy)
                val k = if (i==0 || i==steps) 0f else sin(PI*t).toFloat()
                val w = width * k * (.82f+.34f*t)
                fun across(f: Float, z: Float): Point {
                    val rake = if (foil) abs(f)*w*.56f else 0f
                    return at(u+(-dy*w*f+dx*rake)/len, v+(dx*w*f+dy*rake)/len, z*k-.12f)
                }
                if (!foil) return listOf(across(-1f,0f), across(0f,1.8f), across(1f,0f))
                val l = if (i==4 || i==7) .63f else 1f
                val r = if (i==5 || i==8) .66f else 1f
                return listOf(across(-l,0f), across(-l*.83f,1.1f), across(-.085f,2.2f),
                    across(.085f,2.2f), across(r*.83f,.75f), across(r,0f))
            }
            var a = row(0)
            for (i in 1..steps) {
                val b = row(i)
                for (j in 0 until a.lastIndex) {
                    val metal = if (foil && (j==1 || j==3)) plume else gold
                    if (i>1) tri(metal, a[j], b[j], a[j+1])
                    if (i<steps) tri(metal, b[j], b[j+1], a[j+1])
                }
                a = b
            }
        }
    }

    private fun cheek(side: Int, width: Float) =
        Plate(side>0) { u,v,d -> head(side*(width+d), -u, v) }

    private fun blueWing() {
        // A flared blue-steel head with two scalloped waists and gilt chamfers.
        Head().apply {
            level(-55f, 27f, 29f, steel)
            level(-43f, 27f, 24f, steel)
            level(-34f, 27f, 23.5f, steel)
            level(-23f, 27f, 27f, steel)
            level(-15f, 27f, 35f, steel, gold)
            level(-9f, 27f, 38f, steel, gold)
            level(10f, 27f, 38f, steel, gold)
            level(18f, 27f, 31f, steel, gold)
            level(26f, 27f, 26f, steel)
            level(38f, 27f, 24.5f, steel)
            level(53f, 27f, 30f, steel, gold)
            level(57f, 28f, 32f, gold)
            level(63f, 28f, 32f, gold)
            level(66f, 24f, 28f, gold)
            close(steel)
        }
        for (side in intArrayOf(-1,1)) with(cheek(side, 27f)) {
            feather(-8f,-11f, -21f,17f, -6f,34f, 6.7f)
            feather(-3f,-8f, -1f,19f, 15.5f,51f, 9.4f)
            feather(-14f,-54f, -5f,-35f, 16f,-20f, 6.8f)
            feather(-14f,13f, -13f,37f, 13f,49f, 1.55f)
            feather(-10f,-54f, 8f,-48f, 14f,-35f, 1.4f)
            feather(-17f,-49f, -19f,-24f, -9f,-6f, 1.65f)
            feather(4f,-14f, 21f,-10f, 17f,10f, 1.85f)
            feather(11f,-10f, 18f,-19f, 21f,-11f, 1.45f)
            jewel(-4f, -12f, 13.7f, 14)
        }

        // The rear of the head faces the player when preparing a downward swing.
        with(Plate(false) { u,v,d -> head(u,v,66f+d) }) {
            for (sign in intArrayOf(-1,1)) {
                feather(0f,0f, 17f*sign,5f, 19f*sign,21f, 5.2f)
                feather(0f,0f, 3f*sign,-10f, 13f*sign,-23f, 2.9f)
            }
            jewel(0f, 0f, 8f, 8)
        }
    }

    private fun drum() {
        // A short octagonal socket intersects a transverse, barrel-shaped drum.
        Head().apply {
            level(-54f, 24f, 24f, steel)
            level(-45f, 20f, 21f, steel)
            level(-41f, 21f, 22f, gold)
            level(-35f, 23f, 24f, gold)
            level(-18f, 24f, 25f, steel)
            close(steel)
        }
        val n = 24
        fun hoop(x: Float, r: Float) = ring(n) { c,s -> head(x,r*c,9f+r*s) }
        var last = hoop(-32f, 40f)
        cap(head(-32f,0f,9f), last, steel, front = true)
        fun turn(x: Float, r: Float, surface: Surface) {
            val next = hoop(x,r)
            join(last,next,surface)
            last = next
        }
        turn(-30f,44f,gold)
        turn(-25f,44f,gold)
        turn(-22f,42f,gold)
        turn(-7f,47f,steel)
        turn(-4f,48f,gold)
        turn(4f,48f,hide)
        turn(7f,47f,gold)
        turn(22f,42f,steel)
        turn(25f,44f,gold)
        turn(30f,44f,gold)
        turn(32f,40f,gold)
        cap(head(32f,0f,9f), last, steel)

        for (side in intArrayOf(-1,1)) with(cheek(side, 32f)) {
            drumRim()
            for (i in 0..11) {
                val a = 2*PI*i/12
                val c = cos(a).toFloat()
                val s = sin(a).toFloat()
                val u = 35f*c
                val v = 9f+35f*s
                val stud = ring(6) { x,y -> at(u+2.65f*x,v+2.65f*y,0f) }
                cap(at(u,v,2.5f),stud,gold,front=reverse)
                if (i%3==0) {
                    feather(9f*c,9f+9f*s, 26f*c-3f*s,9f+26f*s+3f*c,
                        24f*c-16f*s,9f+24f*s+16f*c,6.3f)
                }
            }
            jewel(0f, 9f, 16f, 12)
        }
    }

    private fun nightTail() {
        Head().apply {
            level(-53f, 22f, 23f, steel)
            level(-46f, 20f, 21f, steel)
            level(-42f, 24f, 26f, gold)
            level(-31f, 24f, 32f, steel, gold)
            level(-5f, 24f, 35f, steel, gold)
            level(12f, 24f, 31f, steel)
            level(22f, 24f, 21f, steel, gold)
            level(29f, 18f, 15f, gold)
            level(39f, 9f, 8f, plume)
            level(43f, 5f, 4f, stone)
            close(gold)
        }
        for (side in intArrayOf(-1,1)) {
            // Each swept blade grows from the shoulder and thins to a rolled tip.
            // The inner edges part above the central prism, leaving the fork open.
            fun vaneSection(z: Float, offset: Float, w: Float, h: Float): List<Point> {
                val y = side*offset
                val q = chamfer(z,w,h,y)
                val rib = w*1.15f
                val k = .09f*h
                return listOf(q[0],q[1],q[2],q[3], head(-rib,y+k,z),head(-rib,y-k,z),
                    q[4],q[5],q[6],q[7], head(rib,y-k,z),head(rib,y+k,z))
            }
            var last = vaneSection(1f, 18f, 19f, 10f)
            fun vane(z: Float, offset: Float, w: Float, h: Float) {
                val next = vaneSection(z,offset,w,h)
                for (i in last.indices) {
                    val j = (i+1)%last.size
                    val metal = when (i) {
                        1,7 -> steel
                        3,11 -> if (side>0) steel else plume
                        5,9 -> if (side>0) plume else steel
                        else -> gold
                    }
                    metal.quad(last[i], last[j], next[j], next[i])
                }
                last = next
            }
            vane(18f,26f,21f,12f)
            vane(33f,33f,18f,12f)
            vane(48f,38f,14f,10.5f)
            vane(63f,39f,10f,8f)
            vane(74f,36f,6f,4f)
            val tip = head(0f,side*28f,85f)
            cap(tip,last,gold)
            // The shorter flight feathers are rooted behind the shoulder.
            for (i in 0..1) {
                val reach = 50f + i*13f
                val a = chamfer(9f+11f*i, 12f, 7f, side*(24f+7f*i))
                val b = chamfer(26f+12f*i, 13f, 6f, side*(40f+9f*i))
                val c = chamfer(37f+13f*i, 9f, 4f, side*(48f+7f*i))
                join(a,b,steel,gold)
                join(b,c,plume,gold)
                cap(head(0f,side*(54f+5f*i),reach),c,gold)
            }

            with(cheek(side, 24f)) {
                feather(-3f,-31f, -14f,-16f, -16f,19f, 6.5f)
                feather(3f,-31f, 14f,-16f, 16f,19f, 6.5f)
                feather(-15f,-31f, -9f,-42f, 0f,-35f, 1.7f)
                feather(15f,-31f, 9f,-42f, 0f,-35f, 1.7f)
                jewel(0f,-7f,15.5f,6)
            }
        }
    }
}
