package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Cast ornaments on a collectible, in its local X/Z plane. Control points use millimetres. */
internal object GalleryFiligree {
    private data class Knot(val x: Float, val z: Float, val breadth: Float, val height: Float, val y: Float = 8f)

    /** Sweep a faceted oval along the curve. U follows the length, V follows the rolled rim. */
    private fun FurnitureGeometry.sweep(role: Int, path: List<Knot>, sides: Int = 8) {
        val mesh = surfaces.getOrPut(role) { FurnitureSurface() }
        fun ring(i: Int): List<Point> {
            val start = path[(i - 1).coerceAtLeast(0)]
            val end = path[(i + 1).coerceAtMost(path.lastIndex)]
            val across = Point(end.z - start.z, 0f, start.x - end.x).unit()!!
            val s = path[i]
            return List(sides) { n ->
                val angle = 2 * PI * n / sides
                val center = Point(s.x, s.y + s.height * sin(angle).toFloat(), s.z)
                (center + across * (s.breadth * cos(angle).toFloat())) * .001f
            }
        }
        var current = ring(0)
        mesh.face(current.asReversed())
        for (i in 1 until path.size) {
            val next = ring(i)
            val u0 = (i - 1f) / path.lastIndex
            val u1 = i.toFloat() / path.lastIndex
            for (j in current.indices) {
                val k = (j + 1) % sides
                val v0 = j.toFloat() / sides
                val v1 = (j + 1f) / sides
                mesh.face(listOf(current[j], current[k], next[k], next[j]),
                    listOf(u0 to v0, u0 to v1, u1 to v1, u1 to v0))
            }
            current = next
        }
        mesh.face(current)
    }

    private fun FurnitureGeometry.jewel(
        x: Float, z: Float, y: Float, rx: Float, rz: Float, h: Float, facets: Int, role: Int
    ) {
        val surface = surfaces.getOrPut(role) { FurnitureSurface() }
        fun rim(lift: Float, scale: Float) = List(facets) { i ->
            val t = 2 * PI * i / facets
            Point(x + rx * scale * cos(t).toFloat(), y + lift, z - rz * scale * sin(t).toFloat()) * .001f
        }
        val foot = rim(0f, .93f)
        val edge = rim(h * .34f, 1f)
        val crown = rim(h, .60f)
        surface.face(foot.asReversed())
        for ((a, b) in listOf(foot to edge, edge to crown)) for (i in a.indices) {
            val j = (i + 1) % facets
            surface.face(listOf(a[i], a[j], b[j], b[i]))
        }
        surface.face(crown)
    }

    private fun FurnitureGeometry.grip(shape: Int, finished: Boolean) {
        // Leather narrows towards the centre, with two rolled bands and a continuous spiral seam.
        val path = listOf(Knot(118f, 0f, 13f, 9.6f), Knot(128f, 0f, 12f, 9.1f),
            Knot(148f, 0f, 10.5f, 8.1f), Knot(168f, 0f, 10.4f, 8.1f),
            Knot(190f, 0f, 11.5f, 8.9f), Knot(203f, 0f, 12f, 9f))
        sweep(HIDE, path, 12)
        for (x in listOf(119f, 194f)) {
            sweep(TRIM, listOf(Knot(x, 0f, 13f, 9.4f), Knot(x + 1.8f, 0f, 14f, 10f),
                Knot(x + 6f, 0f, 14f, 10f), Knot(x + 7.6f, 0f, 12.5f, 9.3f)), 10)
        }
        if (!finished) return
        val turns = if (shape == 1 || shape == 3) 5 else 4
        val mesh = surfaces.getOrPut(INK) { FurnitureSurface() }
        val count = turns * 14
        fun seam(index: Int, offset: Float, crown: Float): Point {
            val t = index.toFloat() / count
            val x = 125f + 69f * t + offset
            val right = path.indexOfFirst { it.x >= x }.coerceAtLeast(1)
            val a = path[right - 1]
            val b = path[right]
            val ratio = (x - a.x) / (b.x - a.x)
            val ry = a.height + (b.height - a.height) * ratio + crown
            val rz = a.breadth + (b.breadth - a.breadth) * ratio + crown
            val angle = 2 * PI * turns * t
            return Point(x, 8f + ry * sin(angle).toFloat(), -rz * cos(angle).toFloat()) * .001f
        }
        for (i in 0 until count) {
            val a = seam(i, -1.1f, .14f)
            val b = seam(i, 0f, .85f)
            val c = seam(i, 1.1f, .14f)
            val d = seam(i + 1, -1.1f, .14f)
            val e = seam(i + 1, 0f, .85f)
            val f = seam(i + 1, 1.1f, .14f)
            mesh.face(listOf(a, d, e, b))
            mesh.face(listOf(b, e, f, c))
        }
    }

    private fun FurnitureGeometry.wings(shape: Int, motif: Int, finished: Boolean) {
        for (s in listOf(-1f, 1f)) {
            fun k(x: Float, z: Float, width: Float, thickness: Float = 5.4f, y: Float = 8f) =
                Knot(x, s * z, width, thickness, y)
            val tip = when (motif) {
                0 -> 0f
                1 -> 8f
                2 -> -6f
                else -> -12f
            }
            val path = when (shape) {
                0 -> listOf(k(113f, 0f, 12f, 8f), k(114f, 21f, 10f, 7f), k(118f, 37f, 6f),
                    k(115f, 54f, 5f), k(107f, 70f, 6.8f), k(95f + tip, 81f, 2f, 2f))
                1 -> listOf(k(111f, 0f, 14f, 8f), k(110f, 22f, 10f), k(98f, 42f, 7f),
                    k(87f, 60f, 9f), k(82f, 75f, 7f), k(84f + tip, 88f, 1.6f, 2f))
                2 -> if (s < 0) listOf(k(111f, 0f, 11f, 8f), k(105f, 24f, 7f),
                    k(96f, 41f, 5f), k(97f, 55f, 6f), k(108f + tip, 62f, 2f, 2f))
                else listOf(k(111f, 0f, 11f, 8f), k(112f, 30f, 8f), k(126f, 55f, 5f),
                    k(147f + tip, 68f, 4f), k(175f, 66f, 4f), k(196f, 50f, 4f),
                    k(205f, 26f, 5f), k(206f, 9f, 6f))
                4 -> listOf(k(109f,0f,14f,8f), k(109f,21f,8f), k(123f,36f,9f),
                    k(120f,52f,7f), k(100f+tip,63f,2f,2f))
                5 -> listOf(k(111f,0f,12f,8f), k(107f,18f,8f), k(93f,34f,6f),
                    k(87f,49f,8f), k(94f,58f,5f), k(108f+tip,57f,1.6f,2f))
                6 -> listOf(k(109f,0f,13f,8f), k(120f,19f,10f), k(116f,35f,7f),
                    k(100f,42f,6f), k(83f+tip,32f,1.8f,2f))
                8 -> listOf(k(112f,0f,12f,8f),k(101f,24f,8f),k(74f,45f,10f),
                    k(64f,63f,8f),k(89f+tip,68f,2f,2f))
                9 -> listOf(k(111f,0f,11f,8f),k(115f,22f,8f),k(137f,36f,7f),
                    k(128f,56f,7f),k(106f+tip,61f,2f,2f))
                10 -> listOf(k(112f,0f,12f,8f),k(111f,17f,8f),k(95f,31f,8f),
                    k(113f,46f,5f),k(114f+tip,63f,3f,3f))
                11 -> listOf(k(110f,0f,12f,8f),k(109f,20f,8f),k(88f,41f,6f),
                    k(69f,52f,8f),k(65f+tip,65f,2f,2f))
                12 -> listOf(k(109f,0f,12f,8f),k(93f,21f,8f),k(96f,36f,6f),
                    k(105f,46f,7f),k(103f,63f,4f),k(90f+tip,72f,3f,3f))
                13 -> listOf(k(110f,0f,13f,8f),k(114f,17f,7f),k(114f,28f,7f),
                    k(112f,38f,6f),k(105f+tip,43f,2f,2f))
                14 -> listOf(k(109f,0f,9f,8f),k(111f,19f,6f),k(122f,28f,5f),
                    k(131f,40f,6f),k(129f,55f,4f),k(119f+tip,62f,3f))
                15 -> listOf(k(113f,0f,12f,8f),k(112f,24f,8f),k(101f,38f,9f),
                    k(81f,42f,6f),k(71f+tip,39f,1f,1.5f))
                16 -> listOf(k(108f,0f,10f),k(115f,23f,7f),k(104f,42f,9f),
                    k(84f,53f,6f),k(72f,71f,5f),k(80f+tip,86f,1f))
                17 -> listOf(k(106f,0f,12f),k(110f,22f,10f),k(128f,39f,8f),
                    k(143f,40f,5f),k(155f+tip,31f,1.5f))
                18 -> listOf(k(113f,0f,11f),k(101f,18f,10f),k(85f,30f,9f),
                    k(77f,39f,6f),k(55f+tip,46f,1.5f))
                20 -> listOf(k(110f,0f,11f),k(105f,19f,8f),k(92f,35f,6f),
                    k(90f,51f,7f),k(103f,66f,6f),k(118f+tip,69f,1.5f))
                21 -> listOf(k(108f,0f,12f),k(112f,21f,9f),k(95f,40f,8f),
                    k(98f,61f,5f),k(78f+tip,84f,1.2f))
                22 -> listOf(k(105f,0f,9f),k(101f,26f,7f),k(83f,42f,10f),
                    k(67f,46f,5f),k(50f+tip,61f,1.5f))
                23 -> listOf(k(110f,0f,11f),k(122f,22f,7f),k(124f,46f,8f),
                    k(114f,62f,8f),k(93f,69f,4f),k(76f+tip,63f,1f))
                24 -> listOf(k(102f,0f,9f),k(105f,23f,9f),k(94f,41f,7f),
                    k(75f,54f,6f),k(38f+tip,64f,1.2f))
                25 -> listOf(k(109f,0f,11f),k(119f,21f,8f),k(109f,40f,8f),
                    k(89f,52f,9f),k(72f,42f,7f),k(73f+tip,32f,1.5f))
                26 -> listOf(k(106f,0f,10f),k(99f,24f,9f),k(78f,46f,7f),k(83f,61f,9f),
                    k(101f,63f,6f),k(110f+tip,51f,1.5f))
                27 -> listOf(k(108f,0f,10f),k(115f,22f,7f),k(106f,49f,8f),k(87f,60f,6f),
                    k(62f,53f,4f),k(49f+tip,39f,1f))
                28 -> listOf(k(106f,0f,11f),k(93f,21f,7f),k(76f,37f,11f),k(70f,58f,7f),k(41f+tip,73f,1f))
                29 -> listOf(k(109f,0f,11f),k(109f,24f,7f),k(122f,47f,6f),k(107f,65f,7f),k(88f,61f,4f),k(83f+tip,43f,1f))
                30 -> listOf(k(106f,0f,10f),k(97f,26f,9f),k(99f,40f,6f),k(89f,61f,10f),k(62f+tip,75f,1f))
                31 -> listOf(k(110f,0f,11f),k(103f,26f,7f),k(83f,44f,11f),k(69f,47f,6f),k(43f+tip,45f,1f))
                32 -> listOf(k(110f,0f,11f),k(93f,28f,9f),k(100f,50f,8f),k(118f,60f,5f),k(111f+tip,75f,2f))
                33 -> listOf(k(110f,0f,9f),k(122f,23f,9f),k(113f,53f,7f),k(86f,63f,5f),k(74f+tip,77f,1f))
                34 -> listOf(k(105f,0f,12f),k(94f,22f,9f),k(76f,30f,7f),k(69f,54f,9f),k(86f,64f,6f),k(101f+tip,50f,1f))
                36 -> listOf(k(110f,0f,11f),k(98f,23f,8f),k(120f,39f,7f),k(94f,47f,8f),k(63f+tip,76f,2f))
                37 -> listOf(k(110f,0f,12f),k(113f,24f,9f),k(99f,48f,7f),k(81f,61f,8f),k(62f+tip,54f,2f))
                38 -> listOf(k(110f,0f,11f),k(86f,22f,8f),k(76f,44f,6f),k(91f,60f,8f),k(119f+tip,54f,2f))
                40 -> listOf(k(110f,0f,12f),k(103f,23f,8f),k(85f,44f,13f),k(57f+tip,72f,1f))
                41 -> listOf(k(109f,0f,9f),k(119f,21f,8f),k(113f,36f,6f),k(94f,39f,6f),k(87f+tip,28f,1f))
                42 -> listOf(k(110f,0f,11f),k(98f,24f,7f),k(103f,45f,10f),k(127f+tip,64f,1f))
                43 -> listOf(k(110f,0f,10f),k(116f,20f,11f),k(91f,44f,9f),k(85f,61f,6f),k(62f+tip,77f,2f))
                39 -> listOf(k(110f,0f,11f),k(123f,21f,9f),k(114f,37f,8f),k(82f,54f,7f),k(53f+tip,54f,1f))
                35 -> listOf(k(110f,0f,11f),k(94f,27f,11f),k(105f,51f,6f),k(89f,64f,12f),k(61f+tip,59f,1f))
                19 -> listOf(k(110f,0f,12f),k(110f,24f,8f),k(119f,36f,7f),
                    k(96f,53f,9f),k(110f,67f,5f),k(100f+tip,85f,1.3f))
                7 -> listOf(k(111f,0f,12f,8f), k(110f,23f,10f), k(93f,47f,7f),
                    k(98f,61f,6f), k(76f+tip,79f,2f,2f))
                else -> listOf(k(112f, 0f, 13f, 8f), k(109f, 22f, 11f),
                    k(97f, 48f, 7f), k(98f, 64f, 8f), k(88f, 77f, 6f),
                    k(71f + tip, 84f, 1.6f, 2f))
            }
            sweep(TRIM, path)
            if (!finished) continue
            // A line bound to the crown of each wing gives the display silhouette a second colour.
            sweep(INK, path.dropLast(1).map { it.copy(breadth = 1.6f, height = .9f, y = it.y + it.height) }, 5)
            val p = path[path.size - 2]
            jewel(p.x, p.z, p.y + p.height - 1f, 4.4f, 4.2f, 3.2f, 6, GEM)
            if (shape == 2 && s > 0) {
                sweep(TRIM, listOf(k(116f, 20f, 5f), k(137f, 41f, 3f), k(160f, 53f, 2f),
                    k(184f, 54f, 2.3f), k(196f, 49f, 3f)), 6)
                continue
            }
            // Motif changes the silhouette as well as the inlaid line.
            when (motif) {
                0 -> sweep(TRIM, listOf(k(110f, 16f, 5f), k(100f, 30f, 3f),
                    k(102f, 41f, 3f), path[2].copy(breadth = 3f)), 6)
                1 -> {
                    val pin = path[2]
                    jewel(pin.x, pin.z, 11f, 11f, 11f, 4f, 4, TRIM)
                    jewel(pin.x, pin.z, 14f, 6.4f, 6.4f, 4f, 4, GEM)
                }
                2 -> for (n in 0..2) {
                    val pin = path[n + 1]
                    sweep(TRIM, listOf(pin.copy(breadth = 5f, height = 3f, y = 10f),
                        k(pin.x - 10f, s * pin.z + 2f, 4.6f, 3f, 10f),
                        k(pin.x - 17f, s * pin.z + 12f, 1.3f, 1.5f, 10f)), 6)
                }
                else -> for (n in 0..2) {
                    val pin = path[n + 1]
                    sweep(TRIM, listOf(pin.copy(breadth = 3f, height = 3.5f),
                        k(pin.x + 9f, s * pin.z + 10f, 4f, 3f),
                        k(pin.x + 5f, s * pin.z + 20f, 1f, 1.2f)), 6)
                }
            }
        }
    }

    /** Side silhouettes grow on the first hit. Their settings and enamel arrive at later stages. */
    fun constellation(geometry:FurnitureGeometry, shape:Int, motif:Int, stage:BladeStage) = with(geometry) {
        val chased = stage >= BladeStage.PATTERNED
        val mount = if (chased) TRIM else POLISHED_EDGE
        for (s in listOf(-1f,1f)) {
            fun p(x:Int,z:Int,w:Float,h:Float=5f) = Knot(x.toFloat(),s*z,w,h,6f)
            val path = when (shape) {
                4 -> listOf(p(-200,24,14f),p(-201,48,13f),p(-217,69,16f),
                    p(-250,84,13f),p(-284,90,1f,1f))
                5 -> listOf(p(-162,18,12f),p(-169,42,11f),p(-189,62,9f),
                    p(-222,66,8f),p(-261,58,6f),p(-275,59,14f),p(-301,69,1f,1f))
                6 -> List(19) { i ->
                    val a = i*PI/18.0
                    Knot(-232f+77f*cos(a).toFloat(),s*77f*sin(a).toFloat(),
                        if(i%6==0)8f else 4.5f,4.5f,6f)
                }
                else -> listOf(p(-201,24,13f),p(-179,55,9f),p(-144,73,10f),
                    p(-109,80,8f),p(-63,83,1f,1f))
            }
            sweep(mount,path,8)
            when(shape) {
                4 -> {
                    sweep(mount,listOf(p(-268,88,7f),p(-234,94,10f),p(-197,96,12f),
                        p(-157,90,13f),p(-124,77,11f),p(-102,52,1f,1f)))
                    sweep(mount,listOf(p(-197,93,9f),p(-182,69,7f),p(-183,45,6f),p(-185,24,7f)))
                }
                5 -> sweep(mount,listOf(p(-185,53,6f),p(-190,77,6f),p(-214,87,1f,1f)))
                6 -> for (i in listOf(3,9,15)) {
                    val k=path[i]
                    jewel(k.x,k.z,3f,13f,17f,9f,4,mount)
                    if(chased) jewel(k.x,k.z,11f,7f,10f,6f,4,GEM)
                }
                7 -> for(j in 0..2) sweep(mount,listOf(p(-155+j*26,35,7.5f),
                    p(-124+j*26,57,8f),p(-80+j*26,62,1f,1f)))
            }
            if(chased) {
                sweep(INK,path.dropLast(1).map { it.copy(breadth=1.7f, height=.95f, y=it.y+it.height) },6)
                val pin=path[path.size/2]
                jewel(pin.x,pin.z,10f,8f,7f,5f,4+motif,GEM)
            }
        }
        if (stage>=BladeStage.FITTED) {
            val x=listOf(-202f,-172f,-236f,-166f)[shape-4]
            jewel(x,0f,10f,24f,22f,5f,8,TRIM)
            jewel(x,0f,14f,18f,16f,6f,4+motif,GEM)
        }
    }

    /** Festival pieces use a shared open centre. Inlays stay outside the five focus markers. */
    fun festival(g:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(g) {
        val chased=stage>=BladeStage.PATTERNED
        val finished=stage==BladeStage.FINISHED
        val bezel=if(chased)TRIM else POLISHED_EDGE
        val foil=if(chased)FESTIVAL_ENAMEL else FULLER_STEEL
        val phase=if(chased)motif else 0
        for(sign in listOf(-1f,1f)){
            fun p(x:Int,z:Int,w:Float=4f,y:Float=7f,h:Float=3f)=Knot(x.toFloat(),sign*z,w,h,y)
            fun rim(vararg pts:Knot){
                sweep(bezel,pts.asList())
                if(chased)sweep(INK,pts.map{it.copy(breadth=1.1f,height=.8f,y=it.y+it.height)},5)
            }
            fun bead(x:Int,z:Int,r:Float){
                jewel(x.toFloat(),sign*z,8f,r+3,r+3,5f,8,bezel)
                if(chased)jewel(x.toFloat(),sign*z,12f,r,r,5f,4+phase,GEM)
            }
            when(shape){
                8->{
                    // Two pairs of raised, enamelled wings and a pair of curled feelers.
                    sweep(foil,listOf(p(-190,18,9f),p(-214,39,25f),p(-235,63,29f),p(-259,86,11f),p(-271,94,1f)))
                    rim(p(-198,19,7f),p(-235,31),p(-263,55),p(-276,82),p(-270,94),
                        p(-242,92),p(-212,77),p(-183,30,6f))
                    sweep(foil,listOf(p(-172,15,7f),p(-165,43,22f),p(-159,64,20f),p(-148,78,4f)))
                    rim(p(-186,24),p(-188,60),p(-177,78),p(-156,84),p(-137,74),
                        p(-130,49),p(-143,23))
                    rim(p(-238,14),p(-258,29,3f),p(-288,34,2.5f),p(-296,43,2f))
                    if(chased){
                        rim(p(-189,22,2f,11f),p(-227,57,3f,11f),p(-269,90,2f,11f))
                        rim(p(-175,24,2f,11f),p(-168,54,3f,11f),p(-153,78,1f,11f))
                        bead(-235,64,11f)
                        bead(-162,58,7f)
                    }
                    if(finished)bead(-296,43,3.5f)
                }
                9->{
                    // A bright lyre with a curled whale tail and a harp bridge.
                    rim(p(-92,20,10f),p(-108,51,11f),p(-143,79,10f),p(-184,85,9f),
                        p(-223,70,10f),p(-259,67,8f),p(-279,84,5f),p(-280,96,1f))
                    rim(p(-105,36,5f),p(-138,56,6f),p(-173,60,4f),p(-192,52,2f))
                    rim(p(-248,0,5f),p(-251,35,5f),p(-259,67,6f))
                    sweep(foil,listOf(p(-271,8,9f),p(-292,27,14f),p(-298,46,8f),p(-315,57,1f)))
                    if(stage>=BladeStage.EDGED){
                        for(i in 1..3){
                            val z=14*i+8
                            sweep(if(chased)INK else POLISHED_EDGE,
                                listOf(p(-250-i*2,z,1.3f,8f,1.3f),p(-101-i*10,z,1.3f,8f,1.3f)),5)
                        }
                    }
                    bead(-158,82,8f)
                    if(finished)bead(-254,65,6f)
                }
                10->{
                    // Festival lantern with three lifted ribs, hanging dew drops and tassels.
                    rim(p(-298,0,4f),p(-295,32),p(-282,62,6f),p(-277,76,1f))
                    rim(p(-153,0,5f),p(-154,38,5f),p(-165,64,5f),p(-164,72,1f))
                    for(j in 0..2) {
                        val z=18+j*14
                        val mid=31+j*24
                        rim(p(-288,z,4f,10f),p(-263,mid-7,4f,11f),p(-222,mid,4f,12f),
                            p(-181,mid-7,4f,11f),p(-155,z,4f,10f))
                    }
                    if(chased) {
                        bead(-220,55,10f)
                        bead(-220,79,5f)
                        sweep(INK,listOf(p(-157,39,2f),p(-130,48,2f),p(-115,48,2f)),5)
                        bead(-115,48,5f)
                    }
                    if(finished)for(i in -1..1) sweep(TRIM,listOf(p(-114,48+i*3,2f),p(-94,46+i*6,2f),
                        p(-79+i*4,49+i*7,1f)),5)
                }
                11->{
                    // Diamond kite with raised spars. Streamers curl past the interlocking sails.
                    sweep(foil,listOf(p(-275,20,3f),p(-234,51,28f),p(-211,73,25f),
                        p(-205,97,1f)))
                    rim(p(-313,8,3f),p(-262,49),p(-206,97,6f),p(-144,57),
                        p(-94,15,4f))
                    rim(p(-206,6,3f,14f),p(-206,54,4f,11f),p(-206,97,3f,9f))
                    rim(p(-203,91),p(-158,76,6f),p(-113,82,7f),p(-68,75,5f),
                        p(-17,53,5f),p(16,56,1f))
                    if(chased){
                        bead(-205,69,10f)
                        bead(-110,82,5f)
                        rim(p(-231,38,2f,11f),p(-258,57,2f),p(-285,62,1f))
                    }
                    if(finished)bead(-164,76,6f)
                }
            }
        }
        if(chased){
            val x=listOf(-202f,-249f,-221f,-207f)[shape-8]
            jewel(x,0f,9f,23f,18f,6f,8,TRIM)
            if(stage>=BladeStage.FITTED)jewel(x,0f,14f,15f,12f,6f,4+phase,GEM)
        }
    }

    fun ocean(geometry:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(geometry){
        val chased=stage>=BladeStage.PATTERNED
        val finish=stage==BladeStage.FINISHED
        val rim=if(chased)TRIM else POLISHED_EDGE
        val shell=if(chased)FESTIVAL_ENAMEL else FULLER_STEEL
        val cut=if(chased)motif else 0
        fun pearl(x:Float,z:Float,r:Float,y:Float=10f){
            jewel(x,z,y-4f,r+2.4f,r+2.4f,5f,10,rim)
            if(chased)jewel(x,z,y,r,r,4.5f,5+cut,GEM)
        }
        for(s in listOf(-1f,1f)){
            fun p(x:Int,z:Int,w:Float=3f,y:Float=9f,h:Float=2.2f)=Knot(x.toFloat(),s*z,w,h,y)
            fun curl(vararg knots:Knot){
                sweep(rim,knots.asList(),7)
                if(chased)sweep(INK,knots.map{it.copy(breadth=1.15f,height=.64f,y=it.y+it.height)},5)
            }
            when(shape){
                12->{
                    // A garden of coral stems around a faceted pearl.
                    curl(p(-123,9,9f),p(-156,31,7f),p(-190,45,9f),p(-224,48,6f),
                        p(-257,44,6f),p(-284,57,6f),p(-299,68,5f))
                    curl(p(-179,41,6f),p(-187,63,5f),p(-205,78,4f),p(-211,93,3f))
                    curl(p(-208,46,7f),p(-230,61,6f),p(-236,81,5f),p(-253,91,4f))
                    curl(p(-256,44,5f),p(-267,24,5f),p(-278,18,4f),p(-303,21,4f),p(-315,34))
                    curl(p(-225,50,5f),p(-242,65,4f),p(-259,68),p(-269,82))
                    for((x,z) in listOf(-211 to 93,-253 to 91,-299 to 68,-315 to 34,-269 to 82)){
                        pearl(x.toFloat(),s*z,5.5f)
                    }
                    sweep(shell,listOf(p(-66,14,7f),p(-80,37,12f),p(-109,59,15f),p(-137,66,9f),p(-160,61,1f)))
                    curl(p(-63,12,4f,12f),p(-87,36,3f,12f),p(-117,59,3f,12f),p(-161,61,1f,12f))
                    if(finish)pearl(-236f,s*79,5f,13f)
                }
                13->{
                    // Broad pleats fan out from the hinge into separate scalloped lobes.
                    for(i in 0..4){
                        val end=-302+5*i+i*i*2
                        val z=14+19*i
                        val mid=(end+61)/2
                        val path=listOf(p(62,i*3,3f,6f),p(mid,z/2,8f,6f),p(end+42,z-4,13f,7f),
                            p(end+13,z,14f,7f),p(end-2,z-2,8f,7f),p(end-6,z-3,1f))
                        sweep(if(i%2==0)shell else rim,path)
                        curl(p(68,i*2,2f,13f),p(mid,z/2,1.7f,13f),p(end+17,z,2f,12f),p(end-3,z-2,1.2f,11f))
                        if(chased)pearl(end+20f,z*s,4.5f,13f)
                    }
                    curl(p(60,9,6f),p(5,32,4f),p(-58,55,4f),p(-130,77,4f),p(-213,96,3f),p(-248,92,2f))
                    if(finish)pearl(-145f,80f*s,5f)
                }
                14->{
                    // Moon disc hangs in two gilded orbits, punctuated with small pearls.
                    val ring=List(21){i->
                        val a=PI*i/20
                        Knot(-246f+77f*cos(a).toFloat(),s*77f*sin(a).toFloat(),4.8f,2.7f,7f)
                    }
                    sweep(rim,ring,8)
                    val bezel=ring.map{it.copy(x=-246f+(it.x+246f)*.78f,z=it.z*.78f,y=10f,breadth=3f)}
                    sweep(rim,bezel)
                    for(i in listOf(2,6,10,14,18)){
                        val q=ring[i]
                        val r=bezel[i]
                        sweep(shell,listOf(q.copy(breadth=3.5f),r.copy(breadth=8f)))
                        pearl(q.x,q.z,if(i==10)8f else 5f)
                    }
                    curl(p(-307,46,4f),p(-279,83,4f),p(-251,96,4f),p(-223,90,3f),p(-191,56,2f))
                    curl(p(-192,24,6f),p(-158,48,4f),p(-127,49,3f),p(-106,31),p(-79,15,5f))
                    if(chased)pearl(-145f,s*48,7f,12f)
                }
                15->{
                    // A swimming body, long gossamer fins and two forked tail ribbons.
                    sweep(shell,listOf(p(-222,26,14f),p(-178,54,16f),p(-122,65,21f),p(-75,75,10f),p(-32,93,1f)))
                    curl(p(-242,28,4f),p(-194,62,4f),p(-125,86),p(-76,85),p(-32,93,2f))
                    curl(p(-219,34,4f,12f),p(-163,48,4f,12f),p(-102,52,4f),p(-81,64),p(-58,85,1f))
                    for(i in 0..2){
                        val x=-183+33*i
                        sweep(rim,listOf(p(x,38,2f,12f),p(x+17,64+i,2f,12f),p(x+43,79,2f,12f)),5)
                    }
                    sweep(shell,listOf(p(5,8,10f),p(25,26,14f),p(38,55,17f),p(59,75,14f),p(78,88,1f)))
                    curl(p(4,14,6f),p(22,45,4f),p(34,71,4f),p(60,84,3f),p(79,89,2f))
                    curl(p(32,13,5f,12f),p(55,43,4f),p(55,62,4f,13f),p(76,87,2f,12f))
                    pearl(-269f,18f*s,8f,11f)
                    if(chased){
                        pearl(-105f,s*71,6f,13f)
                        for(i in 0..1){
                            val z=11+9*i
                            sweep(INK,listOf(p(-203,z,.85f,14f,.8f),p(-143,z,.85f,14f,.8f),p(-35,10+4*i,.85f,14f,.8f)),5)
                        }
                    }
                }
            }
        }
        if(chased){
            val x=listOf(-229f,-253f,-246f,-214f)[shape-12]
            val r=if(shape==14)42f else 16f
            jewel(x,0f,9.6f,r+4,r+4,5f,16,TRIM)
            jewel(x,0f,13f,r,r,4f,12,if(shape==14)FESTIVAL_ENAMEL else GEM)
            if(finish)pearl(x,0f,r*.45f,17f)
        }
    }

    /** Petals, veined leaves and open snow crystals occupy the shoulders, away from the five seats. */
    fun seasons(geometry:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(geometry){
        val enamel=stage>=BladeStage.PATTERNED
        val full=stage==BladeStage.FINISHED
        val metal=if(enamel)TRIM else POLISHED_EDGE
        val silk=if(enamel)FESTIVAL_ENAMEL else FULLER_STEEL
        val cut=if(enamel)motif else 0
        fun bead(x:Float,z:Float,r:Float,y:Float=11f){
            jewel(x,z,y-4f,r+2.1f,r+2.1f,5f,7,metal)
            if(enamel)jewel(x,z,y,r,r,4.6f,5+cut,GEM)
        }
        fun petal(path:List<Knot>,rib:Boolean=true){
            sweep(silk,path,8)
            if(stage>=BladeStage.EDGED && rib)sweep(metal,path.map{
                it.copy(breadth=minOf(1.65f,it.breadth*.8f),height=.93f,y=it.y+it.height)
            },5)
        }
        fun line(path:List<Knot>){
            sweep(metal,path,7)
            if(enamel)sweep(INK,path.map{it.copy(breadth=1.1f,height=.69f,y=it.y+it.height)},5)
        }
        fun bloom(x:Float,z:Float,r:Float){
            for(k in 0..4){
                val a=2*PI*k/5+cut*.21
                val dx=cos(a).toFloat()
                val dz=sin(a).toFloat()
                val petals=listOf(.12f,.55f,.83f,1f).mapIndexed{i,t->
                    Knot(x+dx*t*r,z+dz*t*r,r*listOf(.12f,.33f,.29f,.085f)[i],2.7f,13f+t*1.7f)
                }
                petal(petals,false)
            }
            bead(x,z,r*.24f,15f)
        }
        for(s in listOf(-1f,1f)){
            fun q(x:Int,z:Int,w:Float=3f,y:Float=8f,h:Float=2.6f)=Knot(x.toFloat(),s*z,w,h,y)
            when(shape){
                16->{
                    // Swept swallow wings on a curling flowering bough.
                    line(listOf(q(-21,17,4f),q(-66,33,3.8f),q(-120,54),q(-174,61),
                        q(-223,51),q(-252,35),q(-286,29,1.8f)))
                    petal(listOf(q(-197,15,7f),q(-224,30,11f),q(-245,59,14f),
                        q(-275,75,10f),q(-309,76+cut*2,1f)))
                    petal(listOf(q(-193,16,4f),q(-213,47,8f),q(-233,68,9f),q(-261,84,1.2f)))
                    petal(listOf(q(-129,55,3f),q(-145,76,10f),q(-166,88,6f),q(-186,90,1f)))
                    petal(listOf(q(-42,27,3f),q(-72,56,9f),q(-92,68,8f),q(-118,75,1.1f)))
                    if(enamel)bloom(-112f,s*52,16f)
                    if(full){bloom(-177f,s*61,12f);bead(-275f,s*75,4f)}
                }
                17->{
                    // Open lotus canopy with water drops and folded leaf ribs.
                    for(j in 0..2){
                        val end=-298+j*30
                        val z=43+23*j
                        val y=11f-j*1.5f
                        petal(listOf(q(-175,14,4f,y),q(-199,27+j*5,11f,y),q((end-214)/2,z-29,16f,y),
                            q(end+6,z-12,12f,y+1.5f),q(end,z,1.2f,y+3f)))
                        if(full)bead(end+6f,s*(z-12),3.5f,y+3.6f)
                    }
                    line(listOf(q(-154,10,6f),q(-176,30,6f),q(-195,62,4f),
                        q(-218,90,4f),q(-241,92,2f)))
                    line(listOf(q(-198,66),q(-173,68,2f),q(-150,68,1.5f)))
                    bead(-146f,s*68,6f+cut*.6f)
                    petal(listOf(q(-83,15,4f),q(-102,34,11f),q(-122,49,12f),q(-144,49,1f)))
                    if(full)bead(-99f,s*35,4f)
                }
                18->{
                    // Three pointed lobes on each side. A second outline catches the rolled edge.
                    val leaves=listOf(
                        listOf(q(-107,32,8f),q(-182,50,19f),q(-214,59,15f),q(-222,69,11f),
                            q(-247,63,12f),q(-272,72+cut*2,1f)),
                        listOf(q(-88,24,6f),q(-134,57,19f),q(-163,74,18f),q(-181,76,9f),q(-202,98,1f)),
                        listOf(q(-56,23,4f),q(-86,46,12f),q(-98,74,13f),q(-121,82,1.3f)))
                    for((j,path) in leaves.withIndex()){
                        petal(path)
                        if(enamel){
                            val v=path[2]
                            line(listOf(v.copy(y=12f,breadth=2f),q(v.x.toInt()-11,(v.z*s).toInt()+12,1f,11f)))
                            if(full)bead(v.x,v.z,4.2f+j,12f)
                        }
                    }
                    line(listOf(q(42,14,3f),q(9,28,3.1f),q(-51,26,2.2f),q(-105,39,1.6f)))
                    if(full)bead(7f,s*29,6f)
                }
                19->{
                    // Open hexagonal ring with forked ice crystals.
                    for(d in listOf(-1f,1f)){
                        fun ice(t:Float,dx:Float,w:Float)=Knot(-238f+d*(.5f*t+.866f*dx),
                            s*(.866f*t-.5f*dx),w,3.1f,9f)
                        petal(listOf(ice(24f,0f,9f),ice(55f,0f,12f),ice(76f,0f,9f),ice(102f,0f,1f)))
                        for(u in listOf(-1f,1f)){
                            line(listOf(ice(56f,0f,4f),ice(62f,12f*u,4.5f),
                                ice(71f,24f*u,2.9f),ice(80f,26f*u,1f)))
                        }
                        if(full){val p=ice(74f,0f,2f);bead(p.x,p.z,5f,12f)}
                    }
                    line(listOf(q(-311,0,4f),q(-274,63,3.5f),q(-202,63,3.5f),q(-165,0,4f)))
                    if(enamel)bead(-238f,s*63,6f+cut)
                    petal(listOf(q(-125,12,5f),q(-106,36,7f),q(-90,43,2f)))
                    line(listOf(q(-124,11),q(-131,39,4f),q(-109,58,1.2f)))
                }
            }
        }
        val cx=listOf(-243f,-252f,-229f,-238f)[shape-16]
        if(enamel){
            if(shape==16)bloom(cx,0f,21f)
            else {
                jewel(cx,0f,9f,24f,23f,5f,shape-11,metal)
                jewel(cx,0f,13f,17f,16f,6f,6+cut,GEM)
            }
        }
    }

    /** Relief is kept on the crown and two outer margins so the inlay and target strip stay legible. */
    fun celestial(geometry:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(geometry){
        val enamel=stage>=BladeStage.PATTERNED
        val full=stage==BladeStage.FINISHED
        val trim=if(enamel)TRIM else POLISHED_EDGE
        val shell=if(enamel)FESTIVAL_ENAMEL else FULLER_STEEL
        val cut=if(enamel)motif else 0
        fun stone(x:Float,z:Float,r:Float,y:Float=11f){
            jewel(x,z,y-4f,r+2f,r+2f,5f,8,trim)
            if(enamel)jewel(x,z,y,r,r,4.5f,5+cut,GEM)
        }
        fun roll(path:List<Knot>,metal:Int=trim,shine:Boolean=false){
            sweep(metal,path,7)
            if(shine && enamel)sweep(INK,path.map{it.copy(breadth=1.05f,height=.7f,y=it.y+it.height)},5)
        }
        fun arc(x:Float,z:Float,r:Float,y:Float,w:Float,steps:Int=28,span:Double=2*PI,angle:Double=0.0){
            roll(List(steps+1){i->
                val a=angle+i*span/steps
                Knot(x+r*cos(a).toFloat(),z+r*sin(a).toFloat(),w,w*.7f,y)
            },trim,w>2.8f)
        }
        val cx=listOf(-237f,-247f,-237f,-225f)[shape-20]
        when(shape){
            20->{
                arc(cx,0f,63f,7f,5.3f,36)
                arc(cx,0f,48f,10f,2.4f,32)
                repeat(12){k->
                    val a=k*PI/6
                    fun pt(r:Float,w:Float)=Knot(cx+r*cos(a).toFloat(),r*sin(a).toFloat(),w,2.8f,10f)
                    roll(listOf(pt(45f,2.2f),pt(55f,if(k%3==0)5f else 2f),pt(66f,2.4f)))
                    if(k%3==0)stone(pt(68f,1f).x,pt(68f,1f).z,7f,12f)
                }
                if(stage>=BladeStage.FULLER){
                    for((i,a) in listOf(-.89+cut*.40,2.58+cut*.23).withIndex()){
                        fun hand(r:Float,w:Float)=Knot(cx+r*cos(a).toFloat(),r*sin(a).toFloat(),w,1.7f,13f)
                        roll(listOf(hand(0f,2.8f),hand(26f,4.5f),hand(if(i==0)44f else 34f,.8f)),trim,true)
                    }
                }
                if(full)stone(cx,0f,11f,16f)
            }
            21->{
                for(side in listOf(-1f,1f)){
                    fun k(x:Float,z:Float,w:Float)=Knot(x,z*side,w,3f,9f)
                    val row=listOf(k(-293f,8f,3f),k(-267f,39f,3f),k(-243f,50f,3f),k(-225f,33f,3f),
                        k(-206f,57f,3f),k(-179f,38f,2.5f),k(-156f,22f,2f),k(-131f,14f,1f))
                    roll(row,trim,true)
                    for(i in 1..6)stone(row[i].x,row[i].z,if(i%3==1)6.9f else 4.2f)
                    for(i in 0..2){
                        val at=row[2*i+1]
                        roll(listOf(at.copy(breadth=6.2f),k(at.x+10f,side*at.z-14f,7f),
                            k(at.x+25f,16f,1.4f)),shell)
                    }
                }
                if(stage>=BladeStage.FULLER)arc(cx,0f,25f,12f,2f,18)
                if(full)for(i in 0..3){
                    val theta=PI*i/2+cut*.18
                    roll(listOf(Knot(cx,0f,5f,2f,14f),Knot(cx+14*cos(theta).toFloat(),14*sin(theta).toFloat(),6f,2f,14f),
                        Knot(cx+36*cos(theta).toFloat(),36*sin(theta).toFloat(),1f,2f,14f)),trim,true)
                }
                if(full)stone(cx,0f,11f,16f)
            }
            22->{
                for(s in listOf(-1f,1f)){
                    for(i in 0..5){
                        val reach=91f-i*5f
                        fun k(x:Float,z:Float,w:Float,y:Float)=Knot(x,z*s,w,3.5f,y)
                        val x=-206f+i*16f
                        val wing=listOf(k(x,14f,6f,6f),k(x-11f,30f,10f,7f+i*.5f),
                            k(x-19f,reach*.57f,9f,8f+i*.6f),k(x-42f,reach*.84f,7f,9f),
                            k(x-71f,reach,.9f,8f))
                        roll(wing,shell)
                        if(stage>=BladeStage.EDGED)roll(wing.map{it.copy(breadth=1.55f,height=1f,y=it.y+it.height)},trim)
                    }
                    roll(listOf(Knot(cx-35f,s*17f,4f,3f,11f),Knot(cx+4f,s*57f,6f,3f,12f),
                        Knot(cx+39f,s*47f,4f,3f,13f),Knot(cx+52f,s*18f,2f,3f,12f)),trim,true)
                    if(enamel)stone(cx+4f,57f*s,8f,15f)
                }
                arc(cx,0f,32f,12f,4f)
                if(full){
                    repeat(8+cut){i->
                        val a=2*PI*i/(8+cut)
                        stone(cx+33*cos(a).toFloat(),33*sin(a).toFloat(),3.2f,15f)
                    }
                    stone(cx,0f,21f,14f)
                }
            }
            23->{
                for(s in listOf(-1f,1f)){
                    fun k(x:Float,z:Float,w:Float,h:Float=9f)=Knot(x,s*z,w,4.2f,h)
                    val moon=listOf(k(cx+30f,0f,14f),k(cx+23f,35f,14f),k(cx+6f,61f,11f),
                        k(cx-15f,71f,9f),k(cx-44f,72f,6f),k(cx-69f,57f,1f))
                    roll(moon,shell)
                    for(z in listOf(-1,1)){
                        roll(moon.mapIndexed{i,n->
                            val delta=z*n.breadth
                            n.copy(x=n.x+delta*(5-i)/5,
                                z=n.z+s*delta*i/5,breadth=2.3f,height=2f,y=12f)
                        },trim,z>0)
                    }
                    if(full)stone(cx-13f,s*70f,6f,14f)
                    val trail=listOf(k(cx+5f,54f,3f),k(-177f,54f,3f),k(-151f,38f,2f),k(-128f,16f,1f))
                    roll(trail,trim,true)
                    stone(-177f,s*54f,5f)
                }
                arc(cx-16f,0f,23f,12f,3.6f,22)
                if(full)stone(cx-16f,0f,14f,14f)
            }
        }
    }

    /** The crests unfold with the same stage as the body. Keep the five centre sockets clear. */
    fun regalia(g:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(g){
        val colored=stage>=BladeStage.PATTERNED
        val high=stage>=BladeStage.FULLER
        val done=stage==BladeStage.FINISHED
        val trim=if(colored)TRIM else POLISHED_EDGE
        val enamel=if(colored)FESTIVAL_ENAMEL else FULLER_STEEL
        val cut=if(colored)motif else 0
        fun vein(p:List<Knot>,metal:Int=trim,raised:Boolean=false){
            sweep(metal,p,7)
            if(raised && high)sweep(if(colored)INK else POLISHED_EDGE,p.map{
                it.copy(breadth=minOf(1.35f,it.breadth*.36f),height=.92f,y=it.y+it.height)
            },5)
        }
        fun ring(x:Float,z:Float,rx:Float,rz:Float,w:Float,y:Float,metal:Int=trim,n:Int=24){
            vein(List(n+1){i->
                val a=2*PI*i/n
                Knot(x+rx*cos(a).toFloat(),z+rz*sin(a).toFloat(),w,w*.72f,y)
            },metal,metal==enamel)
        }
        fun gem(x:Float,z:Float,r:Float,y:Float=14f,sides:Int=6+cut){
            jewel(x,z,y-4,r+2,r+2,5f,sides,trim)
            if(colored)jewel(x,z,y,r,r*.94f,5f,sides,GEM)
        }
        val cx=listOf(-235f,-223f,-224f,-226f)[shape-24]
        for(s in listOf(-1f,1f)){
            fun k(x:Float,z:Float,w:Float,y:Float=10f)=Knot(x,s*z,w,3.1f,y)
            when(shape){
                24->{
                    // Long trailing pinions, each feather carried on a gold spine.
                    for(i in 0..4){
                        val x=-255f+24*i
                        val height=85f-5*i
                        val path=listOf(k(x,9f,5f,8f),k(x-8f,29f,9f,8f),k(x-7f,height*.61f,10f,9f),
                            k(x-16f,height*.84f,7f),k(x-43f,height,.9f,12f))
                        vein(path,enamel,true)
                        if(high)vein(path.mapIndexed{j,t->t.copy(x=t.x+t.breadth*.80f,
                            y=t.y+1.5f,breadth=if(j==4).65f else 2.2f,height=1.6f)})
                        if(done && (i+cut)%2==0)gem(x-8f,s*height*.61f,4.5f,14f,5)
                    }
                    vein(listOf(k(-291f,9f,2f,12f),k(-263f,28f,6f,14f),k(-229f,35f,7f,15f),
                        k(-183f,29f,5f,15f),k(-139f,13f,3f,12f),k(-108f,9f,1f)),trim,true)
                    if(high)gem(-229f,35f*s,8f,18f)
                }
                25->{
                    // Paired fins and a tiled carapace. The rim of every tile catches the light separately.
                    for(sign in listOf(-1f,1f)){
                        val x=cx+42f*sign
                        val path=listOf(k(x,31f,7f,6f),k(x+10f*sign,51f,13f,6f),
                            k(x+24f*sign,69f,10f,7f),k(x+40f*sign,76f,2f,9f))
                        vein(path,enamel,true)
                    }
                    vein(listOf(k(cx-72f,1f,4f),k(cx-59f,37f,5f),k(cx-29f,59f,5f),
                        k(cx,64f,6f),k(cx+31f,59f,6f),k(cx+62f,33f,5f),k(cx+76f,0f,4f)),trim,true)
                    if(high)for(i in -1..1){
                        val x=cx+30f*i
                        val z=(if(i==0)37f else 22f)*s
                        jewel(x,z,9f,19f,17f,6f,6,trim)
                        if(colored)jewel(x,z,14f,15.5f,14f,4f,6,if(i==cut-1)GEM else enamel)
                    }
                    if(done)gem(cx,64f*s,7f,14f,6)
                }
                26->{
                    val stem=listOf(k(-198f,17f,6f),k(-219f,44f,8f),k(-240f,56f,6f),
                        k(-269f,61f,6f),k(-290f,55f,5f),k(-313f,31f,1.1f))
                    vein(stem,trim,true)
                    vein(listOf(k(-240f,56f,5f),k(-249f,73f,6f),k(-279f,88f,1.3f)),trim,true)
                    vein(listOf(k(-222f,44f,5f),k(-211f,68f,6f),k(-219f,84f,1.3f)),trim,true)
                    if(high){
                        for(i in 0..2){
                            val x=-184f-i*28f
                            val z=42f+i*10f
                            vein(listOf(k(x-31f,z-5f,3f,11f),k(x-15f,z,9f,11f),k(x,z+14f,1.2f,11f)),enamel,true)
                        }
                        gem(-267f,61f*s,7f)
                    }
                    ring(-205f,25f*s,18f,18f,4f,13f,trim,16)
                    if(done)gem(-205f,25f*s,9f,14f,5+cut)
                }
                27->{
                    ring(cx,42f*s,58f,41f,7f,8f,enamel,32)
                    ring(cx,42f*s,64f,47f,2.7f,11f,trim,32)
                    if(high)ring(cx,42f*s,51f,34f,2.7f,11f,trim,32)
                    val ear=listOf(k(cx-17f,7f,6f,12f),k(cx-41f,29f,11f,13f),
                        k(cx-46f,51f,1.2f,13f))
                    vein(ear,trim,true)
                    if(high)vein(listOf(k(cx-32f,10f,4f,13f),k(cx-22f,18f,6f,15f),
                        k(cx-4f,8f,1.5f,14f)),enamel,true)
                    if(colored)gem(cx-19f,15f*s,5f,18f,5)
                    if(done)for(i in 0..(2+cut)){
                        val a=PI*(i+1)/(4+cut)
                        gem(cx+58*cos(a).toFloat(),s*(42+41*sin(a).toFloat()),if(i==cut)7f else 4f,14f,5)
                    }
                }
            }
        }
        if(high){
            when(shape){
                24->ring(cx,0f,31f,18f,3.5f,14f)
                25->jewel(cx,0f,11f,21f,18f,6f,6,trim)
                26->for(i in 0..(5+cut)){
                    val a=PI*2*i/(6+cut)
                    fun petal(r:Float,b:Float)=Knot(cx+r*cos(a).toFloat(),r*sin(a).toFloat(),b,2.5f,16f)
                    vein(listOf(petal(5f,2f),petal(22f,9f),petal(37f,1f)),enamel,true)
                }
                27->ring(cx+8f,0f,16f,16f,3.8f,15f)
            }
        }
        if(done)gem(cx+(if(shape==27)8f else 0f),0f,if(shape==27)10f else 15f,19f)
    }

    /** Motifs from the eight buyers. Relief and fine lines arrive on successive reveals. */
    fun caravan(g:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(g){
        val colored=stage>=BladeStage.PATTERNED
        val high=stage>=BladeStage.FULLER
        val done=stage==BladeStage.FINISHED
        val trim=if(colored)TRIM else POLISHED_EDGE
        val enamel=if(colored)FESTIVAL_ENAMEL else FULLER_STEEL
        val ink=if(colored)INK else POLISHED_EDGE
        val cut=if(colored)motif else 0
        fun line(role:Int,vararg knots:Knot){
            val path=knots.toList()
            sweep(role,path,7)
            if(high && role==enamel)sweep(ink,path.map{
                it.copy(y=it.y+it.height,breadth=minOf(it.breadth*.42f,1.6f),height=1f)
            },5)
        }
        fun rim(x:Float,z:Float,r:Float,b:Float,y:Float,role:Int=trim){
            sweep(role,List(25){i->
                val a=PI*i/12
                Knot(x+r*cos(a).toFloat(),z+r*sin(a).toFloat(),b,b*.8f,y)
            },7)
        }
        fun gem(x:Float,z:Float,y:Float,r:Float,sides:Int=5+cut){
            jewel(x,z,y-4f,r+3f,r+3f,5f,sides,trim)
            if(colored)jewel(x,z,y,r,r,5f,sides,GEM)
        }
        for(s in listOf(-1f,1f)){
            fun k(x:Int,z:Int,r:Number,y:Int=10)=Knot(x.toFloat(),s*z,r.toFloat(),3.4f,y.toFloat())
            when(shape){
                28->{ // Tea fox mask, tapering ears and flame tails.
                    line(enamel,k(-243,28,10),k(-262,41,17),k(-287,48,12),k(-309,46,1))
                    line(trim,k(-210,8,3,14),k(-226,22,5,15),k(-236,44,5,14),k(-253,51,3,13),k(-286,52,1))
                    for(n in 0..1){
                        val x=-191+46*n
                        val z=89-18*n
                        line(enamel,k(x+52,7,5,8),k(x+17,24,12,7),k(x+3,47,17,8),
                            k(x-12,z-18,13),k(x-42,z-14,8),k(x-74,z,1,12))
                        if(done)gem(x-13f,s*(z-18),14f,4f)
                    }
                    if(high)line(trim,k(-247,34,1,17),k(-237,23,6,18),k(-235,13,1,18))
                }
                29->{ // Moonlit book leaves and circular spectacles.
                    for(i in 0..2){
                        val z=57+i*14
                        val x=-185+i*18
                        line(if(i==1)trim else enamel,k(-254,34,8,7),k(-233,z-14,11),k(-206,z,9),k(x+15,z+6,1))
                        line(trim,k(x+26,14,5,7),k(x+6,32,7),k(x+1,z-5,3),k(x+15,z+6,1))
                    }
                    rim(-250f,26f*s,23f,4.8f,14f)
                    line(trim,k(-254,4,3,17),k(-273,22,7,16),k(-276,38,6,15),k(-297,67,1))
                    if(high)gem(-250f,26f*s,18f,13f,10)
                    if(done)jewel(-247f,26f*s,22f,7f,5f,3f,6,FULLER_STEEL)
                }
                30->{ // Bamboo joints and drooping sprays of two-colour leaves.
                    for(i in 0..1){
                        val x=if((s>0)==(i==0))-156 else -225
                        val z=if(i==0)74 else 55
                        line(trim,k(x,11,5),k(x-11,35,5),k(x-41,z-9,3),k(x-86,z,1))
                        line(enamel,k(x-10,34,3),k(x-6,54,10),k(x+12,z,11),k(x+48,z+10,1))
                        line(enamel,k(x-38,z-11,4),k(x-52,z+2,10),k(x-76,z+6,7),k(x-95,z+18,1))
                        if(done)gem(x-12f,35f*s,15f,5f)
                    }
                    for(x in listOf(-282,-218,-132,-32,67)){
                        line(trim,k(x-4,0,2,13),k(x,13,3,12),k(x,27,4,8))
                    }
                }
                31->{ // Egret with a crest and six streamers.
                    for(n in 0..2){
                        val x=-257+n*34
                        val z=95-n*16
                        line(enamel,k(-210+n*14,17,7,7),k(x+6,39,12,9),k(x,60-n*11,14),
                            k(x+24,z-14,10),k(x+64,z-10,6),k(x+106,z,1))
                        if(high)line(trim,k(-209+n*14,21,3,12),k(x+14,38,4,13),k(x+8,59-n*11,3,13),k(x+35,z-15,1,13))
                    }
                    line(trim,k(-307,8,2),k(-292,13,6),k(-271,17,4),k(-255,9,2,12))
                    if(done)gem(-256f,56f*s,15f,6f)
                }
                32->{ // Twin waves cradling a single pearl.
                    line(enamel,k(-133,12,6,8),k(-173,23,15),k(-190,50,14),k(-224,67,11),
                        k(-265,66,9),k(-287,47,7),k(-281,26,5),k(-268,21,1))
                    line(trim,k(-159,23,4,13),k(-175,52,6,13),k(-222,80,5,13),k(-268,76,2,13))
                    for(n in 0..2){
                        val x=-164-25*n
                        val z=37+16*n
                        line(enamel,k(x,z,5),k(x+16,z+6,10),k(x+35,z+2,9),k(x+53,z+15,1))
                        if(high)gem(x+4f,z*s,15f,4.5f)
                    }
                    if(done)rim(-284f,44f*s,10f,2.5f,14f)
                }
                33->{ // Branches, buds and a fan of maple leaves.
                    line(trim,k(-185,7,5),k(-202,34,9),k(-238,55,7),k(-263,54,6),k(-296,39,4),k(-320,38,1))
                    for(n in 0..2){
                        val x=-211-30*n
                        val z=47+if(n==0)0 else 7
                        line(trim,k(x,z-9,5),k(x+6,z+13,5),k(x-3,z+30,3),k(x-15,z+38,1))
                        line(enamel,k(x+4,z+16,4,12),k(x+16,z+23,7,12),k(x+22,z+40,1,14))
                        if(done)gem(x+4f,(z+13)*s,13f,4.2f)
                    }
                    line(enamel,k(-240,7,7),k(-258,19,12),k(-287,24,1))
                    line(enamel,k(-190,15,6),k(-171,44,15),k(-149,54,8),k(-142,73,1))
                }
                34->{ // Cat, whiskers, suspended bell.
                    line(enamel,k(-254,30,8),k(-275,38,17),k(-293,48,9),k(-307,59,1))
                    line(trim,k(-276,13,3,14),k(-291,29,4,13),k(-307,59,1,12))
                    for(i in 0..2)line(trim,k(-226+i*5,28,3,15),k(-236+i*14,51,3,13),k(-258+i*29,79,1))
                    if(high)line(ink,k(-249,31,2,17),k(-242,23,4,17),k(-246,13,2,17))
                    line(enamel,k(-193,12,5),k(-175,33,12),k(-190,59,10),k(-171,72,9),
                        k(-156,60,7),k(-163,48,1))
                    if(done)gem(-175f,33f*s,15f,6f)
                }
                35->{ // A scalloped sunburst and crown.
                    line(trim,k(-221,8,5,13),k(-229,30,6,14),k(-255,39,7,14),k(-285,28,5,15),k(-304,5,4,14))
                    line(enamel,k(-182,18,6,9),k(-163,49,12,10),k(-133,47,7),k(-107,63,1))
                    if(high)gem(-193f,29f*s,15f,7f)
                }
            }
        }
        when(shape){
            28->{
                if(high)gem(-219f,0f,16f,7f,4)
                if(done)gem(-269f,0f,15f,9f)
            }
            29->if(high)gem(-225f,0f,16f,9f,4)
            30->{
                rim(-250f,0f,21f,3f,13f)
                if(high)gem(-250f,0f,17f,14f,8)
            }
            31->{
                rim(-212f,0f,29f,3f,13f)
                if(high)gem(-212f,0f,17f,20f,12)
                if(done)gem(-287f,3f,15f,6f)
            }
            32->{
                rim(-248f,0f,35f,6f,10f)
                if(high)gem(-248f,0f,16f,24f,12)
                if(done)rim(-248f,0f,28f,1.5f,19f,ink)
            }
            33->if(high)gem(-219f,0f,18f,15f,5)
            34->{
                if(high)gem(-225f,0f,16f,6f,4)
                rim(-193f,0f,18f,4f,13f)
                if(done)gem(-193f,0f,17f,10f,10)
            }
            35->{
                for(i in 0 until 12){
                    val a=i*PI/6
                    fun ray(r:Float,w:Float)=Knot(-247f+r*cos(a).toFloat(),r*sin(a).toFloat(),w,4f,9f)
                    val outer=if(i%2==0)91f else 74f
                    line(enamel,ray(37f,6f),ray(53f,14f),ray(outer-9f,6f),ray(outer,.8f))
                    if(done && i%2==0)gem(-247f+63f*cos(a).toFloat(),63f*sin(a).toFloat(),15f,5f)
                }
                rim(-247f,0f,47f,4f,13f)
                if(high)gem(-247f,0f,17f,24f,8)
            }
        }
    }

    /** Thunderwork. Build the silhouette first, the engraved channels and inlays on later hits. */
    fun thunder(g:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(g){
        val chased=stage>=BladeStage.FULLER
        val colored=stage>=BladeStage.PATTERNED
        val done=stage==BladeStage.FINISHED
        val trim=if(colored)TRIM else POLISHED_EDGE
        val body=if(colored)FESTIVAL_ENAMEL else FULLER_STEEL
        val ink=if(colored)INK else POLISHED_EDGE
        val cut=if(colored)motif else 0
        fun k(x:Int,z:Int,w:Number,y:Int=7,h:Number=4)=Knot(x.toFloat(),z.toFloat(),w.toFloat(),h.toFloat(),y.toFloat())
        fun line(role:Int,vararg q:Knot)=sweep(role,q.toList(),6)
        fun pearl(x:Int,z:Int,r:Int,y:Int=12){
            jewel(x.toFloat(),z.toFloat(),y-3f,r+3f,r+3f,5f,4+cut,trim)
            if(colored)jewel(x.toFloat(),z.toFloat(),y+1f,r.toFloat(),r.toFloat(),6f,4+cut,GEM)
        }
        when(shape){
            36->{
                for(i in 0..2){
                    val x=-247+i*45
                    line(body,k(x+33,-17,5),k(x+10,-34,10),k(x-19,-36,7),k(x-39,-54,1))
                    if(chased)line(trim,k(x+24,-15,2,10),k(x+6,-35,3,11),k(x-22,-38,2,10),k(x-39,-54,1,8))
                }
                if(chased)line(trim,k(-307,-21,1,6),k(-249,-6,4,12),k(-215,-14,6,12),
                    k(-226,6,4,12),k(-150,-7,5,12),k(-159,9,4,12),k(-88,0,1,11))
                if(done)pearl(-248,-6,7)
            }
            37->{
                // Crescent with a recurved silver edge; only the central tang sits on the anvil.
                val hook=listOf(k(-264,24,12),k(-236,50,19),k(-202,66,18),k(-154,75,13),k(-112,73,8),k(-73,57,1))
                sweep(body,hook,8)
                line(trim,k(-257,36,3),k(-237,66,5),k(-203,82,5),k(-154,86,4),k(-110,79,3),k(-73,57,1))
                line(trim,k(-246,-16,6),k(-261,-37,12),k(-290,-48,7),k(-309,-46,1))
                if(chased){
                    line(ink,k(-243,24,3,12),k(-217,64,3,11),k(-167,72,2,11),k(-118,76,1,11))
                    pearl(-240,6,15)
                }
                if(done)for(i in 0..2)pearl(-208+i*25,64+i*5,4,11)
            }
            38->{
                fun ray(a:Double,r:Int,w:Number,y:Int=7)=Knot(-239f+r*cos(a).toFloat(),r*sin(a).toFloat(),w.toFloat(),4f,y.toFloat())
                for(i in 0..5){
                    val a=i*PI/3
                    line(body,ray(a,14,6),ray(a+.18,39,11),ray(a+.6,68,6))
                    line(trim,ray(a+.47,59,9),ray(a+.63,72,9),ray(a+1.07,88,1))
                    if(done)pearl((-239+62*cos(a)).toInt(),(62*sin(a)).toInt(),5)
                }
                sweep(trim,List(37){ray(it*PI/18,64,7)},7)
                if(chased){
                    sweep(ink,List(37){ray(it*PI/18,64,2,11)},5)
                    pearl(-239,0,17,14)
                }
            }
            else->{
                for(s in listOf(-1,1)){
                    line(body,k(-125,29*s,9),k(-155,47*s,16),k(-198,57*s,13),
                        k(-242,48*s,8),k(-275,48*s,14),k(-328,30*s,1))
                    line(trim,k(-134,43*s,4),k(-158,60*s,5),k(-202,68*s,3),
                        k(-245,55*s,4),k(-273,61*s,3),k(-328,30*s,1))
                    if(chased)line(ink,k(-147,39*s,3,12),k(-201,59*s,3,11),k(-269,47*s,2,11),k(-307,38*s,1))
                    if(done)pearl(-274,48*s,7,11)
                }
                if(chased)pearl(-144,0,18)
            }
        }
        if(chased)for(s in listOf(-1,1)){
            val z=if(s==1)cut*2 else 6-cut*2
            line(trim,k(-95,6*s,1,10),k(-43,(7+z)*s,3,9),k(-13,5*s,2,11),
                k(-19,(12+z)*s,3,9),k(54,7*s,2,10),k(81,14*s,1,9))
            if(done)for(i in 0..cut)pearl(13+i*17,9*s,3,11)
        }
    }

    /** The four spring silhouettes share a forged tang, never their outlying decoration.
     * The first blow reveals the profile; chasing, dyed cord and stones arrive on later blows. */
    fun meadow(g:FurnitureGeometry,shape:Int,motif:Int,stage:BladeStage)=with(g){
        val inlay=stage>=BladeStage.FULLER
        val paint=stage>=BladeStage.PATTERNED
        val finish=stage==BladeStage.FINISHED
        val band=if(paint)TRIM else POLISHED_EDGE
        val bloom=if(paint)FESTIVAL_ENAMEL else FULLER_STEEL
        val bead=if(paint)GEM else band
        val cut=if(paint)motif else 0
        fun k(x:Int,z:Int,w:Number,y:Int=7,h:Number=3)=Knot(x.toFloat(),z.toFloat(),w.toFloat(),h.toFloat(),y.toFloat())
        fun path(role:Int,vararg q:Knot)=sweep(role,q.toList(),6)
        fun round(x:Int,z:Int,w:Float,h:Float,t:Float,y:Float,role:Int,n:Int=20){
            sweep(role,List(n+1){i->
                val a=i*2*PI/n
                Knot(x+w*cos(a).toFloat(),z+h*sin(a).toFloat(),t,t,y)
            },5)
        }
        fun stone(x:Int,z:Int,r:Int,y:Int=13){
            jewel(x.toFloat(),z.toFloat(),y-2f,r+3f,r+3f,4f,8,band)
            if(paint)jewel(x.toFloat(),z.toFloat(),y+2f,r.toFloat(),r.toFloat(),5f,4+cut,GEM)
        }
        when(shape){
            40->{
                for(d in listOf(-1,1)){
                    // Bowed primary quills, stepped feather cuts and forked tail.
                    path(bloom,k(-178,d*16,8),k(-204,d*37,17),k(-238,d*57,15),
                        k(-270,d*68,9),k(-311,d*92,1))
                    path(band,k(-217,d*20,6),k(-257,d*37,9),k(-307,d*76,1))
                    path(bloom,k(-122,d*17,9),k(-85,d*32,10),k(-47,d*60,1))
                    if(inlay)path(band,k(-181,d*16,2,12),k(-208,d*36,3,12),k(-248,d*58,2,12),k(-293,d*82,1,10))
                    if(finish)for(i in 0..cut)stone(-205-i*14,d*(35+i*8),4)
                }
                if(paint)stone(-217,0,15)
            }
            41->{
                // Twin oval frames with three small free rings on either side.
                for(d in listOf(-1,1)){
                    round(-238,35*d,58f,31f,6f,6f,bloom,24)
                    path(band,k(-304,0,6),k(-275,24*d,5),k(-260,41*d,3),k(-240,43*d,1))
                    path(band,k(-169,0,8),k(-200,24*d,5),k(-221,40*d,2))
                    if(stage>=BladeStage.EDGED){
                        for(j in -1..1)round(-239+24*j,(68-3*j*j)*d,10f,18f,3.4f,10f,band,14)
                    }
                    if(finish)stone(-239,48*d,7)
                }
                if(inlay)round(-243,0,25f,24f,3.5f,13f,band)
                if(paint)stone(-243,0,13)
            }
            42->{
                for(d in listOf(-1,1)){
                    path(bloom,k(-293,d*9,6),k(-248,d*39,9),k(-190,d*56,8),k(-134,d*59,7),
                        k(-85,d*48,6),k(-18,d*20,9),k(7,0,5))
                    path(band,k(-252,d*34,4),k(-194,d*72,7),k(-158,d*75,1))
                    if(inlay)for(j in 0..2){
                        val x=-200+j*23
                        path(if(j==1)band else bead,k(x-14,d*53,2,10),k(x+2,d*24,2,13),k(x+15,0,2,14))
                    }
                    if(finish)stone(-136,d*58,6)
                }
                if(inlay)for(i in 0..3+cut)path(band,k(-54+i*6,-15,1.4,10),k(-48+i*6,15,1.4,10))
                if(paint)stone(-277,0,12)
            }
            else->{
                for(d in listOf(-1,1)){
                    path(bloom,k(-184,d*9,6),k(-200,d*43,17),k(-227,d*63,15),k(-262,d*68,1))
                    path(band,k(-191,d*15,6),k(-234,d*37,11),k(-284,d*45,1))
                    path(bloom,k(-199,d*26,8),k(-167,d*51,13),k(-138,d*58,10),k(-96,d*88,1))
                    if(inlay)path(band,k(-181,d*27,3,12),k(-165,d*47,3,11),k(-127,d*62,2,12),k(-102,d*81,1))
                }
                if(inlay)for(j in 0..4){
                    val a=j*PI*2/5
                    val x=(-200+25*cos(a)).toInt()
                    val z=(25*sin(a)).toInt()
                    jewel(x.toFloat(),z.toFloat(),13f,13f,13f,6f,6,bloom)
                    if(finish)stone(x,z,4,18)
                }
                if(paint)stone(-200,0,16,18)
            }
        }
        if(inlay)for(d in listOf(-1,1)){
            path(band,k(20,d*9,2,11),k(61,d*(9+cut),2,11),k(88,d*5,1,12))
            if(finish)for(i in 0..cut)stone(28+i*15,d*9,3,12)
        }
    }

    fun mount(geometry: FurnitureGeometry, shape: Int, motif: Int, finished: Boolean) = with(geometry) {
        grip(shape, finished)
        wings(shape, motif, finished)
        val facets = listOf(8,10,12,6,6,9,12,5,7,10,8,4,6,12,10,8,5,8,7,6,12,8,10,6,5,6,8,10,6,10,8,5,12,5,8,12,6,5,12,8,8,12,6,10)[shape]
        val capWidth = listOf(17f, 23f, 18f, 22f, 26f, 19f, 23f, 20f, 19f, 22f, 18f, 23f,
            19f,15f,24f,21f,19f,22f,24f,21f,23f,18f,21f,17f,18f,26f,20f,22f,19f,24f,18f,21f,25f,22f,20f,26f,19f,24f,26f,21f,19f,22f,17f,25f)[shape]
        sweep(TRIM, listOf(Knot(198f, 0f, 12f, 8f), Knot(205f, 0f, capWidth, 10f),
            Knot(215f, 0f, capWidth, 10.6f), Knot(223f, 0f, capWidth * .72f, 8.7f),
            Knot(230f, 0f, 7f, 5f)), facets)
        jewel(109f, 0f, 9f, 20f, 25f, 9f, facets, TRIM)
        if (finished) {
            val cut = listOf(8, 4, 6, 5)[motif]
            jewel(109f, 0f, 17f, 14f, 18f, 5f, cut, GEM)
            jewel(211f, 0f, 15f, 10f, capWidth * .66f, 6f, cut, GEM)
            for (s in listOf(-1f, 1f)) {
                jewel(109f, 20f * s, 14f, 3f, 3f, 5f, 6, INK)
            }
        }
    }
}
