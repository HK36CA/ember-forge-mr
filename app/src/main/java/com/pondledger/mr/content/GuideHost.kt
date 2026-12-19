package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import kotlin.math.*

/** Keep this exhaustive. Adding a game page requires choosing its first help topic. */
internal fun guideFor(page:Page):String=when(page){
    Page.HOME->"welcome"; Page.TABLE->"pick"; Page.PAUSE->"pause"; Page.DEVICES->"device"
    Page.GUIDE->"guide"; Page.BOOK->"relic"; Page.REPLACE->"replace"; Page.WORKSHOP->"layout"
    Page.SHOP->"shop"; Page.COLLECTION->"collection"; Page.INHERIT->"inherit"
    Page.ACHIEVEMENTS->"achievement"; Page.GUILD->"guild"; Page.SHOWCASE->"show"
    Page.TRACKS->"track"; Page.TRIAL->"perform"; Page.RECAP->"recap"; Page.JOURNAL->"bounty"
    Page.EXPEDITION->"expedition"; Page.PATH->"path"; Page.VISTAS->"vista"; Page.PRISM->"prism"
    Page.ETCHING->"etch"; Page.LETTERS->"letters"; Page.SPIRITS->"spirits"; Page.CATCH->"catch"
    Page.OATH->"oath"; Page.TOUR->"tour"; Page.TRIO->"trio"; Page.CAREER->"career"
    Page.WISHES->"wish"; Page.SKY->"sky"; Page.ARTS->"arts"; Page.CONCERT->"tide"
    Page.REEF->"reef"; Page.GALA->"gala"; Page.HAND->"hand"; Page.KIT->"kit"; Page.JEWELS->"jewels"
    Page.SEASONS->"season"; Page.RAIL->"rail"; Page.CIRCUIT->"circuit"; Page.CABINET->"cabinet"
    Page.SET_VIEW->"set"; Page.STANZA->"verse"; Page.GARDEN->"garden"; Page.RELAY->"relay"
    Page.TALES->"tales"; Page.MARKET->"market"; Page.MINE->"mine"; Page.SPIRE->"spire"; Page.DOJO->"dojo"
    Page.SEAL->"seal"
}

internal fun tableArticle(g:ForgeGame):String=when{
    g.pickingCard->"hand"
    g.council->"council"
    g.airborne && g.inHarbor->"cargo"
    else->when(g.phase){
        Phase.GIFT->"gift"
        Phase.MATERIAL->if(g.held>=0)"place" else if(g.airborne)"cargo" else if(g.tournament)"gala" else "pick"
        Phase.FORGE->when{
            g.strikes==0->"strike"
            g.isFrenzy || g.charge>=10->"heat"
            g.canQuench->"temper"
            g.airborne->"cargo"
            g.tournament->"gala"
            g.tribute>=g.quota->"sell"
            else->"offer"
        }
        Phase.RELICS->if(g.merchantHere)"merchant" else "exchange"
        Phase.DUSK->if(g.airborne)"cargo" else if(g.tournament)"gala" else "bell"
        Phase.DRAGON->"dragon"
        Phase.WON, Phase.LOST, Phase.FREED->if(g.airborne)"sky" else if(g.tournament)"gala" else "end"
    }
}

private class ReadingPlace { var id by mutableStateOf<String?>(null) }
private val localPlace=staticCompositionLocalOf<ReadingPlace?>{null}

@Composable
internal fun GuideFocus(id:String){
    val owner=localPlace.current ?: return
    DisposableEffect(id,owner){
        owner.id=id
        onDispose { if(owner.id==id)owner.id=null }
    }
}

@Composable
internal fun HelpButton(s:ForgeSession,override:String?=null,label:String="指引"){
    val owner=localPlace.current
    Key(label){
        val topic=override ?: owner?.id ?: openingTopic(s)
        if(s.page==Page.SEAL)s.pauseSeal()
        s.academy.openAt(topic)
    }
}

private fun openingTopic(s:ForgeSession):String{
    if(s.page==Page.DOJO)return s.dojo.article
    if(s.page==Page.SEAL)return when(s.seal?.step){
        SealStep.PLAY,SealStep.RETRY->"seal_path"
        SealStep.FINISH->"seal_book"
        else->"seal"
    }
    s.lesson?.let{return it.article}
    if(s.page==Page.TABLE)s.game?.let{return tableArticle(it)}
    if(s.page==Page.HOME)return when(s.homeTab){
        0->"map";1->"contract";2->"trials";3,6->"growth";4->"collection";5->"guide";else->"welcome"
    }
    if(s.page==Page.VISTAS && s.vista==WorkshopVista.KITE)return "kite"
    if(s.page==Page.VISTAS && s.vista==WorkshopVista.THUNDER)return "thunder"
    return guideFor(s.page)
}

private fun returnToGame(s:ForgeSession){
    val b=s.academy
    if(b.returnToClass){
        b.rememberPlace()
        b.school()
        return
    }
    // The conductor stores absolute deadlines. A fresh count-in retains every scored note.
    if(s.page==Page.DOJO && s.dojo.playing)s.dojo.breakBeat()
    if(s.page==Page.TRIAL)s.trials.run?.let{s.trials.begin(it)}
    b.dismiss()
    if(s.page==Page.GUIDE)s.back()
}

@Composable
internal fun GuideHost(s:ForgeSession,content:@Composable ()->Unit){
    val book=s.academy
    val location=remember(s.page,s.homeTab){ReadingPlace()}
    val main=s.page==Page.HOME && s.homeTab<=5 && location.id!="saves"
    val work=s.page==Page.TABLE && s.game?.let{
        !it.council && !it.pickingCard && !it.inHarbor &&
            !((it.airborne || it.tournament) && it.phase in listOf(Phase.LOST,Phase.WON))
    }==true
    val nativeHelp=main || s.page==Page.DOJO || s.page==Page.SEAL || s.lesson!=null || work || s.page==Page.GUIDE || s.page==Page.VISTAS
    CompositionLocalProvider(localPlace provides location){
        Box(Modifier.fillMaxSize()){
            // Measure without placement while the handbook is in front. No pointer targets, no lost scroll positions.
            Box(Modifier.fillMaxSize().layout { measurable,constraints->
                val child=measurable.measure(constraints)
                val gap=if(nativeHelp)0 else 84.dp.roundToPx()
                val scale=(child.width-gap).toFloat()/child.width.coerceAtLeast(1)
                layout(child.width,child.height){
                    if(!book.open)child.placeWithLayer(0,((1f-scale)*child.height/2).roundToInt()){
                        scaleX=scale
                        scaleY=scale
                        transformOrigin=TransformOrigin(0f,0f)
                    }
                }
            }){content()}
            if(!book.open && !nativeHelp){
                val id=location.id ?: openingTopic(s)
                val topic=guideById.getValue(id)
                val group=sectionFor(id)
                Column(Modifier.align(Alignment.CenterEnd).width(87.dp).padding(end=9.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(13.dp)){
                    GuideSeal(fieldGuide.indexOf(group))
                    StarText(topic.name,16,lanternGold,true,3)
                    Key("指引",Modifier.fillMaxWidth().height(54.dp),current=id !in book.read){book.openAt(id)}
                    Key("目录",Modifier.fillMaxWidth().height(50.dp)){book.openAt(id,index=true)}
                }
            }
            when(book.view){
                BookView.COURSES->CourseShelf(s)
                BookView.INDEX->GuideIndex(s)
                BookView.TOPICS->GuideDirectory(s)
                BookView.ARTICLE->GuideArticle(s)
                null->Unit
            }
        }
    }
}

@Composable
internal fun GuideSeal(department:Int,modifier:Modifier=Modifier.size(51.dp)){
    val accent=forgeTints[department]
    Canvas(modifier){
        val r=size.minDimension/2
        val c=center
        val line=maxOf(1.4.dp.toPx(),r*.079f)
        fun p(x:Float,y:Float)=c+Offset(x*r,y*r)
        fun segment(x:Float,y:Float,u:Float,v:Float)=drawLine(accent,p(x,y),p(u,v),line)
        drawCircle(accent.copy(alpha=.13f),r*.93f,style=Stroke(line))
        repeat(8){i->
            val a=i*PI/4
            val d=Offset(cos(a).toFloat(),sin(a).toFloat())*r
            drawLine(accent.copy(alpha=.70f),c+d*.81f,c+d*.96f,line)
        }
        when(department){
            0->{ // Open book
                for(i in listOf(-1f,1f)){
                    segment(0f,-.25f,i*.5f,-.4f)
                    segment(i*.5f,-.4f,i*.5f,.3f)
                    segment(i*.5f,.3f,0f,.46f)
                }
                segment(0f,-.25f,0f,.46f)
            }
            1->{ // Hammer
                segment(-.27f,.53f,.1f,-.22f)
                segment(-.4f,-.27f,.42f,.13f)
                segment(-.25f,-.55f,.56f,-.15f)
                segment(-.4f,-.27f,-.25f,-.55f)
                segment(.42f,.13f,.56f,-.15f)
            }
            2->{
                drawCircle(accent,r*.45f,style=Stroke(line))
                drawCircle(accent,r*.14f)
                segment(-.62f,0f,-.28f,0f);segment(.28f,0f,.62f,0f)
                segment(0f,-.62f,0f,-.28f);segment(0f,.28f,0f,.62f)
            }
            3->{
                segment(0f,.56f,0f,-.52f)
                for(i in listOf(-1f,1f)){
                    segment(0f,.27f,.44f*i,-.02f)
                    segment(.44f*i,-.02f,.48f*i,-.35f)
                    segment(.48f*i,-.35f,0f,-.10f)
                }
            }
            4->{
                segment(-.52f,-.16f,.52f,-.16f)
                for(i in listOf(-1f,1f)){
                    segment(i*.52f,-.16f,0f,.57f)
                    segment(i*.52f,-.16f,i*.29f,-.47f)
                    segment(i*.29f,-.47f,0f,.57f)
                    segment(i*.29f,-.47f,0f,-.47f)
                }
            }
            else->{
                drawCircle(accent,r*.2f,style=Stroke(line))
                for(i in listOf(-1f,1f)){
                    segment(-.6f,0f,0f,.39f*i)
                    segment(.6f,0f,0f,.39f*i)
                }
            }
        }
    }
}

@Composable
private fun BookHeading(s:ForgeSession,title:String,back:String?=null,onBack:()->Unit={}){
    KeyRow{
        SparkMark()
        Box(Modifier.weight(1f)){StarText(title,24,lanternGold,true)}
        if(back!=null)Key(back,click=onBack)
        Key(when{
            s.academy.returnToClass->"回到学堂"
            s.page==Page.TRIAL->"回去起拍"
            else->"回到原页"
        }){returnToGame(s)}
    }
}

@Composable
private fun GuideIndex(s:ForgeSession){
    val book=s.academy
    val recent=book.recent?.let{guideById[it]}
    SkyPanel{
        BookHeading(s,"工坊指引   /   已读 ${book.read.count{it in guideById}} · ${guideById.size}")
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(23.dp)){
            Column(Modifier.width(250.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                KilnArt(0,Modifier.fillMaxWidth().weight(1f),lesson=true)
                Key("当前 · "+guideById.getValue(book.source).name,Modifier.fillMaxWidth(),true){book.article(book.source)}
                if(recent!=null)Key("续读 · "+recent.name,Modifier.fillMaxWidth()){book.article(recent.id,book.recentPage)}
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                StarText("选一个主题，查看分步操作。",19)
                DoorGrid(fieldGuide.map { group->
                    KilnLink(group.name,"已读 ${group.rows.count{it.id in book.read}} / ${group.rows.size}"){
                        book.topics(group.rows.first().id)
                    }
                },emblems=fieldGuide.indices.toList())
            }
        }
    }
}

@Composable
private fun GuideDirectory(s:ForgeSession){
    val b=s.academy
    val group=sectionFor(b.topic)
    val pages=group.rows.toList().chunked(6)
    val page=b.leaf.coerceIn(0,pages.lastIndex)
    SkyPanel{
        BookHeading(s,"工坊指引   /   ${group.name}","分类目录",b::directory)
        KilnProgress(page,pages.size)
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(22.dp)){
            Column(Modifier.width(242.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                KilnArt(group.tile,Modifier.weight(1f).fillMaxWidth())
                KeyRow{
                    Key("前页",Modifier.weight(1f),enabled=page>0){b.leaf=page-1}
                    StarText("${page+1}/${pages.size}",16,seaGlass,true)
                    Key("后页",Modifier.weight(1f),enabled=page<pages.lastIndex){b.leaf=page+1}
                }
            }
            Box(Modifier.weight(1f)){
                DoorGrid(pages[page].map { entry->
                    KilnLink(entry.name,when(entry.id){
                        b.source->"当前功能"
                        in b.read->"已读"
                        else->"三步指引"
                    }){b.article(entry.id)}
                },pages[page].indexOfFirst{it.id==b.source})
            }
        }
    }
}

@Composable
private fun GuideArticle(s:ForgeSession){
    val b=s.academy
    val topic=guideById.getValue(b.topic)
    val group=sectionFor(topic.id)
    val position=group.rows.indexOfFirst{it==topic}
    val page=b.step
    val next=group.rows.getOrNull(position+1)
    val lessonArt=when(topic.id){
        "pick","place","strike","input"->page+1
        "heat","temper","precision","eyeRelic","device","twin","swallowTools","swallowArt"->3
        "offer","sell","exchange","collect"->4
        "bell","gift"->5
        "welcome","guide"->0
        else->null
    }
    SkyPanel{
        BookHeading(s,"工坊指引   /   ${group.name}","分类目录",b::directory)
        KilnProgress(page,3)
        Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.width(238.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
                val plate=Modifier.weight(1f).fillMaxWidth()
                when(topic.id){
                    "seal","seal_path","seal_book"->SealArticleArt(s,topic.id,plate)
                    "tracker_r2"->{
                        R2ArticleArt(plate)
                        StarText("参考起点  ·  Y −114 mm",17,seaGlass,true)
                    }
                    "tracker","tracker_mount","tracker_aim"->{
                        val mount=when{
                            topic.id=="tracker_mount" && page==0->TrackerMount.HAND
                            topic.id=="tracker_mount" && page==1->TrackerMount.HEAD
                            else->s.rig.profile(s.rig.side).mount
                        }
                        TrackerArt(mount,plate)
                    }
                    "tracker_offset","tracker_try"->{
                        // Static teaching example only. It never enters the live run or the score book.
                        val example=remember{
                            DojoRun(DojoCourse.FREE,DojoSetup(),tail=listOf(
                                DojoMark(100,4,-.029f,-.008f),DojoMark(300,4,-.033f,.006f),DojoMark(500,4,-.024f,.002f)
                            ))
                        }
                        ImpactDial(example,plate)
                        StarText("示例 · 三锤偏左，向右调",16,seaGlass,true)
                    }
                    else->GuidePlate(topic.id,lessonArt ?: group.tile,plate,lesson=lessonArt!=null)
                }
                Key("本章 ${group.rows.size} 篇",Modifier.fillMaxWidth()){b.topics(topic.id,position/6)}
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.SpaceEvenly){
                StarText(topic.path,17,seaGlass,true,2)
                StarText(topic.name,32,warmWhite,true)
                StarText(listOf("01   准备","02   操作","03   结果与提醒")[page],18,lanternGold,true)
                StarText(topic.copyAt(page),20,lines=4)
                KeyRow{
                    Key("上一步",Modifier.weight(1f),enabled=page>0){b.step=page-1}
                    if(page==2 && next!=null)Key("读下一篇",Modifier.weight(1.1f)){
                        b.finishReading()
                        b.article(next.id)
                    }
                    Key(if(page<2)"下一步" else "读完并返回",Modifier.weight(1.3f),true){
                        if(page<2)b.step=page+1 else{
                            b.finishReading()
                            returnToGame(s)
                        }
                    }
                }
            }
        }
    }
}

/** A fixed example on this sword. Reading the colour order never equips the example. */
@Composable
private fun SealArticleArt(s:ForgeSession,id:String,modifier:Modifier){
    val original=s.sealSword?.look ?: remember{BladeLook(17L,form=0)}
    // 朱焰, 碧潮, 紫电 in that order.
    val code=5
    Column(modifier,verticalArrangement=Arrangement.SpaceEvenly,horizontalAlignment=Alignment.CenterHorizontally){
        if(id=="seal_path"){
            val positions=listOf("左端","偏左","中央","偏右","右端")
            for(ink in SealInk.entries){
                StarText(ink.title,17,lanternGold,true)
                StarText(ink.path.joinToString(" → "){positions[it]},16,seaGlass,true)
            }
        }else if(id=="seal"){
            val parts=listOf("刃色","金饰","辉光")
            for((i,ink) in SealInk.entries.withIndex()){
                StarText("第${i+1}火   "+parts[i]+"   ·   "+ink.title,16,seaGlass,true)
                BladePreview(SwordSeals.preview(original,code,i+1),Modifier.weight(1f).fillMaxWidth())
            }
        }else{
            StarText("原貌",17,quietBlue,true)
            BladePreview(original,Modifier.weight(1f).fillMaxWidth())
            StarText("示例   ·   "+SwordSeals.title(code),17,lanternGold,true)
            BladePreview(SwordSeals.preview(original,code),Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** The R2 puck is above the head. Measure to the underside of the soft pad, not the grip. */
@Composable
private fun R2ArticleArt(modifier:Modifier){
    val light=seaGlass
    val metal=quietBlue
    val pad=lanternGold
    val base=warmWhite
    Canvas(modifier.semantics{contentDescription="R2 侧视图，从顶部追踪器中心向下量到软底下沿"}){
        val scale=min(size.width/234f,size.height/166f)
        if(scale<=0f)return@Canvas
        fun p(x:Int,y:Int)=center+Offset((x-117)*scale,(y-83)*scale)
        fun line(x:Int,y:Int,u:Int,v:Int,c:Color=metal,w:Int=4){
            drawLine(c,p(x,y),p(u,v),w*scale,StrokeCap.Round)
        }
        // Side profile, with the handle shortened to give the two endpoints more room.
        line(14,67,102,67,metal,17)
        line(15,67,62,67,base,22)
        repeat(5){line(19+it*10,58,19+it*10,76,metal,3)}
        line(94,65,106,41)
        line(106,41,178,41)
        line(178,41,172,101)
        line(172,101,157,122)
        line(94,67,112,105)
        line(112,105,127,122)
        line(142,42,142,64)
        line(142,64,127,84,pad)
        line(127,84,142,105,pad)
        line(142,105,157,84,pad)
        line(157,84,142,64,pad)
        line(142,105,142,122)
        line(114,34,170,34,pad,7)
        line(130,21,154,21,base,18)
        line(125,127,159,127,pad,11)
        line(120,141,164,141,base,13)
        for(y in listOf(21,148))line(142,y,220,y,light,2)
        drawCircle(light,7*scale,p(142,21),style=Stroke(3*scale))
        line(210,21,210,148,light,4)
        line(201,136,210,148,light,4)
        line(219,136,210,148,light,4)
    }
}
