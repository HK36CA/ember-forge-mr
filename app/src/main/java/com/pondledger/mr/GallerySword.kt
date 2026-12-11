package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Sectioned game collectibles. The rendered ridge and the swept-contact triangles share the same vertices. */
internal class GallerySword private constructor(
    private val sections: List<Row>,
    private val grooved: Boolean = true,
    private val rimY: Float = 0f
) {
    private data class Row(val x: Float, val center: Float, val left: Float, val right: Float, val ridge: Float)
    private val fractions = when {
        grooved -> listOf(-1f, -.86f, -.45f, -.38f, -.28f, -.21f, 0f, .21f, .28f, .38f, .45f, .86f, 1f)
        rimY > 0f -> listOf(-1f, -.84f, -.45f, 0f, .45f, .84f, 1f)
        else -> listOf(-1f, -.86f, 0f, .86f, 1f)
    }
    // A chamfered underside seats the whole object on the anvil instead of standing on a knife-edge.
    private val stride = fractions.size + 3

    private fun surface(row: Row, f: Float): Point {
        val w = abs(f)
        val z = row.center + f * if (f < 0f) row.left else row.right
        val slope = if (rimY > 0f) 1f - w * w * w * w else 1f - w * .80f - ((w - .86f) / .14f).coerceAtLeast(0f) * .20f
        val depth = if (grooved && w in .28f.. .38f) minOf(.00145f, row.ridge * .15f) else 0f
        return Point(row.x, rimY + (row.ridge - rimY) * slope - depth, z)
    }

    val vertices = sections.flatMap { row ->
        val under = if (rimY > 0f) .88f else .48f
        val bottom = if (row.ridge < .002f) -.00045f else -.004f
        fractions.map { surface(row, it) } + listOf(
            Point(row.x, bottom + .00025f, row.center + under * row.right),
            Point(row.x, bottom, row.center),
            Point(row.x, bottom + .00025f, row.center - under * row.left)
        )
    }
    val top = buildList {
        for (i in 0 until sections.lastIndex) for (j in 0 until fractions.lastIndex) {
            val a = i * stride + j
            addAll(listOf(a, a + 1, a + stride, a + stride, a + 1, a + stride + 1))
        }
    }
    val indices = top + buildList {
        for (i in 0 until sections.lastIndex) for (j in fractions.lastIndex until stride) {
            val a = i * stride + j
            val b = i * stride + (j + 1) % stride
            addAll(listOf(a, b, a + stride, a + stride, b, b + stride))
        }
        val last = vertices.size - stride
        val hub = stride - 2
        val rim = listOf(stride - 1) + (0..fractions.size)
        for ((a, b) in rim.zipWithNext()) addAll(listOf(hub, b, a, last + hub, last + a, last + b))
    }
    val uvs = vertices.map { (it.x + .337f) / .455f to .5f - it.z * 6.5f }
    val heatUvs by lazy {
        val start = sections.first().x
        val span = sections.last().x - start
        vertices.mapIndexed { index, p ->
            (p.x - start) / span to (1f + fractions.getOrElse(index % stride) { 0f }) * .5f
        }
    }

    /** Piecewise barycentric interpolation on the exact diagonal used by [top]. */
    fun topPoint(x: Float, fraction: Float = 0f): Point {
        val right = sections.indexOfFirst { it.x >= x }.let { if (it < 0) sections.lastIndex else it.coerceAtLeast(1) }
        val next = fractions.indexOfFirst { it >= fraction }.let { if (it < 0) fractions.lastIndex else it.coerceAtLeast(1) }
        val row = sections[right - 1]
        val u = ((x - row.x) / (sections[right].x - row.x)).coerceIn(0f, 1f)
        val v = ((fraction - fractions[next - 1]) / (fractions[next] - fractions[next - 1])).coerceIn(0f, 1f)
        val i = (right - 1) * stride + next - 1
        val b = vertices[i + 1]
        val c = vertices[i + stride]
        return if (u + v <= 1f) vertices[i] * (1f - u - v) + c * u + b * v
        else vertices[i + stride + 1] * (u + v - 1f) + b * (1f - u) + c * (1f - v)
    }

    companion object {
        const val BLANK_ID = 4
        // The four silhouettes use one stable seed vocabulary. Profile samples are in display millimetres.
        private fun row(x: Number, width: Number, ridge: Number, center: Number = 0, right: Number = width) =
            Row(x.toFloat() * .001f, center.toFloat() * .001f, width.toFloat() * .001f,
                right.toFloat() * .001f, ridge.toFloat() * .001f)

        private val profiles = listOf(
            // Slim cathedral lancet with a pair of concave shoulders.
            listOf(row(-327, .65, .65), row(-304, 9, 3), row(-268, 18, 5), row(-237, 23, 6.1),
                row(-191, 26, 7), row(-119, 30, 8.6), row(-52, 33, 9.4), row(4, 36, 10),
                row(42, 38, 10.8), row(66, 40, 11), row(75, 39, 10.5), row(83, 32, 9.2),
                row(96, 28, 8.8), row(109, 26, 8.7)),
            // Leaf curvature turns inward at the neck, with an accentuated second flare near the crest.
            listOf(row(-326, .7, .7), row(-308, 11, 3.7), row(-284, 23, 5), row(-244, 39, 7.6),
                row(-206, 50, 9.3), row(-166, 55, 10), row(-132, 56, 10.4), row(-92, 51, 9.9),
                row(-48, 42, 9), row(-4, 33, 8.8), row(31, 30, 8.6), row(59, 34, 9.4),
                row(80, 42, 10), row(92, 40, 9.7), row(109, 27, 8.2)),
            // An asymmetrical crescent with a pronounced, off-axis tip.
            listOf(row(-323, .6, .7, -51, .8), row(-309, 4, 2.4, -45, 13),
                row(-289, 10, 4, -37, 24), row(-259, 16, 6, -28, 38),
                row(-226, 20, 7, -21, 48), row(-191, 23, 8, -15, 53),
                row(-153, 24, 8.4, -10, 55), row(-118, 24, 9, -6, 55),
                row(-74, 23, 9.5, -2, 51), row(-36, 22, 10, 1, 47),
                row(12, 21, 10, 2, 41), row(51, 20, 10, 1, 36),
                row(79, 19, 9.6, 0, 33), row(95, 20, 9.4, 0, 32), row(109, 19, 9, 0, 29)),
            // Paired flame lobes grow from shallow curls into a broad scalloped crown.
            listOf(row(-326, .65, .7), row(-302, 17, 3), row(-273, 30, 5.4),
                row(-253, 33, 6.2), row(-235, 28, 7), row(-221, 26, 7.6), row(-200, 33, 8),
                row(-177, 43, 8.7), row(-158, 45, 9), row(-136, 39, 9), row(-111, 32, 9),
                row(-93, 31, 9), row(-73, 37, 9.4), row(-48, 46, 9.7), row(-26, 49, 10),
                row(-3, 44, 10), row(15, 39, 10), row(30, 42, 10), row(50, 55, 10.4),
                row(62, 57, 10.4), row(77, 48, 10), row(91, 33, 9), row(109, 27, 8.8))
        )
        val shapes = profiles.map { GallerySword(it) }
        private val blank = GallerySword(listOf(
            row(-216, 19, 8), row(-213, 29, 10, -1, 28), row(-206, 37, 12, -1, 38),
            row(-194, 41, 12.5, 0, 42), row(-166, 43, 13, 1, 43), row(-126, 43, 12.4, 0, 42),
            row(-81, 42.5, 13.2, 1, 43), row(-32, 43, 12.6, 0, 42), row(19, 42, 13, 0, 43),
            row(68, 42, 12.7, 1, 43), row(93, 40, 12.1, 0, 39), row(105, 33, 11, 0, 33),
            row(112, 21, 8.5)
        ), grooved = false, rimY = .0063f)
        val surfaces = shapes + blank + profiles.map { GallerySword(it, grooved = false) }
        fun surfaceId(stage: BladeStage, shape: Int) = when {
            stage == BladeStage.BLANK -> BLANK_ID
            stage < BladeStage.FULLER -> BLANK_ID + 1 + shape
            else -> shape
        }
        fun workpiece(stage: BladeStage, shape: Int) = surfaces[surfaceId(stage, shape)]
    }

    fun fittings(shape: Int, motif: Int, stage: BladeStage = BladeStage.FINISHED) = FurnitureGeometry().apply {
        if (stage == BladeStage.BLANK) return@apply
        if (stage < BladeStage.FITTED) {
            block(.15f, .002f, 0f, .083f, .006f, .013f, IRON_TANG, .0015f)
        } else {
            GalleryFiligree.mount(this, shape, motif, stage == BladeStage.FINISHED)
        }
        if (stage < BladeStage.EDGED) return@apply
        fun strip(x0: Float, f0: Float, x1: Float, f1: Float, half: Float, role: Int = ENGRAVING) {
            val surface = surfaces.getOrPut(role) { FurnitureSurface() }
            val rise = Point(0f, if (role == ENGRAVING) .00034f else .00019f, 0f)
            // Use the same diagonal as 'top' on tapered or curved rows. The opposite diagonal
            // cuts through the high corners of the underlying bevel and breaks the silver rim.
            val corners = listOf(topPoint(x0, f0 + half), topPoint(x1, f1 + half),
                topPoint(x1, f1 - half), topPoint(x0, f0 - half)).map { it + rise }
            surface.face(corners)
        }
        for (s in listOf(-1f, 1f)) for ((a, b) in sections.zipWithNext()) {
            strip(a.x, s * .93f, b.x, s * .93f, .07f, POLISHED_EDGE)
            if (stage >= BladeStage.FULLER && a.x >= -.285f && b.x <= .096f) {
                strip(a.x, s * .33f, b.x, s * .33f, .05f, FULLER_STEEL)
            }
        }
        if (stage < BladeStage.PATTERNED) return@apply

        // Reserve the middle for the game's aiming marker. All four inlays follow the two outer bevels.
        for (s in listOf(-1f, 1f)) {
            fun thread(x: Float, f: Float, end: Float, target: Float, half: Float = .035f) {
                strip(x, s * f, end, s * target, half)
            }
            for (i in 0 until 7) {
                val x = -.228f + i * .041f
                when (motif) {
                    0 -> {
                        fun wave(t: Float) = .635f + .113f * sin(2 * PI * t).toFloat()
                        for (step in 0..5) {
                            val t = step / 6f
                            val u = (step + 1) / 6f
                            thread(x + t * .041f, wave(t), x + u * .041f, wave(u), .040f)
                        }
                    }
                    1 -> {
                        val tip = x + .019f
                        thread(x + .003f, .63f, tip, .63f, .035f)
                        thread(tip, .63f, x + .035f, .63f, .035f)
                        thread(x + .014f, .63f, tip, .49f, .047f)
                        thread(tip, .49f, x + .024f, .63f, .047f)
                        thread(x + .014f, .63f, tip, .78f, .047f)
                        thread(tip, .78f, x + .024f, .63f, .047f)
                    }
                    2 -> {
                        for (start in listOf(x, x + .019f)) {
                            thread(start, .77f, start + .009f, .54f, .040f)
                            thread(start + .009f, .54f, start + .018f, .77f, .040f)
                        }
                        thread(x + .009f, .51f, x + .028f, .51f, .026f)
                    }
                    else -> {
                        thread(x, .50f, x + .039f, .50f, .026f)
                        for (k in 0..2) {
                            val t = x + .010f * k
                            thread(t, .51f, t + .012f, .75f - .026f * k, .046f)
                        }
                    }
                }
            }
        }
    }
}

// Fixed material role IDs, independent of the item's seed.
internal const val HIDE = 0x503736
internal const val TRIM = 0xA8844F
internal const val INK = 0xCBC1A4
internal const val GEM = 0x6FE3C4
internal const val POLISHED_EDGE = 0xBCC8D0
internal const val FULLER_STEEL = 0x384350
internal const val IRON_TANG = 0x4E4745
internal const val ENGRAVING = 0xB6D1B2
