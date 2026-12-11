package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Convex moulding in a local XY elevation, or laid flat on a work surface in XZ.
 * Depth denotes the finished front (or top); the stock always extends behind it. */
internal fun FurnitureGeometry.relief(
    outline: List<Pair<Float, Float>>, depth: Float, stock: Float, color: Int,
    horizontal: Boolean = false
) {
    val area = outline.indices.sumOf { i ->
        val a = outline[i]
        val b = outline[(i + 1) % outline.size]
        (a.first * b.second - b.first * a.second).toDouble()
    }
    val polygon = if ((area > 0) == !horizontal) outline else outline.asReversed()
    fun rim(level: Float) = polygon.map { (x, y) ->
        if (horizontal) Point(x, level, y) else Point(x, y, level)
    }
    val face = rim(depth)
    val back = rim(depth - stock)
    val skin = surfaces.getOrPut(color) { FurnitureSurface() }
    skin.face(face)
    skin.face(back.asReversed())
    for (i in face.indices) {
        val j = (i + 1) % face.size
        skin.face(listOf(back[i], back[j], face[j], face[i]))
    }
}

internal fun FurnitureGeometry.cutPanel(
    x: Float, y: Float, front: Float, width: Float, height: Float,
    stock: Float, color: Int, clip: Float, horizontal: Boolean = false
) {
    val u = width * .5f
    val v = height * .5f
    val c = minOf(clip, u * .84f, v * .84f)
    val profile = listOf(
        x-u+c to y-v, x+u-c to y-v, x+u to y-v+c, x+u to y+v-c,
        x+u-c to y+v, x-u+c to y+v, x-u to y+v-c, x-u to y-v+c
    )
    relief(profile, front, stock, color, horizontal)
}

/** Elliptic arch, hoop or wheel rim. Joined runs omit all hidden radial end faces. */
internal fun FurnitureGeometry.arcade(
    x: Float, y: Float, front: Float, rx: Float, ry: Float, width: Float,
    stock: Float, color: Int, segments: Int = 16,
    start: Double = 0.0, end: Double = PI, horizontal: Boolean = false
) {
    val skin = surfaces.getOrPut(color) { FurnitureSurface() }
    fun rim(i: Int): List<Point> {
        val t = start + (end - start) * i / segments
        val c = cos(t).toFloat()
        val s = sin(t).toFloat()
        fun point(offset: Float, level: Float): Point {
            val u = x + (rx - offset) * c
            val v = y + (ry - offset) * s
            return if (horizontal) Point(u, level, v) else Point(u, v, level)
        }
        return listOf(point(0f, front), point(width, front),
            point(width, front - stock), point(0f, front - stock))
    }
    fun quad(points: List<Point>) = skin.face(if (horizontal) points.asReversed() else points)
    var previous = rim(0)
    val partial = end - start < 2.0 * PI - .00001
    if (partial) quad(previous)
    for (i in 1..segments) {
        val next = rim(i)
        for (j in 0..3) {
            val k = (j + 1) % 4
            quad(listOf(previous[j], next[j], next[k], previous[k]))
        }
        previous = next
    }
    if (partial) quad(previous.asReversed())
}

/** Apply an exact quarter-turn to the mesh including its face-local texture coordinates. */
internal fun FurnitureGeometry.wallBay(
    side: Int, x: Float, y: Float, z: Float,
    build: FurnitureGeometry.() -> Unit
) {
    val bay = FurnitureGeometry().apply(build)
    for ((color, surface) in bay.surfaces) {
        val dest = surfaces.getOrPut(color) { FurnitureSurface() }
        val start = dest.points.size
        for (p in surface.points) {
            dest.points += when (side) {
                0 -> Point(x+p.x, y+p.y, z+p.z)
                1 -> Point(x+p.z, y+p.y, z-p.x)
                2 -> Point(x-p.x, y+p.y, z-p.z)
                else -> Point(x-p.z, y+p.y, z+p.x)
            }
        }
        dest.triangles += surface.triangles.map { it + start }
        dest.uvs += surface.uvs
    }
}
