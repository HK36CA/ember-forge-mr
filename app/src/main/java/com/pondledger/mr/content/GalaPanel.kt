package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
private val gild get()=ForgeSwatch.MenuGold.color
private val jade get()=ForgeSwatch.FrenzyIce.color
private val base get()=ForgeSwatch.MenuDark.color

@Composable
private fun portraits():ImageBitmap?{
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.gala_judges,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return sheet
}

@Composable
private fun JudgeArt(sheet:ImageBitmap?,j:Judge,modifier:Modifier,sub:String=""){
    val n=j.ordinal
    Box(modifier.clip(RoundedCornerShape(18.dp)).background(base)){
        Canvas(Modifier.fillMaxSize()){
            val art=sheet ?:return@Canvas
            val w=art.width/3
            val h=art.height/2
            val scale=maxOf(size.width/w,size.height/h)
            val dx=(size.width/scale).toInt().coerceIn(1,w)
            val dy=(size.height/scale).toInt().coerceIn(1,h)
            drawImage(art,srcOffset=IntOffset(n%3*w+(w-dx)/2,n/3*h+(h-dy)/3),srcSize=IntSize(dx,dy),
                dstSize=IntSize(size.width.toInt(),size.height.toInt()))
            if(sub.isNotEmpty())drawRect(Brush.verticalGradient(listOf(Color.Transparent,base.copy(alpha=.99f)),startY=size.height*.49f))
        }
        if(sub.isNotEmpty())Column(Modifier.align(Alignment.BottomStart).padding(13.dp)){
            StarText("${j.title} · ${j.school}",22,silk,true)
            StarText(sub,16,gild,true,2)
        }
    }
}

@Composable
private fun Ribbon(body:@Composable RowScope.()->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp),content=body)
}

@Composable
private fun Schools(j:Judge,onPick:(Judge)->Unit){
    Ribbon{for(f in Judge.entries)Key(f.school,Modifier.weight(1f),f==j){onPick(f)}}
}

@Composable
internal fun GalaLobby(s:ForgeSession){
    val log=s.account.archive.gala
    var tab by remember{mutableIntStateOf(0)}
    var judge by remember{mutableStateOf(Judge.ANVIL)}
    var div by remember{mutableStateOf(Division.COPPER)}
    var lesson by remember{mutableStateOf(GalaStudy.ENERGY)}
    val sheet=portraits()
    SkyPanel{
        Header("百工擂台","累计 ${log.total}/162 星    可用 ${log.credits} 星    夺冠 ${log.podiums} 次",s::back)
        Ribbon{
            listOf("报名参赛","常驻研习","评委与星釉","牌谱 ${Integer.bitCount(log.learned)}/30","赛制").forEachIndexed{i,name->
                Key(name,Modifier.weight(1f),i==tab){tab=i}
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            JudgeArt(sheet,judge,Modifier.width(235.dp).fillMaxHeight(),
                if(tab==2)"${StarGlaze.entries[judge.glaze].title} · ${log.badge(judge)}/7 星" else judge.epigraph)
            Column(Modifier.weight(1f).verticalScroll(key(tab){rememberScrollState()}),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(tab==0 || tab==2)Ribbon{
                    for(d in Division.entries)Key(d.title,Modifier.weight(1f),d==div){div=d}
                }
                when(tab){
                    0->{
                        val open=log.open(div)
                        StarText("门派偏好  ·  选牌时优先出现该派，三张成套",17,jade,true)
                        Schools(judge){judge=it}
                        StarText("成套  ·  ${judge.bonus}",17,silk,lines=2)
                        StarText("18 场，每场 3 胚。每三场决胜，三次失利出局。",16,gild,lines=2)
                        Key(if(open)"存档 ${s.activeSlot+1} · 报名${div.title}   目标 ${div.rate}%" else "累计 ${div.need} 星开放 · 还差 ${div.need-log.total}",
                            Modifier.fillMaxWidth(),open,open){s.compete(div,judge)}
                    }
                    1->{
                        val rank=log.ranks[lesson.ordinal]
                        val ready=rank<3 && log.credits>rank
                        for(group in GalaStudy.entries.chunked(3))Ribbon{
                            for(it in group)Key("${it.title} ${log.ranks[it.ordinal]}/3",Modifier.weight(1f),lesson==it){lesson=it}
                        }
                        StarText(lesson.rule,17,silk,lines=2)
                        Key(when{
                            rank==3->"已满阶"
                            ready->"消耗 ${rank+1} 星升阶 · 下届生效"
                            else->"还差 ${rank+1-log.credits} 星"
                        },Modifier.fillMaxWidth(),ready,ready){s.galaStudy(lesson)}
                    }
                    2->{
                        Schools(judge){judge=it}
                        for(b in Brief.entries.filter{it.judge==judge}){
                            val line="${b.ordinal+1}  ${b.nameplate}    ${log.track(div)[b.ordinal]} 星    ${b.requirement}"
                            StarText(line,16,if(b.decisive)gild else silk,b.decisive,2)
                        }
                        StarText("同一擂级累计 5 星送${HammerCraft[33+judge.ordinal].title}，7 星解锁星釉。",16,jade,lines=2)
                    }
                    3->{
                        Schools(judge){judge=it}
                        for(c in GalaCard.entries.filter{it.family==judge}){
                            val known=log.learned(c)
                            StarText("${if(known)"已选" else "未选"}    ${c.title}    ${c.rule}",17,if(known)gild else silk,known,2)
                        }
                        StarText("三张成套 · ${judge.bonus}",16,jade,lines=2)
                    }
                    else->{
                        StarText("先选牌，再去铁砧",20,gild,true)
                        StarText("每场从三张牌中选一张，整届有效。同派三张激活绝技。本场达标后，剩胚可以换遗物、卖出或收藏。",17,silk,lines=4)
                        StarText("送评看工艺",20,gild,true)
                        StarText("品级每级 2 分，最高 24 分。精准每锤 3 分，最高 24 分。第三锤和第六锤各加 6 分。应题再加 18 分。牌分超出 40 的部分按三分之一计。",17,silk,lines=5)
                        StarText("第三场必须交一件应题作品",19,gild,true)
                        StarText("每组决胜场要求总分达标且已应题。第四场起单件限分，鎏金擂最后三场至少送评三件。失利后保留牌组，重试同一场。",17,silk,lines=4)
                        StarText("晋级、应题、达到目标的 125% 各给一星。同场只记录最好成绩，三个擂级分别计星。",17,jade,lines=4)
                    }
                }
            }
        }
    }
}

@Composable
internal fun GalaDraft(s:ForgeSession,g:ForgeGame){
    val a=g.gala
    val b=g.brief
    val cards=remember(a){a.deal()}
    val sheet=portraits()
    SkyPanel{
        Ribbon{
            Column(Modifier.weight(1f)){
                StarText("${b.judge.title} · ${b.nameplate}    ${g.day}/18 场",23,gild,true)
                StarText("${if(b.decisive)"决胜必做" else "加分题"} · ${b.requirement}",17,silk,true,2)
            }
            Key("牌组 ${a.deck.size}"){s.details(Page.HAND)}
            Key("换帖 · ${a.remaining}",enabled=a.remaining>0,click=s::swapCards)
            Key("暂停",click=s::pause)
        }
        StarText("目标 ${g.quota} 分    ${if(g.galaCap<999)"单件上限 ${g.galaCap} 分" else "不限单件"}   ·   三选一，本届有效。同派三张成套。",16,jade,true)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            for(c in cards){
                val count=a.held(c.family)
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(19.dp)).background(base).padding(11.dp),
                    verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Ribbon{
                        JudgeArt(sheet,c.family,Modifier.size(65.dp))
                        Column(Modifier.weight(1f)){
                            StarText(c.title,22,gild,true)
                            StarText("${c.family.school}   已有 $count 张",15,jade,true)
                        }
                    }
                    StarText(c.rule,17,silk,true,2)
                    StarText("成套 · ${c.family.bonus}",15,if(count==2)gild else jade,lines=2)
                    Spacer(Modifier.weight(1f))
                    Key(if(count==2)"选择并成套" else "收下${c.title}",Modifier.fillMaxWidth(),count==2){s.pickCard(c)}
                }
            }
        }
        StarText(if(g.day==1)"同一届只有 ${2+a.level(GalaStudy.DRAW)} 次换帖。选好牌后即可取料。" else g.last,16,gild)
    }
}

@Composable
internal fun GalaHand(s:ForgeSession,g:ForgeGame){
    val a=g.gala
    val t=g.judgement
    val sheet=portraits()
    SkyPanel{
        Header("本届牌组","${a.division.title}    ${a.deck.size}/18 张    已成套 ${Judge.entries.count(a::set)} 派    可换帖 ${a.remaining} 次",s::back)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(17.dp)){
            Column(Modifier.width(227.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                JudgeArt(sheet,g.brief.judge,Modifier.fillMaxWidth().weight(1f),g.brief.nameplate)
                StarText(g.brief.requirement,17,gild,true,2)
                StarText("本场 ${g.tribute}/${g.quota} 分    ${if(g.gala.fulfilled)"已应题" else "待应题"}",16,jade)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(g.phase==Phase.FORGE){
                    StarText("预计 ${t.score} 分   ·   工艺 ${t.craft}   应题 ${t.task}   牌分 ${t.cards}   额外 ${t.extras}",17,gild,true)
                    StarText("以下单牌显示原分。牌分超出 40 的部分按三分之一计。",15,jade,lines=2)
                }
                if(a.deck.isEmpty())StarText("还没有牌，每场开始前可以收下一张。",17,silk)
                for(f in Judge.entries.sortedByDescending{a.held(it)}){
                    val n=a.held(f)
                    StarText("${f.school}  ${if(n>=3)"已成套" else "$n/3"}  ·  ${f.bonus}",17,if(n>=3)gild else jade,true,2)
                    for(id in a.deck.filter{it/5==f.ordinal}){
                        val c=GalaCard.entries[id]
                        val score=if(g.phase==Phase.FORGE && g.strikes>0)c.score(g) else 0
                        StarText("    ${c.title}    ${c.rule}"+if(score>0)"   ✓ +$score" else "",16,if(score>0)gild else silk,lines=2)
                    }
                }
                StarText("常驻研习 · 本届",18,gild,true)
                for(l in GalaStudy.entries)if(a.level(l)>0)
                    StarText("${l.title} ${a.level(l)} 阶   ${l.rule}",16,silk,lines=2)
            }
        }
    }
}

@Composable
internal fun GalaEnding(s:ForgeSession,g:ForgeGame){
    val win=g.phase==Phase.WON
    val a=g.gala
    val log=s.account.archive.gala
    SkyPanel{
        Header(if(win)"百工夺魁" else "惜别擂台","${a.division.title}    晋级 ${a.wins.size} 场    失利 ${g.anger} 场    本届 ${a.points} 星",s::home)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            JudgeArt(portraits(),g.brief.judge,Modifier.width(252.dp).fillMaxHeight(),if(win)"以此荣光，敬炉火不息。" else "炉火未熄，等你归来。")
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                StarText(g.last,18,gild,true,2)
                for(j in Judge.entries){
                    val marks=List(3){a.wins.getOrNull(j.ordinal*3+it)?.let{n->"$n 星"} ?: " — "}
                    StarText("${j.title}   ·    ${marks.joinToString("      ")}     ${if(log.badge(j)>=7)"星釉已解锁" else ""}",17,if(a.wins.size>(j.ordinal*3))silk else jade)
                }
                StarText("常驻研习可用 ${log.credits} 星，回到报名页即可升阶。",16,jade,lines=2)
            }
        }
        Ribbon{
            Key("返回工坊",Modifier.weight(1f),click=s::home)
            Key("查看本届牌组",Modifier.weight(1f)){s.details(Page.HAND)}
            Key("研习与下届报名",Modifier.weight(1f),true){s.details(Page.GALA)}
        }
    }
}
