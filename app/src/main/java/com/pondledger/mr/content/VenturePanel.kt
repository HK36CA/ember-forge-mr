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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val amber get()=ForgeSwatch.MenuGold.color
private val mint get()=ForgeSwatch.FrenzyIce.color
private val ash get()=ForgeSwatch.MenuMuted.color
private val rose get()=ForgeSwatch.FrenzyRose.color

@Composable
private fun Waypoints(g:ForgeGame?) {
    val today=g?.day ?: 0
    Canvas(Modifier.fillMaxWidth().height(31.dp)) {
        val width=size.width/12f
        val y=center.y
        fun at(i:Int)=Offset(width*(i+.5f),y)
        drawLine(ash.copy(alpha=.36f),at(0),at(11),2.dp.toPx())
        if (today>1) drawLine(mint,at(0),at(today-1),2.dp.toPx())
        repeat(12) { i ->
            val gate=i%3==2
            val done=(g?.path?.seals ?: 0) and (1 shl (i/3))!=0
            val color=when {
                i+1==today -> amber
                i<today && gate && !done -> rose
                i<today -> mint
                gate -> amber
                else -> ash
            }
            drawCircle(color,if(gate)7.dp.toPx() else 4.dp.toPx(),at(i))
            if(i+1==today || gate) drawCircle(color,if(i+1==today)13.dp.toPx() else 10.dp.toPx(),
                at(i),style=Stroke(1.5.dp.toPx()))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        districts.forEachIndexed { i,name ->
            Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                StarText("${3*i+1}–${3*i+3}  $name",17,if(i==g?.district) amber else mint,true)
            }
        }
    }
}

@Composable
internal fun VentureLobby(s:ForgeSession) {
    val log=s.account.expeditions
    var tab by remember { mutableIntStateOf(0) }
    SkyPanel {
        Header("十二日远征","存档 ${s.activeSlot+1}    ·    完成 ${log.completed} 次    ·    最多 ${log.bestSeals}/4 关印",s::home)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("选难度","行程与关印","三种结局").forEachIndexed { i,title ->
                Key(title,Modifier.weight(1f),i==tab) { tab=i }
            }
        }
        key(tab) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                if(tab!=2) Waypoints(null)
                when(tab) {
                    0 -> {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            expeditionRanks.forEachIndexed { i,name ->
                                Key("$name  ·  贡额 ${100+45*i}%",Modifier.weight(1f),s.risk==i) { s.riskLevel(i) }
                            }
                        }
                        Caption("每天选路线，完贡过关后挑改造。每三天一关，欠贡与未过关各加一格龙怒，满三格终止。险途和极夜另有地区规则。")
                        StarText("损毁额外 ${s.risk} 至 ${s.risk+3} 签   ·   险路额外 ${s.risk+1} 印章   ·   龙庭回响 ${3+s.risk} 至 ${5+s.risk} 音",16,amber)
                    }
                    1 -> gateTasks.forEachIndexed { i,text ->
                        StarText("第 ${(i+1)*3} 日    ·    ${gateNames[i]}关    $text",17)
                        if(s.risk>0) StarText(districtLaw(i,s.risk)+"，酬金另计",16,amber)
                    }
                    2 -> VoyageEnd.entries.forEach { finish ->
                        val need=when(finish) {
                            VoyageEnd.COMMON -> "平安抵达终点"
                            VoyageEnd.TRADER -> "交付至少四份委托"
                            VoyageEnd.DRAGON -> "集齐四枚关印并回应龙庭三段旋律"
                        }
                        StarText("${finish.title}   ·   ${if(log.seen(finish))"已解锁" else need}",19,if(log.seen(finish))amber else mint,true)
                        Caption(finish.legacy,muted=true)
                    }
                }
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { StarText("每次只能选择一个结局，首次达成解锁永久传承。",16,ash,false,2) }
            Key("出发 · ${expeditionRanks[s.risk]}",current=true) { s.start(12) }
        }
    }
}

@Composable
internal fun CouncilPanel(s:ForgeSession,g:ForgeGame) {
    val road=g.roadPending
    SkyPanel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                StarText(if(road)"第 ${g.day} 日 · ${g.passage.title}" else "炉心改造 · 选一项",27,amber,true)
            Box(Modifier.weight(1f)) {
                StarText(if(road)"龙怒 ${g.anger}/3   ·   关印 ${g.sealCount}/4" else "本次可选 ${g.path.credits} 项",17,mint)
            }
            Key("本局流派") { s.details(Page.PATH) }
            Key("暂停",click=s::pause)
        }
        if(road) {
            Waypoints(g)
            StarText(g.passage.story,17,lines=2)
            if(g.hasLaw) StarText("地区规则 · "+districtLaw(g.district,g.path.level)+"，酬金另计",16,amber)
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                listOf(g.passage.safe,g.passage.hazard).forEachIndexed { i,choice ->
                    val risk=i==1
                    Column(Modifier.weight(1f).fillMaxHeight().background((if(risk)amber else mint).copy(alpha=.08f),
                        RoundedCornerShape(16.dp)).padding(horizontal=12.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        StarText("${if(risk)"险路" else "常路"} · ${choice.label}",21,if(risk)amber else mint,true)
                        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { StarText(choice.text,16,lines=3) }
                        StarText(if(risk)"贡额 +35% · 成功多得 ${g.path.level+1} 枚印章" else "按原额进贡，效果持续一天",16,ash)
                        Key("接受 · ${compactPoints(g.ventureQuota(risk))} 贡值",Modifier.fillMaxWidth(),!risk) { s.takeRoad(risk) }
                    }
                }
            }
            StarText(if(g.gate)"关印条件    ${gateTasks[g.district]}，同时交清贡额" else "本区第 ${(g.district+1)*3} 日    ${gateTasks[g.district]}",17,amber,true)
        } else {
            val options=remember(g.path,g.studies) { g.blueprints() }
            Caption("选定后立刻生效，持续到这份契约结束。相同改造可以叠加到标明的阶数。")
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                options.forEach { plan ->
                    val current=g.path.count(plan)
                    Column(Modifier.weight(1f).fillMaxHeight().background((if(current==0)mint else amber).copy(alpha=.07f),
                        RoundedCornerShape(16.dp)).padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        StarText("${plan.family}    ·    第 ${current+1} / ${plan.cap} 阶",17,mint)
                        StarText(plan.title,23,amber,true)
                        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { StarText(plan.description,17,lines=5) }
                        key(plan,g.path.seed) {
                            Key(if(current>0)"升阶" else "装配",Modifier.fillMaxWidth(),current>0) { s.draft(plan) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                val rolls=g.rerollLimit-g.path.redraws
                Key("换图 · 余 $rolls 次",enabled=rolls>0,click=s::redraw)
                Box(Modifier.weight(1f)) { StarText("可留到下次选料时再打开。",16,ash) }
                Key("先取料") { s.defer(true) }
            }
        }
    }
}

@Composable
internal fun PathPanel(s:ForgeSession) {
    val g=s.game ?: return
    var tab by remember { mutableIntStateOf(0) }
    SkyPanel {
        Header("本局流派","第 ${g.day} 日    ·    已装配 ${g.path.plans.size} 次    ·    剩余 ${g.path.credits} 次改造", s::back)
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            listOf("已装配","全部改造","生效技艺",if(g.voyage)"远征进度" else "契约进度").forEachIndexed { i,title ->
                Key(title,Modifier.weight(1f),tab==i){tab=i}
            }
        }
        key(tab) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                when(tab) {
                    0,1 -> {
                        if(tab==0 && g.path.plans.isEmpty()) Caption("还未装配改造。每日完贡并通过当日关卡，次日选料前会获得三选一。")
                        ForgePlan.entries.filter { tab==1 || g.path.has(it) }.forEach {
                            StarText("${it.family}    ·    ${it.title}    ${g.path.count(it)} / ${it.cap}",18,if(g.path.has(it))amber else mint,true)
                            Caption(it.description,muted=true)
                        }
                    }
                    2 -> {
                        if(g.studies.sum()==0) Caption("这份契约签订时未携带技艺。工会进修会在下一份新契约生效。")
                        CraftStudy.entries.filter { g.studyLevel(it)>0 }.forEach {
                            StarText("${it.title}    ${g.studyLevel(it)} 阶    ·    ${it.effect}",17,mint,false,2)
                        }
                    }
                    else -> {
                        if(g.voyage) {
                            Waypoints(g)
                            g.roadEffect?.let { StarText("今日 · ${it.label}    ${it.text}",18,amber,true) }
                            if(g.hasLaw) StarText("地区规则 · "+districtLaw(g.district,g.path.level)+"，酬金另计",16,amber)
                            gateTasks.forEachIndexed { i,text ->
                                val day=(i+1)*3
                                val state=when {
                                    g.path.seals and (1 shl i)!=0 -> "已获得"
                                    day<g.day -> "未通过"
                                    day==g.day && g.path.proven -> "已交剑"
                                    else -> "第 $day 日"
                                }
                                StarText("$state   ·   ${gateNames[i]}关    $text",17)
                            }
                        }
                        Caption("累计完贡 ${g.clearDays} 天，交付 ${g.commissionsCompleted} 份委托，其中 ${g.rushOrders} 份加急。")
                        Caption("当前剩余 ${g.blanks} 枚剑胚，龙怒 ${g.anger}/3，最长精准 ${g.longestChain} 连。")
                    }
                }
            }
        }
    }
}
