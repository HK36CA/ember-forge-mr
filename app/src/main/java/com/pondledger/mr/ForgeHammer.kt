package com.pondledger.mr

import android.util.Log
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Grip pivot at the origin, handle towards +Y, hitting face towards −Z, all in metres. */
internal val hammerFaceLocal = Point(0f, .225f, -.073f)
internal val hammerFaceOutline = headRing(hammerFaceLocal.z, .0205f, .0205f)

private enum class Finish(val rgb: Int, val roughness: Float, val metallic: Float, val surface: ForgeFinish? = null) {
    HICKORY(0xB6753E, .64f, .03f, ForgeFinish.HICKORY),
    LEATHER(0x64392E, .76f, .01f, ForgeFinish.LEATHER),
    STITCH(0xA7805C, .80f, .01f),
    IRON(0x526370, .48f, .52f, ForgeFinish.BLUED),
    FACE(0xCDDAE2, .30f, .70f, ForgeFinish.STEEL),
    COPPER(0xD58B56, .37f, .59f, ForgeFinish.COPPER),
    LACQUER(0xF25620, .24f, .24f)
}

/** One mesh batch per finish. Geometry retains its true local grip and face positions. */
internal class ForgeHammer(root: Entity, private val echo: Boolean = false,
    private val bindFinish: (ForgeFinish, Entity) -> Unit = { _, _ -> }, variant: Int = 0) : AutoCloseable {
    private val pattern = variant.coerceIn(0, 8) / 3
    private val headStyle = variant.coerceIn(0, 8) % 3
    private val entity = Entity().apply {
        setName(if (echo) "RemoteHammerEcho" else "SmithingHammer")
        enabled = false
        root.addChild(this)
    }
    private val meshes = mutableListOf<MeshResource>()
    private val materials = mutableMapOf<Finish, PhysicallyBasedMaterial>()
    private val parts = mutableListOf<Entity>()
    private var visible = false
    private var closed = false

    init {
        try {
            for ((finish, batch) in hammerGeometry(headStyle, pattern)) {
                // Shrink the echo about the striking face, so even its final landing pose stays exact.
                val renderPositions = if (echo) batch.positions.map { vertex ->
                    val face = hammerFaceLocal
                    Vector3(face.x + (vertex.x - face.x) * .91f, face.y + (vertex.y - face.y) * .91f,
                        face.z + (vertex.z - face.z) * .91f)
                } else batch.positions
                val model = MeshModel(positions = renderPositions,
                    triangleIndices = batch.positions.indices.toList(), normals = batch.normals, uv0 = batch.uvs)
                val mesh = MeshResource.createWithMeshModel(model = model, name = "Hammer_${finish.name}")
                attach(finish, mesh)
            }
        } catch (failure: Exception) {
            Log.w("EmberForge", "Using simple hammer mesh", failure)
            clearParts()
            try {
                val face = hammerFaceLocal
                attach(Finish.HICKORY, MeshResource.createBox(Vector3(.026f, .30f, .034f), .006f),
                    Point(0f, .073f, 0f))
                attach(Finish.IRON, MeshResource.createBox(Vector3(.047f, .046f, .135f), .007f),
                    Point(0f, face.y, face.z + .074f))
                attach(Finish.FACE, MeshResource.createBox(Vector3(.045f, .043f, .007f), .0015f),
                    Point(0f, face.y, face.z + .0035f))
            } catch (fallbackFailure: Exception) {
                close()
                throw fallbackFailure
            }
        }
    }

    fun show(pose: HammerPose?) {
        if (closed || !entity.valid) {
            check(pose == null) { "Hammer entity is unavailable" }
            return
        }
        if (pose != null) {
            val transform = checkNotNull(entity.components[TransformComponent::class.java]) { "Hammer transform is unavailable" }
            transform.position = pose.position.vector()
            val q = pose.rotation
            transform.quaternion = Quat(q.x, q.y, q.z, q.w)
        }
        val requested = pose != null
        if (requested != visible) {
            entity.enabled = requested
            visible = requested
        }
    }

    private fun attach(finish: Finish, mesh: MeshResource, position: Point? = null) {
        meshes += mesh
        mesh.toGlobal()
        val material = materials.getOrPut(finish) { makeMaterial(finish) }
        val part = Entity()
        parts += part
        part.setName("Hammer_${finish.name}")
        entity.addChild(part)
        part.components.set(ModelComponent(mesh, material))
        if (!echo) surfaceFor(finish)?.let { bindFinish(it, part) }
        if (position != null) part.components[TransformComponent::class.java]?.position = position.vector()
    }

    private fun surfaceFor(finish: Finish): ForgeFinish? = when {
        pattern == 1 && finish == Finish.IRON -> ForgeFinish.JADE
        pattern == 2 && finish == Finish.IRON -> ForgeFinish.LAPIS
        pattern == 1 && finish == Finish.COPPER -> ForgeFinish.BRASS
        pattern == 2 && finish == Finish.COPPER -> ForgeFinish.STEEL
        pattern == 2 && finish == Finish.HICKORY -> ForgeFinish.OAK
        else -> finish.surface
    }

    private fun makeMaterial(finish: Finish): PhysicallyBasedMaterial {
        val rgb = if (echo) when (finish) {
            Finish.IRON, Finish.HICKORY -> 0xD77832
            Finish.LEATHER -> 0xA65538
            Finish.FACE -> 0xFFF1AF
            Finish.STITCH, Finish.COPPER, Finish.LACQUER -> 0xFFD677
        } else when {
            finish == Finish.LACQUER -> listOf(0xFF4B17,0x00EFA1,0x366CFF)[pattern]
            pattern == 1 && finish == Finish.IRON -> 0x08B977
            pattern == 2 && finish == Finish.IRON -> 0x244ADE
            pattern == 1 && finish == Finish.COPPER -> 0xE2BE6F
            pattern == 2 && finish == Finish.COPPER -> 0xCBD8E4
            else -> finish.rgb
        }
        fun linear(shift: Int): Float {
            val s = ((rgb shr shift) and 255) / 255f
            return if (s < .04045f) s / 12.92f else ((s + .055f) / 1.055f).pow(2.4f)
        }
        val r = linear(16)
        val g = linear(8)
        val b = linear(0)
        val material = PhysicallyBasedMaterial.create()
        return try {
            material.apply {
                setBaseColor(Color4(r, g, b, 1f))
                setMetallic(if (echo) .12f else finish.metallic)
                setRoughness(finish.roughness)
                val glow = if (echo) .78f else if (finish == Finish.LACQUER) .34f else .15f
                setEmissiveColor(Color4(r * glow, g * glow, b * glow, 1f))
                toGlobal()
            }
        } catch (failure: Exception) {
            if (material.valid) material.close()
            throw failure
        }
    }

    private fun clearParts() {
        parts.forEach { runCatching { if (it.valid) it.destroy() } }
        meshes.forEach { runCatching { if (it.valid) it.close() } }
        materials.values.forEach { runCatching { if (it.valid) it.close() } }
        parts.clear()
        meshes.clear()
        materials.clear()
    }

    override fun close() {
        if (closed) return
        closed = true
        clearParts()
        if (entity.valid) entity.destroy()
    }
}

/** Flat normals preserve bevels in grazing light. All polygons are wound towards the viewer. */
private class Batch {
    val positions = mutableListOf<Vector3>()
    val normals = mutableListOf<Vector3>()
    val uvs = mutableListOf<Vector2>()

    fun triangle(a: Point, b: Point, c: Point, ta: Vector2? = null, tb: Vector2? = null, tc: Vector2? = null) {
        val u = b - a
        val v = c - a
        val normal = Point(u.y * v.z - u.z * v.y, u.z * v.x - u.x * v.z, u.x * v.y - u.y * v.x)
        val magnitude = sqrt(normal.dot(normal))
        if (magnitude < 1e-10f) return
        val unit = (normal * (1f / magnitude)).vector()
        positions.addAll(listOf(a.vector(), b.vector(), c.vector()))
        repeat(3) { normals.add(unit) }
        fun planar(p: Point): Vector2 {
            val x = kotlin.math.abs(unit.x)
            val y = kotlin.math.abs(unit.y)
            val z = kotlin.math.abs(unit.z)
            return when {
                z >= x && z >= y -> Vector2(.5f + p.x * 14f, .5f + (p.y - hammerFaceLocal.y) * 14f)
                y >= x -> Vector2(.5f + p.x * 14f, .5f + p.z * 6f)
                else -> Vector2(.5f + p.z * 5.6f, .5f + (p.y - hammerFaceLocal.y) * 14f)
            }
        }
        uvs.addAll(listOf(ta ?: planar(a), tb ?: planar(b), tc ?: planar(c)))
    }

    fun quad(a: Point, b: Point, c: Point, d: Point) {
        triangle(a, b, c)
        triangle(a, c, d)
    }

    fun quad(a: Point, b: Point, c: Point, d: Point, ta: Vector2, tb: Vector2, tc: Vector2, td: Vector2) {
        triangle(a, b, c, ta, tb, tc)
        triangle(a, c, d, ta, tc, td)
    }
}

private data class Section(val y: Float, val rx: Float, val rz: Float, val z: Float = 0f)

private fun Section.point(angle: Double) = Point(rx * cos(angle).toFloat(), y, z + rz * sin(angle).toFloat())

private fun Batch.handle(vararg levels: Section, count: Int = 16) {
    for (i in 0 until count) {
        val start = 2 * PI * i / count
        val end = 2 * PI * (i + 1) / count
        for ((bottom, top) in levels.asList().zipWithNext()) {
            // Both wood textures are authored with the grain running horizontally.
            fun u(s: Section) = (s.y - levels.first().y) / (levels.last().y - levels.first().y)
            val v0 = i.toFloat() / count
            val v1 = (i + 1f) / count
            quad(bottom.point(start), top.point(start), top.point(end), bottom.point(end),
                Vector2(u(bottom), v0), Vector2(u(top), v0), Vector2(u(top), v1), Vector2(u(bottom), v1))
        }
        val low = levels.first()
        val high = levels.last()
        fun cap(angle: Double) = Vector2(.5f + .45f * cos(angle).toFloat(), .5f + .45f * sin(angle).toFloat())
        val centre = Vector2(.5f, .5f)
        triangle(Point(0f, low.y, low.z), low.point(start), low.point(end), centre, cap(start), cap(end))
        triangle(Point(0f, high.y, high.z), high.point(end), high.point(start), centre, cap(end), cap(start))
    }
}

private fun headRing(z: Float, width: Float, height: Float): List<Point> {
    val y = hammerFaceLocal.y
    val trimX = width * .24f
    val trimY = height * .24f
    return listOf(
        Point(width, y + height - trimY, z), Point(width - trimX, y + height, z),
        Point(-width + trimX, y + height, z), Point(-width, y + height - trimY, z),
        Point(-width, y - height + trimY, z), Point(-width + trimX, y - height, z),
        Point(width - trimX, y - height, z), Point(width, y - height + trimY, z)
    )
}

private fun Batch.linkHeadRings(front: List<Point>, back: List<Point>) {
    for (i in front.indices) {
        val next = (i + 1) % front.size
        fun uv(p: Point, index: Int) = Vector2((p.z - hammerFaceLocal.z) / (.092f - hammerFaceLocal.z), index.toFloat() / front.size)
        quad(front[i], front[next], back[next], back[i],
            uv(front[i], i), uv(front[next], i+1), uv(back[next], i+1), uv(back[i], i))
    }
}

private fun sphereRing(z: Float, radius: Float): List<Point> = List(8) { i ->
    val angle = PI / 8 + i * PI / 4
    Point(radius * cos(angle).toFloat(), hammerFaceLocal.y + radius * sin(angle).toFloat(), z)
}

/** The cheek jewels and crest are relief meshes, batched with the rest of the metalwork. */
private fun sculptCheeks(
    metal: Batch, shadow: Batch, enamel: Batch, pattern: Int, headStyle: Int, cheek: Float
) {
    val pivot = hammerFaceLocal.y
    val count = when (pattern) { 0 -> 12; 1 -> 16; else -> 8 }
    for (side in listOf(-1f, 1f)) {
        fun polar(angle: Double, r: Float, offset: Float) =
            Point(side * (cheek + offset), pivot + r * cos(angle).toFloat(), .002f + side * r * sin(angle).toFloat())
        fun ring(r: Float, h: Float) = List(count) { i -> polar(i * 2 * PI / count, r, h) }
        fun rim(batch: Batch, a: List<Point>, b: List<Point>) {
            for (i in a.indices) {
                val j = (i + 1) % a.size
                batch.quad(a[i], a[j], b[j], b[i])
            }
        }
        val pad = ring(.0178f, -.0005f)
        val lip = ring(.017f, .0018f)
        val step = ring(.0146f, .0028f)
        val bed = ring(.0131f, .0021f)
        rim(metal, pad, lip)
        rim(metal, lip, step)
        rim(metal, step, bed)
        val eye = polar(0.0, 0f, .0021f)
        for (i in bed.indices) shadow.triangle(eye, bed[i], bed[(i + 1) % count])
        val petals = when (pattern) { 0 -> 6; 1 -> 5; else -> 8 }
        for (i in 0 until petals) {
            val theta = i * 2 * PI / petals + if (headStyle == 1) PI / petals else 0.0
            val spread = PI / petals
            val left = polar(theta - spread * .86, .0063f, .0023f)
            val right = polar(theta + spread * .86, .0063f, .0023f)
            val root = polar(theta, .0032f, .0034f)
            val end = if (pattern == 2 && i % 2 == 1) .0091f else .0126f
            val tip = polar(theta, end, .0028f)
            when (pattern) {
                0 -> {
                    metal.triangle(root, left, tip)
                    enamel.triangle(root, tip, right)
                }
                1 -> {
                    val wing = polar(theta + spread * .66, .0113f, .0032f)
                    enamel.triangle(root, left, tip)
                    enamel.triangle(root, tip, wing)
                    metal.triangle(root, wing, right)
                }
                else -> {
                    metal.triangle(root, left, tip)
                    metal.triangle(root, tip, right)
                }
            }
        }
        val foot = ring(.0046f, .0030f)
        val gem = ring(.0033f, .0046f)
        rim(metal, foot, gem)
        val crown = polar(0.0, 0f, .0057f)
        for (i in gem.indices) enamel.triangle(crown, gem[i], gem[(i + 1) % count])
    }
}

private fun hammerGeometry(headStyle: Int, pattern: Int): Map<Finish, Batch> {
    val batches = Finish.entries.associateWith { Batch() }
    val wood = batches.getValue(Finish.HICKORY)
    val leather = batches.getValue(Finish.LEATHER)
    val thread = batches.getValue(Finish.STITCH)
    val iron = batches.getValue(Finish.IRON)
    val face = batches.getValue(Finish.FACE)
    val copper = batches.getValue(Finish.COPPER)
    val enamel = batches.getValue(Finish.LACQUER)
    val y = hammerFaceLocal.y
    val z = hammerFaceLocal.z

    // Three different neck silhouettes share the same controller/hand pivot.
    val curve = listOf(.0035f, -.0027f, .0012f)[headStyle]
    val swell = listOf(.013f, .0118f, .0155f)[headStyle]
    wood.handle(Section(-.081f, .014f, .018f), Section(-.069f, .016f, .020f),
        Section(-.052f, .013f, .0165f), Section(.055f, .013f, .0165f),
        Section(.084f, .014f, .0171f, curve * .48f), Section(.121f, swell, .0167f, curve),
        Section(.151f, swell + .001f, .0176f, curve * .77f), Section(.182f, .014f, .0168f),
        Section(y + .025f, .0113f, .0154f))
    leather.handle(Section(-.061f, .014f, .018f), Section(-.054f, .016f, .0198f),
        Section(-.021f, .015f, .0191f), Section(.017f, .0149f, .0189f),
        Section(.051f, .0157f, .0197f), Section(.057f, .014f, .018f))
    val turns = 5 + pattern
    val segments = turns * 16
    fun lip(step: Int, offset: Float, height: Float): Point {
        val t = step.toFloat() / segments
        val shoulder = (t - .5f) * (t - .5f) * .0042f
        val angle = step * PI / 8
        return Section(-.054f + .104f * t + offset, .015f + shoulder + height,
            .0191f + shoulder + height).point(angle)
    }
    for (i in 0 until segments) {
        val left = lip(i, 0f, 0f)
        val ridge = lip(i, .0012f, .001f)
        val right = lip(i, .0026f, 0f)
        val nextLeft = lip(i + 1, 0f, 0f)
        val nextRidge = lip(i + 1, .0012f, .001f)
        val nextRight = lip(i + 1, .0026f, 0f)
        leather.quad(left, ridge, nextRidge, nextLeft)
        thread.quad(ridge, right, nextRight, nextRidge)
    }
    val facets = listOf(12, 16, 8)[pattern]
    copper.handle(Section(-.085f, .012f, .016f), Section(-.081f, .018f, .022f),
        Section(-.076f, .018f, .022f), Section(-.073f, .0168f, .021f), count = facets)
    enamel.handle(Section(-.077f, .0182f, .0222f), Section(-.0745f, .0178f, .0218f), count = facets)
    for (band in listOf(-.0625f, .052f)) {
        copper.handle(Section(band, .0155f, .0195f), Section(band + .0015f, .0165f, .0202f),
            Section(band + .005f, .0165f, .0202f), Section(band + .0065f, .0152f, .0192f), count = facets)
    }
    // Tapered enamel ferrule with fluted edges, visible just above the tracked hand.
    val offset = curve * .64f
    copper.handle(Section(.079f, .0147f, .0183f, offset), Section(.082f, .0163f, .020f, offset),
        Section(.087f, .0163f, .020f, offset), Section(.09f, .0159f, .019f, offset), count = facets)
    iron.handle(Section(.086f, .016f, .0199f, offset), Section(.097f, .017f, .0201f, offset),
        Section(.112f, .0164f, .019f, curve), count = facets)
    enamel.handle(Section(.09f, .0168f, .0202f, offset), Section(.094f, .0171f, .0204f, offset), count = facets)
    copper.handle(Section(.11f, .0168f, .0194f, curve), Section(.115f, .0168f, .0194f, curve),
        Section(.118f, swell + .0008f, .0174f, curve), count = facets)
    val neck = if (headStyle == 2) .152f else .164f
    iron.handle(Section(neck, swell + .0017f, .0187f, curve * .55f),
        Section(.174f, .0165f, .019f), Section(.188f, .0172f, .02f),
        Section(.202f, .020f, .023f), count = facets)
    for (h in listOf(.172f, .185f)) {
        copper.handle(Section(h, .0173f, .0205f), Section(h + .0035f, .0178f, .0208f), count = facets)
    }

    // The game contact polygon forms the silver face of every model.
    val cheek = listOf(.026f, .025f, .029f)[headStyle]
    val height = listOf(.026f, .0255f, .029f)[headStyle]
    val belt = listOf(.025f, .0265f, .028f)[headStyle]
    var previous = hammerFaceOutline
    fun link(batch: Batch, ring: List<Point>) {
        batch.linkHeadRings(previous, ring)
        previous = ring
    }
    for (i in previous.indices) face.triangle(hammerFaceLocal, previous[(i + 1) % previous.size], previous[i])
    link(face, headRing(z + .0035f, belt, belt))
    link(face, headRing(z + .010f, belt, belt))
    link(copper, headRing(-.060f, belt + .0008f, belt + .0008f))
    link(iron, headRing(-.055f, belt, belt))
    link(copper, headRing(-.053f, belt - .0004f, belt - .0004f))
    link(iron, headRing(-.041f, cheek - .0055f, height - .0055f))
    link(iron, headRing(-.028f, cheek - .0025f, height - .0025f))
    link(copper, headRing(-.024f, cheek, height))
    link(iron, headRing(.025f, cheek, height))
    link(copper, headRing(.029f, cheek - .002f, height - .002f))
    when (headStyle) {
        0 -> {
            link(iron, headRing(.046f, .025f, .018f))
            link(iron, headRing(.063f, .027f, .0125f))
            link(copper, headRing(.066f, .0278f, .0119f))
            link(iron, headRing(.076f, .029f, .008f))
            link(face, headRing(.082f, .026f, .0046f))
        }
        1 -> {
            link(iron, headRing(.035f, .015f, .015f))
            link(copper, sphereRing(.040f, .0165f))
            link(iron, sphereRing(.044f, .020f))
            link(iron, sphereRing(.052f, .0265f))
            link(iron, sphereRing(.062f, .0305f))
            link(copper, sphereRing(.065f, .0305f))
            link(iron, sphereRing(.074f, .0285f))
            link(iron, sphereRing(.083f, .0225f))
            link(face, sphereRing(.089f, .0135f))
            link(face, sphereRing(.092f, .004f))
        }
        else -> {
            link(iron, headRing(.035f, .026f, .024f))
            link(iron, headRing(.042f, .034f, .033f))
            link(copper, headRing(.047f, .035f, .034f))
            link(iron, headRing(.057f, .035f, .034f))
            link(copper, headRing(.061f, .035f, .034f))
            link(face, headRing(.072f, .034f, .033f))
            link(face, headRing(.076f, .029f, .028f))
        }
    }
    val rearCenter = Point(0f, y, previous.first().z)
    for (i in previous.indices) face.triangle(rearCenter, previous[i], previous[(i + 1) % previous.size])
    sculptCheeks(copper, iron, enamel, pattern, headStyle, cheek)
    val crown = y + height
    copper.handle(Section(crown - .0006f, .0154f, .0174f), Section(crown + .001f, .016f, .018f),
        Section(crown + .0032f, .013f, .015f), count = facets)
    iron.handle(Section(crown + .003f, .011f, .013f), Section(crown + .004f, .009f, .011f), count = facets)
    enamel.handle(Section(crown + .0039f, .008f, .009f), Section(crown + .0065f, .005f, .006f),
        count = if (pattern == 1) 6 else 4)
    return batches
}
