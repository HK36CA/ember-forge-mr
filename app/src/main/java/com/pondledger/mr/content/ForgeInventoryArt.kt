package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.pondledger.mr.*
import kotlin.math.min

private fun rgb(value: Int) = Color(red = (value ushr 16) and 255, green = (value ushr 8) and 255, blue = value and 255)

/** Coordinates are a 240 × 64 elevation of a blade or fitting. Keep its proportions at any panel density. */
private class Stamp(val draw: DrawScope, look: ForgeAppearance) {
    val body = rgb(look.body)
    val shade = rgb(look.secondary)
    val trim = rgb(look.trim)
    val glow = rgb(look.glow)
    val shape = look.shape
    val motif = look.motif
    private val scale = min(draw.size.width / 240f, draw.size.height / 64f)
    private val start = Offset((draw.size.width - 240f * scale) / 2, (draw.size.height - 64f * scale) / 2)
    private fun at(x: Float, y: Float) = start + Offset(x * scale, y * scale)
    fun bar(x: Int, y: Int, w: Int, h: Int, color: Color) =
        draw.drawRect(color, at(x.toFloat(), y.toFloat()), Size(w * scale, h * scale))
    fun line(x: Int, y: Int, u: Int, v: Int, color: Color, width: Float = 2f) =
        draw.drawLine(color, at(x.toFloat(), y.toFloat()), at(u.toFloat(), v.toFloat()), width * scale)
    fun dot(x: Int, y: Int, radius: Float, color: Color) =
        draw.drawCircle(color, radius * scale, at(x.toFloat(), y.toFloat()))
    fun poly(color: Color, vararg vertices: Int) {
        val path = Path()
        for (i in vertices.indices step 2) {
            val pt = at(vertices[i].toFloat(), vertices[i + 1].toFloat())
            if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        draw.drawPath(path, color)
    }
    fun deviceMarks(x: Int, y: Int) {
        when (motif) {
            0 -> { line(x, y-2, x+12, y-2, glow); line(x, y+2, x+12, y+2, glow) }
            1 -> { line(x, y+3, x+5, y-2, glow); line(x+5,y-2,x+10,y+3,glow) }
            2 -> { poly(glow,x,y,x+5,y-3,x+10,y,x+5,y+3); dot(x+5,y,1.1f,shade) }
            else -> { dot(x+2,y,1.55f,glow); dot(x+8,y-2,1.3f,glow); dot(x+11,y+3,1f,glow) }
        }
    }
    fun equipment(slot: SkinSlot, variant: Int) {
        when (slot) {
            SkinSlot.HAMMER -> {
                poly(shade,31,40,143,25,151,32,34,53,26,49)
                for (x in 41..77 step 7) line(x,40-(x-41)/6,x+2,48-(x-41)/6,trim)
                val head = when (variant % 3) {
                    1 -> intArrayOf(129,15,144,6,166,11,181,49,167,58,148,50)
                    2 -> intArrayOf(126,12,155,4,177,27,184,49,161,55,145,37)
                    else -> intArrayOf(127,14,148,6,177,45,157,56)
                }
                poly(body,*head)
                line(132,15,147,9,trim,4f); deviceMarks(146,27)
            }
            SkinSlot.TRAY -> {
                poly(body,45,11,198,11,212,40,33,40); bar(33,40,179,9,shade)
                for (i in 0..2) {
                    poly(shade,48+50*i,16,93+50*i,16,96+50*i,35,43+50*i,35)
                    poly(trim,57+50*i,26,66+50*i,18,77+50*i,24,75+50*i,31,60+50*i,31)
                }
                bar(96,43,45,4,trim); deviceMarks(112,44)
            }
            SkinSlot.BOARD -> {
                bar(55,8,131,46,trim);bar(59,12,123,38,body)
                for (y in listOf(20,29,38)) line(72,y,130,y,shade)
                bar(160,19,7,22,shade);deviceMarks(140,30)
            }
            SkinSlot.RACK -> {
                for (x in listOf(64,173)) { bar(x,10,7,46,shade);bar(x-6,52,19,5,trim) }
                for (y in listOf(18,37)) {
                    bar(60,y,121,5,body)
                    for (x in listOf(77,101,125,149)) line(x,y+4,x+7,y-7,trim,3f)
                }
                deviceMarks(110,39)
            }
            else -> {
                bar(47,32,145,9,body);bar(52,41,7,16,shade);bar(180,41,7,16,shade)
                line(49,33,190,33,trim,2f)
                when (slot) {
                    SkinSlot.BENCH -> {
                        poly(shade,84,11,146,11,153,15,134,20,121,21,119,27,132,30,89,30,98,26,95,21,76,16)
                        line(80,12,144,12,trim)
                    }
                    SkinSlot.TRIBUTE -> {
                        bar(116,7,5,25,shade);line(94,12,144,12,trim)
                        for (x in listOf(94,144)) {line(x,12,x-7,25,shade,1.5f);line(x,12,x+7,25,shade,1.5f);poly(body,x-9,24,x+9,24,x+4,29,x-4,29)}
                    }
                    SkinSlot.RELIC -> {
                        poly(shade,89,31,86,24,92,13,99,8,135,8,145,16,148,31)
                        poly(body,101,31,102,21,110,16,125,16,133,23,133,31)
                        bar(110,24,14,6,glow)
                    }
                    else -> Unit
                }
                deviceMarks(116,37)
            }
        }
    }
}

/** Orthographic projection of the current workpiece, including its actual grooves and fittings. */
private class BladePlate(stage: BladeStage, shape: Int, motif: Int) {
    private val blade = GallerySword.workpiece(stage, shape)
    val light = Path()
    val dark = Path()

    private fun Path.triangle(a: Point, b: Point, c: Point) {
        val winding = (b.x-a.x)*(c.z-a.z) - (b.z-a.z)*(c.x-a.x)
        if (winding == 0f) return
        val second = if (winding > 0f) b else c
        val third = if (winding > 0f) c else b
        moveTo(.235f-a.x, .094f+a.z)
        lineTo(.235f-second.x, .094f+second.z)
        lineTo(.235f-third.x, .094f+third.z)
        close()
    }

    init {
        for (i in blade.top.indices step 3) {
            val a = blade.vertices[blade.top[i]]
            val b = blade.vertices[blade.top[i+1]]
            val c = blade.vertices[blade.top[i+2]]
            val normal = (b-a).cross(c-a)
            val face = if (normal.z * normal.y >= 0f) light else dark
            face.triangle(a,b,c)
        }
    }
    val fittings = blade.fittings(shape, motif, stage).surfaces.mapValues { (_, surface) ->
        Path().apply {
            for (i in surface.triangles.indices step 3) {
                triangle(surface.points[surface.triangles[i]], surface.points[surface.triangles[i+1]],
                    surface.points[surface.triangles[i+2]])
            }
        }
    }
}

@Composable
internal fun BladePreview(look: BladeLook?, modifier: Modifier, stage: BladeStage = BladeStage.FINISHED) {
    val revealed = look?.takeUnless { stage == BladeStage.BLANK }
    val colors = revealed?.appearance
    val shape = colors?.shape ?: 0
    val motif = if (stage >= BladeStage.PATTERNED) colors?.motif ?: 0 else 0
    val plate = remember(stage, shape, motif) { BladePlate(stage, shape, motif) }
    val title = when {
        revealed == null -> "剑胚，尚未定形"
        stage < BladeStage.PATTERNED -> "${revealed.formName}，${stage.title}"
        else -> "${revealed.formName}，${stage.title}，${revealed.styleName}"
    }
    Canvas(modifier.semantics { contentDescription = title }) {
        val scale = min(size.width / .573f, size.height / .188f)
        withTransform({
            translate((size.width - .573f * scale) * .5f, (size.height - .188f * scale) * .5f)
            scale(scale, scale, Offset.Zero)
        }) {
            val plain = lerp(rgb(FULLER_STEEL), rgb(POLISHED_EDGE), .5f)
            val body = if (colors == null) plain else lerp(plain, rgb(colors.body), stage.dye)
            val bevel = if (colors == null) rgb(FULLER_STEEL) else lerp(rgb(FULLER_STEEL), rgb(colors.secondary), stage.dye)
            drawPath(plate.light, body)
            drawPath(plate.dark, lerp(body, bevel, .46f))
            for ((role, path) in plate.fittings) {
                val finish = when (role) {
                    HIDE -> colors?.secondary
                    TRIM -> colors?.trim
                    INK, GEM, ENGRAVING -> colors?.glow
                    else -> null
                }
                drawPath(path, if (finish == null) rgb(role) else lerp(rgb(role), rgb(finish), stage.dye))
            }
        }
    }
}

@Composable
internal fun EquipmentPreview(slot: SkinSlot, finish: ForgeAppearance, variant: Int, modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "当前商品外形与配色" }) { Stamp(this, finish).equipment(slot, variant) }
}
