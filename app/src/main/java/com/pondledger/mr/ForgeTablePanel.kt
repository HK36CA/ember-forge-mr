package com.pondledger.mr

import com.pondledger.mr.theme.ForgeSwatch
import com.pondledger.mr.content.BladePreview
import com.pondledger.mr.content.KilnLink
import com.pondledger.mr.content.KilnArt
import com.pondledger.mr.content.SparkMark
import com.pondledger.mr.content.DoorGrid
import com.pondledger.mr.content.Key
import com.pondledger.mr.content.HelpButton
import com.pondledger.mr.content.GuideFocus
import com.pondledger.mr.content.tableArticle
import com.pondledger.mr.content.GuideSeal
import com.pondledger.mr.content.StarText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay

private val workNames = listOf("铁砧", "贡台", "遗物炉")

@Composable
private fun TableText(copy: String, size: Int = 18, color: Color = ForgeSwatch.LedgerParchment.color, bold: Boolean = false) {
    Text(
        text = copy,
        color = color,
        style = PicoTheme.typography.bodyLarge.copy(
            fontSize = size.sp, lineHeight = (size + 5).sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    )
}

@Composable
private fun TableKey(label: String, accent: Boolean = false, modifier: Modifier = Modifier, click: () -> Unit) {
    Key(label,modifier,current=accent,click=click)
}

@Composable
private fun TableRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun WishHint(s:ForgeSession,g:ForgeGame){
    val w=g.wish
    TableRow {
        TableKey(if(w.active)"${w.route?.title}  ${w.light}/5" else "接灯愿",accent=!w.active || w.light==5){
            s.details(Page.WISHES)
        }
        val line=when {
            !w.active->"可选 · 顺序点亮五灯，赚灯花学习灯艺"
            w.settled->(if(w.light==5)"五灯齐明" else "已收灯")+" · ${w.prize} 灯花已入账"
            g.phase==Phase.DUSK->"敲钟后未收的灯花会消散"
            else->"下一灯 · ${if(g.tournament && w.next==LampStep.TRIBUTE)"送评" else if(g.airborne && w.next==LampStep.TRIBUTE)"装船" else w.next?.title}    满灯 +${4*w.multiplier} 灯花"
        }
        Box(Modifier.weight(1f)){
            TableText(line,16,if(w.active)ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color)
        }
        if(w.canBank)TableKey("收灯 +${w.prize}",g.phase==Phase.DUSK,click=s::collectWish)
        if(g.phase==Phase.MATERIAL && g.held<0)TableKey("锤谱"){s.details(Page.ARTS)}
    }
}

@Composable
fun ForgeTablePanel(s: ForgeSession, g: ForgeGame) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TableRow {
            GuideSeal(when(g.phase){
                Phase.GIFT,Phase.RELICS->3
                Phase.MATERIAL,Phase.FORGE->1
                Phase.DRAGON->2
                else->0
            },Modifier.size(41.dp))
            val date = if(g.tournament)"${g.gala.division.title} ${g.day}/18 · ${g.brief.judge.title}" else if(g.airborne)"第 ${g.day}/9 港 · ${g.air.stop?.name ?: g.air.vessel.title}" else if(g.voyage) "${districts[g.district]}  ${g.day}/12 日 · ${g.sealCount} 印" else if (g.endless) "无尽 · 第 ${g.day} 日" else "第 ${g.day} / ${g.days} 日"
            val badge = s.achievementNotices.firstOrNull()
            LaunchedEffect(badge,s.academy.open) {
                if (badge != null && !s.academy.open) {
                    delay(2600)
                    s.acknowledgeAchievement(badge)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                StarText(badge?.let { "成就点亮 · ${it.title}" } ?: "$date    ·    ${g.tide.title}", 20, ForgeSwatch.LedgerHotBrass.color, true)
                if(g.tournament)TableText("评分 ${g.tribute}/${g.quota}   余胚 ${g.blanks}   失利 ${g.anger}/3",16,ForgeSwatch.LedgerCoolAsh.color)
                else if(g.airborne)TableText("船体 ${g.air.hull}/${g.air.capacity}   铆钉 ${g.air.bolts}   余胚 ${g.blanks}",16,ForgeSwatch.LedgerCoolAsh.color)
                else StarText("贡盘 ${compactPoints(g.tribute)} / ${compactPoints(g.quota)}    余胚 ${g.blanks}    龙怒 ${g.anger}/3",
                    16,if(g.tribute>=g.quota)ForgeSwatch.FrenzyIce.color else ForgeSwatch.LedgerCoolAsh.color)
            }
            if (g.phase == Phase.FORGE && s.assistedSwing && !g.outOfHits) {
                TableKey("辅助落锤", accent = s.spotLocked || s.selected == 0) { s.action(0) }
            }
            if(g.airborne && g.air.full && g.phase==Phase.MATERIAL && g.held<0)TableKey("提前离港",true,click=s::prepareBell)
            if(g.tournament && g.qualified && g.phase==Phase.MATERIAL && g.held<0)TableKey("提前结算",true,click=s::prepareBell)
            if (!g.tournament && !g.airborne && g.phase == Phase.FORGE && g.tribute >= g.quota) TableKey("提前敲钟", click = s::prepareBell)
            val tune=g.needsChoice
            val buy=g.loomReady && g.loom.sand>=RelicLoom.PRICE
            if(tune || buy)TableKey(if(tune)"选分支" else "熔炼 · ${g.loom.sand}",true){s.details(Page.BOOK)}
            HelpButton(s)
            TableKey("暂停", click = s::pause)
        }
        if (g.phase == Phase.FORGE) ForgeHeat(s,g,s.reducedEffects)
        if(g.phase==Phase.FORGE || g.phase==Phase.MATERIAL){
            Box(Modifier.fillMaxWidth().weight(1f)){LedgerWork(s,g)}
        }else key(g.phase) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if(g.phase==Phase.DUSK){
                    val r=g.relay
                    if(r.target>=0 && g.blanks>0)TableText("仍有接力题 · 现在敲钟将中止，保留 ${r.retained(s.account.archive.relay)}/${r.pending} 余火。",17,ForgeSwatch.LedgerHotBrass.color,true)
                    else if(r.pending>0 || r.report.isNotEmpty())TableText(r.report,16,ForgeSwatch.FrenzyIce.color,true)
                }
                if(g.phase!=Phase.GIFT && g.phase!=Phase.RELICS)LedgerContext(s,g)
                when (g.phase) {
                    Phase.GIFT, Phase.RELICS -> RelicChoices(s, g)
                    Phase.MATERIAL -> MaterialChoice(s, g)
                    Phase.FORGE -> ForgeReadings(s, g)
                    Phase.DUSK -> if(g.tournament)GalaBill(s,g) else if(g.airborne)CargoBill(s,g) else DayBell(s,g)
                    Phase.WON, Phase.LOST, Phase.FREED -> ContractEnd(s, g)
                    Phase.DRAGON -> DragonSeal(s, g)
                }
                if(g.phase==Phase.GIFT || g.phase==Phase.RELICS)LedgerContext(s,g)
            }
        }
        // Keep transaction actions reachable even with a long commission, a large number or enlarged text.
        if (g.phase == Phase.FORGE) ForgeActions(s, g)
    }
}

@Composable
private fun TableExtras(s:ForgeSession,g:ForgeGame){
    val forging=g.phase==Phase.FORGE
    val archive=s.account.archive
    val actions=buildList {
        if(!g.airborne && !g.tournament){
            val r=archive.spire.run
            add(KilnLink(when{
                r==null->"星渊百层"
                r.paused->"星渊 · 暂停"
                r.choose->"星渊 · 选牌"
                else->"星渊 ${r.floor+1} 层"
            }){s.details(Page.SPIRE)})
        }
        if(!forging || g.sample.type!=null)add(KilnLink(if(forging)"${g.sample.type?.title} · ${g.sample.level}阶" else
            "配矿 · ${archive.mine.sand} 晶砂"){s.details(Page.MINE)})
        val n=archive.market.night
        add(KilnLink(when{
            n?.lot!=null->"夜市 · 议价"
            n?.choose==true->"夜市 · 选牌"
            forging && g.strikes>=3->"夜市寄售"
            n!=null->"夜市 · ${n.item}/3"
            else->"百面夜市"
        }){s.details(Page.MARKET)})
        if(!g.airborne && !g.tournament && (!forging || g.lantern.id>=0)){
            val id=if(forging)g.lantern.id else archive.tales.active
            add(KilnLink(if(id<0)"万灯归途" else "归途 · ${id/6+1} 章"){s.details(Page.TALES)})
        }
        if(!forging || g.relay.target>=0){
            val r=g.relay
            add(KilnLink(when{
                r.trial!=null->"接力 · ${r.trial?.title}"
                r.waiting?.let{archive.relay.affinity(it)>=2}==true->"接力 / 化形"
                r.pending>0->"收火 / 续接"
                else->"薪火接力"
            }){s.details(Page.RELAY)})
        }
        if(!forging || g.orderSlip!=null)add(KilnLink(when{
            !forging && g.orderSlip==null->"四时工单"
            !forging->"换单 · ${g.orderSlip?.seal?.side}"
            g.orderSlip?.missing(g)==null->"工单落款"
            else->"工单进度"
        },click=s::seasonPage))
        if(!forging){
            val st=g.stanza
            add(KilnLink(when{
                st==null->"三段炉诀"
                !st.enabled->"炉诀 · 关"
                st.credits>0->"选招 · ${st.credits}"
                else->"编排炉诀"
            }){s.details(Page.STANZA)})
            val grown=archive.garden.ripe
            add(KilnLink(if(grown==0)"琉光花圃" else "采花 · $grown"){s.details(Page.GARDEN)})
        }else if(g.canInlay)add(KilnLink(if(g.inlay==null)"五彩镶嵌" else "继续镶嵌",click=s::openJewels))
        add(KilnLink("随身匣"){s.kitPanel()})
        add(KilnLink("锤子商店",click=s::openHammerShop))
        add(KilnLink("遗物册"){s.details(Page.BOOK)})
    }
    val pages=actions.chunked(if(forging)4 else 6)
    var leaf by remember(pages.size){mutableStateOf(0)}
    if(pages.size>1)TableRow{
        TableText("选做玩法   ·   ${leaf+1} / ${pages.size}",18,ForgeSwatch.FrenzyIce.color,true)
        Spacer(Modifier.weight(1f))
        Key("上一页",enabled=leaf>0){leaf--}
        Key("下一页",enabled=leaf<pages.lastIndex){leaf++}
    }
    DoorGrid(pages[leaf])
}

@Composable
private fun LedgerWork(s:ForgeSession,g:ForgeGame){
    var page by remember(g.phase,g.day,g.blanks,g.held){mutableStateOf(0)}
    GuideFocus(when(page){
        1->"tools"
        2->if(g.tournament)"gala" else if(g.airborne)"cargo" else "orders"
        3->"extras"
        4->"method"
        else->when{
            s.twinHammers && s.lesson==null && g.phase==Phase.FORGE && g.strikes==0->"twin"
            g.kiteBlade && g.strikes>0->"wind"
            else->tableArticle(g)
        }
    })
    val forging=g.phase==Phase.FORGE
    val kit=s.account.kit
    val ready=g.canInvoke || g.wish.canBank || Trick.entries.any(g::ready) || Favor.entries.any(g::favorReady)
    Row(modifier=Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(13.dp)){
        Column(Modifier.width(154.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            val slot=Modifier.fillMaxWidth().height(if(forging)45.dp else 54.dp)
            TableKey(if(forging)"当前锻造" else if(g.held>=0)"放上铁砧" else "挑选矿石",page==0,slot){
                if(g.held>=0 && page==0)s.place() else page=0
            }
            if(g.held<0)TableKey(if(ready)"相助 · 可用" else "技艺与相助",page==1,slot){page=1}
            TableKey(if(g.tournament)"评分与详情" else if(g.airborne)"货单与详情" else "委托与详情",page==2,slot){page=2}
            if(g.held<0)TableKey("更多玩法",page==3,slot){page=3}
            else TableKey("放回料架",modifier=slot,click=s::drop)
            if(!forging && g.held<0)TableKey("火候与加急",page==4,slot){page=4}
        }
        key(page,g.phase,g.held,g.blanks){
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                when(page){
                    0->if(forging)AnvilFront(s,g) else MaterialFront(s,g)
                    4->FireControl(s,g)
                    3->TableExtras(s,g)
                    1->{
                        if(forging){
                            QuickTools(s,g,kit)
                            if(g.canInlay)TableKey(if(g.inlay==null)"五彩镶嵌" else "继续镶嵌",true,click=s::openJewels)
                            if(g.stanza!=null)TableKey("查看本件炉诀"){s.details(Page.STANZA)}
                            TableText(when{
                                g.look.inset!=0->"已封存 · "+JewelRun(0,g.look.inset).gems.joinToString("  "){it?.title.orEmpty()}
                                g.canInlay->"可选镶嵌 · 点上方按钮，在本件交付前用宝石解题或自选配色。"
                                else->"锻满六锤可镶嵌宝石，每件限一次。"
                            },16)
                            ActiveTricks(s,g)
                        }
                        if(g.shift.role!=null)TradeHint(s,g)
                        if(g.held<0)GuestHint(s,g)
                        if(g.canLight || g.wish.active)WishHint(s,g)
                        if(forging && g.canPlayTide && g.tune?.chosen!=true)TideHint(s,g)
                        if(g.held<0)TableRow{
                            TableKey("查看锤谱"){s.details(Page.ARTS)}
                            TableKey("来信委托"){s.letters()}
                            if(g.tournament)TableKey("擂台牌组"){s.details(Page.HAND)}
                        }else TableText("放上铁砧或放回料架后，可以切换锤技、查看来信。",16)
                    }
                    else->{
                        if(forging)ForgeTasks(s,g) else MaterialTasks(s,g)
                        LedgerContext(s,g)
                        if(forging)ForgeReadings(s,g) else MaterialChoice(s,g)
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialTasks(s:ForgeSession,g:ForgeGame){
    val mine=s.account.archive.mine
    if(!g.airborne && !g.tournament){
        com.pondledger.mr.content.ClimbStatus(s.account.archive.spire,g)
        val b=s.account.archive.tales
        b.quest?.let{task->
            val more=if(b.cleared(b.active))" · 补星需精准 ${task.starGoal}" else ""
            TableText("归途 · ${task.name}   ${task.request}$more",16,ForgeSwatch.FrenzyIce.color,true)
        }
    }
    val r=g.relay
    val task=r.trial
    val buff=r.waiting
    if(task!=null)TableText("第${r.step}棒 · ${task.beast.title}   ${task.need}",16,ForgeSwatch.FrenzyIce.color,true)
    else if(r.pending>0)TableText("待收 ${r.pending} 余火 · 继续接题或上砧自动收火",16,ForgeSwatch.LedgerHotBrass.color,true)
    if(buff!=null)TableText("${buff.title}祝福 · ${buff.gift(s.account.archive.relay.buff(buff))}",16,ForgeSwatch.LedgerHotBrass.color)
    s.account.archive.garden.fragrance?.let{f->
        TableText("待用 · ${f.title}花香    ${f.detail}",16,ForgeSwatch.FrenzyIce.color,true)
    }
    g.stanza?.takeIf{it.enabled}?.let{v->
        val q=if(v.passed==g.day)"题签已达成" else "六锤题签 · ${v.task(g.day).rule}"
        TableText("${v.ending.title}    $q    "+if(v.strict)"全精准" else "自由",16,ForgeSwatch.LedgerHotBrass.color,true)
    }
    mine.request?.takeIf{mine.sample(it.family).type==it}?.let{
        TableText("勘矿 · ${it.title}   "+if(mine.trail.target==1)"精饰一件" else
            "${it.challenge}  ${mine.trail.target}星",15,ForgeSwatch.FrenzyIce.color,true)
    }
}

@Composable
private fun MaterialFront(s:ForgeSession,g:ForgeGame){
    val mine=s.account.archive.mine
    val held=Ore.entries.getOrNull(g.held)
    g.orderSlip?.let{q->
        val ready=g.method==q.method && (held==null || held==q.ore)
        TableText("${q.title} · ${q.ore.title} · ${q.method.title}   "+if(ready)"上砧定形" else "用料或火候不同，本件将跳过工单",16,
            if(ready)ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerParchment.color)
    }
    if(held!=null){
        val taken=mine.sample(held.ordinal)
        TableRow{
            KilnArt(2,Modifier.size(93.dp),lesson=true)
            Column(Modifier.weight(1f)){
                TableText("已取${taken.type?.title ?: held.title} · ${g.method.title}",23,ForgeSwatch.LedgerHotBrass.color,true)
                TableText("移到砧面上方，再松开手。",18,ForgeSwatch.FrenzyIce.color)
            }
        }
        TableText(taken.type?.let{"${held.title}系  ·  ${it.benefit(taken.level)}"} ?: held.detail,17)
        TableText("看到红色剑胚就放好了。也可以直接按左栏「放上铁砧」。",17)
        TableKey("查看上砧步骤"){s.academy.openAt("place")}
        WorkGoal(g)
        return
    }
    TableRow{
        KilnArt(1,Modifier.size(96.dp),lesson=true)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
            TableText("选一块矿石   ·   ${g.method.title}",24,ForgeSwatch.LedgerParchment.color,true)
            TableText("指向矿石按住握键或捏合，也可以点下方选料。",16,ForgeSwatch.LedgerCoolAsh.color)
        }
    }
    TableRow{
        for(ore in Ore.entries){
            val i=ore.ordinal
            val repeated=g.oath.has(OathRule.DIVERSITY) && g.oath.ores and (1 shl i)!=0
            val perk=when(ore){Ore.IRON->"稳";Ore.SILVER->"值";Ore.CRYSTAL->"险"}
            val label=mine.sample(i).type?.title ?: ore.title
            TableKey("$label · ${if(g.orderSlip?.ore==ore)"工单" else if(repeated)"已交" else perk}",
                if(s.selected in 0..2)s.selected==i else (g.orderSlip?.ore ?: Ore.IRON)==ore,
                Modifier.weight(1f).height(57.dp)){s.grab(i)}
        }
    }
    val focus=Ore.entries.getOrNull(s.selected)
    val viewing=mine.sample(s.selected)
    TableText(viewing.type?.let{"${it.base.title}系 · ${it.benefit(viewing.level)}"} ?: focus?.let{"${it.title} · ${it.detail}"}
        ?: "磁铁矿更稳，星银起价高，龙晶大成功和损毁的机会都高。",16)
    WorkGoal(g)
    if(g.path.credits>0)TableKey("待选改造 · ${g.path.credits}",true){s.defer(false)}
    if(!g.tournament && !g.airborne && !g.commissionPaid && g.blanks==g.startingBlanks)
        TableText(if(g.express)"加急单已接。取矿前可改回普通。" else "首件上砧前，可在「火候与加急」选择加急单。",16,ForgeSwatch.FrenzyIce.color)
    if(g.held<0 && (g.relay.pending>0 || g.relay.trial!=null || g.stanza?.enabled==true ||
        s.account.archive.tales.quest!=null || s.account.archive.spire.run!=null))
        TableText("有进行中的目标，可在「委托与详情」查看。",15,ForgeSwatch.FrenzyIce.color)
}

@Composable
private fun FireControl(s:ForgeSession,g:ForgeGame){
    TableText("本件火候   ·   ${g.method.title}",24,ForgeSwatch.LedgerHotBrass.color,true)
    TableRow{
        for(m in ForgeMethod.entries)TableKey(m.title,m==g.method,Modifier.weight(1f)){s.method(m)}
    }
    TableText(g.method.detail,18)
    TableText("${g.tide.title}   ·   ${g.tide.effect}",17,ForgeSwatch.LedgerCoolAsh.color)
    WorkGoal(g)
    if(!g.tournament && !g.airborne && !g.commissionPaid && g.blanks==g.startingBlanks)TableRow{
        TableKey(if(g.express)"改回普通" else "接加急单",g.express){s.toggleRush()}
        TableKey("怎么交单"){s.academy.openAt("orders")}
    }
    TableText("更改立即生效。选好后点左栏「挑选矿石」。",16,ForgeSwatch.FrenzyIce.color)
}

@Composable
private fun WorkGoal(g:ForgeGame){
    val msg=when{
        g.tournament->{
            val tag=when{
                g.gala.fulfilled->"已应题"
                g.phase==Phase.FORGE && g.brief.accepts(g)->"本件应题"
                g.brief.decisive->"必做"
                else->"加分"
            }
            "$tag · ${g.brief.requirement}"
        }
        g.airborne->if(g.air.full)"已满载，可提前离港" else "缺 ${g.air.missing.cargoText()} · ${g.air.stop?.law?.tip.orEmpty()}"
        g.gate && !g.gatePassed->if(g.qualifies())"达成关印要求 · 交付时盖印" else "关印 · ${gateTasks[g.district]}"
        g.orderClosed->"今日委托已交付 · "+if(g.paid)"已完贡" else "还差 ${compactPoints(g.quota-g.tribute)} 贡值"
        g.commissionReady->"委托达标 · 交单多得 ${compactPoints(g.commissionBonusNow)} 贡值"
        else->"${g.commission.title} · ${g.commission.requirement}"
    }
    TableText(msg,16,ForgeSwatch.LedgerHotBrass.color,true)
}

@Composable
private fun ForgeTasks(s:ForgeSession,g:ForgeGame){
    val gold=ForgeSwatch.LedgerHotBrass.color
    com.pondledger.mr.content.ClimbStatus(s.account.archive.spire,g)
    if(g.strikes<6)g.sample.type?.let{
        TableText("${it.title}   两星 · ${it.challenge}    三星再需共 4 次精准",15,ForgeSwatch.FrenzyIce.color)
    }
    val tale=s.account.archive.tales
    if(tale.available(g.lantern.id))LanternFront(s,g,tale)
    g.relay.trial?.let{t->
        val ready=t.passes(g)
        TableText("${t.beast.title} · ${t.need}    "+if(ready)"现在交付可应约" else "尚未达成",16,if(ready)gold else ForgeSwatch.FrenzyIce.color,true)
    }
    g.stanza?.takeIf{it.enabled}?.let{v->
        val step=v.next
        val line=when{
            step==null->"已收尾 · ${v.ending.title}   ${v.ending.benefit}"
            else->"${v.beat+1}/3  ${step.title} · "+(if(v.strict)"全精准 · " else "")+step.need+"  →  "+step.effect(v.rank(step))
        }
        TableText(line,16,if(step==null)gold else ForgeSwatch.FrenzyIce.color,true)
    }
}

@Composable
private fun QuickTools(s:ForgeSession,g:ForgeGame,kit:TravelKit){
    TableRow{
        if(g.kitSpent)TableText("${g.kitCycle}已用 · ${g.supply.item?.title.orEmpty()}",16,ForgeSwatch.LedgerCoolAsh.color)
        else for(id in kit.quick){
            val item=Supply.entries.getOrNull(id) ?:continue
            val reason=g.supplyReason(item)
            TableKey(item.title+(if(reason==null)" ✓" else ""),reason==null){
                if(reason==null)s.consume(item) else s.kitPanel(item)
            }
        }
        if(g.canPlayTide && g.tune?.chosen!=true)TableKey(if(g.tune?.complete==true)"点化" else "回响",true,click=s::concert)
        if(g.canInvoke)TableKey(g.shift.role?.art ?: "相助",true,click=s::invokeTrade)
    }
}

@Composable
private fun AnvilFront(s:ForgeSession,g:ForgeGame){
    val gold=ForgeSwatch.LedgerHotBrass.color
    val status=when{
        g.outOfHits->"锤数用尽"
        g.ward->"护印生效"
        g.noLoss->"无损"
        g.strikes==0->"首锤安全"
        else->"损毁 ${g.strikeLot(s.spotLocked,s.spotLocked && !s.assistedSwing).percent(Mark.BREAK)}%"
    }
    val name=if(g.strikes==0)"火红剑胚" else "${g.look.formName} +${g.grade}"
    TableRow{
        BladePreview(if(g.strikes==0)null else g.look,Modifier.size(144.dp,54.dp),g.bladeStage)
        Column(Modifier.weight(1f)){
            TableText("$name   ·   剑值 ${compactPoints(g.value)}",21,gold,true)
            val progress=if(g.kiteBlade && g.strikes>0)g.wingHint else "精准 ${g.bladePrecisionHits}"
            TableText("${g.strikes} 锤   ·   $progress   ·   ${g.chain} 连   ·   $status",16,ForgeSwatch.LedgerCoolAsh.color)
        }
        if(g.canInlay)TableKey("镶嵌",click=s::openJewels)
    }
    WorkGoal(g)
    g.orderSlip?.let{q->
        TableKey("${q.title}   ·   ${q.missing(g) ?: "已达成，点此落款"}",q.missing(g)==null,Modifier.fillMaxWidth(),s::seasonPage)
    }
    if(g.lantern.id>=0 || g.relay.trial!=null || g.stanza?.enabled==true || s.account.archive.spire.run!=null)
        TableText("特别目标与进度   ·   查看「委托与详情」",15,ForgeSwatch.FrenzyIce.color)
    TableRow{
        if(g.canQuench){
            TableText("淬印 −${g.quenchCost}",15,gold,true)
            if(!g.ward || g.tournament)TableKey("潮汐"){s.quench(Temper.TIDE)}
            TableKey("赤日"){s.quench(Temper.SUN)}
            if(g.moonKnown)TableKey("月虹"){s.quench(Temper.MOON)}
            if(g.path.has(ForgePlan.AMBER))TableKey("鎏金"){s.quench(Temper.AMBER)}
        }else{
            val guide=when{
                g.outOfHits->"锤数已满，选择下方去向"
                g.strikes==0->"抬起短锤，用锤面敲中胚子定形"
                g.fragrantCenter->"${Perfume.entries[g.perfume].title}花香 · 居中余 ${3-g.strikes} 锤"
                g.supply.centered>0->"定星仪 · 居中余 ${g.supply.centered} 锤"
                g.temper!=Temper.NONE->g.temper.label
                g.charge>=10->"下一锤开启入神"
                g.isFrenzy->"入神中 · 可放心落锤"
                else->"蓄能到 ${g.quenchCost} 格可淬印"
            }
            Box(Modifier.weight(1f)){TableText(guide,16)}
            if(g.tournament)TableKey("牌组"){s.details(Page.HAND)}
            if(g.wish.canBank)TableKey("收灯",true,click=s::collectWish)
        }
    }
    val hint=when{
        g.strikes==6 && "晶砂" in g.last->g.last
        g.verse.art==HammerArt.WEAVE && g.skillMeter>=4 && !g.outOfHits->"织梦 · 普通 ${g.forecast(false).title}   精准 ${g.forecast(true).title}   眼动精准 ${g.forecast(true,true).title}"
        s.spotLocked && !g.outOfHits->"精准点已锁定 · 落锤确认"
        else->g.last
    }
    TableText(hint,16,if(s.spotLocked)gold else ForgeSwatch.LedgerParchment.color)
}

@Composable
private fun ActiveTricks(s:ForgeSession,g:ForgeGame){
    val tricks=Trick.entries.filter(g::ready)
    if(tricks.isNotEmpty()) TableRow {
        tricks.forEach { move ->
            val name=when(move) {
                Trick.BELLOWS -> "鼓风 +${g.studyLevel(CraftStudy.BELLOWS)} 格"
                Trick.REPAIR -> "回炉修整"
                Trick.VALVE -> "点火蓄满"
                Trick.FORK -> "分流 · 换火种"
            }
            TableKey(name) { s.skill(move) }
        }
    }
}

@Composable
private fun TideHint(s:ForgeSession,g:ForgeGame){
    if(g.canPlayTide && g.tune?.chosen!=true){
        val tune=g.tune
        TableRow {
            TableKey(when{
                tune==null->"鲛宫回响"
                tune.complete->"选择点化"
                else->"继续演奏"
            },true,click=s::concert)
            TableText(when{
                tune==null->"精饰完成 · 可敲回三段旋律，提升剑值，点化为潮生珍宝。"
                tune.complete->"《${tune.song.title}》${tune.rating} 星 · 可变为${tune.song.treasure}，交付前有效。"
                else->"《${tune.song.title}》第 ${tune.phrase+1} 段 · 交付后将结束演奏。"
            },16,ForgeSwatch.LedgerHotBrass.color)
        }
    }
}

@Composable
private fun LedgerContext(s:ForgeSession,g:ForgeGame){
    if(g.tournament && g.phase in listOf(Phase.MATERIAL,Phase.FORGE,Phase.RELICS)){
        val task=g.brief
        val met=g.gala.fulfilled
        val ready=g.phase==Phase.FORGE && task.accepts(g)
        TableRow {
            TableKey("牌组 · ${g.gala.deck.size}"){s.details(Page.HAND)}
            val label=when{
                met->"已应题"
                ready->"送评可应题"
                task.decisive->"决胜必做"
                else->"加分"
            }
            Box(Modifier.weight(1f)){
                TableText("$label · ${task.requirement}",17,ForgeSwatch.LedgerHotBrass.color,true)
            }
            if(g.phase==Phase.FORGE)TableText("精准 ${g.bladePrecisionHits}   连击 ${g.chain}",16)
        }
        if(g.phase==Phase.FORGE){
            val t=g.judgement
            TableText("工艺 ${t.craft}   应题 ${t.task}   手牌 ${t.cards}   精饰加成 ${t.extras}"+
                (if(t.limit<999)"   单件上限 ${t.limit}" else "")+
                (if(t.raw>t.limit)" · 已封顶" else ""),16,ForgeSwatch.LedgerCoolAsh.color)
        }else TableText(g.last,16,ForgeSwatch.LedgerCoolAsh.color)
    }
    TideHint(s,g)
    if(!g.outOfHits && g.phase==Phase.FORGE && g.verse.art==HammerArt.WEAVE && g.skillMeter>=4){
        TableText("织梦预报 · 普通 ${g.forecast(false).title}  精准 ${g.forecast(true).title}  眼动精准 ${g.forecast(true,true).title}     还可跳过 ${g.verse.limit-g.verse.uses} 次",16,ForgeSwatch.LedgerHotBrass.color,true)
    }
    if(g.airborne && g.phase in listOf(Phase.MATERIAL,Phase.FORGE,Phase.RELICS))CargoBar(g)
    if(g.canLight || g.wish.active && g.phase in listOf(Phase.MATERIAL,Phase.FORGE,Phase.RELICS,Phase.DUSK))
        WishHint(s,g)
    if(g.oath.active) OathHint(g)
    if(g.shift.role!=null && (g.phase==Phase.FORGE || (g.phase==Phase.MATERIAL && g.held<0))) TradeHint(s,g)
    if(g.phase==Phase.MATERIAL && g.held<0 || g.phase==Phase.FORGE || g.phase==Phase.RELICS) {
        GuestHint(s,g)
    }
    if (g.voyage && (g.phase==Phase.MATERIAL || g.phase==Phase.FORGE || g.phase==Phase.RELICS)) {
        if(g.hasLaw) {
            val limited=g.phase==Phase.FORGE && g.offerValue<g.unrestrictedOffer
            TableText((if(limited)"当前限贡 · " else "地区规则 · ")+districtLaw(g.district,g.path.level)+"，酬金另计",
                16,if(limited)ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color,limited)
        }
        if (g.gate) GateNote(g)
        else g.roadEffect?.let { TableText("今日 · ${it.label}    ${it.text}",16,ForgeSwatch.LedgerHotBrass.color) }
    }
}

@Composable
private fun TradeHint(s:ForgeSession,g:ForgeGame){
    val job=g.shift
    val role=job.role ?:return
    val active=job.used && job.left>0
    if(job.used && !active)return
    if(g.phase==Phase.MATERIAL && role!=CraftRole.BROKER)return
    val note=when(role){
        CraftRole.SMITH->if(active)"转焰 · 还剩 ${job.left} 锤保护" else "${job.max} 锤内损毁转维持，损伤转成功"
        CraftRole.SEER->if(active)"点星 · 还剩 ${job.left} 次精准" else "下 ${job.max} 次精准，维持和成功各升一档"
        CraftRole.BROKER->if(g.tournament)"送评后可领取 ${job.level} 份炉砂" else if(g.airborne)"装过货后可补给 ${job.level} 枚铆钉" else when{
            active->"续单 · ${g.commission.title}   ${g.commission.requirement}"
            g.commissionPaid->"可接第二单，酬金按 ${job.rate}% 结算"
            else->"完成委托后可续单一次"
        }
        CraftRole.CURATOR->if(g.canInvoke)"保存本件留影，原作继续锻造" else "还差 ${job.copyAt-g.strikes} 锤可以留影"
    }
    TableRow{
        if(g.canInvoke)TableKey("${role.art} · ${job.level} 阶",true,click=s::invokeTrade)
        Box(Modifier.weight(1f)){TableText("${role.title}  ·  $note",16,
            if(active)ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color,active)}
    }
}

@Composable
private fun OathHint(g:ForgeGame){
    val oath=g.oath
    val text=when(g.phase) {
        Phase.GIFT->oath.summary
        Phase.MATERIAL->{
            val used=Ore.entries.filter{oath.ores and (1 shl it.ordinal)!=0}.joinToString("、"){it.title}
            if(oath.has(OathRule.DIVERSITY) && used.isNotEmpty())"已交 $used，重复用矿最多抵 15%"
            else oath.summary
        }
        Phase.FORGE->{
            val missing=g.shortfall
            val cap=g.oathCap()
            val note=when {
                missing.isNotEmpty()->missing.joinToString("、")
                cap!=null->"双秤生效"
                else->"本件不限额"
            }
            note+if(cap!=null)" · 含酬金最多抵 ${compactPoints(cap)}" else ""
        }
        Phase.DUSK->if(g.day==g.days && !g.endless && g.anger+g.angerCost<3)
            "完成奖励  +${oath.premium(g.days)} 金币  +${oath.stamps(g.days)} 印章" else oath.summary
        Phase.WON->"已入账  +${oath.premium(g.days)} 金币  +${oath.stamps(g.days)} 印章"
        Phase.LOST->oath.summary
        else->return
    }
    TableText("誓约 ${oath.risk} 级 · $text",16,ForgeSwatch.LedgerHotBrass.color,true)
}

@Composable
private fun LanternFront(s:ForgeSession,g:ForgeGame,book:TaleBook){
    val run=g.lantern
    val task=run.task ?:return
    val ice=ForgeSwatch.FrenzyIce.color
    val gold=ForgeSwatch.LedgerHotBrass.color
    val star=g.bladePrecisionHits>=task.starGoal
    val stamp=if(star)"已达摘星" else if(book.cleared(run.id))"补星精准 ${task.starGoal}" else "摘星精准 ${task.starGoal}"
    TableText("归途 · ${task.progress(g)}    $stamp",16,if(star)gold else ice,true)
    if(run.next<0)return
    val wait=run.waitCount(g.strikes)
    val ready=run.canCatch(g.strikes)
    val color=StoryShelf.lights[run.next]
    val later=if(wait==1)"下一锤" else "再 $wait 锤"
    TableRow{
        val title=if(ready)"采「$color」" else "等「$color」"
        TableKey(title,ready){if(ready)s.takeLight()}
        Box(Modifier.weight(1f)){
            val status=if(ready)"现在可采 · 错过再等 3 锤" else "$later · 精准自动采"
            TableText("${StoryShelf.score(run.tune)}    ${run.lit}/${run.tune.length}    $status",16,if(ready)gold else ice,true)
        }
    }
}

@Composable
private fun GuestHint(s:ForgeSession,g:ForgeGame){
    val book=s.account.archive.letters
    val task=book.current
    val friend=g.seat.person
    val gold=ForgeSwatch.LedgerHotBrass.color
    val actionable=g.phase==Phase.FORGE && task!=null && task.pending(g).isEmpty()
    if(g.phase!=Phase.MATERIAL && task==null && friend==null && book.count==0)return
    TableRow {
        TableKey("来信",actionable){s.letters()}
        if(friend!=null && !g.seat.spent && g.phase==Phase.FORGE)
            TableKey("${friend.title}相助",Favor.entries.any(g::favorReady)){s.letters(true)}
        else if(g.canWelcome && book.count>0)
            TableKey(friend?.title ?: "请人同行"){s.letters(true)}
        val label=when {
            task!=null->task.progress(g)
            book.count==0->"旅人有信送到。可先追踪一封，随契约完成。"
            book.count==32->"来信已集齐 · 8 款回礼星釉"
            else->"已回信 ${book.count} / 32  ·  点来信选择下一封"
        }
        Box(Modifier.weight(1f)){TableText(label,16,if(actionable)gold else ForgeSwatch.LedgerCoolAsh.color,actionable)}
    }
    if(g.phase==Phase.FORGE) {
        val seat=g.seat
        val effect=when{
            seat.sight>0 -> "观星 · 余 ${seat.sight} 锤     普通 ${g.forecast(false).title}     精准 ${g.forecast(true).title}     眼动精准 ${g.forecast(true,true).title}"
            seat.premium -> "抬价 · 本件卖出加价 35%"
            seat.sparks>0 -> "群星 · 精准奖励 12 张大成功签，余 ${seat.sparks} 锤"
            seat.steady>0 -> "定星 · 锁定中央，余 ${seat.steady} 锤"
            seat.echo -> "续拍 · 下一次失准保留连击"
            seat.extended>g.frenzyCount -> "慢钟 · 下轮入神多 1.2 秒"
            else -> null
        }
        if(effect!=null)TableText(effect,16,gold,true)
    }
}

@Composable
private fun RelicChoices(s: ForgeSession, g: ForgeGame) {
    val gift = g.phase == Phase.GIFT
    val suggestion=if(gift)g.shelf.indices.filter{!Relic.entries[g.shelf[it]].needsEyes}.minByOrNull{
        when(Relic.entries[g.shelf[it]]){
            Relic.TOLL,Relic.SCALE,Relic.RING,Relic.COAL->0
            else->1
        }
    } else null
    TableRow {
        SparkMark()
        TableText(if (gift) "选一件开炉赠礼" else "用${g.swordName}换一件遗物", 25, bold = true)
        Spacer(Modifier.weight(1f))
        if (g.lastRefreshDay != g.day){
            TableKey("定向重选"){s.details(Page.BOOK)}
            TableKey("随机重选", click = s::refreshShelf)
        }
        else TableText("今日已换过", 16, ForgeSwatch.LedgerCoolAsh.color)
    }
    TableText(when {
        gift -> "选一件后就去拿矿石。效果持续整份契约，两种重选每天共用一次。"
        g.bladeStage == BladeStage.BLANK -> "选定后交出这枚未锻的剑胚，贡盘不会增加。"
        else -> "选定后交出当前剑，贡盘不会增加。"
    }, 17, ForgeSwatch.LedgerCoolAsh.color)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        g.shelf.forEachIndexed { slot, relicIndex ->
            val relic = Relic.entries[relicIndex]
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                TableKey((if(slot==suggestion)"推荐 · " else "")+relic.title,
                    accent=if(s.selected in g.shelf.indices)s.selected==slot else slot==suggestion,
                    modifier=Modifier.fillMaxWidth().height(56.dp)){s.relic(slot)}
                val house=relic.house
                val depth=house.layers(g)
                val reward=if(gift && s.account.album.complete(house) || !gift)"  炉砂 +1" else ""
                TableText("${house.title}  $depth → ${depth+1} 层"+reward,15,ForgeSwatch.LedgerHotBrass.color)
                RelicBond.entries.firstOrNull { it.completes(g, relic) }?.let {
                    TableText("可激活 · ${it.title}", 16, ForgeSwatch.LedgerHotBrass.color, true)
                }
                TableText(relic.text, 16, ForgeSwatch.LedgerCoolAsh.color)
            }
        }
    }
    if (!gift) TableRow {
        TableKey("保留这把剑", click = s::cancelRelic)
        if (g.merchantHere && g.grade >= 3) {
            TableText("幽商收剑", 16, ForgeSwatch.LedgerHotBrass.color)
            listOf(Mark.HOLD, Mark.RISE, Mark.BLOOM).forEachIndexed { slot, mark ->
                val special = slot == g.merchantSlot
                TableKey("${mark.title}签 +${if (special) 5 else 3}", special) { s.visitMerchant(slot) }
            }
        } else if (g.merchantHere) TableText("幽商收 +3 以上的剑，可换本局永久签。", 16, ForgeSwatch.LedgerHotBrass.color)
    }
}

@Composable
private fun CommissionHint(g: ForgeGame, onAnvil: Boolean) {
    if(g.airborne || g.tournament)return
    val order = g.commission
    val message = when {
        g.orderClosed -> (if(g.shift.secondOrder)"第二单" else "今日委托")+" · ${order.title}已交付"
        g.commissionReady && g.commissionBonusNow.signum()==0 -> "${order.title}已达标 · 本件抵贡已到上限，交单不再加贡值"
        g.commissionReady -> "${order.title}已达标 · 现在进贡可得酬金 +${compactPoints(g.commissionBonusNow)}"
        onAnvil && g.ore == order.ore.ordinal -> {
            val progress = listOfNotNull(
                if (order.minGrade > 0) "品级 ${g.grade}/${order.minGrade}" else null,
                if (order.minPrecision > 0) "本剑精准 ${g.bladePrecisionHits}/${order.minPrecision}" else null
            ).joinToString("   ")
            "${order.title} · $progress    酬金 +${compactPoints(order.reward)}"
        }
        onAnvil -> "普通贡剑 · 今日「${order.title}」收${order.ore.title}，酬金 +${compactPoints(order.reward)}"
        else -> "可选委托「${order.title}」   ${order.requirement}    进贡加 ${compactPoints(order.reward)}"
    }
    TableText(message, 16, if (g.commissionReady || !onAnvil) ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun MaterialChoice(s: ForgeSession, g: ForgeGame) {
    val held = Ore.entries.getOrNull(g.held)
    val atlas=s.account.archive
    val regalia=g.regalia(atlas)
    if(regalia!=null)TableText("本件化形 · ${regalia.formName}   "+if(regalia.print<0)"随机纹样" else regalia.styleName,16,ForgeSwatch.LedgerHotBrass.color)
    else if(atlas.cases.draft>=0)TableText("藏阁预约 · ${BladeLook.names[atlas.cases.draft]}"+(if(g.orderSlip!=null)" · 工单后生效" else " · 本件纹样随机"),16,ForgeSwatch.LedgerHotBrass.color)
    else if(atlas.focus>=0)TableText("已定形 · ${BladeLook.names[atlas.focus]}"+(if(atlas.print>=0)" · ${listOf("流线","星刻","鳞纹","羽纹")[atlas.print]}" else " · 纹样随机"),16,ForgeSwatch.LedgerCoolAsh.color)
    if(g.rescue>0)TableText("补胚 · 本契约还可补 ${g.rescue} 次",16,ForgeSwatch.LedgerCoolAsh.color)
    val glaze=StarGlaze.entries.getOrNull(regalia?.glaze ?: s.account.archive.glaze)
    if(glaze!=null) TableText("已选星釉 · ${glaze.title}    锻造时逐渐显色",16,ForgeSwatch.LedgerHotBrass.color)
    if (held != null) {
        val rock=atlas.mine.sample(held.ordinal)
        TableText("手中 · ${rock.type?.title ?: held.title}    /    ${g.method.title}", 27, ForgeSwatch.LedgerHotBrass.color, true)
        rock.type?.let{TableText("${held.title}系  ·  ${it.benefit(rock.level)}",16,ForgeSwatch.FrenzyIce.color)}
        TableText(held.detail, 19)
        CommissionHint(g, onAnvil = false)
        TableText("靠近铁砧再松开握键或张开手指；远处也可点「放上铁砧」。", 17, ForgeSwatch.LedgerCoolAsh.color)
        TableRow {
            TableKey("放上铁砧", true, click = s::place)
            TableKey("放回料架", click = s::drop)
        }
        return
    }
    val focus = Ore.entries.getOrNull(s.selected)
    TableRow {
        ForgeMethod.entries.forEach { method ->
            TableKey(method.title, method == g.method) { s.method(method) }
        }
        Spacer(Modifier.weight(1f))
        if(g.tournament)TableText("每件限 ${g.gala.strikeLimit} 锤",16,ForgeSwatch.LedgerHotBrass.color)
        else if(g.airborne)TableText("货单 · ${g.air.stop?.manifest}",16,ForgeSwatch.LedgerHotBrass.color)
        else if (g.blanks == g.startingBlanks && !g.commissionPaid) {
            TableKey(if (g.express) "已加急 · 改回普通" else "改接加急单", g.express, click = s::toggleRush)
        } else TableText(if (g.express) "今日加急单" else "今日普通单", 16, ForgeSwatch.LedgerCoolAsh.color)
    }
    if(!g.tournament && !g.airborne && (g.path.credits>0 || (g.redirects>0 && !g.commissionPaid))) TableRow {
        if(g.path.credits>0) TableKey("待选改造 · ${g.path.credits}",true){ s.defer(false) }
        if(g.redirects>0 && !g.commissionPaid) TableKey("改派委托 · 余 ${g.redirects} 次",click=s::redirect)
    }
    TableText("${g.method.detail}  ${g.tide.title} · ${g.tide.effect}", 16, ForgeSwatch.LedgerCoolAsh.color)
    CommissionHint(g, onAnvil = false)
    TableText(focus?.let { "选料 · ${it.title}    ${it.detail}" } ?: "看向或指向矿石，按住手柄握键或捏合取料。", 17, ForgeSwatch.LedgerParchment.color)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ore.entries.forEachIndexed { index, ore ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val repeat=g.oath.has(OathRule.DIVERSITY) && g.oath.ores and (1 shl index)!=0
                TableKey("取${atlas.mine.sample(index).type?.title ?: ore.title}"+(if(repeat)" · 已交" else ""), accent = s.selected == index) { s.grab(index) }
                TableText(ore.detail, 16, ForgeSwatch.LedgerCoolAsh.color)
            }
        }
    }
    if(!g.tournament)TableText(g.last, 15, ForgeSwatch.LedgerCoolAsh.color)
}

internal const val FRENZY_SIGN_WIDTH=420
internal const val FRENZY_SIGN_HEIGHT=96

@Composable
internal fun AnvilFrenzy(remainingMs: Int, durationMs: Int, reduced: Boolean = false) {
    FrenzySignal(remainingMs,durationMs,true,PicoTheme.typography.bodyLarge,
        Modifier.size(FRENZY_SIGN_WIDTH.dp,FRENZY_SIGN_HEIGHT.dp), reduced)
}

@Composable
private fun ArtControl(s:ForgeSession,g:ForgeGame){
    val v=g.verse
    val art=v.art ?:return
    val reason=g.verseBlock
    when{
        reason==null->TableKey(when(art){
            HammerArt.WEAVE->"跳过 ×${v.limit-v.uses}"
            HammerArt.PAINT->"描金 → "+com.pondledger.mr.content.motifNames[(g.look.appearance.motif+1)%4]+" ×${v.limit-v.uses}"
            else->"${art.title} · ${v.rank}阶"
        },true,click=s::castArt)
        v.left>0 && art==HammerArt.RETURNING->TableText(if(v.left%2!=0)"归雁 · 待回程" else "归雁 · 余 ${v.left/2} 趟",16,ForgeSwatch.LedgerHotBrass.color,true)
        v.left>0->TableText(if(v.time>0)"余音已延长" else "${art.title}余 ${v.left}",16,ForgeSwatch.LedgerHotBrass.color,true)
        !v.spent->TableText("${art.title} · $reason",15,ForgeSwatch.LedgerCoolAsh.color,true)
        else->TableText("${art.title}已用",15,ForgeSwatch.LedgerCoolAsh.color)
    }
}

@Composable
private fun ForgeHeat(s:ForgeSession,g: ForgeGame, reduced: Boolean) {
    var previouslyActive by remember { mutableStateOf(g.isFrenzy) }
    var showExpiry by remember { mutableStateOf(false) }
    LaunchedEffect(g.isFrenzy) {
        showExpiry = previouslyActive && !g.isFrenzy
        previouslyActive = g.isFrenzy
        if (showExpiry) {
            delay(1500)
            showExpiry = false
        }
    }
    if (g.isFrenzy) {
        TableRow {
            FrenzySignal(g.frenzyMs, g.frenzyDurationMs, false, PicoTheme.typography.bodyLarge,
                Modifier.weight(1f).height(56.dp), reduced)
            ArtControl(s,g)
            if(g.tournament)GalaHeat(g) else if(g.airborne)TableText("装船 ${g.air.total}/${g.air.stop?.volume}",16,ForgeSwatch.LedgerCoolAsh.color)
        }
        return
    }
    TableRow {
        val status = when {
            g.outOfHits -> "锤数用尽 · 请交件"
            g.charge >= 10 -> "入神就绪 · 下一锤开启保护"
            showExpiry -> "入神结束 · 已恢复普通锻打"
            else -> "入神蓄能  ${g.charge} / 10"
        }
        TableText(status, 18, if (g.charge >= 10 || showExpiry) ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color, true)
        val fraction = g.charge / 10f
        Canvas(Modifier.weight(1f).height(11.dp)) {
            val gap = minOf(5.dp.toPx(),size.width/20)
            val width = (size.width - 9 * gap) / 10f
            repeat(10) { index ->
                val start = Offset(index * (width + gap), 0f)
                drawRect(ForgeSwatch.LedgerColdIron.color, start, Size(width, size.height))
                val fill = (fraction * 10f - index).coerceIn(0f, 1f)
                if (fill > 0f) drawRect(if(fraction>=1f)ForgeSwatch.FrenzyIce.color else ForgeSwatch.LedgerHotBrass.color, start, Size(width * fill, size.height))
            }
        }
        ArtControl(s,g)
        if(g.tournament)GalaHeat(g) else if(g.airborne)TableText("装船 ${g.air.total}/${g.air.stop?.volume}",16,ForgeSwatch.LedgerCoolAsh.color)
        else if(g.tribute<g.quota)TableText("差 ${compactPoints(g.quota-g.tribute)} 贡值",16,ForgeSwatch.LedgerCoolAsh.color)
        else TableText("今日已达标",17,ForgeSwatch.FrenzyIce.color,true)
    }
}

@Composable
private fun ForgeReadings(s: ForgeSession, g: ForgeGame) {
    val stage = g.bladeStage
    val blank = stage == BladeStage.BLANK
    TableRow {
        BladePreview(if (blank) null else g.look, Modifier.size(145.dp, 43.dp), stage)
        Column(Modifier.weight(1f)) {
            TableText(if (blank) Ore.entries.getOrNull(g.ore)?.let { "${g.sample.type?.title ?: it.title} · 剑胚" } ?: "剑胚"
                else "${g.swordName}  +${g.grade}", 24, bold = true)
            TableText(if (stage >= BladeStage.PATTERNED) "${stage.title} · ${g.look.styleName}" else stage.title,
                15, ForgeSwatch.LedgerCoolAsh.color)
        }
        TableText("${g.method.title}  ·  ${g.chain} 连", 17, ForgeSwatch.LedgerCoolAsh.color)
        TableText("剑值 ${compactPoints(g.value)}", 22, ForgeSwatch.LedgerHotBrass.color, true)
    }
    if(g.cores.hammer>=0 && g.cores.choices.any{it>=0}){
        val set=if(g.cores.series>=0)" · ${HammerCore.FAMILIES[g.cores.series]}和鸣" else ""
        TableText("本件锤芯  ${g.cores.text}$set",16,ForgeSwatch.LedgerCoolAsh.color)
    }
    ActiveTricks(s,g)
    if(g.ward) TableText("护印有效 · 抵消下一次损伤或损毁",16,ForgeSwatch.LedgerHotBrass.color)
    if (g.canQuench) {
        TableRow {
            val refund=g.quenchRefund+if(g.tournament && g.gala.set(Judge.WAVE))3 else 0
            TableText("淬印 −${g.quenchCost} 格"+if(refund>0)" 返 $refund" else "", 16, ForgeSwatch.LedgerHotBrass.color, true)
            if(!g.ward || g.tournament) TableKey(if(g.hammerVariant==36)"潮汐 · 再返 2 格" else if(g.ward)"潮汐 · 仅刻印" else "潮汐 · 抵挡一次") { s.quench(Temper.TIDE) }
            TableKey("赤日 · +${g.sunBonus}%  损伤签 +3") { s.quench(Temper.SUN) }
        }
        if(g.moonKnown || g.path.has(ForgePlan.AMBER)) TableRow {
            if(g.moonKnown) TableKey("月虹 · 连准时维持转成功") { s.quench(Temper.MOON) }
            if(g.path.has(ForgePlan.AMBER)) TableKey("鎏金 · 售 +70% 贡 −20%") { s.quench(Temper.AMBER) }
        }
    } else if (g.temper != Temper.NONE && !(g.ward && g.temper==Temper.TIDE)) {
        TableText(when {
            g.temper == Temper.MOON -> "月虹印 · 从连续精准第二锤起，维持转为成功"
            g.temper == Temper.AMBER -> "鎏金印 · 售价加 70%，贡值少计 20%"
            g.temper == Temper.SUN -> "赤日金印 · 剑值已提升，损伤签 +3"
            else -> "潮汐护印 · 已替你挡过一次"
        }, 16, ForgeSwatch.LedgerHotBrass.color)
    }
    val guide = when {
        g.outOfHits -> "本件锤数已满。可以送评、出售、换遗物或收藏。"
        s.rig.enabled && s.rig.warning(s.twinHammers).isNotEmpty() -> s.rig.warning(s.twinHammers)+"。请检查定位或返回设备设置。"
        s.rig.enabled && s.rig.cards.any{it.connected && (it.battery ?: 1f)<=.1f} -> "追踪器电量不足 10%，请在收锤后充电。"
        blank && s.rig.enabled -> "首锤定形。抬起追踪锤，锤面朝下，在空中轻敲剑胚。"
        blank && s.twinHammers && s.lesson==null -> "首锤定形。双手分开，任一锤面朝下轻敲剑胚。"
        blank && s.assistedSwing -> "首锤定形。瞄准剑胚后点「辅助落锤」，也可直接挥锤。"
        blank -> "首锤定形。抬起短锤，用平锤面敲中砧上的剑胚。"
        s.assistedSwing && s.spotLocked -> "精准点已瞄准。点「辅助落锤」，锤头会落在光环上。"
        s.assistedSwing -> "瞄准剑身光环，点「辅助落锤」；锤头落到剑上时结算。"
        s.spotLocked -> "精准点已瞄准。抬起短锤，平锤面朝下敲到剑身。"
        s.twinHammers && s.lesson==null -> "左右手可以交替轻敲。锤面抬起再落下，光环内得精准奖励。"
        else -> "抬起跟手短锤，把平锤面朝下敲到剑身。击中光环可获精准奖励。"
    }
    TableText(guide, 17, if (s.spotLocked) ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerParchment.color)
    val rise = compactPoints(g.projectedValue(Mark.RISE, false))
    val aimedRise = compactPoints(g.projectedValue(Mark.RISE, true))
    val bloom = compactPoints(g.projectedValue(Mark.BLOOM, false))
    val aimedBloom = compactPoints(g.projectedValue(Mark.BLOOM, true))
    TableText("剑值［基础 → 精准］    成功 $rise → $aimedRise    大成功 $bloom → $aimedBloom", 16, ForgeSwatch.LedgerCoolAsh.color)
    val lot = g.strikeLot(s.spotLocked, eyeHammer = s.spotLocked && !s.assistedSwing)
    TableRow {
        Mark.entries.forEach { mark ->
            Column(Modifier.weight(1f)) {
                TableText(mark.title, 15, ForgeSwatch.LedgerCoolAsh.color)
                TableText("${lot.percent(mark)}%", 21, if (mark == Mark.BLOOM) ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerParchment.color, true)
            }
        }
    }
    TableText(g.last, 17, ForgeSwatch.LedgerParchment.color)
    CommissionHint(g, onAnvil = true)
    val study=s.account.archive.tour
    val share=if(g.strikes>=6)study.level(GalleryStudy.BOX)*8 else 0
    val gift=if(g.bladePrecisionHits>=3)study.level(GalleryStudy.FRUIT) else 0
    if(share>0 || gift>0)TableText("本件收藏奖励"+(if(share>0)"  +${compactPoints(g.value.percent(share))} 金币" else "")+
        (if(gift>0)"  +$gift 星果" else ""),16,ForgeSwatch.LedgerHotBrass.color)
    if (!blank && stage != BladeStage.FINISHED) TableText("继续锻打可逐步完成装饰，也可按当前剑值收藏。入架即以完整外观陈列。",
        15, ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun RowScope.DeliveryChoice(
    title:String,receipt:String,main:Boolean=false,enabled:Boolean=true,action:()->Unit
){
    val face=if(main)ForgeSwatch.MenuGold.color else ForgeSwatch.MenuButton.color
    val ink=if(main)ForgeSwatch.MenuDark.color else ForgeSwatch.MenuCream.color
    Button(onClick=action,enabled=enabled,modifier=Modifier.weight(if(main)1.13f else 1f).height(60.dp),
        colors=ButtonDefaults.buttonColors(containerColor=face,contentColor=ink)){
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
            StarText(title,17,if(enabled)ink else ForgeSwatch.MenuMuted.color,true)
            StarText(receipt,15,if(main)ink else if(enabled)ForgeSwatch.FrenzyIce.color else ForgeSwatch.MenuMuted.color)
        }
    }
}

@Composable
private fun ForgeActions(s: ForgeSession, g: ForgeGame) {
    val blank=g.bladeStage==BladeStage.BLANK
    TableRow {
        when{
            g.tournament->DeliveryChoice("送评",if(blank)"先落锤" else "+${g.judgement.score} 分",
                main=!blank,enabled=!blank){s.action(1)}
            g.airborne->{
                val count=g.planCargo().count
                DeliveryChoice("装船",when{
                    count>0->"装入 $count 件"
                    g.air.full->"已满载"
                    blank->"先落锤"
                    else->"缺货不符"
                },main=count>0,enabled=count>0){s.action(1)}
            }
            else->DeliveryChoice(when{
                g.qualifies() && !g.gatePassed->"提交关印剑"
                g.commissionReady->"进贡交单"
                else->"进贡"
            },"+${compactPoints(g.totalOfferValue)} 贡值",s.selected==1 || g.commissionReady ||
                    g.qualifies() || (!blank && g.tribute<g.quota && s.selected!=2)){s.action(1)}
        }
        DeliveryChoice(if(blank)"卖出剑胚" else "整剑卖出","+${compactPoints(g.sellValue)} 金币",action=s::sellBlade)
        DeliveryChoice(if(g.merchantHere)"遗物 / 幽商" else "换遗物","挑选后交剑",main=s.selected==2){s.action(2)}
        DeliveryChoice("永久收藏",if(blank)"首锤后可用" else "收入藏剑架",enabled=!blank,action=s::collectBlade)
    }
}

@Composable
private fun GalaHeat(g:ForgeGame){
    TableText("余 ${g.gala.strikeLimit-g.strikes} 锤",16,ForgeSwatch.LedgerHotBrass.color,true)
}

@Composable
private fun GalaBill(s:ForgeSession,g:ForgeGame){
    val need=g.brief.decisive && !g.gala.fulfilled
    val pass=g.qualified
    TableText(when{
        pass && !g.paid->"补白晋级 · ${g.galaStars} 星"
        pass->"通过评审 · ${g.galaStars} 星"
        need->"决胜场缺少应题作品"
        else->"总分未达标 · 还差 ${g.quota-g.tribute} 分"
    },23,ForgeSwatch.LedgerHotBrass.color,true)
    TableText("${g.brief.nameplate} · ${g.brief.requirement}    "+if(g.gala.fulfilled)"已应题" else "未应题",17)
    TableText("送评 ${g.gala.sent} 件    本场 ${g.tribute} / ${g.quota} 分    加星线 ${(g.galaGoal*5+3)/4} 分",17)
    TableText(if(pass)"奖金 ${g.galaPrize} 金币    印章 +${g.galaStars}    炉砂 +${g.galaSand}"
        else if(g.anger>=2)"第三次失利，本届结束。已获得的星和奖励会保留。" else "本届还可重赛 ${2-g.anger} 次。原牌组保留，补充三枚剑胚。",16)
    TableRow{
        TableKey(when{
            !pass -> if(g.anger>=2)"查看成绩" else "重赛"
            g.day==18 -> "领取奖杯"
            else -> "晋级 · 下一场"
        },true,click=s::ringBell)
        if(g.blanks>0)TableKey("继续冲星",click=s::cancelBell)
        TableKey("本届牌组"){s.details(Page.HAND)}
    }
}

@Composable
private fun CargoBar(g:ForgeGame){
    val a=g.air
    val p=a.stop ?:return
    val plan=g.planCargo()
    val details=when{
        a.full->"已满载 · 选矿时可提前离港"
        g.phase==Phase.FORGE && plan.count>0->"本件能补 ${plan.added.cargoText()}"+if(plan.special)" · 港规已满足" else ""
        g.phase==Phase.FORGE && g.strikes>0->"本矿已齐，达成港规可补其他货"
        else->"首锤 1 格，三准或五锤 +1，六锤再 +1"
    }
    TableRow{
        TableText(if(a.full)"货齐" else "缺 ${a.missing.cargoText()}",18,ForgeSwatch.LedgerHotBrass.color,true)
        TableText(details,16)
    }
    if(!a.full)TableText("港规 · ${p.law.tip}，额外补 ${1+a.level(ShipKit.CHART)} 格任意货。贡台负责装船。",16,ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun CargoBill(s:ForgeSession,g:ForgeGame){
    val a=g.air
    val gain=(a.stars-(s.account.sky.records.getOrNull(a.port) ?: 0)).coerceAtLeast(0)
    TableText("${a.stop?.name}   ${a.stars} 星   ·   ${if(a.full)"满载" else "尚缺 "+a.missing.cargoText()}",23,ForgeSwatch.LedgerHotBrass.color,true)
    TableText("离港后船体 ${(a.hull-a.damage).coerceAtLeast(0)}/${a.capacity}    铆钉 +${a.income}    炉砂 +${g.airSand}    酬金 +${g.airPay}")
    TableText("航分 +${g.airPoints}    新航星 +$gain    印章 +${gain+if(g.day==9 && !g.airFails)6 else 0}",17)
    if(g.airFails)TableText(if(a.hull<=a.damage)"船体即将耗尽，本次航行结束。" else "最终港未装满，航行将失败。",17)
    if(g.blanks>0)TableText("离港会放弃剩下的 ${g.blanks} 块剑胚。",16,ForgeSwatch.LedgerCoolAsh.color)
    TableRow{
        TableKey(if(g.day==9 || g.airFails)"结算航程" else "离港",true,click=s::ringBell)
        if(g.blanks>0)TableKey("继续锻造",click=s::cancelBell)
    }
}

@Composable
private fun DayBell(s: ForgeSession, g: ForgeGame) {
    val paid = g.tribute >= g.quota
    TableRow{
        KilnArt(5,Modifier.size(68.dp),lesson=true)
        Column(Modifier.weight(1f)){
            TableText(if(paid)"今日贡额已齐" else "今天的贡盘不足",26,bold=true)
            TableText("第 ${g.day} 日   ·   ${compactPoints(g.tribute)} / ${compactPoints(g.quota)}",17,ForgeSwatch.FrenzyIce.color)
        }
        if(g.blanks>0)TableKey("继续锻造",click=s::cancelBell)
        TableKey("敲贡钟",true,click=s::ringBell)
    }
    TableText(
        if (paid) "超额 ${compactPoints(g.tribute - g.quota)} 贡值。敲钟后按 ${g.surplusPercent}% 结为 ${compactPoints(g.surplusPayout)} 金币。"
        else "还差 ${points(g.quota - g.tribute)} 点。敲钟将增加一格龙怒；三格会终止契约。"
    )
    if(g.gate) GateNote(g)
    if(g.angerCost>0) TableText(if(g.anger+g.angerCost>=3)"敲钟后龙怒已满，契约将终止。" else "本次敲钟增加 ${g.angerCost} 格龙怒。",18,ForgeSwatch.LedgerHotBrass.color,true)
    TableText("炉砂 +${g.sandReward}  ·  印章 +${g.bellStamps}  ·  次日改造 +${g.draftEarned}    ·    最长精准 ${g.longestChain} 连", 17, ForgeSwatch.LedgerHotBrass.color)
    val orderResult = when{g.orderClosed && g.shift.secondOrder->"两份已交付";g.shift.secondOrder->"首单已交，续单到期";g.commissionPaid->"已交付";else->"未交，敲钟后到期"}
    TableText("今日委托「${g.commission.title}」$orderResult    ·    累计精准 ${g.precisionHits} 锤", 17, ForgeSwatch.LedgerHotBrass.color)
    if (g.blanks > 0) TableText("尚有 ${g.blanks} 枚剑胚，敲钟后随本日一同结清。", 17, ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun GateNote(g:ForgeGame) {
    val proof=when {
        g.gatePassed && g.paid -> "关印已达成"
        g.gatePassed -> "已交剑 · 仍需完贡"
        g.qualifies() -> "这把符合，记得进贡"
        g.district==1 -> "已交 ${Integer.bitCount(g.path.offerings)}/2 种"
        else -> "尚未达成"
    }
    TableText("${gateNames[g.district]}关    ${gateTasks[g.district]}    ·    $proof",17,ForgeSwatch.LedgerHotBrass.color,true)
}

@Composable
private fun DragonChant(s: ForgeSession,g:ForgeGame) {
    val melody=remember(g.rng,g.dragonHp,g.path.level){g.chant}
    var frame by remember(g.rng,g.shields){ mutableStateOf(-1) }
    var replay by remember { mutableStateOf(0) }
    val waiting=g.path.recall<0
    LaunchedEffect(replay,waiting,g.rng,g.shields) {
        frame=-1
        if(waiting) {
            delay(300)
            melody.forEachIndexed { i,slot ->
                frame=i
                s.echoNote(slot)
                delay(620)
            }
            frame=-1
        }
    }
    TableText("龙庭回响 · 第 ${4-g.dragonHp} 段    护盾 ${g.shields}/3",25, ForgeSwatch.LedgerHotBrass.color,true)
    if(waiting) {
        TableText("记住三个工位响起的顺序。可以多听几遍，准备好再回应。",18)
        TableRow {
            melody.forEachIndexed { i,slot ->
                TableText(workNames[slot],if(i==frame)24 else 18,
                    if(i==frame)ForgeSwatch.LedgerHotBrass.color else ForgeSwatch.LedgerCoolAsh.color,i==frame)
            }
        }
        TableRow {
            TableKey("再听一次") { replay++ }
            TableKey("跟随提示") { s.chantAssist(true) }
            TableKey("凭记忆回应",true) { s.chantAssist(false) }
        }
    } else {
        TableText("已回应 ${g.path.recall} / ${melody.size}    ·    可以直接点亮工位或用下面的按钮。",18)
        TableRow {
            workNames.forEachIndexed { i,title ->
                TableKey(title,g.rune==i,Modifier.weight(1f)) { s.action(i) }
            }
        }
    }
    TableText(g.last,16,ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun VentureEnd(s:ForgeSession,g:ForgeGame) {
    val finish=g.path.ending
    val failed=g.phase==Phase.LOST
    val heading=finish?.title ?: if(failed)"远征中止" else "龙庭来信 · 选择结局"
    TableText(heading,27,ForgeSwatch.LedgerHotBrass.color,true)
    TableText("${expeditionRanks[g.path.level]}   ·   第 ${g.day} 日    关印 ${g.sealCount}/4    委托 ${g.commissionsCompleted} 份    改造 ${g.path.plans.size} 次    最长 ${g.longestChain} 连",17)
    TableText(g.last,17)
    if(g.phase==Phase.WON) {
        TableText("本次只能选择一个结局。挑战龙庭耗尽护盾会终止远征。",16,ForgeSwatch.LedgerCoolAsh.color)
        VoyageEnd.entries.forEach { end ->
            TableRow {
                if(g.canEnd(end)) TableKey(if(end==VoyageEnd.DRAGON)"前往龙庭" else end.title,true) { s.conclude(end) }
                else TableText(if(end==VoyageEnd.DRAGON)"需集齐四枚关印" else "需交付四单",17)
                TableText((if(s.account.expeditions.seen(end)) "传承已解锁 · " else "首次达成 · ")+end.legacy,16)
            }
        }
    } else if(finish!=null) {
        TableText("永久传承 · ${finish.legacy}",19,ForgeSwatch.LedgerHotBrass.color,true)
        TableText("累计完成 ${s.account.expeditions.completed} 次远征，获得 ${Integer.bitCount(s.account.expeditions.endings)} / 3 种结局。",17)
    }
    TableRow {
        TableKey("本局流派"){ s.details(Page.PATH) }
        TableKey("回到首页",click=s::home)
    }
}

@Composable
private fun DragonSeal(s: ForgeSession, g: ForgeGame) {
    if(g.voyage) { DragonChant(s,g); return }
    TableText(if (g.dragonAwake) "龙灵苏醒 · 双重印记" else "守印巨龙", 28, bold = true)
    val step = if (g.waitingForSeal) "回响 2/2" else if (g.dragonAwake) "起印 1/2" else "破印"
    TableText("$step    ·    点亮${workNames[g.rune]}上的契印", 24, ForgeSwatch.LedgerHotBrass.color, true)
    TableText("余印 ${g.dragonHp}    护盾 ${g.shields} / 3    连解三印恢复护盾 ${g.sealChain} / 3", 18, ForgeSwatch.LedgerCoolAsh.color)
    TableRow {
        workNames.forEachIndexed { i, name ->
            TableKey(name, accent = g.rune == i) { s.action(i) }
        }
    }
    TableText(g.last, 17, ForgeSwatch.LedgerCoolAsh.color)
}

@Composable
private fun ContractEnd(s: ForgeSession, g: ForgeGame) {
    if(g.voyage) { VentureEnd(s,g); return }
    val title = when (g.phase) {
        Phase.LOST -> "契约终止"
        Phase.FREED -> "工坊重获自由"
        else -> "契约期满"
    }
    TableText(title, 32, ForgeSwatch.LedgerHotBrass.color, true)
    TableText(g.last, 20)
    TableText("委托 ${g.commissionsCompleted} 单    加急 ${g.rushOrders} 单    酬金 +${compactPoints(g.commissionEarnings)}", 18, ForgeSwatch.LedgerHotBrass.color)
    TableText("最长精准 ${g.longestChain} 连    眼动精准 ${g.eyesOnSteel} 锤    ${if (g.phase == Phase.FREED) "解印奖励 +3 枚工会印章" else "工会印章 ${s.account.guild.stamps} 枚"}", 17, ForgeSwatch.LedgerCoolAsh.color)
    TableText("最高剑值 ${points(g.best)}    累计进贡 ${points(g.lifetime)}    总锤数 ${g.totalStrikes}    精准 ${g.precisionHits}", 17, ForgeSwatch.LedgerCoolAsh.color)
    TableRow {
        if (g.days != 3 && g.phase == Phase.WON) TableKey("挑战守印巨龙", true, click = s::dragon)
        if (g.days == 24 && g.phase != Phase.LOST) TableKey("续签无尽", click = s::endless)
        if (g.phase == Phase.LOST) TableKey("重开契约", true) { s.start(g.days,g.oath.flags) }
        TableKey("回到首页", click = s::home)
    }
}
