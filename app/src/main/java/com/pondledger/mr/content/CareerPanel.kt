package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

@Composable
internal fun CareerPanel(s:ForgeSession) {
    val a=s.account
    val b=a.career
    val gifts=a.readyGoals()
    val ice=ForgeSwatch.FrenzyIce.color
    val gold=ForgeSwatch.MenuGold.color
    val quiet=ForgeSwatch.MenuMuted.color
    var role by remember{mutableStateOf(gifts.firstOrNull()?.role ?: b.role ?: CraftRole.SMITH)}
    val goals=CareerGoal.entries.filter{it.role==role}
    val ready=gifts.filter{it.role==role}
    var highlight by remember(role){mutableStateOf(ready.firstOrNull() ?: goals.firstOrNull{!b.done(it)} ?: goals.first())}
    val rank=b.rank(role)
    val today=s.game?.shift
    val worn=b.role==role
    val total=Integer.bitCount(b.claimed)
    val line=when{
        today?.used==true->"今日已用${today.role?.art}，新选择次日生效"
        b.role!=null->"出任 ${b.role?.title}   ·   每个契约日可用一次"
        else->"每行领两枚印记升一阶，目标可任意顺序完成"
    }
    SkyPanel{
        Header("匠人生涯",currentAward(s) ?: "$total/24    $line",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            CraftRole.entries.forEach{r->
                val pending=gifts.count{it.role==r}
                val suffix=if(pending>0)"可领 $pending" else "${b.count(r)}/6"
                Key((if(r==b.role)"★ " else "")+r.title+"  "+suffix,Modifier.weight(1f),role==r){role=r}
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            ChapterArt(role.ordinal,role.art+"  ·  "+(if(rank==0)"待解锁" else "$rank 阶"),
                "${role.title}  ·  已领 ${b.count(role)}/6 枚印记",Modifier.width(218.dp).fillMaxHeight())
            Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    StarText(role.description,17,ice,true,3)
                    for(row in goals.chunked(3)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            for(goal in row){
                                val mark=when{
                                    b.done(goal)->"✓"
                                    goal in ready->"可领"
                                    else->"○"
                                }
                                Key("${goal.title}  $mark",Modifier.weight(1f),goal==highlight){highlight=goal}
                            }
                        }
                    }
                    StarText(highlight.guide,17,gold,true,2)
                    val status=when{
                        b.done(highlight)->"已领"
                        highlight in ready->"可领"
                        else->"完成奖励"
                    }
                    StarText("$status   +${highlight.coins} 金币   +${highlight.stamps} 印章   ·   对应成就「${highlight.badge.title}」",15,quiet,lines=2)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Key(if(ready.isEmpty())"本行暂无可领" else "领取本行 ${ready.size} 枚",
                        Modifier.weight(1f),ready.isNotEmpty(),ready.isNotEmpty()){s.claimTrade(role)}
                    Key(when{
                        rank==0->"再领 ${2-b.count(role)} 枚解锁"
                        worn->"卸下行牌"
                        else->"出任${role.title} · $rank 阶"
                    },Modifier.weight(1f),!worn && rank>0,rank>0){s.chooseTrade(role)}
                }
            }
        }
    }
}
