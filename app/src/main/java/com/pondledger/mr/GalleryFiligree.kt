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

    fun mount(geometry: FurnitureGeometry, shape: Int, motif: Int, finished: Boolean) = with(geometry) {
        grip(shape, finished)
        wings(shape, motif, finished)
        val facets = listOf(8, 10, 12, 6)[shape]
        val capWidth = listOf(17f, 23f, 18f, 22f)[shape]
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
