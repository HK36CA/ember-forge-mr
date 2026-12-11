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
        Phase.LOST -> "失约"
        Phase.WON -> "期满"
        Phase.FREED -> "自由"
        else -> "第 ${game.day} 日"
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
private fun Caption(text: String, emphasis: Boolean = false, muted: Boolean = false, maxLines: Int = 3) {
    val size = if (emphasis) 23 else 17
    Text(text, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        color = if (emphasis) ForgeSwatch.MenuGold.color else if (muted) ForgeSwatch.MenuMuted.color else ForgeSwatch.MenuCream.color,
        style = PicoTheme.typography.bodyMedium.copy(fontSize = size.sp, lineHeight = (size + 6).sp,
            fontWeight = if (emphasis) FontWeight.Bold else FontWeight.Normal))
}

@Composable
private fun Key(label: String, modifier: Modifier = Modifier, current: Boolean = false, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click, enabled = enabled, modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (current) ForgeSwatch.MenuGold.color else ForgeSwatch.MenuButton.color,
            contentColor = if (current) ForgeSwatch.MenuDark.color else ForgeSwatch.MenuCream.color
        )) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun Header(title: String, status: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, color = ForgeSwatch.MenuCream.color, style = PicoTheme.typography.titleLarge.copy(
            fontSize = 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold))
        Box(Modifier.weight(1f)) { Caption(status, muted = true, maxLines = 1) }
        Key("返回", click = back)
    }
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
        mutableStateOf(initial.id)
    }
    val shown = catalog.firstOrNull { it.id == shownId } ?: equipped
    val material = if (hammer) shown.variant / 3 else 0
    val choices = if (hammer) catalog.filter { it.variant / 3 == material } else catalog
    val wearing = equipped.id == shown.id
    val owned = shown.id in account.ownedSkins
    val affordable = account.coins >= shown.price
    val previewing = s.trySkin != null
    LaunchedEffect(shown.id, previewing) { if (previewing) s.fitting(shown) }

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        val narrow = maxWidth < 585.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Caption(if (hammer) "锤子皮肤商店" else "家具外观商店", emphasis = true, maxLines = 1)
                    Caption("余额  ${compactPoints(account.coins)} 金币", muted = true, maxLines = 1)
                }
                Key(if (previewing) "退出预览" else if (hammer) "实景看锤" else "预览整套", current = previewing) {
                    s.fitting(if (previewing) null else shown)
                }
                if (previewing) Key("隐藏面板 12 秒", click = s::frameShot)
                Key(if (hammer) "看家具外观" else "看锤子皮肤") {
                    slot = if (hammer) SkinSlot.BENCH else SkinSlot.HAMMER
                }
                Key("返回", click = s::back)
            }

            if (hammer) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    catalog.distinctBy { it.variant / 3 }.forEach { finish ->
                        val band = finish.variant / 3
                        Key(finish.title.substringBefore("·"), Modifier.weight(1f), band == material) {
                            shownId = catalog.first { it.variant == band * 3 + shown.variant % 3 }.id
                        }
                    }
                }
            } else {
                SkinSlot.entries.drop(1).chunked(if (narrow) 3 else 6).forEach { types ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        types.forEach { type -> Key(type.label, Modifier.weight(1f), current = slot == type) { slot = type } }
                    }
                }
            }

            val catalogue: @Composable () -> Unit = {
                choices.forEach { skin ->
                    val state = when {
                        skin.id == equipped.id -> "已装备"
                        skin.id in account.ownedSkins -> "已购"
                        else -> "${points(skin.price)} 金币"
                    }
                    val name = if (hammer) skin.title.substringAfter("·") else skin.title.substringBefore("·")
                    Key("$name  ·  $state", Modifier.fillMaxWidth(), skin.id == shown.id) { shownId = skin.id }
                }
            }
            val preview: @Composable () -> Unit = {
                EquipmentPreview(slot, shown.appearance, shown.variant, Modifier.fillMaxWidth().height(if (narrow) 58.dp else 74.dp))
                Caption(if (previewing) "试览中 · ${shown.title}" else shown.title, emphasis = true)
                Caption(if (hammer) "锻造加成  ${shown.detail}" else shown.detail)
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
            if (narrow) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    catalogue()
                    preview()
                }
            } else {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    Column(Modifier.weight(.46f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) { catalogue() }
                    Column(Modifier.weight(.54f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) { preview() }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.weight(1f)) {
                    Caption(when {
                        wearing -> "正在使用「${shown.title}」"
                        owned -> "已购买，随时可装备。"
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
}

@Composable
internal fun AchievementPanel(s: ForgeSession) {
    val earned = s.account.achievements
    var secrets by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("工坊成就册", "已解锁 ${earned.size} / ${ForgeAchievement.entries.size} · 三个存档共享", s::back)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Key("工坊成就", current = !secrets) { secrets = false }
            Key("隐藏成就", current = secrets) { secrets = true }
        }
        key(secrets) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ForgeAchievement.entries.filter { (it.secretHint != null) == secrets }.forEach { badge ->
                    val unlocked = badge in earned
                    val title = if (secrets && !unlocked) "未揭晓" else badge.title
                    val progress = if (unlocked) null else when (badge) {
                        ForgeAchievement.PRECISE -> "本契约 ${s.game?.precisionHits ?: 0}/12"
                        ForgeAchievement.EYES -> "本契约 ${s.game?.eyesOnSteel ?: 0}/20"
                        ForgeAchievement.CHAIN -> "最长 ${s.game?.longestChain ?: 0}/5"
                        ForgeAchievement.CABINET -> "已置顶 ${s.account.collection.count { it.favorite }}/6"
                        ForgeAchievement.SCHOLAR -> "最高 ${s.account.guild.ranks.maxOrNull() ?: 0}/3 阶"
                        ForgeAchievement.FAITHFUL -> "当前 ${s.game?.clearDays ?: 0}/3 天"
                        ForgeAchievement.FOUR_FORMS -> "馆藏 ${s.account.collection.map { it.look.appearance.shape }.distinct().size}/4 种"
                        else -> null
                    }
                    Column {
                        Caption(if (unlocked) "已点亮 · $title" else title, emphasis = unlocked)
                        val detail = if (unlocked) badge.requirement else badge.secretHint ?: badge.requirement
                        Caption(if (progress == null) detail else "$detail　$progress", muted = true)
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
        Header("藏剑架", "馆藏 ${shelf.all.size} 把    ·    置顶 $pins / 6", s::back)
        val sword = shelf.items.getOrNull(shelf.focus)
        if (sword == null) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Caption("剑架还空着", emphasis = true)
                Caption("锻造时选择「收藏」，这把剑就会永久陈列在这里。", muted = true)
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
                    BladePreview(sword.look, Modifier.fillMaxWidth().height(63.dp))
                    Caption(sword.name, emphasis = true)
                    Caption("${sword.look.styleName}  ·  ${Ore.entries.getOrNull(sword.ore)?.title ?: "剑胚"}  ·  +${sword.grade}")
                    Caption("入藏剑值  ${points(sword.value)}", muted = true, maxLines = 8)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Key("上一架", enabled = shelf.page > 0) { s.displaySword(shelf.all[(shelf.page - 1) * swordsPerShelf].id) }
                Caption("第 ${shelf.page + 1} / ${shelf.count} 架")
                Key("下一架", enabled = shelf.page + 1 < shelf.count) { s.displaySword(shelf.all[(shelf.page + 1) * swordsPerShelf].id) }
                Spacer(Modifier.weight(1f))
                Key(if (sword.favorite) "取消置顶" else "置顶", enabled = sword.favorite || pins < 6) { s.pinSword(sword.id) }
                Key("上砧鉴赏", current = true) { s.inspect(sword.id) }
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
            Caption("${item.name}  +${item.grade}     ·     ${item.look.styleName}", emphasis = true)
            Caption(if (item.forgedDay > 0) "第 ${item.forgedDay} 日入藏     ${Ore.entries.getOrNull(item.ore)?.title.orEmpty()}     精准 ${item.makerMarks} 锤     ${item.temper.label}" else "旧藏     ·     ${Ore.entries.getOrNull(item.ore)?.title.orEmpty()}")
            Caption("入藏剑值  ${points(item.value)}", muted = true, maxLines = 10)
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
    Column(Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header("工会研习", "${guild.title}    ·    可用 ${guild.stamps} 枚印章    ·    累计 ${guild.earned} 枚", s::back)
        Caption("每日完贡、交付加急单各得一枚，解开全部龙印再得三枚。")
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CraftStudy.entries.forEach { topic ->
                val price = guild.price(topic)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Caption(topic.title, emphasis = true)
                    Caption("${guild.level(topic)} / 3")
                    Box(Modifier.weight(1f)) { Caption(topic.effect, muted = true) }
                    Key(if (price == null) "已精通" else "研习 · $price 枚", current = price != null && price <= guild.stamps,
                        enabled = price != null && price <= guild.stamps) { s.study(topic) }
                }
            }
        }
        Caption("三个存档共享研习成果。新等级从下一份新契约起生效。", muted = true)
    }
}

@Composable
internal fun InheritancePanel(s: ForgeSession) {
    val account = s.account
    val count = account.selectedRelics.sum()
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Header("遗物传承", "存档 ${s.activeSlot + 1} 的下份契约  ·  已选 $count / 5", s::back)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption("来源存档")
            s.slots.forEachIndexed { slot, game ->
                Key(slotLabel(slot, game), current = s.inheritanceSource == slot, enabled = game != null) { s.selectInheritanceSource(slot) }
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
