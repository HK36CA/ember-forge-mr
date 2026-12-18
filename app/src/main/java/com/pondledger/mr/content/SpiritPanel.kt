package com.pondledger.mr.content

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val gold get()=ForgeSwatch.MenuGold.color
private val cream get()=ForgeSwatch.MenuCream.color
private val soft get()=ForgeSwatch.MenuMuted.color
private val mint get()=ForgeSwatch.FrenzyMint.color
private val blue get()=ForgeSwatch.FrenzyIce.color
private val gap get()=Arrangement.spacedBy(8.dp)

@Composable
internal fun CatchPanel(s:ForgeSession) {
    val desk=s.sparks
    val reward=desk.result
    val run=reward?.trip ?: desk.trip ?:return
    val points=run.score
    SkyPanel {
        Header(SparkCourses.name(run.course),"${run.moves.length} / ${run.total} 轮   ·   ${points.points} 分    ·    星果 ${desk.book.fruit}",s::pause)
        if(reward!=null){
            val rating=if(run.grade==0)"再接再厉" else "获得 ${run.grade} 星"
            StarText(rating+(if(reward.record)"   ·   新纪录" else "")+"    本局星果 +${reward.fruit}",25,gold,true)
            StarText("接对 ${points.hits}    其他食物 ${points.snacks}    碰到紫叉 ${points.sour}    漏接 ${points.misses}    最长 ${points.peak} 连",18,cream,true)
            StarText("新星奖励 ${reward.stars*3} 颗    ·    食物兑换 ${(points.hits+points.snacks)/4} 颗    ·    全接对奖励 ${if(points.hits==run.total)2 else 0} 颗",17,mint)
            val tip=when {
                run.grade==3 -> "挑战成功。回到驿站把星果喂给伙伴吧。"
                run.grade==2 -> "接对至少九成、不碰紫叉即可三星。"
                else -> "接对至少一半就能过关。也可以用左右换位按钮接星。"
            }
            StarText(tip,18,blue,lines=2)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement=gap){
                Key("回驿站",click=s::pause)
                Key("再来一局"){s.catchLight()}
                if(run.course%3<2 && desk.book.unlocked(run.course+1))
                    Key("下一关",current=true){desk.choose(run.course+1);s.catchLight()}
                if(run.course<SparkCourses.NORMAL && desk.book.unlocked(run.course+SparkCourses.NORMAL))
                    Key("挑战疾风",current=true){desk.choose(run.course+SparkCourses.NORMAL);s.catchLight()}
            }
        }else{
            val target=run.notes[run.moves.length]
            val clock=desk.countdown
            val progress=when{
                !desk.armed->"先移动锤头试试"
                desk.waitingForHammer->"追踪暂停 · 可点按换位"
                clock>0->"准备   $clock"
                else->"接住${target.meal.label}    ·    白环内"
            }
            StarText("$progress       ${points.hits} 次接对   ·   ${points.chain} 连",22,gold,true)
            val phase=when(desk.recent){
                1->"正中目标"
                2->"收获食物"
                -1->"漏接"
                -2->"碰到紫叉"
                else->"等待第一颗"
            }
            val tint=when(desk.recent){1->mint;2->blue;else->soft}
            val history=run.moves
            Canvas(Modifier.fillMaxWidth().height(18.dp)){
                val dx=size.width/run.total
                repeat(run.total){i->
                    val color=if(i>=history.length)soft.copy(alpha=.22f) else {
                        val note=run.notes[i]
                        when(note.kind(history[i]-'1')){
                            note.meal -> mint
                            Cinder.ASH -> ForgeSwatch.FrenzyLilac.color
                            null -> soft
                            else -> blue
                        }
                    }
                    drawCircle(color,minOf(dx*.32f,size.height*.37f),Offset(dx*(i+.5f),size.height*.5f))
                }
            }
            StarText("$phase   ·   "+(if(desk.guide<0)"手持锤" else "辅助换位")+"    ${CatchLine.title(desk.lane)}",18,tint,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=gap){
                repeat(3){ lane->
                    Key(CatchLine.title(lane),Modifier.weight(1f),current=desk.lane==lane){desk.move(lane)}
                }
                Key("手持锤",current=desk.guide<0){desk.move(-1)}
            }
            StarText("横移锤头，让绿环接住白环中的火星。也可点按换位，或看稳圆盘再扣扳机、捏合。",17,cream,lines=2)
            if(!desk.armed)Key("开始倒数",current=true,click=desk::go)
            else StarText("避开紫叉。接对一半即可过关，返回会保存本局。",16,soft,lines=2)
        }
    }
}

@Composable
private fun ColumnScope.CatchMap(s:ForgeSession,desk:SparkDesk,b:SpiritBook){
    val id=desk.course
    val who=SparkCourses.home(id)
    val swift=id>=SparkCourses.NORMAL
    val offset=if(swift)SparkCourses.NORMAL else 0
    val resume=b.resting
    var replacing by remember(id) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=gap){
        for(t in Hearthling.entries){
            Key(t.valley,Modifier.weight(1f),who==t){
                desk.pick(t.ordinal)
                desk.choose(offset+t.ordinal*3)
            }
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(20.dp)){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=gap){
            Row(horizontalArrangement=gap){
                Key("普通",current=!swift){desk.choose(id%SparkCourses.NORMAL)}
                Key("疾风",current=swift){desk.choose(id%SparkCourses.NORMAL+SparkCourses.NORMAL)}
            }
            repeat(3){k->
                val i=offset+who.ordinal*3+k
                val text=if(!b.unlocked(i))"未开启" else "${b.medals[i]} / 3 星   ·   ${b.records[i]} 分"
                Key(listOf("拾光","岔路","追虹")[k]+"     "+text,Modifier.fillMaxWidth(),current=i==id){desk.choose(i)}
            }
        }
        Column(Modifier.weight(1.3f).verticalScroll(rememberScrollState()),verticalArrangement=gap){
            StarText(SparkCourses.name(id),21,gold,true)
            val n=SparkCourses.waves(id)
            val period=SparkCourses.interval(id)+b.bond.rank*20
            StarText("$n 轮    ·    约 ${(n*period+500)/1000} 秒    ·    最长 ${b.longest} 连",17,blue)
            val open=b.unlocked(id)
            val guide=when {
                replacing -> "另开一局会覆盖尚未结束的接星进度。"
                !open && swift -> "对应普通关两星后开启。"
                !open -> "上一关达到一星后开启。"
                id%3==0 -> "接住白环里的火星，避开紫叉。"
                id%3==1 -> "会同时掉下两颗。接对目标才增加连击。"
                else -> "沿途会有交叉换道。跟着白环，等火星落到圆盘。"
            }
            StarText(guide,16,cream,lines=2)
            Row(horizontalArrangement=gap){
                Key(if(replacing)"覆盖并开始" else "准备接星",current=open,enabled=open){
                    if(resume!=null && resume.moves.isNotEmpty() && !replacing)replacing=true
                    else s.catchLight()
                }
                if(replacing)Key("取消"){replacing=false}
            }
            if(resume!=null){
                Key("续玩 · "+SparkCourses.name(resume.course)+"   ${resume.moves.length}/${resume.total}",current=true){
                    s.catchLight(resume=true)
                }
            }
        }
    }
}

@Composable
internal fun SpiritHouse(s:ForgeSession) {
    val desk=s.sparks
    val b=desk.book
    var tab by remember { mutableIntStateOf(if(b.resting!=null || desk.result!=null)1 else 0) }
    GuideFocus(if(tab==0)"spirits" else "catch")
    SkyPanel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=gap,verticalAlignment=Alignment.CenterVertically){
            StarText("炉灵驿站",23,gold,true)
            StarText("星果 ${b.fruit}   ·   ${b.stars} / 108 星",17,mint,true)
            Spacer(Modifier.weight(1f))
            listOf("育灵","接星","玩法").forEachIndexed { i,name->
                Key(name,current=tab==i){ tab=i }
            }
            Key("返回",click=s::back)
        }
        when(tab) {
            0->Nursery(desk,b)
            1->CatchMap(s,desk,b)
            else->Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=gap){
                Caption("把星果喂给炉灵。孵化需要两颗，初访就有两颗。第一只会自动随行。随行加成从下次签契约时生效，旧档保留原伙伴。")
                Caption("完成第六锤得一颗星果，有四次精准再得一颗。也能游玩接星，和契约各自保存。")
                Caption("横移到位",emphasis=true)
                Caption("在砧上方左右移动手里的锤头。绿环标出目前位置，火星触及圆盘的瞬间结算，无须挥锤。手柄和裸手都能接。")
                Caption("坐姿可以点左、中、右，或看稳圆盘后扣扳机、捏合。也可直接指向圆盘确认。辅助位置会保留，点「手持锤」回到手动。")
                Caption("接住白环里的目标。其他食物有少量得分，紫叉会扣 50 分。接错或漏接会中断连击。柔和特效下火星沿落点直下。")
                Caption("接对一半得一星，七成得两星，九成且没碰紫叉得三星。普通关两星解锁对应疾风关。每四颗食物得一颗星果，每颗新星再奖励三颗，全接对额外两颗。")
            }
        }
    }
}

@Composable
private fun ColumnScope.Nursery(desk:SparkDesk,b:SpiritBook) {
    val index=desk.selected
    val kind=Hearthling.entries[index]
    val price=b.price(index)
    val rank=b.ranks[index]
    Row(Modifier.fillMaxWidth(),horizontalArrangement=gap) {
        for(t in Hearthling.entries) {
            Key(t.title,Modifier.weight(1f),current=t==kind){desk.pick(t.ordinal)}
        }
    }
    Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(ForgeSwatch.MenuButton.color.copy(alpha=.44f)).padding(14.dp)
        .verticalScroll(rememberScrollState()),verticalArrangement=gap) {
        val stage=when(rank){0->"未孵化";in 1..2->"幼体";in 3..4->"成长";else->"冠冕"}
        val title=if(rank==0)kind.title+"的蛋" else kind.title
        StarText("$title    ·    $stage   $rank / 6    ·    ${kind.valley}",23,gold,true)
        val shown=rank.coerceAtLeast(1)
        StarText((if(rank==0)"孵化后    " else "")+kind.effect(shown)+"    "+kind.giftText,18,cream,lines=2)
        StarText("随行接星每轮增加 ${shown*20} 毫秒反应时间。第五阶获得小冠，第六阶达到最强效果。",17,blue,lines=2)
        StarText("已孵化 ${b.ranks.count{it>0}} / 6   ·   随行 ${b.bond.kind?.title ?: "暂无"}   ·   新契约会带入当前的伙伴和等级。",16,soft,lines=2)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=gap,verticalAlignment=Alignment.CenterVertically) {
        val action=if(rank==0)"孵化" else "喂养"
        Key(if(price==null)"已满阶" else "$action · $price 星果",current=price!=null,enabled=price!=null && b.fruit>=price,click=desk::feed)
        Key(if(b.pet==index)"留在驿站" else "设为随行",enabled=rank>0){desk.bring(if(b.pet==index) -1 else index)}
        Box(Modifier.weight(1f)){StarText("接星或锻满六锤可得星果。",16,soft,lines=2)}
    }
}
