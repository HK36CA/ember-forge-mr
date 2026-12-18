package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ivory get()=ForgeSwatch.MenuCream.color
private val emberGold get()=ForgeSwatch.MenuGold.color
private val relayMint get()=ForgeSwatch.FrenzyIce.color

@Composable
internal fun guardianAtlas():ImageBitmap?{
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.relay_beasts,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return sheet
}

@Composable
internal fun GuardianIcon(sheet:ImageBitmap?,h:Guardian,mod:Modifier){
    Canvas(mod.clip(RoundedCornerShape(14.dp))){
        sheet ?: return@Canvas
        val w=sheet.width/2
        val t=sheet.height/2
        val i=h.ordinal
        drawImage(sheet,srcOffset=IntOffset(i%2*w+3,i/2*t+3),srcSize=IntSize(w-6,t-6),
            dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun RelayPanel(s:ForgeSession){
    val atlas=guardianAtlas()
    val b=s.account.archive.relay
    val g=s.game?.takeIf{s.relayTable}
    var tab by remember{mutableIntStateOf(if(g!=null)0 else 1)}
    GuideFocus(if(tab in listOf(1,2,5))"shape" else "relay")
    SkyPanel{
        Header("薪火接力","余火 ${b.coal}    应约 ${b.kinds}/24    灵印 ${b.badges}/14    三连 ${b.rounds} 次",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            val labels=listOf("本件接力","四灵图鉴","灵印录","余火研习","接力规则","祝福化形")
            labels.forEachIndexed{i,label->
                if(i!=5 && (g!=null || i!=0))Key(label,Modifier.weight(1f),i==tab){tab=i}
            }
        }
        key(tab){
            when(tab){
                0->if(g!=null)RelayDraw(s,g,b,atlas){tab=5}
                5->if(g!=null)RegaliaPanel(s,g,b,atlas){tab=0}
                1->RelayBestiary(b,atlas)
                2->RelayCrests(b,atlas)
                3->RelayLessons(s,b,atlas)
                else->RelayRules(b)
            }
        }
    }
}

@Composable
private fun ColumnScope.RelayDraw(s:ForgeSession,g:ForgeGame,b:RelayBook,atlas:ImageBitmap?,shape:()->Unit){
    val r=g.relay
    val trial=r.trial
    val taking=r.canChoose(g)
    val line=r.wins.joinToString(" → "){RelayTrial.entries[it].beast.title}
    val current=r.waiting?.let{"${it.title}待用 · ${it.gift(b.buff(it))}"}
    val status=if(line.isBlank())"第一棒" else "$line  →  第${r.step}棒"
    val waiting=r.waiting
    if(waiting!=null && taking){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Box(Modifier.weight(1f)){
                StarText("$status    待收 ${r.pending}    $current",16,relayMint,true,2)
            }
            Key(if(g.regalia(s.account.archive)!=null)"已选 · ${waiting.treasure}" else
                if(b.affinity(waiting)>=2)"化形 · ${waiting.treasure}" else "化形  1/2",current=b.affinity(waiting)>=2,click=shape)
        }
    }else StarText("$status    待收 ${r.pending}    "+(current ?: r.report.ifBlank{"选一张题，交付达成后下一件获得祝福"}),16,relayMint,true)
    if(!taking){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(trial!=null){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    GuardianIcon(atlas,trial.beast,Modifier.size(108.dp))
                    Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
                        StarText("${trial.beast.title} · ${trial.title}     待收 +${r.gain(trial,b)}",22,emberGold,true)
                        StarText(trial.need,18,ivory)
                        StarText(if(trial.passes(g))"现在交付即可应约" else "条件未达成",18,relayMint,true)
                        StarText("下件获得  ${trial.beast.gift(b.buff(trial.beast))}",17,ivory)
                    }
                }
            }
            StarText("上砧时锁定题目。选进贡、出售、换遗物、收藏、装船或送评，在作品离砧时判定。",17,ivory,lines=3)
            StarText("本件失约后可保留 ${r.retained(b)} 余火。",16,emberGold)
        }
        Key("回到铁砧",Modifier.fillMaxWidth(),true,click=s::back)
        return
    }
    val drawn=remember(g.look.seed,r.changes){r.drawn(g.look.seed)}
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        for(t in drawn){
            val beast=t.beast
            val selected=trial==t
            val fresh=!b.found(t)
            Column(Modifier.fillMaxHeight().weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Row(horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
                        GuardianIcon(atlas,beast,Modifier.size(58.dp))
                        Column{
                            StarText("${beast.title} · ${t.title}",18,if(selected)relayMint else emberGold,true)
                            StarText("待收 +${r.gain(t,b)}"+if(fresh)"   首成 +${1+2*b.rank(RelayStudy.FRESH)}" else "",15,ivory)
                        }
                    }
                    StarText(t.need,16,ivory,true,2)
                    StarText("下件 · ${beast.gift(b.buff(beast))}",15,relayMint,lines=2)
                    if(r.wins.size==2)StarText(crestTitle(r.mask or (1 shl beast.ordinal)),15,emberGold,true)
                }
                Key(if(selected)"已接 · 取消" else if(trial!=null)"改接这题" else "接下此题",Modifier.fillMaxWidth(),selected){
                    s.relayPick(if(selected)null else t)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
        if(trial==null){
            val n=r.rerolls(b)
            Key("换一组 · $n",enabled=n>0,click=s::relayReroll)
            if(r.pending>0)Key("收火 +${r.pending}",current=true,click=s::relayBank)
        }
        Box(Modifier.weight(1f)){
            StarText(when{
                trial==null && r.pending>0->"不接题直接上砧，也会自动收火"
                trial==null->"从左至右难度递增，接题可选"
                else->"已接「${trial.title}」 · 失约保留 ${r.retained(b)}/${r.pending} 余火"
            },16,ivory,lines=2)
        }
        Key("回去选料",current=trial!=null,click=s::back)
    }
}

@Composable
private fun ColumnScope.RegaliaPanel(s:ForgeSession,g:ForgeGame,b:RelayBook,atlas:ImageBitmap?,done:()->Unit){
    val spirit=g.relay.waiting ?:return
    val progress=b.affinity(spirit)
    val archive=s.account.archive
    val current=g.regalia(archive)
    val blocked=when{
        g.orderSlip!=null->"已接四时工单，本件保留工单。"
        archive.cases.draft>=0->"已预约藏阁器型，可先去藏阁取消预约。"
        progress<2->"再完成一种${spirit.title}题目，可在祝福时化形。"
        else->null
    }
    val sample=remember(g.look.seed,spirit,current){
        // Preview one example. Never reveal a player's rolled motif or palette before their first hit.
        BladeLook(1L,if(g.relay.matching || current==null)spirit.color.ordinal else archive.glaze,
            spirit.form,current?.print?.takeIf{it>=0} ?:0)
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Column(Modifier.weight(.87f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(5.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                GuardianIcon(atlas,spirit,Modifier.size(58.dp))
                Column{
                    StarText(spirit.treasure,21,emberGold,true)
                    StarText("${spirit.title}  ·  应约 $progress/6",16,relayMint)
                }
            }
            BladePreview(sample,Modifier.weight(1f).fillMaxWidth())
            StarText("造物示例  ·  本件首锤显形",15,ivory)
        }
        Column(Modifier.weight(1.4f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            StarText(blocked ?: "本件化形 · 不改手记中的常用设置",17,emberGold,true,2)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Key("照常锻造",Modifier.weight(1f),current==null){s.relayForm(-2,false)}
                Key("化形 · ${spirit.treasure}",Modifier.weight(1.48f),current!=null,blocked==null){s.relayForm(-1,false)}
            }
            val tint=current!=null && g.relay.matching
            Key(if(progress<4)"4 题解锁 · ${spirit.color.title}" else if(tint)"取消本件专属釉" else "本件使用${spirit.color.title}",
                Modifier.fillMaxWidth(),tint,progress>=4 && blocked==null){
                s.relayForm(current?.print ?: -1,!tint)
            }
            StarText(if(progress<6)"6 题解锁指定纹样" else "选一种纹样，或保留随机",16,relayMint,true)
            if(progress>=6)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                (listOf("随机")+motifNames).forEachIndexed{i,label->
                    Key(label,Modifier.weight(1f),current?.print==i-1,blocked==null){s.relayForm(i-1,tint)}
                }
            }
            StarText("同灵祝福、器型和釉色齐全时，起炉多 2 火种。",15,ivory,lines=2)
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Key("返回接力",Modifier.weight(1f),click=done)
        Key(if(current!=null)"已选 · 回去选料" else "回去选料",Modifier.weight(1f),true,click=s::back)
    }
}

@Composable
private fun ColumnScope.RelayBestiary(b:RelayBook,atlas:ImageBitmap?){
    var beast by remember{mutableStateOf(Guardian.BIRD)}
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(19.dp)){
        Column(Modifier.width(194.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
            BoxWithConstraints(Modifier.weight(1f)){
                GuardianIcon(atlas,beast,Modifier.size(minOf(maxHeight,maxWidth)))
            }
            StarText(beast.treasure,18,emberGold,true)
            StarText(beast.gift(b.buff(beast)),16,relayMint,true,2)
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                Guardian.entries.forEach{q->Key(q.title,Modifier.weight(1f),beast==q){beast=q}}
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                for(t in RelayTrial.entries.filter{it.beast==beast}){
                    StarText((if(b.found(t))"已成" else "未成")+"   ${t.title}    ${t.need}",16,if(b.found(t))emberGold else ivory,lines=2)
                }
            }
            StarText("${b.affinity(beast)}/6 题  ·  2 化形  ·  4 ${beast.color.title}  ·  6 选纹",16,relayMint,true)
        }
    }
}

@Composable
private fun ColumnScope.RelayCrests(b:RelayBook,atlas:ImageBitmap?){
    var category by remember{mutableIntStateOf(1)}
    val masks=(1..14).filter{Integer.bitCount(it)==category}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        listOf("同心 · 仅一灵","双生 · 两种灵","三彩 · 三灵各异").forEachIndexed{i,label->
            Key(label,Modifier.weight(1f),category==i+1){category=i+1}
        }
    }
    val extra=when(category){1->8;2->5;else->6+2*b.rank(RelayStudy.WILD)}
    StarText("三连包含下方组合可得额外 $extra 余火。新灵印再得 5 余火，交付顺序不限。",16,emberGold,true,2)
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        for(pair in masks.chunked(2)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                for(mask in pair){
                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        for(beast in Guardian.entries)if(mask and (1 shl beast.ordinal)!=0)
                            GuardianIcon(atlas,beast,Modifier.size(42.dp))
                        StarText(crestTitle(mask)+"    "+if(b.badge(mask))"已得" else "未得",16,if(b.badge(mask))relayMint else ivory)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.RelayLessons(s:ForgeSession,b:RelayBook,atlas:ImageBitmap?){
    var k by remember{mutableStateOf(RelayStudy.FIRE)}
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(18.dp)){
        Column(Modifier.weight(1.18f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            for(group in RelayStudy.entries.chunked(3)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    group.forEach{entry->
                        Key("${entry.title}  ${b.rank(entry)}",Modifier.weight(1f),entry==k){k=entry}
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            val cost=b.cost(k)
            val rank=b.rank(k)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                GuardianIcon(atlas,Guardian.entries[k.ordinal%4],Modifier.size(58.dp))
                StarText("${k.title}   $rank / 3 阶",21,emberGold,true)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                StarText(k.detail,17,ivory,lines=4)
                StarText("所有存档共享    已研习 ${b.skills.sum()}/36 阶",16,relayMint)
            }
            Key(when{
                rank==3->"已满阶"
                cost>b.coal->"还差 ${cost-b.coal} 余火"
                else->"升至 ${rank+1} 阶 · $cost 余火"
            },Modifier.fillMaxWidth(),cost>0 && b.coal>=cost,cost>0 && b.coal>=cost){s.relayStudy(k,rank)}
        }
    }
}

@Composable
private fun ColumnScope.RelayRules(b:RelayBook){
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        val rules=listOf(
            "接题" to "从契约的选料页进入，每件任选一题。上砧前可改选、取消或换一组。上砧后锁定，按最终交付时的状态判定。",
            "应约" to "达成要求后进贡、卖出、收藏、交换遗物、交给幽商、装船或送评都算。首次完成一种题目立即获得 ${1+2*b.rank(RelayStudy.FRESH)} 余火。",
            "传火" to "成功后，本契约下一件自动获得对应祝福。下件继续应约，待收余火增加。第二棒多存 1，第三棒多存 2。祝福与收火分开，收火后仍能获得祝福。",
            "化形" to "同一守护灵完成两种题，获得它的祝福时即可在接力页选择专属器型。四种题得专属釉，六种题可选纹。仅本件生效，四时工单和藏阁预约优先。",
            "共鸣" to "同灵祝福、同灵造物、同灵釉三者集齐时，起炉多 2 枚火种，最多存 8 枚。收齐 14 枚灵印可在工坊手记领取万印归心。",
            "收手" to "选料时不接题就上砧，或主动收火，均可结清待收余火。换日可继续，契约结束时自动收火。未达标交付、作品损毁或上砧后提前敲钟会中断，只保留待收的 ${20*b.rank(RelayStudy.KEEP)}%。",
            "三连" to "连续成功三次自动收火，另得 ${1+b.rank(RelayStudy.THREE)} 印章和 ${1+b.rank(RelayStudy.SAND)} 炉砂。三次所选守护灵的组合可点亮灵印，详见灵印录。"
        )
        for((title,line) in rules){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(13.dp)){
                StarText(title,18,emberGold,true)
                Box(Modifier.weight(1f)){StarText(line,17,ivory,lines=5)}
            }
        }
    }
}
