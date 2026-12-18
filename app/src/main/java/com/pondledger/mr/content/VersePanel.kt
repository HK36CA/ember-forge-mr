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

private val silk get()=ForgeSwatch.MenuCream.color
private val honey get()=ForgeSwatch.MenuGold.color
private val cyan get()=ForgeSwatch.FrenzyIce.color

@Composable
internal fun verseAtlas():ImageBitmap?{
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.verse_houses,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return sheet
}

@Composable
internal fun VerseIcon(sheet:ImageBitmap?,h:VerseHouse,mod:Modifier){
    Canvas(mod.clip(RoundedCornerShape(14.dp))){
        sheet ?: return@Canvas
        val w=sheet.width/2
        val t=sheet.height/2
        val i=h.ordinal
        drawImage(sheet,srcOffset=IntOffset(i%2*w,i/2*t),srcSize=IntSize(w,t),
            dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun VersePanel(s:ForgeSession){
    val atlas=verseAtlas()
    val b=s.account.archive.songs
    val g=s.game?.takeIf{s.verseForge}
    val a=g?.stanza
    val editable=g?.phase==Phase.MATERIAL && g.held<0 && !g.council
    var tab by remember{mutableIntStateOf(if(g==null)3 else 0)}
    var pick by remember{mutableIntStateOf(-1)}
    var tip by remember{mutableStateOf("")}
    val status=if(g==null)"在契约选料时开启    灵墨 ${b.ink}    收尾 ${b.count}/12"
        else "灵墨 ${b.ink}    招帖 ${a?.credits ?: 1}    本契约收尾 ${a?.written ?: 0} 次"
    SkyPanel{
        Header("三段炉诀",tip.ifBlank{status}){if(pick>=0)pick= -1 else s.back()}
        if(pick>=0 && a!=null && editable){
            ChooseMove(s,atlas,a,pick){pick= -1}
        }else{
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                val tags=listOf("编排","习招","十二收尾","灵墨研习","玩法")
                for((i,label)in tags.withIndex()){
                    val enabled=when(i){0->g!=null;1->editable && a!=null;else->true}
                    Key(label,Modifier.weight(1f),tab==i,enabled){tip="";tab=i}
                }
            }
            when(tab){
                0->if(g!=null)VerseLineup(s,atlas,g,editable,{pick=it}){tab=1}
                1->if(g!=null && a!=null)VerseOffer(s,atlas,g,a,b){msg,done->
                    tip=msg
                    if(done)tab=0
                }
                2->VerseShelf(atlas,b)
                3->VerseStudies(s,b)
                else->VerseHelp(atlas)
            }
        }
    }
}

@Composable
private fun ColumnScope.VerseLineup(s:ForgeSession,icons:ImageBitmap?,g:ForgeGame,edit:Boolean,choose:(Int)->Unit,study:()->Unit){
    val a=g.stanza ?:Stanza()
    val on=g.stanza?.enabled==true
    val e=a.ending
    val task=if(a.passed==g.day)"题签已领" else "六锤内收尾 · ${a.task(g.day).rule}"
    StarText("${e.kind} · ${e.title}    ${e.benefit}    /    $task",17,honey,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        for((i,m)in a.moves.withIndex()){
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.SpaceEvenly,
                horizontalAlignment=Alignment.CenterHorizontally){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    VerseIcon(icons,m.house,Modifier.size(54.dp))
                    Column{
                        StarText("第${i+1}段 · ${m.house.title}",15,cyan)
                        StarText("${m.title}  ${a.rank(m)}阶",19,silk,true)
                    }
                }
                StarText(m.need,16,honey,true)
                StarText(m.effect(a.rank(m)),15,silk,lines=2)
                if(edit && on)Key("替换或换位",Modifier.fillMaxWidth()){choose(i)}
                else if(on)StarText(when{a.beat>i->"已触发";a.beat==i->"下一段";else->"等待"},16,cyan)
            }
        }
    }
    if(edit){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            Key(if(on)"停用" else "开启炉诀",current=!on,click=s::verseEnable)
            if(on){
                Key(if(a.strict)"全精准 · 开" else "全精准 · 关",current=a.strict,click=s::verseStrict)
                Key("习招 · ${a.credits}",current=a.credits>0,click=study)
                Box(Modifier.weight(1f)){
                    StarText(if(a.strict)"每段还须精准。收尾多得 2 墨和 1 帖。" else "每锤至多推进一段。第六锤得 1 帖。",15,cyan,lines=2)
                }
            }else StarText("试试默认三招。依次落锤，第三锤收尾得灵墨。",17,cyan)
        }
    }else StarText("本件已锁定。下次选料时可编排。"+if(a.strict)"本件为全精准。" else "",16,cyan)
}

@Composable
private fun ColumnScope.VerseOffer(s:ForgeSession,icons:ImageBitmap?,g:ForgeGame,a:Stanza,b:VerseBook,report:(String,Boolean)->Unit){
    val cards=remember(a){a.deck()}
    val left=a.left(g.day,b)
    StarText(if(a.room==0)"本契约二十四招全部满阶。" else if(cards.isEmpty())"启用炉诀并锻满六锤，或完成题签，即可获得招帖。"
        else "每次从下方任选一招。新招习得后，可在编排页点任一段替换。",16,honey)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        for(k in cards){
            val rank=a.rank(k)
            val next=rank+1
            Column(Modifier.weight(1f).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.SpaceEvenly){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    VerseIcon(icons,k.house,Modifier.size(53.dp))
                    StarText("${k.house.title} · ${k.title}",18,silk,true)
                }
                StarText(k.need,16,honey,true)
                StarText(k.effect(next),15,cyan,lines=2)
                Key(if(rank==0)"习得新招" else "升至 $next 阶",Modifier.fillMaxWidth(),rank==0){
                    s.verseStudy(k,rank)
                    report("${k.title} · $next 阶  "+if(k in a.moves)"已在连招中" else "选一段替换即可使用",true)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
        Key("换一组 · 余 $left",enabled=left>0 && cards.isNotEmpty() && a.reroll(g.day,b)!=a){
            s.verseAgain()
            report("",false)
        }
        StarText("契约内保留    已学 ${a.levels.count{it>0}} / 24 招    共 ${a.levels.sum()} / 72 阶",16,silk)
    }
}

@Composable
private fun ColumnScope.ChooseMove(s:ForgeSession,icons:ImageBitmap?,a:Stanza,index:Int,close:()->Unit){
    var house by remember{mutableStateOf(a.moves[index].house)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        for(h in VerseHouse.entries)Key(h.title,Modifier.weight(1f),house==h){house=h}
        Key("取消",click=close)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
        VerseIcon(icons,house,Modifier.size(40.dp))
        StarText("替换第 ${index+1} 段 · ${a.moves[index].title}      在列的招式会与本段互换。",17,honey)
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        for(k in VerseMove.entries.filter{it.house==house}){
            val rank=a.rank(k)
            val place=a.moves.indexOf(k)
            val tag=when{
                rank==0->"未习得"
                index==place->"当前段"
                place>=0->"换第 ${place+1} 段"
                else->"装上"
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(9.dp)){
                StarText(k.title+if(rank==0)"" else " $rank 阶",17,if(rank>0)honey else silk,true)
                Box(Modifier.weight(1f)){StarText("${k.need}   →   ${k.effect(rank.coerceAtLeast(1))}",16,silk,lines=2)}
                if(rank>0)StarText(a.slot(index,k).ending.title,16,cyan)
                Key(tag,Modifier.width(136.dp),place==index,rank>0 && place!=index){
                    s.verseSlot(index,k)
                    close()
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.VerseShelf(icons:ImageBitmap?,b:VerseBook){
    var group by remember{mutableIntStateOf(0)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        for((i,label)in listOf("同门","双响","三彩").withIndex()){
            val n=VerseEnding.entries.drop(i*4).take(4).count(b::knows)
            Key("$label  $n / 4",Modifier.weight(1f),group==i){group=i}
        }
    }
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.SpaceEvenly){
        for(e in VerseEnding.entries.drop(4*group).take(4)){
            val done=b.knows(e)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                VerseIcon(icons,e.house,Modifier.size(39.dp))
                StarText(e.title,18,if(done)honey else silk,true)
                StarText(e.recipe,16,silk)
                Box(Modifier.weight(1f)){StarText(e.benefit,15,cyan,lines=2)}
                StarText(if(done)"已登记" else "待收集",16,if(done)honey else silk)
            }
        }
    }
    StarText("收尾 ${b.complete} 次   三锤 ${b.quick} 次   全精准 ${b.strict} 次   题签 ${b.tests} 次   用过 ${Integer.bitCount(b.discovered)} / 24 招",16,honey)
}

@Composable
private fun ColumnScope.VerseStudies(s:ForgeSession,b:VerseBook){
    var page by remember{mutableIntStateOf(0)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        for((i,n)in listOf("起承转合","四门精进","题签与习招").withIndex()){
            Key(n,Modifier.weight(1f),i==page){page=i}
        }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
        for(k in VerseStudy.entries.drop(page*4).take(4)){
            val price=b.price(k)
            val level=b.rank(k)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                StarText("${k.title}  $level/3",17,honey,true)
                Box(Modifier.weight(1f)){StarText(k.detail,16,silk,lines=2)}
                Key(if(price==0)"已满阶" else "升级 · $price 墨",Modifier.width(152.dp),price>0 && price<=b.ink,
                    price>0 && price<=b.ink){s.verseInvest(k,level)}
            }
        }
    }
    StarText("当前 ${b.ink} 灵墨    持久保留 ${b.learned.sum()} / 36 阶    换招次数立即生效，其余在下一件生效。",16,cyan)
}

@Composable
private fun ColumnScope.VerseHelp(icons:ImageBitmap?){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        for(h in VerseHouse.entries){
            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                VerseIcon(icons,h,Modifier.size(47.dp))
                Column{
                    StarText(h.title,17,honey,true)
                    StarText(h.rule,14,cyan,lines=2)
                }
            }
        }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        val tips=listOf(
            "选料前开启炉诀。第一次可用听潮、红日和新芽练习，连续完成三锤就能收尾。启用后每件作品各可收尾一次。",
            "每锤只检查当前一段。没有满足条件就停在原段，下一锤接着来。落锤时看稳标记点或锤面直接命中都算精准。",
            "开启全精准后，每段还必须精准命中。收尾额外获得 2 灵墨和 1 招帖。没有满足条件的锤不会抹掉已完成的段落。",
            "收尾得 2 灵墨。每种收尾首次多得 4 灵墨和 1 印章。题签要求在前六锤收尾的当下满足指定条件，每天首次达成多得 3 灵墨和 1 招帖。",
            "第六锤还能得 1 招帖。每帖三选一，学新招或升一阶。选料时可自由调整顺序。在本份契约内保留招式和招帖。",
            "润色按剑值与本日目标中较低者计算。入神时每格额外蓄能改为延长 150 毫秒，有单独说明的招式按所列时长结算。火种与蓄能仍受原上限限制。"
        )
        tips.forEachIndexed{i,t->StarText("${i+1}   $t",16,if(i==0)honey else silk,lines=4)}
    }
}
