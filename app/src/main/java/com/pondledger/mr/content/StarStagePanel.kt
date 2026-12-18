package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.delay
import kotlin.math.abs

private val gold get()=ForgeSwatch.MenuGold.color
private val ice get()=ForgeSwatch.FrenzyIce.color
private val violet get()=ForgeSwatch.FrenzyLilac.color
private val cream get()=ForgeSwatch.MenuCream.color
private val ink get()=ForgeSwatch.FrenzyInk.color
private val dim get()=ForgeSwatch.MenuMuted.color

private fun rankText(n: Int)="★".repeat(n)+"☆".repeat(3-n)
private fun gradeInk(m: Char?) = when(m) {
    'P' -> gold
    'T' -> ice
    'E' -> violet
    'M' -> ForgeSwatch.FrenzyRose.color
    else -> dim.copy(alpha=.54f)
}

@Composable
internal fun StarText(line: String, size: Int=17, tint: Color=cream, bold: Boolean=false, lines: Int=1) {
    Text(line,color=tint,maxLines=lines,overflow=TextOverflow.Ellipsis,
        style=PicoTheme.typography.bodyMedium.copy(fontSize=size.sp,lineHeight=(size+5).sp,
            fontWeight=if (bold) FontWeight.Bold else FontWeight.Normal))
}

@Composable
internal fun SkyPanel(body: @Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal=23.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=body)
}

/** The graph runs left to right in time, with the five lanes plotted vertically. */
@Composable
private fun ScorePath(run:StarRun, ghost:String, modifier:Modifier, cursor:Int=run.index) {
    Canvas(modifier.clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha=.7f))) {
        val gap=16.dp.toPx()
        val width=(size.width-2*gap).coerceAtLeast(1f)
        val height=(size.height-2*gap).coerceAtLeast(1f)
        val step=width/(run.notes.length-1)
        fun at(n:Int)=Offset(gap+step*n,gap+(4-run.notes[n].digitToInt())*height/4)
        for(i in 0..4){
            val y=gap+height*i/4
            drawLine(cream.copy(alpha=.09f),Offset(gap,y),Offset(size.width-gap,y),1.dp.toPx())
        }
        for(i in 1..run.notes.lastIndex){
            drawLine(if(i<=cursor)gradeInk(run.marks.getOrNull(i-1)).copy(alpha=.71f) else ice.copy(alpha=.33f),
                at(i-1),at(i),if(i<=cursor)2.4.dp.toPx() else 1.dp.toPx())
        }
        for(i in run.notes.indices){
            val p=at(i)
            if(i<ghost.length){
                drawCircle(gradeInk(ghost[i]),2.4.dp.toPx(),Offset(p.x,size.height-5.dp.toPx()))
            }
            val focus=i==cursor
            if(focus){
                drawLine(gold.copy(alpha=.46f),Offset(p.x,0f),Offset(p.x,size.height),1.dp.toPx())
                drawCircle(gold.copy(alpha=.14f),14.dp.toPx(),p)
                drawCircle(gold,10.dp.toPx(),p,style=Stroke(1.6.dp.toPx()))
            }
            val dot=if(focus) gold else gradeInk(run.marks.getOrNull(i))
            drawCircle(ink,6.dp.toPx(),p)
            drawCircle(dot,if(focus)6.dp.toPx() else 4.dp.toPx(),p)
        }
    }
}

@Composable
internal fun StarLobby(s: ForgeSession) {
    val desk=s.trials
    var settings by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val chart=desk.chosen
    val archive=s.account.archive
    val run=remember(s.today,chart) { StarRun(chart,s.today,false) }
    val best=archive.best(chart,s.today)
    var preview by remember(run,settings) { mutableIntStateOf(-1) }
    val listening=preview>=0
    LaunchedEffect(listening,run,settings,s.academy.open) {
        if (!listening || settings || s.academy.open) return@LaunchedEffect
        for ((i,note) in run.notes.take(8).withIndex()) {
            preview=i
            desk.preview(note.digitToInt())
            delay(chart.interval.toLong())
        }
        preview=-1
    }
    val pending=desk.pending
    SkyPanel {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            StarText("星轨试炼",30,gold,true)
            Box(Modifier.weight(1f)) { StarText("已奏 ${archive.completed} 曲    ·    不消耗契约剑胚",16,dim) }
            Key(if(settings) "返回选曲" else "节拍设置"){settings=!settings}
            Key("回首页",click=s::home)
        }
        if (settings) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                StarText("节拍与落锤",22,ice,true)
                Caption("先敲一锤起拍。看铁砧前的节拍环，在收拢时敲中剑身亮点。练习不计时，打偏了可原地重试。")
                Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Key(if(desk.tickEnabled)"节拍器 · 开" else "节拍器 · 关",current=desk.tickEnabled,click=desk::toggleClick)
                    Key(if(s.rig.enabled)"停用追踪器" else if(s.assistedSwing)"辅助落锤 · 开" else "辅助落锤 · 关",current=s.assistedSwing || s.rig.enabled){if(s.rig.enabled)s.disableTrackers() else s.toggleAssistedSwing()}
                    Key(if(s.sound)"音效 · 开" else "音效 · 关",click=s::toggleSound)
                    Key(if(s.music)"配乐 · 开" else "配乐 · 关",click=s::toggleMusic)
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    StarText("判定补偿  ${desk.timing} ms",19,gold,true)
                    Key("−30",enabled=desk.timing> -120) { desk.adjust(-30) }
                    Key("+30",enabled=desk.timing<120) { desk.adjust(30) }
                    Key("归零") { desk.adjust(-desk.timing) }
                }
                Caption("如果结算总提示偏晚，增加补偿。偏早则减少。辅助落锤可用手柄或捏合选择编号，等锤面接触再计分。")
                Caption("正拍精准 1000 分，精准 700 分，节奏对但位置偏 350 分。平均 320 / 620 / 880 分对应一至三星。")
            }
        } else if (pending!=null) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                StarText("${pending.patternName}   ·   ${if(pending.practice) "练习" else "正式"}暂歇",23,ice,true)
                ScorePath(pending,if(pending.rehearsal) "" else archive.best(pending.chart,pending.day),Modifier.fillMaxWidth().weight(1f))
                Caption(if(confirm) "将清除这次试炼的进度。个人纪录与契约存档都会保留。" else
                    "已奏 ${pending.index} / ${pending.notes.length} 拍    ·    续奏会从下一颗星开始。")
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                if(confirm){
                    Key("保留进度",current=true) { confirm=false }
                    Key("放弃本次演奏"){ desk.clear();confirm=false }
                }else{
                    Key("继续演奏",current=true){s.beginTrial(pending.practice,true)}
                    Key("重新选曲"){confirm=true}
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(18.dp)){
                Column(Modifier.weight(.44f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    StarText("选一条星轨",18,dim,true)
                    StarChart.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            pair.forEach { item ->
                                val rank=trackStars(archive.best(item,s.today))
                                Key(item.title+if(rank>0)"  $rank 星" else "", Modifier.weight(1f),item==chart) { desk.chosen=item }
                            }
                        }
                    }
                }
                Column(Modifier.weight(.56f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    StarText("${run.patternName}   ${rankText(trackStars(best))}",21,gold,true)
                    StarText("${run.notes.length} 拍  ·  每拍 ${chart.interval} ms  ·  最佳 ${trackScore(best)} 分",16,dim)
                    ScorePath(run,best,Modifier.fillMaxWidth().weight(1f),preview.coerceAtLeast(0))
                    StarText(if(listening) "试听 ${preview+1}/8    ·    ${run.notes[preview].digitToInt()+1} 号音区" else chart.subtitle,16,ice)
                    StarText("首星 · ${chart.palette.title} +${chart.award} 金币    二星 · 纪念剑",15,cream,false,2)
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                Box(Modifier.weight(1f)){StarText("第一锤起拍。等白圈收拢再落锤。",16,dim,false,2)}
                Key(if(listening)"停止试听" else if(s.sound)"试听八拍" else "预览八拍",current=listening) { preview=if(listening) -1 else 0 }
                Key("不限时练习"){s.beginTrial(true)}
                Key("正式演奏",current=true){s.beginTrial(false)}
            }
        }
    }
}

/** Same instrument face is shown on the ledger and on the existing hand-height anvil label. */
@Composable
internal fun StarReadout(s: ForgeSession) {
    val desk=s.trials
    val run=desk.run ?: return
    val delta=desk.msToNote
    val waiting=!desk.armed
    val open=run.practice || !waiting && abs(delta+desk.timing)<=run.window
    val perfect=!run.practice && !waiting && abs(delta+desk.timing)<=run.perfect
    val tint=when { s.spotLocked -> ForgeSwatch.EyeTracked.color; perfect -> gold; open -> ice; else -> cream }
    val word=when {
        waiting -> "敲锤起拍"
        run.practice -> "练习"
        perfect -> "正拍"
        open -> "落锤"
        else -> "准备"
    }
    Row(Modifier.fillMaxSize().clip(RoundedCornerShape(17.dp)).background(ink).padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(70.dp)) {
            val r=10.dp.toPx()
            val fraction=(delta.toFloat()/run.span).coerceIn(0f,1f)
            drawCircle(tint, r, style=Stroke(2.dp.toPx()))
            if(!waiting && !run.practice && !s.reducedEffects){
                drawCircle(if (open)gold else ice,r+fraction*21.dp.toPx(),style=Stroke(3.dp.toPx()))
            }
            if(open)drawCircle(tint,6.dp.toPx())
        }
        Column(Modifier.weight(1f)) {
            StarText("$word   ${run.lane+1} 号",24,tint,true)
            Canvas(Modifier.fillMaxWidth().height(24.dp)){
                val step=size.width/5
                drawLine(dim.copy(alpha=.45f),Offset(step*.5f,center.y),Offset(step*4.5f,center.y),2.dp.toPx())
                repeat(5) { i ->
                    val point=Offset(step*(i+.5f),center.y)
                    drawCircle(if(i==run.lane)tint else dim,if(i==run.lane)8.dp.toPx() else 3.dp.toPx(),point)
                }
            }
        }
        val next=run.notes.getOrNull(run.index+1)?.digitToInt()?.plus(1)
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            StarText(if(next==null)"尾拍" else "下个 $next",18,dim,true)
            StarText("${run.chain} 连",21,gold,true)
        }
    }
}

@Composable
internal fun StarPerformance(s: ForgeSession) {
    val desk=s.trials
    val run=desk.run ?: return
    val best=if(run.rehearsal) "" else s.account.archive.best(run.chart,run.day)
    val delta=run.score-trackScore(best.take(run.index))
    SkyPanel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
            StarText(run.chart.title+when { run.rehearsal -> " · 错拍复练"; run.practice -> " · 练习"; else -> "" },26,gold,true)
            StarText("${run.index} / ${run.notes.length} 拍",18,dim)
            Box(Modifier.weight(1f)) { StarText(if(run.practice)"不限时" else "${run.score} 分   ${run.chain} 连",21,ice,true) }
            Key("暂停并存档",click=s::pause)
        }
        ScorePath(run,best,Modifier.fillMaxWidth().weight(1f))
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.dp)) {
            Box(Modifier.weight(1f)) { StarText(desk.hint,19,cream,true,2) }
            if(!run.practice && best.isNotEmpty())StarText("对比最佳  ${if(delta>=0)"+" else ""}$delta",17,if(delta>=0) ice else gold)
        }
        Box(Modifier.fillMaxWidth().height(74.dp)) { StarReadout(s) }
        if(s.assistedSwing) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            repeat(5){ i -> Key("${i+1} 号",Modifier.weight(1f),i==run.lane){ s.playLane(i) } }
        }else StarText(if(s.spotLocked)"已锁定 · 敲中剑身即可精准命中" else "用锤面敲中光环，或先注视锁定再敲中剑身。",16,dim)
    }
}

@Composable
internal fun currentAward(s:ForgeSession):String? {
    val badge=s.achievementNotices.firstOrNull()
    LaunchedEffect(badge,s.academy.open) {
        if (badge!=null && !s.academy.open) {
            delay(2600)
            s.acknowledgeAchievement(badge)
        }
    }
    return badge?.let { "成就点亮 · ${it.title}" }
}

@Composable
internal fun StarRecap(s: ForgeSession) {
    val run=s.trials.run ?: return
    val report=s.trials.result ?: return
    val before=trackScore(report.previous)
    SkyPanel {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.dp)){
            StarText("${run.chart.title} · ${if(run.practice)"练习完成" else "演奏结束"}",27,gold,true)
            if(!run.practice){
                StarText(rankText(run.stars),23,gold)
                StarText("${run.score} 分",24,ice,true)
            }
            Spacer(Modifier.weight(1f))
            StarText(if(run.practice)"已走完 ${run.index} 个落点" else if(run.score>before)"个人新纪录" else "个人最佳  $before",18,dim)
        }
        ScorePath(run,if(run.rehearsal) "" else report.previous,Modifier.fillMaxWidth().weight(1f))
        val missed=run.marks.count{it=='M'}
        val tips=when {
            run.practice -> "总锤数 ${run.strikes}    眼动精准 ${run.eyeHits}    练习不会改变个人纪录"
            run.early>=run.late+3 -> "偏早 ${run.early} 拍，可在节拍设置中减少补偿。"
            run.late>=run.early+3 -> "偏晚 ${run.late} 拍，可在节拍设置中增加补偿。"
            run.canRehearse -> "错拍复练会保留擦边和漏拍前后的落点，可不限时重试。"
            else -> "精准 ${run.marks.count{it=='T' || it=='P'}} 拍    眼动精准 ${run.eyeHits}    最长 ${trackCombo(run.marks)} 连"
        }
        if(!run.practice)StarText("正拍精准 ${run.marks.count{it=='P'}}    精准 ${run.marks.count{it=='T'}}    擦边 ${run.marks.count{it=='E'}}    漏拍 $missed",18,cream,true)
        val unlocked=currentAward(s)
        StarText(unlocked ?: tips,16,if(unlocked==null)dim else ice)
        StarText(report.rewards,18,gold,true,2)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Key("回首页",click=s::home)
            Key("重新选曲",click=s::tracks)
            Spacer(Modifier.weight(1f))
            if(!run.practice && s.account.archive.unlocked(run.chart.ordinal)) {
                val active=s.account.archive.glaze==run.chart.ordinal
                Key(if(active)"星釉已用" else "使用星釉",enabled=!active){ s.wearGlaze(run.chart.ordinal) }
            }
            if(run.canRehearse) Key("错拍复练") { s.beginTrial(true,rehearse=true) }
            Key(if(run.practice)"正式挑战" else "再奏一遍",current=true) { s.beginTrial(false) }
        }
    }
}
