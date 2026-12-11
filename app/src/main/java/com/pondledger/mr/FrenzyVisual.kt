package com.pondledger.mr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pondledger.mr.theme.ForgeSwatch
import kotlin.math.abs
import kotlin.math.sqrt

// Sweep in HSV to retain chroma between primary colours. Interpolating display colours
// through a perceptual colour space produces muted midpoints on this small attachment.
private fun neon(degrees: Float, brightness: Float = 1f): Color {
    val hue = (degrees % 360f + 360f) % 360f
    val base = Color.hsv(hue, .99f, brightness)
    if (hue !in 207f..291f) return base
    // Pure display blue has very low luminance. Lift it towards azure on the way in
    // and violet on the way out while retaining a dark RGB channel.
    val violet = ((hue - 239f) / 8f).coerceIn(0f,1f)
    val lift = ((hue-207f)/12f).coerceIn(0f,1f) * ((291f-hue)/12f).coerceIn(0f,1f)
    return base.copy(red = maxOf(base.red, .69f * sqrt(violet) * lift),
        green = maxOf(base.green, .42f * sqrt(1f-violet) * lift))
}

/** A single measured layout supplies the corona, dark keyline and the illuminated letter face. */
@Composable
private fun NeonLetter(text: String, type: TextStyle, hue: Float, sweep: Float, pulse: Float, glowing: Boolean = true) {
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, text, type) { measurer.measure(text, type, maxLines = 1, softWrap = false) }
    val density = LocalDensity.current
    val width = with(density) { glyph.size.width.toDp() }
    val height = with(density) { glyph.size.height.toDp() }
    Canvas(Modifier.size(width,height)) {
        val dark = ForgeSwatch.FrenzyInk.color
        val base = neon(hue)
        if (glowing) {
            val halo = Shadow(base.copy(alpha = .85f), Offset.Zero, (2.6f + .8f * pulse).dp.toPx())
            drawText(glyph, color = base.copy(alpha = .48f), shadow = halo,
                drawStyle = Stroke((2.35f + .7f * pulse).dp.toPx()))
        }
        drawText(glyph, color = dark, drawStyle = Stroke(1.65.dp.toPx()))
        // The slash of light changes hue inside the ink; even the brightest stop retains saturation.
        val line = size.width.coerceAtLeast(1f)
        val center = sweep.coerceIn(-.55f, 1.55f)
        val brush = Brush.linearGradient(
            colorStops = arrayOf(0f to neon(hue - 9f,.89f), .32f to base, .52f to neon(hue + 31f),
                .68f to base, 1f to neon(hue + 8f,.95f)),
            start = Offset((center - .45f) * line, size.height * .12f),
            end = Offset((center + .48f) * line, size.height * .73f))
        drawText(glyph, brush = brush)
    }
}

private fun edge(left:Float,top:Float,right:Float,bottom:Float,cut:Float) = Path().apply {
    moveTo(left+cut,top);lineTo(right,top);lineTo(right,bottom-cut);lineTo(right-cut,bottom)
    lineTo(left,bottom);lineTo(left,top+cut);close()
}

/** Rendered on both the physical anvil attachment and the ledger. Its only clock is remaining game time. */
@Composable
internal fun FrenzySignal(remainingMs:Int, durationMs:Int, compact:Boolean, type:TextStyle, modifier:Modifier=Modifier,
                          reduced:Boolean=false) {
    if (reduced) {
        val tenths=(remainingMs.coerceAtLeast(0)+99)/100
        Box(modifier.background(ForgeSwatch.FrenzyInk.color),contentAlignment=Alignment.Center) {
            BasicText("入神时刻   ${tenths/10}.${tenths%10} 秒",
                style=type.copy(color=ForgeSwatch.FrenzyPaper.color, fontWeight=FontWeight.Bold,
                    fontSize=if(compact)36.sp else 23.sp,lineHeight=if(compact)44.sp else 28.sp))
        }
        return
    }
    val duration=durationMs.coerceAtLeast(1)
    val sample=remainingMs.coerceIn(0,duration)
    var left by remember(sample,duration){mutableIntStateOf(sample)}
    // Interpolate at most one 100 ms game tick. Removing the sign on pause or expiry cancels its frame clock.
    LaunchedEffect(sample,duration) {
        if(sample<=1)return@LaunchedEffect
        val maxAdvance=minOf(100,sample-1)
        val start=withFrameNanos { it }
        do {
            val advance=withFrameNanos { now -> ((now-start)/1_000_000L).coerceIn(0L,maxAdvance.toLong()).toInt() }
            left=sample-advance
        } while (advance<maxAdvance)
    }
    val elapsed=duration-left
    val progress=left.toFloat()/duration
    val launch=(1f-elapsed/340f).coerceIn(0f,1f)
    val urgent=left<=2000
    val pulse=FrenzyRhythm.pulse(left)
    val phase = (elapsed * .130f) % 360f
    val speed = if (urgent) 760f else 980f
    val sweep = if (urgent) ((duration - 2000) / 980f + (2000 - left) / speed) % 1f else (elapsed / speed) % 1f
    val sweepAcross = sweep * 6f - 1f
    val tenths=(left+99)/100
    val countdown="${tenths/10}.${tenths%10}"
    val paper=ForgeSwatch.FrenzyPaper.color
    val urgentInk=neon(29f + 20f * pulse)
    val rail=ForgeSwatch.FrenzyRail.color
    val bed=ForgeSwatch.FrenzyInk.color
    // These are physical sign letters. The compact attachment has a fixed size in the scene.
    val density=LocalDensity.current
    val titleSize=with(density){(if(compact)52 else 30).dp.toSp()}
    val timeSize=with(density){(if(compact)46 else 32).dp.toSp()}
    val fine=with(density){(if(compact)22 else 15).dp.toSp()}
    val titleLine=with(density){(if(compact)66 else 37).dp.toSp()}
    val timeLine=with(density){(if(compact)62 else 38).dp.toSp()}
    val fineLine=with(density){(if(compact)32 else 18).dp.toSp()}
    val titleType=remember(type,titleSize,titleLine) { type.copy(fontSize=titleSize,lineHeight=titleLine,fontWeight=FontWeight.Black) }
    val timeType=remember(type,timeSize,timeLine) { type.copy(fontSize=timeSize,lineHeight=timeLine,fontWeight=FontWeight.Bold,fontFamily=FontFamily.Monospace) }

    Box(modifier.clearAndSetSemantics {
        contentDescription="狂热入神，免损伤和损毁"
        stateDescription="剩余 ${(sample+999)/1000} 秒"
    }.drawBehind {
        val cut=7.dp.toPx()
        val pad=2.dp.toPx()
        val outline=edge(pad,pad,size.width-pad,size.height-pad,cut)
        drawPath(outline,bed)
        drawPath(outline,Brush.horizontalGradient(listOf(neon(323f+phase),neon(279f+phase),neon(177f+phase))),
            style=Stroke((1.25f+launch*1.25f).dp.toPx()))
        // The inset ten-part track and its moving tip carry timing without a background flash.
        val start=12.dp.toPx()
        val end=size.width-start
        val gap=2.dp.toPx()
        val slant=1.4.dp.toPx()
        val top=size.height-(if(compact)14 else 10).dp.toPx()
        val bottom=size.height-5.dp.toPx()
        val segment=(end-start-gap*9f)/10f
        fun tick(x:Float,amount:Float,color:Color) {
            if(amount<=0f)return
            val inset=minOf(slant,amount*.45f)
            val shape=Path().apply {
                moveTo(x+inset,top);lineTo(x+amount,top);lineTo(x+amount-inset,bottom);lineTo(x,bottom);close()
            }
            drawPath(shape,color)
        }
        repeat(10){i->
            val x=start+i*(segment+gap)
            tick(x,segment,rail)
            val active=(progress*10f-i).coerceIn(0f,1f)
            tick(x,active*segment,if(urgent)urgentInk else neon(i*28f+phase))
        }
        // A coloured charge travels only along the upper edge. The sign bed never flashes.
        val rayX = start + sweep * (end - start)
        val rayLength = (if (compact) 22 else 39).dp.toPx()
        val rayY = pad + 1.dp.toPx()
        val rayStart = maxOf(start,rayX-rayLength)
        if (rayX > rayStart) {
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, neon(phase+159f)), rayStart, rayX),
                Offset(rayStart,rayY), Offset(rayX,rayY), (1.55f+.7f*pulse).dp.toPx())
        }
        // Cool dying sparks at the true end of the ten-part timer.
        val tip = start + (end-start) * progress
        if (pulse > 0f) drawCircle(urgentInk.copy(alpha=.65f*pulse), (1.8f + pulse*.9f).dp.toPx(),
            Offset(tip.coerceIn(start,end), top))
    }) {
        Row(Modifier.fillMaxSize().padding(start=(if(compact)21 else 17).dp,end=(if(compact)20 else 16).dp,
            bottom=(if(compact)11 else 9).dp),verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.graphicsLayer { scaleX=1f+.045f*launch;scaleY=scaleX },
                horizontalArrangement = Arrangement.spacedBy(1.4.dp)) {
                "狂热入神".forEachIndexed { i, character ->
                    val crest = (1f - abs(sweepAcross - i - .5f)).coerceIn(0f,1f)
                    NeonLetter(character.toString(), titleType, 331f + i*73f + phase,
                        sweepAcross-i, maxOf(crest,launch,pulse*.72f))
                }
            }
            if(!compact){
                Spacer(Modifier.width(17.dp))
                Column(verticalArrangement=Arrangement.Center) {
                    BasicText(if(urgent)"即将结束" else "保护已开启",
                        style=type.copy(color=if(urgent)urgentInk else neon(161f),fontSize=fine,lineHeight=fineLine,fontWeight=FontWeight.Bold),
                        maxLines=1,softWrap=false)
                    BasicText("免损伤 · 免损毁",style=type.copy(color=ForgeSwatch.LedgerCoolAsh.color,
                        fontSize=fine,lineHeight=fineLine),maxLines=1,softWrap=false)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.graphicsLayer {
                    scaleX=1f+(if(left<=1000).095f else .06f)*pulse;scaleY=scaleX
                }) {
                    NeonLetter(countdown,timeType, when {
                        left<=1000 -> 15f+pulse*24f
                        urgent -> 32f+pulse*17f
                        else -> 177f
                    }, if(urgent)pulse else .5f, pulse, glowing=urgent)
                }
                Spacer(Modifier.width(4.dp))
                BasicText("秒",style=type.copy(color=paper,fontSize=fine,lineHeight=fineLine,fontWeight=FontWeight.Bold),maxLines=1)
            }
        }
    }
}
