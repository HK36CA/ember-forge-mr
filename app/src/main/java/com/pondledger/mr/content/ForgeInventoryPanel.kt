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
    val available = remember(slot) { ForgeSkin.catalog.filter { it.slot == slot } }
    val equipped = account.equippedSkin(slot)
    var shownId by remember(slot) { mutableStateOf(equipped.id) }
    val shown = available.firstOrNull { it.id == shownId } ?: equipped
    val wearing = equipped.id == shown.id
    val owned = wearing || shown.id in account.ownedSkins || shown.variant == 0
    val affordable = account.coins >= shown.price
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("工坊商店", "余额  ${compactPoints(account.coins)} 金币", s::back)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            SkinSlot.entries.forEach { type -> Key(type.label, Modifier.weight(1f), current = slot == type) { slot = type } }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(25.dp)) {
            key(slot) {
                Column(Modifier.weight(.43f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    available.forEach { skin ->
                        val state = when {
                            skin.id == equipped.id -> "已装备"
                            skin.variant == 0 || skin.id in account.ownedSkins -> "已购"
                            else -> "${compactPoints(skin.price)} 金币"
                        }
                        Key("${skin.title}  ·  $state", Modifier.fillMaxWidth(), skin.id == shown.id) { shownId = skin.id }
                    }
                }
            }
            Column(Modifier.weight(.57f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                EquipmentPreview(slot, shown.appearance, shown.variant, Modifier.fillMaxWidth().height(84.dp))
                Caption(shown.title, emphasis = true)
                Caption(shown.detail)
                if (!owned) Caption("售价 ${points(shown.price)} 金币", muted = true)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                Caption(when {
                    wearing -> "当前${slot.label}使用「${shown.title}」。"
                    owned -> "已拥有，可随时更换。"
                    affordable -> "购买后永久保留，可在这里装备。"
                    else -> "还差 ${compactPoints(shown.price - account.coins)} 金币。售剑或每日超额进贡可赚取金币。"
                }, muted = true)
            }
            Key(when { wearing -> "已装备"; owned -> "装备"; else -> "购买" },
                current = !wearing && (owned || affordable), enabled = !wearing && (owned || affordable)) {
                if (owned) s.equipSkin(shown.id) else s.buySkin(shown.id)
            }
        }
    }
}

@Composable
internal fun CollectionPanel(s: ForgeSession, shelf: SwordShelf) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Header("藏剑架", "馆藏 ${shelf.all.size} 把", s::back)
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
                                Key(item.name, Modifier.weight(1f), current = item.id == sword.id) { s.displaySword(item.id) }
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
            }
        }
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
