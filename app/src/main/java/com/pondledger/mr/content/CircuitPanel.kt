package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val coral get()=ForgeSwatch.FrenzyRose.color
private val aqua get()=ForgeSwatch.FrenzyIce.color
private val brass get()=ForgeSwatch.MenuGold.color
private val snow get()=ForgeSwatch.MenuCream.color
private val groups=listOf(ForgeSwatch.FrenzyRose,ForgeSwatch.FrenzyAmber,ForgeSwatch.FrenzyLilac,ForgeSwatch.FrenzyLime)

@Composable
internal fun CircuitPanel(s:ForgeSession){
    val b=s.account.archive.circuit
    val current=b.run
    var page by remember{mutableIntStateOf(0)}
    var chapter by remember{mutableIntStateOf(current?.board?.chapter ?:0)}
    var selected by remember{mutableIntStateOf(current?.id ?:0)}
    var replacing by remember{mutableIntStateOf(-1)}
    val playing=s.circuitPlaying && current!=null
    SkyPanel{
        if(current!=null && playing){
            val goal=current.board.par+b.rank(CircuitArt.EASE)
            Header("星灯 · "+current.board.title,"接通 ${current.total}/16    已转 ${current.log.length} 步    三星 ≤ $goal 步"){
                selected=current.id
                chapter=current.board.chapter
                s.circuitView(false)
            }
            CircuitPlay(s,b,current)
        }else if(replacing>=0){
            Header("改走另一阵","未完成的本局将被替换"){replacing= -1}
            StarText("开启${StarCircuit.levels[replacing].title}，放弃${current?.board?.title}的未完成布局？",22,brass,true,lines=2)
            StarText("已获得的织星、技艺和奖励都会保留。",17,snow)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Key("继续原局",current=true){replacing= -1;s.circuitView(true)}
                Key("换阵"){s.circuitStart(replacing);replacing= -1}
            }
        }else{
            Header("星灯织阵","织星 ${b.stars}/108    可用 ${b.free}    灯诀 · ${b.chosen?.title ?: "未佩戴"}",s::back)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Key("选阵",Modifier.weight(1f),page==0){page=0}
                Key("机关研习",Modifier.weight(1f),page==1){page=1}
                Key("锻造灯诀",Modifier.weight(1f),page==2){page=2}
                Key("操作与计星",Modifier.weight(1f),page==3){page=3}
                if(current!=null && !current.done)Key("继续 · ${current.board.title}",current=true){s.circuitView(true)}
            }
            when(page){
                0->{
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        StarCircuit.chapters.forEachIndexed{c,title->
                            Key("$title  ${b.chapter(c)}",Modifier.weight(1f),c==chapter){
                                chapter=c
                                selected=(c*6..c*6+5).firstOrNull{b.open(it) && b.medals[it]==0} ?:c*6
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            for(r in 0..2){
                                Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                    for(c in 0..1){
                                        val i=chapter*6+r*2+c
                                        val score=if(!b.open(i))"未开" else if(b.medals[i]==0)"初试" else "${b.medals[i]} 星"
                                        Key("第 ${i+1} 阵  ·  $score",Modifier.weight(1f).fillMaxHeight(),selected==i){selected=i}
                                    }
                                }
                            }
                        }
                        Column(Modifier.weight(1.1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            val graph=StarCircuit.levels[selected]
                            val same=current!=null && selected==current.id && !current.done
                            val locked=!b.open(selected)
                            StarText("${graph.title}    标准 ${graph.par} 步",20,brass,true)
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                                StarText(graph.lesson,17,snow,lines=3)
                                StarText(if(locked)"先通过前一阵"+if(selected%6==0)"，或累计 ${selected*2} 织星。" else "。"
                                    else "每颗新织星可领 ${40+12*b.rank(CircuitArt.CASH)} 金币和 1 枚印章。",16,aqua,lines=3)
                                StarText("本章 12 星 · ${StarGlaze.entries[StarGlaze.FIRSTLIGHT.ordinal+chapter].title}",16,brass,true)
                            }
                            Key(if(same)"继续本阵" else if(locked)"尚未解锁" else "在铁砧上展开",Modifier.fillMaxWidth(),!locked,!locked){
                                when{
                                    same->s.circuitView(true)
                                    current!=null && !current.done && current.log.isNotEmpty()->replacing=selected
                                    else->s.circuitStart(selected)
                                }
                            }
                        }
                    }
                }
                1,2->key(page){CircuitStudies(s,b,page==2)}
                else->{
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                        StarText("把金色光源连到所有方块，点亮全部灯座。面前的第一行对应棋盘最远的一排。",18,brass,true,lines=2)
                        StarText("指向机关、靠近机关，或用目光等到选框亮起。按手柄扳机、握住侧键或裸手捏合，转动四分之一圈。也可点左侧小棋盘。",17,snow,lines=3)
                        StarText("铜钉表示固定。同色角标一起转，白短线和减号表示反向。线路亮青色代表已通电，暗色仍需接通。",17,snow,lines=3)
                        StarText("全亮得一星。三星步数加四步内得二星，三星步数内且未超过免费提示次数得三星。撤回退一步，归位按实际转数计步。",17,aqua,lines=3)
                        StarText("研习消耗 1、3、5 颗织星。重玩只给新增星数的奖励。每章六阵，进度独立自动保存。",17,snow,lines=3)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CircuitStudies(s:ForgeSession,b:CircuitBook,forge:Boolean){
    val list=CircuitArt.entries.filter{it.forge==forge}
    var art by remember{mutableStateOf(if(forge)b.chosen ?:list.first() else list.first())}
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(19.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            for(pair in list.chunked(2)){
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(k in pair){
                        val n=b.rank(k)
                        Key("${k.title}   $n / 3",Modifier.weight(1f).fillMaxHeight(),art==k){art=k}
                    }
                }
            }
        }
        Column(Modifier.weight(1.24f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(9.dp)){
            val level=b.rank(art)
            val need=b.cost(art)
            val ready=level<3 && b.free>=need
            StarText("${art.title}   ·   $level 阶",21,brass,true)
            StarText(art.detail,18,snow,lines=3)
            StarText(if(forge)"可佩戴一种灯诀。下一件上砧时生效。" else "升级对保留的棋局也生效。",16,aqua,lines=2)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                if(forge)Key(if(art==b.chosen)"取下" else "佩戴",enabled=level>0){s.circuitEquip(art)}
                Key(if(level==3)"已满阶" else if(ready)"研习 · $need 织星" else "还差 ${need-b.free} 织星",
                    Modifier.weight(1f),ready,ready){s.circuitLearn(art)}
            }
        }
    }
}
@Composable
private fun RowScope.Switch(run:CircuitRun,i:Int,turn:()->Unit){
    val g=run.board
    val editable=i in g.editable
    val on=run.lit and (1 shl i)!=0
    val route=run.ports[i]
    val main=if(on)aqua else ForgeSwatch.MenuMuted.color
    val link=if(g.linked(i))groups[g.set[i]].color else null
    val pin=run.suggested==i
    val sun=i==g.source
    val end=g.destinations and (1 shl i)!=0
    val name="第 ${i/4+1} 行第 ${i%4+1} 列"+(if(on)"已点亮" else "待连接")+if(editable)"可旋转" else "固定"
    val bg=if(pin)ForgeSwatch.WorkshopSelected.color else ForgeSwatch.MenuButton.color
    Button(onClick=turn,enabled=editable && !run.done && !run.full,
        modifier=Modifier.weight(1f).fillMaxHeight().semantics{contentDescription=name},
        colors=ButtonDefaults.buttonColors(containerColor=bg,contentColor=snow)){
        Canvas(Modifier.fillMaxSize()){
            val radius=size.minDimension*.44f
            val stroke=(radius*.29f).coerceAtLeast(2f)
            val tr=if(pin)ForgeSwatch.MenuDark.color else main
            for(i in 0..3)if(route and (1 shl i)!=0){
                val x=when(i){1->size.width;3->0f;else->center.x}
                val y=when(i){0->0f;2->size.height;else->center.y}
                drawLine(tr,center,Offset(x,y),stroke,cap=StrokeCap.Round)
            }
            if(sun || end){
                drawCircle(if(sun)brass else if(on)aqua else coral,radius*.63f)
                drawCircle(ForgeSwatch.MenuDark.color,radius*.31f)
            }
            if(link!=null)drawCircle(link,radius,style=Stroke(3.1f))
            if(!editable)drawCircle(brass,stroke*.83f,Offset(stroke,stroke))
            if(g.sign[i]<0)drawLine(snow,Offset(0f,stroke),Offset(stroke*2.2f,stroke),stroke*.62f,StrokeCap.Round)
        }
    }
}

@Composable
private fun ColumnScope.CircuitPlay(s:ForgeSession,b:CircuitBook,r:CircuitRun){
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(17.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            for(row in 0..3){
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    for(col in 0..3){
                        val pos=row*4+col
                        Switch(r,pos){s.circuitMove(pos)}
                    }
                }
            }
        }
        Column(Modifier.weight(1.04f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(r.done){
                val next=r.id+1
                StarText("满阵流光   ·   ${r.stars(b)} 星",26,brass,true)
                StarText("本阵最高 ${b.medals[r.id]} 星    本章 ${b.chapter(r.board.chapter)} / 18 星",17,snow)
                StarText("本局提示 ${r.hints} 次  ·  撤回 ${r.undo} 次  ·  归位 ${r.aligned} 次",16,aqua,lines=2)
                StarText("还有 ${b.free} 颗织星可用于研习和灯诀。",17,brass,lines=2)
                Spacer(Modifier.weight(1f))
                if(next<36)Key("下一阵 · "+StarCircuit.levels[next].title,Modifier.fillMaxWidth(),true){s.circuitStart(next)}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Key("再来一次",Modifier.weight(1f)){s.circuitStart(r.id)}
                    Key("选阵与研习",Modifier.weight(1f),next==36){s.circuitView(false)}
                }
            }else{
                val free=(b.rank(CircuitArt.GUIDE)-r.hints).coerceAtLeast(0)
                val fix=b.rank(CircuitArt.MEND)-r.aligned
                val undo=b.rewinds-r.undo
                StarText(if(r.reverse)"逆时针转动" else "顺时针转动",20,brass,true)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    StarText(if(r.full)"步数已满，请撤回或重新开始。" else r.help,17,aqua,true,lines=3)
                    StarText("近触或指向方块，捏合或按扳机。注视锁定后也可确认。左侧可直接点。",16,snow,lines=3)
                    if(free==0)StarText(if(r.hints>b.rank(CircuitArt.GUIDE))"本局使用提示，最高二星。" else "下次提示会使本局最高二星。",15,brass,lines=2)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Key(if(r.reverse)"改顺转" else "改逆转",Modifier.weight(1f),true,click=s::circuitFlip)
                    Key("撤回 $undo",Modifier.weight(1f),enabled=r.log.isNotEmpty() && undo>0,click=s::circuitUndo)
                    Key("重来",Modifier.weight(1f)){s.circuitStart(r.id)}
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Key(if(free>0)"提示 · 余 $free" else "提示 · 限二星",Modifier.weight(1f),enabled=r.suggested<0 && !r.full,click=s::circuitHint)
                    Key("归位 · 余 $fix",Modifier.weight(1f),enabled=fix>0 && !r.full,click=s::circuitAssist)
                }
            }
        }
    }
}
