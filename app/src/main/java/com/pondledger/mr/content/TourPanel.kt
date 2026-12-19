package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val honey get()=ForgeSwatch.MenuGold.color
private val azure get()=ForgeSwatch.FrenzyIce.color
private val mist get()=ForgeSwatch.MenuMuted.color
private val seats=listOf("左","中","右")
private fun rating(n:Int)="★".repeat(n)+"☆".repeat(3-n)

@Composable
internal fun TourPanel(s:ForgeSession) {
    val book=s.account.archive.tour
    var tab by remember{mutableIntStateOf(if(book.seats.any{it.isNotBlank()})1 else 0)}
    var hall by remember{mutableIntStateOf(book.show/3)}
    SkyPanel {
        Header("百器巡展",currentAward(s) ?: "巡展 ${book.stars}/36 星    可用 ${book.unspent} 星    馆藏 ${s.account.collection.size} 件",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            listOf("展馆一览","布展 · ${book.current.title}","巡展研习").forEachIndexed{i,label->
                Key(label,Modifier.weight(if(i==1)1.3f else 1f),tab==i){tab=i}
            }
        }
        when(tab){
            0->{
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Exhibit.halls.forEachIndexed{i,h->
                        Key("$h ${book.hall(i)}/9",Modifier.weight(1f),hall==i){hall=i}
                    }
                }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    repeat(3){i->
                        val id=hall*3+i
                        val show=Exhibit.shows[id]
                        val open=book.unlocked(id)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                            Box(Modifier.width(115.dp)){StarText(show.title,18,honey,true)}
                            Box(Modifier.width(65.dp)){StarText(rating(book.medals[id]),18,azure)}
                            Box(Modifier.weight(1f)){StarText(show.seats.joinToString("  ·  "){it.label},16,lines=2)}
                            Key(if(open)"前往布展" else "前场需两星",Modifier.width(145.dp),book.show==id,open){
                                s.visitShow(id)
                                tab=1
                            }
                        }
                    }
                }
                StarText("每馆首场开放，前场两星解锁下一场。本馆累计六星可获「${StarGlaze.entries[StarGlaze.SAFFRON.ordinal+hall].title}」。",16,azure,lines=2)
            }
            1->ArrangeExhibit(s,book)
            2->Lessons(s,book)
        }
    }
}

@Composable
private fun ColumnScope.ArrangeExhibit(s:ForgeSession,b:TourBook){
    val collection=s.account.collection
    val trio=remember(b.seats,collection){b.lineup(collection)}
    var selected by remember(b.show){mutableIntStateOf(trio.indexOfFirst{it==null}.coerceAtLeast(0))}
    var only by remember{mutableStateOf(false)}
    val rule=b.current.seats[selected]
    val ordered=remember(collection){s.account.exhibition}
    val candidates=remember(rule,only,ordered){if(only)ordered.filter(rule.match) else ordered}
    val score=b.starsOf(trio)
    val ready=trio.all{it!=null} && b.seats.distinct().size==3
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        seats.forEachIndexed{i,label->
            val seat=b.current.seats[i]
            val mark=when(trio[i]?.let(seat.match)){true->"★";false->"☆";null->"空"}
            Key("$label · ${seat.label}  $mark",Modifier.weight(1f),selected==i){selected=i}
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(13.dp)){
        Column(Modifier.weight(.42f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
            val item=trio[selected]
            if(item!=null){
                BladePreview(item.showLook,Modifier.fillMaxWidth().weight(1f))
                StarText(item.look.formName+" · "+item.showLook.styleName,16,azure,true)
            }else{
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center){
                    StarText(if(collection.size<3)"先收藏三件不同的作品。锻造首锤显形后就能收藏。"
                        else "从右侧选择藏品。选择已上展的作品可互换位置。",17,azure,lines=3)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                Key(if(only)"显示全部" else "只看匹配",current=only){only=!only}
                Key("撤下",enabled=item!=null){s.arrange(selected,"")}
            }
        }
        key(b.show,selected,only){
            LazyColumn(Modifier.weight(.58f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(4.dp)){
                if(candidates.isEmpty())item{StarText(if(only)"还没有符合条件的馆藏。可以先用其他展品开幕。"
                    else "星轨试炼和五曜刻印的纪念品也能参展。",17,mist,lines=3)}
                itemsIndexed(candidates){idx,item->
                    val seat=b.seats.indexOf(item.id)
                    val tag=if(seat>=0)"${seats[seat]}位" else "#${idx+1}"
                    val badge=if(rule.match(item))"★" else "☆"
                    Key("$badge $tag   ${item.look.formName}  ·  ${item.showLook.styleName}  +${item.grade}",
                        Modifier.fillMaxWidth(),seat==selected){
                        s.arrange(selected,item.id)
                        if(seat<0){
                            val free=trio.indices.firstOrNull{it!=selected && trio[it]==null}
                            if(free!=null)selected=free
                        }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.weight(1f)){
            StarText(if(ready)"预计 ${rating(score)}   纪录 ${b.medals[b.show]} 星    本次新增 ${b.bonus(score)} 金币"
                else "每个匹配展位得一星。参展保留藏品，可跨场复用。",16,honey,true,2)
        }
        Key(if(ready)"开幕 · 实景看展" else "还差 ${trio.count{it==null}} 件",current=ready,enabled=ready,click=s::curtain)
    }
}

@Composable
private fun ColumnScope.Lessons(s:ForgeSession,b:TourBook) {
    var chosen by remember{mutableStateOf(GalleryStudy.FORMS)}
    for(row in GalleryStudy.entries.chunked(3)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            for(topic in row)Key("${topic.title}   ${b.level(topic)}/3",Modifier.weight(1f),chosen==topic){chosen=topic}
        }
    }
    val level=b.level(chosen)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
        StarText("${chosen.title}  ·  ${chosen.lesson}",19,azure,true,2)
        StarText("巡展每新得一星就多一颗可用星。三阶依次消耗 1、2、3 星。全部三星能学满六门。",16,mist,lines=2)
    }
    Key(if(level==3)"已满阶" else "研习${chosen.title}  ·  ${level+1} 星",Modifier.fillMaxWidth(),
        level<3 && b.unspent>level,level<3 && b.unspent>level){s.studyExhibit(chosen)}
}

@Composable
internal fun ExhibitPanel(s:ForgeSession){
    val t=s.account.archive.tour
    val trio=remember(s.account.collection,t.seats){t.lineup(s.account.collection)}
    SkyPanel{
        Header(t.current.title,currentAward(s) ?: "${rating(t.starsOf(trio))}    ${s.exhibitReport}",s::back)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            trio.forEachIndexed{i,item->
                val rule=t.current.seats[i]
                val met=item!=null && rule.match(item)
                Column(Modifier.weight(1f).fillMaxHeight().background(azure.copy(alpha=.06f),RoundedCornerShape(15.dp))
                    .padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                    StarText((if(met)"★ " else "☆ ")+rule.label,18,if(met)honey else mist,true)
                    if(item!=null){
                        BladePreview(item.showLook,Modifier.fillMaxWidth().weight(1f))
                        StarText(item.look.formName,19,azure,true)
                        StarText(item.showLook.styleName,16)
                    }
                }
            }
        }
        StarText("三件作品已陈列在铁砧上方。隐藏面板后可在工坊中拍一张合影。",16,mist)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Key("返回布展",click=s::back)
            Key("隐藏面板 12 秒",current=true,click=s::frameShot)
            Spacer(Modifier.weight(1f))
            Key(if(s.viewAngle<0)"定格正面" else "转 90°",current=s.viewAngle>=0,click=s::turnSword)
            Key("自动旋转",current=s.viewAngle<0,click=s::spinSword)
        }
    }
}
