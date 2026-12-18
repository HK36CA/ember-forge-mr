package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val sun get()=ForgeSwatch.MenuGold.color
private val skylight get()=ForgeSwatch.FrenzyIce.color

@Composable
internal fun ColumnScope.RailDepot(s:ForgeSession,t:RailTrip){
    var item by remember(t.stop){mutableStateOf(ClockKit.SHIELD)}
    val n=t.level(item)
    StarText((if(t.phase==RailPhase.CROWN)"天文钟响 · 已通关   " else "")+
        "本站 ${t.rating} 星   齿轮 +${t.reward}   ${t.note}",17,sun,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(399.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
            for(row in ClockKit.entries.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                for(k in row)Key("${k.title} ${t.level(k)}",Modifier.weight(1f),item==k){item=k}
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            StarText("${item.title}   ${n}/3 级",19,sun,true)
            StarText((if(n<3)"下一级 · " else "")+item.detail(minOf(3,n+1)),16,skylight,lines=2)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                val canBuy=n<3 && t.gears>=t.change(item)
                Key(if(n>=3)"已满级" else "升级 −${t.change(item)}",Modifier.weight(1f),canBuy,canBuy){s.railBuy(item)}
                Key("维修 −${t.repairCost}",Modifier.weight(1f),enabled=t.gears>=t.repairCost && t.body<t.maxBody,click=s::railRepair)
            }
            StarText("维修恢复 3 点车体。齿轮可留到下一站。",15)
            if(t.stop<9999)Key(if(t.phase==RailPhase.CROWN)"继续远行" else "前往下一站",Modifier.fillMaxWidth(),true,click=s::railDepart)
            else StarText("已抵达最后一站，选择结束本趟回到车库。",16,skylight)
        }
    }
}

@Composable
internal fun ColumnScope.RailLessons(s:ForgeSession,b:ClockBook){
    var item by remember{mutableStateOf(RailLesson.BODY)}
    val n=b.level(item)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(342.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            for(row in RailLesson.entries.chunked(2))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(k in row)Key("${k.title}  ${b.level(k)}/3",Modifier.weight(1f),item==k){item=k}
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            StarText("${item.title} · 下一趟起永久生效",19,sun,true)
            for(i in 1..3)StarText("$i 阶   ${item.desc(i)}",16,if(i<=n)skylight else ForgeSwatch.MenuCream.color)
            Key(if(n==3)"已满阶" else "花 ${n+1} 星研习",enabled=b.spare>n && n<3){s.railStudy(item)}
            StarText("每个站点的平路和险路分开记录，刷新最佳成绩才增加星数。每颗新星另得 60 金币和 1 枚工会印章。",15,lines=3)
        }
    }
}

@Composable
internal fun ColumnScope.RailStamps(b:ClockBook){
    StarText("左边平路，右边险路    每路最多 3 星    合计 ${b.stars}/72    本趟最高 ${b.best} 星",17,sun,true)
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
        for(row in 0..3)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            for(col in 0..2){
                val i=col*4+row
                StarText("${i+1}  ${RailMap.towns[i]}    ${b.medals[i*2]}  /  ${b.medals[i*2+1]}",17,
                    if(row==3)skylight else ForgeSwatch.MenuCream.color)
                if(col!=2)Spacer(Modifier.weight(1f))
            }
        }
        StarText("第 4、8、12 站各赠一款釉色。收齐 72 星解锁长明之城。",16,sun)
        StarText("继续远行可刷新最远站数与单趟最高星数，第十三站起不会重复获取账户星数。",15,lines=2)
    }
}

@Composable
internal fun ColumnScope.RailGuide(back:()->Unit){
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        StarText("收集所有金星，避开红叉",20,sun,true)
        StarText("每站从 1 号格出发，按顺时针编号。青环是可达格。用手柄指向、手靠近或眼睛看稳，再按键或捏合。也可直接点选路按钮。",16,lines=3)
        StarText("移动只结算落点。碰上风暴会消耗一层护盾，没有护盾则车体减 1。风暴在你走完后转动，提前停表可让它这次不动。",16,lines=3)
        StarText("收齐信标得 1 星，不掉车体再得 1 星，原限步内到站再得 1 星。超过宽限每步扣 1 点车体，这部分不能用护盾抵消。",16,lines=3)
        StarText("导航会试算前方六步，用紫环标记建议。倒车能省路，次数每站重置。通过第十二站后可以继续，风险会逐轮上升。",16,skylight,lines=3)
        Key("我知道了",current=true,click=back)
    }
}
