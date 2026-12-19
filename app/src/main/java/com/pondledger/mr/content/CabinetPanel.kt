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

private val light get()=ForgeSwatch.MenuCream.color
private val honey get()=ForgeSwatch.MenuGold.color
private val mist get()=ForgeSwatch.FrenzyIce.color

@Composable
internal fun CabinetPanel(s:ForgeSession){
    val a=s.account
    val b=a.archive.cases
    val c=b.hall
    val showing=s.page==Page.SET_VIEW
    val lineup=remember(b,a.collection){b.lineup(a.collection)}
    val selected=lineup.filterNotNull()
    val score=c.rating(selected)
    var slot by remember(b.index){mutableIntStateOf(-1)}
    var drafting by remember(b.index){mutableStateOf(false)}
    GuideFocus(if(drafting || s.page==Page.SET_VIEW)"set" else "cabinet")
    val available=remember(c,a.collection){a.exhibition.filter(c::accepts)}
    SkyPanel{
        when{
            drafting->Drafts(s,b,available){drafting=false}
            slot>=0->CabinetPicker(s,b,slot,available){slot= -1}
            else->{
                Header(if(showing)c.title else "天穹藏阁",if(showing)"本次 $score 星    ${s.cabinetReport}"
                    else "馆星 ${b.stars}/${Cabinet.entries.size*3}    本柜最佳 ${b.records[b.index]} 星    印章 ${a.guild.stamps}",s::back)
                if(!showing){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        Key(if(b.index<5)"后四柜 ›" else "‹ 前五柜"){s.cabinetSelect(if(b.index<5)5 else 0)}
                        for((i,hall) in Cabinet.entries.withIndex()){
                            if(i/5!=b.index/5)continue
                            Key("${hall.label} ${b.records[i]}",Modifier.weight(1f),b.index==i){s.cabinetSelect(i)}
                        }
                    }
                    StarText("${c.title}   ·   三件异型得 1 星    ·    纹样各异 +1    ·    ${c.request} +1",17,honey,true)
                }
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    lineup.forEachIndexed{i,work->
                        Column(Modifier.weight(1f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(3.dp)){
                            if(work==null){
                                Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center){
                                    StarText("展位 ${i+1} · 待布置",18,mist)
                                }
                            }else{
                                BladePreview(work.showLook,Modifier.weight(1f).fillMaxWidth())
                                StarText(work.look.formName+" · "+work.showLook.styleName,16,light,true)
                                StarText((if(c.eligible(work))"主题达成   " else "")+"+${work.grade}    ${compactPoints(work.value)}",
                                    15,if(c.eligible(work))mist else honey)
                            }
                            if(!showing)Key(if(work==null)"放入藏品" else "更换或取下",Modifier.fillMaxWidth(),
                                enabled=available.isNotEmpty()){slot=i}
                        }
                    }
                }
                if(showing){
                    StarText("三件原作继续保留。展台前的金星记录本次配展，奖励仅结算超出最佳的部分。",16,mist)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        Key("隐藏面板 12 秒",current=true,click=s::frameShot)
                        Key(if(s.viewAngle<0)"固定正面" else "转 90°",current=s.viewAngle>=0,click=s::turnSword)
                        Key("自动旋转",current=s.viewAngle<0,click=s::spinSword)
                        Key("回到藏阁",click=s::back)
                    }
                }else{
                    val draft=BladeLook.names.getOrNull(b.draft)
                    val types=available.distinctBy{it.look.appearance.shape}.size
                    val advantage=if(b.records[b.index]==3)"已解锁${c.color.title}" else "三星得${c.color.title}"
                    StarText(if(draft!=null)"已预约 $draft，下一件非工单生效。   $advantage"
                        else "本卷自制馆藏 $types/4 型    ·    $advantage    ·    每颗新星 250 金币、2 印章",16,mist)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        Key("一键配齐",Modifier.weight(1f),enabled=available.isNotEmpty()){
                            s.cabinetFill()
                        }
                        Key(if(draft==null)"预约器型" else "更改预约",Modifier.weight(1f),current=types<3){drafting=true}
                        Key(if(selected.size<3)"还缺 ${3-selected.size} 件" else "实景陈列 · $score 星",
                            Modifier.weight(1.28f),current=score>0,enabled=selected.size==3,click=s::cabinetShow)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CabinetPicker(s:ForgeSession,b:Museum,slot:Int,items:List<CollectedSword>,close:()->Unit){
    val c=b.hall
    var form by remember{mutableIntStateOf(-1)}
    val list=remember(form,items){items.filter{form<0 || it.look.appearance.shape==form}}
    var selected by remember(form){mutableIntStateOf(0)}
    Header("第 ${slot+1} 展位","${c.title}    ·    ${c.request}",close)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Key("全部 ${items.size}",current=form== -1){form= -1}
        for(k in 0..3){
            val i=b.index*4+k
            Key(BladeLook.names[i],Modifier.weight(1f),form==i,items.any{it.look.appearance.shape==i}){form=i}
        }
    }
    val item=list.getOrNull(selected) ?:return
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(18.dp)){
        key(form,selected/6){
            Column(Modifier.weight(1.03f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                for(i in selected/6*6 until minOf(list.size,selected/6*6+6)){
                    val work=list[i]
                    val at=b.ids.indexOf(work.id)
                    val flag=if(at>=0)"展位 ${at+1}" else if(c.eligible(work))"主题" else "+${work.grade}"
                    Key("${work.look.formName} · ${work.showLook.styleName}   $flag",Modifier.fillMaxWidth(),i==selected){selected=i}
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(6.dp)){
            BladePreview(item.showLook,Modifier.fillMaxWidth().weight(1f))
            StarText("${item.look.formName} · ${item.showLook.styleName}   +${item.grade}",18,honey,true)
            StarText("${compactPoints(item.value)} 剑值   ·   精准 ${item.makerMarks}   ·   "+if(c.eligible(item))"符合主题" else "常规藏品",16,mist)
            val old=b.ids.indexOf(item.id)
            Key(if(old==slot)"已在本展位" else if(old<0)"放到第 ${slot+1} 展位" else "与第 ${old+1} 展位交换",
                Modifier.fillMaxWidth(),current=true,enabled=old!=slot){s.cabinetPlace(slot,item.id);close()}
        }
    }
    val n=(list.size+5)/6
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Key("上一页",enabled=n>1){selected=(selected/6+n-1)%n*6}
        StarText("${selected/6+1}/$n",16,light)
        Key("下一页",enabled=n>1){selected=(selected/6+1)%n*6}
        Spacer(Modifier.weight(1f))
        Key("取下并保留原作",enabled=b.ids[slot].isNotEmpty()){s.cabinetPlace(slot,"");close()}
    }
}

@Composable
private fun ColumnScope.Drafts(s:ForgeSession,b:Museum,items:List<CollectedSword>,close:()->Unit){
    val atlas=s.account.archive
    val available=s.account.guild.stamps+b.deposit
    val first=b.index*4
    var id by remember{mutableIntStateOf((first..first+3).firstOrNull{n->items.none{it.look.appearance.shape==n}} ?:first)}
    val current=BladeLook.names.getOrNull(b.draft)
    Header("预约器型","现有 ${s.account.guild.stamps} 印章    当前预约 · ${current ?: "无"}",close)
    StarText("选择下一件非工单作品的器型，纹样随机。上砧前可取消并退回印章，原有定形设置保留。",16,mist,lines=2)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        for(i in first..first+3){
            val look=remember(i,atlas.glaze){BladeLook(107L+i,atlas.glaze,i,i%4)}
            Column(Modifier.weight(1f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally){
                BladePreview(look,Modifier.weight(1f).fillMaxWidth())
                StarText("馆藏 ${items.count{it.look.appearance.shape==i}} 件",15,light)
                Key(BladeLook.names[i],Modifier.fillMaxWidth(),id==i){id=i}
            }
        }
    }
    StarText("通常 2 印章，藏阁累计 9 星减到 1 枚，18 星免费。改约时先退回原先的印章。",16,honey)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        if(current!=null)Key("取消预约 · 退回 ${b.deposit}"){s.cabinetDraft(-1);close()}
        Key(when{
            b.draft==id->"已预约该器型"
            b.fee>available->"还差 ${b.fee-available} 枚印章"
            else->"预约${BladeLook.names[id]} · "+if(b.fee>0)"${b.fee} 印章" else "免费"
        },Modifier.weight(1f),true,b.draft!=id && b.fee<=available){s.cabinetDraft(id);close()}
    }
}
