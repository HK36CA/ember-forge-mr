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

private val gold get()=ForgeSwatch.MenuGold.color
private val green get()=ForgeSwatch.FrenzyMint.color
private val teal get()=ForgeSwatch.FrenzyIce.color
private val paper get()=ForgeSwatch.MenuCream.color
private val quiet get()=ForgeSwatch.MenuMuted.color
private val spacing get()=Arrangement.spacedBy(8.dp)

@Composable
private fun FavorPanel(s:ForgeSession,t:Traveler,book:LetterBook,today:ForgeGame?,height:Modifier){
    val now=today?.seat
    val bond=book.bond(t)
    val immediate=today?.canWelcome==true
    val ready=now?.person==t
    val status=when {
        now?.spent==true->"今天已请${now.person?.title}相助，明早可再用。"
        immediate->"首件取料前可调整今天的同行旅人。"
        today==null->"邀请一位同行。每天首锤后，可在砧前选一招。"
        ready->"今天与${t.title}同行 · ${now?.bond} 封信。首锤后可选一招，入神时休息。"
        else->"今日同行 · "+(now?.person?.title ?: "无人")+"。新邀请在下一日或新契约生效。"
    }
    Column(height.fillMaxWidth(),verticalArrangement=spacing){
        StarText(status,17,teal,true,lines=2)
        key(t){
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=spacing){
                for(f in Favor.entries.filter{it.person==t}){
                    val usable=today?.favorReady(f)==true
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=spacing,verticalAlignment=Alignment.CenterVertically){
                        val text=when {
                            bond<f.need -> "${f.need} 封 · ${f.title}"
                            usable -> "用 · ${f.title}"
                            else -> f.title
                        }
                        Key(text,Modifier.width(156.dp),usable,usable){ s.assistance(f) }
                        Box(Modifier.weight(1f)){StarText(f.text,16,if(bond>=f.need)paper else quiet,lines=3)}
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=spacing,verticalAlignment=Alignment.CenterVertically){
        val cancel=book.guest==t.ordinal && (!immediate || now==book.seat())
        val invite=if(immediate)"今天同行" else "邀请同行"
        Key(if(cancel)"取消邀请" else invite,current=!cancel,enabled=bond>0) { s.invite(if(cancel) -1 else t.ordinal) }
        Box(Modifier.weight(1f)){
            val label=if(bond==0)"先完成一封来信。满 1、3、5、8 封各解锁一招。"
                else "已约 · ${book.visitor?.title ?: "无人"}    上下滑动可看全部四招。"
            StarText(label,16,quiet,lines=2)
        }
    }
}

// Decode once while the desk is open. Inset the four source rectangles to avoid
// bleeding between neighboring portraits at the fractional headset panel scale.
@Composable
private fun Portrait(person:Traveler) {
    val resources=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,resources) {
        value=withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources,R.drawable.travelers)?.asImageBitmap()
        }
    }
    Canvas(Modifier.size(182.dp).clip(RoundedCornerShape(20.dp)).background(ForgeSwatch.MenuButton.color)) {
        val art=sheet ?: return@Canvas
        val w=art.width/2
        val h=art.height/2
        val n=person.ordinal
        drawImage(art,srcOffset=IntOffset(n%2*w+3,n/2*h+3),srcSize=IntSize(w-6,h-6),
            dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun TravelerPanel(s:ForgeSession){
    val book=s.account.archive.letters
    val today=if(s.inWorkshop)s.game else null
    val visitor=today?.seat?.person ?: book.visitor
    val first=when {
        s.showHelp && visitor!=null -> visitor.ids.first
        s.reply>=0 -> s.reply
        book.pinned>=0 -> book.pinned
        book.recent>=0 -> book.recent
        else -> 0
    }
    var chosen by remember { mutableIntStateOf(first) }
    var favors by remember { mutableStateOf(s.showHelp) }
    GuideFocus(if(favors)"visitor" else "letters")
    val note=LetterShelf.items[chosen]
    val t=note.traveler
    val done=book.finished(chosen)
    val follow=book.pinned==chosen
    val nav=rememberScrollState()
    LaunchedEffect(chosen,favors){nav.scrollTo(0)}
    SkyPanel {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=spacing,verticalAlignment=Alignment.CenterVertically) {
            StarText("旅人来信",24,gold,true)
            StarText("${book.count} / 32",16,teal)
            Spacer(Modifier.weight(1f))
            Key("信笺",current=!favors){favors=false}
            Key("同行与相助",current=favors){favors=true}
            Key(if(s.inWorkshop)"回到工坊" else "返回",click=s::back)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=spacing) {
            for(who in Traveler.entries) {
                Key("${who.title}   ${book.bond(who)} / 8",Modifier.weight(1f),current=t==who){
                    chosen=when {
                        book.pinned in who.ids -> book.pinned
                        else -> who.ids.firstOrNull(book::canPin) ?: who.ids.last
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(19.dp)) {
            Column(Modifier.width(188.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=spacing){
                Portrait(t)
                StarText("${t.trade} · ${t.title}",19,gold,true)
                StarText(if(book.guest==t.ordinal)"已约下次同行" else if(book.bond(t)>0)"可邀请同行" else "首次回信后可邀请",16,teal)
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=spacing) {
                if(favors) {
                    FavorPanel(s,t,book,today,Modifier.weight(1f))
                } else {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        for(i in t.ids) {
                            Key((i%8+1).toString(),Modifier.weight(1f),i==chosen,book.finished(i)||book.canPin(i)){chosen=i}
                        }
                    }
                    Column(Modifier.weight(1f).verticalScroll(nav),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        val status=when {
                            done && s.reply==chosen -> "回信送达"
                            done -> "已回信"
                            follow -> "追踪中"
                            else -> "待回信"
                        }
                        StarText("${note.branch} · ${note.title}    /    $status",20,if(done)green else gold,true)
                        StarText(if(done)note.reply else note.request,18,paper,lines=4)
                        if(!done) {
                            val task=if(today!=null)note.progress(today) else "${note.to.title} · ${note.conditions()}"
                            StarText(task,17,teal,true,lines=2)
                        }
                        StarText((if(done)"已收到  " else "回礼  ")+note.pay,16,quiet,lines=2)
                        if(done)StarText("原信  "+note.request,16,quiet,lines=4)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=spacing,verticalAlignment=Alignment.CenterVertically){
                        if(done) {
                            val gift=note.prize
                            if(gift!=null) {
                                val on=s.account.archive.glaze==gift.ordinal
                                Key(if(on)"星釉已启用" else "使用回礼星釉",enabled=!on) { s.wearGlaze(gift.ordinal) }
                            }
                            val open=t.ids.filter(book::canPin)
                            for(i in open) {
                                val next=LetterShelf.items[i]
                                Key(if(open.size==1)"下一封 · ${next.title}" else next.branch,current=true){ chosen=i }
                            }
                            if(open.isEmpty())Key("查看同行技",current=true){favors=true}
                        } else {
                            Key(if(follow)"取消追踪" else if(book.pinned>=0)"改追这封" else "追踪这封",current=!follow){
                                s.follow(if(follow) -1 else chosen)
                            }
                            val text=if(follow)"按要求处置作品，自动回信。来信长期有效。"
                                else book.current?.let{"正在追踪  ${it.traveler.title} · ${it.title}"} ?: "追踪后，可在任一契约中完成。"
                            Box(Modifier.weight(1f)){StarText(text,16,quiet,lines=2)}
                        }
                    }
                }
            }
        }
    }
}
