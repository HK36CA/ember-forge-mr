package com.pondledger.mr.content

import android.graphics.BitmapFactory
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
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val brass get()=ForgeSwatch.MenuGold.color
private val pearl get()=ForgeSwatch.MenuCream.color
private val tide get()=ForgeSwatch.FrenzyIce.color
private val pad get()=ForgeSwatch.MenuButton.color
private val card=RoundedCornerShape(15.dp)

@Composable
internal fun marketAtlas():ImageBitmap?{
    val res=LocalContext.current.resources
    val atlas by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.night_market,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return atlas
}

@Composable
internal fun MarketPanel(s:ForgeSession){
    val b=s.account.archive.market
    val night=b.night
    val board=b.bids()
    val portraits=marketAtlas()
    var tab by remember{mutableIntStateOf(0)}
    var confirm by remember(night){mutableStateOf(false)}
    GuideFocus(if(board!=null || tab==3)"haggle" else "market")
    SkyPanel{
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                StarText(night?.title ?: "百面夜市",23,brass,true)
                StarText(if(night==null)"${b.stars}/72 星    ${b.tickets} 市券    已成交 ${b.sales} 单"
                    else "第 ${night.item}/3 件   ${night.score} 分    摘星 ${night.goals.joinToString(" / ")}",16,pearl)
            }
            if(night!=null && board==null && tab==0)Key("收摊"){confirm=true}
            if(!confirm && tab==0)Key("回礼 ${b.gifts.sum()}/24"){tab=3}
            if(tab!=0)Key("回摊位",current=true){tab=0}
            else if(board==null)Key("研习 · ${b.tickets}"){tab=1}
            Key(if(tab==2)"知道了" else "玩法",current=tab==2){tab=if(tab==2)0 else 2}
            Key(if(s.marketTable)"回工坊" else "返回",click=s::back)
        }
        when{
            confirm->{
                Spacer(Modifier.weight(1f))
                Caption("收起这一晚的摊位？",true)
                Caption("已赚的金币、市券和历史星级都会保留。本夜进度、茶水和摊位牌会清空。只想离开一会儿，选择返回就能接着摆摊。")
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Key("继续摆摊",current=true){confirm=false}
                    Key("确认收摊"){s.changeMarket(b){it.close()}}
                }
                Spacer(Modifier.weight(1f))
            }
            tab==1->MarketSchool(s,b)
            tab==2->MarketRules()
            tab==3->PatronGifts(s,b,portraits)
            board!=null->Auction(s,b,board,portraits)
            night==null->ChooseNight(s,b,portraits)
            night.choose->ChooseCharm(s,b,night)
            else->Consignment(s,b,night,portraits)
        }
    }
}

@Composable
private fun ColumnScope.PatronGifts(s:ForgeSession,b:MarketBook,image:ImageBitmap?){
    val a=s.account.archive
    var pick by remember{mutableIntStateOf(b.night?.host?.ordinal ?: (a.focus-28).takeIf{it in 0..7} ?: 0)}
    val buyer=NightBuyer.entries[pick]
    val rank=b.gifts[pick]
    val active=a.focus==buyer.form && (rank<2 || a.glaze==buyer.glaze.ordinal)
    val mark=if(active && rank==3)a.print else -1
    val sample=remember(pick,mark){BladeLook(314L+pick,buyer.glaze.ordinal,buyer.form,mark)}
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(288.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            repeat(4){r->
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    repeat(2){c->
                        val id=r*2+c
                        val p=NightBuyer.entries[id]
                        Row(Modifier.weight(1f).fillMaxHeight().clip(card).background(if(pick==id)brass.copy(alpha=.27f) else pad)
                            .clickable{pick=id}.padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            TaleIcon(image,id,Modifier.size(46.dp))
                            Column{
                                StarText(p.nameTag,17,if(pick==id)brass else pearl,true)
                                StarText("${b.gifts[id]}/3 礼",15,tide)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            StarText("${buyer.street}  ·  ${buyer.treasure}  ×  ${buyer.glaze.title}",19,brass,true)
            BladePreview(sample,Modifier.weight(1f).fillMaxWidth())
            StarText("偏好   ${buyer.request}     已成交 ${b.visits[pick]} 单",15,pearl)
            StarText(if(rank==3)"已收齐  ·  点选纹样" else "下一礼   ${buyer.reward(rank+1)}",17,tide,true)
            StarText(buyer.wish(rank),16,pearl,lines=2)
            if(rank==3)Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                motifNames.forEachIndexed{i,label->
                    Key(label,Modifier.weight(1f),mark==i){s.patronStyle(buyer,if(mark==i)-1 else i)}
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.weight(1f)){
            StarText(if(a.cases.draft>=0)"下件优先用藏阁预约，之后按定形制作。"
                else "下次普通上砧生效   ·   ${BladeLook.names.getOrNull(a.focus) ?: "随机"} / ${StarGlaze.entries.getOrNull(a.glaze)?.title ?: "随机"}",15,tide,lines=2)
        }
        Key("全部随机",enabled=a.focus>=0 || a.glaze>=0){s.patronStyle(null)}
        Key(when{rank==0->"首次成交解锁";active->"定形中";rank==1->"使用此器型";else->"使用器型和星釉"},
            current=rank>0 && !active,enabled=rank>0 && !active){s.patronStyle(buyer)}
    }
}

@Composable
private fun ColumnScope.ChooseNight(s:ForgeSession,b:MarketBook,image:ImageBitmap?){
    var id by remember{mutableIntStateOf(b.records.indices.last(b::open))}
    var tier by remember{mutableIntStateOf(id/8)}
    val stage=MarketNight(id)
    val host=stage.host
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        listOf("初市","闹市","盛会").forEachIndexed{i,title->
            val count=b.records.drop(i*8).take(8).sum()
            Key("$title    $count/24 星",Modifier.weight(1f),tier==i){
                tier=i
                id=(i*8..i*8+7).lastOrNull(b::open) ?:i*8
            }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(13.dp)){
        Column(Modifier.width(368.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            repeat(4){row->
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    repeat(2){col->
                        val key=tier*8+row*2+col
                        val lit=b.open(key)
                        val owner=NightBuyer.entries[key%8]
                        Row(Modifier.weight(1f).fillMaxHeight().clip(card).background(if(key==id)brass.copy(alpha=.23f) else pad)
                            .clickable{id=key}.padding(horizontal=7.dp),
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            TaleIcon(image,owner.ordinal,Modifier.size(42.dp))
                            Column{
                                StarText(owner.street,17,if(key==id)brass else if(lit)pearl else ForgeSwatch.MenuMuted.color,true)
                                StarText(if(lit)"${b.records[key]} / 3 星" else "尚未解锁",14,if(lit)tide else brass)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                TaleIcon(image,host.ordinal,Modifier.size(78.dp))
                Column(Modifier.weight(1f)){
                    StarText("东家 · ${host.nameTag}    成交 ${b.visits[host.ordinal]} 单",19,brass,true)
                    StarText(host.greeting,16,pearl,lines=2)
                }
            }
            StarText("街规   ${host.custom}",17,tide,true)
            StarText("三件累计    ${stage.goals.joinToString(" / ")} 分摘星",16)
            if(b.report.isNotBlank())StarText(b.report,15,brass,lines=2)
            else StarText("一星开下一街。每件至少三锤，可分多份契约完成。",16,pearl,lines=2)
            Spacer(Modifier.weight(1f))
            Key(if(b.open(id))"去${host.street}摆摊" else "先在第 $id 场拿到一星",
                Modifier.fillMaxWidth(),true,b.open(id)){s.changeMarket(b){it.begin(id)}}
        }
    }
}

@Composable
private fun ColumnScope.ChooseCharm(s:ForgeSession,b:MarketBook,n:MarketNight){
    StarText(b.report,18,tide,true)
    StarText("挑一张摊位牌   ·   本夜剩余 ${3-n.sold.size} 件都生效",21,brass,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        n.options.forEach{k->
            Column(Modifier.weight(1f).fillMaxHeight().background(pad,card).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                StarText(k.title,22,brass,true)
                StarText(k.rule,17,pearl,lines=4)
                Spacer(Modifier.weight(1f))
                Key("带上${k.title}",Modifier.fillMaxWidth()){s.changeMarket(b){it.take(k)}}
            }
        }
    }
    StarText("已接待   "+n.sold.joinToString("  /  "){NightBuyer.entries.getOrNull(it)?.nameTag ?: "仅底价"},16)
}

@Composable
private fun ColumnScope.Consignment(s:ForgeSession,b:MarketBook,n:MarketNight,image:ImageBitmap?){
    val g=s.game?.takeIf{s.marketTable && it.phase==Phase.FORGE}
    val preview=g?.let{b.opening(it)}
    val existing=StallCharm.entries.filter(n::has).joinToString(" · "){it.title}
    StarText("街规   ${n.host.custom}     "+if(existing.isEmpty())"这件的三位买家" else "摊位牌   $existing",17,tide,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        n.buyers.forEachIndexed{i,guest->
            Column(Modifier.weight(1f).fillMaxHeight().background(pad,card).padding(10.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(11.dp),verticalAlignment=Alignment.CenterVertically){
                    TaleIcon(image,guest.ordinal,Modifier.size(66.dp))
                    Column{
                        StarText((if(i==0)"东家 · " else "")+guest.nameTag,19,brass,true)
                        StarText("来往 ${b.visits[guest.ordinal]} 单  礼 ${b.gifts[guest.ordinal]}/3",15)
                    }
                }
                val result=g?.takeIf{it.strikes>0}?.let(guest::fit)
                guest.request.split(" · ").forEachIndexed{k,line->
                    val hit=result?.get(k)
                    StarText((if(hit==true)"已达成   " else if(hit==false)"还需要   " else "偏好   ")+line,16,if(hit==true)tide else pearl)
                }
                val seat=preview?.seats?.get(i)
                if(seat!=null)StarText("起报 ${seat.bid}    耐心 ${seat.patience}",16,brass,true)
                if(seat!=null && seat.gift>0)StarText("回礼  ${guest.reward(seat.gift)}",15,tide,true)
            }
        }
    }
    if(g!=null && preview!=null){
        StarText("底价全额到账，寄售会消耗这件作品，不计进贡。每件最多议价三轮。",16)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Key("继续锻造",Modifier.weight(1f),click=s::back)
            Key("寄售 ${preview.name}   +${compactPoints(preview.base)} 金币",Modifier.weight(2f),true){s.consign(b,g)}
        }
    }else{
        StarText("在契约里至少打三锤，点锻造台左侧「夜市寄售」。直接卖出不会送到夜市。",16)
        Key(if(s.marketTable)"回工坊 · ${g?.strikes ?: 0}/3 锤" else if(s.canContinue)"继续契约" else "回首页签约",
            Modifier.fillMaxWidth(),true){if(s.marketTable || !s.canContinue)s.back() else s.resume()}
    }
}

@Composable
private fun ColumnScope.Auction(s:ForgeSession,b:MarketBook,board:Bidding,image:ImageBitmap?){
    val n=board.run
    val lot=board.lot
    val first=lot.seats.indexOfFirst{it.present}
    var pick by remember{mutableIntStateOf(lot.light)}
    val selected=if(lot.seats[pick].present || first<0)pick else first
    val deal=board.deal(if(first<0)-1 else selected)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        StarText("${lot.name} · 已收 ${compactPoints(lot.base)}",16,pearl)
        Spacer(Modifier.weight(1f))
        StarText("${n.host.custom}    余 ${3-lot.turn} 轮    茶 ${n.tea}",16,tide,true)
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        n.buyers.forEachIndexed{i,guest->
            val seat=lot.seats[i]
            val lit=seat.present && board.glow(i) && !lot.over
            val on=selected==i && seat.present
            Column(Modifier.weight(1f).fillMaxHeight().clip(card)
                .background(if(on)brass.copy(alpha=.31f) else if(lit)tide.copy(alpha=.17f) else pad)
                .clickable(enabled=seat.present){pick=i}.padding(9.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    TaleIcon(image,guest.ordinal,Modifier.size(70.dp))
                    Column{
                        StarText(guest.nameTag+if(lit)" · 亮席" else if(i==0)" · 东家" else "",17,if(lit)tide else if(on)brass else pearl,true)
                        StarText(if(seat.present)"报价  ${seat.bid}" else "已离席",20,brass,true)
                        StarText(if(on)"已选 · 耐心 ${seat.patience}" else if(seat.present)"耐心  ${seat.patience}" else if(lot.over)"本轮已离席" else "请茶回席",15)
                    }
                }
                val d=board.deal(i)
                if(d!=null)StarText("得 ${d.points} 分    加价 ${d.premium}%    ${d.tickets} 券",15,if(on)brass else pearl,true)
                else StarText("此刻无法成交",15)
                if(d!=null && d.gift>0)StarText("回礼  ${guest.reward(d.gift)}",15,tide,true)
            }
        }
    }
    StarText(lot.event.ifEmpty{"点头像选客。荐货会让其余两家耐心减一，封签失败会离席，请茶能让全场回席。"},16,tide)
    if(!lot.over){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Key("荐货 +${board.pitch(selected)}",Modifier.weight(1f),board.glow(selected)){
                s.changeMarket(b){board.play(selected,BidCall.PITCH)}
            }
            Key("封签 +${board.jump} · ${board.chance(selected)}%",Modifier.weight(1.3f)){
                s.changeMarket(b){board.play(selected,BidCall.SEAL)}
            }
            Key("请茶 +${board.focusTea} · 全场回席",Modifier.weight(1.35f),enabled=n.tea>0){
                s.changeMarket(b){board.play(selected,BidCall.TEA)}
            }
        }
    }
    if(deal!=null){
        val text=if(first<0)"全场离席 · 保留底价，领取 1 市券" else
            "与${n.buyers[selected].nameTag}成交   +${compactPoints(deal.money)} 金币   +${deal.points} 分   +${deal.tickets} 市券"
        Key(text,Modifier.fillMaxWidth(),true){s.closeDeal(b,if(first<0)-1 else selected)}
    }
}

@Composable
private fun ColumnScope.MarketSchool(s:ForgeSession,b:MarketBook){
    StarText("市集研习  ${b.ranks.sum()}/36 阶    余 ${b.tickets} 市券 · 起报和茶水从下件开始生效",18,tide,true)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        for(k in BazaarArt.entries){
            Row(Modifier.fillMaxWidth().background(pad,card).padding(9.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Box(Modifier.width(116.dp)){StarText("${k.title}  ${b.rank(k)}/3",18,brass,true)}
                Box(Modifier.weight(1f)){StarText(k.detail,16,pearl,lines=2)}
                val cost=b.cost(k)
                Key(if(cost==0)"已满阶" else "升级 · $cost 券",Modifier.width(152.dp),
                    current=cost in 1..b.tickets,enabled=cost in 1..b.tickets){s.changeMarket(b){it.learn(k)}}
            }
        }
    }
}

@Composable
private fun ColumnScope.MarketRules(){
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        StarText("一夜三件   ·   寄售保底，议价赚差额",20,brass,true)
        Caption("先选一条街。东家每件都来，另外两位客人会轮换。照顾他们的偏好能提高起报和耐心。打够三锤，到左栏「夜市寄售」交件。普通售价立即到账，不计进贡。")
        Caption("点头像选客，每轮可以荐货、封签或请茶，最多三轮。任何时候都能与在场的一位客人成交。亮席每轮重新抽取，推荐给亮席涨得更多。")
        StarText("荐货稳抬价，封签搏高价，请茶留客",18,tide,true)
        Caption("荐货会让其他人耐心减一，归零就离席。封签只影响所选的客人，失败会让对方离席。还有人在时，一杯茶能把离席的人都请回来，全场涨价、回一点耐心。全部离席就只收底价和一张市券。")
        Caption("报价每点额外赚底价的 3%，这部分最高 90%。街规、研习和摊位牌还能加分或加钱。前三件累计到第一档分数即可开下一场，每颗新星另奖两张市券。")
        Caption("点击「回礼」可查看每位客人的三份礼物。首单解锁定形，交付指定作品获得星釉和选纹权。成交前会在买家头像下方标明本次回礼。")
        Caption("每件结算后都能带走收益。第一、二件之后各挑一张摊位牌，效果在这一夜叠加。返回会保留进度，换契约也能继续。")
    }
}
