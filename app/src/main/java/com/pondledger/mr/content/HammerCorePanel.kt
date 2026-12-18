package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val brass get()=ForgeSwatch.MenuGold.color
private val mint get()=ForgeSwatch.FrenzyIce.color
private val muted get()=ForgeSwatch.MenuMuted.color

@Composable
internal fun HammerCorePanel(s:ForgeSession,leave:()->Unit) {
    val a=s.account
    val bench=a.bench
    val tool=a.equippedSkin(SkinSlot.HAMMER)
    val id=tool.variant
    val open=bench.unlocked(id)
    val board=bench.snapshot(id)
    val work=bench.training[id]
    var slot by remember(id){mutableStateOf(0)}
    var family by remember(id){mutableStateOf(board.choices.first().coerceAtLeast(0))}
    val chosen=HammerCore.entries[5*slot+family]
    val level=bench.level(chosen)
    val fee=HammerCore.COSTS.getOrNull(level)
    val mounted=board.rank(chosen)>0
    val together=board.choices.count{it>=0 && it%5==family}
    val need=when(open){1->2-work;2->5-work;else->0}
    SkyPanel {
        Header("锤芯改造","已装备  ${tool.title}   ·   ${compactPoints(a.coins)} 金币",leave)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            HammerCore.SLOTS.forEachIndexed { i,name ->
                val core=HammerCore.entries.getOrNull(board.choices[i])
                val state=when {
                    i>=open->"精饰 ${if(i==1)2 else 5} 件开放"
                    core==null->"空槽"
                    else->"${core.title} ${board.power[i]} 阶"
                }
                Key("$name · $state",Modifier.weight(1f),i==slot){
                    slot=i
                    if(core!=null)family=core.color
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            HammerCore.entries.filter{it.socket==slot}.forEach { c->
                val suffix=if(board.rank(c)>0)" 已装" else " ${bench.level(c)}/4"
                Key(c.title+suffix,Modifier.weight(1f),c==chosen){family=c.color}
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Column(Modifier.width(207.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                EquipmentPreview(SkinSlot.HAMMER,tool.appearance,id,Modifier.fillMaxWidth().weight(1f))
                StarText("精饰 $work 件  ·  $open/3 槽",17,brass,true)
                StarText(if(need==0)"三槽全开" else "再精饰 $need 件开下一槽",15,mint)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                StarText("${chosen.title}  $level 阶    ${chosen.effect}",18,lines=2)
                val names=HammerCore.entries.filter{it.color==family}.joinToString(" ＋ "){it.title}
                StarText("${chosen.family}系   $together/3    $names",17,brass,true)
                StarText("三枚和鸣  ·  ${HammerCore.PERKS[family]}",16,mint,lines=2)
                if(board.series>=0 && board.series!=family)
                    StarText("生效中  ·  ${HammerCore.PERKS[board.series]}",16,brass)
                StarText(when {
                    slot>=open->"可提前研习，用这把锤将作品打满六锤可积累精饰件数。"
                    !bench.available(chosen)->"任意四级以上誓约通关后，可研习四阶。"
                    else->"研习全锤通用，每把单独配装。矿石上砧时生效。"
                },15,muted,lines=2)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Key(when {
                fee==null->"已满四阶"
                !bench.available(chosen)->"四级誓约通关后开放"
                else->"研习 ${level+1} 阶 · $fee 金币"
            },Modifier.weight(1f),level==0,fee!=null && bench.available(chosen) && a.coins>=fee.toBigInteger()){
                s.studyCore(chosen)
            }
            Key(when{
                slot>=open->"槽位尚未开放"
                mounted->"卸下${chosen.title}"
                level==0->"请先研习"
                board.choices[slot]>=0->"换装${chosen.title}"
                else->"装入${chosen.position}槽"
            },Modifier.weight(1f),!mounted && level>0,slot<open && level>0){s.mountCore(chosen)}
        }
    }
}

@Composable
internal fun OathPanel(s:ForgeSession){
    val b=s.account.bench
    var oath by remember{mutableStateOf(s.startOath.takeIf{it.active} ?: ForgeOath(OathRule.templates.first().second))}
    var focus by remember{mutableStateOf(OathRule.entries.first(oath::has))}
    val risk=oath.risk
    SkyPanel {
        Header("誓约挑战","$risk / 15 级     七夜最高 ${b.record7}    长约最高 ${b.record24}    完成 ${b.trials} 次",s::home)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            for((name,flags) in OathRule.templates){
                val preset=ForgeOath(flags)
                Key("$name ${preset.risk}级",Modifier.weight(1f),oath.flags==flags){
                    oath=preset
                    focus=OathRule.entries.first(preset::has)
                }
            }
            Key("清空",Modifier.weight(1f)){oath=ForgeOath()}
        }
        for(band in OathRule.entries.chunked(4)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                for(rule in band) {
                    val stamp=if(b.secured and rule.flag!=0)" ★" else ""
                    Key("${rule.title}  +${rule.risk}$stamp",Modifier.weight(1f),oath.has(rule)){
                        oath=oath.change(rule)
                        focus=rule
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
            val state=if(oath.has(focus))"已选" else "未选"
            StarText("$state · ${focus.title}    ${focus.text}",18,brass,true,2)
            StarText(if(oath.active)"本次 · ${oath.summary}" else "点选上方条款，自由搭配难度。",17,mint,lines=2)
            StarText("★ 已通关条款。结清契约有额外金币和印章，四级起解锁锤芯四阶。",16,muted,lines=2)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            for(days in listOf(7,24)){
                val name=if(days==7)"签七夜" else "签长约"
                Key("$name  +${oath.premium(days)} 金币  +${oath.stamps(days)} 印章",Modifier.weight(1f),days==7,risk>0){
                    s.start(days,oath.flags)
                }
            }
        }
    }
}
