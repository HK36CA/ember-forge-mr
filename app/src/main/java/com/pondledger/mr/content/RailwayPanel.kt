package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val brass get()=ForgeSwatch.MenuGold.color
private val aqua get()=ForgeSwatch.FrenzyIce.color
private val pearl get()=ForgeSwatch.MenuCream.color

@Composable
internal fun RailwayPanel(s:ForgeSession){
    val book=s.account.archive.rail
    val t=book.trip
    var tab by remember(t?.phase){mutableIntStateOf(0)}
    var ending by remember(t?.phase){mutableStateOf(false)}
    SideEffect{s.railReading=ending || tab!=0}
    DisposableEffect(s){onDispose{s.railReading=false}}
    SkyPanel{
        Header(if(t==null)"时轮长旅" else "第 ${t.stop} 站 · ${t.title}",
            if(t!=null)"${t.engine.title}   车体 ${t.body}/${t.maxBody}   齿轮 ${t.gears}   本趟 ${t.tally} 星"
            else "最佳 ${book.farthest} 站    总星 ${book.stars}/72    可用 ${book.spare} 星",s::back)
        if(ending){
            StarText("结束本趟旅程",23,brass,true)
            StarText("车体、齿轮和本趟改装会清空，车站星数、研习、已解锁的列车和釉色保留。点右上返回就可以保留进度。",18,lines=3)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Key("继续本趟",current=true){ending=false}
                Key("结束旅程",click=s::railEnd)
            }
        }else{
            if(t==null || !t.onTrack){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Key(when(t?.phase){
                        null->"选列车"
                        RailPhase.MAP->"选路线"
                        RailPhase.LOST->"旅程小结"
                        else->"站台工坊"
                    },Modifier.weight(1f),tab==0){tab=0}
                    Key("研习 · ${book.spare}",Modifier.weight(1f),tab==1){tab=1}
                    Key("集星册",Modifier.weight(1f),tab==2){tab=2}
                    Key("怎么走",Modifier.weight(1f),tab==3){tab=3}
                    if(t!=null)Key("结束本趟",Modifier.weight(1f)){ending=true}
                }
            }
            when{
                tab==1->RailLessons(s,book)
                tab==2->RailStamps(book)
                tab==3->RailGuide{tab=0}
                t==null->RailLaunch(s,book)
                t.onTrack->RailRide(s,t,{tab=3},{ending=true})
                t.phase==RailPhase.MAP->RailChoice(s,t)
                t.phase==RailPhase.LOST->{
                    StarText(t.note,21,brass,true)
                    StarText("通过 ${t.stop-1} 站    收获 ${t.tally} 星    最远纪录 ${book.farthest} 站",18)
                    StarText("过站时先修车或装挡风罩，留一两次倒车应付最后的信标。",16,aqua)
                    Key("返回车库，重新出发",current=true,click=s::railEnd)
                }
                else->RailDepot(s,t)
            }
        }
    }
}

@Composable
private fun ColumnScope.RailLaunch(s:ForgeSession,b:ClockBook){
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
        for(e in Engine.entries){
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
                StarText(e.title+if(b.winners.railBit(e.ordinal))"  ·  已通关" else "",20,brass,true)
                Canvas(Modifier.fillMaxWidth().height(52.dp)){
                    val r=size.height*.43f
                    val d=size.width*.2f
                    drawLine(aqua.copy(alpha=.4f),center-Offset(d*2,0f),center+Offset(d*2,0f),3f)
                    for(i in -1..1){
                        val p=center+Offset(i*d,0f)
                        drawCircle(brass,r,p,style=Stroke(1.6.dp.toPx()))
                        gemGlyph(Gem.entries[e.ordinal],p,r*.83f)
                    }
                }
                StarText(e.detail,15,lines=3)
                Spacer(Modifier.weight(1f))
                val enabled=b.farthest>=e.need
                Key(if(enabled)"出发" else "通过第 ${e.need} 站",Modifier.fillMaxWidth(),enabled,enabled){s.railStart(e)}
            }
        }
    }
    StarText("独立存档 · 每四站一座钟楼，通过第十二站后还能继续远行。更换沉浸场景可选云上钟城。",15,aqua)
}

@Composable
private fun ColumnScope.RailChoice(s:ForgeSession,t:RailTrip){
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(22.dp)){
        for(side in 0..1){
            val planned=remember(t,side){t.prepare(side)}
            val m=planned.map
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                StarText((if(side==0)"平路" else "险路")+"   ·   "+m.rule.title,21,brass,true)
                StarText("${m.total} 枚信标    ${Integer.bitCount(m.danger)} 处风暴    ${planned.allowance} 步宽限",17,aqua)
                StarText(m.rule.line,16,lines=2)
                StarText(if(side==0)"适合保养车体，限步星需 ${m.budget} 步内到达。"
                    else "过站额外 +${4+t.level(ClockKit.TRADE)*2+(if(t.engine==Engine.AURORA)3 else 0)} 齿轮，限步星需 ${m.budget} 步。",15,lines=2)
                Key(if(side==0)"走平路" else "走险路",Modifier.fillMaxWidth(),side==0){s.railRoute(side)}
            }
        }
    }
    StarText("车体归零就会停驶。超出宽限后每步额外扣 1 点车体。点右上返回可保留旅程。",15)
}

@Composable
private fun ColumnScope.RailRide(s:ForgeSession,t:RailTrip,help:()->Unit,end:()->Unit){
    val b=t.board
    val targets=t.jumps()
    fun stations(bits:Int)=(0..7).filter{bits.railBit(it)}.joinToString("  "){(it+1).toString()}.ifBlank{"无"}
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        StarText("列车在 ${b.lane+1} 号    收齐金星 ${stations(b.stars)}    避开红叉 ${stations(b.storm)}",19,brass,true,2)
        StarText("已走 ${b.steps}/${t.allowance} 步   护盾 ${b.shield}   倒车 ${b.reverse} 次   ·   ${t.map.rule.line}",16,aqua,lines=2)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            for((i,lane) in targets.withIndex()){
                val n=t.cost(lane)
                val label=listOf("短走","长跳","倒车")[i]
                val extra=if(n>0)"  −$n 体" else if(b.storm.railBit(lane))"  −1 盾" else ""
                Key("$label ${lane+1} 号"+(if(b.stars.railBit(lane))" ★" else "")+extra,
                    Modifier.weight(1f),b.suggested==lane){s.railMove(lane)}
            }
        }
        StarText(t.note,16,pearl,lines=2)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Key("导航 ${b.scans}",Modifier.weight(1f),enabled=b.scans>0 && b.suggested<0,click=s::railScan)
            Key(if(b.stopped)"已停表" else "停表 ${b.freeze}",Modifier.weight(1f),b.stopped,t.canStop,s::railHalt)
            Key("规则",Modifier.weight(1f),click=help)
            Key("结束本趟",Modifier.weight(1f),click=end)
        }
        StarText("选青环可达站点，捏合或按键走步。移动后风暴"+when{
            b.stopped->"本步停转。"
            t.drift<0->"逆时针移两格。"
            else->"顺时针移一格。"
        },15,aqua)
        if(b.steps>=t.allowance)StarText("已超宽限，每步额外扣 1 点车体。",16,brass,true)
    }
}
