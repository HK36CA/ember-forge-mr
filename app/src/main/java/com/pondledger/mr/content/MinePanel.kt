package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val honey get()=ForgeSwatch.MenuGold.color
private val blue get()=ForgeSwatch.FrenzyIce.color
private val pearl get()=ForgeSwatch.MenuCream.color
private val pad get()=ForgeSwatch.MenuButton.color
private val tile=RoundedCornerShape(14.dp)

@Composable
internal fun mineralAtlas():ImageBitmap?{
    val assets=LocalContext.current.assets
    val image by produceState<ImageBitmap?>(null,assets){
        value=withContext(Dispatchers.IO){
            assets.open("forge/mineral_cuts.png").use{
                BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
            }
        }
    }
    return image
}

@Composable
internal fun MineralIcon(image:ImageBitmap?,k:Mineral,modifier:Modifier){
    Canvas(modifier.clip(tile).background(pad)){
        if(image==null)return@Canvas
        val w=image.width/4
        val h=image.height/3
        drawImage(image,IntOffset(k.ordinal%4*w+4,k.family*h+4),IntSize(w-8,h-8),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun MinePanel(s:ForgeSession){
    val b=s.account.archive.mine
    var pick by remember{mutableStateOf(b.request ?: Mineral.OBSIDIAN)}
    var map by remember{mutableStateOf(false)}
    val atlas=mineralAtlas()
    SkyPanel{
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                StarText("十二奇矿    ·    ${b.sand} 晶砂",23,honey,true)
                StarText("鉴定 ${b.stars}/36 星    研习 ${b.ranks.sum()}/36 阶    勘矿 ${MineTrail.entries.count(b::complete)}/6",16)
            }
            Key("配矿",current=!map){map=false}
            Key("勘矿路线",current=map){map=true}
            Key("返回",click=s::back)
        }
        if(map)MineTrails(s,b,atlas){pick=it;map=false}
        else Samples(s,b,atlas,pick){pick=it}
    }
}

@Composable
private fun ColumnScope.Samples(s:ForgeSession,b:MineralBook,image:ImageBitmap?,k:Mineral,pick:(Mineral)->Unit){
    val level=b.rank(k)
    val price=b.price(k)
    val wearing=b.rack[k.family]==k.ordinal
    val current=b.sample(k.family).type
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Ore.entries.forEachIndexed{i,ore->
            val rock=b.sample(i).type
            Key("${ore.title}  ·  ${rock?.title ?: "普通"}",Modifier.weight(1f),i==k.family){
                pick(rock ?: Mineral.entries[4*i])
            }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Column(Modifier.width(320.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            repeat(2){r->
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    repeat(2){c->
                        val m=Mineral.entries[4*k.family+2*r+c]
                        val rank=b.rank(m)
                        Row(Modifier.weight(1f).fillMaxHeight().clip(tile)
                            .background(if(k==m)honey.copy(alpha=.23f) else pad)
                            .clickable{pick(m)}.padding(7.dp),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            MineralIcon(image,m,Modifier.size(58.dp))
                            Column{
                                StarText(m.title,17,if(m==k)honey else pearl,true)
                                StarText(if(rank==0)"未解锁" else "$rank 阶"+if(m==current)" 已装" else "",14,blue)
                                StarText("鉴定 ${b.medals[m.ordinal]} 星",14,pearl)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxHeight().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(4.dp)){
            StarText("${k.title}    ·    ${k.base.title}  ${if(level>0)"$level 阶" else "预览"}",20,honey,true)
            StarText(k.benefit(maxOf(1,level)),16,pearl,lines=2)
            StarText("鉴定条件   ${k.challenge}",16,blue,true)
            StarText("精饰得一星，达成条件得两星，同时精准至少四次得三星。只看前六锤。",15,pearl,lines=2)
            if(k==b.request)StarText("当前路线需要 ${b.trail.target} 星或更高",15,blue)
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.weight(1f)){
            StarText("精饰 +1 晶砂，三次精准和未损伤各 +1。\n每颗新星另加 1。下次上砧使用新配置。",15,blue,lines=2)
        }
        Key(when{price==0->"已满阶";level==0->"解锁 · $price 晶砂";else->"升阶 · $price 晶砂"},
            current=price in 1..b.sand,enabled=price in 1..b.sand){s.mining(b){it.learn(k)}}
        Key(if(wearing)"换回普通矿" else "装到料架",current=!wearing && level>0,enabled=level>0){s.mining(b){it.equip(k)}}
    }
}

@Composable
private fun ColumnScope.MineTrails(s:ForgeSession,b:MineralBook,image:ImageBitmap?,pick:(Mineral)->Unit){
    val trail=b.trail
    val step=b.steps[b.route]
    val target=b.request
    val reward=StarGlaze.entries[StarGlaze.GEODE.ordinal+b.route/2]
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(289.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            for(r in 0..2){
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(c in 0..1){
                        val i=r*2+c
                        val t=MineTrail.entries[i]
                        Column(Modifier.weight(1f).fillMaxHeight().clip(tile)
                            .background(if(t==trail)honey.copy(alpha=.25f) else pad)
                            .clickable{s.mining(b){it.select(t)}}.padding(8.dp),
                            verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                            StarText("${i+1}  ${t.title}",17,if(t==trail)honey else pearl,true)
                            StarText("${b.steps[i]}/${t.path.size}     ${t.target} 星",15,blue)
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            StarText("进行中  ·  ${trail.title}     ${step}/${trail.path.size}",19,honey,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                trail.path.forEachIndexed{i,id->
                    val k=Mineral.entries[id]
                    Column(Modifier.weight(1f).clip(tile).background(if(i==step)blue.copy(alpha=.23f) else pad)
                        .clickable{pick(k)}.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        MineralIcon(image,k,Modifier.size(47.dp))
                        StarText((if(i<step)"✓ " else "")+k.title,15,if(i==step)honey else pearl)
                    }
                }
            }
            val hint=when{
                target==null->"这条路线已完成。选择左侧其他路线继续。"
                trail.target==1->"用${target.title}精饰一件作品。"
                else->"${target.title} · ${target.challenge}"+if(trail.target==3)"，还需精准至少 4 次。" else "。"
            }
            StarText(hint,16,pearl,lines=2)
            StarText(if(b.pair(b.route/2))"已获得星釉 · ${reward.title}" else "同一行两条路线完成可得星釉 · ${reward.title}",15,blue)
            if(target!=null)Key("查看 ${target.title}  ·  "+if(b.sample(target.family).type==target)"已装配" else "去配矿",
                Modifier.fillMaxWidth(),current=true){pick(target)}
        }
    }
    StarText("点左侧切换，进度各自保留。按顺序精饰，每站 +2 晶砂，走完全程另得 4 晶砂。",15,blue)
    if(b.report.isNotBlank())StarText("上次   ${b.report}",15,honey)
}
