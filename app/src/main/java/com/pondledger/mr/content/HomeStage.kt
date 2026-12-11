package com.pondledger.mr.content

import com.pondledger.mr.theme.ForgeSwatch
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.LocalSpatialContainerStateManager
import com.pondledger.mr.*
import com.pondledger.mr.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeStage() {
    val app = LocalContext.current.applicationContext
    val session = remember(app) { ForgeSession(app) }
    val focused by LocalSpatialContainerStateManager.current.isFocused
    var hadFocus by remember { mutableStateOf(false) }
    DisposableEffect(session) { onDispose { session.close() } }
    LaunchedEffect(focused) {
        session.setForeground(focused)
        if (focused) { hadFocus = true; session.refreshPermission() }
        else if (hadFocus) session.pause()
    }
    val g = session.game
    val account = session.account
    val shelf = remember(account.collection, account.displaySwordId) { SwordShelf(account.exhibition, account.displaySwordId) }
    val viewing = session.page == Page.SHOWCASE
    val trying = session.trySkin.takeIf { session.page == Page.SHOP }
    LaunchedEffect(session.cleanShot, focused, session.page) {
        if (session.cleanShot) {
            if (focused && (viewing || trying != null)) delay(12000)
            session.restoreBoard()
        }
    }
    val mountedSkins = remember(account.equipped, trying) {
        SkinSlot.entries.associateWith {
            if (trying != null && trying.slot != SkinSlot.HAMMER && it != SkinSlot.HAMMER) trying.variant
            else account.equippedSkin(it).variant
        }
    }
    val exhibited = remember(shelf) { shelf.items.map { it.look } }
    val ticking = session.page == Page.TABLE && g?.phase == Phase.FORGE && g.isFrenzy
    val intense = ticking || (session.page == Page.TABLE && g?.phase == Phase.DRAGON)
    LaunchedEffect(session.immersive, intense, focused) { session.soundscape(intense) }
    LaunchedEffect(session.page, focused, ticking) {
        if (!focused) return@LaunchedEffect
        if (session.page == Page.DEVICES) while (isActive) { session.refreshPermission(); delay(650) }
        if (ticking) {
            var then = SystemClock.elapsedRealtime()
            while (isActive) {
                val left = session.game?.frenzyMs ?: break
                if (left <= 0) break
                delay(FrenzyRhythm.nextTickDelay(left))
                val now = SystemClock.elapsedRealtime()
                session.tick((now - then).coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
                then = now
            }
        }
    }
    ForgeStage(
        state = ForgeSceneState(
            active = session.page == Page.TABLE && g?.phase in listOf(Phase.FORGE, Phase.MATERIAL, Phase.DRAGON),
            selected = session.selected, strikeSerial = g?.totalStrikes ?: 0,
            eyeEnabled = session.eyeEnabled, eyeInspect = session.page == Page.DEVICES, recenterSerial = session.recenterSerial,
            heat = if (g?.isFrenzy == true) 1f else (.26f + .065f * (g?.grade ?: 0)).coerceAtMost(.96f),
            materialMode = session.workshop.editing || g?.phase == Phase.MATERIAL,
            heldMaterial = if (session.workshop.editing) -1 else g?.held ?: -1,
            dragon = session.page == Page.TABLE && g?.phase == Phase.DRAGON, rune = if (g?.phase == Phase.DRAGON) g.rune else -1,
            dragonAwake = g?.dragonAwake == true, waitingForSeal = g?.waitingForSeal == true,
            precisionOn = session.page == Page.TABLE && g?.phase == Phase.FORGE, spotT = g?.spotT ?: .5f,
            panelStrikeSerial = session.panelStrikeSerial, panelPrecise = session.panelPrecise,
            assistedSwing = session.assistedSwing, forgedOre = g?.ore ?: -1,
            frenzyLeft = g?.frenzyMs ?: 0, frenzySpan = g?.frenzyDurationMs ?: 4000,
            bladeLook = g?.look, bladeStrikes = g?.strikes ?: 0,
            hasWorkpiece = !viewing && trying == null && (g?.phase == Phase.FORGE || g?.phase == Phase.RELICS),
            previewHammer = trying?.takeIf { it.slot == SkinSlot.HAMMER }?.variant ?: -1,
            cleanShot = session.cleanShot && focused && (viewing || trying != null),
            reducedEffects = session.reducedEffects, haptics = session.haptics,
            inspected = if (viewing) shelf.items.getOrNull(shelf.focus)?.look else null, viewAngle = session.viewAngle,
            temper = g?.temper ?: Temper.NONE, chain = g?.chain ?: 0, ward = g?.ward == true,
            displaySwords = exhibited, displayFocus = shelf.focus,
            workshopSkins = mountedSkins, immersive = session.immersive,
            gazeDwellPercent = g?.gazeDwellPercent ?: 100, gazeRadiusScale = g?.gazeRadiusScale ?: 1f
        ),
        workshop = session.workshop,
        tablePage = viewing || trying != null || (session.page == Page.TABLE && g?.phase in listOf(Phase.FORGE,Phase.MATERIAL,Phase.DRAGON)),
        menuKey = session.page.ordinal * 32 + (if (trying != null) 31 else if(session.page==Page.TABLE) g?.phase?.ordinal ?: 0 else 0),
        menuDistance = session.menuDistance,
        ledger = { WorkshopBoardSample(g,session.workshop.editing) },
        onRecall = session::editWorkshop, onMix = session::updateMix, onRoomRelocated = session::pause,
        onAction = session::action, onFocus = session::focus, onGrab = session::grab, onPlace = session::place,
        onDrop = session::drop, onEyeReport = session::tracking, onStrike = session::strike, onSpotLock = session::lockSpot
    ) { PicoTheme { ForgePanel(session, shelf) } }
}

@Composable
private fun CopyLine(text: String, heading: Boolean = false, accent: Boolean = false) {
    Text(text, style = if (heading) PicoTheme.typography.titleMedium.copy(fontSize = 31.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
        else PicoTheme.typography.bodyMedium.copy(fontSize = 19.sp, lineHeight = 28.sp),
        color = if (accent) ForgeSwatch.MenuGold.color else if (heading) ForgeSwatch.MenuCream.color else ForgeSwatch.MenuMuted.color)
}

@Composable
private fun Action(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Button(onClick = onClick, colors = ButtonDefaults.buttonColors(
        containerColor = if (primary) ForgeSwatch.MenuGold.color else ForgeSwatch.MenuButton.color,
        contentColor = if (primary) ForgeSwatch.MenuDark.color else ForgeSwatch.MenuCream.color)) { Text(label) }
}

@Composable
private fun ForgePanel(s: ForgeSession, shelf: SwordShelf) {
    // A physical instrument attached to the Mixed Stage has its own opaque face for room-independent contrast.
    val shape = RoundedCornerShape(26.dp)
    Box(Modifier.fillMaxSize().clip(shape).background(ForgeSwatch.MenuCharcoal.color)) {
        if (s.page == Page.HOME) {
            Image(painterResource(R.drawable.ember_cover), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                listOf(ForgeSwatch.MenuDark.color.copy(alpha = .98f), ForgeSwatch.MenuDark.color.copy(alpha = .81f), Color.Transparent))))
            Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("余烬工坊", color = ForgeSwatch.MenuCream.color, style = PicoTheme.typography.displayMedium.copy(
                        fontSize = 47.sp, lineHeight = 57.sp, fontWeight = FontWeight.Bold))
                    Column(Modifier.weight(1f)) {
                        CopyLine("${s.account.guild.title}   ·   ${compactPoints(s.account.coins)} 金币", accent = true)
                        if (s.record.signum() > 0) CopyLine("最高剑值  ${compactPoints(s.record)}")
                    }
                    Action("锤子皮肤商店", true, s::openHammerShop)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyLine("契约存档")
                    s.slots.forEachIndexed { slot, save ->
                        Action(slotLabel(slot, save), s.activeSlot == slot) { s.switchSlot(slot) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (s.canContinue) Action("继续契约", true, s::resume)
                        Action("三日短约", !s.canContinue) { s.start(3) }
                        Action("七夜巡炉") { s.start(7) }
                        Action("二十四日长约") { s.start(24) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Action("藏剑架") { s.details(Page.COLLECTION) }
                        Action("遗物传承 · ${s.account.selectedRelics.sum()}/5") { s.details(Page.INHERIT) }
                        Action("工会 · ${s.account.guild.stamps} 枚印章") { s.details(Page.GUILD) }
                        Action("成就册") { s.details(Page.ACHIEVEMENTS) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Action("布置工坊", onClick = s::editWorkshop)
                        Action(if(s.eyeEnabled)"检查眼动" else "启用眼动") {
                            s.details(Page.DEVICES)
                            if(!s.eyeEnabled)s.toggleEye()
                        }
                        Action("操作指南") { s.details(Page.GUIDE) }
                        Action("设备与定位") { s.details(Page.DEVICES) }
                    }
                }
            }
        } else if (s.page == Page.WORKSHOP) {
            WorkshopEditorPanel(s)
        } else if (s.page == Page.SHOP) {
            ShopPanel(s)
        } else if (s.page == Page.COLLECTION) {
            CollectionPanel(s, shelf)
        } else if (s.page == Page.SHOWCASE) {
            ShowcasePanel(s, shelf)
        } else if (s.page == Page.GUILD) {
            GuildPanel(s)
        } else if (s.page == Page.INHERIT) {
            InheritancePanel(s)
        } else if (s.page == Page.ACHIEVEMENTS) {
            AchievementPanel(s)
        } else if (s.page == Page.TABLE && s.game != null) {
            Box(Modifier.fillMaxSize().padding(24.dp)) { ForgeTablePanel(s, s.game!!) }
        } else {
            Column(Modifier.fillMaxSize().padding(25.dp), verticalArrangement = Arrangement.SpaceBetween) {
                when (s.page) {
                    Page.DEVICES -> {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.SpaceBetween) {
                            CopyLine("设备与定位",true)
                            Action(s.menuDistanceLabel,onClick=s::cycleMenuDistance)
                        }
                        EyeDeviceReadout(s)
                        CopyLine(s.workshop.roomStatus)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action(if (s.eyeEnabled) "关闭眼动" else if (s.wantsEye) "请求眼动权限" else "启用眼动", !s.eyeEnabled, s::toggleEye)
                            Action(if (s.assistedSwing) "辅助落锤 · 开" else "辅助落锤 · 关", onClick = s::toggleAssistedSwing)
                            Action(if (s.haptics) "手柄振动 · 开" else "手柄振动 · 关", onClick = s::toggleHaptics)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action(if (s.sound) "音效 · 开" else "音效 · 关", onClick = s::toggleSound)
                            Action(if (s.music) "配乐 · 开" else "配乐 · 关", onClick = s::toggleMusic)
                            Action(if (s.reducedEffects) "特效 · 柔和" else "特效 · 炫彩", onClick = s::toggleEffects)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action(if (s.immersive) "切回 MR 透视" else "进入沉浸工坊", onClick = s::toggleImmersive)
                            Action("整坊移到面前", onClick = s::recenter)
                            if (s.workshop.reference != null) Action("找回房间", onClick = s.workshop::restore)
                            Action("返回", onClick = s::back)
                        }
                    }
                    Page.GUIDE -> {
                        CopyLine("操作指南", true)
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CopyLine("取料　手柄或裸手可以指向矿石。开启眼动后，看稳一块矿石，等青色注视环合拢，再握住手柄握键或用拇指与食指捏合，移至铁砧松开。")
                            CopyLine("落锤　上砧时是一块未成形的剑胚。把手中短锤抬起约十厘米，用银色锤面敲下。第一锤打出剑型，继续锻打会逐步显出刃面、纹饰和装具。")
                            CopyLine("精准　锤面直接敲中光环，或看稳光环后敲中剑身，都能获得精准加成。")
                            CopyLine("换手　用另一只手握住握键或持续捏合约半秒，锤柄会交到那只手。")
                            CopyLine("坐姿远距　可在设备页打开「辅助落锤」，再指向铁砧扣扳机或捏合，让辅助锤落下。")
                            CopyLine("火候　取矿前可调文火、平锻或烈火。七夜巡炉每天更换炉况，长约从第四天起加入轮换。每天第一把剑上砧前可以接加急单。")
                            CopyLine("连击　连续精准每两锤提高大成功机会，每三锤额外蓄能。平时耗费四格可淬印一次，潮汐挡一次损伤或损毁，赤日提高剑值但增添损伤风险。")
                            CopyLine("遗物共鸣　同时拥有一对遗物，会自动激活额外效果。选遗物时会提示本次可激活的组合，在遗物册里能查到全部搭配。")
                            CopyLine("营业　进贡计入每日目标，整把出售换金币，换遗物为本局增加能力，收藏会留下剑名、外观和锻造记录。可在藏剑架放大鉴赏，置顶六把。")
                            CopyLine("金币　卖剑可得全部剑值，灯市另有加价。敲钟时超额部分按 70% 兑换金币，极光日按 85% 结算。点锤子商店可购买装备。")
                            CopyLine("工会　按日完贡、交付加急单各得一枚印章，击败守印巨龙再得三枚。研习的技艺从下一份新契约生效，三个存档共享。")
                            CopyLine("传承　主菜单或暂停页可挑选最多五层已获得的遗物，下份契约开炉时带入。")
                            CopyLine("入神　满十格后下一锤开启保护。保护期间剑不会损伤或碎裂。每日委托可以和进贡一起完成。", accent = true)
                            CopyLine("高价剑　升值跨过当日贡额的 8 倍后，超出部分按四分之一计；跨过 64 倍后按十六分之一计。已经积累的剑值保留。")
                            CopyLine("长约后期　第七日起目标逐日提高。入神中高价剑的涨幅会逐日收紧，反复入神的收益也会逐渐递减。锻造面板会显示下一锤的预期剑值。")
                            CopyLine("布置　抓住家具的发光把手，移动、转腕、松开。双手同时长捏或双手柄同时握紧 1.5 秒，可把布置面板叫到面前。")
                        }
                        Action("返回", onClick = s::back)
                    }
                    Page.BOOK -> {
                        val run = s.game
                        val active = RelicBond.entries.filter { run != null && it.active(run) }
                        CopyLine("遗物册    ·    共鸣 ${active.size} / ${RelicBond.entries.size}", true)
                        val relics = Relic.entries.filter { (s.game?.count(it) ?: 0) > 0 }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            if (relics.isEmpty()) CopyLine("开炉时可挑选第一件遗物。")
                            active.forEach { CopyLine("已共鸣 · ${it.title}    ${it.effect}", accent = true) }
                            relics.forEach { CopyLine("${it.title} ×${s.game?.count(it)}　${it.text}") }
                            s.game?.tickets?.takeIf { it.sum() > 0 }?.let { CopyLine("幽商签　维持 +${it[0]}　成功 +${it[1]}　大成功 +${it[2]}", accent = true) }
                            if (active.size < RelicBond.entries.size) CopyLine("尚未共鸣", accent = true)
                            RelicBond.entries.filterNot { it in active }.forEach {
                                CopyLine("${it.title}   ·   ${it.a.title}和${it.b.title}　${it.effect}")
                            }
                        }
                        Action("返回", onClick = s::back)
                    }
                    Page.REPLACE -> {
                        CopyLine("重新签约？", true)
                        CopyLine("新契约会替换存档 ${s.activeSlot + 1} 第 ${s.game?.day} 日的进度，金币、藏剑与外观会保留。")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Action("保留存档", true, s::back); Action("开始新契约", onClick = s::confirmStart)
                        }
                    }
                    else -> {
                        CopyLine("炉火暂歇", true)
                        CopyLine("第 ${s.game?.day} 日　·　进度已保存", accent = true)
                        CopyLine(s.workshop.roomStatus)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Action("继续", true, s::resume); Action("遗物册") { s.details(Page.BOOK) }
                            Action("工会研习") { s.details(Page.GUILD) }
                            Action("设备与定位") { s.details(Page.DEVICES) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Action("锤子皮肤商店", true, s::openHammerShop)
                            Action("藏剑架") { s.details(Page.COLLECTION) }
                            Action("遗物传承") { s.details(Page.INHERIT) }
                            Action("成就册") { s.details(Page.ACHIEVEMENTS) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Action("布置工坊", onClick = s::editWorkshop)
                            Action("操作指南") { s.details(Page.GUIDE) }; Action("回主菜单", onClick = s::home)
                        }
                    }
                }
            }
        }
    }
}
