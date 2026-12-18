package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val gold get()=ForgeSwatch.MenuGold.color
private val cream get()=ForgeSwatch.MenuCream.color
private val muted get()=ForgeSwatch.MenuMuted.color
private val inset get()=ForgeSwatch.MenuDark.color

@Composable
private fun Houses(h:RelicHouse,change:(RelicHouse)->Unit){
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.relic_atlas,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        for(r in RelicHouse.entries){
            val current=h==r
            Button(onClick={change(r)},modifier=Modifier.weight(1f),
                colors=ButtonDefaults.buttonColors(containerColor=if(current)gold else ForgeSwatch.MenuButton.color,
                    contentColor=if(current)inset else cream)){
                Canvas(Modifier.size(32.dp)){
                    val art=sheet ?:return@Canvas
                    val i=r.ordinal
                    val w=art.width/3
                    val y=art.height*47/100
                    drawImage(art,srcOffset=IntOffset(i%3*w,if(i<3)0 else y),
                        srcSize=IntSize(w,if(i<3)y else art.height-y),
                        dstSize=IntSize(size.width.toInt(),size.height.toInt()))
                }
                Spacer(Modifier.width(4.dp))
                StarText(r.title,16,if(current)inset else cream,true)
            }
        }
    }
}

@Composable
internal fun RelicPanel(s:ForgeSession){
    val g=s.game
    val book=s.account.album
    val shelf=s.canWorkLoom && g!=null && (g.phase==Phase.GIFT || g.phase==Phase.RELICS)
    var tab by remember{mutableIntStateOf(if(shelf || g==null)1 else 0)}
    GuideFocus(if(tab==0 || tab==2)"resonance" else "relic")
    var selected by remember{mutableStateOf(
        g?.let{run->RelicHouse.entries.firstOrNull{it.rank(run)>0 && run.loom.path(it)==null}
            ?: RelicHouse.entries.maxByOrNull{it.layers(run)}} ?: RelicHouse.FIRE
    )}
    val h=selected
    val tier=if(g==null)0 else h.rank(g)
    val total=if(g==null)0 else h.layers(g)
    val active=RelicBond.entries.filter{g!=null && it.active(g)}
    val ready=s.canWorkLoom && g?.loomReady==true
    SkyPanel{
        Header("六脉熔炉","炉砂 ${g?.loom?.sand ?: 0}    图鉴 ${book.size}/${Relic.entries.size}    分支记录 ${book.peaks.sum()}/36",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("分支调律","图鉴与熔炼","共鸣 ${active.size}/${RelicBond.entries.size}","持有与规则").forEachIndexed{i,t->
                Key(t,Modifier.weight(1f),tab==i){tab=i}
            }
        }
        if(tab<2){
            Houses(h){selected=it}
            val path=g?.loom?.path(h)
            StarText("${h.title}  ·  本局 $total 层  $tier 阶    当下分支 ${path?.title ?: "未选"}    图鉴 ${book.count(h)}/${h.pieces.size}"+
                (if(book.complete(h))"   赠礼返砂" else ""),17,gold,true)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(key(tab,h){rememberScrollState()}),
            verticalArrangement=Arrangement.spacedBy(7.dp)){
            when(tab){
                0->{
                    for(i in 0..1){
                        val p=RelicPath.entries[2*h.ordinal+i]
                        val use=g?.loom?.path(h)==p
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Key((if(use)"已选 · " else "")+p.title,Modifier.width(160.dp),use,
                                enabled=use || ready && tier>0){if(!use)s.selectBranch(p)}
                            Box(Modifier.weight(1f)){StarText(p.lore,17,cream,lines=2)}
                            StarText("最高 ${book.peaks[p.ordinal]} 阶",15,muted)
                        }
                    }
                    StarText("同系 2、4、6 层升阶，各系二选一。选矿前可自由换分支。",16,muted)
                    if(!ready)StarText("从契约选矿页打开遗物册可调律。",16,gold)
                    else if(tier<1)StarText("还差 ${2-total} 层。可在「图鉴与熔炼」直接熔成。",16,gold)
                }
                1->{
                    var focus by remember(h){mutableStateOf(h.pieces.first())}
                    for(line in h.pieces.toList().chunked(4)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            for(r in line)Key((if(book.known(r))"✓ " else "")+r.title+" ×${g?.count(r) ?: 0}",
                                Modifier.weight(1f),focus==r){focus=r}
                            repeat(4-line.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        val cap=if(focus.limit==Int.MAX_VALUE)"" else "上限 ${focus.limit} 层。"
                        Box(Modifier.weight(1f)){StarText(focus.text+cap,16,cream,lines=3)}
                        if(ready){
                            val full=g.count(focus)>=focus.limit
                            Key(if(full)"已满层" else "熔成 · ${RelicLoom.PRICE} 砂",
                                current=true,enabled=!full && g.loom.sand>=RelicLoom.PRICE){s.weave(focus)}
                        }
                        if(shelf){
                            val may=g.lastRefreshDay!=g.day
                            Key(if(may)"重选 · ${h.title}" else "今天已重选",current=true,enabled=may){s.seek(h)}
                        }
                    }
                    StarText(when{
                        shelf->"消耗今日重选次数，前两格优先本系，第三格优先补共鸣。"
                        ready->"完贡、交委托、用作品换遗物各得 1 砂。勾选表示已收录。"
                        else->"选矿时可熔成，赠礼或换遗物时可定向重选。勾选表示已收录。"
                    },15,muted)
                }
                2->{
                    for(b in active+(RelicBond.entries-active.toSet())){
                        val live=b in active
                        val parts=listOf(b.a,b.b).joinToString(" ＋ "){(if((g?.count(it) ?: 0)>0)"✓ " else "")+it.title}
                        StarText((if(live)"已共鸣  " else "")+b.title+"   ·   "+parts,18,if(live)gold else cream,true)
                        StarText(b.effect,16,muted,lines=2)
                    }
                }
                else->{
                    StarText("本契约的炉砂仅本局使用。完贡和交委托在敲钟时各结 1 砂，换遗物即时得 1 砂。",16,gold,lines=2)
                    StarText("任意存档获得的遗物都会入册。每集齐一系获 5 印章，往后选择这系开炉赠礼返 1 砂。",16,muted,lines=2)
                    if(g!=null){
                        if(g.tickets.sum()>0)StarText("幽商签   维持 +${g.tickets[0]}    成功 +${g.tickets[1]}    大成功 +${g.tickets[2]}",16,gold)
                        for(r in RelicHouse.entries){
                            if(r.layers(g)==0)continue
                            StarText("${r.title}    ${r.layers(g)} 层  ·  ${g.loom.path(r)?.title ?: "未选分支"}",18,gold,true)
                            for(piece in r.pieces)if(g.count(piece)>0)
                                StarText("${piece.title} ×${g.count(piece)}   ${piece.text}",16,cream,lines=2)
                        }
                    }
                }
            }
        }
    }
}
