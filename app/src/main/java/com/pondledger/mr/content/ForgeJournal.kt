package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import java.time.LocalDate

private val chartGold get()=ForgeSwatch.MenuGold.color
private val chartIce get()=ForgeSwatch.FrenzyIce.color
internal val motifNames=listOf("流线","星刻","鳞纹","羽纹")

// Draw the exact same BladeLook combinations as the collection screen, without rolling a real blank.
private val patterns by lazy {
    val samples=(1L..512L).map { BladeLook(it) }
    List(BladeLook.PATTERN_COUNT) { index ->
        val base=samples.first { it.appearance.shape==index/4%4 && it.appearance.motif==index%4 }
        base.copy(form=index/4)
    }
}

@Composable
internal fun ForgeJournal(s: ForgeSession) {
    val atlas=s.account.archive
    val book=atlas.journal
    var tab by remember { mutableIntStateOf(s.journalTab) }
    GuideFocus(when(tab){1->"patterns";2->"glaze";else->"bounty"})
    val due=(0..2).count(book::ready)
    SkyPanel {
        Header("工坊手册",currentAward(s) ?: "金币 ${compactPoints(s.account.coins)}    ·    工会印章 ${s.account.guild.stamps}",s::back)
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            val names=listOf(if(due>0)"悬赏可领 · $due" else "今日悬赏","万象器谱  ${atlas.discoveries}/${BladeLook.PATTERN_COUNT}",
                "星釉工坊  ${StarGlaze.entries.indices.count(atlas::unlocked)}/${StarGlaze.entries.size}")
            names.forEachIndexed { i,name -> Key(name,Modifier.weight(1f),i==tab) { tab=i } }
        }
        key(tab) {
            // The glaze picker scrolls its left column independently of the preview.
            val scroll=if(tab==2)Modifier else Modifier.verticalScroll(rememberScrollState())
            Column(Modifier.weight(1f).fillMaxWidth().then(scroll),
                verticalArrangement=Arrangement.spacedBy(8.dp)) {
                when(tab) {
                    0 -> Orders(s,book)
                    1 -> Patterns(s,atlas)
                    else -> Glazes(s,atlas)
                }
            }
        }
    }
}

@Composable
private fun Orders(s: ForgeSession,book: DayBook) {
    val date=LocalDate.ofEpochDay(book.date)
    val collected=if(book.claimed==7) "已全部领取，额外获得 2 枚印章" else "领完三份再获 2 枚印章"
    StarText("${date.monthValue} 月 ${date.dayOfMonth} 日    ·    $collected    ·    本地零点刷新",17,chartIce,true)
    book.orders.forEachIndexed { i,order ->
        val ready=book.ready(i)
        val paid=book.paid(i)
        Row(Modifier.fillMaxWidth().background(chartIce.copy(alpha=if(ready).13f else .045f),RoundedCornerShape(14.dp))
            .padding(horizontal=13.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                StarText(order.title,19,bold=true)
                Box(Modifier.fillMaxWidth().height(4.dp).background(chartIce.copy(alpha=.16f))) {
                    Box(Modifier.fillMaxWidth(book.counts[i].toFloat()/order.goal).fillMaxHeight()
                        .background(if(ready) chartGold else chartIce))
                }
            }
            StarText("${book.counts[i]} / ${order.goal}",17,chartIce)
            val medals=s.account.archive.tour.level(GalleryStudy.MEDAL)
            StarText("+${order.fee} 金币"+(if(medals>0)" · +$medals 印章" else ""),17,chartGold)
            Key(if(paid)"已领取" else if(ready)"领取" else "进行中",Modifier.width(131.dp),ready,ready) { s.claimOrder(i) }
        }
    }
    Caption("所有契约存档共享进度，试炼单独计分。累计已领 ${book.lifetime} 份。",muted=true)
}

@Composable
private fun Patterns(s:ForgeSession,atlas: StarArchive) {
    fun has(i:Int)=atlas.known(i)
    var index by remember { mutableIntStateOf(if(atlas.focus>=0)atlas.focus*4+atlas.print.coerceAtLeast(0) else patterns.indices.firstOrNull(::has) ?: 0) }
    val book=index/16
    val volumes=listOf("名剑","异宝","花灯","潮生","四时","天穹","四灵","东街","西市","雷霆","晴鸢")
    val sheet=book/4
    val sheets=(volumes.size+3)/4
    val form=index/4
    val known=atlas.canSelect(form)
    val sample=patterns[index]
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Key("翻卷 ${sheet+1}/$sheets ›"){index=((sheet+1)%sheets)*64+index%16}
        volumes.forEachIndexed { i,title ->
            if(i/4!=sheet)return@forEachIndexed
            Key(if(book==i)"${title.take(2)} ${atlas.volume(i)}" else title.take(2),Modifier.weight(1f),i==book) { index=i*16+index%16 }
        }
        Key(BladeLook.names.getOrNull(atlas.focus)?.let { "$it  ×" } ?: "随机器型",
            Modifier.weight(1.45f),atlas.focus<0) { s.focusForm(-1) }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1.33f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            repeat(4) { line ->
                val row=book*4+line
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    StarText(patterns[row*4].formName,16,chartIce)
                    repeat(4) { col ->
                        val i=row*4+col
                        Key(if(has(i))motifNames[col] else "· ${i+1}",Modifier.weight(1f),i==index) { index=i }
                    }
                }
            }
        }
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)) {
            StarText("${sample.formName} · ${motifNames[index%4]}",20,chartGold,true)
            BladePreview(sample,Modifier.fillMaxWidth().height(75.dp))
            StarText(if(has(index))"已收录" else "待发现 · 样式预览",16,chartIce)
            Key(when { atlas.focus==form -> "取消定形";known -> "下次起固定此器型";else -> "登记该器型后可定形" },
                Modifier.fillMaxWidth(),atlas.focus==form,known) { s.focusForm(if(atlas.focus==form)-1 else form) }
        }
    }
    val reward=listOf(StarGlaze.MASTER,StarGlaze.PRISM,StarGlaze.FESTIVAL,StarGlaze.PEARL,StarGlaze.YEAR,StarGlaze.GALAXY,StarGlaze.GUARDIANS,StarGlaze.MARKET_DAWN,StarGlaze.MARKET_DUSK,StarGlaze.STORM,StarGlaze.MEADOW)[book]
    val printing=atlas.focus==form && atlas.print==index%4
    if(atlas.imprint(form)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            Key(if(printing)"取消定纹" else "定形并拓印${motifNames[index%4]}",current=printing){
                s.printForm(form,if(printing)-1 else index%4)
            }
            StarText(if(atlas.print<0)"当前纹样随机" else "已定纹 · ${BladeLook.names[atlas.focus]} · ${motifNames[atlas.print]}",16,chartIce)
        }
    }
    Caption(if(atlas.volume(book)==16)"本卷已获${reward.title}。集齐前两卷另得日蚀流火，前三卷集齐得星河初晓。"
        else if(book==10)"在花溪鸢野取消定形和预约，普通起炉做晴鸢器。精饰或收藏登记，集齐得${reward.title}。"
        else if(book==9)"在雷鸣铸岛取消定形，普通起炉可出雷器。精饰或收藏登记，收齐获得${reward.title}。"
        else if(book>=7)"夜市回礼可定形、上釉、选纹。精饰或收藏登记，收齐本卷获得${reward.title}。"
        else if(book==6)"同一守护灵完成两种接力题，可在祝福时化形。集齐本卷获得${reward.title}。"
        else if(book==5)"藏剑巡展的天穹藏阁可预约器型。收齐本卷 16 格获得${reward.title}。"
        else if(book==4)"四时工单可定向制作，收齐本卷获得${reward.title}。"
        else if(book==3)"精饰、收藏或鲛宫回响点化均可登记。收齐本卷获得${reward.title}。"
        else "精饰或收藏可登记。收齐本卷得${reward.title}。巡展研习可提前定形和指定纹样。",muted=true)
}

@Composable
private fun Glazes(s: ForgeSession,atlas: StarArchive) {
    var chosen by remember { mutableIntStateOf(atlas.glaze) }
    var shape by remember { mutableIntStateOf(0) }
    val equipped=chosen==atlas.glaze
    val unlocked=atlas.unlocked(chosen)
    val system=StarChart.entries.getOrNull(chosen)
    val look=remember(shape,chosen) { patterns[shape*4+shape%4].copy(glaze=chosen) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                repeat((StarGlaze.entries.size+2)/2) { row ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        for(col in 0..1){
                            val i=row*2+col-1
                            if(i>=StarGlaze.entries.size){Spacer(Modifier.weight(1f));continue}
                            val title=StarGlaze.entries.getOrNull(i)?.title ?: "随机釉色"
                            Key(if(atlas.glaze==i)"✓ $title" else title,Modifier.weight(1f),chosen==i) {
                                chosen=i
                                if(i==StarGlaze.MEADOW.ordinal)shape=40
                                if(i in StarGlaze.TEAFOX.ordinal..StarGlaze.SUNLION.ordinal)
                                    shape=NightBuyer.entries[i-StarGlaze.TEAFOX.ordinal].form
                                if(i in StarGlaze.FIREBIRD.ordinal..StarGlaze.PANTHER.ordinal)
                                    shape=Guardian.entries[i-StarGlaze.FIREBIRD.ordinal].form
                            }
                        }
                    }
                }
            }
            Caption("上下滑动查看星釉，未解锁也可试色。",muted=true)
        }
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            StarText("${look.formName} · ${look.styleName}",19,chartGold,true)
            BladePreview(look,Modifier.fillMaxWidth().height(110.dp))
            val note=when {
                equipped -> "已使用 · 下次上砧生效"
                unlocked -> "下次上砧生效，保留原有藏剑配色"
                system!=null -> "在「${system.title}」正式挑战中获得一星解锁"
                chosen==StarGlaze.MASTER.ordinal -> "收齐名剑卷解锁"
                chosen==StarGlaze.PRISM.ordinal -> "收齐异宝卷解锁"
                chosen==StarGlaze.FESTIVAL.ordinal -> "收齐花灯卷解锁"
                chosen in StarGlaze.SAFFRON.ordinal..StarGlaze.LANTERN.ordinal -> {
                    val hall=chosen-StarGlaze.SAFFRON.ordinal
                    "巡展 · ${Exhibit.halls[hall]}  ${atlas.tour.hall(hall)}/6 星"
                }
                chosen==StarGlaze.KITE.ordinal -> "百器巡展满 36 星解锁"
                chosen==StarGlaze.NEBULA.ordinal -> "集齐前三卷 48 种组合解锁"
                chosen==StarGlaze.PEARL.ordinal -> "收齐潮生卷解锁"
                chosen==StarGlaze.ABYSS.ordinal -> "鲛宫回响满 48 星解锁"
                chosen in StarGlaze.CORAL.ordinal..StarGlaze.MANTA.ordinal -> {
                    val family=chosen-StarGlaze.CORAL.ordinal
                    "鲛宫回响 · ${BladeLook.names[12+family]}  ${atlas.tide.score(family)}/6 星"
                }
                chosen in StarGlaze.GARDEN_RED.ordinal..StarGlaze.GARDEN_MIDNIGHT.ordinal ->{
                    val c=chosen-StarGlaze.GARDEN_RED.ordinal
                    "花笺 · ${BloomChapter.entries[c].title}    ${atlas.garden.chapter(c)}/8 星"
                }
                chosen in StarGlaze.FIREBIRD.ordinal..StarGlaze.PANTHER.ordinal -> {
                    val beast=Guardian.entries[chosen-StarGlaze.FIREBIRD.ordinal]
                    "薪火接力 · ${beast.title}  已完成 ${atlas.relay.affinity(beast)}/4 种题"
                }
                chosen==StarGlaze.GUARDIANS.ordinal -> "收齐四灵卷 16 种纹样解锁"
                chosen==StarGlaze.FOURTEEN.ordinal -> "薪火接力 · 灵印 ${atlas.relay.badges}/14"
                chosen==StarGlaze.PACT.ordinal -> "天穹藏阁 · 四灵同契  ${atlas.cases.records[Cabinet.PACT.ordinal]}/3 星"
                chosen in StarGlaze.TEAFOX.ordinal..StarGlaze.SUNLION.ordinal -> {
                    val buyer=NightBuyer.entries[chosen-StarGlaze.TEAFOX.ordinal]
                    "百面夜市 · ${buyer.nameTag}的第二份回礼"
                }
                chosen==StarGlaze.MARKET_DAWN.ordinal -> "收齐东街卷 16 种纹样解锁"
                chosen==StarGlaze.MEADOW.ordinal -> "收齐晴鸢卷 16 种纹样解锁"
                chosen==StarGlaze.STORM.ordinal -> "收齐雷霆卷 16 种纹样解锁"
                chosen==StarGlaze.MARKET_DUSK.ordinal -> "收齐西市卷 16 种纹样解锁"
                chosen==StarGlaze.STREET.ordinal -> "藏阁 · 东街雅集  ${atlas.cases.records[Cabinet.BAZAAR.ordinal]}/3 星"
                chosen==StarGlaze.SUNCOURT.ordinal -> "藏阁 · 西市盛典  ${atlas.cases.records[Cabinet.DUNES.ordinal]}/3 星"
                chosen in StarGlaze.GATE.ordinal..StarGlaze.SOVEREIGN.ordinal -> {
                    val c=SkyCity.entries[chosen-StarGlaze.GATE.ordinal]
                    "星渊百层 · 通过${c.title}第十层"
                }
                chosen in StarGlaze.GEODE.ordinal..StarGlaze.TOURMALINE.ordinal -> {
                    val t=(chosen-StarGlaze.GEODE.ordinal)*2
                    "十二奇矿 · 完成第 ${t+1}、${t+2} 条勘矿路线"
                }
                chosen==StarGlaze.GALAXY.ordinal -> "收齐天穹卷解锁"
                chosen in StarGlaze.INKSTONE.ordinal..StarGlaze.MILKYWAY.ordinal ->{
                    val c=chosen-StarGlaze.INKSTONE.ordinal
                    "天穹藏阁 · ${Cabinet.entries[c].title}  ${atlas.cases.records[c]}/3 星"
                }
                chosen in StarGlaze.FIRSTLIGHT.ordinal..StarGlaze.COSMOS.ordinal ->{
                    val c=chosen-StarGlaze.FIRSTLIGHT.ordinal
                    "星灯织阵 · ${StarCircuit.chapters[c]}  ${atlas.circuit.chapter(c)}/12 星"
                }
                chosen==StarGlaze.EVERDAWN.ordinal -> "时轮长旅 · 两条路线集齐 72 星"
                chosen in StarGlaze.COPPERBELL.ordinal..StarGlaze.NIGHTTRAIN.ordinal ->
                    "时轮长旅 · 通过第 ${4*(chosen-StarGlaze.COPPERBELL.ordinal+1)} 站"
                chosen==StarGlaze.YEAR.ordinal -> "收齐四时卷的 16 种组合解锁"
                chosen in StarGlaze.PETALS.ordinal..StarGlaze.FROST_WHEEL.ordinal ->
                    "四时宝鉴 · 完成「${Almanac.entries[chosen-StarGlaze.PETALS.ordinal].title}」终幕"
                chosen in StarGlaze.DEWDROP.ordinal..StarGlaze.PEONY.ordinal -> {
                    val hall=chosen-StarGlaze.DEWDROP.ordinal
                    "五彩镶嵌 · ${JewelMap.halls[hall]}图谱  ${atlas.jewels.hall(hall)}/12 星"
                }
                chosen in StarGlaze.COPPER_CLOUD.ordinal..StarGlaze.PHOENIX.ordinal -> {
                    val jury=Judge.entries[chosen-StarGlaze.COPPER_CLOUD.ordinal]
                    "百工擂台 · ${jury.title}同一擂累计 ${atlas.gala.badge(jury)}/7 星"
                }
                chosen>=StarGlaze.COMET.ordinal -> LetterShelf.unlocks(chosen)?.let{"旅人来信 · ${it.traveler.title}「${it.title}」"}.orEmpty()
                else -> "收齐名剑卷与异宝卷解锁"
            }
            StarText(note,16,chartIce)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Key("换器型") { shape=(shape+1)%BladeLook.FORM_COUNT }
                Key(if(equipped)"使用中" else if(unlocked)"使用此釉" else "尚未解锁",
                    current=unlocked&&!equipped,enabled=unlocked&&!equipped) { s.wearGlaze(chosen) }
            }
        }
    }
}
