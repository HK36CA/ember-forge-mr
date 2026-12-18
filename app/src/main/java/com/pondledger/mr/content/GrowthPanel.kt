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
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val amber get()=ForgeSwatch.MenuGold.color
private val snow get()=ForgeSwatch.MenuCream.color
private val mint get()=ForgeSwatch.FrenzyIce.color
private val ink get()=ForgeSwatch.MenuDark.color

@Composable
private fun SchoolIcon(atlas:ImageBitmap?,school:School,modifier:Modifier){
    if(school==School.SPIRE){
        AtlasTile(cityAtlas(),10,modifier)
        return
    }
    if(school==School.MINE){
        MineralIcon(mineralAtlas(),Mineral.PRISM,modifier)
        return
    }
    if(school==School.MARKET){
        TaleIcon(marketAtlas(),0,modifier)
        return
    }
    if(school==School.TALES){
        TaleIcon(taleAtlas(),0,modifier)
        return
    }
    if(school==School.RELAY){
        GuardianIcon(guardianAtlas(),Guardian.BIRD,modifier)
        return
    }
    if(school==School.GARDEN){
        BloomIcon(bloomAtlas(),Bloom.MAGNOLIA,modifier)
        return
    }
    if(school==School.STANZA){
        VerseIcon(verseAtlas(),VerseHouse.FLAME,modifier)
        return
    }
    Canvas(modifier.clip(RoundedCornerShape(11.dp))){
        if(school==School.CIRCUIT){
            val r=size.minDimension*.46f
            drawCircle(ink,r)
            drawCircle(mint,r*.85f,style=androidx.compose.ui.graphics.drawscope.Stroke(r*.09f))
            for(p in listOf(androidx.compose.ui.geometry.Offset(r,0f),androidx.compose.ui.geometry.Offset(0f,r))){
                drawLine(mint,center-p,center+p,r*.12f)
                drawCircle(amber,r*.13f,center+p*.85f)
                drawCircle(amber,r*.13f,center-p*.85f)
            }
            drawCircle(amber,r*.34f)
            return@Canvas
        }
        val sheet=atlas ?:return@Canvas
        val w=sheet.width/4
        val h=sheet.height/3
        val index=school.ordinal
        drawImage(sheet,srcOffset=IntOffset(index%4*w,index/4*h),srcSize=IntSize(w,h),
            dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
private fun RowScope.OptionTile(title:String,subtitle:String,chosen:Boolean,icon:@Composable ()->Unit={},click:()->Unit){
    Button(onClick=click,modifier=Modifier.weight(1f).fillMaxHeight(),colors=ButtonDefaults.buttonColors(
        containerColor=if(chosen)amber else ForgeSwatch.MenuButton.color,
        contentColor=if(chosen)ink else snow)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),
            verticalAlignment=Alignment.CenterVertically){
            icon()
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                StarText(title,17,if(chosen)ink else snow,true)
                StarText(subtitle,15,if(chosen)ink else mint)
            }
        }
    }
}

@Composable
internal fun GrowthPanel(s:ForgeSession,all:List<Lesson>,tools:List<GiftHammer>,leave:()->Unit){
    val a=s.account
    val resources=LocalContext.current.resources
    val icons by produceState<ImageBitmap?>(null,resources){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(resources,R.drawable.growth_atlas)?.asImageBitmap()
        }
    }
    val learnable=remember(all){all.filter{it.ready}}
    val prizes=a.readyGoals().size+(0..2).count(a.archive.journal::ready)
    val initial=remember{all.firstOrNull{it.key==s.studyTarget}}
    val initialTool=remember{tools.firstOrNull{it.key==s.studyTarget}}
    var tab by remember{mutableIntStateOf(when{
        initialTool!=null->2
        initial!=null->1
        prizes>0->3
        learnable.isNotEmpty()->0
        else->1
    })}
    var branch by remember{mutableStateOf(initial?.school)}
    var focus by remember{mutableStateOf(initial?.key)}
    var gift by remember{mutableIntStateOf(initialTool?.id ?:tools.firstOrNull{!it.owned}?.id ?:39)}
    GuideFocus(when(tab){2->hammerGuideTopic(gift) ?: "free";3->"bounty";else->"growth"})
    var message by remember{mutableStateOf("")}
    SkyPanel{
        Header("成长手册",message.ifBlank{"${all.size} 项技艺    ${all.sumOf{it.rank}} / ${all.sumOf{it.cap}} 阶    金币 ${compactPoints(a.coins)}"},leave)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            val names=listOf("现在能学 · ${learnable.size}","全部路线 · ${School.entries.size}","免费锤 · ${tools.count{it.owned}}/${tools.size}","待领取 · $prizes")
            for((i,name) in names.withIndex())Key(name,Modifier.weight(1f),tab==i){
                tab=i
                branch=null
                focus=null
                message=""
            }
        }
        when{
            tab==3->Rewards(s){message=it}
            tab==2->ToolGuide(s,tools,gift,{gift=it})
            tab==1 && branch==null->{
                for(row in School.entries.chunked(4)){
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        for(track in row){
                            val list=all.filter{it.school==track}
                            val n=list.count{it.ready}
                            val label=if(n>0)"能学 $n 项" else "${list.sumOf{it.rank}} / ${list.sumOf{it.cap}} 阶"
                            OptionTile(track.title,label,n>0,
                                {SchoolIcon(icons,track,Modifier.size(38.dp))}){
                                branch=track
                                focus=(list.firstOrNull{it.ready} ?:list.first()).key
                                message=""
                            }
                        }
                    }
                }
            }
            else->{
                val rows=if(tab==0)learnable else all.filter{it.school==branch}
                if(rows.isEmpty()){
                    Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp,Alignment.CenterVertically),
                        horizontalAlignment=Alignment.CenterHorizontally){
                        StarText(if(all.all{it.full})"所有技艺已满阶" else "暂时没有可直接升级的技艺",23,amber,true)
                        StarText("选一条路线，查看获取方式和下一阶花费。也可以先拿免费锤。",17,snow)
                        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Key("查看全部路线",current=true){tab=1;branch=null;message=""}
                            Key("免费锤进度"){tab=2;message=""}
                        }
                    }
                }else{
                    val index=rows.indexOfFirst{it.key==focus}.coerceAtLeast(0)
                    val selected=rows[index]
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
                        ChoiceGrid(rows.size,index,if(tab==0)"当前可学" else selected.school.title,
                            {rows[it].name},{val r=rows[it];if(tab==0)r.school.title else "${r.rank}/${r.cap} 阶"+if(r.ready)" · 可升" else ""}){
                            focus=rows[it].key
                            message=""
                        }
                        key(selected.key,selected.rank){
                            LessonDetail(s,selected,icons){
                                message="已学会 ${selected.name}  ${selected.rank+1} 阶"
                                focus=selected.key
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.ChoiceGrid(count:Int,index:Int,title:String,name:(Int)->String,
                                info:(Int)->String,pick:(Int)->Unit){
    val page=index/6
    val pages=(count+5)/6
    Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        for(r in 0..2){
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(c in 0..1){
                    val id=page*6+r*2+c
                    if(id<count)OptionTile(name(id),info(id),id==index){pick(id)}
                    else Spacer(Modifier.weight(1f))
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween){
            if(pages>1)Key("上一页"){pick((page+pages-1)%pages*6)}
            StarText("$title   ${page+1}/$pages",16,amber,true)
            if(pages>1)Key("下一页"){pick((page+1)%pages*6)}
        }
    }
}

private fun ForgeSession.visitSchool(branch:School){
    when(branch){
        School.GUILD->details(Page.GUILD)
        School.CORE->coreShortcut()
        School.KIT->kitPanel()
        School.PRISM->details(Page.PRISM)
        School.JEWEL->openJewels()
        School.LAMP->details(Page.WISHES)
        School.REEF->seaGuide()
        School.TIDE->concert()
        School.TOUR->details(Page.COLLECTION)
        School.SKY->details(Page.SKY)
        School.GALA->details(Page.GALA)
        School.RAIL->details(Page.RAIL)
        School.CIRCUIT->details(Page.CIRCUIT)
        School.STANZA->details(Page.STANZA)
        School.GARDEN->details(Page.GARDEN)
        School.RELAY->details(Page.RELAY)
        School.TALES->details(Page.TALES)
        School.MARKET->details(Page.MARKET)
        School.MINE->details(Page.MINE)
        School.SPIRE->details(Page.SPIRE)
    }
}

@Composable
private fun RowScope.LessonDetail(s:ForgeSession,l:Lesson,icons:ImageBitmap?,learned:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    val pinned=l.key==s.studyTarget
    val funds=if(l.currency=="金币")compactPoints(s.account.coins) else l.balance.toString()
    Column(Modifier.weight(1.06f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            SchoolIcon(icons,l.school,Modifier.size(52.dp))
            Column(Modifier.weight(1f)){
                StarText("${l.name}   ${l.rank} / ${l.cap} 阶",19,amber,true)
                StarText("${l.school.title}  $funds ${l.currency}",16,mint)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
            StarText(l.text,17,snow,lines=4)
            StarText(l.school.hint,15,ForgeSwatch.MenuMuted.color,lines=3)
        }
        if(!l.full)StarText("下一阶  ${l.price}",16,amber,true)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            if(confirm){
                Key("取消"){confirm=false}
                Key("确认花费  ${l.price}",Modifier.weight(1f),current=true){
                    confirm=false
                    if(s.trainLesson(l))learned()
                }
            }else{
                Key(if(pinned)"取消追踪" else "钉主页",current=pinned){s.trackLesson(l.key)}
                Key(l.state,Modifier.weight(1f),l.ready,l.ready){confirm=true}
            }
        }
        if(!confirm)Key("前往${l.school.title}",Modifier.fillMaxWidth()){s.visitSchool(l.school)}
    }
}

@Composable
private fun ColumnScope.ToolGuide(s:ForgeSession,tools:List<GiftHammer>,gift:Int,pick:(Int)->Unit){
    val index=tools.indexOfFirst{it.id==gift}.coerceAtLeast(0)
    val prize=tools[index]
    val craft=HammerCraft[gift]
    val pinned=s.studyTarget==prize.key
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(15.dp)){
        ChoiceGrid(tools.size,index,"进度奖励",{HammerCraft[tools[it].id].title},
            {val t=tools[it];if(t.owned)"已拥有" else "${t.done}/${t.goal}  ${t.source}"}){pick(tools[it].id)}
        Column(Modifier.weight(1.06f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                EquipmentPreview(SkinSlot.HAMMER,HammerCraft.colors(gift),gift,Modifier.width(135.dp).height(66.dp))
                Column{
                    StarText(craft.title,20,amber,true)
                    StarText(if(prize.owned)"已拥有 · 可直接装备" else "进度  ${prize.done} / ${prize.goal} · 自动获得",16,mint)
                }
            }
            key(gift){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    StarText(craft.effect,17,snow,lines=3)
                    StarText(prize.path,16,amber,lines=3)
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Key(if(pinned)"取消追踪" else "钉在主页",Modifier.weight(1f),pinned){s.trackLesson(prize.key)}
                Key(if(prize.owned)"预览与装备" else "去商店预览",Modifier.weight(1f)){s.viewGift(gift)}
            }
            Key(when(gift){
                in 33..38->"前往百工擂台"
                in 39..41->"前往镶嵌练习"
                in 42..44->"查看四时工单"
                in 45..47->"前往时轮长旅"
                in 48..50->"前往星灯织阵"
                in 51..53->"前往天穹藏阁"
                in 54..56->"查看炉诀终章"
                in 60..62->"前往薪火接力"
                in 63..65, in 72..74, in 78..80, in 84..86->"查看万象器谱"
                in 66..71->"前往万灯归途"
                in 75..77->"查看精准与连击"
                in 81..83->"查看三段风印"
                else->"前往琉光花圃"
            },Modifier.fillMaxWidth(),current=true){
                when(gift){
                    in 33..38->s.details(Page.GALA)
                    in 39..41->s.openJewels()
                    in 42..44->s.seasonPage()
                    in 45..47->s.details(Page.RAIL)
                    in 48..50->s.details(Page.CIRCUIT)
                    in 51..53->s.cabinets()
                    in 54..56->s.details(Page.STANZA)
                    in 60..62->s.details(Page.RELAY)
                    in 63..65, in 72..74, in 78..80, in 84..86->s.journal(1)
                    in 66..71->s.details(Page.TALES)
                    in 75..77->s.academy.openAt("precision")
                    in 81..83->s.academy.openAt("wind")
                    else->s.details(Page.GARDEN)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Rewards(s:ForgeSession,report:(String)->Unit){
    val a=s.account
    val goals=a.readyGoals()
    val today=s.today
    val journal=a.archive.journal
    val preview=a.collectGuide(today)
    val coins=preview.coins-a.coins
    val stamps=preview.guild.stamps-a.guild.stamps
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(22.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            StarText("匠人生涯   ·   ${goals.size} 项可领",21,amber,true)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                for(role in CraftRole.entries){
                    val items=goals.filter{it.role==role}
                    val progress=a.career.count(role)
                    val line=if(items.isEmpty())"$progress / 6" else items.joinToString("、"){it.title}
                    StarText("${role.title}     $line",17,if(items.isNotEmpty())mint else snow,lines=3)
                }
            }
            Key("查看生涯与职业",Modifier.fillMaxWidth()){s.details(Page.CAREER)}
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            StarText("今日悬赏   ·   全部完成另得 2 印章",20,amber,true)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
                journal.orders.forEachIndexed{i,order->
                    val progress=when{
                        journal.paid(i)->"已领取"
                        journal.ready(i)->"+${order.fee} 金币"
                        else->"${journal.counts[i]} / ${order.goal}"
                    }
                    StarText("${order.title}     $progress",17,if(journal.ready(i))mint else snow,lines=2)
                }
            }
            Key("查看悬赏",Modifier.fillMaxWidth()){s.journal(0)}
        }
    }
    Key(if(preview==a)"暂无待领取奖励" else "全部领取    $coins 金币   ·   $stamps 印章",Modifier.fillMaxWidth(),
        current=preview!=a,enabled=preview!=a){
        s.claimGuide()
        val received=s.account.coins-a.coins
        if(received.signum()>0)report("已领  $received 金币   ·   ${s.account.guild.stamps-a.guild.stamps} 印章")
    }
}
