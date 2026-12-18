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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val gold get()=ForgeSwatch.MenuGold.color
private val amber get()=ForgeSwatch.FrenzyAmber.color
private val blue get()=ForgeSwatch.FrenzyIce.color
private val soft get()=ForgeSwatch.MenuMuted.color
private val cream get()=ForgeSwatch.MenuCream.color
private val mint get()=ForgeSwatch.FrenzyMint.color
private val ink get()=ForgeSwatch.MenuDark.color
private val spread get()=Arrangement.spacedBy(8.dp)
private fun medalText(value:Int)=if(value==0)"待启" else "★".repeat(value)

@Composable
internal fun PrismTable(s:ForgeSession) {
    val desk=s.prism
    val run=desk.run
    val plate=run.plate
    val receipt=desk.result
    SkyPanel {
        Header(PrismRoute.label(run.key),"第 ${run.part+1} 道 / 2    ·    本道 ${run.moves.length} 锤    ·    标准 ${plate.par} 锤",s::pause)
        if(receipt!=null) {
            StarText(medalText(run.stars)+"   刻印完成    ${run.count} 锤  /  标准 ${run.par} 锤",24,gold,true)
            BladePreview(PrismRoute.look(run.key),Modifier.fillMaxWidth().height(92.dp))
            val award=if(receipt.dust==0)"已保留最佳星数，本次未重复发奖"
                else "星砂 +${receipt.dust}     金币 +${receipt.coins}     工会印章 +${receipt.stamps}"
            StarText(award,19,mint,true)
            val note=when {
                receipt.trophy!=null -> "已收入藏剑架    ${receipt.trophy}"
                run.hints -> "这次使用过提示。重开整关并在标准锤数内完成，可挑战三星。"
                run.stars<3 -> "整关少用 ${run.count-run.par} 锤且不求助，就能获得三星。"
                else -> "可在五曜刻印的研习页消耗星砂，解锁新的刻印术与秘印。"
            }
            StarText(note,17,cream,lines=2)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=spread) {
                Key("回到巡境",Modifier.weight(1f),click=s::pause)
                Key("重开整关",Modifier.weight(1f),click=desk::again)
                if(run.key%6<5 && desk.book.unlocked(run.key+1))
                    Key("下一关",Modifier.weight(1f),true){s.etch(run.key+1)}
                else if(!PrismRoute.advanced(run.key))
                    Key("挑战大师",Modifier.weight(1f),true){s.etch(run.key+PrismRoute.CHAPTERS)}
            }
        } else {
            val spell=desk.spell
            val guide=when(spell) {
                1 -> "独照 · 只变落点"
                2 -> "定风 · "+plate.rule.law.guide
                3 -> "逆火 · "+plate.rule.law.guide+"，方向相反"
                else -> plate.rule.law.guide
            }
            StarText("$guide    ·    ${if(spell==2)"本锤不移位" else plate.rule.drift}",19,gold,true)
            GlyphRow("目标",plate.target,null,-1)
            GlyphRow("现在",run.code,plate.target,desk.hint)
            if(run.locked) {
                StarText(if(run.solved)"第一道完成。下一道会更换盘面与目标。" else "本道锤数已用尽。可以撤销上一步或重新开始本道。",19,blue,true)
                Row(horizontalArrangement=spread){
                    Key("重开整关",click=desk::again)
                    Key("撤销一锤",click=desk::undo)
                    if(run.solved)Key("进入第二道",current=true,click=desk::advance)
                    else Key("重来本道",current=true,click=desk::retry)
                }
            } else {
                if(s.rig.enabled)StarText("追踪锤  ·  敲击剑面上的星位，注视可锁定目标",18,blue,true)
                else Row(Modifier.fillMaxWidth(),horizontalArrangement=spread,verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.width(59.dp)){StarText("辅锤",18,soft,true)}
                    repeat(5) { lane->
                        val n=lane+1
                        Key(if(desk.hint==lane)"$n · 提示" else n.toString(),Modifier.weight(1f),desk.hint==lane) { s.etchLane(lane) }
                    }
                }
                val hint=when {
                    s.spotLocked -> "已锁定绿色星位，现在敲击剑面即可。"
                    desk.hint== -2 -> "剩余锤数不足以用普通锤法完成，试试撤销几锤、使用刻印术或重来本道。"
                    desk.hint>=0 -> "推荐落在第 ${desk.hint+1} 格。已使用提示，本轮最高两星。"
                    s.rig.enabled && run.count==0 -> "空 → 日 → 月 → 空     从剑尖到握柄依次为 1 至 5 号位。"
                    run.count==0 -> "空 → 日 → 月 → 空     从剑尖到握柄敲 1 至 5 号位，或点数字让辅锤落下。"
                    else -> "空 → 日 → 月 → 空     本道还可敲 ${plate.par+6-run.moves.length} 锤。绿色对勾代表已对齐。"
                }
                StarText(hint,16,if(s.spotLocked)mint else cream,lines=2)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=spread) {
                    Key("撤销",Modifier.weight(1f),enabled=run.moves.isNotEmpty(),click=desk::undo)
                    Key("重来",Modifier.weight(1f),enabled=run.moves.isNotEmpty(),click=desk::retry)
                    Key(if(run.hints)"提示" else "提示 ≤2星",Modifier.weight(1.28f),desk.hint>=0,click=desk::help)
                    for(i in 1..3) {
                        val skill=PrismSkill.entries[(i-1)*4]
                        val left=desk.book.rank(skill)-run.used(i)
                        if(desk.book.rank(skill)>0)Key("${skill.title} ${left.coerceAtLeast(0)}",Modifier.weight(1.12f),
                            i==spell,left>0 && (i!=2 || plate.rule.wind!=0)){desk.arm(i)}
                    }
                }
            }
        }
    }
}

@Composable
internal fun PrismLobby(s:ForgeSession) {
    val desk=s.prism
    val book=desk.book
    var tab by remember { mutableIntStateOf(0) }
    SkyPanel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=spread,verticalAlignment=Alignment.CenterVertically) {
            StarText("五曜刻印",27,gold,true)
            StarText("星砂 ${book.dust}   ·   ${book.stars} / 108 星",17,blue)
            Spacer(Modifier.weight(1f))
            listOf("巡境","研习","说明").forEachIndexed { n,label->
                Key(label,current=tab==n){tab=n}
            }
            Key("返回",click=s::back)
        }
        key(tab) {
            when(tab) {
                0 -> Chapters(s)
                1 -> School(desk)
                else -> Instructions()
            }
        }
    }
}

@Composable
private fun ColumnScope.Chapters(s:ForgeSession) {
    val desk=s.prism
    val book=desk.book
    val selected=desk.key
    val advanced=PrismRoute.advanced(selected)
    val world=PrismRoute.world(selected)
    val offset=if(advanced)PrismRoute.CHAPTERS else 0
    Row(Modifier.fillMaxWidth(),horizontalArrangement=spread) {
        PrismRoute.skies.forEachIndexed { i,scene ->
            val first=offset+i*6
            val score=book.medals.subList(first,first+6).sum()
            Key("${scene.title}  $score/18",Modifier.weight(1f),i==world) {
                val next=(first..first+5).firstOrNull { book.unlocked(it) && book.medals[it]==0 }
                desk.select(next ?: first)
            }
        }
        Key(if(advanced)"大师 → 普通" else "普通 → 大师") {
            desk.select(selected%PrismRoute.CHAPTERS+if(advanced)0 else PrismRoute.CHAPTERS)
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(15.dp)) {
        Column(Modifier.weight(1.15f).verticalScroll(rememberScrollState()),verticalArrangement=spread) {
            repeat(3) { r->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=spread) {
                    repeat(2) { c->
                        val k=offset+world*6+r*2+c
                        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                            Key("${PrismRoute.section(k)}  ${PrismRoute.title(k)}",Modifier.fillMaxWidth(),selected==k){desk.select(k)}
                            val text=when{
                                !book.unlocked(k)->"未开启"
                                k in book.attempts ->"续刻 · ${book.attempts.getValue(k).part+1}/2"
                                else -> medalText(book.medals[k])
                            }
                            StarText(text,15,if(k in book.attempts)blue else if(book.medals[k]>0)gold else soft)
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            val run=book.attempts[selected] ?: PrismRun(selected)
            StarText(PrismRoute.label(selected)+"   ·   "+medalText(book.medals[selected]),20,gold,true)
            BladePreview(PrismRoute.look(selected),Modifier.fillMaxWidth().height(58.dp))
            StarText("第 ${run.part+1} 道    ${run.plate.rule.law.guide}",17,cream,lines=2)
            StarText("两道合计 ${run.par} 锤以内，不用提示得三星",16,blue,lines=2)
            val open=book.unlocked(selected)
            val label=when {
                !open -> if(advanced)"先通过同名普通关" else "先通过上一关"
                selected in book.attempts -> "继续刻印"
                book.medals[selected]>0 -> "再次挑战"
                else -> "开始刻印"
            }
            Key(label,Modifier.fillMaxWidth(),open,open) { s.etch(selected) }
        }
    }
    val scene=if(s.immersive)"随关卡临时换景" else "保持 MR 透视"
    StarText("$scene   ·   各关独立保存   ·   每境第六关送纪念器   ·   每颗新星得 1 星砂",16,soft)
}

@Composable
private fun ColumnScope.School(desk:PrismDesk) {
    val book=desk.book
    var id by remember { mutableIntStateOf(PrismRoute.world(desk.key)*4) }
    var confirming by remember { mutableStateOf(false) }
    val skill=PrismSkill.entries[id]
    val grade=book.rank(skill)
    val ready=book.ready(skill)
    val cost=book.price(skill)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=spread) {
        PrismRoute.skies.forEachIndexed { i,stage->
            Key(stage.title,Modifier.weight(1f),skill.family==i){id=i*4;confirming=false}
        }
        Key("返还星砂",enabled=book.ranks.any{it>0}){confirming=true}
    }
    if(confirming){
        StarText("重置全部技艺，收回 ${book.stars-book.dust} 颗星砂？",22,gold,true)
        Caption("已签的契约仍会使用原来的秘印。各关星数、奖励和未完成的盘面都会保留。")
        Row(horizontalArrangement=spread){
            Key("保留当前分配"){confirming=false}
            Key("全部返还"){desk.refund();confirming=false}
        }
        return
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(15.dp)) {
        Column(Modifier.weight(.9f).verticalScroll(rememberScrollState()),verticalArrangement=spread) {
            repeat(4){n->
                val k=PrismSkill.entries[skill.family*4+n]
                val kind=if(k.technique)"刻印术" else "秘印"
                val level=if(book.ready(k))"${book.rank(k)}/3" else "未开启"
                Key("$kind  ·  ${k.title}    $level",Modifier.fillMaxWidth(),k==skill) {id=k.ordinal}
            }
        }
        Column(Modifier.weight(1.4f).verticalScroll(rememberScrollState()),verticalArrangement=spread) {
            StarText("${skill.title}    $grade / 3 阶",22,gold,true)
            StarText(skill.effect,18,cream,lines=3)
            val label=when {
                !ready -> "先通过本境普通第 ${skill.chapter} 关"
                grade>=3 -> "已满阶"
                else -> "研习  ·  $cost 星砂"
            }
            Key(label,Modifier.fillMaxWidth(),ready && grade<3 && cost<=book.dust,
                ready && grade<3 && cost<=book.dust) { desk.study(skill) }
            val worn=book.equipped==skill
            if(!skill.technique)Key(if(worn)"取下秘印" else "佩戴这枚秘印",Modifier.fillMaxWidth(),worn,grade>0){
                desk.equip(if(worn)null else skill)
            }
        }
    }
    StarText("下份契约 · ${book.seal.title}    秘印只能佩戴一种，刻印术可同时使用。",17,blue)
}

@Composable
private fun ColumnScope.Instructions() {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=spread) {
        StarText("把剑面五格变成目标图案",22,gold,true)
        GlyphRow("示意",PrismCells.pack(listOf(0,1,2,1,0)),null,-1)
        Caption("从剑尖到握柄依次为 1 至 5。每前进一步，空环变金日，金日变蓝月，蓝月变回空环。倒退按反方向变化。")
        Caption("看板会标明一锤影响哪些格子。越过两端的连带效果忽略。遇到风向，先改变图案，再按箭头整体循环移位。")
        Caption("举起手中的锤子敲对应的格子。也可以看稳一个星位，出现绿色光环后，敲中剑面任意位置。")
        Caption("连接追踪器时请直接敲星位。未连接时，手柄或裸手能点数字键使用辅锤。启用辅助落锤时还能指向星位扣扳机或捏合。")
        Caption("每关两道，随时返回会自动保存。点亮提示后本轮最高两星。撤销会退还这一锤使用的刻印术。")
        Caption("通关得一星，总锤数不超过标准加三得两星。达到标准且不用提示得三星。每颗新星奖励星砂与金币，首次三星再得工会印章。")
    }
}

@Composable
private fun GlyphRow(label:String,code:Int,compare:Int?,special:Int) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=spread,verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.width(59.dp)){StarText(label,18,soft,true)}
        for(i in 0..4) {
            val n=PrismCells.at(code,i)
            val match=compare!=null && n==PrismCells.at(compare,i)
            val background=when {
                i==special -> ForgeSwatch.FrenzyLilac.color.copy(alpha=.22f)
                match -> mint.copy(alpha=.13f)
                else -> ink
            }
            Row(Modifier.weight(1f).height(43.dp).background(background,RoundedCornerShape(10.dp)),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterHorizontally)) {
                val tint=when(n){1->amber;2->blue;else->soft}
                val cut=ink
                Canvas(Modifier.size(29.dp)) {
                    val r=size.minDimension*.45f
                    when(n){
                        0 -> drawCircle(tint,r,style=Stroke(2.dp.toPx()))
                        1 -> {
                            drawCircle(tint,r*.62f)
                            repeat(8){k->
                                val a=PI*k/4
                                val d=Offset(cos(a).toFloat(),sin(a).toFloat())*r
                                drawLine(tint,center+d*.74f,center+d,2.dp.toPx())
                            }
                        }
                        else -> {
                            drawCircle(tint,r)
                            drawCircle(cut,r*.82f,center+Offset(.35f*r,-.16f*r))
                        }
                    }
                }
                StarText(PrismCells.name(n),19,tint,true)
                if(match)StarText("✓",15,mint)
            }
        }
    }
}
