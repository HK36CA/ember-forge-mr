package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val gold get()=ForgeSwatch.MenuGold.color
private val jade get()=ForgeSwatch.FrenzyIce.color
private val silk get()=ForgeSwatch.MenuCream.color
private val card get()=ForgeSwatch.MenuButton.color
private val tile=RoundedCornerShape(15.dp)

@Composable
internal fun CrestButton(atlas:ImageBitmap?,badge:SlotBadge,i:Int,click:()->Unit) {
    Box(Modifier.size(51.dp).clip(tile).clickable(onClick=click)
        .semantics{contentDescription="${i+1} 号 ${badge.title} 详情"}){
        AtlasTile(atlas,badge.icon,Modifier.fillMaxSize())
        if(badge.starred)StarText("★",18,gold,true)
    }
}

private fun timeLabel(time:Long,short:Boolean=false):String {
    if(time==0L)return "时间未记录"
    val format=if(short)"MM/dd HH:mm" else "yyyy-MM-dd HH:mm"
    return SimpleDateFormat(format,Locale.ROOT).format(Date(time))
}

@Composable
internal fun ColumnScope.SlotGrid(s:ForgeSession,selected:Int?,inherit:Boolean,atlas:ImageBitmap?,order:Int,open:(Int)->Unit){
    val slots=s.slots
    val badges=s.badges
    val times=remember(slots){slots.indices.map(s::slotTime)}
    val sorted=remember(order,badges,times){
        when(order){
            1->slots.indices.sortedByDescending{badges[it].starred}
            2->slots.indices.sortedByDescending{times[it]}
            else->slots.indices.toList()
        }.chunked(4)
    }
    for(row in sorted){
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            for(i in row){
                val g=slots[i]
                val b=badges[i]
                val here=i==selected
                val locked=s.isProtectedSlot(i)
                val bad=s.unavailable(i)
                val info=when{
                    bad->"原档已保留"
                    g==null->if(locked)"已保护" else "空档"
                    order==2->timeLabel(times[i],true)
                    inherit->"遗物 ${g.relics.sum()} 层"
                    else->g.contractName
                }
                val label=if(bad)"无法读取" else if(g==null)"" else slotLabel(i,g).substringAfter(" · ")
                val line=when{
                    here && inherit->"来源"
                    here->"当前"
                    else->label
                }+if(locked)" · 锁" else ""
                val bg=when{here->jade.copy(alpha=.24f);b.starred->gold.copy(alpha=.16f);else->card}
                Row(Modifier.fillMaxHeight().weight(1f).clip(tile).background(bg)
                    .clickable{open(i)}.padding(horizontal=7.dp),
                    horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
                    AtlasTile(atlas,b.icon,Modifier.size(46.dp))
                    Column(Modifier.weight(1f)){
                        val number=(i+1).toString().padStart(2,'0')
                        StarText(number+if(b.starred)"★"+b.title else " "+b.title,16,if(b.starred)gold else silk,true)
                        StarText(info,15,if(g==null)silk.copy(alpha=.7f) else jade)
                        if(line.isNotBlank())StarText(line,14,if(here || locked)gold else silk,true)
                    }
                }
            }
        }
    }
    StarText(if(inherit)"点一份契约查看遗物，再选作来源。返回不会改变当前选择。"
        else "点徽记查看进度、改名或切换存档。青色底为当前档，金星标记常用档。",15,silk)
}

@Composable
internal fun SlotDetails(s:ForgeSession,i:Int,inherit:Boolean,atlas:ImageBitmap?,back:()->Unit,use:()->Unit){
    val g=s.slots[i]
    val b=s.badges[i]
    val bad=s.unavailable(i)
    val locked=s.isProtectedSlot(i)
    val here=i==if(inherit)s.inheritanceSource else s.activeSlot
    var edit by remember(i){mutableStateOf(false)}
    if(edit){
        CrestEditor(i,b,atlas,{edit=false}){next->s.setBadge(i,next);edit=false}
        return
    }
    SkyPanel{
        val status=when{
            bad->"读取异常 · 已保留原档"
            g==null->"空档"
            else->"进度保存  "+timeLabel(s.slotTime(i))
        }
        Header("${i+1} 号  "+b.title, status+if(locked)"   ·   防覆盖" else "",back)
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp),
            verticalAlignment=Alignment.CenterVertically){
            val smith=g?.takeIf{it.phase==Phase.FORGE || it.phase==Phase.RELICS}
            Column(Modifier.fillMaxHeight().width(204.dp).background(card,tile).padding(8.dp),
                verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){
                    if(smith!=null)BladePreview(smith.look,Modifier.fillMaxSize(),smith.bladeStage)
                    else AtlasTile(atlas,b.icon,Modifier.fillMaxHeight().aspectRatio(1f))
                }
                StarText(smith?.swordName ?:b.title,17,gold,true)
                if(smith!=null)StarText("${smith.strikes} 锤   ·   ${compactPoints(smith.value)} 剑值",15,jade)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                when{
                    bad->StarText("无法读取该存档。原始进度已保留，不会覆盖。",18,gold,true,2)
                    g==null->{
                        StarText("等待开炉",22,gold,true)
                        StarText(if(inherit)"这里还没有可携带的遗物。"
                            else "使用空档后从主页签订新契约。其他存档的进度会保留。",17,silk,lines=3)
                    }
                    else->{
                        StarText(g.contractName+"   ·   "+slotLabel(i,g).substringAfter(" · "),21,gold,true)
                        StarText(when{
                            g.tournament->"${g.gala.division.title}   ·   ${g.gala.points} 星"
                            g.airborne->"船体 ${g.air.hull} / ${g.air.capacity}"
                            else->"贡额 ${compactPoints(g.tribute)} / ${compactPoints(g.quota)}    龙怒 ${g.anger} / 3"
                        },17,jade,true)
                        StarText("最高剑值 ${compactPoints(g.best)}    ·    累计 ${g.totalStrikes} 锤    精准 ${g.precisionHits}",16)
                        val relics=Relic.entries.filter{g.relics.getOrElse(it.ordinal){0}>0}
                        StarText("遗物 ${relics.size} 种  ·  共 ${g.relics.sum()} 层",16,gold,true)
                        val text=relics.take(5).joinToString("  "){it.title+"×"+g.relics[it.ordinal]}
                        StarText(if(text.isEmpty())"尚未获得遗物" else text+if(relics.size>5)" 等" else "",16,silk,lines=2)
                        val spire=s.account.archive.spire
                        if(spire.live(g))StarText("星渊第 ${spire.run!!.floor+1} 层  ·  已落 ${g.climb!!.n} 锤",16,jade,true)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),
            verticalAlignment=Alignment.CenterVertically){
            if(!inherit && !bad){
                Key("徽记与档名"){edit=true}
                Key(if(b.starred)"取消星标" else "加星标",current=b.starred){s.setBadge(i,b.copy(starred=!b.starred))}
                if(g!=null || locked)Key(if(locked)"解除保护" else "防覆盖",current=locked){s.protectSlot(i,!locked)}
            }else if(inherit)StarText("切换来源后，需重新选择携带的遗物。",16)
            Spacer(Modifier.weight(1f))
            val label=when{
                bad->"已保留"
                inherit->if(here)"当前来源" else "选作来源"
                here->"回到主页"
                g==null->"使用空档"
                else->"切换到此档"
            }
            Key(label,Modifier.width(161.dp),true,!bad && (!inherit || g!=null),use)
        }
    }
}

@Composable
private fun CrestEditor(i:Int,b:SlotBadge,atlas:ImageBitmap?,back:()->Unit,save:(SlotBadge)->Unit){
    var preview by remember(i){mutableStateOf(b)}
    SkyPanel{
        Header("${i+1} 号  "+preview.title,"左侧选徽记，右侧选后两个字",back)
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                for(row in SlotBadge.crests.indices.chunked(4)){
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        for(j in row){
                            val bg=if(preview.icon==j)gold else card
                            Box(Modifier.fillMaxHeight().weight(1f).clip(tile).background(bg)
                                .clickable{preview=preview.copy(icon=j)}
                                .semantics{contentDescription=SlotBadge.crests[j]},contentAlignment=Alignment.Center){
                                AtlasTile(atlas,j,Modifier.fillMaxHeight(.88f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                for(row in SlotBadge.titles.indices.chunked(3)){
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        for(j in row)Key(SlotBadge.titles[j],Modifier.fillMaxHeight().weight(1f),preview.suffix==j){
                            preview=preview.copy(suffix=j)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Key("恢复默认"){preview=SlotBadge.initial(i).copy(starred=b.starred)}
            Box(Modifier.weight(1f)){StarText("只修改此档标记，原有进度和保护状态保留。",16)}
            Key("保存档名",current=true){save(preview)}
        }
    }
}
