package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val tideGold get()=ForgeSwatch.MenuGold.color
private val sea get()=ForgeSwatch.FrenzyIce.color
private val tidePale get()=ForgeSwatch.MenuMuted.color
private val tidePad get()=ForgeSwatch.WorkshopFace.color

@Composable
internal fun TidePanel(s:ForgeSession){
    val desk=s.tides
    val run=desk.run
    val book=s.account.archive.tide
    var study by remember {mutableStateOf(false)}
    SkyPanel{
        when {
            run!=null && desk.conducting -> TidePlaying(s,run)
            study -> TideStudy(s,book){study=false}
            run?.complete==true -> TideFinish(s,run,book){study=true}
            else -> TideShelf(s,run,book){study=true}
        }
    }
}

@Composable
private fun ColumnScope.TideShelf(s:ForgeSession,run:TideRun?,book:TideBook,study:()->Unit){
    val live=s.tides.live
    var song by remember(run?.song){mutableStateOf(run?.song ?: TideSong.entries.firstOrNull{book.medals[it.ordinal]<3} ?: TideSong.SPRAY)}
    val family=song.family
    val stars=book.score(family)
    val tint=StarGlaze.entries[song.glaze]
    val shapes=remember(song){BladeLook(56L+song.ordinal,song.glaze,song.form,song.ordinal%4)}
    val possible=!live || book.unlocked(song) && (run==null || run.song==song)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        StarText("鲛宫回响",26,tideGold,true)
        StarText((if(live)"契约演奏" else "自由练习")+"    ${book.stars}/48 星",17,sea)
        Spacer(Modifier.weight(1f))
        Key("研习 · ${book.shells} 音贝",current=book.shells>0,click=study)
        Key("返回",click=s::back)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        repeat(4){f->
            Key("${BladeLook.names[12+f]}  ${book.score(f)}",Modifier.weight(1f),family==f){
                song=TideSong.entries[f*4+(run?.song?.takeIf{it.family==f}?.let{it.ordinal%4} ?: 0)]
            }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            repeat(4){i->
                val row=TideSong.entries[4*family+i]
                val mark=book.medals[row.ordinal]
                val suffix=when{
                    run?.song==row->"续奏"
                    live && !book.unlocked(row)->"未开放"
                    else->"★".repeat(mark)+"☆".repeat(3-mark)
                }
                Key("${row.rule.title}    ${row.title}    $suffix",Modifier.fillMaxWidth().weight(1f),song==row){song=row}
            }
        }
        Column(Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(tidePad).padding(10.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
            BladePreview(shapes,Modifier.fillMaxWidth().weight(1f))
            StarText("${tint.title}  ·  "+(if(stars>=6)"已解锁" else "本组 $stars/6 星"),16,tideGold,true)
            StarText(song.rule.guide,16,sea,lines=2)
            val action=when{
                !live->"练习《${song.title}》"
                run!=null && run.song!=song->"本件已选《${run.song.title}》"
                run!=null->"续奏第 ${run.phrase+1} 段"
                !possible->"上一曲取得一星后开放"
                else->"选定《${song.title}》并演奏"
            }
            Key(action,Modifier.fillMaxWidth(),possible,possible){s.playSong(song)}
        }
    }
    StarText(if(live)"每件可选一曲。奏完三段可提升剑值，选择保留原作或点化。最高星数提升可得音贝。"
        else "练习可试所有乐曲，不消耗剑胚、不计星。契约中完成第六锤后，从锻台进入正式演奏。",16,tidePale)
}

@Composable
private fun ColumnScope.TideStudy(s:ForgeSession,book:TideBook,leave:()->Unit){
    var art by remember{mutableStateOf(TideArt.entries.firstOrNull{book.level(it)<3} ?: TideArt.SLOW)}
    val n=book.level(art)
    Header("音律研习","可用音贝 ${book.shells}   ·   研习 ${book.ranks.sum()}/24 阶",leave)
    repeat(2){row->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            repeat(4){col->
                val it=TideArt.entries[4*row+col]
                Key("${it.title}  ${book.level(it)}/3",Modifier.weight(1f),it==art){art=it}
            }
        }
    }
    Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(tidePad).padding(15.dp),
        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
        StarText(art.detail,19,sea,true)
        StarText("每曲只按最高星数给音贝。超出减免的错音和提示共 0 次得三星，1～2 次得二星。",16,tidePale)
        StarText("演奏中可免费重听。奏完后学习的奖励类研习，从下件开始结算。",16,tidePale)
    }
    val ready=n<3 && book.shells>n
    Key(if(n==3)"已满阶" else "升至 ${n+1} 阶  ·  需要 ${n+1} 音贝",Modifier.fillMaxWidth(),ready,ready){s.learnSong(art)}
}

@Composable
private fun ColumnScope.TidePlaying(s:ForgeSession,run:TideRun){
    val desk=s.tides
    val track=run.song
    val book=s.account.archive.tide
    val count=run.notes.length
    val show=desk.listening
    val free=(book.level(TideArt.HINT)-run.hints).coerceAtLeast(0)
    val tip=when{
        show && desk.pulse>=0->"看灯 · ${desk.pulse+1} 号"
        show->"听示范"
        run.assisted->"下一音 · ${run.lane+1} 号"
        desk.fault->"错音 · 请再敲一次"
        else->"轮到你 · 第 ${run.index+1} 音"
    }
    Header("《${track.title}》","第 ${run.phrase+1}/3 段    ${track.rule.title}    "+(if(desk.live)"正式演奏" else "练习"),desk::stop)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
        StarText(tip,22,if(desk.fault && !show)ForgeSwatch.FrenzyRose.color else tideGold,true)
        StarText(track.rule.guide,17,sea)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        repeat(count){i->
            val known=i<run.index
            val here=if(show)i==desk.cursor else i==run.index
            val color=when{here->tideGold;known->sea;else->tidePad}
            Box(Modifier.weight(1f).height(41.dp).clip(RoundedCornerShape(12.dp)).background(color),contentAlignment=Alignment.Center){
                StarText(when{show && here->run.notes[i].toString();!show && known->run.answer[i].toString();else->"·"},
                    21,if(here || known)ForgeSwatch.MenuDark.color else tidePale,true)
            }
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        val names=listOf("宫","商","角","徵","羽")
        for(i in 0..4){
            val lit=i==desk.lit
            val hint=desk.hint==i
            val face=when{
                hint->ForgeSwatch.FrenzyLilac.color
                lit && desk.fault->ForgeSwatch.FrenzyRose.color
                lit->tideGold
                else->ForgeSwatch.MenuButton.color
            }
            val text=if(lit || hint)ForgeSwatch.MenuDark.color else ForgeSwatch.MenuCream.color
            if(s.rig.enabled)Box(Modifier.fillMaxHeight().weight(1f).clip(RoundedCornerShape(16.dp)).background(face),
                contentAlignment=Alignment.Center){
                StarText("${i+1}   ${names[i]}",22,text,true)
            } else Button(onClick={s.musicLane(i)},modifier=Modifier.fillMaxHeight().weight(1f),
                colors=ButtonDefaults.buttonColors(containerColor=face,contentColor=text)){
                Column(horizontalAlignment=Alignment.CenterHorizontally){
                    StarText("${i+1}   ${names[i]}",21,text,true)
                    StarText(when{hint->"提示";lit && desk.fault->"错音";lit && show->"听";lit->"命中";else->"●".repeat(i+1)},15,text)
                }
            }
        }
    }
    StarText(if(s.rig.enabled)"看灯后，用追踪锤敲回剑面上的音位。从左到右依次为 1～5。" else "从左到右 1～5。看灯后敲回，或点上方按键。目光锁定后仍需挥锤或按下确认。",16,tidePale)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        StarText("已敲 ${run.index}/$count  ·  错音 ${run.mistakes}  ·  提示 ${run.hints}",16,tidePale)
        Spacer(Modifier.weight(1f))
        Key("免费重听",enabled=!show,click=desk::listen)
        Key(if(run.assisted)"已提示" else if(free>0)"提示 · 免费 $free" else "提示 · 计次",
            enabled=!show && !run.assisted,click=desk::ask)
    }
}

@Composable
private fun ColumnScope.TideFinish(s:ForgeSession,run:TideRun,book:TideBook,study:()->Unit){
    val t=s.tides
    val song=run.song
    val mark=run.stars(book)
    Header(if(t.live)"回响完成" else "练习结束","《${song.title}》    ${"★".repeat(mark)}    错音 ${run.mistakes}   提示 ${run.hints}",
        if(t.live)s::back else t::stop)
    if(!t.live){
        BladePreview(BladeLook(56L+song.ordinal,song.glaze,song.form),Modifier.weight(1f).fillMaxWidth())
        StarText("练习星级只供参考。正式演奏后可以将自己的作品点化成${song.treasure}。",17,sea)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Key("返回选曲",Modifier.weight(1f),click=t::stop)
            Key("再练一次",Modifier.weight(1f),true){s.playSong(song)}
        }
        return
    }
    val g=s.game ?:return
    val glaze=s.account.archive.unlocked(song.glaze)
    val after=song.sample(g.look)
    val tinted=after.copy(glaze=song.glaze)
    StarText(g.last,16,tideGold,lines=2)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        val options=listOf(g.look,after,tinted)
        val buttons=listOf("保留原作","点化器型",if(glaze)"点化并上釉" else "本组需 6 星")
        repeat(3){i->
            val look=options[i]
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(tidePad).padding(9.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                StarText(look.formName,18,sea,true)
                BladePreview(look,Modifier.fillMaxWidth().weight(1f))
                StarText(look.styleName,15,tidePale)
                Key(buttons[i],Modifier.fillMaxWidth(),i==1,i!=2 || glaze){s.pickTreasure(i>0,i==2)}
            }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        StarText("点化保留纹样和数值。每件只能确认一次，返回可稍后决定。",16,tidePale)
        Spacer(Modifier.weight(1f))
        Key("研习 · ${book.shells} 音贝",click=study)
    }
}
