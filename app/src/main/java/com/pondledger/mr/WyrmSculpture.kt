package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Reliefs face +Z. The sculptor's coordinates here are millimetres; only emitted vertices use metres. */
internal object WyrmSculpture {
    private const val BRONZE = 0xAF6543
    private const val GOLD = 0xE5B865
    private const val TEAL = 0x236E73
    private const val NIGHT = 0x1A2932
    private const val INK = 0x100F18
    private const val BONE = 0xF3D8A1
    private const val FIRE = 0xFF6623
    private const val SUN = 0xFFE8A2
    private const val JADE = 0x51FFF0
    val finishes = mapOf(BRONZE to ForgeFinish.COPPER, GOLD to ForgeFinish.BRASS,
        TEAL to ForgeFinish.ENAMEL, NIGHT to ForgeFinish.BLUED)

    private fun p(x: Number, y: Number, z: Number) = Point(x.toFloat(), y.toFloat(), z.toFloat())
    private fun radial(c: Point, angle: Float, radius: Float): Point {
        val a = angle * PI.toFloat() / 180f
        return c + Point(radius*cos(a),radius*sin(a),0f)
    }
    private fun List<Point>.mean() = reduce { a, b -> a + b } * (1f / size)

    private class Relief {
        val geometry = FurnitureGeometry()

        /** Use the inside reference to preserve winding on the left half of the mask. */
        private fun facet(rgb: Int, vertices: List<Point>, inner: Point) {
            val a = vertices.first()
            val normal = (vertices[1]-a).cross(vertices[2]-a)
            if (normal.dot(normal) < .000001f) return
            val ordered = if (normal.dot(a-inner)>0f) vertices else vertices.asReversed()
            geometry.surfaces.getOrPut(rgb) { FurnitureSurface() }.face(ordered.map { it * .001f })
        }

        private fun join(rgb: Int, a: List<Point>, b: List<Point>) {
            val inside = (a.mean()+b.mean())*.5f
            for (i in a.indices) {
                val j = (i+1)%a.size
                facet(rgb,listOf(a[i],a[j],b[j],b[i]),inside)
            }
        }

        /** A raised polyhedral cell with a rolled perimeter, worn edge and shallow peaked face. */
        fun plate(rgb: Int, edge: Int, ring: List<Point>, depth: Float, crown: Float = 1.5f) {
            val center = ring.mean()
            val bevel = minOf(2f,depth*.44f)
            val shoulder = ring.map { it - p(0,0,bevel) }
            val back = ring.map { it - p(0,0,depth) }
            val face = ring.map { center + (it-center)*.84f }
            val inside = center - p(0,0,depth*.52f)
            join(edge,back,shoulder)
            join(edge,shoulder,face)
            for (i in face.indices) {
                val j = (i+1)%face.size
                facet(rgb,listOf(face[i],face[j],center + p(0,0,crown)),inside)
                facet(edge,listOf(back[i],back[j],center - p(0,0,depth)),inside)
            }
        }

        fun gem(rgb: Int, edge: Int, c: Point, w: Float, h: Float, d: Float, sides: Int = 8) {
            val ring = List(sides) { i ->
                val a = 2.0*PI*i/sides
                c + p(cos(a)*w, sin(a)*h, 0)
            }
            plate(rgb,edge,ring,d,minOf(d*.38f,3f))
        }

        /** Tapered elliptical rings follow the canal of a horn, whisker, crest or engraved wire. */
        fun sweep(rgb: Int, points: List<Point>, radii: List<Float>, sides: Int = 7, flatten: Float = 1f) {
            require(points.size == radii.size && points.size >= 2)
            var radial = p(0,0,1)
            val rings = points.mapIndexed { i, center ->
                val direction = (points[minOf(i+1,points.lastIndex)]-points[maxOf(0,i-1)]).unit()!!
                val projected = radial - direction*radial.dot(direction)
                radial = projected.unit() ?: direction.cross(p(0,1,0)).unit()!!
                val across = direction.cross(radial)
                List(sides) { k ->
                    val a = 2f*PI.toFloat()*k/sides
                    center + (radial*(cos(a)*flatten) + across*sin(a))*radii[i]
                }
            }
            facet(rgb,rings.first(),points[1])
            for ((a,b) in rings.zipWithNext()) join(rgb,a,b)
            facet(rgb,rings.last(),points[points.lastIndex-1])
        }

        fun wire(rgb: Int, radius: Float, vararg path: Point) {
            sweep(rgb,path.toList(),List(path.size) { radius },5)
        }

        fun band(rgb: Int, center: Point, inner: Float, outer: Float, start: Float, arc: Float, thickness: Float) {
            val steps = maxOf(4,(arc/10f).toInt())
            val sections = List(steps+1) { i ->
                val angle = start + i*arc/steps
                val back = p(0,0,thickness)
                val lo = radial(center,angle,inner)
                val hi = radial(center,angle,outer)
                listOf(lo,hi,hi-back,lo-back)
            }
            for ((a,b) in sections.zipWithNext()) join(rgb,a,b)
            if (arc<359f) {
                facet(rgb,sections.first(),sections[1].mean())
                facet(rgb,sections.last(),sections[steps-1].mean())
            }
        }

        /** Rings follow the muzzle from the nape to the nose, in the XY plane. */
        fun shell(rgb: Int, vararg crossSections: Point) {
            val rings = crossSections.toList().chunked(2).map { (center, extent) ->
                List(12) { k ->
                    val t = (k+.5)*PI/6.0
                    center + p(cos(t)*extent.x,sin(t)*extent.y,0)
                }
            }
            for ((a,b) in rings.zipWithNext()) join(rgb,a,b)
            facet(rgb,rings.first(),rings[1].mean())
            facet(rgb,rings.last(),rings[rings.lastIndex-1].mean())
        }
    }

    fun head(): FurnitureGeometry = with(Relief()) {
        // Broad iron skull, enamel nose bridge, articulated lower jaw and the shadow in the open mouth.
        shell(NIGHT,p(0,29,-67),p(37,39,0), p(0,29,-42),p(75,60,0),
            p(0,27,10),p(80,56,0), p(0,28,44),p(60,42,0), p(0,20,60),p(32,27,0))
        shell(BRONZE,p(0,-11,-27),p(39,22,0),p(0,-21,21),p(50,26,0),
            p(0,-24,67),p(34,17,0),p(0,-23,88),p(26,11,0))
        shell(INK,p(0,-5,33),p(37,13,0),p(0,-9,79),p(29,8,0),p(0,-8,87),p(25,7,0))
        shell(TEAL,p(0,23,30),p(41,26,0),p(0,20,65),p(33,22,0),
            p(0,14,88),p(36,17,0),p(0,15,104),p(28,12,0))
        for (side in listOf(-1,1)) {
            fun m(x:Number,y:Number,z:Number)=p(side*x.toFloat(),y,z)
            fun plateSide(rgb:Int, rim:Int, depth:Float, vararg ring:Point) =
                plate(rgb,rim,ring.toList(),depth)
            // Long swept temple horns with a second brow tine and two chased collars.
            sweep(BRONZE,listOf(m(43,61,-12),m(52,84,-18),m(71,103,-31),m(92,122,-41),m(102,147,-54)),
                listOf(17f,14f,10f,6f,.85f),10)
            sweep(GOLD,listOf(m(45,66,-14),m(49,76,-17),m(53,82,-18)),listOf(18f,17f,15f),10)
            sweep(GOLD,listOf(m(62,94,-24),m(67,99,-28)),listOf(13.5f,12.7f),10)
            sweep(BONE,listOf(m(84,115,-37),m(94,126,-43),m(102,147,-54)),listOf(8.4f,6.4f,.95f),9)
            sweep(GOLD,listOf(m(54,84,-18),m(56,106,-21),m(50,127,-24)),listOf(8f,4.8f,.74f))
            // Receding mane blades overlap like cheek armour. Each layer has a different rake.
            for (i in 0..3) {
                val h=55-i*18
                val z=8+i*5
                val reach=112-i*4
                plateSide(if(i%2==0) TEAL else BRONZE,GOLD,10f,
                    m(51,h+5,z+5),m(76,h+11,z),m(reach,h+27-i*11,z-18),
                    m(90,h-5-i*5,z-1),m(65,h-16,z+7))
                wire(GOLD,1.6f,m(64,h-4,z+10),m(81,h+1-i*2,z+6),m(reach-8,h+19-i*10,z-8))
            }
            plateSide(TEAL,BRONZE,16f,m(20,26,60),m(41,29,56),m(70,38,29),
                m(72,14,30),m(55,-10,45),m(31,-5,65))
            // Recess, bright iris in eyes(), and narrow vertical obsidian pupil.
            plateSide(INK,GOLD,10f,m(12,38,66),m(32,54,57),m(58,52,44),
                m(49,32,53),m(30,24,64),m(17,29,66))
            plateSide(INK,INK,3f,m(31,44,69),m(34,38,69),m(31,30,70),m(29,38,70))
            plateSide(BRONZE,GOLD,16f,m(3,51,72),m(19,70,60),m(48,81,33),
                m(82,86,4),m(61,58,40),m(31,49,67),m(14,39,71))
            wire(GOLD,2.3f,m(12,47,74),m(31,57,68),m(53,68,42),m(77,83,12))
            for(i in 0..2) {
                val x=44+i*6
                val y=16-i*6
                plateSide(TEAL,GOLD,6f,m(x-7,y+6,59-i*5),m(x+9,y+12,50-i*5),
                    m(x+6,y-6,51-i*5),m(x-3,y-9,61-i*5))
            }
            // Nasal flanges, paired cavities and swept gold whiskers.
            plateSide(BRONZE,GOLD,8f,m(2,26,103),m(16,32,100),m(31,27,94),
                m(32,9,99),m(16,6,106),m(5,11,106))
            plateSide(INK,INK,5f,m(9,16,109),m(14,23,108),m(26,20,104),
                m(21,13,108),m(14,12,109))
            sweep(GOLD,listOf(m(23,9,94),m(43,4,93),m(67,-4,73),m(89,7,60),m(97,22,55),m(94,30,53)),
                listOf(3.6f,2.9f,2.4f,1.98f,1.55f,.6f),6)
            sweep(BONE,listOf(m(24,2,85),m(26,-10,87),m(22,-19,92)),listOf(4.6f,3f,.65f))
            sweep(BONE,listOf(m(14,1,90),m(14,-8,90)),listOf(2.8f,.55f))
            sweep(BRONZE,listOf(m(21,-25,70),m(24,-42,65),m(19,-58,53)),listOf(7f,4.3f,.7f))
            wire(GOLD,2.0f,m(0,-27,91),m(21,-26,90),m(35,-19,74),m(46,-9,38))
        }
        plate(TEAL,GOLD,listOf(p(0,109,11),p(22,75,46),p(14,50,68),
            p(0,27,81),p(-14,50,68),p(-22,75,46)),14f,6f)
        plate(BRONZE,GOLD,listOf(p(0,45,76),p(11,37,78),p(0,17,109),p(-11,37,78)),7f,2.5f)
        plate(TEAL,GOLD,listOf(p(-19,-29,83),p(0,-23,91),p(19,-29,83),p(0,-64,56)),9f,4f)
        gem(INK,GOLD,p(0,68,65),11f,16f,8f,4)
        geometry
    }

    fun eyes(): FurnitureGeometry = with(Relief()) {
        for(side in listOf(-1,1)) {
            fun e(x:Int,y:Int,z:Int)=p(side*x,y,z)
            plate(SUN,FIRE,listOf(e(16,38,68),e(35,45,63),e(49,45,56),e(43,35,62),
                e(30,29,67),e(21,32,68)),4f,.8f)
            gem(SUN,SUN,e(36,40,69),1.64f,1.5f,1.6f,6)
            wire(FIRE,1.2f,e(3,-6,89),e(16,-7,88),e(27,-3,84))
        }
        gem(JADE,JADE,p(0,68,69),6.3f,10.5f,4f,4)
        geometry
    }

    fun ascended(): FurnitureGeometry = with(Relief()) {
        val hub=p(0,32,-77)
        for (i in 0 until 12) {
            val a=i*30f
            band(if(i%3==0)SUN else FIRE,hub,102f,105f,a+2f,25f,4f)
            band(FIRE,hub,110f,112f,a+9f,14f,3f)
            val tip=radial(hub,a,117f)
            plate(SUN,SUN,listOf(tip,radial(hub,a+2.6f,108f),radial(hub,a,101f),
                radial(hub,a-2.6f,108f)),3f)
        }
        gem(SUN,FIRE,p(0,68,73),8f,12.4f,3f,4)
        for(side in listOf(-1,1)) {
            wire(FIRE,1.45f,p(side*13,49,77),p(side*30,59,71),p(side*51,70,45),p(side*73,82,20))
            wire(SUN,1.08f,p(side*13,32,91),p(side*16,29,97),p(side*25,29,100))
        }
        geometry
    }

    /** The wing hinges are separate so the boss may unfold them as the last seals wake. */
    fun wing(side: Int): FurnitureGeometry = with(Relief()) {
        fun w(x:Number,y:Number,z:Number)=p(side*x.toFloat(),y,z)
        val pivot=w(0,0,0)
        val tips=listOf(w(80,95,-18),w(123,82,-35),w(149,52,-40),w(139,13,-34),w(125,-24,-29),w(89,-55,-17))
        val roots=listOf(w(22,52,-8),w(62,70,-18),w(91,53,-25),w(102,25,-23),w(93,-6,-21),w(78,-27,-14),w(45,-41,-9))
        for(i in tips.indices) {
            val knee=(tips[i]+pivot)*.54f + w(0,7,4)
            plate(if(i%2==0) TEAL else NIGHT,BRONZE,listOf(w(2,0,-4),roots[i],tips[i],roots[i+1]),7f,3.4f)
            sweep(GOLD,listOf(pivot,knee,tips[i]+w(0,0,2)),listOf(4.8f,3.3f,.74f),6)
            val tip=tips[i]*.89f+w(0,0,4)
            val direction=(tip-knee).unit()!!
            val normal=direction.cross(p(0,0,1))*4.4f
            val mid=knee*.36f+tip*.64f
            plate(TEAL,GOLD,listOf(knee,mid+normal,tip,mid-normal),3f)
        }
        gem(BRONZE,GOLD,pivot+p(0,0,5),21f,21f,14f,12)
        gem(TEAL,GOLD,pivot+p(0,0,10),13f,13f,6f,10)
        gem(GOLD,BRONZE,pivot+p(0,0,14),6f,6f,5f,6)
        geometry
    }

    fun seal(): FurnitureGeometry = with(Relief()) {
        val c=p(0,0,0)
        gem(NIGHT,BRONZE,c,55f,55f,12f,12)
        band(GOLD,p(0,0,4),43f,46f,0f,360f,5f)
        band(BRONZE,p(0,0,5),38f,39.6f,0f,360f,4f)
        for(i in 0..7) {
            val a=45f*i
            plate(TEAL,GOLD,listOf(radial(c,a,61f),radial(c,a+8,51f),
                radial(c,a,45f),radial(c,a-8,51f)).map {it+p(0,0,6)},8f)
        }
        geometry
    }

    /** Anvil, tribute crown and three-faceted relic. */
    fun glyph(index: Int): FurnitureGeometry = with(Relief()) {
        fun q(x:Int,y:Int)=p(x,y,8)
        when (index) {
            0 -> {
                wire(SUN,3.3f,q(-27,11),q(25,11),q(17,3),q(-14,3),q(-27,11))
                wire(SUN,3f,q(-12,3),q(-6,-5),q(-13,-14),q(13,-14),q(6,-5),q(12,3))
                gem(FIRE,FIRE,q(0,22),4f,6.6f,3f,4)
            }
            1 -> {
                wire(0xFFD24F,3.1f,q(-19,-10),q(-24,14),q(-11,5),q(0,22),
                    q(11,5),q(24,14),q(19,-10),q(-19,-10))
                wire(SUN,2.4f,q(-16,-18),q(16,-18))
                gem(SUN,SUN,q(0,0),4.6f,5.3f,3f,4)
            }
            else -> {
                wire(JADE,2.74f,q(0,-24),q(-19,6),q(-8,20),q(8,20),q(19,6),q(0,-24))
                wire(JADE,1.95f,q(-8,20),q(-6,5),q(0,-24),q(6,5),q(8,20))
                wire(JADE,1.9f,q(-19,6),q(19,6))
            }
        }
        geometry
    }

    fun halo(): FurnitureGeometry = with(Relief()) {
        val center=p(0,0,5)
        for(i in 0..3) {
            val a=90f*i
            band(SUN,center,63f,68f,a+7,76f,5f)
            band(FIRE,center,69f,71f,a+23,44f,4f)
            plate(SUN,FIRE,listOf(radial(center,a,77f),radial(center,a+6,68f),
                radial(center,a,57f),radial(center,a-6,68f)),4f)
        }
        geometry
    }
}
