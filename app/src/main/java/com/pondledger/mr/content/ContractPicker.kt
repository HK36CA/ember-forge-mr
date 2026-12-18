package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

internal val ForgeGame.contractName get()=when(days){
    3->"三日短约"
    7->"七夜巡炉"
    9->"九港云舟"
    12->"十二日远征"
    18->"百工擂台"
    else->if(endless)"无尽契约" else "廿四日长约"
}

private val gold get()=ForgeSwatch.MenuGold.color
private val mint get()=ForgeSwatch.FrenzyIce.color
private val cream get()=ForgeSwatch.MenuCream.color

/** Moving between pages never activates a contract or changes inherited relics. */
@Composable
internal fun ContractPicker(s:ForgeSession,inherit:Boolean,leave:()->Unit){
    val slots=s.slots
    val selected=if(inherit)s.inheritanceSource else s.activeSlot
    val groups=remember(slots.size){slots.indices.chunked(3)}
    val initial=selected ?:slots.indexOfFirst{it!=null}.takeIf{it>=0} ?: s.activeSlot
    var page by remember{mutableIntStateOf(initial/3)}
    val used=slots.indices.count{slots[it]!=null || s.unavailable(it)}
    val atlas=panelAtlas(com.pondledger.mr.R.drawable.save_crests)
    var grid by remember{mutableStateOf(false)}
    var inspect by remember{mutableIntStateOf(-1)}
    var order by remember{mutableIntStateOf(0)}
    fun use(i:Int) {
        if(s.unavailable(i) || (inherit && slots[i]==null))return
        if(inherit)s.selectInheritanceSource(i) else s.switchSlot(i)
        leave()
    }
    if(inspect in slots.indices){
        SlotDetails(s,inspect,inherit,atlas,{inspect=-1}){use(inspect)}
        return
    }
    SkyPanel{
        val badge=if(inherit)"传给 ${s.activeSlot+1} 号   ·   当前来源 "+(selected?.let{"${it+1} 号"} ?: "未选")
            else "当前 ${s.activeSlot+1} 号    ·    已用 $used / ${slots.size}"
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            SparkMark()
            StarText(if(inherit)"传承来源" else "契约存档",25,gold,true)
            Box(Modifier.weight(1f)){StarText(badge,16)}
            if(grid)Key(listOf("按编号","星标优先","最近保存")[order],current=order!=0){order=(order+1)%3}
            Key(if(grid)"分页" else "全部 12 档"){grid=!grid}
            Key("返回",click=leave)
        }
        if(grid){
            SlotGrid(s,selected,inherit,atlas,order){inspect=it;page=it/3}
            return@SkyPanel
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            groups.forEachIndexed{i,group->
                val filled=group.count{slots[it]!=null || s.unavailable(it)}
                Key("${group.first()+1}–${group.last()+1} 号 · $filled/${group.size}",Modifier.weight(1f),page==i){page=i}
            }
        }
        for(i in groups[page]){
            val g=slots[i]
            val here=i==selected
            val lock=s.isProtectedSlot(i)
            val bad=s.unavailable(i)
            val label=when{
                bad->"无法读取"
                g==null->"空档"
                else->g.contractName
            }
            Row(Modifier.fillMaxWidth().weight(1f)
                .background(if(here)gold.copy(alpha=.20f) else ForgeSwatch.MenuButton.color, RoundedCornerShape(16.dp))
                .padding(horizontal=13.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),
                verticalAlignment=Alignment.CenterVertically){
                val crest=s.badges[i]
                CrestButton(atlas,crest,i){inspect=i}
                StarText((i+1).toString().padStart(2,'0'),20,if(here)gold else cream,true)
                Column(Modifier.weight(1f)){
                    val progress=if(g==null)"" else "   ·   "+slotLabel(i,g).substringAfter(" · ")
                    StarText(crest.title+" · "+label+progress,17,if(here)gold else cream,true)
                    StarText(when{
                        bad->"已保留原始进度"
                        g==null->if(inherit)"暂无遗物" else "切换后可签新契约"
                        inherit->"${g.relics.count{it>0}} 种遗物   ·   共 ${g.relics.sum()} 层"
                        else->"最高剑值 ${compactPoints(g.best)}    ·    遗物 ${g.relics.sum()} 层"
                    },15,mint)
                }
                if(!inherit && !bad && (g!=null || lock)){
                    Key(if(lock)"解除保护" else "防覆盖",Modifier.width(126.dp),lock){s.protectSlot(i,!lock)}
                }else if(lock)StarText("已保护",15,gold,true)
                val action=when{
                    bad->"已保留"
                    here->if(inherit)"当前来源" else "当前存档"
                    inherit->"选作来源"
                    g==null->"使用空档"
                    else->"切换到此档"
                }
                Key(action,Modifier.width(147.dp),here,!bad && (!inherit || g!=null)){
                    use(i)
                }
            }
        }
        StarText(if(inherit)"选择其他来源会重选携带的遗物，当前契约不变。"
            else "点徽记查看详情和改名。防覆盖会拦截重新签约，仍然可以续玩。",16,cream)
    }
}
