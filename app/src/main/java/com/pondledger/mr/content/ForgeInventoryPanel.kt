package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Checkbox
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val SkinSlot.label get() = when (this) {
    SkinSlot.HAMMER -> "手锤"
    SkinSlot.BENCH -> "锻造台"
    SkinSlot.TRAY -> "料架"
    SkinSlot.TRIBUTE -> "贡台"
    SkinSlot.RELIC -> "遗物炉"
    SkinSlot.BOARD -> "读数板"
    SkinSlot.RACK -> "剑架"
}

internal const val swordsPerShelf = 6

internal fun slotLabel(slot: Int, game: ForgeGame?): String {
    val mark = when (game?.phase) {
        null -> "空档"
        Phase.LOST -> if(game.tournament)"落选" else if(game.airborne)"返航" else "失约"
        Phase.WON -> if(game.tournament)"夺冠" else if(game.airborne)"通航" else "期满"
        Phase.FREED -> "自由"
        else -> if(game.tournament)"${game.day} 场" else if(game.airborne)"${game.day} 港" else "第 ${game.day} 日"
    }
    return "${slot + 1} · $mark"
}

internal class SwordShelf(val all: List<CollectedSword>, selectedId: String?) {
    private val absolute = all.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val page = absolute / swordsPerShelf
    val count = if (all.isEmpty()) 0 else (all.size - 1) / swordsPerShelf + 1
    val focus = if (all.isEmpty()) -1 else absolute % swordsPerShelf
    private val start = page * swordsPerShelf
    val items = all.subList(start, start + minOf(swordsPerShelf, all.size - start))
}

@Composable
internal fun Caption(text: String, emphasis: Boolean = false, muted: Boolean = false, maxLines: Int = 3) {
    val size = if (emphasis) 23 else 17
    Text(text, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        color = if (emphasis) ForgeSwatch.MenuGold.color else if (muted) ForgeSwatch.MenuMuted.color else ForgeSwatch.MenuCream.color,
        style = PicoTheme.typography.bodyMedium.copy(fontSize = size.sp, lineHeight = (size + 6).sp,
            fontWeight = if (emphasis) FontWeight.Bold else FontWeight.Normal))
}

@Composable
internal fun Key(label: String, modifier: Modifier = Modifier, current: Boolean = false, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click, enabled = enabled, modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (current) ForgeSwatch.MenuGold.color else ForgeSwatch.MenuButton.color,
            contentColor = if (current) ForgeSwatch.MenuDark.color else ForgeSwatch.MenuCream.color
        )) {
        Text(label,maxLines=if(label.length>14)2 else 1,overflow=TextOverflow.Ellipsis,
            style=PicoTheme.typography.bodyMedium.copy(fontSize=if(label.length>14)16.sp else 17.sp,lineHeight=22.sp,
                fontWeight=if(current)FontWeight.Bold else FontWeight.Medium))
    }
}

@Composable
internal fun Header(title: String, status: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        SparkMark()
        Text(title, maxLines=1, color = ForgeSwatch.MenuGold.color, style = PicoTheme.typography.titleLarge.copy(
            fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold))
        Box(Modifier.weight(1f)) { Caption(status, muted = true, maxLines = 1) }
        Key("返回", Modifier.width(94.dp), click = back)
    }
}

internal fun hammerGuideTopic(variant:Int):String?=when(variant){
    in 72..77->"storm"
    in 78..83->"kiteTools"
    in 84..86->"swallowTools"
    else->null
}

@Composable
internal fun ShopPanel(s: ForgeSession) {
    var slot by remember { mutableStateOf(SkinSlot.HAMMER) }
    val account = s.account
    val catalog = remember(slot) { ForgeSkin.catalog.filter { it.slot == slot } }
    val equipped = account.equippedSkin(slot)
    val hammer = slot == SkinSlot.HAMMER
    var shownId by remember(slot) {
        val unsold = if (hammer) catalog.filterNot { it.id in account.ownedSkins } else emptyList()
        val initial = unsold.filter { it.price <= account.coins }.minByOrNull { it.price }
            ?: unsold.minByOrNull { it.price } ?: equipped
        mutableStateOf(if(hammer && s.giftPreview in 33 until HammerCraft.all.size)"hammer-${s.giftPreview}" else initial.id)
    }
    val shown = catalog.firstOrNull { it.id == shownId } ?: equipped
    val material = if (hammer) shown.variant / 3 else 0
    val choices = if (hammer) catalog.filter { it.variant / 3 == material } else catalog
    val wearing = equipped.id == shown.id
    val owned = shown.id in account.ownedSkins
    val affordable = account.coins >= shown.price
    var modifying by remember { mutableStateOf(s.benchFirst) }
    var arts by remember { mutableStateOf(false) }
    val previewing = s.trySkin != null
    LaunchedEffect(shown.id, previewing) { if (previewing) s.fitting(shown) }
    if(arts){
        HammerArtPanel(s,leave={arts=false},initialArt=HammerArt.entries[material])
        return
    }
    var choosing by remember(hammer){mutableStateOf(false)}
    GuideFocus(when{
        modifying->"cores"
        !hammer->"furniture"
        choosing->"shop"
        else->hammerGuideTopic(shown.variant) ?: "shop"
    })
    if(modifying){
        HammerCorePanel(s){modifying=false}
        return
    }

    val families=remember(catalog){if(hammer)catalog.distinctBy{it.variant/3} else catalog}
    var sheet by remember(material){mutableIntStateOf(material/6)}
    val pages=if(hammer)families.chunked(6) else emptyList()
    fun pickFamily(band:Int){
        shownId=(catalog.firstOrNull{it.variant==band*3+shown.variant%3} ?: families[band]).id
        choosing=false
    }
    if(choosing){
        SkyPanel{
            Header(if(hammer)"选择锤系" else "选择工位",if(hammer)"共 ${families.size} 系   ·   每系三款" else "同一套外观可以整套装备"){choosing=false}
            Row(Modifier.weight(1f).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(19.dp)){
                Column(Modifier.width(231.dp).height(274.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    KilnArt(if(hammer)4 else 0,Modifier.weight(1f).fillMaxWidth())
                    if(hammer)KeyRow{
                        Key("上页",Modifier.weight(1f)){sheet=(sheet+pages.size-1)%pages.size}
                        StarText("${sheet+1}/${pages.size}",16,seaGlass,true)
                        Key("下页",Modifier.weight(1f)){sheet=(sheet+1)%pages.size}
                    }
                }
                Column(Modifier.weight(1f)){
                    if(hammer){
                        val bands=pages[sheet]
                        DoorGrid(bands.map{f->
                            val band=f.variant/3
                            val count=catalog.count{it.variant/3==band && it.id in account.ownedSkins}
                            KilnLink(f.title.substringBefore("·"),"已拥有 $count / 3"){pickFamily(band)}
                        },bands.indexOfFirst{it.variant/3==material})
                    }else{
                        DoorGrid(SkinSlot.entries.drop(1).map{kind->
                            KilnLink(kind.label,account.equippedSkin(kind).title.substringBefore("·")){
                                slot=kind
                                choosing=false
                            }
                        },slot.ordinal-1)
                    }
                }
            }
        }
        return
    }
    SkyPanel{
        KeyRow{
            SparkMark()
            StarText(if(hammer)"锤子商店" else "家具外观",25,lanternGold,true)
            Box(Modifier.weight(1f)){StarText("余额  ${compactPoints(account.coins)} 金币",17,quietBlue)}
            if(previewing)Key("隐藏 12 秒",click=s::frameShot)
            Key(if(previewing)"退出预览" else if(hammer)"实景看锤" else "预览整套",current=previewing){
                s.fitting(if(previewing)null else shown)
            }
            Key(if(hammer)"看家具" else "看锤子"){slot=if(hammer)SkinSlot.BENCH else SkinSlot.HAMMER}
            Key("返回",click=s::back)
        }
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(20.dp)){
            Column(Modifier.width(324.dp).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                KeyRow{
                    Key(if(hammer)"选择锤系   ${material+1}/${families.size}" else "选择工位   ·   ${slot.label}",Modifier.weight(1f)){
                        sheet=if(hammer)material/6 else 0
                        choosing=true
                    }
                    Key(if(hammer)"下一系" else "下一件"){
                        if(hammer)pickFamily((material+1)%families.size)
                        else slot=SkinSlot.entries[slot.ordinal%(SkinSlot.entries.size-1)+1]
                    }
                }
                choices.forEach { skin ->
                    val state = when {
                        skin.id == equipped.id -> "已装备"
                        skin.id in account.ownedSkins -> "已拥有"
                        else -> "${points(skin.price)} 金币"
                    }
                    val name = if (hammer) skin.title.substringAfter("·") else skin.title.substringBefore("·")
                    Key("$name  ·  $state", Modifier.fillMaxWidth(), skin.id == shown.id) { shownId = skin.id }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                EquipmentPreview(slot,shown.appearance,shown.variant,Modifier.fillMaxWidth().height(81.dp))
                StarText(if(previewing)"试览中 · ${shown.title}" else shown.title,22,lanternGold,true)
                StarText(if(hammer)"锻造加成  ${shown.detail}" else shown.detail,17,lines=4)
                if(hammer && !previewing)KeyRow{
                    Key("锤谱",Modifier.weight(1f)){arts=true}
                    Key("锤芯改造",Modifier.weight(1f)){modifying=true}
                }
                if(hammer && shown.variant in 33..38 && !owned){
                    val j=Judge.entries[shown.variant-33]
                    Caption("也可参加百工擂台 · ${j.title} 三场 ${account.archive.gala.badge(j)}/5 星免费获得",muted=true)
                }
                if(hammer && shown.variant in 39 until HammerCraft.all.size && !owned)
                    Caption(account.journeyHint(shown.variant),muted=true)
                if (!hammer) {
                    val setCost = account.workshopSetPrice(shown.variant)
                    val allEquipped = SkinSlot.entries.filter { it != SkinSlot.HAMMER }
                        .all { account.equippedSkin(it).variant == shown.variant }
                    val setLabel = when {
                        allEquipped -> "六件工位已成套"
                        setCost.signum() == 0 -> "装备全套六件工位"
                        else -> "购齐并装备六件 · ${points(setCost)} 金币"
                    }
                    Key(setLabel, Modifier.fillMaxWidth(), enabled = !allEquipped && account.coins >= setCost) {
                        s.equipWorkshopSet(shown.variant)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.weight(1f)) {
                Caption(when {
                    wearing -> "正在使用「${shown.title}」"
                    owned -> "已拥有，随时可装备。"
                    affordable -> "售价 ${points(shown.price)} 金币"
                    else -> "还差 ${compactPoints(shown.price - account.coins)} 金币 · 售剑或日结超贡可得。"
                }, muted = true)
            }
            if (!owned && affordable) Key("仅购买") { s.buySkin(shown.id) }
            Key(when {
                wearing -> "已装备"
                owned -> if (hammer) "装备这把锤" else "装备外观"
                else -> "购买并装备"
            }, current = !wearing && (owned || affordable), enabled = !wearing && (owned || affordable)) {
                if (owned) s.equipSkin(shown.id) else s.buyAndEquipSkin(shown.id)
            }
        }
    }
}

@Composable
internal fun AchievementPanel(s: ForgeSession) {
    val earned = s.account.achievements
    var secrets by remember { mutableStateOf(false) }
    var filter by remember{mutableIntStateOf(0)}
    val list=ForgeAchievement.entries.filter{(it.secretHint!=null)==secrets && when(filter){
        1->it !in earned
        2->it in earned
        else->true
    }}
    val pages=list.chunked(3)
    var page by remember(secrets,filter,pages.size){mutableIntStateOf(0)}
    SkyPanel{
        Header("工坊成就册","已解锁 ${earned.size} / ${ForgeAchievement.entries.size}  ·  所有存档共享",s::back)
        KeyRow{
            Key("工坊成就",Modifier.weight(1f),!secrets){secrets=false}
            Key("隐藏成就",Modifier.weight(1f),secrets){secrets=true}
            Key("筛选   ·   "+listOf("全部","未解锁","已点亮")[filter],Modifier.weight(1f)){filter=(filter+1)%3}
        }
        Row(Modifier.weight(1f).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(22.dp)){
            Column(Modifier.width(230.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(12.dp)){
                KilnArt(if(secrets)5 else 3,Modifier.fillMaxWidth().weight(1f))
                if(pages.isNotEmpty())KeyRow{
                    Key("上页",Modifier.weight(1f),enabled=page>0){page--}
                    StarText("${page+1} / ${pages.size}",16,seaGlass,true)
                    Key("下页",Modifier.weight(1f),enabled=page<pages.lastIndex){page++}
                }
            }
            key(page,filter,secrets){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(15.dp)){
                    if(pages.isEmpty())StarText(if(filter==1)"这一栏都点亮了！" else "这一栏还没有点亮的成就。",20,seaGlass,true)
                    pages.getOrNull(page)?.forEach{badge->
                        val unlocked = badge in earned
                        val title = if (secrets && !unlocked) "未揭晓" else badge.title
                        val progress = if (unlocked) null else when (badge) {
                            ForgeAchievement.PRECISE -> "本契约 ${s.game?.precisionHits ?: 0}/12"
                            ForgeAchievement.EYES -> "本契约 ${s.game?.eyesOnSteel ?: 0}/20"
                            ForgeAchievement.CHAIN -> "最长 ${s.game?.longestChain ?: 0}/5"
                            ForgeAchievement.CABINET -> "已置顶 ${s.account.collection.count { it.favorite }}/6"
                            ForgeAchievement.SEAL_ALBUM -> "单剑最多 ${s.account.collection.maxOfOrNull { it.seals.count } ?: 0}/27"
                            ForgeAchievement.SCHOLAR -> "最高 ${s.account.guild.ranks.maxOrNull() ?: 0}/3 阶"
                            ForgeAchievement.FAITHFUL -> "当前 ${s.game?.clearDays ?: 0}/3 天"
                            ForgeAchievement.FOUR_FORMS -> "馆藏 ${s.account.collection.map { it.look.appearance.shape }.distinct().size.coerceAtMost(4)}/4 种"
                            ForgeAchievement.SKYLINE -> "星轨 ${Integer.bitCount(s.account.archive.constellation and 31)}/5"
                            ForgeAchievement.PATTERNS -> "器谱 ${s.account.archive.discoveries.coerceAtMost(8)}/8"
                            ForgeAchievement.PANTHEON -> "器型 ${BladeLook.names.indices.count(s.account.archive::canSelect)}/8"
                            ForgeAchievement.REQUESTS -> "已领 ${s.account.archive.journal.lifetime}/9 份"
                            ForgeAchievement.PIONEER -> "最远第 ${s.account.expeditions.bestDay}/12 日"
                            ForgeAchievement.PLAN -> "累计 ${s.account.expeditions.upgrades}/20 次"
                            ForgeAchievement.FOUR_SEALS -> "最多 ${s.account.expeditions.bestSeals}/4 枚"
                            else -> null
                        }
                        Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
                            KeyRow{
                                if(unlocked)SparkMark()
                                StarText(title,19,if(unlocked)lanternGold else warmWhite,true)
                                if(progress!=null)StarText(progress,16,seaGlass)
                            }
                            StarText(if(unlocked)badge.requirement else badge.secretHint ?: badge.requirement,16,quietBlue,lines=3)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionPanel(s: ForgeSession, shelf: SwordShelf) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        val pins = shelf.all.count { it.favorite }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
            SparkMark()
            Box(Modifier.weight(1f)){Caption("藏剑架   ·   馆藏 ${shelf.all.size} 件   ·   置顶 $pins / 6",emphasis=true,maxLines=1)}
            Key("天穹藏阁",click=s::cabinets)
            Key("百器巡展 · ${s.account.archive.tour.stars} 星",current=true,click=s::tour)
            Key("返回",click=s::back)
        }
        val sword = shelf.items.getOrNull(shelf.focus)
        if (sword == null) {
            Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(26.dp)){
                KilnArt(3,Modifier.width(302.dp).height(270.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(16.dp)){
                    StarText("留住第一件作品",28,lanternGold,true)
                    StarText("落下第一锤后，选择「永久收藏」。它的名字、外观和锻造记录都会保留在这里。",19,lines=4)
                    StarText("收藏的作品不会计入当天的贡额。",17,seaGlass,true)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(.53f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    shelf.items.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            pair.forEach { item ->
                                Key(if (item.favorite) "★ ${item.name}" else item.name, Modifier.weight(1f), current = item.id == sword.id) { s.displaySword(item.id) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Column(Modifier.weight(.47f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BladePreview(sword.showLook, Modifier.fillMaxWidth().height(63.dp))
                    Caption(sword.name, emphasis = true)
                    if (sword.seals.count > 0) {
                        val mark = sword.seals.active
                        val score = if (mark < 0) "原色" else "最佳精准 ${sword.seals.best(mark)}/12"
                        StarText("铭谱 ${sword.seals.count}/27   ·   $score", 17, seaGlass, true)
                    }
                    if(sword.id.startsWith("prism:")) {
                        Caption("${sword.showLook.styleName}  ·  五曜刻印纪念器")
                        Caption("首次通关  ${sword.value} 星    ·    ${sword.makerMarks} 锤",muted=true)
                    } else if(sword.id.startsWith("trial:")) {
                        Caption("${sword.showLook.styleName}  ·  星轨纪念剑")
                        Caption("首获成绩  ${points(sword.value)} 分    ·    精准 ${sword.makerMarks} 锤",muted=true)
                    } else {
                        Caption("${sword.showLook.styleName}  ·  ${sword.origin.ifEmpty{"剑胚"}}  ·  +${sword.grade}")
                        Caption("入藏剑值  ${points(sword.value)}", muted = true, maxLines = 8)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Key("上一架", enabled = shelf.page > 0) { s.displaySword(shelf.all[(shelf.page - 1) * swordsPerShelf].id) }
                Caption("第 ${shelf.page + 1} / ${shelf.count} 架")
                Key("下一架", enabled = shelf.page + 1 < shelf.count) { s.displaySword(shelf.all[(shelf.page + 1) * swordsPerShelf].id) }
                Spacer(Modifier.weight(1f))
                Key(if (sword.favorite) "取消置顶" else "置顶", enabled = sword.favorite || pins < 6) { s.pinSword(sword.id) }
                Key("回炉刻铭", current = true) { s.openSeal(sword.id) }
                Key("上砧鉴赏") { s.inspect(sword.id) }
            }
        }
    }
}

@Composable
internal fun ShowcasePanel(s: ForgeSession, shelf: SwordShelf) {
    val item = shelf.items.getOrNull(shelf.focus) ?: return
    val index = shelf.page * swordsPerShelf + shelf.focus
    Column(Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header("炉前鉴赏", "第 ${index+1} / ${shelf.all.size} 把    ·    锻造已暂停", s::back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Caption("${item.name}  +${item.grade}     ·     ${item.showLook.styleName}", emphasis = true)
            if (item.seals.active >= 0) {
                StarText("刻铭精准  ${item.seals.best(item.seals.active)} / 12   ·   已得 ${item.seals.count} 款铭号", 18, seaGlass, true)
            }
            Caption(when {
                item.id.startsWith("prism:") -> "五曜刻印纪念器     ·     首次通关 ${item.makerMarks} 锤"
                item.id.startsWith("trial:") -> "星轨纪念剑     ·     首获时精准 ${item.makerMarks} 锤"
                item.forgedDay > 0 -> "第 ${item.forgedDay} 日入藏     ${item.origin}     精准 ${item.makerMarks} 锤     ${item.temper.label}"
                else -> "旧藏     ·     ${Ore.entries.getOrNull(item.ore)?.title.orEmpty()}"
            })
            Caption(when {
                item.id.startsWith("prism:")->"首次通关  ${item.value} 星"
                item.id.startsWith("trial:")->"首获成绩  ${points(item.value)} 分"
                else->"入藏剑值  ${points(item.value)}"
            },muted=true,maxLines=10)
            Caption("看向铁砧上方。可绕到侧面近看，或用下方按钮切换角度。", muted = true)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Key("上一把", enabled = shelf.all.size > 1) { s.displaySword(shelf.all[(index + shelf.all.size - 1) % shelf.all.size].id) }
            Key("下一把", enabled = shelf.all.size > 1) { s.displaySword(shelf.all[(index + 1) % shelf.all.size].id) }
            Key("隐藏面板 12 秒", click = s::frameShot)
            Spacer(Modifier.weight(1f))
            Key(if (s.viewAngle < 0) "定格正面" else "转 90°", current = s.viewAngle >= 0, click = s::turnSword)
            Key("自动旋转", current = s.viewAngle < 0, click = s::spinSword)
        }
    }
}

@Composable
internal fun GuildPanel(s: ForgeSession) {
    val guild = s.account.guild
    var branch by remember { mutableIntStateOf(0) }
    SkyPanel {
        Header("工会研习", currentAward(s) ?: "${guild.title}   ·   ${guild.stamps} 印章   ·   ${compactPoints(s.account.coins)} 金币   ·   ${guild.ranks.sum()}/45 阶", s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            listOf("基础","炉火","精准","商队","矿脉").forEachIndexed { i,name ->
                val ranks=CraftStudy.entries.filter { it.branch==i }.sumOf(guild::level)
                Key("$name  $ranks/9",Modifier.weight(1f),branch==i) { branch=i }
            }
        }
        key(branch) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                CraftStudy.entries.filter { it.branch==branch }.forEach { topic ->
                    val price=guild.price(topic)
                    val coins=guild.coinsFor(topic)
                    val usable=guild.open(topic) && price!=null && price<=guild.stamps && s.account.coins>=coins.toBigInteger()
                    Row(Modifier.fillMaxWidth().heightIn(min=61.dp),horizontalArrangement=Arrangement.spacedBy(11.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.width(143.dp)) { StarText("${topic.title}  ${guild.level(topic)}/3",18,ForgeSwatch.MenuGold.color,true) }
                        Box(Modifier.weight(1f)) { Caption(topic.effect,muted=true) }
                        val text=when {
                            price==null -> "已精通"
                            !guild.open(topic) -> "需${topic.parent?.title} ${topic.required}阶"
                            coins>0 -> "$price 印章 + $coins 金币"
                            else -> "研习 · $price 印章"
                        }
                        Key(text,Modifier.width(216.dp),usable,usable) { s.study(topic) }
                    }
                }
            }
        }
        Caption("完贡、加急、试炼和悬赏都能赚印章。研习由所有存档共享，从新契约起生效。", muted = true)
    }
}

@Composable
internal fun InheritancePanel(s: ForgeSession) {
    var choosing by remember{mutableStateOf(false)}
    if(choosing){
        ContractPicker(s,true){choosing=false}
        return
    }
    val account = s.account
    val count = account.selectedRelics.sum()
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Header("遗物传承", "存档 ${s.activeSlot + 1} 的下份契约  ·  已选 $count / 5", s::back)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val source=s.inheritanceSource
            Key(if(source==null)"选择来源 · ${s.slots.size} 个存档" else "更换来源 · ${source+1} 号",current=true){choosing=true}
            Box(Modifier.weight(1f)){
                Caption(source?.let{i->s.slots[i]?.let{g->"${s.badges[i].title}   ·   ${g.contractName}   ·   遗物 ${g.relics.sum()} 层"}}
                    ?: "12 个档位中任选一份，最多携带五层。",muted=true,maxLines=1)
            }
        }
        if (s.inheritanceSource == null) {
            Caption(if (s.slots.any { it != null }) "选择一个已有存档，查看其中可以携带的遗物。"
                else "现在还没有契约存档。先签约并取得遗物，就能在新约开炉时带入。", muted = true)
            return@Column
        }
        Caption("勾选后下次开炉生效，每层占一件。切换来源会清空本次勾选。", muted = true)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Relic.entries.forEach { relic ->
                val selected = account.selectedRelics.getOrElse(relic.ordinal) { 0 }
                val unlocked = s.availableInheritance.getOrElse(relic.ordinal) { 0 }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = selected > 0, onCheckedChange = { checked ->
                        if (checked) s.changeInheritance(relic, 1) else s.clearInheritance(relic)
                    }, enabled = selected > 0 || (unlocked > 0 && count < 5),
                        modifier = Modifier.semantics { contentDescription = "携带${relic.title}" })
                    Column(Modifier.weight(1f)) {
                        Caption("${relic.title}  ·  ${if (unlocked > 0) "可用 $unlocked 层" else "尚未获得"}")
                        Caption(relic.text, muted = true)
                    }
                    Key("减一层", enabled = selected > 0) { s.changeInheritance(relic, -1) }
                    Caption("×$selected", emphasis = selected > 0)
                    Key("加一层", enabled = count < 5 && selected < unlocked) {
                        s.changeInheritance(relic, 1)
                    }
                }
            }
        }
    }
}
