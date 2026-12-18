package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Top view of the target. The centre disc always represents the real 18 mm sweet spot.
 * Off-scale contacts are clamped along their bearing, with exact offsets in the adjoining text. */
@Composable
internal fun ImpactDial(run:DojoRun,modifier:Modifier){
    val tones=ForgeSwatch.FrenzyInk.color
    Box(modifier.clip(RoundedCornerShape(26.dp)).background(tones.copy(alpha=.84f))){
        Canvas(Modifier.fillMaxSize().padding(21.dp)){
            val radius=size.minDimension*.47f
            if(radius<=2f)return@Canvas
            val scale=radius/(3*BladeSpot.RADIUS)
            val edge=radius/3
            val gold=lanternGold
            val ink=seaGlass
            val line=1.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(ink.copy(.23f),tones.copy(.15f)),center,radius),radius)
            for(i in 0..47){
                val a=i*PI/24.0
                val n=Offset(cos(a).toFloat(),sin(a).toFloat())
                val strong=i%4==0
                drawLine((if(strong)gold else ink).copy(if(strong).83f else .40f),
                    center+n*radius,center+n*(radius+if(strong)7*line else 3*line),if(strong)2*line else line)
            }
            drawLine(ink.copy(.35f),center-Offset(radius,0f),center+Offset(radius,0f),line)
            drawLine(ink.copy(.35f),center-Offset(0f,radius),center+Offset(0f,radius),line)
            for(i in 2..3)drawCircle(ink.copy(.37f),edge*i,style=Stroke(line))
            drawCircle(gold.copy(.18f),edge)
            drawCircle(gold,edge,style=Stroke(2*line))
            drawCircle(gold.copy(.4f),edge*.5f,style=Stroke(line))
            drawCircle(gold,2.5f*line)
            run.tail.forEachIndexed{i,p->
                val last=i==run.tail.lastIndex
                val raw=Offset(p.x,p.z)*scale
                val outer=raw.getDistance()>radius
                val mark=center+if(outer)raw*(radius/raw.getDistance()) else raw
                val tint=when{p.center->gold;p.eye->glaze;else->ink}
                if(last){
                    drawCircle(tones,6.5f*line,mark)
                    drawCircle(tint,4.5f*line,mark)
                    drawCircle(warmWhite,9*line,mark,style=Stroke(2*line))
                    if(outer)drawLine(tint,center+raw*(radius*.7f/raw.getDistance()),mark,2*line)
                }else drawCircle(tint.copy(.21f+.5f*(i+1)/run.tail.size),3.4f*line,mark)
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(start=14.dp,top=9.dp)){StarText("远",15,quietBlue)}
        Box(Modifier.align(Alignment.BottomStart).padding(start=14.dp,bottom=9.dp)){StarText("近",15,quietBlue)}
        Box(Modifier.align(Alignment.BottomEnd).padding(end=14.dp,bottom=9.dp)){StarText("18 mm",15,lanternGold,true)}
    }
}

/** Each row shows the actual gap. A central strip is the allowed timing window.
 * Keep the same scale and labels after the final hit for comparison across all six pairs. */
@Composable
internal fun PairChart(run:DojoRun,modifier:Modifier){
    val base=ForgeSwatch.FrenzyInk.color
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(base.copy(.88f))
        .padding(horizontal=14.dp,vertical=8.dp),verticalArrangement=Arrangement.SpaceEvenly){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween) {
            StarText("偏快",15,quietBlue)
            StarText("合拍 ±${run.tolerance} ms",16,lanternGold,true)
            StarText("偏慢",15,quietBlue)
        }
        repeat(6){i->
            val gap=run.splits.getOrNull(i)
            val current=i==run.splits.size
            val good=gap!=null && abs(gap-run.period)<=run.tolerance
            val tint=when{good->lanternGold;gap!=null->bronze;current->seaGlass;else->quietBlue}
            Row(Modifier.weight(1f).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(8.dp)){
                StarText("0${i+1}",16,tint,true)
                Canvas(Modifier.weight(1f).fillMaxHeight()){
                    val unit=1.dp.toPx()
                    val radius=minOf(size.width*.42f,65f*unit)
                    val offset=Offset(radius,0f)
                    val band=offset*.30f
                    val pulse=if(gap!=null)1f else if(current).8f else .35f
                    drawLine(quietBlue.copy(.42f*pulse),center-offset,center+offset,1.8f*unit)
                    drawLine(lanternGold.copy(.24f*pulse),center-band,center+band,9f*unit)
                    val up=Offset(0f,minOf(9f*unit,size.height*.3f))
                    drawLine(lanternGold.copy(.75f*pulse),center-up,center+up,unit)
                    if(gap!=null){
                        val shift=((gap-run.period)*.30f/run.tolerance).coerceIn(-1f,1f)
                        val here=center+offset*shift
                        drawCircle(tint.copy(.14f),10f*unit,here)
                        drawCircle(base,6.5f*unit,here)
                        drawCircle(tint,5.5f*unit,here,style=Stroke(2f*unit))
                        if(good)drawCircle(tint,2.6f*unit,here)
                    }else if(current){
                        for(k in 0..1){
                            val at=center+Offset((k*2-1)*11f*unit,0f)
                            drawCircle(tint,5*unit,at,style=Stroke(1.6f*unit))
                            if(k==0 && run.answering)drawCircle(tint,3f*unit,at)
                        }
                    }
                }
                Box(Modifier.width(85.dp),contentAlignment=Alignment.CenterEnd){
                    val caption=when{
                        gap!=null->if(gap>=60000)"≥ 60 s" else "$gap ms"
                        !current->"—"
                        run.answering->"第二锤"
                        else->"第一锤"
                    }
                    StarText(caption,16,tint,current || good)
                }
            }
        }
    }
}

internal val DojoRun.duetCue get()=when{
    ended -> "十二音合鸣"
    leftNext -> "左手敲左端"
    else -> "右手敲右端"
}

/** Read each row from left to right. A rejected strike leaves its note highlighted. */
@Composable
internal fun DuetChart(s:ForgeSession,run:DojoRun,modifier:Modifier){
    val base=ForgeSwatch.FrenzyInk.color
    fun heading(side:Int):String{
        val left=side==0
        val input=when{
            run.ended -> run.tail.filter{it.left==left}.map{it.label}.distinct().singleOrNull()
            s.rig.enabled && s.rig.bound(side) -> if(left)"左追踪器" else "右追踪器"
            else -> null
        } ?: if(left)"左手" else "右手"
        return input+if(left)" · 左端" else " · 右端"
    }
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(base.copy(.88f))
        .padding(horizontal=16.dp,vertical=12.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            StarText(heading(0),16,if(run.leftNext)lanternGold else seaGlass,true)
            StarText(heading(1),16,if(!run.ended && !run.leftNext)lanternGold else seaGlass,true)
        }
        repeat(run.course.count/2){row->
            Row(Modifier.fillMaxWidth().weight(1f),verticalAlignment=Alignment.CenterVertically){
                repeat(2){side->
                    val note=row*2+side
                    val hit=run.tail.getOrNull(note)
                    val next=note==run.hits
                    val tint=when{
                        next -> lanternGold
                        hit==null -> quietBlue.copy(.56f)
                        hit.center -> seaGlass
                        else -> bronze
                    }
                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=if(side==0)Arrangement.Start else Arrangement.End){
                        Canvas(Modifier.size(24.dp)){
                            val unit=1.dp.toPx()
                            if(next)drawCircle(tint.copy(.2f),11f*unit)
                            drawCircle(tint,if(next)7f*unit else 5f*unit,style=Stroke(if(next)2*unit else 1.5f*unit))
                            if(hit?.center==true || next)drawCircle(tint,2.7f*unit)
                        }
                        Box(Modifier.width(68.dp),contentAlignment=Alignment.Center){
                            StarText(when{
                                next -> "第 ${note+1} 音"
                                hit==null -> "—"
                                else -> "${hit.range} mm"
                            },16,tint,next)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            StarText("圆心 ${run.leftCenters} 次",16,seaGlass,true)
            StarText("圆心 ${run.rightCenters} 次",16,seaGlass,true)
        }
    }
}

internal fun DojoRun.beatText(short:Boolean=false):String{
    val err=delta ?: return "首锤定拍"
    return when {
        matched -> "合拍"
        abs(err)>period*2 -> "重新跟拍"
        err<0 -> if(short)"偏快" else "偏快 ${-err} ms"
        else -> if(short)"偏慢" else "偏慢 $err ms"
    }
}

private val laneNames=listOf("左端","偏左","中间","偏右","右端")

@Composable
internal fun DojoSign(s:ForgeSession){
    val r=s.dojo.run ?: return
    val issue=r.advice
    val last=r.last
    val side=if(!r.duet)s.rig.primary else if(r.leftNext)0 else 1
    val tracker=if(s.rig.enabled && s.rig.bound(side)){
        when{
            !s.rig.profile(side).ready -> "待校准"
            !s.rig.live(side) -> "等待定位"
            side==0 -> "左追踪器"
            else -> "右追踪器"
        }
    }else null
    val tint=when{
        issue!=null -> bronze
        s.spotLocked -> ForgeSwatch.EyeTracked.color
        last?.center==true -> lanternGold
        else -> seaGlass
    }
    val label=when {
        r.duet -> r.duetCue
        issue!=null -> issue.short
        r.answering -> "第二锤"
        r.paired && r.interval!=null -> "${r.interval} ms · "+r.beatText(true)
        r.paired -> "第一锤"
        last==null -> "抬锤试敲"
        r.course==DojoCourse.METER -> r.beatText(true)
        last.center->"命中圆心"
        else->last.offset()
    }
    val count=if(r.paired)"${r.splits.size} / 6 组" else if(r.course==DojoCourse.FREE)"${r.hits} 锤" else "${r.hits} / ${r.course.count}"
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(ForgeSwatch.FrenzyInk.color.copy(.93f))
        .padding(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.SpaceEvenly){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            StarText(label,23,tint,true)
            StarText(count,22,warmWhite,true)
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            StarText(when{
                r.duet->issue?.short ?: if(last==null)"双锤分开，不用赶拍" else "左 ${r.leftHits} 锤   右 ${r.rightHits} 锤"
                r.paired->"目标 ${r.period} ms"
                r.course==DojoCourse.WALK->"下一点 · "+laneNames[r.spot]
                r.course==DojoCourse.METER->"目标 ${r.setup.tempo} BPM"
                else->"圆心 ${r.centers}   连中 ${r.chain}"
            },18,seaGlass)
            StarText(when{
                tracker!=null && !r.duet && s.spotLocked -> "$tracker · 已锁定"
                tracker!=null -> tracker
                r.duet && s.rig.enabled -> "手柄或裸手"
                r.duet->if(issue!=null)"重敲本音" else "连中 ${r.chain}"
                s.spotLocked->"注视已锁定"
                else->last?.label ?: "锤面朝下"
            },17,tint,true)
        }
    }
}
