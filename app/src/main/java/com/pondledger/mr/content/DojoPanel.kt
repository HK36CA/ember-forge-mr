package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*

@Composable
internal fun DojoPanel(s:ForgeSession){
    val d=s.dojo
    val screen=d.screen
    val r=d.run
    SkyPanel{
        KeyRow{
            SparkMark()
            val title=when(screen){
                DojoScreen.PICK -> "听锤道场"
                DojoScreen.TOOLS -> "试器架"
                DojoScreen.PLAY -> r?.course?.title.orEmpty()
                DojoScreen.RECORDS -> "道场印谱"
                DojoScreen.PAUSED -> "中场小憩"
                DojoScreen.REVIEW -> "本轮小结"
            }
            Box(Modifier.weight(1f)){StarText(title,27,lanternGold,true)}
            if(screen==DojoScreen.PICK)Key("查看印谱",click=d::records)
            HelpButton(s,d.article)
            when(screen){
                DojoScreen.PICK->Key("回学堂",click=s::leaveDojo)
                DojoScreen.PLAY->Key("暂停",click=s::pause)
                DojoScreen.PAUSED->Key("继续",current=true,click=d::resume)
                else->Key("回道场",click=d::menu)
            }
        }
        when(screen){
            DojoScreen.PICK->DojoPicker(d)
            DojoScreen.TOOLS->DojoTools(s,d)
            DojoScreen.RECORDS->DojoRecords(d)
            else->if(r!=null)DojoResults(s,d,r)
        }
    }
}

@Composable
private fun ColumnScope.DojoPicker(d:DojoDesk){
    val setup=d.setup
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(22.dp),
        verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.fillMaxHeight().width(245.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            DojoPicture(Modifier.fillMaxWidth().weight(1f))
            StarText(setup.tool,18,lanternGold,true)
            StarText(setup.name+"   ·   ${setup.tempo} BPM",16,seaGlass)
            Key("试器架  ·  换锤换剑调拍",Modifier.fillMaxWidth(),click=d::tools)
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(14.dp)){
            StarText("练习不耗矿石。抬起虚拟锤，用锤面轻敲剑身。",18,warmWhite,true)
            val links=DojoCourse.entries.map{course->
                val count=when(course){
                    DojoCourse.FREE->""
                    DojoCourse.PAIR->"  ·  六组"
                    DojoCourse.DUET->"  ·  十二音"
                    else->"  ·  ${course.count} 锤"
                }
                val note=if(course==DojoCourse.PAIR)"组内 ${setup.split} ms  ·  组间可歇" else course.goal
                KilnLink(course.title+count,note){d.start(course)}
            }
            DoorGrid(links,highlight=0)
        }
    }
}

@Composable
private fun ColumnScope.DojoTools(s:ForgeSession,d:DojoDesk){
    val p=d.setup
    KeyRow{
        listOf("试锤","试剑","节拍").forEachIndexed{i,t->Key(t,Modifier.weight(1f),d.group==i){d.group(i)}}
    }
    Column(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.SpaceEvenly,
        horizontalAlignment=Alignment.CenterHorizontally){
        when(d.group){
            0,1->{
                val hammer=d.group==0
                val index=if(hammer)p.hammer else p.form
                val count=if(hammer)HammerCraft.all.size else BladeLook.FORM_COUNT
                StarText("${index+1} / $count    ·    "+if(hammer)"看看手中的锤" else "看看铁砧上的剑",17,seaGlass)
                StarText(if(hammer)p.tool else p.name,29,lanternGold,true)
                KeyRow{
                    for(n in listOf(-10,-1,1,10)){
                        val t=when(n){-10->"前十款";-1->"上一款";1->"下一款";else->"后十款"}
                        Key(t,Modifier.weight(1f)){d.gear(if(hammer)p.toolShift(n) else p.shapeShift(n))}
                    }
                }
                StarText("仅供练习，锤子加成停用。离开道场后恢复原装备。",17,quietBlue)
            }
            else->{
                var audition by remember{mutableIntStateOf(0)}
                LaunchedEffect(audition){
                    if(audition==0)return@LaunchedEffect
                    s.auditionPair(false)
                    delay(p.split.toLong())
                    s.auditionPair(true)
                }
                StarText("听风拍  ${60000/p.tempo} ms     ·     燕回双响  ${p.split} ms",22,lanternGold,true)
                KeyRow{
                    DojoCourse.tempos.forEach{bpm->Key("$bpm BPM",Modifier.weight(1f),p.tempo==bpm){audition=0;d.gear(p.copy(tempo=bpm))}}
                }
                KeyRow{
                    Key(if(d.soundBeat)"提示音已开" else "提示音已关",Modifier.weight(1f),d.soundBeat){audition=0;d.toggleBeat()}
                    Key(if(s.sound)"试听双响" else "总音效已关",Modifier.weight(1f),enabled=s.sound && d.soundBeat){audition++}
                }
                StarText("听风拍每拍敲一次。双响只看一组内两次落锤，相隔半拍。",16,quietBlue)
            }
        }
    }
}

@Composable
private fun ColumnScope.DojoRecords(d:DojoDesk){
    KeyRow{
        DojoGroup.entries.forEachIndexed{i,kind->
            Key(kind.title,Modifier.weight(1f),d.group==i){d.group(i)}
        }
    }
    val selected=DojoGroup.entries[d.group]
    Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.SpaceEvenly){
        DojoCourse.entries.drop(1).forEach{course->
            val best=d.best(course,selected.key)
            val medal=when{best>=90->"金印";best>=75->"银印";best>=50->"铜印";best>0->"已练";else->"待挑战"}
            KeyRow{
                Box(Modifier.weight(1f)){StarText(course.title,22,lanternGold,true)}
                if(course.timed){
                    Key("减拍"){d.gear(d.setup.beatShift(-1))}
                    StarText(if(course==DojoCourse.PAIR)"${d.setup.split} ms" else "${d.setup.tempo} BPM",17,seaGlass,true)
                    Key("加拍"){d.gear(d.setup.beatShift(1))}
                }
                Box(Modifier.width(158.dp),contentAlignment=Alignment.CenterEnd){
                    StarText(if(best>0)"$medal   $best 分" else medal,19,if(best>0)seaGlass else quietBlue,true)
                }
            }
        }
        StarText(when(selected){
            DojoGroup.MIXED -> "同一轮用追踪器和手柄或裸手各敲中至少一次，就记在这里。"
            DojoGroup.TRACKER -> "全程用追踪器命中就记在这里。单锤、双锤都可以。"
            else -> "每轮满分 100。铜印 50 分，银印 75 分，金印 90 分。节奏课按档位记录。"
        },17,quietBlue)
    }
}

private fun ForgeSession.dojoHint(side:Int,issue:DojoFault?):String?{
    if(!rig.enabled)return null
    val hand=if(side==0)"左" else "右"
    return when{
        !rig.bound(side) -> if(issue==null)"${hand}侧未绑定追踪器，可用手柄或裸手轻敲。" else null
        !rig.profile(side).ready -> "请先回到设备设置，完成${hand}侧追踪器的校准。"
        !rig.live(side) || issue==DojoFault.BREAK -> "让${hand}侧追踪器回到视野内，定位稳定后重新抬锤。"
        else -> null
    }
}

@Composable
private fun ColumnScope.DojoResults(s:ForgeSession,d:DojoDesk,r:DojoRun){
    if(r.duet){
        DuetResults(s,d,r)
        return
    }
    val waiting=d.screen==DojoScreen.PAUSED
    val ended=r.ended
    val free=r.course==DojoCourse.FREE
    val issue=r.advice
    val last=r.last
    val tempo=r.course==DojoCourse.METER
    val pair=r.paired
    val goal=when{
        ended -> r.medal+"   ·   ${r.mark} 分"+if(r.freshBest)"   新纪录" else ""
        waiting -> "${r.hits} 锤   ·   最长连中 ${r.bestChain}"
        issue!=null -> issue.short
        pair && r.answering -> "再抬锤，敲第二下"
        pair && r.interval!=null -> "${r.interval} ms   ·   "+r.beatText(true)
        pair -> "两下轻敲  ·  间隔 ${r.period} ms"
        last==null -> if(tempo)"试着均匀轻敲" else "抬起锤面，对准亮圈"
        tempo -> r.beatText()+"   ·   "+last.offset()
        else -> last.offset()
    }
    if(!free)KilnProgress(r.hits,r.course.count)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(24.dp),
        verticalAlignment=Alignment.CenterVertically){
        val chart=Modifier.width(278.dp).fillMaxHeight()
        if(pair)PairChart(r,chart) else ImpactDial(r,chart)
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.SpaceEvenly){
            val count=if(pair)"${r.splits.size} / 6 组" else if(free)"${r.hits} 锤" else "${r.hits} / ${r.course.count} 锤"
            val input=if(ended)r.controls else last?.label ?: if(s.rig.enabled && s.rig.bound(s.rig.primary))"追踪器" else "裸手或手柄"
            StarText(count+"   ·   "+input+
                when{pair->"   ·   目标 ${r.period} ms";tempo->"   ·   ${r.setup.tempo} BPM";else->""},18,seaGlass,true)
            StarText(goal,if(tempo)23 else 26,if(issue!=null)bronze else lanternGold,true)
            StarText("圆心 ${r.centers} 次   ·   命中率 ${r.pct}%   ·   注视锁定 ${r.watched} 次",18,warmWhite,true)
            if(waiting || ended){
                if(pair)StarText("合拍 ${r.together} 组   ·   平均相差 ${r.deviation} ms   ·   偏离 ${r.average} mm",17,quietBlue)
                else StarText("平均偏离 ${r.average} mm   ·   最近 ${r.nearest ?: 0} mm   ·   最长 ${r.bestChain} 连",17,quietBlue)
                DojoReplay(d,r)
            }else{
                val speed=if(r.interval!=null && r.interval<=4000)"${r.bpm} BPM" else "等待下一锤"
                StarText("连中 ${r.chain}   ·   $speed   ·   "+when{
                    s.spotLocked->"注视已锁定"
                    last?.eye==true->"上锤有注视"
                    else->"锤面判定"
                },17,seaGlass)
                StarText(s.dojoHint(s.rig.primary,issue) ?: when{
                    issue!=null -> issue.tip
                    pair && r.answering -> "第二锤也要先抬锤，再用锤面轻敲。"
                    pair -> "每组两锤，放松手腕。组间可以歇一会儿，换到试器架可以调拍。"
                    last==null -> "锤面抬起一掌，朝下轻敲。练习不启用代挥。"
                    r.course==DojoCourse.WALK -> "跟随剑上的下一处标记。左图以每锤的目标为中心。"
                    tempo -> "轻敲即可，保持均匀间隔。第一锤只计准度。"
                    last.center -> "金圈半径 18 毫米。白环标出刚才这一锤。"
                    else -> "按偏移反方向微调。白环为最新一锤，图外点贴边显示。"
                },17,quietBlue,lines=2)
            }
        }
    }
}

@Composable
private fun DojoReplay(d:DojoDesk,r:DojoRun){
    KeyRow{
        Key(if(r.ended)"再练一轮" else "重新开始",Modifier.weight(1f),r.ended){d.start(r.course)}
        Key("选其他练习",Modifier.weight(1f),click=d::menu)
    }
}

@Composable
private fun ColumnScope.DuetResults(s:ForgeSession,d:DojoDesk,r:DojoRun){
    val waiting=d.screen==DojoScreen.PAUSED
    val issue=r.advice
    val last=r.last
    KilnProgress(r.hits,r.course.count)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(24.dp)){
        DuetChart(s,r,Modifier.width(288.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.SpaceEvenly){
            StarText("${r.hits} / ${r.course.count} 音   ·   左手 ${r.leftHits} 锤   ·   右手 ${r.rightHits} 锤",18,seaGlass,true)
            val cue=when{
                r.ended -> r.medal+"   ·   ${r.mark} 分"+if(r.freshBest)"   新纪录" else ""
                waiting -> "继续后  ·  "+r.duetCue
                else -> "下一锤  ·  "+r.duetCue
            }
            StarText(cue,27,lanternGold,true)
            if(waiting || r.ended){
                StarText("圆心 ${r.centers} 次   ·   最长 ${r.bestChain} 连中   ·   平均偏离 ${r.average} mm",17,warmWhite,true)
                StarText(if(r.ended)"${r.controls}   ·   越靠近靶心、连续命中越多，得分越高。"
                    else "已保留当前进度，继续时从第 ${r.hits+1} 音开始。",16,quietBlue,lines=2)
                DojoReplay(d,r)
            }else{
                val feedback=when{
                    issue!=null -> issue.short+"   ·   这次不计数"
                    last==null -> "两手各持一锤，先左后右，交替轻敲。"
                    else -> last.label+"   ·   "+last.offset()
                }
                StarText(feedback,19,if(issue!=null)bronze else warmWhite,true)
                StarText("连中 ${r.chain}   ·   最长 ${r.bestChain} 连中   ·   圆心 ${r.centers} 次",17,seaGlass)
                StarText(s.dojoHint(if(r.leftNext)0 else 1,issue) ?: issue?.tip ?: "双锤保持间距，各敲一端。无需赶拍，瞄准亮圈再落锤。",
                    17,quietBlue,lines=2)
            }
        }
    }
}
