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
    // Source-space cuts needed by the smith's marks. Project each ink facet on
    // the very same piecewise-linear ridge as the steel and the collision mesh.
    internal val ridgeBreaks = sections.map { it.x }
    internal val ridgeBand = fractions.first { it > 0f }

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
        const val BLANK_ID = BladeLook.FORM_COUNT
        // The first four IDs still map to the 2.1 seed vocabulary. Samples use display millimetres.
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
                row(62, 57, 10.4), row(77, 48, 10), row(91, 33, 9), row(109, 27, 8.8)),
            // Twin crescent. Narrow waist leaves room for the two openwork crescents.
            listOf(row(-316, 1, 1), row(-296, 22, 6), row(-274, 28, 8), row(-246, 26, 9),
                row(-224, 39, 10), row(-200, 45, 11), row(-174, 37, 10), row(-152, 27, 9),
                row(-129, 22, 9), row(-73, 20, 9), row(-32, 22, 9), row(-12, 29, 10),
                row(5, 22, 10), row(62, 21, 10), row(86, 29, 11), row(109, 24, 9)),
            // Tidal fork, a central diamond with a slender fluted stem.
            listOf(row(-329, 1, 1), row(-285, 19, 7), row(-264, 23, 8), row(-248, 15, 8),
                row(-226, 15, 9), row(-202, 22, 10), row(-174, 33, 11), row(-155, 28, 10),
                row(-133, 19, 9), row(-95, 17, 9), row(-54, 22, 10), row(-18, 18, 9),
                row(36, 19, 9), row(69, 25, 10), row(82, 22, 10), row(109, 21, 9)),
            // Solar scepter. The amber orbit and the side stars are separate filigree.
            listOf(row(-325, 2, 1), row(-302, 12, 5), row(-280, 18, 7), row(-265, 30, 9),
                row(-236, 48, 11), row(-209, 32, 11), row(-190, 19, 10), row(-161, 24, 10),
                row(-147, 33, 11), row(-119, 19, 10), row(-40, 17, 10), row(-20, 22, 11),
                row(0, 17, 10), row(63, 18, 10), row(79, 28, 11), row(109, 23, 9)),
            // Sky falcon. A stepped feathered leading edge and a swept asymmetric wing.
            listOf(row(-327, 1, 1, 23), row(-310, 17, 5, 20, 5), row(-280, 33, 8, 13, 11),
                row(-250, 43, 9, 8, 18), row(-223, 49, 10, 3, 27), row(-207, 36, 10, 1, 35),
                row(-164, 58, 11, -3, 47), row(-148, 38, 10, -5, 45), row(-122, 52, 11, -4, 40),
                row(-100, 35, 10, -3, 37), row(-72, 43, 11, -2, 32), row(-52, 28, 10, 0, 30),
                row(-13, 33, 10), row(38, 26, 10), row(69, 38, 11), row(90, 32, 10), row(109, 24, 9)),
            // Festival series. The central enamel panel remains visible through the openwork.
            listOf(row(-319,2,1),row(-297,14,5),row(-267,26,8),row(-240,19,9),
                row(-219,19,9),row(-192,31,11),row(-165,25,10),row(-136,20,9),
                row(-109,32,10),row(-80,35,10),row(-44,25,10),row(-9,22,9),
                row(21,30,10),row(51,36,11),row(81,26,10),row(109,20,9)),
            listOf(row(-304,5,3),row(-294,18,8),row(-284,22,9),row(-271,15,9),
                row(-237,12,10),row(-144,15,10),row(-122,29,11),row(-106,39,11),
                row(-88,36,11),row(-52,22,9),row(-11,17,10),row(29,20,10),
                row(58,29,10),row(83,26,10),row(109,21,9)),
            listOf(row(-324,3,2),row(-311,15,7),row(-296,10,8),row(-283,22,9),
                row(-270,31,10),row(-252,45,11),row(-218,51,12),row(-181,45,11),
                row(-164,32,10),row(-151,21,9),row(-139,20,10),row(-122,30,11),
                row(-95,18,10),row(-30,18,10),row(-8,26,10),row(12,18,10),
                row(71,19,10),row(88,26,11),row(109,19,9)),
            listOf(row(-326,2,2),row(-302,16,6),row(-264,34,9),row(-221,52,11),
                row(-199,49,11),row(-147,36,10),row(-98,21,10),row(-78,26,11),
                row(-53,19,9),row(-28,15,9),row(14,22,9),row(61,35,11),
                row(87,32,10),row(109,20,8)),
            // Coral bud, pleated shell, lunar mirror and a ribbon-finned fish.
            listOf(row(-296,5,5),row(-287,16,9),row(-275,20,9),row(-263,15,8),
                row(-241,27,10),row(-210,28,11),row(-187,20,10),row(-169,26,10),
                row(-149,18,9),row(-127,23,10),row(-104,15,10),row(-57,16,10),
                row(-39,22,10),row(-22,16,10),row(24,17,10),row(63,23,10),
                row(80,17,9),row(109,22,9)),
            listOf(row(-317,6,4),row(-309,20,8),row(-296,32,9),row(-287,45,9),
                row(-273,52,10),row(-254,61,11),row(-232,60,11),row(-184,52,10),
                row(-121,46,9),row(-67,37,9),row(-15,29,10),row(24,22,10),
                row(60,17,10),row(85,23,10),row(109,21,8)),
            listOf(row(-318,7,3),row(-309,28,7),row(-294,46,9),row(-270,60,11),
                row(-248,65,11),row(-225,62,11),row(-208,53,10),row(-189,37,10),
                row(-180,24,10),row(-169,15,9),row(-144,25,11),row(-123,19,10),
                row(-106,16,10),row(-66,18,10),row(-20,27,10),row(11,19,10),
                row(59,18,10),row(75,26,10),row(109,20,8)),
            listOf(row(-317,5,4),row(-301,18,7),row(-282,31,9),row(-239,44,11),
                row(-198,49,12),row(-159,46,11),row(-126,42,10),row(-76,37,11),
                row(-31,24,10),row(12,18,10),row(31,13,9),row(63,21,10),
                row(87,29,10),row(109,18,8)),
            // Spring. Two slender scrolls wrap the spine where swallows meet.
            listOf(row(-325,1,1),row(-299,12,4),row(-276,17,7),row(-258,26,9),
                row(-241,34,10),row(-223,30,10),row(-188,25,9),row(-150,20,9),
                row(-110,22,10),row(-57,26,10),row(-5,29,10),row(20,23,9),
                row(40,26,10),row(67,38,11),row(87,33,10),row(109,18,8)),
            // Summer. A closed bud unfolds into a broad lotus canopy.
            listOf(row(-324,1,2),row(-313,14,6),row(-298,18,8),row(-283,14,9),
                row(-264,32,9),row(-242,40,10),row(-216,36,10),row(-198,26,9),
                row(-174,18,9),row(-143,22,10),row(-123,17,9),row(-71,16,9),
                row(-48,20,10),row(-14,16,9),row(22,19,9),row(68,22,10),row(88,30,10),row(109,17,9)),
            // Autumn. Lobes of a broad maple leaf converge at the stem.
            listOf(row(-328,1,1),row(-303,17,6),row(-291,26,7),row(-273,21,7),
                row(-262,36,9),row(-238,45,10),row(-222,53,10),row(-204,46,11),
                row(-183,61,11),row(-169,54,10),row(-131,49,11),row(-87,41,11),
                row(-41,22,10),row(14,17,9),row(43,24,10),row(77,27,10),row(109,21,9)),
            // Winter. A sixfold snowflake around a lozenge and stepped ice shaft.
            listOf(row(-327,1,2),row(-302,17,6),row(-274,23,8),row(-257,35,9),
                row(-238,48,10),row(-215,37,10),row(-194,22,10),row(-157,17,9),
                row(-130,26,10),row(-107,17,9),row(-86,20,9),row(-55,26,10),
                row(-21,18,9),row(12,27,10),row(45,17,9),row(71,30,10),row(109,20,9)),
            // A dial, a constellation, a rising sun and the crescent moon.
            listOf(row(-326,6,4),row(-310,21,8),row(-290,16,8),row(-269,35,10),
                row(-240,45,10),row(-217,40,10),row(-192,19,10),row(-166,14,9),
                row(-140,19,11),row(-113,14,10),row(-73,17,9),row(-38,14,9),
                row(10,17,9),row(43,14,8),row(74,27,11),row(109,21,9)),
            listOf(row(-329,1,1),row(-293,12,6),row(-262,25,9),row(-246,17,9),row(-217,32,10),
                row(-202,21,9),row(-175,29,10),row(-154,19,9),row(-116,20,10),row(-66,24,11),
                row(-16,26,10),row(24,20,9),row(53,27,10),row(77,36,11),row(109,18,9)),
            listOf(row(-321,2,2),row(-305,22,7),row(-287,32,8),row(-273,27,9),
                row(-249,45,11),row(-233,49,10),row(-202,33,10),row(-175,22,9),
                row(-130,17,10),row(-91,23,10),row(-53,16,9),row(3,20,10),row(41,17,8),
                row(67,29,10),row(88,25,10),row(109,17,9)),
            listOf(row(-329,1,1,-32),row(-306,11,6,-21),row(-280,23,8,-13),
                row(-247,35,10,-4),row(-225,43,10,0),row(-205,37,10,1),row(-187,24,10,2),
                row(-156,22,9,3),row(-110,23,9,5),row(-63,27,10,7),row(-14,25,10,8),
                row(24,19,10,5),row(53,27,10,3),row(74,38,11,2),row(109,21,9)),
            // Heraldic regalia. The target strip remains continuous through the openwork.
            listOf(row(-326,1,2,13),row(-310,8,5,9),row(-292,13,9,5),row(-267,23,10,3),
                row(-241,32,11),row(-213,31,11),row(-193,20,10),row(-153,27,10),
                row(-120,25,9),row(-91,19,10),row(-55,15,10),row(-9,17,10),
                row(22,22,9),row(47,17,10),row(86,32,11),row(109,18,9)),
            listOf(row(-316,6,2),row(-308,16,8),row(-299,17,10),row(-289,14,9),
                row(-270,45,10),row(-244,62,10),row(-212,65,11),row(-182,55,10),
                row(-156,34,11),row(-135,17,10),row(-115,14,9),row(-71,22,10),
                row(-26,25,11),row(19,23,10),row(48,16,10),row(68,24,10),row(95,26,11),row(109,19,9)),
            listOf(row(-306,4,2),row(-298,17,6),row(-278,28,8),row(-264,21,9),
                row(-248,32,10),row(-230,41,10),row(-209,38,11),row(-190,32,10),
                row(-170,14,10),row(-133,17,10,4),row(-87,24,10,9),row(-33,19,10,4),
                row(14,20,10,-4),row(43,16,9,-5),row(72,33,10,-1),row(109,21,9)),
            listOf(row(-311,5,3),row(-297,18,8),row(-272,14,10),row(-255,22,10),
                row(-241,36,10),row(-212,39,11),row(-192,21,10),row(-165,16,10),
                row(-141,24,9),row(-121,18,10),row(-83,14,9),row(-46,26,11),
                row(-21,19,10),row(10,15,9),row(44,24,10),row(82,29,10),row(109,19,9)),
            // Curios of the eight night streets, in NightBuyer order.
            listOf(row(-318,2,1),row(-301,14,6),row(-279,15,10),row(-267,29,10),row(-248,45,10),
                row(-220,42,10),row(-190,20,10),row(-165,26,10),row(-134,19,10),row(-84,25,10),
                row(-49,20,10),row(8,19,10),row(32,28,10),row(75,18,10),row(109,23,10)),
            listOf(row(-303,3,1),row(-290,17,7),row(-277,38,10),row(-260,51,10),row(-220,54,10),
                row(-179,46,10),row(-157,33,10),row(-142,19,10),row(-105,18,10),row(-68,21,10),
                row(-36,32,10),row(14,20,10),row(63,26,10),row(86,23,10),row(109,21,10)),
            listOf(row(-307,5,2),row(-297,26,8),row(-283,32,10),row(-269,27,10),row(-231,25,10),
                row(-224,32,10),row(-209,32,10),row(-200,25,10),row(-146,22,10),row(-138,30,10),
                row(-124,31,10),row(-116,21,10),row(-51,19,10),row(-39,26,10),row(-25,26,10),
                row(-15,19,10),row(49,19,10),row(59,28,10),row(74,28,10),row(85,20,10),
                row(109,21,10)),
            listOf(row(-332,1,1,13),row(-304,7,5,7),row(-293,19,8,4),row(-280,21,10),row(-257,13,9,-3),
                row(-235,20,10),row(-209,35,10),row(-181,29,10),row(-142,18,10),row(-103,24,10),
                row(-80,21,10),row(-27,15,10),row(12,24,10),row(45,17,10),row(74,23,10),
                row(109,17,10)),
            listOf(row(-309,4,2),row(-298,19,6),row(-275,30,10),row(-247,26,10),row(-208,16,10),
                row(-186,28,10),row(-158,30,10),row(-141,22,10),row(-104,18,9,4),row(-73,25,10),
                row(-31,18,10,-6),row(12,28,10),row(51,16,10,3),row(73,26,10),row(109,22,10)),
            listOf(row(-320,2,1),row(-299,15,6),row(-272,26,10),row(-256,19,10),row(-224,39,10),
                row(-199,31,10),row(-168,22,10),row(-155,29,10),row(-131,17,10),row(-102,26,10),
                row(-75,20,10),row(-27,15,10),row(4,27,10),row(25,23,10),row(65,17,10),
                row(90,29,10),row(109,22,10)),
            listOf(row(-299,4,2),row(-291,21,7),row(-273,37,10),row(-250,48,10),row(-221,46,10),
                row(-203,38,10),row(-192,24,10),row(-178,24,10),row(-161,32,10),row(-139,19,10),
                row(-108,23,10),row(-79,30,10),row(-42,18,10),row(0,17,10),row(32,21,10),
                row(67,18,10),row(87,30,10),row(109,22,10)),
            listOf(row(-328,3,1),row(-313,15,6),row(-292,26,10),row(-273,48,10),row(-249,57,10),
                row(-221,53,10),row(-181,27,10),row(-161,30,10),row(-139,17,10),row(-118,19,10),
                row(-87,27,10),row(-51,20,10),row(-34,25,10),row(-18,17,10),row(25,18,10),
                row(55,29,10),row(71,23,10),row(109,24,10)),
            // Storm blades retain a continuous hammerable spine down the centre of the anvil.
            listOf(row(-329,1,1,-36),row(-314,11,5,-23,8),row(-296,23,7,-11,18),
                row(-273,32,9,-7,28),row(-249,26,10,-6,29),row(-247,42,9,-6,29),
                row(-206,26,10,-4,31),row(-204,40,9,-4,30),row(-159,23,10,-1,27),
                row(-156,32,10,-1,27),row(-98,20,9,0,24),row(-36,19,9),row(48,19,9),
                row(75,29,10),row(92,18,9),row(109,23,10)),
            listOf(row(-303,2,2,14),row(-290,18,6,10,20),row(-268,31,9,8,33),
                row(-239,34,10,3,56),row(-221,28,10,2,49),row(-201,18,10,1,29),
                row(-178,13,9),row(-144,20,10),row(-129,22,10),row(-96,17,9),
                row(-48,18,9),row(-21,25,10),row(12,18,9),row(72,18,9),row(109,24,10)),
            listOf(row(-330,1,1),row(-316,12,6),row(-296,9,8),row(-265,16,9),
                row(-243,27,10),row(-221,24,10),row(-194,11,8),row(-169,14,9),
                row(-158,23,10),row(-143,18,10),row(-46,17,10),row(-18,24,10),
                row(15,18,10),row(56,18,10),row(77,24,10),row(109,21,10)),
            listOf(row(-272,1,1),row(-245,9,6),row(-204,13,9),row(-178,18,10),
                row(-161,38,10),row(-142,49,10),row(-120,37,10),row(-108,27,10),
                row(-84,16,9),row(-36,16,9),row(-17,24,10),row(11,16,9),
                row(61,17,10),row(83,25,10),row(109,20,10)),
            // Swallow, ring staff, silk shuttle and blossom. Keep an unbroken face under all five targets.
            listOf(row(-317,1,1),row(-286,15,7),row(-250,25,10),row(-217,43,10),row(-195,31,10),
                row(-182,25,9),row(-156,23,10),row(-133,36,10),row(-103,24,10),row(-28,18,10),
                row(-14,25,10),row(12,17,10),row(67,16,10),row(94,28,10),row(109,21,10)),
            listOf(row(-329,1,1),row(-311,13,8),row(-297,11,9),row(-287,18,10),row(-261,13,10),
                row(-244,24,10),row(-219,12,10),row(-191,19,10),row(-168,14,10),row(-158,26,9),
                row(-141,26,9),row(-127,13,10),row(-41,15,10),row(-34,21,10),row(-25,14,10),
                row(32,14,10),row(52,23,10),row(66,15,10),row(109,17,10)),
            listOf(row(-325,1,1),row(-305,12,6),row(-283,25,10),row(-267,22,10),row(-233,16,10),
                row(-204,12,10),row(-177,18,10),row(-136,20,10),row(-99,15,10),row(-55,13,10),
                row(-22,25,10),row(-11,25,9),row(10,19,10),row(52,17,10),row(85,24,9),row(109,19,9)),
            listOf(row(-332,1,1),row(-309,17,6),row(-269,30,10),row(-241,25,9),row(-224,19,9),
                row(-210,29,10),row(-196,34,10),row(-184,27,10),row(-167,19,10),row(-153,15,10),
                row(-134,25,10),row(-118,14,10),row(-22,14,9),row(0,23,10),row(18,14,10),
                row(67,16,9),row(79,21,9),row(109,18,10))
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
        if(shape>=40) GalleryFiligree.meadow(this,shape,motif,stage)
        else if(shape>=36) GalleryFiligree.thunder(this,shape,motif,stage)
        else if(shape>=28) GalleryFiligree.caravan(this,shape,motif,stage)
        else if(shape>=24) GalleryFiligree.regalia(this,shape,motif,stage)
        else if(shape>=20) GalleryFiligree.celestial(this,shape,motif,stage)
        else if(shape>=16) GalleryFiligree.seasons(this,shape,motif,stage)
        else if(shape>=12) GalleryFiligree.ocean(this,shape,motif,stage)
        else if(shape>=8) GalleryFiligree.festival(this,shape,motif,stage)
        else if (shape >= 4) GalleryFiligree.constellation(this,shape,motif,stage)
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
internal const val FESTIVAL_ENAMEL = 0x5C8EE6
internal const val HIDE = 0x503736
internal const val TRIM = 0xA8844F
internal const val INK = 0xCBC1A4
internal const val GEM = 0x6FE3C4
internal const val POLISHED_EDGE = 0xBCC8D0
internal const val FULLER_STEEL = 0x384350
internal const val IRON_TANG = 0x4E4745
internal const val ENGRAVING = 0xB6D1B2
