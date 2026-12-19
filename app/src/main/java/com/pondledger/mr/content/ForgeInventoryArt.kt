package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.pondledger.mr.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private fun fan(x:Int,y:Int,w:Int,h:Int) {
        val rim = listOf(-100 to 0,-88 to 46,-54 to 83,0 to 100,54 to 83,88 to 46,100 to 0)
            .map { (u,v) -> x+w*u/200 to y-h*v/100 }
        for((a,b) in rim.zipWithNext()){
            poly(body,x,y,a.first,a.second,b.first,b.second)
            line(a.first,a.second,b.first,b.second,trim,1.4f)
        }
        for(tip in rim)line(x,y,tip.first,tip.second,trim,1f)
        dot(x,y,1.5f,glow)
    }
    private fun compass(x:Int,y:Int,r:Int) {
        poly(trim,x-r/2,y-r,x+r/2,y-r,x+r,y-r/2,x+r,y+r/2,x+r/2,y+r,x-r/2,y+r,x-r,y+r/2,x-r,y-r/2)
        val d=r-1
        poly(body,x-d/2,y-d,x+d/2,y-d,x+d,y-d/2,x+d,y+d/2,x+d/2,y+d,x-d/2,y+d,x-d,y+d/2,x-d,y-d/2)
        poly(glow,x,y-d,x+1,y-1,x+d,y,x+1,y+1,x,y+d,x-1,y+1,x-d,y,x-1,y-1)
    }
    private fun workshopKit(slot:SkinSlot,variant:Int) {
        val jade=variant==1
        when(slot){
            SkinSlot.BOARD->{
                poly(shade,47,13,193,13,199,20,199,46,192,53,48,53,41,47,41,20)
                bar(47,16,146,34,body)
                line(48,15,192,15,trim,2f)
                for(i in 0..2)line(56,25+i*7,132-i*5,25+i*7,shade)
                if(jade){fan(120,15,59,12);fan(47,15,20,6);fan(193,15,20,6)}
                else{compass(120,12,9);line(42,21,48,15,trim);line(192,15,198,21,trim)}
            }
            SkinSlot.RACK->{
                poly(shade,55,12,185,12,192,36,184,57,57,57,49,36)
                for(i in 0..5){
                    val x=67+i*21
                    poly(body,x-9,21,x+9,21,x+10,43,x+6,49,x-6,49,x-10,43)
                    if(jade)fan(x,25,18,7) else compass(x,23,4)
                    line(x-4,33,x-2,36,trim);line(x+4,33,x+2,36,trim)
                }
                for(y in listOf(17,49))line(54,y,186,y,trim,2f)
                if(jade){fan(120,17,87,15);fan(73,17,36,8);fan(167,17,36,8)}
                else{poly(body,53,15,65,8,175,8,187,15,181,18,59,18);compass(120,13,10)}
            }
            SkinSlot.TRAY->{
                poly(shade,45,23,195,23,209,48,202,54,38,54,31,48)
                for(i in 0..2){
                    val x=67+i*53
                    if(jade)fan(x,28,51,19) else compass(x,21,10)
                    poly(trim,x-19,29,x+19,29,x+23,33,x+25,41,x+19,46,x-20,46,x-25,42,x-23,33)
                    poly(body,x-18,30,x+18,30,x+21,34,x+23,40,x+18,44,x-18,44,x-22,40,x-20,34)
                    poly(shade,x-9,37,x-3,30,x+6,29,x+11,36,x+6,41,x-6,41)
                    line(x-3,30,x+5,30,glow,1.4f)
                }
                line(34,48,206,48,trim,2f)
            }
            else->{
                for(s in listOf(-1,1)){
                    val x=120+s*56
                    if(jade){
                        for(v in listOf(-1,1)){
                            val shoulder=x+v*7
                            line(shoulder,40,x+v*3,47,shade,4f)
                            line(x+v*3,47,x+v*2,52,shade,4f)
                            line(x+v*2,52,x+v*7,60,shade,4f)
                        }
                        line(x-4,50,x+4,50,trim,2f)
                    }else{
                        line(x-13,59,x,41,trim,3f);line(x,41,x+13,59,trim,3f)
                        line(x,55,120+s*22,42,shade,2f)
                    }
                    line(x-12,60,x+12,60,shade,3f)
                }
                poly(shade,41,31,49,29,191,29,199,31,192,41,48,41)
                line(43,31,197,31,trim)
                if(jade){fan(75,40,39,9);fan(165,40,39,9)}
                else{poly(body,47,32,193,32,187,39,53,39);compass(75,35,5);compass(165,35,5)}
                when(slot){
                    SkinSlot.BENCH->{
                        poly(shade,80,10,145,10,154,13,146,17,129,20,123,25,139,28,94,28,102,24,99,20,87,18,73,13)
                        line(79,10,145,10,trim,2f)
                    }
                    SkinSlot.TRIBUTE->{
                        line(120,5,120,29,shade,4f);line(91,10,149,10,trim)
                        for(x in listOf(91,149)){
                            line(x,10,x-8,22,shade,1.5f);line(x,10,x+8,22,shade,1.5f)
                            poly(body,x-10,22,x+10,22,x+5,27,x-5,27)
                        }
                    }
                    SkinSlot.RELIC->{
                        poly(shade,89,29,89,20,97,10,104,6,135,6,144,14,150,29)
                        poly(body,101,29,101,21,109,15,130,15,137,21,137,29)
                        bar(111,23,15,5,glow)
                    }
                    else->Unit
                }
            }
        }
    }
    fun equipment(slot: SkinSlot, variant: Int) {
        if(slot!=SkinSlot.HAMMER && variant!=0){workshopKit(slot,variant);return}
        when (slot) {
            SkinSlot.HAMMER -> Unit // EquipmentPreview draws the mesh portrait.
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
private class BladePlate(private val stage: BladeStage, shape: Int, motif: Int) {
    private val blade = GallerySword.workpiece(stage, shape)
    fun seat(i:Int)=blade.topPoint(-.179f+.063f*i).let{Offset(.235f-it.x,.094f+it.z)}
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
    private fun projected(surface:FurnitureSurface)=Path().apply {
            for (i in surface.triangles.indices step 3) {
                triangle(surface.points[surface.triangles[i]], surface.points[surface.triangles[i+1]],
                    surface.points[surface.triangles[i+2]])
            }
    }
    fun thermalMap(bitmap:android.graphics.Bitmap): (android.graphics.Canvas)->Unit {
        val xy=FloatArray(2*blade.vertices.size)
        val uv=FloatArray(xy.size)
        val coords=blade.heatUvs
        for((i,p) in blade.vertices.withIndex()){
            xy[2*i]=.235f-p.x
            xy[2*i+1]=.094f+p.z
            uv[2*i]=coords[i].first*bitmap.width
            uv[2*i+1]=coords[i].second*bitmap.height
        }
        val triangles=ShortArray(blade.top.size){blade.top[it].toShort()}
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG).apply{
            shader=android.graphics.BitmapShader(bitmap,android.graphics.Shader.TileMode.CLAMP,android.graphics.Shader.TileMode.CLAMP)
            alpha=255-18*stage.ordinal
        }
        return { canvas->canvas.drawVertices(android.graphics.Canvas.VertexMode.TRIANGLES,xy.size,xy,0,uv,0,
            null,0,triangles,0,triangles.size,paint) }
    }
    val fittings = blade.fittings(shape, motif, stage).surfaces.mapValues { projected(it.value) }
    fun seals(code: Int, depth: Int) =
        SealInlay.facets(blade, code, depth).mapValues { projected(it.value) }
}

@Composable
internal fun BladePreview(look: BladeLook?, modifier: Modifier, stage: BladeStage = BladeStage.FINISHED) {
    val revealed = look?.takeUnless { stage == BladeStage.BLANK }
    val colors = revealed?.appearance
    val shape = colors?.shape ?: 0
    val motif = if (stage >= BladeStage.PATTERNED) colors?.motif ?: 0 else 0
    val plate = remember(stage, shape, motif) { BladePlate(stage, shape, motif) }
    val marks = remember(plate, revealed?.sealCode, revealed?.sealStages) {
        if (stage == BladeStage.FINISHED && revealed != null && revealed.sealStages > 0)
            plate.seals(revealed.sealCode, revealed.sealStages)
        else emptyMap()
    }
    val context = LocalContext.current
    val image = if(stage<=BladeStage.EDGED) remember(context) {
        context.assets.open("forge/billet_heat.png").use { android.graphics.BitmapFactory.decodeStream(it) }
    } else null
    val thermal = remember(plate,image) { image?.let(plate::thermalMap) }
    val title = when {
        revealed == null -> "剑胚，尚未定形"
        stage < BladeStage.PATTERNED -> "${revealed.formName}，${stage.title}"
        else -> "${revealed.formName}，${stage.title}，${revealed.styleName}"
    }
    Canvas(modifier.semantics { contentDescription = title }) {
        val scale = min(size.width / .573f, size.height / if(shape==4 || shape>=8).224f else .202f)
        withTransform({
            translate((size.width - .573f * scale) * .5f, (size.height - .188f * scale) * .5f)
            scale(scale, scale, Offset.Zero)
        }) {
            val plain = lerp(rgb(FULLER_STEEL), rgb(POLISHED_EDGE), .5f)
            val body = if (colors == null) plain else lerp(plain, rgb(colors.body), stage.dye)
            val bevel = if (colors == null) rgb(FULLER_STEEL) else lerp(rgb(FULLER_STEEL), rgb(colors.secondary), stage.dye)
            val heat = ForgeSteelHeat.at(stage)
            drawPath(plate.light, lerp(body, rgb(heat.edge), heat.coverage))
            drawPath(plate.dark, lerp(lerp(body, bevel, .46f), rgb(heat.face), heat.coverage))
            if(thermal!=null)drawIntoCanvas{thermal(it.nativeCanvas)}
            for ((role, path) in plate.fittings) {
                val finish = when (role) {
                    HIDE -> colors?.secondary
                    FESTIVAL_ENAMEL -> colors?.body
                    TRIM -> colors?.trim
                    INK, GEM, ENGRAVING -> colors?.glow
                    else -> null
                }
                drawPath(path, if (finish == null) rgb(role) else lerp(rgb(role), rgb(finish), stage.dye))
            }
            for ((role, path) in marks) {
                val gold = role == SealInlay.SILVER && revealed?.masterSeal == true
                drawPath(path, rgb(if (gold) SealInlay.GOLD else role))
            }
            if(stage==BladeStage.FINISHED && revealed!=null && Gem.packed(revealed.inset)){
                for(i in 0..4){
                    val center=plate.seat(i)
                    drawCircle(rgb(0xFFCE59),.014f,center)
                    drawCircle(rgb(0x271731),.012f,center)
                    gemGlyph(Gem.at(revealed.inset,i) ?:continue,center,.011f)
                }
            }
        }
    }
}

// Two pages of hammer thumbnails. The three mesh portraits on the same page can render in parallel.
private val portraits = android.util.LruCache<Int,ImageBitmap>(6)

@Composable
internal fun EquipmentPreview(slot: SkinSlot, finish: ForgeAppearance, variant: Int, modifier: Modifier) {
    if (slot==SkinSlot.HAMMER) {
        key(variant) {
            val portrait by produceState<ImageBitmap?>(portraits.get(variant)) {
                if (value == null) {
                    val rendered = withContext(Dispatchers.Default) { hammerPortrait(variant).asImageBitmap() }
                    portraits.put(variant,rendered)
                    value = rendered
                }
            }
            val ready = portrait
            if (ready == null) Spacer(modifier)
            else Image(ready,HammerCraft[variant].title,modifier)
        }
        return
    }
    Canvas(modifier.semantics { contentDescription = "当前商品外形与配色" }) { Stamp(this, finish).equipment(slot, variant) }
}
