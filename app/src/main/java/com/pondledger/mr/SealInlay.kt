package com.pondledger.mr

import kotlin.math.abs
import kotlin.math.sin

/** Two small material batches on the steel. No colliders, replacement sockets or per-frame geometry. */
internal object SealInlay {
    const val ENAMEL = 0x19152F
    const val SILVER = 0xB9FBFF
    const val GOLD = 0xFFD13E
    const val BED = .00032f
    const val FACE = .00064f
    private const val HALF = .014f

    private data class Pen(val x: Float, val f: Float)

    // Cut in the surface's own (longitudinal x, transverse fraction) coordinates.
    // Clipping in a tangent plane would leave the tips floating over curved blades.
    private inline fun clip(path: List<Pen>, distance: (Pen) -> Float): List<Pen> {
        if (path.size < 3) return emptyList()
        val out = ArrayList<Pen>(path.size + 1)
        var a = path.last()
        var m = distance(a)
        for (b in path) {
            val n = distance(b)
            if ((m > 0 && n < 0) || (m < 0 && n > 0)) {
                val t = m / (m - n)
                out += Pen(a.x + (b.x - a.x) * t, a.f + (b.f - a.f) * t)
            }
            if (n >= 0f) out += b
            a = b
            m = n
        }
        return out
    }

    private fun press(path: List<Pen>, form: GallerySword, target: FurnitureSurface, rise: Float) {
        val from = path.minOf { it.x }
        val to = path.maxOf { it.x }
        val band = form.ridgeBand
        val cuts = form.ridgeBreaks
        val lift = Point(0f, rise, 0f)
        for (row in 0 until cuts.lastIndex) {
            val a = cuts[row]
            val b = cuts[row + 1]
            if (from >= b || to <= a) continue
            val strip = clip(clip(path) { it.x - a }) { b - it.x }
            for (side in -1..0) {
                val half = clip(strip) { if (side == 0) it.f else -it.f }
                if (half.size < 3) continue
                // The diagonal of GallerySword.top is u+v=1, including the negative half.
                for (triangle in -1..1 step 2) {
                    val piece = clip(half) { ((it.x - a) / (b - a) + it.f / band - side - 1f) * triangle }
                    if (piece.size < 3) continue
                    val vertices = piece.map { form.topPoint(it.x, it.f) + lift }
                    val p = vertices.first()
                    for (i in 1 until vertices.lastIndex) {
                        val q = vertices[i]
                        val r = vertices[i + 1]
                        val up = (q - p).cross(r - p).y
                        if (abs(up) > 1e-10f) target.face(if (up > 0) listOf(p,q,r) else listOf(p,r,q))
                    }
                }
            }
        }
    }

    // Heavy guards and head ornaments project into the first gap on these forms.
    // A one-seat shift still leaves the last mark short of the fifth stone.
    internal fun centerX(shape: Int, index: Int): Float {
        val first = when (shape) {
            5, 6, 7, 10, 20, 25, 28, 30, 35, 36, 38, 39, 42 -> -.0845f
            else -> -.1475f
        }
        return first + .063f * index
    }

    // Maximum height of relief in each footprint across all four ornament patterns,
    // plus at least 0.5 mm clearance. Zero leaves a flush inlay on the original ridge.
    internal fun capY(shape: Int, index: Int) = when (shape) {
        13 -> .0165f // Shell fan ribs
        30 -> if (index == 1) .017f else 0f
        36, 38, 39 -> when (index) { 0 -> .016f; 1 -> .015f; else -> .0186f }
        37 -> if (index == 2) .015f else 0f
        42 -> when (index) { 0 -> 0f; 1 -> .0132f; else -> .0196f }
        else -> 0f
    }

    /** A small chamfered bezel seats the sign above raised ornaments. Its foot
     * penetrates only the metal and its footprint stays inside the original blade. */
    private fun bezel(target: FurnitureSurface, vertices: List<Point>) {
        val center = vertices.reduce(Point::plus) * (1f / vertices.size)
        val shoulder = vertices.map { it.copy(y = it.y - .0012f) }
        val foot = shoulder.map { it.copy(y = .003f) }
        val face = vertices.map { center + (it - center) * .92f }
        for (i in vertices.indices) {
            val next = (i + 1) % vertices.size
            target.face(listOf(foot[i], shoulder[i], shoulder[next], foot[next]))
            target.face(listOf(shoulder[i], face[i], face[next], shoulder[next]))
        }
        target.face(face.reversed())
    }

    /** Centers are midway between successive gem seats. The nearest gem rim ends
     * 12.05 mm from its center, leaving over 5 mm of daylight even on a full setting. */
    fun facets(form: GallerySword, code: Int, depth: Int): Map<Int, FurnitureSurface> {
        if (code !in 0..26 || depth !in 1..3) return emptyMap()
        val bed = FurnitureSurface()
        val face = FurnitureSurface()
        val shape = GallerySword.shapes.indexOf(form)
        for (index in 0 until depth) {
            val x = centerX(shape, index)
            val cap = capY(shape, index)
            val z = form.topPoint(x).z
            val band = form.ridgeBand
            val span = abs(form.topPoint(x, band).z - form.topPoint(x, -band).z)
            val height = band * minOf(.96f, .020f / span.coerceAtLeast(.001f))
            fun polygon(layer: FurnitureSurface, vararg xy: Float) {
                if (cap > 0f) {
                    val y = if (layer === bed) cap else cap + FACE - BED
                    val points = List(xy.size / 2) { i ->
                        Point(x + HALF * xy[2*i], y, z + .008f * xy[2*i+1])
                    }
                    if (layer === bed) bezel(bed, points) else {
                        val normal = (points[1] - points[0]).cross(points[2] - points[0])
                        face.face(if (normal.y > 0f) points else points.reversed())
                    }
                    return
                }
                val outline = List(xy.size / 2) { i -> Pen(x + HALF * xy[2*i], height * xy[2*i+1]) }
                press(outline, form, layer, if (layer === bed) BED else FACE)
            }
            polygon(bed, -1f,0f, -.60f,-1f, .60f,-1f, 1f,0f, .60f,1f, -.60f,1f)
            // Split glints at both ends of the dark enamel cartouche.
            polygon(face, -.91f,0f, -.72f,-.25f, -.72f,.25f)
            polygon(face, .91f,0f, .72f,.25f, .72f,-.25f)
            when (code / when (index) { 0 -> 9; 1 -> 3; else -> 1 } % 3) {
                0 -> {
                    // Three tongues of flame around an unfilled hearth.
                    polygon(face, -.62f,-.38f, -.17f,.07f, -.07f,.76f, -.44f,.43f)
                    polygon(face, .62f,-.38f, .17f,.07f, .07f,.76f, .44f,.43f)
                    polygon(face, -.21f,-.21f, .10f,-.86f, .19f,-.22f, 0f,.27f)
                }
                1 -> {
                    // Paired ribbons with a shallow crest. Shared endpoints avoid seams.
                    fun wave(t: Float) = .21f * sin((t * 2f - 1f) * 3.1415927f)
                    for (j in 0 until 8) {
                        val t = j / 8f
                        val u = (j + 1) / 8f
                        val left = -.62f + 1.24f * t
                        val right = -.62f + 1.24f * u
                        for (offset in listOf(-.3f, .3f)) {
                            val l = offset + wave(t)
                            val r = offset + wave(u)
                            polygon(face, left,l-.14f, right,r-.14f, right,r+.14f, left,l+.14f)
                        }
                    }
                }
                else -> {
                    // Offset chisel cuts form the two points of a lightning bolt.
                    polygon(face, .34f,-.85f, .02f,-.14f, -.18f,.19f, -.58f,.19f)
                    polygon(face, -.34f,.85f, -.18f,.19f, .02f,-.14f, .58f,-.14f)
                }
            }
        }
        return linkedMapOf(ENAMEL to bed, SILVER to face)
    }
}
