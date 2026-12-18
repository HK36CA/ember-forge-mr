package com.pondledger.mr

import android.util.Log
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.OpacityControllerComponent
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
private const val SWALLOW_SERIES = 28

private enum class Finish(val rgb: Int, val roughness: Float, val metallic: Float, val surface: ForgeFinish? = null) {
    HICKORY(0xB6753E, .64f, .03f, ForgeFinish.HICKORY),
    LEATHER(0x64392E, .76f, .01f, ForgeFinish.LEATHER),
    STITCH(0xA7805C, .80f, .01f),
    IRON(0x526370, .48f, .52f, ForgeFinish.BLUED),
    FACE(0xCDDAE2, .30f, .70f, ForgeFinish.STEEL),
    COPPER(0xD58B56, .37f, .59f, ForgeFinish.COPPER),
    LACQUER(0xF25620, .24f, .24f),
    PLUME(0x09DCF2, .23f, .27f),
    EMBLEM(0xFFFFFF,.36f,.18f,ForgeFinish.EMBROIDERY)
}

/** One mesh batch per finish. Geometry retains its true local grip and face positions. */
internal class ForgeHammer(root: Entity, private val echo: Boolean = false,
    private val bindFinish: (ForgeFinish, Entity) -> Unit = { _, _ -> }, variant: Int = 0,
    private val bindTint: (ForgeFinish,PhysicallyBasedMaterial) -> Unit = { _, _ -> }) : AutoCloseable {
    private val pattern = HammerCraft.valid(variant) / 3
    private val headStyle = HammerCraft.valid(variant) % 3
    private val colors = HammerCraft.colors(HammerCraft.valid(variant))
    private val entity = Entity().apply {
        setName(if (echo) "RemoteHammerEcho" else "SmithingHammer")
        enabled = false
        root.addChild(this)
    }
    private val meshes = mutableListOf<MeshResource>()
    private val materials = mutableMapOf<Finish, PhysicallyBasedMaterial>()
    private val parts = mutableListOf<Entity>()
    private var appearanceMode = HammerVisibility.FULL
    private var faceLight: PhysicallyBasedMaterial? = null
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

    private val idleGemGlow get() = when (pattern) {
        SWALLOW_SERIES -> .38f // Leave room for the cut facets and the two charged colours.
        in 0..2 -> .34f
        else -> .96f
    }
    private var glowMode=0
    private fun glowColor(mode: Int, idle: Float): Color4 {
        if(mode==1)return Color4(.04f,1f,.84f,1f)
        if(mode==2)return Color4(1f,.40f,.06f,1f)
        val saved=if(pattern>=3)Finish.LACQUER.color(colors) else listOf(0xFF4B17,0x00EFA1,0x366CFF)[pattern]
        fun linear(k:Int):Float{
            val c=(saved ushr k and 255)/255f
            return (if(c<=.04045f)c/12.92f else ((c+.055f)/1.055f).pow(2.4f))*idle
        }
        return Color4(linear(16),linear(8),linear(0),1f)
    }

    fun charge(mode:Int){
        if(mode==glowMode || closed || echo)return
        materials[Finish.LACQUER]?.takeIf { it.valid }?.setEmissiveColor(glowColor(mode,idleGemGlow))
        faceLight?.takeIf { it.valid }?.setEmissiveColor(glowColor(mode,1f))
        glowMode=mode
    }

    /** A root fade also affects finishes that the texture loader attaches later. */
    fun appearance(mode: HammerVisibility) {
        if (closed || mode == appearanceMode || !entity.valid) return
        if (mode == HammerVisibility.GHOST)
            entity.components.set(OpacityControllerComponent(.38f))
        else if (appearanceMode == HammerVisibility.GHOST)
            entity.components.remove(OpacityControllerComponent::class.java)
        if (mode == HammerVisibility.FACE || appearanceMode == HammerVisibility.FACE) {
            val markerOnly = mode == HammerVisibility.FACE
            if (markerOnly && faceLight == null) installFaceMarker()
            entity.components[ModelComponent::class.java]?.isVisible = markerOnly
            parts.forEach { if (it.valid) it.enabled = !markerOnly }
        }
        appearanceMode = mode
    }

    // FACE finish also contains rear caps. Keep a separate, untextured marker on the
    // existing pivot, allocated only once and only if the player requests this mode.
    private fun installFaceMarker() {
        val batch = contactMarker()
        val mesh = MeshResource.createWithMeshModel(
            model = MeshModel(positions = batch.positions, triangleIndices = batch.positions.indices.toList(),
                normals = batch.normals, uv0 = batch.uvs), name = "TrackedHammerContact")
        meshes += mesh
        mesh.toGlobal()
        val light = PhysicallyBasedMaterial.create()
        faceLight = light
        light.setBaseColor(Color4(.045f,.055f,.07f,1f))
        light.setMetallic(.03f)
        light.setRoughness(.65f)
        light.setEmissiveColor(glowColor(glowMode,1f))
        light.toGlobal()
        entity.components.set(ModelComponent(mesh, light))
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
        if (!echo) surfaceFor(finish)?.let {
            if(pattern>=3) bindTint(it,material) else bindFinish(it,part)
        }
        if (position != null) part.components[TransformComponent::class.java]?.position = position.vector()
    }

    private fun surfaceFor(finish: Finish): ForgeFinish? = when {
        pattern==SWALLOW_SERIES && finish==Finish.IRON -> ForgeFinish.STARSILVER
        pattern>=11 && finish==Finish.EMBLEM -> ForgeFinish.DAMASK
        pattern>=26 && finish==Finish.IRON -> if(pattern==26)ForgeFinish.ENAMEL else ForgeFinish.NACRE
        pattern>=24 && finish==Finish.IRON -> if(pattern==24)ForgeFinish.LAPIS else ForgeFinish.STARSILVER
        pattern>=11 && finish==Finish.IRON -> if(pattern==11)ForgeFinish.STARSILVER else ForgeFinish.NACRE
        pattern >= 3 && finish == Finish.IRON -> listOf(ForgeFinish.WOOTZ,ForgeFinish.STARSILVER,ForgeFinish.LAPIS,ForgeFinish.JADE,
            ForgeFinish.STEEL,ForgeFinish.STARSILVER,ForgeFinish.WOOTZ,ForgeFinish.LAPIS)[pattern-3]
        pattern >= 3 && finish == Finish.COPPER -> if(pattern==4)ForgeFinish.STEEL else ForgeFinish.BRASS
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
            Finish.STITCH, Finish.COPPER, Finish.LACQUER, Finish.EMBLEM, Finish.PLUME -> 0xFFD677
        } else when {
            pattern >= 3 -> finish.color(colors)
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
                val glow = when {
                    echo -> .78f
                    finish==Finish.EMBLEM -> .025f
                    finish==Finish.PLUME -> .42f
                    finish==Finish.LACQUER -> idleGemGlow
                    pattern>=3 && finish==Finish.IRON -> .31f
                    else -> .15f
                }
                setEmissiveColor(Color4(r * glow, g * glow, b * glow, 1f))
                toGlobal()
            }
        } catch (failure: Exception) {
            if (material.valid) material.close()
            throw failure
        }
    }

    private fun clearParts() {
        faceLight?.let { light ->
            runCatching { if (entity.valid) entity.components.remove(ModelComponent::class.java) }
            runCatching { if (light.valid) light.close() }
            faceLight = null
        }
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

/** An open sight through the foam prop. Its leading edge is the exact strike polygon. */
private fun contactMarker() = Batch().apply {
    val c = hammerFaceLocal
    val outer = hammerFaceOutline
    val inner = headRing(c.z, .0177f, .0177f)
    val rear = Point(0f, 0f, .003f)
    val rim = outer.map { it + rear }
    val bore = inner.map { it + rear }
    linkHeadRings(outer, rim)
    linkHeadRings(rim, bore)
    linkHeadRings(bore, inner)
    linkHeadRings(inner, outer)
    // A small, two-sided diamond identifies the centre without hiding the sword.
    val diamond = listOf(Point(.003f, 0f, .0015f), Point(0f, .004f, .0015f),
        Point(-.003f, 0f, .0015f), Point(0f, -.004f, .0015f)).map { c + it }
    for (i in diamond.indices) {
        val next = diamond[(i + 1) % diamond.size]
        triangle(c, next, diamond[i])
        triangle(c + rear, diamond[i], next)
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

/** Raised fins on the rear ornament. All series share the original striking surface. */
private fun celestialCrest(gold:Batch,metal:Batch,light:Batch,series:Int,style:Int) {
    val count = when(series) { 3 -> 9; 4 -> 6; else -> 4 } + style*2
    val z = listOf(.050f,.043f,.064f)[style]
    val r = listOf(.031f,.024f,.031f)[style]
    val height = listOf(.018f,.026f,.015f)[style]
    fun radial(a:Double,radius:Float,forward:Float)=Point(
        radius*cos(a).toFloat(),hammerFaceLocal.y+radius*sin(a).toFloat(),z+forward)
    for (n in 0 until count) {
        val t = (2*n+.5)*PI/count
        val width = PI/count * if (series==5) .50 else .83
        val skew = if(series==3) width*.59 else 0.0
        val reach = height*if (series==3 && n%2==1) .66f else 1f
        val a=radial(t-width,r-.004f,-.007f)
        val b=radial(t+width,r-.004f,-.007f)
        val c=radial(t+width*.74,r-.002f,.011f)
        val d=radial(t-width*.74,r-.002f,.011f)
        val ridge=radial(t,r+reach*.47f,-.001f)
        val tip=radial(t+skew,r+reach,if(style==1).041f else .008f)
        gold.triangle(a,b,ridge)
        light.triangle(a,ridge,tip)
        metal.triangle(ridge,b,tip)
        gold.triangle(b,c,tip)
        light.triangle(c,d,tip)
        metal.triangle(d,a,tip)
        metal.quad(d,c,b,a)
    }
    if(series==5) {
        // Bright interrupted bands orbit the hub, leaving the star spokes visible.
        for (n in 0 until 32) {
            if (n%8==7) continue
            fun section(i:Int):List<Point> {
                val t=i*PI/16
                val h= .006f*sin(2*t).toFloat()+(if(style==1).035f else .006f)
                val outer=r+height
                return listOf(radial(t,outer-.003f,h-.002f),radial(t,outer+.001f,h-.002f),
                    radial(t,outer+.001f,h+.002f),radial(t,outer-.003f,h+.002f))
            }
            val a=section(n)
            val b=section(n+1)
            for (i in a.indices) {
                val j=(i+1)%4
                (if(i==1)light else gold).quad(a[i],b[i],b[j],a[j])
            }
            if(n%8==0) gold.quad(a[0],a[1],a[2],a[3])
            if(n%8==6) gold.quad(b[3],b[2],b[1],b[0])
        }
    }
}

// A small enamel eye sits in the fork of each swept feather. Rings run
// perpendicular to the plume and are joined along the curved spine.
private fun featherCrest(gold:Batch,metal:Batch,light:Batch,style:Int){
    val count=6+2*style
    for(i in 0 until count){
        val a=2*PI*i/count+PI*.12
        val bend=when(style){0->.43;1->if(i%2==0).30 else -.08;else->.55}
        val spread=when(style){0->.013f;1->if(i%2==0).027f else .010f;else->.022f}
        fun p(t:Float,w:Float,rise:Float):Point{
            val theta=a+bend*t*t
            val radius=.021f+spread*t+.006f*sin(PI*t).toFloat()+rise
            val z=.035f+t*(if(style==1 && i%2==1).032f else .054f-style*.003f)
            val c=cos(theta).toFloat();val s=sin(theta).toFloat()
            return Point(radius*c-w*s,hammerFaceLocal.y+radius*s+w*c,z)
        }
        val sections=listOf(.0f to .004f,.27f to .010f,.58f to .012f,.79f to .010f,1f to .001f)
        fun ring(t:Float,w:Float):List<Point>{
            val b=w*(1f-style*.065f)
            return listOf(p(t,0f,.0046f),p(t,b*.78f,.0018f),p(t,b,0f),p(t,0f,-.0034f),
                p(t,-b,0f),p(t,-b*.78f,.0018f))
        }
        val ribs=sections.map { (t,w)->ring(t,w) }
        for(n in 1 until ribs.size)for(j in 0..5) {
            val k=(j+1)%6
            val finish=if(j==1 || j==4 || n==4) gold else metal
            finish.quad(ribs[n-1][j],ribs[n-1][k],ribs[n][k],ribs[n][j])
        }
        for(n in listOf(0,ribs.lastIndex)) {
            val rim=if(n==0)ribs[n].reversed() else ribs[n]
            for(j in 1..4)gold.triangle(rim[0],rim[j],rim[j+1])
        }
        val center=p(.66f,0f,.0082f)
        val outline=listOf(p(.42f,0f,.0049f),p(.64f,.006f,.0031f),
            p(.87f,0f,.0051f),p(.64f,-.006f,.0031f))
        for(j in outline.indices)light.triangle(center,outline[j],outline[(j+1)%4])
    }
}

private fun chimeCrest(gold:Batch,metal:Batch,light:Batch,style:Int){
    val count=5+style*2
    fun ray(t:Double,r:Float,z:Float)=Point(r*cos(t).toFloat(),hammerFaceLocal.y+r*sin(t).toFloat(),z)
    val lip=.038f+.004f*style
    val edge=.085f-.003f*style
    fun band(z:Float,r:Float,depth:Float,finish:Batch){
        val n=count*4
        fun ring(a:Double)=listOf(ray(a,r-.005f,z-depth),ray(a,r+.001f,z-depth),
            ray(a,r+.001f,z+depth),ray(a,r-.005f,z+depth))
        for(i in 0 until n) {
            val a=ring(2*PI*i/n)
            val b=ring(2*PI*(i+1)/n)
            for(j in 0..3){
                val k=(j+1)%4
                finish.quad(a[j],b[j],b[k],a[k])
            }
        }
    }
    band(.043f,.031f,.0031f,gold)
    band(edge-.005f,lip-.001f,.003f,metal)
    band(edge,lip,.0026f,gold)
    band(edge+.0029f,lip-.001f,.0009f,light)
    for(i in 0 until count){
        val a=2*PI*i/count
        fun section(z:Float,r:Float,width:Float,turn:Double):List<Point> {
            val m=a+turn
            val w=PI/count*width
            return listOf(ray(m-w,r,z),ray(m+w,r,z),ray(m+w,r-.004f,z),ray(m-w,r-.004f,z))
        }
        val turn=if(style==1).27 else 0.0
        val chain=listOf(section(.041f,.030f,.96f,0.0),section(.052f,.032f,.71f,turn*.2),
            section(.062f,lip-.006f,.30f,turn*.65),section(edge-.007f,lip-.002f,.37f,turn),
            section(edge,.0f+lip,.88f,turn))
        for(n in 1 until chain.size)for(j in 0..3){
            val k=(j+1)%4
            val part=when {j!=0->gold;n==2->light;else->metal}
            part.quad(chain[n-1][j],chain[n-1][k],chain[n][k],chain[n][j])
        }
        val t=a+turn
        val rim=List(6){j->ray(t+cos(PI*j/3)*.13,lip+.0025f,.066f+.007f*sin(PI*j/3).toFloat())}
        val gem=ray(t,lip+.007f,.066f)
        for(j in rim.indices){
            val k=(j+1)%6
            light.triangle(gem,rim[j],rim[k])
            gold.triangle(ray(t,lip-.007f,.066f),rim[k],rim[j])
        }
    }
}

/** Six reliefs surround a silk medallion. Everything sits behind the shared contact face. */
private fun courtCrest(gold:Batch,metal:Batch,light:Batch,silk:Batch,index:Int){
    val tau=2.0*PI
    fun point(a:Double,r:Float,z:Float)=Point(r*cos(a).toFloat(),hammerFaceLocal.y+r*sin(a).toFloat(),z)
    fun frame(a:Double)=Vector2((index%3+.5f+.473f*cos(a).toFloat())/3f,
        (index/3+.50f-.473f*sin(a).toFloat())/2f)
    val uv=Vector2((index%3+.5f)/3f,(index/3+.5f)/2f)
    val hub=point(0.0,0f,.070f)
    for(i in 0..31){
        val a=tau*i/32
        val b=tau*(i+1)/32
        val p=point(a,.0248f,.07f)
        val q=point(b,.0248f,.07f)
        silk.triangle(hub,p,q,uv,frame(a),frame(b))
        val l=point(a,.0268f,.071f)
        val r=point(b,.0268f,.071f)
        gold.quad(p,l,r,q)
        gold.quad(l,point(a,.029f,.065f),point(b,.029f,.065f),r)
        metal.quad(point(a,.029f,.065f),point(a,.031f,.059f),point(b,.031f,.059f),point(b,.029f,.065f))
    }
    // A layered tapered profile produces a polished ridge and two differently coloured facets.
    fun plume(a:Double,radius:Float,lift:Float,turn:Double,width:Double,steps:Int,shape:Int){
        fun section(t:Double):List<Point>{
            val u=t.toFloat()
            val f=a+turn*t*t
            val z=.043f+lift*u
            val r=.0275f+radius*u
            val w=width*when(shape){
                0->if(t<.74)1.0 else .62
                1->(.27+sin(PI*t)*.74)*(1.0-.71*t)
                2->1.04-t
                3->.28+.74*sin(PI*t*.8)
                4->if(t<=.5).33+1.3*t else 1.92-1.88*t
                else->.06+.95*sin(PI*t)
            }
            val h=(.004f+.006f*sin(PI*t).toFloat())*(if(shape==4)1.5f else 1f)
            return listOf(point(f-w,r,z),point(f,r+.003f,z+h),point(f+w,r,z),point(f,r-.002f,z-h))
        }
        var old=section(0.0)
        for(k in 1..steps){
            val row=section(k.toDouble()/steps)
            for(j in 0..3){
                val mat=when{
                    k==steps && shape!=4->gold
                    j==0->if(shape==4 && k==1)gold else light
                    j==2->gold
                    else->metal
                }
                val b=(j+1)%4
                mat.quad(old[j],row[j],row[b],old[b])
            }
            old=row
        }
        gold.quad(old[0],old[1],old[2],old[3])
    }
    when(index){
        0->for(i in 0..7)plume(i*PI/4,.013f,.031f,0.0,.286,4,0)
        1->for(sign in listOf(-1,1))for(i in 0..4){
            val f=i-2
            plume(if(sign==1)f*.208 else PI-f*.208,.032f-.004f*kotlin.math.abs(f),.046f-f*.006f,
                sign*(.58+f*.05),.112,7,1)
        }
        2->for(i in 0..15)plume(i*PI/8,if(i%2==0).029f else .017f,.021f,.085,.123,4,2)
        3->for(i in 0..5)plume(i*PI/3,.018f,.036f,1.09,.29,9,3)
        4->for(i in 0..6)plume(PI/2+tau*i/7,if(i==0).032f else .022f,.043f,.04,.243,2,4)
        5->{
            for(sign in listOf(-1,1))for(i in 0..4)
                plume(PI/2+sign*(.29+i*.274),.027f-.002f*i,.054f-.003f*i,-sign*.24,.125,7,5)
            plume(PI/2,.035f,.061f,0.0,.133,7,5)
        }
    }
}

/** Raised medallion and three distinct families of sculpted rear ornaments. */
private fun skyCrest(gold:Batch,metal:Batch,light:Batch,silk:Batch,series:Int,style:Int){
    val center=hammerFaceLocal.y
    val panel=when(series){8->1;9->0;else->2}
    fun at(a:Double,r:Float,z:Float)=Point(r*cos(a).toFloat(),center+r*sin(a).toFloat(),z)
    fun arc(from:Double,to:Double,r:Float,w:Float,z:Float,steps:Int,glow:Boolean){
        fun cross(t:Double)=listOf(at(t,r+w,z),at(t,r,z+w),at(t,r-w,z),at(t,r,z-w))
        var old=cross(from)
        for(i in 1..steps){
            val next=cross(from+(to-from)*i/steps)
            for(j in 0..3){
                val k=(j+1)%4
                (if(glow && j<2)light else gold).quad(old[j],next[j],next[k],old[k])
            }
            old=next
        }
    }
    fun lens(a:Double)=Vector2((panel+.5f+.493f*cos(a).toFloat())/3f,.484f-.254f*sin(a).toFloat())
    val pivot=Point(0f,center,.071f)
    for(i in 0..31){
        val a=2*PI*i/32
        val b=2*PI*(i+1)/32
        val pa=at(a,.0245f,.068f)
        val pb=at(b,.0245f,.068f)
        silk.triangle(pivot,pa,pb,Vector2((panel+.5f)/3,.484f),lens(a),lens(b))
        gold.quad(at(a,.027f,.063f),at(b,.027f,.063f),pb,pa)
    }
    arc(0.0,2*PI,.0255f,.002f,.068f,32,false)
    fun petal(angle:Double,height:Float,bend:Double,width:Double,depth:Float,strong:Boolean){
        fun row(u:Double):List<Point>{
            val a=angle+bend*u*u
            val r=.027f+height*u.toFloat()
            val z=.044f+depth*u.toFloat()
            val span=width*(.48+.84*sin(PI*u))*(1.0-u*.91)
            return listOf(at(a-span,r,z),at(a,r,z+.006f),at(a+span,r,z),at(a,r,z-.003f))
        }
        var prior=row(0.0)
        for(i in 1..6){
            val next=row(i/6.0)
            for(j in 0..3){
                val k=(j+1)%4
                val material=when(j){0->if(strong)light else metal;1->gold;else->metal}
                material.quad(prior[j],next[j],next[k],prior[k])
            }
            prior=next
        }
        gold.quad(prior[3],prior[2],prior[1],prior[0])
    }
    when(series){
        8->{
            // Curled surf, a pair of fanned flukes, and a crest of overlapping waves.
            val n=listOf(5,8,12)[style]
            for(i in 0 until n){
                val long=style!=1 || i%4==0 || i%4==3
                val length=if(long).026f else .011f
                val rise=if(style==1).028f else .018f
                val bend=when(style){0->.86;1->if(i%2==0).31 else -.31;else->.54}
                petal(2*PI*i/n+.21,length,bend,2.5/n,rise,i%2==0)
            }
            if(style==2)arc(0.0,2*PI,.047f,.0021f,.058f,36,true)
        }
        9->{
            val n=listOf(14,10,16)[style]
            for(i in 0 until n){
                val t=2*PI*i/n
                val wide=if(style==1)kotlin.math.abs(cos(t)).toFloat() else 1f
                val h=if(style==0).016f else if(i%2==0).032f else .019f
                petal(t,.007f+wide*h*.8f,if(style==2).22 else 0.0,2.25/n,if(style==1).038f else .016f,i%2==0)
            }
            arc(0.0,2*PI,if(style==0).043f else .037f,.0022f,.052f,40,style==0)
        }
        else->{
            for(sign in listOf(-1,1)){
                val phase=if(sign<0)PI else 0.0
                if(style==0 && sign<0)continue
                val sweep=if(style==0)1.96 else 1.15
                val glow=style==2
                arc(phase-sweep,phase+sweep,.049f,.004f,.064f,24,glow)
                for(i in -1..1)petal(phase+.88*i,.024f,.14*i,.21,.020f,i==0)
            }
            if(style==2)arc(0.0,2*PI,.039f,.0017f,.059f,36,false)
            for(sign in listOf(-1,1))petal(sign*PI/2,.027f,0.0,.15,.024f,true)
        }
    }
}

private fun Finish.color(colors:ForgeAppearance) = when(this) {
    Finish.IRON -> colors.body
    Finish.LEATHER -> colors.secondary
    Finish.COPPER -> colors.trim
    Finish.FACE -> if (colors.motif==SWALLOW_SERIES) {
        if (colors.shape==5) 0xEFE6FF else 0xFFDB79
    } else rgb
    Finish.STITCH -> if(colors.motif==SWALLOW_SERIES) (colors.secondary ushr 1) and 0x7F7F7F else colors.trim
    Finish.PLUME -> when(colors.shape) {
        4 -> 0xFF9426
        5 -> 0x8087FF
        else -> rgb
    }
    Finish.LACQUER -> colors.glow
    else -> rgb
}

/** Orthographic inventory portrait from the actual grip, face, crest and enamel meshes.
 * One small depth buffer per selection keeps the fine overlapping inlays in order.
 */
internal fun hammerPortrait(variant:Int):android.graphics.Bitmap {
    val index=HammerCraft.valid(variant)
    val colors=HammerCraft.colors(index)
    val w=768
    val h=352
    val px=IntArray(w*h)
    val depth=FloatArray(w*h) { Float.NEGATIVE_INFINITY }
    val swallow = index/3==SWALLOW_SERIES
    val zoom=when { swallow -> 1990f; index>=18 -> 1550f; else -> 1800f }
    fun project(v:Vector3):Point {
        // From the grip side, tilt the tool to show both the left cheek and the
        // working face as in the dojo painting. These are orthonormal camera axes.
        if (swallow) {
            val y = v.y-.096f
            return Point(w*.5f+zoom*(v.x*.46588f-y*.87464f+v.z*.13406f),
                h*.5f-zoom*(v.z*.87243f-y*.11880f-v.x*.47409f+.014f),
                -v.x*.74713f-y*.47f-v.z*.47f)
        }
        val down=v.z*.963f-v.x*.27f-.009f
        val across=v.y-.097f
        return Point(w*.5f+zoom*(across*.979f+down*.204f),
            h*.5f+zoom*(down*.979f-across*.204f+.022f),v.x*.963f+v.z*.27f)
    }
    for ((finish,batch) in hammerGeometry(index%3,index/3)) {
        val tint=if(finish==Finish.EMBLEM)colors.glow else finish.color(colors)
        val positions=batch.positions.map(::project)
        for (i in positions.indices step 3) {
            val a=positions[i]
            val b=positions[i+1]
            val c=positions[i+2]
            val u=b-a
            val v=c-a
            val det=u.x*v.y-v.x*u.y
            if(kotlin.math.abs(det)<.001f || (swallow && det>0f)) continue
            val n=batch.normals[i]
            val light=if (swallow) (-n.x*.77f-n.y*.32f+n.z*.55f).coerceIn(0f,1f)
                else (n.x*.68f+n.y*.22f-n.z*.70f).coerceIn(0f,1f)
            val tone=when {
                swallow -> .44f+.69f*light+.35f*(-n.z).coerceAtLeast(0f)
                finish==Finish.LACQUER -> 1.05f
                else -> .48f+.60f*light
            }
            val glint = if (swallow) {
                val h = (-n.x*.905f-n.y*.42f+n.z*.065f).coerceIn(0f,1f)
                (h.pow(32f)*(if (finish==Finish.LACQUER) 130f else 160f*finish.metallic)).toInt()
            } else (54*light.pow(12f)*finish.metallic).toInt()
            fun channel(shift:Int)=(((tint ushr shift and 255)*tone).toInt()+glint).coerceIn(0,255)
            val color=(255 shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
            val x0=maxOf(0,minOf(a.x,b.x,c.x).toInt())
            val x1=minOf(w-1,maxOf(a.x,b.x,c.x).toInt())
            val y0=maxOf(0,minOf(a.y,b.y,c.y).toInt())
            val y1=minOf(h-1,maxOf(a.y,b.y,c.y).toInt())
            for (y in y0..y1) for (x in x0..x1) {
                val dx=x+.5f-a.x
                val dy=y+.5f-a.y
                val s=(dx*v.y-dy*v.x)/det
                val t=(dy*u.x-dx*u.y)/det
                if(s<0 || t<0 || s+t>1) continue
                val z=a.z+s*u.z+t*v.z
                val j=y*w+x
                if(z>depth[j]) { depth[j]=z;px[j]=color }
            }
        }
    }
    return android.graphics.Bitmap.createBitmap(px,w,h,android.graphics.Bitmap.Config.ARGB_8888)
}

/** Every ornament is part of the rear cap. Local negative Z is reserved for the contact face. */
private fun journeyCrest(gold:Batch,metal:Batch,light:Batch,family:Int,style:Int) {
    val tau=2*PI
    fun polar(a:Double,r:Float,z:Float)=Point(cos(a).toFloat()*r,hammerFaceLocal.y+sin(a).toFloat()*r,z)
    fun rim(inner:Float,outer:Float,z0:Float,z1:Float,n:Int,m:Batch,turn:Double=0.0){
        for(i in 0 until n){
            val a=tau*i/n+turn
            val b=tau*(i+1)/n+turn
            m.quad(polar(a,inner,z0),polar(a,outer,z1),polar(b,outer,z1),polar(b,inner,z0))
        }
    }
    rim(.026f,.031f,.070f,.060f,32,gold)
    rim(.023f,.026f,.071f,.070f,32,light)
    rim(0f,.023f,.071f,.071f,32,metal)
    // A jewel is closed on the underside so the highlights survive side views.
    fun jewel(at:Point,n:Int,r:Float,h:Float,turn:Double=0.0) {
        fun atAngle(a:Double,scale:Float,z:Float)=at+Point(r*scale*cos(a).toFloat(),r*scale*sin(a).toFloat(),h*z)
        for(i in 0 until n){
            val a=tau*i/n+turn
            val b=tau*(i+1)/n+turn
            val v=atAngle(a,1f,0f)
            val w=atAngle(b,1f,0f)
            val u=atAngle(a+PI/n,.49f,.82f)
            val t=atAngle(b+PI/n,.49f,.82f)
            gold.triangle(at+Point(0f,0f,-h*.65f),w,v)
            (if(i%2==0)metal else gold).triangle(v,w,u)
            light.triangle(w,t,u)
            light.triangle(at+Point(0f,0f,h),u,t)
        }
    }
    fun leaf(a:Double,width:Double,tip:Float,bend:Double,base:Float=.024f,z:Float=.055f,shape:Int=0){
        fun section(t:Double):Array<Point>{
            val angle=a+bend*t*t
            val arc=sin(PI*t).toFloat()
            val r=base+(tip-base)*t.toFloat()
            val rise=z+.010f*t.toFloat()+arc*.004f
            val w=width*when(shape){
                1->.42+sin(PI*t*.81)*.66
                2->1.0
                3->1.08-1.01*t
                else->.045+.955*arc
            }
            val relief=.0025f+.004f*arc
            return arrayOf(polar(angle-w,r,rise),polar(angle,r,rise+relief),
                polar(angle+w,r,rise),polar(angle,r,rise-relief))
        }
        val steps=if(shape==2)2 else 6
        var old=section(0.0)
        for(k in 1..steps){
            val row=section(k.toDouble()/steps)
            for(j in 0..3){
                val next=(j+1)%4
                val m=when{
                    k==steps && shape!=3->gold
                    j==0->light
                    j==2->gold
                    else->metal
                }
                m.quad(old[j],row[j],row[next],old[next])
            }
            old=row
        }
        gold.quad(old[0],old[1],old[2],old[3])
    }
    // Enamel wires share the head's existing three batches. Build a closed diamond section
    // along the curve so that the strands stay visible from a side view in either hand.
    fun filament(steps:Int,radius:Float,wire:Batch=light,curve:(Double)->Point){
        fun ring(i:Int):Array<Point>{
            val p=curve(i.toDouble()/steps)
            val d=curve(minOf(steps,i+1).toDouble()/steps)-curve(maxOf(0,i-1).toDouble()/steps)
            val u=Point(-d.y,d.x,0f)*(radius/sqrt(d.x*d.x+d.y*d.y).coerceAtLeast(.000001f))
            val v=Point(0f,0f,radius)
            return arrayOf(p+u,p+v,p-u,p-v)
        }
        var a=ring(0)
        gold.quad(a[3],a[2],a[1],a[0])
        for(i in 1..steps){
            val b=ring(i)
            for(k in 0..3){
                val j=(k+1)%4
                (if(k==0 || k==3)wire else gold).quad(a[k],a[j],b[j],b[k])
            }
            a=b
        }
        gold.quad(a[0],a[1],a[2],a[3])
    }
    val center=polar(0.0,0f,.072f)
    // Raised miniature dioramas. All trim is on the rear, independent of the interactive face.
    fun pin(x:Double,y:Double,z:Double=.078)=Point(x.toFloat(),hammerFaceLocal.y+y.toFloat(),z.toFloat())
    fun stroke(a:Point,b:Point,r:Float=.002f,batch:Batch=gold)=filament(1,r,batch){t->a*(1f-t.toFloat())+b*t.toFloat()}
    fun oval(x:Double,y:Double,w:Double,h:Double,z:Double,r:Float,batch:Batch=gold){
        filament(24,r,batch){t->pin(x+w*cos(tau*t),y+h*sin(tau*t),z)}
    }
    fun plaque(x:Double,y:Double,r:Float,n:Int,batch:Batch,turn:Double=0.0,z:Double=.076){
        fun edge(i:Int)=pin(x+r*cos(turn+tau*i/n),y+r*sin(turn+tau*i/n),z)
        for(i in 0 until n){
            val a=edge(i)
            val b=edge(i+1)
            batch.triangle(a,b,pin(x,y,z+.003))
            stroke(a,b,.0014f)
        }
    }
    when(family){
        26->when(style){
            0->{
                val top=pin(.0,.047)
                val base=pin(.0,-.049)
                val bead=pin(.0,.003,.098)
                for(d in listOf(-1,1)){
                    val side=pin(.049*d,.006)
                    light.triangle(top,side,bead)
                    metal.triangle(base,bead,side)
                    stroke(top,side,.004f);stroke(side,base,.004f)
                    stroke(side,bead)
                    filament(14,.0028f,gold){u->pin(d*(.009+.008*sin(u*tau)),-.040-u*.026,.075-u*.024)}
                }
                stroke(top,bead);stroke(base,bead)
                jewel(bead,4,.01f,.008f)
            }
            1->{
                for(d in listOf(-1,1)){
                    val a=if(d>0).0 else PI
                    for(j in 0..2)leaf(a+d*(j*.24-.19),.20,.064f+j*.007f,d*.24,.017f,.054f,3)
                    stroke(pin(.0,.009),pin(.064*d,.034,.066),.0021f,light)
                    stroke(pin(.0,-.010),pin(.035*d,-.042,.069),.0071f,metal)
                    jewel(pin(.039*d,.014),6,.007f,.010f)
                }
                oval(.0,.017,.022,.022,.077,.0038f)
                jewel(pin(.0,.012,.080),8,.017f,.012f,PI*.125)
            }
            else->{
                for(d in listOf(-1,1)){
                    for(i in 0..1)oval(d*.044,.005,.012+i*.004,.036,.057+.012*i,.0038f,if(i==0)metal else gold)
                    stroke(pin(.035*d,-.024,.06),pin(.035*d,.037,.064),.007f,light)
                }
                for(i in -3..3)filament(9,.002f,if(i%2==0)light else gold){u->
                    pin(-.037+.074*u,.005+i*.006+.005*sin(u*PI),.081+.005*sin(u*PI))}
                jewel(pin(.0,.005,.090),6,.014f,.009f)
            }
        }
        27->when(style){
            0->{
                for(i in 0..4){
                    val a=tau*i/5+PI*.5
                    leaf(a,.48,.061f,.15,.013f,.045f,1)
                    val p=polar(a+.089,.042f,.073f)
                    plaque(p.x.toDouble(),(p.y-hammerFaceLocal.y).toDouble(),.012f,6,light,a)
                    stroke(center,p,.0023f)
                }
                jewel(pin(.0,.0,.079),10,.019f,.012f)
            }
            1->{
                oval(.0,.043,.015,.015,.07,.0042f)
                for(i in 0 until 6){
                    val y=.032-.012*i
                    val w=.011+.003*i+.0006*i*i
                    filament(10,.0068f,if(i==5 || i==0)gold else metal){t->pin((t-.5)*w*2,y,.08+.007*sin(t*PI))}
                }
                for(d in listOf(-1,1)){
                    stroke(pin(.0,.025,.094),pin(.027*d,-.025,.094),.0024f,light)
                    leaf(if(d==1).25 else PI-.25,.29,.061f,d*.29,.018f,.051f,4)
                }
                stroke(pin(.0,-.023),pin(.0,-.045),.004f)
                jewel(pin(.0,-.044),6,.012f,.012f)
            }
            else->{
                for(i in 0..3){
                    val a=PI*.5*i
                    leaf(a,.37,.066f,.54,.009f,.049f,2)
                    leaf(a+.39,.24,.051f,.35,.011f,.061f,3)
                    filament(12,.0027f,light){u->polar(a+.5*u*u,.014f+.048f*u.toFloat(),.073f)}
                    jewel(polar(a+.41,.055f,.068f),5,.007f,.009f)
                }
                oval(.0,.0,.042,.042,.061,.0023f)
                jewel(pin(.0,.0,.081),8,.019f,.012f)
            }
        }
        24->{
            // The fork, drum and wings spread from the socket behind the striking head.
            when(style){
                0->for(s in listOf(-1,1)){
                    val path=listOf(pin(.011*s,-.020),pin(.047*s,-.005),pin(.032*s,.002),pin(.061*s,.039))
                    path.zipWithNext().forEachIndexed{i,(a,b)->stroke(a,b,.008f-i*.0013f,if(i==1)gold else light)}
                    stroke(pin(.009*s,-.018,.086),pin(.042*s,-.005,.086),.0018f)
                    jewel(path.last(),4,.006f,.009f)
                }
                1->{
                    rim(.021f,.040f,.071f,.055f,20,metal)
                    oval(.0,.0,.036,.036,.067,.005f)
                    for(i in 0 until 8){
                        val a=i*PI/4
                        leaf(a,.17,.055f,.0,.029f,.043f,2)
                        jewel(polar(a,.046f,.065f),6,.008f,.011f,a)
                    }
                    plaque(.0,.0,.026f,8,light,PI/8)
                }
                else->for(s in listOf(-1,1)){
                    for(i in 0..3){
                        val a=if(s==1)-.42+i*.33 else PI+.42-i*.33
                        leaf(a,.182,.057f+i*.006f,.23*s,.021f,.053f,1)
                        filament(9,.0022f,gold){u->polar(a+.23*s*u*u,.022f+(.034f+.006f*i)*u.toFloat(),.067f)}
                    }
                    jewel(pin(.028*s,.0),5,.012f,.014f)
                }
            }
            // Raised lightning emblem, raked forward.
            val bolt=listOf(pin(.009,.022,.089),pin(-.012,-.002,.088),pin(.009,.002,.088),pin(-.009,-.022,.089))
            bolt.zipWithNext().forEach{(a,b)->stroke(a,b,.004f,light)}
        }
        25->{
            when(style){
                0->{
                    for(i in 0..3){
                        val a=i*PI/2+PI/4
                        leaf(a,.24,.067f,.0,.016f,.055f,3)
                        leaf(a+PI/4,.14,.042f,.0,shape=1)
                        stroke(polar(a,.015f,.073f),polar(a,.055f,.069f),.0022f,light)
                    }
                    jewel(center,8,.022f,.023f,PI/8)
                }
                1->{
                    for(s in listOf(-1,1)){
                        oval(.023*s,.0,.032,.043,.065,.0055f)
                        oval(.023*s,.0,.026,.037,.068,.0026f,light)
                        for(y in listOf(-1,1))jewel(pin(.044*s,y*.029,.070),6,.009f,.012f)
                    }
                    plaque(.0,.0,.022f,6,metal)
                    jewel(pin(.0,.0,.080),4,.016f,.015f)
                }
                else->{
                    rim(.027f,.048f,.074f,.052f,24,metal)
                    for(i in 0 until 5){
                        val a=i*tau/5
                        leaf(a,.23,.066f,.81,.018f,.059f,0)
                        filament(12,.0033f){t->polar(a+.82*t*t,.021f+.044f*t.toFloat(),.074f)}
                        jewel(polar(a+.82,.064f,.071f),5,.007f,.013f)
                    }
                    oval(.0,.0,.029,.029,.076,.0034f)
                    jewel(center,10,.023f,.025f)
                }
            }
        }
        20->when(style){
            0->{
                // A corkscrew of three red and amber plumes.
                repeat(3){i->
                    val base=i*tau/3
                    for(j in 0..3){
                        val a=base+.29*j
                        val end=.069f-.007f*j
                        leaf(a,.152,end,.84,.021f,.057f,1)
                        filament(12,.0019f,gold){t->polar(a+.84*t*t,.022f+(end-.022f)*t.toFloat(),.071f)}
                    }
                    jewel(polar(base,.034f,.071f),5,.008f,.009f,base)
                }
                jewel(center,9,.017f,.018f)
            }
            1->{
                for(i in 0..5){
                    val a=PI/6+i*PI/3
                    plaque(.024*cos(a),.024*sin(a),.0135f,6,if(i%2==0)metal else light)
                    leaf(a,.17,.050f,if(i%2==0).13 else -.13,shape=1)
                    jewel(polar(a,.048f,.064f),6,.0055f,.008f,a)
                }
                plaque(0.0,0.0,.014f,6,metal)
                jewel(pin(0.0,0.0,.080),6,.010f,.012f)
            }
            else->{
                for(s in listOf(-1,1)){
                    filament(12,.0033f,gold){t->pin(s*(.010+.034*sin(t*2.05)),.012+t*.053,.074-.01*t)}
                    for(i in 0..2){
                        val y=.019+.014*i
                        val x=.010+.034*sin((y-.012)*38.7)
                        stroke(pin(s*x,y,.071),pin(s*(x+.017),y+.014,.069),.0024f)
                        jewel(pin(s*(x+.017),y+.014,.069),5,.005f,.007f)
                    }
                    leaf(if(s<0)3.22 else -.08,.22,.062f,-s*.24,shape=3)
                }
                plaque(0.0,.005,.018f,5,metal,PI/2)
                jewel(pin(0.0,.008,.080),4,.012f,.012f)
            }
        }
        21->when(style){
            0->{
                // Three stacked jade cloud pendants.
                for(i in 0..2){
                    val a=PI/2+tau*i/3
                    oval(.029*cos(a),.029*sin(a),.023,.023,.066,.004f,metal)
                    oval(.029*cos(a),.029*sin(a),.016,.016,.067,.002f)
                    jewel(polar(a,.049f,.071f),8,.007f,.009f)
                    leaf(a+.9,.25,.042f,.16,shape=3)
                }
                jewel(center,12,.016f,.015f)
            }
            1->{
                rim(.029f,.037f,.077f,.065f,6,metal,PI/6)
                rim(.037f,.041f,.065f,.063f,6,gold,PI/6)
                for(i in 0..5){
                    val a=PI/6+i*PI/3
                    stroke(polar(a,.024f,.076f),polar(a,.060f,.064f),.0038f)
                    jewel(polar(a,.055f,.065f),4,.011f,.015f,a)
                }
                plaque(0.0,0.0,.020f,6,light,PI/6)
                jewel(pin(0.0,0.0,.081),6,.014f,.010f,PI/6)
            }
            else->{
                for(s in listOf(-1,1)){
                    stroke(pin(s*.035,-.024),pin(s*.035,.036),.0046f)
                    stroke(pin(s*.025,-.019),pin(s*.025,.032),.0024f,light)
                    jewel(pin(s*.035,-.024),4,.009f,.006f)
                }
                for(i in 0..2){
                    val y=.027+i*.013
                    val w=.064-i*.015
                    filament(20,.0042f,if(i==1)metal else gold){t->
                        val k=2*t-1
                        pin(k*w,y+.014*cos(k*PI)+.017*k*k,.074-.003*i)
                    }
                }
                jewel(pin(0.0,.066,.067),5,.007f,.008f)
                jewel(center,8,.017f,.020f)
            }
        }
        22->when(style){
            0->{
                for(s in listOf(-1,1)){
                    // Two articulated-looking ribbon loops and a tiny white rabbit face.
                    for(j in 0..1)filament(24,if(j==0).005f else .0023f,if(j==0)gold else light){t->
                        val h=.022+.024*sin(tau*t)
                        pin(s*(.009+h*.59+(.011-.004*j)*cos(tau*t)),.019+h,.070+.003*j)
                    }
                    jewel(pin(s*.040,-.002,.067),6,.009f,.011f)
                    oval(s*.034,-.002,.017,.012,.064,.0026f,metal)
                }
                plaque(0.0,0.0,.026f,20,light,z=.078)
                for(s in listOf(-1,1))jewel(pin(.011*s,.003,.084),6,.004f,.004f)
                jewel(pin(0.0,-.007,.084),4,.004f,.003f)
            }
            1->{
                rim(.042f,.047f,.066f,.065f,36,gold)
                rim(.037f,.042f,.066f,.066f,36,light)
                for(i in 0..7){
                    val a=i*PI/4
                    stroke(polar(a,.012f,.077f),polar(a,.045f,.066f))
                    leaf(a,.105,.056f,.35,.034f,.060f,2)
                    jewel(polar(a,.042f,.070f),5,.005f,.007f)
                }
                for(s in 0..1)for(i in 0..2)leaf(s*PI+(if(s==0)1 else -1)*(.32-.19*i),.092,
                    .075f-i*.006f,(if(s==0)1 else -1)*.11,.040f,.063f,3)
                jewel(center,9,.018f,.017f)
            }
            else->{
                // A miniature railway crest: paired wheels, rails, front lamp and chimney.
                for(s in listOf(-1,1)){
                    stroke(pin(s*.021,-.022),pin(s*.037,-.043),.003f)
                    oval(s*.029,-.020,.013,.013,.077,.0031f)
                    jewel(pin(s*.029,-.020,.078),5,.007f,.009f)
                    stroke(pin(s*.029,.003),pin(s*.029,.030),.003f,metal)
                    for(j in 0..2)stroke(pin(s*.031,.022-.007*j),pin(s*(.061-j*.006),.032-.009*j),.003f)
                }
                stroke(pin(-.036,.034),pin(.036,.034),.0046f)
                stroke(pin(0.0,.032),pin(0.0,.059),.010f,metal)
                stroke(pin(-.014,.058),pin(.014,.058),.0047f)
                jewel(center,10,.018f,.020f)
            }
        }
        23->when(style){
            0->{
                for(i in 0..6){
                    val a=.23+.445*i
                    val r=.074f-.009f*kotlin.math.abs(3-i)
                    leaf(a,.134,r,0.0,.021f,.056f,1)
                    jewel(polar(a,r-.01f,.069f),4,.009f,.017f,a)
                }
                for(i in 0..2)oval(0.0,0.0,.025+i*.004,.014+i*.003,.080,.0013f)
                jewel(pin(0.0,0.0,.081),6,.013f,.013f)
            }
            1->{
                oval(-.008,0.0,.037,.021,.071,.005f,metal)
                for(i in 0..2){
                    filament(14,.0025f){t->pin(-.047+.090*t,-.012-i*.008-.009*sin(t*PI)+.015*t,.077-.003*i)}
                }
                for(s in listOf(-1,1)){
                    val end=pin(.069,s*.020+.020,.068)
                    filament(10,.003f,gold){t->pin(.018+.051*t,.002+.018*t+s*.020*t*t,.068)}
                    stroke(end,pin(.046,.023,.065),.004f,metal)
                }
                for(i in 0..2)jewel(pin(-.031+.013*i,.032+.012*(i%2),.069),5,.006f,.009f)
                jewel(pin(-.027,.005,.078),6,.005f,.009f)
            }
            else->{
                oval(0.0,0.0,.046,.046,.066,.0034f)
                for(i in 0..7){
                    val a=i*PI/4
                    val r=if(i%2==0).071f else .060f
                    leaf(a,.126,r,.0,shape=3)
                    jewel(polar(a,.046f,.071f),4,.010f,.012f,a)
                    leaf(a+PI/8,.104,.044f,.0,.013f,.066f,0)
                }
                jewel(center,16,.019f,.019f)
            }
        }
        16->{
            val count=listOf(4,6,8)[style]
            val turn=if(style==0)PI*.25 else 0.0
            for(i in 0 until count){
                val a=turn+tau*i/count
                val r=if(style==2 && i%2==1).043f else .056f
                val bend=when(style){0->.0;1->.24;else->if(i%2==0)-.11 else .11}
                leaf(a,1.22/count,r,bend,shape=2)
                jewel(polar(a+bend,r,.065f),if(style==0)4 else 8,.0085f,.011f,a)
                filament(5,.0021f){t->polar(a+bend*t*t,.013f+(r-.013f)*t.toFloat(),.074f)}
                if(style==0)filament(1,.0024f){t->
                    polar(a,.056f,.062f)*(1f-t.toFloat())+polar(a+PI/2,.056f,.062f)*t.toFloat()
                }else{
                    filament(10,.0022f){t->polar(a+bend+t*tau/count,.046f-.009f*sin(t*PI).toFloat(),.059f)}
                }
            }
            jewel(center+Point(0f,0f,.003f),count,.018f,.017f,turn)
        }
        17->{
            val loops=style+1
            for(i in 0 until loops){
                val a=.66+i*PI/loops
                val orbit:(Double)->Point={t->
                    val h=t*tau
                    val x=.063f*cos(h).toFloat()
                    val y=(if(style==0).036f else .022f)*sin(h).toFloat()
                    Point(x*cos(a).toFloat()-y*sin(a).toFloat(),hammerFaceLocal.y+x*sin(a).toFloat()+y*cos(a).toFloat(),
                        .062f+.016f*sin(h).toFloat())
                }
                filament(52,if(style==0).0045f else .0027f,if(i==1)metal else light,orbit)
                for(t in listOf(0.0,.5))jewel(orbit(t),8,if(i==0).009f else .006f,.008f,a)
            }
            if(style==0){
                for(i in 0..4)leaf(.98+i*.34,.2,.062f-.008f*kotlin.math.abs(i-2),.19,shape=3)
            }else if(style==2){
                for(i in 0..5)leaf(.66+(i+.5)*PI/3,.12,.046f,0.0,shape=3)
            }
            jewel(center+Point(0f,0f,.006f),10,.016f,.015f)
        }
        18->{
            // The lyre strings bridge the two curved horns. Plumes spread outwards for the finale.
            fun lyre(x:Float,y:Float,z:Float)=Point(x,hammerFaceLocal.y+y,z)
            for(side in listOf(-1,1)){
                filament(28,.005f,metal){t->
                    lyre(side*(.014f+.034f*sin(t*PI*.8).toFloat()),-.034f+.093f*t.toFloat(),.062f)
                }
                jewel(lyre(.034f*side,.059f,.062f),6,.010f,.012f)
                for(i in 0..style){
                    val a=.47-i*.30
                    leaf(if(side>0)a else PI-a,.18,.057f+.008f*style-.004f*i,side*.27,shape=3)
                }
            }
            val half=style+1
            for(i in -half..half){
                val x=.023f*i/half
                filament(1,.0016f){t->lyre(x,-.023f+t.toFloat()*.073f,.076f)}
            }
            for(h in listOf(-.023f,.05f))filament(1,.003f,metal){t->
                lyre((t.toFloat()-.5f)*.085f,h,.074f)
            }
            jewel(center+Point(0f,-.024f,.006f),6,.013f,.014f)
        }
        19->{
            val petals=listOf(5,4,8)[style]
            for(i in 0 until petals){
                val a=PI*.5+tau*i/petals
                val radius=if(style==2 && i%2==1).054f else .065f
                leaf(a,2.61/petals,radius,if(style==1)-.18 else .10,shape=if(style==0)1 else 0)
                leaf(a+PI/petals,2.57/petals,if(style==1).058f else .045f,-.09,.015f,.067f,if(style==1)3 else 0)
                jewel(polar(a,.037f,.072f),5,.005f,.008f,a)
                if(style==2)filament(8,.0018f){t->
                    polar(a-.29+.60*t,.029f+.025f*t.toFloat(),.067f+.009f*sin(t*PI).toFloat())
                }
            }
            rim(.013f,.019f,.080f,.073f,petals*2,gold)
            jewel(center+Point(0f,0f,.005f),petals*2,.015f,.015f)
        }
        13->{
            val count=listOf(6,4,8)[style]
            val turn=if(style==1)PI*.25 else 0.0
            for(i in 0 until count){
                val a=tau*i/count+turn
                val long=style!=2 || i%2==0
                val reach=if(!long).039f else if(style==1).056f else .051f
                leaf(a,1.96/count,reach,0.0,shape=if(style==1)2 else 3)
                jewel(polar(a,reach-.006f,.068f),if(style==1)4 else 6,if(long).0083f else .005f,.009f,a)
            }
            rim(.017f,.0215f,.075f,.071f,count,gold,turn)
            jewel(center,count,.020f,.016f,turn)
        }
        14->{
            val leaves=listOf(5,9,6)[style]
            for(i in 0 until leaves){
                val a=PI*.5+tau*i/leaves
                if(style==2){
                    leaf(a,.111,.062f,0.0,shape=2)
                    for(side in listOf(-1,1))leaf(a,.077,.054f,side*.29,.036f,.059f,3)
                }else{
                    leaf(a,2.66/leaves,if(style==0).055f else .061f,if(style==0).15 else -.25,shape=if(style==0)1 else 0)
                }
                leaf(a+PI/leaves,2.26/leaves,.039f,if(style==1).16 else 0.0,.010f,.070f,0)
            }
            jewel(center,leaves,.014f,.014f)
        }
        15->{
            rim(.017f,.020f,.073f,.074f,36,gold)
            rim(.020f,.021f,.074f,.071f,36,light)
            for(i in 0..11){
                val a=i*PI/6
                if(i%3==0)jewel(polar(a,.018f,.074f),4,.0036f,.003f,a)
                else leaf(a,.052,.018f,0.0,.015f,.069f,2)
                if(style==0)leaf(a,.148,.042f,0.0,shape=2)
                if(style==1 && i%3==0){
                    leaf(a,.132,.057f,.78,shape=3)
                    jewel(polar(a+.78,.057f,.066f),10,.008f,.009f)
                }
            }
            if(style==1)rim(.042f,.045f,.055f,.059f,48,gold)
            if(style==2)for(flip in 0..1)for(i in 0..4){
                val a=.43-i*.18
                leaf(if(flip==0)a else PI-a,.107,.074f-.006f*i,if(flip==0).41 else -.41,shape=3)
            }
            for(a in listOf(.33+style*.52,2.17+style*.67)){
                val tip=polar(a,if(a<2).016f else .012f,.077f)
                gold.triangle(polar(a-PI/2,.0025f,.077f),tip,polar(a+PI/2,.0025f,.077f))
            }
            jewel(center+Point(0f,0f,.006f),8,.005f,.005f)
        }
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
    if (pattern == SWALLOW_SERIES) {
        fun Batch.surface() = SwallowHammerMesh.Surface { a,b,c -> triangle(a,b,c) }
        SwallowHammerMesh(iron.surface(), copper.surface(), face.surface(), leather.surface(),
            thread.surface(), enamel.surface(), batches.getValue(Finish.PLUME).surface()).build(headStyle)
        return batches.filterValues { it.positions.isNotEmpty() }
    }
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
    val turns = if(pattern<16)5+pattern else 10+2*headStyle+pattern%4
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
    val facets = listOf(12, 16, 8, 10, 6, 12, 9, 14, 10, 12, 16, 12, 16, 8, 10, 12, 8, 16, 10, 12, 9, 6, 16, 8,
        9, 6, 16, 8)[pattern]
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
    if(pattern in 20..27){
        repeat(if(pattern>=24)3+headStyle else pattern-18){i->
            val rim=.118f+.0095f*i
            val w=.017f+.0011f*((i+headStyle)%3)
            val stripe=if((i+headStyle)%2==0)enamel else copper
            stripe.handle(Section(rim,w,.021f),Section(rim+.0025f,w+.0008f,.022f),
                Section(rim+.005f,w,.021f),count=facets)
        }
    }

    // The game contact polygon forms the silver face of every model.
    val cheek = listOf(.026f, .025f, .029f)[headStyle]+(if(pattern>=3).004f else 0f)
    val height = listOf(.026f, .0255f, .029f)[headStyle]+(if(pattern>=3).006f else 0f)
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
    when (headStyle + when { pattern>=8->9;pattern>=6->6;pattern>=3->3;else->0 }) {
        9,10,11 -> {
            val r=.032f+headStyle*.002f
            link(copper,sphereRing(.032f,.029f))
            link(iron,sphereRing(.037f,.027f))
            link(iron,sphereRing(.043f,r-.0025f))
            link(copper,sphereRing(.047f,r))
            link(enamel,sphereRing(.051f,r))
            link(copper,sphereRing(.054f,r+.001f))
            link(iron,sphereRing(.060f,.031f))
            link(copper,sphereRing(.064f,.027f))
        }
        6,7,8 -> {
            val tail=if(pattern==6) .073f-headStyle*.004f else .077f-headStyle*.002f
            link(iron,sphereRing(.034f,.027f))
            link(copper,sphereRing(.039f,.030f))
            link(enamel,sphereRing(.043f,.028f))
            link(iron,sphereRing(.048f,.020f))
            link(copper,sphereRing(.052f,.019f))
            link(iron,sphereRing(tail-.008f,.015f))
            link(enamel,sphereRing(tail,.009f))
        }
        3 -> {
            // Sun disc, cut-glass lotus or astrolabe around an exposed luminous drum.
            link(copper,sphereRing(.036f,.030f))
            link(iron,sphereRing(.040f,.032f))
            link(enamel,sphereRing(.048f,.032f))
            link(iron,sphereRing(.053f,.034f))
            link(copper,sphereRing(.057f,.036f))
            link(iron,sphereRing(.067f,.034f))
            link(copper,sphereRing(.072f,.027f))
            link(enamel,sphereRing(.079f,.019f))
            link(enamel,sphereRing(.083f,.007f))
        }
        4 -> {
            link(iron,headRing(.035f,.024f,.025f))
            link(copper,headRing(.041f,.027f,.029f))
            link(enamel,headRing(.046f,.024f,.025f))
            link(iron,headRing(.060f,.018f,.020f))
            link(copper,headRing(.063f,.018f,.020f))
            link(enamel,headRing(.076f,.014f,.017f))
            link(enamel,headRing(.089f,.004f,.005f))
        }
        5 -> {
            link(iron,headRing(.038f,.019f,.021f))
            link(copper,sphereRing(.044f,.022f))
            link(enamel,sphereRing(.050f,.022f))
            link(iron,sphereRing(.056f,.031f))
            link(copper,sphereRing(.059f,.032f))
            link(iron,sphereRing(.067f,.034f))
            link(enamel,sphereRing(.071f,.034f))
            link(copper,sphereRing(.077f,.032f))
            link(iron,sphereRing(.081f,.028f))
            link(copper,sphereRing(.084f,.021f))
            link(enamel,sphereRing(.087f,.016f))
        }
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
    sculptCheeks(copper, iron, enamel, pattern%3, headStyle, cheek)
    when(pattern){
        in 3..5->celestialCrest(copper,iron,enamel,pattern,headStyle)
        6->featherCrest(copper,iron,enamel,headStyle)
        7->chimeCrest(copper,iron,enamel,headStyle)
        in 13..27->journeyCrest(copper,iron,enamel,pattern,headStyle)
        11,12->courtCrest(copper,iron,enamel,batches.getValue(Finish.EMBLEM),(pattern-11)*3+headStyle)
        in 8..10->skyCrest(copper,iron,enamel,batches.getValue(Finish.EMBLEM),pattern,headStyle)
    }
    val crown = y + height
    copper.handle(Section(crown - .0006f, .0154f, .0174f), Section(crown + .001f, .016f, .018f),
        Section(crown + .0032f, .013f, .015f), count = facets)
    iron.handle(Section(crown + .003f, .011f, .013f), Section(crown + .004f, .009f, .011f), count = facets)
    enamel.handle(Section(crown + .0039f, .008f, .009f), Section(crown + .0065f, .005f, .006f),
        count = if (pattern == 1) 6 else 4)
    return batches.filterValues{it.positions.isNotEmpty()}
}
