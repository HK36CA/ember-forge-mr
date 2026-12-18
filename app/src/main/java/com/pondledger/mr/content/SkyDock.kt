package com.pondledger.mr.content

import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val honey get()=ForgeSwatch.MenuGold.color
private val aqua get()=ForgeSwatch.FrenzyIce.color
private val cloud get()=ForgeSwatch.MenuCream.color
private val deep get()=ForgeSwatch.MenuDark.color
private val seas=listOf("丹枫港湾","翠瀑群岛","星河上苑")

@Composable
private fun RowScope.SkyArt(n:Int,text:String,sub:String){
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.sky_triptych,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    Box(Modifier.width(222.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(deep)){
        Canvas(Modifier.fillMaxSize()){
            val art=sheet ?:return@Canvas
            val w=art.width/3
            val ratio=maxOf(size.width/w,size.height/art.height)
            val h=(size.height/ratio).toInt().coerceIn(1,art.height)
            val dx=(size.width/ratio).toInt().coerceIn(1,w)
            drawImage(art,srcOffset=IntOffset(n*w+(w-dx)/2,(art.height-h)/2),srcSize=IntSize(dx,h),
                dstSize=IntSize(size.width.toInt(),size.height.toInt()))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent,deep.copy(alpha=.96f)),startY=size.height*.54f))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)){
            StarText(text,23,cloud,true)
            StarText(sub,16,honey,true)
        }
    }
}

@Composable
internal fun SkyDock(s:ForgeSession){
    val log=s.account.sky
    var tab by remember{mutableIntStateOf(0)}
    var fleet by remember{mutableStateOf(SkyFleet.SUN)}
    var topic by remember{mutableStateOf(SkyStudy.FRAME)}
    var zone by remember{mutableIntStateOf(0)}
    SkyPanel{
        Header("九港云舟","航星 ${log.stars}/54    可用 ${log.available}    最高 ${log.best} 分    通航 ${log.crowns} 次",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("选船起航","船坞研习","航路图鉴","运货规则").forEachIndexed{i,t->
                Key(t,Modifier.weight(1f),i==tab){tab=i}
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            if(tab==2)SkyArt(zone,seas[zone],"第 ${zone*3+1} 至 ${zone*3+3} 港")
            else SkyArt(fleet.ordinal,fleet.title,if(log.cleared(fleet))"已完成航程" else "三段云海 · 九次靠港")
            Column(Modifier.weight(1f).verticalScroll(key(tab){rememberScrollState()}),verticalArrangement=Arrangement.spacedBy(8.dp)){
                when(tab){
                    0->{
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            for(v in SkyFleet.entries)Key(v.title,Modifier.weight(1f),v==fleet){fleet=v}
                        }
                        val plan=log.launch(fleet,0)
                        val open=fleet.stars<=log.stars
                        StarText("船体 ${fleet.hull+log.ranks[0]}    铆钉 ${fleet.rivets+log.ranks[1]}    炉砂 ${plan.boost(SkyStudy.BUNKER)}",19,aqua,true)
                        StarText(fleet.lore,17,cloud,lines=2)
                        StarText("按货单锻造并装船。船体不能归零，最终港必须装满。",16,honey,lines=2)
                        Key(if(open)"从存档 ${s.activeSlot+1} 起航" else "累计 ${fleet.stars} 航星后解锁",
                            Modifier.fillMaxWidth(),current=open,enabled=open){s.setSail(fleet)}
                        Key("返回主菜单选存档",Modifier.fillMaxWidth(),click=s::back)
                    }
                    1->{
                        for(row in SkyStudy.entries.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            for(t in row)Key(t.title+" ${log.ranks[t.ordinal]}/2",Modifier.weight(1f),topic==t){topic=t}
                        }
                        StarText(topic.text,18,cloud,lines=2)
                        val cost=log.price(topic)
                        Key(if(cost==null)"已满阶" else "研习 · $cost 航星",Modifier.fillMaxWidth(),
                            current=true,enabled=cost!=null && cost<=log.available){s.skyStudy(topic)}
                        StarText("每港只计最高星级。研习下次起航生效，不影响船只解锁。",16,honey,lines=2)
                    }
                    2->{
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            seas.forEachIndexed{i,t->Key(t,Modifier.weight(1f),i==zone){zone=i}}
                        }
                        for(i in 6*zone..6*zone+5){
                            val p=harbors[i]
                            StarText("${i/2+1}  ${p.name}   ${p.manifest}    ${p.law.title}     ${log.records[i]}/3 星",17,
                                if(log.records[i]==3)honey else cloud)
                        }
                    }
                    else->SkyRules()
                }
            }
        }
    }
}

@Composable
private fun SkyRules(){
    val notes=listOf(
        "航行九站，每站选一座港。缺一格掉 1 船体，险港缺货时再掉 1 点。末站无论船体多少都要满载。",
        "首锤后可装一格同矿货。精准三次或打满五锤再加一格，第六锤再加一格。",
        "符合本港偏好，多补一格任意货，优先补最大缺口。每件作品在贡台装船一次，数值高不会直接通关。",
        "普通站两胚，逢第三站三胚。装满可提前离港，或用余胚换遗物、卖钱、收藏。灯愿里的进贡在这里改为装船。",
        "装满得三星，差一格得两星，其余有货得一星。铆钉用于本次航行，每站选港前只能修船或装配一次。",
        "铆钉与船件随航程重置。图鉴、研习、金币、藏品与通航记录永久保存。")
    notes.forEachIndexed{i,line->StarText(line,16,if(i%2==0)honey else cloud,lines=4)}
}

@Composable
internal fun SkyChoice(s:ForgeSession,g:ForgeGame){
    val a=g.air
    val area=(g.day-1)/3
    var tab by remember(g.day){mutableIntStateOf(0)}
    SkyPanel{
        Header("第 ${g.day}/9 港","船体 ${a.hull}/${a.capacity}    铆钉 ${a.bolts}    ${g.airBlanks} 枚剑胚    航分 ${a.score}",s::pause)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("选择港口",if(a.worked)"本站已整备" else "整备与修船","已装船件 ${a.kit.sum()}","运货规则").forEachIndexed{i,t->
                Key(t,Modifier.weight(1f),tab==i){tab=i}
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            SkyArt(area,seas[area],"${a.vessel.title}  ·  满载 ${a.seals} 次")
            Column(Modifier.weight(1f).verticalScroll(key(tab){rememberScrollState()}),
                verticalArrangement=Arrangement.spacedBy(7.dp)){
                when(tab){
                    0->{
                        for(i in 0..1){
                            val index=(g.day-1)*2+i
                            val port=harbors[index]
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                Key((if(i==0)"顺风 · " else "险港 · ")+port.name,Modifier.width(194.dp),i==0){s.arrive(i)}
                                StarText(port.manifest+"     记录 ${s.account.sky.records[index]} 星",17,honey,true)
                            }
                            StarText(port.tale,16,cloud)
                            StarText("${port.law.tip}时额外补货   ·   满载 +${(if(i==0)3 else if(a.ship==2)7 else 5)+a.level(ShipKit.WIND)} 铆钉",16,aqua)
                        }
                        StarText(if(g.day==9)"最后一站须满载。先整备，再选港口。" else "选港前可整备一次。险港酬金翻倍，缺货多受 1 点伤害。",16,honey,lines=2)
                    }
                    1->{
                        if(a.worked){
                            StarText(g.last,19,honey,true,2)
                            Key("返回选择港口",Modifier.fillMaxWidth(),true){tab=0}
                        }else{
                            for(p in a.options())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                                Key("${p.title}  ·  ${p.price} 钉",Modifier.width(178.dp),enabled=a.bolts>=p.price){s.refit(p)}
                                StarText(p.lore+"  ${a.level(p)}→${a.level(p)+1} 阶",16,cloud,lines=2)
                            }
                            Key("修复 2 点船体  ·  ${a.repairCost} 铆钉",Modifier.fillMaxWidth(),enabled=a.bolts>=a.repairCost && a.hull<a.capacity){s.refit(null)}
                            StarText("每站一次，装配或修船二选一。铆钉可以留到后面。",16,honey)
                        }
                    }
                    2->{
                        StarText(a.vessel.lore,17,aqua,lines=2)
                        for(p in ShipKit.entries)if(a.level(p)>0)
                            StarText("${p.title}  ${a.level(p)} 阶  ·  每阶${p.lore}",17,cloud,lines=2)
                        if(a.kit.sum()==0)StarText("在「整备与修船」中安装船件，效果持续到航程结束。",16,honey,lines=2)
                        if(g.day>1)StarText("上一站 · ${g.last}",16,honey,lines=3)
                    }
                    else->SkyRules()
                }
            }
        }
    }
}

@Composable
internal fun SkyEnding(s:ForgeSession,g:ForgeGame){
    val a=g.air
    val arrived=g.phase==Phase.WON
    SkyPanel{
        Header(if(arrived)"抵达天际" else "暂别云海","航分 ${a.score}   ·   纪录 ${s.account.sky.best}   ·   总航星 ${s.account.sky.stars}/54",s::home)
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp)){
            SkyArt(a.ship,a.vessel.title,"满载 ${a.seals} 港 · 险港 ${a.storm}")
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(11.dp)){
                StarText(if(arrived)a.vessel.ending else g.last,20,honey,true,3)
                StarText("航行 ${g.day} 站    装配 ${a.kit.sum()} 次    剩余船体 ${a.hull}",18)
                StarText("一路经过",16,aqua,true)
                repeat((g.day+2)/3){k->
                    StarText((k*3 until minOf(g.day,k*3+3)).joinToString("  →  "){i->
                        harbors[2*i+((a.routes ushr i) and 1)].name
                    },17,cloud)
                }
                StarText(if(arrived)"通航奖励 6 枚印章已入账。" else "本次点亮的航星已保留，可到船坞研习。",16,honey)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Key("进入船坞",Modifier.weight(1f),true){s.details(Page.SKY)}
                    Key("主菜单",Modifier.weight(1f),click=s::home)
                }
            }
        }
    }
}
