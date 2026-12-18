package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

private val paper get()=ForgeSwatch.MenuCream.color
private val flame get()=ForgeSwatch.MenuGold.color
private val river get()=ForgeSwatch.FrenzyIce.color

@Composable
internal fun taleAtlas():ImageBitmap?{
    val resources=LocalContext.current.resources
    val atlas by produceState<ImageBitmap?>(null,resources){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(resources,R.drawable.lantern_tales,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return atlas
}

@Composable
internal fun TaleIcon(atlas:ImageBitmap?,chapter:Int,mod:Modifier){
    Canvas(mod.clip(RoundedCornerShape(14.dp))){
        atlas ?:return@Canvas
        val w=atlas.width/4
        val h=atlas.height/2
        drawImage(atlas,srcOffset=IntOffset(chapter%4*w+4,chapter/4*h+4),
            srcSize=IntSize(w-8,h-8),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun TalePanel(s:ForgeSession){
    val b=s.account.archive.tales
    val g=s.game
    val forging=s.talesAtAnvil && g?.phase==Phase.FORGE
    val current=if(forging)g?.lantern?.id ?: -1 else -1
    val first=when{
        current>=0->current
        b.active>=0->b.active
        b.recent>=0->b.recent
        else->0
    }
    var tab by remember{mutableIntStateOf(if(b.active>=0 || current>=0 || b.recent>=0)1 else 0)}
    GuideFocus(if(tab==2 || tab==3)"rabbit" else "tales")
    var id by remember{mutableIntStateOf(first)}
    val atlas=taleAtlas()
    SkyPanel{
        Header("万灯归途","通关 ${b.chapters}/8 章    结局 ${b.endings}/16    摘星 ${b.perfect}/48    灯蜡 ${b.wax}",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            listOf("八城灯图","故事委托","信物 ${b.worn.size}/2","月兔引灯","怎么玩").forEachIndexed{i,title->
                Key(title,Modifier.weight(1f),tab==i){tab=i}
            }
            if(b.active>=0)Key("追踪中",current=tab==1 && id==b.active){id=b.active;tab=1}
        }
        key(tab){
            when(tab){
                0->TaleMap(b,atlas){id=it;tab=1}
                1->TalePage(s,b,atlas,id,current,{id=it},{tab=2})
                2->Keepsakes(s,b,atlas,id/3){id=it;tab=1}
                3->RabbitOptions(s,b,atlas)
                else->TaleHelp()
            }
        }
    }
}

@Composable
private fun ColumnScope.TaleMap(b:TaleBook,atlas:ImageBitmap?,jump:(Int)->Unit){
    repeat(2){row->
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            repeat(4){col->
                val c=row*4+col
                val opened=b.open(c)
                val n=b.pages[c*2]+b.pages[c*2+1]
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                    .background(ForgeSwatch.MenuButton.color).clickable(enabled=opened){
                        val side=if(b.pages[c*2]==3 && b.pages[c*2+1]<3)1 else 0
                        val route=2*c+side
                        jump(if(b.active>=0 && b.active/6==c)b.active else 3*route+minOf(2,b.pages[route]))
                    }.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    BoxWithConstraints(Modifier.weight(1f)){
                        TaleIcon(atlas,c,Modifier.size(minOf(maxHeight,maxWidth)))
                    }
                    StarText("${c+1}  ${StoryShelf.books[c].name}",15,if(opened)flame else paper,true)
                    StarText(if(opened)"进度 $n/6" else "通关前章开启",14,if(opened)river else paper)
                }
            }
        }
    }
    StarText("任选一条路线，依次交付三件作品点亮下一城。随时可以回来补走另一条。",16,paper)
}

@Composable
private fun ColumnScope.TalePage(s:ForgeSession,b:TaleBook,atlas:ImageBitmap?,id:Int,current:Int,
                                pick:(Int)->Unit,treasure:()->Unit){
    val c=id/6
    val route=id/3
    val tale=StoryShelf.books[c]
    val path=StoryShelf.routes[route]
    val task=StoryShelf.tasks[id]
    val stamp=Keepsake.entries[route]
    val tracked=b.active==id
    val held=id==current
    val complete=b.pages[route]==3
    val retry=b.cleared(id)
    val allowed=b.available(id)
    val next=c<7 && b.open(c+1)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Column(Modifier.width(204.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(6.dp)){
            BoxWithConstraints(Modifier.weight(1f)){
                TaleIcon(atlas,c,Modifier.size(minOf(maxWidth,maxHeight)))
            }
            StarText("第${c+1}章 · ${tale.name}",16,flame,true)
            Key((if(complete)"已获" else "结局信物")+" · ${stamp.title}",Modifier.fillMaxWidth(),complete,click=treasure)
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                tale.roads.forEachIndexed{i,road->
                    val target=c*2+i
                    Key(road.name,Modifier.weight(1f),target==route){pick(target*3+minOf(2,b.pages[target]))}
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                path.tasks.forEachIndexed{i,t->
                    val n=route*3+i
                    val status=when{
                        b.star(n)->"★ "
                        b.cleared(n)->"✓ "
                        else->"${i+1} "
                    }
                    Key(status+t.name,Modifier.weight(1f),id==n){pick(n)}
                }
            }
            key(id){
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    StarText(if(complete && id%3==2)"结局 · "+path.ending else tale.opening,16,paper,lines=4)
                    StarText(path.path,16,flame,true,2)
                    StarText(task.request,17,river,true,2)
                    if(task.tune.isNotEmpty())StarText("灯谱    "+StoryShelf.score(task.tune),16,flame,true)
                    StarText(if(b.star(id))"已摘星" else "摘星需精准 ${task.starGoal} 次 · 额外获得 1 灯蜡",15,paper)
                    if(!retry)StarText("交付得 ${3+2*(id%3)} 灯蜡"+if(id%3==2)"、2 印章和信物「${stamp.title}」" else "",15,river)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        val label=when{
            tracked->"取消追踪"
            b.star(id)->"已摘星"
            !allowed->"先交付前件"
            retry->"追踪补星"
            else->"追踪本件"
        }
        Key(label,current=allowed && !tracked,enabled=allowed){s.followTale(if(tracked)-1 else id)}
        Box(Modifier.weight(1f)){
            val text=when{
                held && allowed->s.game?.let(task::progress).orEmpty()
                tracked && current>=0->"下一件生效，本件仍用原委托"
                tracked->"已追踪 · 下次契约上砧时生效"
                complete && id%3==2->"已达成结局 · ${path.name}"
                else->"可与来信、接力同时完成"
            }
            StarText(text,15,if(tracked)river else paper,true,2)
        }
        if(next)Key("下一章"){pick((c+1)*6+minOf(b.pages[(c+1)*2],2))}
        if(s.talesAtAnvil)Key("回铁砧",current=true,click=s::back)
        else if(tracked && s.canContinue && s.game?.airborne==false && s.game?.tournament==false &&
            s.game?.phase in listOf(Phase.GIFT,Phase.MATERIAL,Phase.FORGE,Phase.RELICS,Phase.DUSK))
            Key("继续契约",current=true,click=s::resume)
        else if(tracked)Key("三日短约",current=true){s.back();s.start(3)}
    }
}

@Composable
private fun ColumnScope.Keepsakes(s:ForgeSession,b:TaleBook,atlas:ImageBitmap?,initial:Int,source:(Int)->Unit){
    var item by remember{mutableIntStateOf(initial)}
    val k=Keepsake.entries[item]
    val rank=b.rank(k)
    val equipped=item in b.worn
    val cost=b.cost(k)
    val path=StoryShelf.routes[item]
    StarText("已佩戴  "+b.worn.joinToString("  /  "){Keepsake.entries[it].title}.ifEmpty{"无"}+
        "     下一件上砧生效    ·    信物 ${b.ranks.sum()}/48 阶",16,river,true)
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.weight(1.23f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
            for(row in Keepsake.entries.chunked(4)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    for(token in row){
                        val level=b.rank(token)
                        Key(token.title+if(level>0)" $level" else "",Modifier.weight(1f),token==k){item=token.ordinal}
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                TaleIcon(atlas,item/2,Modifier.size(56.dp))
                Column{
                    StarText("${k.title}   $rank / 3 阶",20,flame,true)
                    StarText("第${item/2+1}章 · ${path.name}",15,paper)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                StarText(k.power,16,paper,lines=3)
                if(rank==0)StarText("完成此结局获得首阶，有空位会自动佩戴。",15,river,lines=2)
            }
            if(rank==0)Key(if(b.open(item/2))"去看这条路线" else "等待章节开放",Modifier.fillMaxWidth(),
                enabled=b.open(item/2)){source(item*3+minOf(2,b.pages[item]))}
            else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                val full=!equipped && b.worn.size==2
                Key(if(equipped)"取下" else if(full)"先取下一件" else "佩戴",Modifier.weight(1f),equipped,!full){s.wearToken(k)}
                Key(if(cost==0)"已满阶" else if(b.wax<cost)"差 ${cost-b.wax} 灯蜡" else "升级 · $cost 灯蜡",
                    Modifier.weight(1.17f),cost>0 && b.wax>=cost,cost>0 && b.wax>=cost){s.growToken(k,rank)}
            }
        }
    }
}

@Composable
private fun ColumnScope.RabbitOptions(s:ForgeSession,b:TaleBook,atlas:ImageBitmap?){
    val chosen=s.rabbitColor
    val chapter=chosen.takeIf{it>=0 && b.passed(it)} ?: (b.active.coerceAtLeast(0)/6)
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Column(Modifier.width(192.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(5.dp)){
            BoxWithConstraints(Modifier.weight(1f)){
                TaleIcon(atlas,chapter,Modifier.size(minOf(maxHeight,maxWidth)))
            }
            StarText("丝带 · ${MoonRabbit.names[chapter]}",16,flame,true)
            Key(if(s.rabbitEnabled)"月兔 · 已开启" else "月兔 · 已关闭",Modifier.fillMaxWidth(),s.rabbitEnabled,click=s::toggleRabbit)
        }
        Column(Modifier.fillMaxHeight().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            StarText("故事作品上砧时，月兔会出现在铁砧左后方。",17,river,true,2)
            StarText("胸前显示下一盏灯。下方亮几点，就还差几锤。金环亮起时，用手柄指向按扳机，或注视月兔后捏合。精准一锤可自动收灯。",16,paper,lines=4)
            StarText("底下五颗珠子记录采灯。绿勾表示可以按任务要求交付。",16,paper,lines=2)
            Key("跟随本章配色",Modifier.fillMaxWidth(),chosen<0){s.rabbitRibbon(-1)}
            for(row in 0..1)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                for(i in row*4 until row*4+4){
                    val has=b.passed(i)
                    Key(if(has)MoonRabbit.names[i] else "${i+1}章解锁",Modifier.weight(1f),chosen==i,has){s.rabbitRibbon(i)}
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.TaleHelp(){
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
        val hints=listOf(
            "出发" to "打开八城灯图，点第一章，选一条路线追踪。回到三日、七夜、十二日远征或长约。追踪会在下一件上砧时生效，每次完成自动追踪下一件。",
            "采灯" to "每锤依次出现焰、潮、星，再从焰开始。按灯谱收集，遇到所需灯色时精准命中自动采集。普通命中后，在下一锤之前点「采」也可以。错过就等三锤。",
            "交付" to "看锻造台提示，达到条件后选择指定去向。换遗物要完成选择。改为别的去向或损毁时，本件需重试，已经完成的委托不会丢失。",
            "点亮" to "每章有两条路线，各交付三件，可任选一条通往下一章。完成路线获得信物和两枚印章。每件首成获得 3、5、7 灯蜡，摘星再得 1 灯蜡。",
            "重游" to "已完成的委托可以单独追踪补星。在锻造时改追其他路线不会变更本件。所有存档共用故事进度，重复交付只结算一次。",
            "携带" to "前两件信物自动佩戴，之后需要先取下一件。升级和佩戴在下件上砧生效，云舟和擂台也能带信物，这两种玩法不交付故事委托。"
        )
        for((title,copy) in hints)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            StarText(title,18,flame,true)
            Box(Modifier.weight(1f)){StarText(copy,17,paper,lines=5)}
        }
    }
}
