package com.pondledger.mr.content

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val amber get()=ForgeSwatch.MenuGold.color
private val foam get()=ForgeSwatch.EyeTracked.color
private val cool get()=ForgeSwatch.MenuMuted.color
private val pool get()=ForgeSwatch.WorkshopFace.color

@Composable
private fun SeaPortrait(specimen:SeaLife,modifier:Modifier)=key(specimen){
    val rendered by produceState<ImageBitmap?>(null){
        value=withContext(Dispatchers.Default){oceanPortrait(specimen).asImageBitmap()}
    }
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(pool),contentAlignment=Alignment.Center){
        rendered?.let{ Image(it,specimen.title,Modifier.fillMaxSize()) }
    }
}

@Composable
internal fun ReefPanel(s:ForgeSession){
    val b=s.account.archive.reef
    val trip=b.trip
    var library by remember{mutableStateOf(false)}
    SkyPanel{
        when{
            s.reef.route>=0 && trip!=null && !trip.complete->LookingGlass(s,trip)
            library->SeaIndex(s,b){library=false}
            trip?.complete==true->SeaRecap(s,trip,b){library=true}
            else->SeaMap(s,b){library=true}
        }
    }
}

@Composable
private fun ColumnScope.SeaMap(s:ForgeSession,b:ReefBook,album:()->Unit){
    val trip=b.trip
    var index by remember{mutableIntStateOf(trip?.route ?: b.medals.indices.firstOrNull{b.open(it) && b.medals[it]<3} ?: 0)}
    val shelf=index/6
    val available=b.open(index) && (trip==null || trip.route==index)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        StarText("观澜手册",26,amber,true)
        StarText("${b.stars}/36 星    ${b.companion?.title ?: "未选同行"}",16,foam)
        Spacer(Modifier.weight(1f))
        Key("海灵图鉴   ${b.count}/6",current=b.points>0,click=album)
        Key("返回",click=s::back)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Key("识海 · 认名字",Modifier.weight(1f),shelf==0){index=0}
        Key("寻踪 · 猜谜语",Modifier.weight(1f),shelf==1){index=6}
        if(trip!=null)Key("回到进度"){index=trip.route}
    }
    repeat(2){row->
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            repeat(3){col->
                val i=shelf*6+row*3+col
                val n=b.medals[i]
                val tail=when{
                    trip?.route==i->"续看"
                    !b.open(i)->"未开放"
                    else->"★".repeat(n)+"☆".repeat(3-n)
                }
                Key("${i+1}  ${ReefTrip.titles[i]}   $tail",Modifier.weight(1f).fillMaxHeight(),index==i){index=i}
            }
        }
    }
    StarText("每排按顺序开放。完成路线、全程认对、三次金光各得一星。升星会得到可用于研习的海星。",16,cool)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        val t=when{
            trip!=null && trip.route!=index->"请先完成当前路线"
            !available->"上一条路线取得一星后开放"
            trip!=null->"继续观察   ${trip.step}/3"
            else->"进入海底 · ${ReefTrip.titles[index]}"
        }
        Key(t,Modifier.weight(1f),available,available){s.reef.start(index)}
        StarText("沉浸观察 · 可坐姿游玩",16,foam)
    }
}
@Composable
private fun ColumnScope.LookingGlass(s:ForgeSession,trip:ReefTrip){
    val desk=s.reef
    val focus=desk.focus
    val order=ReefMotion.order(trip.route)
    val target=trip.target ?:return
    val clue=if(trip.route<6)"寻找${target.title}   ·   ${target.clue}" else target.clue
    Header(ReefTrip.titles[trip.route],"第 ${trip.step+1}/3 只    金光 ${trip.lights}    误认 ${trip.misses}",desk::stop)
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        if(trip.route<6)SeaPortrait(target,Modifier.weight(.75f).fillMaxHeight())
        Column(Modifier.weight(1.9f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(pool).padding(15.dp),
            verticalArrangement=Arrangement.Center){
            StarText(clue,20,amber,true,3)
            Spacer(Modifier.height(6.dp))
            val notice=when{
                focus>=0->(if(desk.eyes)"目光锁定" else "指向")+"  ${order.indexOf(focus)+1} 号    "+
                    (if(desk.glowing and (1 shl focus)!=0)"金光中" else "可记录")
                else->"抬头看向面板上方，或用下方位置键"
            }
            StarText(notice,17,foam,true)
            if(desk.message.isNotEmpty())StarText(desk.message,16,cool)
        }
    }
    StarText("瞄准后按扳机或捏合。也可按从左到右的位置键直接记录。带金色太阳时记录可得金光。",16,cool)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        for((i,id) in order.withIndex()){
            val gold=desk.glowing and (1 shl id)!=0
            Key("${i+1}号"+(if(gold)" 金" else ""),Modifier.weight(1f),gold){
                desk.confirm(id,SystemClock.elapsedRealtime())
            }
        }
    }
}

@Composable
private fun ColumnScope.SeaRecap(s:ForgeSession,trip:ReefTrip,b:ReefBook,album:()->Unit){
    Header("观察完成","《${ReefTrip.titles[trip.route]}》    本次 ${trip.stars} 星    最佳 ${b.medals[trip.route]} 星",s::closeTrip)
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        for(digit in trip.path){
            val life=SeaLife.entries[digit-'0']
            Column(Modifier.weight(1f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally){
                SeaPortrait(life,Modifier.fillMaxWidth().weight(1f))
                StarText(life.title,18,foam,true)
            }
        }
    }
    StarText("完成路线 ★   ·   全程认对 ${if(trip.misses==0)"★" else "☆"}    ·    金光 ${trip.lights}/3 ${if(trip.lights==3)"★" else "☆"}",18,amber,true)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Key("回到手册",Modifier.weight(1f),click=s::closeTrip)
        Key("再观察一次",Modifier.weight(1f)){s.closeTrip();s.reef.start(trip.route)}
        Key("图鉴 · ${b.points} 海星",Modifier.weight(1f),true,click=album)
    }
}

@Composable
private fun ColumnScope.SeaIndex(s:ForgeSession,b:ReefBook,leave:()->Unit){
    var i by remember{mutableIntStateOf(b.selected.takeIf{it>=0} ?: b.sightings.indices.firstOrNull{b.sightings[it]>0} ?: 0)}
    val life=SeaLife.entries[i]
    val n=b.ranks[i]
    val seen=b.sightings[i]>0
    Header("海灵图鉴","海星 ${b.points}    研习 ${b.ranks.sum()}/18 阶    同行 · ${b.companion?.title ?: "无"}",leave)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        for((j,a) in SeaLife.entries.withIndex()){
            Key(if(b.sightings[j]>0)a.title else "未识 ${j+1}",Modifier.weight(1f),i==j){i=j}
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        if(seen)SeaPortrait(life,Modifier.weight(.85f).fillMaxHeight())
        Column(Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(pool).padding(13.dp),
            verticalArrangement=Arrangement.Center){
            StarText(if(seen)"${life.title}    ${b.sightings[i]} 次记录    $n/3 阶" else "等待首次记录",20,amber,true)
            StarText(life.clue,16,cool,lines=2)
            Spacer(Modifier.height(8.dp))
            StarText(if(seen)life.gift else "在「${ReefTrip.titles[ReefTrip.routes.indexOfFirst{line->('0'+i) in line}]}」可观察到这位伙伴。",17,foam,lines=3)
        }
    }
    val can=seen && n<3 && n<b.points
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
        Key(if(n>=3)"已满阶" else "升至 ${n+1} 阶 · ${n+1} 海星",Modifier.weight(1f),can,can){s.studySea(life)}
        Key(if(b.selected==i)"取消同行" else "选择同行",Modifier.weight(1f),n>0 && b.selected!=i,n>0){
            s.seaCompanion(if(b.selected==i)-1 else i)
        }
        StarText("每次一只 · 所有场景生效",15,cool)
    }
}
