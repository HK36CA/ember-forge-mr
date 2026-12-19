package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val layers = listOf("刃色", "金饰", "辉光")
private val fires = listOf("第一火", "第二火", "第三火")
private val positions = listOf("左端", "偏左", "中央", "偏右", "右端")

private fun inkAt(code: Int, stage: Int) = SealInk.entries[code / when(stage) {
    0 -> 9
    1 -> 3
    else -> 1
} % 3]

private fun SealInk.tint(stage: Int): Color {
    val rgb = SwordSeals.color(ordinal, stage)
    return Color(red = rgb ushr 16 and 255, green = rgb ushr 8 and 255, blue = rgb and 255)
}

/** The book is a view of one museum piece. A pinned recipe is a hint only, never an automatic choice. */
@Composable
internal fun SealPanel(s: ForgeSession) {
    val r = s.seal ?: return
    val sword = s.sealSword ?: return
    val picking = r.step == SealStep.CHOOSE
    val first = picking && r.stage == 0
    val playing = r.step == SealStep.PLAY
    var book by remember(sword.id, first) { mutableStateOf(false) }
    var goal by remember(sword.id) { mutableIntStateOf(-1) }
    val leaving = s.confirmLeaveSeal
    SkyPanel {
        KeyRow {
            SparkMark()
            val title = when {
                leaving -> "放弃本次刻铭？"
                book -> "铭谱   ·   本剑 ${sword.seals.count} / 27"
                s.sealPaused -> "刻铭已暂停"
                r.step == SealStep.FINISH -> "落款前鉴赏"
                r.step == SealStep.RETRY -> "再试一火"
                else -> "回炉刻铭"
            }
            StarText(title, 26, lanternGold, true)
            Box(Modifier.weight(1f)) { StarText(sword.name, 17, quietBlue) }
            if (!leaving) {
                if (first && !book) Key("铭谱  ${sword.seals.count}/27") { book = true }
                HelpButton(s, if (book) "seal_book" else null)
                when {
                    book -> Key("回到选色", current = true) { book = false }
                    first -> Key("回藏剑架", click = s::leaveSeal)
                    playing && !s.sealPaused -> Key("暂停", click = s::pauseSeal)
                    else -> Key("放弃本次", click = s::askLeaveSeal)
                }
            }
        }
        when {
            leaving -> {
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    SealBlade(s.sealPreview ?: sword.showLook, lanternGold, Modifier.width(340.dp).weight(1f))
                    StarText("离开将放弃本次进度。原剑、铭号和最佳成绩都保留。", 18, warmWhite, true)
                    Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Key("确认放弃", click = s::leaveSeal)
                        Key("留下继续", current = true, click = s::cancelLeaveSeal)
                    }
                }
            }
            book -> SealBook(sword, s::wearSeal) { code ->
                goal = code
                book = false
            }
            picking -> SealChoices(r, sword, goal) { ink ->
                if (goal >= 0 && ink != inkAt(goal, r.stage)) goal = -1
                s.pickInk(ink)
            }
            playing -> SealPlay(s, r, s.sealPreview ?: sword.showLook)
            else -> SealReview(s, r, sword)
        }
    }
}

/** Each miniature draws the real blade mesh in the proposed finish. Ink also lights the halo
 * so that the trim and glow choices are distinguishable even on forms with small fittings. */
@Composable
private fun SealBlade(look: BladeLook, tint: Color, modifier: Modifier) {
    BladePreview(look, modifier.drawBehind {
        val radius = minOf(size.width * .48f, size.height * .67f)
        if (radius <= 0f) return@drawBehind
        drawCircle(Brush.radialGradient(listOf(tint.copy(.34f), tint.copy(0f)), center, radius), radius)
        val rim = minOf(radius * .75f, size.height * .45f)
        val line = 1.dp.toPx()
        drawCircle(tint.copy(.34f), rim * .92f, style = Stroke(line))
        for (i in 0 until 24) {
            val a = Math.PI * i / 12
            val d = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
            drawLine(tint.copy(.66f), center + d * rim, center + d * (rim + line * if (i % 3 == 0) 5 else 2), line)
        }
    })
}

/** Four successive blows, each on its own five-position rail viewed from the player's side. */
@Composable
private fun SealRoute(ink: SealInk, stage: Int, cursor: Int = -1) {
    val accent = ink.tint(stage)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ink.path.forEachIndexed { index, lane ->
            val next = cursor == index
            val tone = when {
                next -> lanternGold
                index < cursor -> quietBlue
                else -> lerp(accent, warmWhite, .55f)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(22.dp)) {
                    val unit = 1.dp.toPx()
                    val gap = (size.width - 15 * unit).coerceAtLeast(0f) / 4
                    fun station(i: Int) = Offset(center.x + gap * (i - 2), center.y)
                    drawLine(tone.copy(.42f), station(0), station(4), unit)
                    repeat(5) { drawCircle(tone.copy(.8f), 1.6f * unit, station(it)) }
                    drawCircle(if (next) lanternGold else accent, 4.6f * unit, station(lane))
                    drawCircle(if (next) warmWhite else tone, if (next) 7 * unit else 4.7f * unit,
                        station(lane), style = Stroke(1.4f * unit))
                }
                StarText(positions[lane], if (next) 18 else 16, tone, next)
            }
        }
    }
}

@Composable
private fun ColumnScope.SealChoices(r: SealRun, sword: CollectedSword, goal: Int, pick: (SealInk) -> Unit) {
    KeyRow {
        StarText("${fires[r.stage]}   ·   ${layers[r.stage]}", 22, lanternGold, true)
        StarText("选色后敲亮圈，4 锤至少命中 ${r.need} 次圆心", 17, warmWhite)
        Spacer(Modifier.weight(1f))
        if (goal >= 0) StarText("照谱   ${SwordSeals.title(goal)}", 18, seaGlass, true)
        else StarText("累计精准   ${r.total} / 12", 17, seaGlass, true)
    }
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        SealInk.entries.forEach { ink ->
            val plan = r.choose(ink)
            val pinned = goal >= 0 && inkAt(goal, r.stage) == ink
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SealBlade(SwordSeals.preview(sword.look, plan.code, r.stage + 1), ink.tint(r.stage),
                    Modifier.fillMaxWidth().weight(1f))
                SealRoute(ink, r.stage)
                val label = when {
                    r.stage == 2 -> "${ink.title}   ·   ${SwordSeals.title(plan.code)}"
                    pinned -> "按谱   ·   ${ink.title}"
                    else -> ink.title
                }
                Key(label, Modifier.fillMaxWidth(), current = pinned) { pick(ink) }
            }
        }
    }
    val tip = when {
        r.stage == 0 -> "三火定刃色、金饰和辉光。12 锤全精准得金印，不耗矿石，不改剑值。"
        r.stage == 1 -> "刃色  ${r.inks[0].title}   ·   金饰可选同色，失手只需重选本火。"
        else -> "刃色  ${r.inks[0].title}   ·   金饰  ${r.inks[1].title}   ·   选好辉光，打完最后四锤再落款。"
    }
    StarText(tip, 17, quietBlue)
}

@Composable
private fun ColumnScope.SealBook(sword: CollectedSword, wear: (Int) -> Unit, follow: (Int) -> Unit) {
    val seals = sword.seals
    var page by remember(sword.id) { mutableIntStateOf(seals.active.coerceAtLeast(0) / 3) }
    KeyRow {
        StarText("当前   ${SwordSeals.title(seals.active)}", 19, seaGlass, true)
        Spacer(Modifier.weight(1f))
        Key("上一页") { page = (page + 8) % 9 }
        StarText("${page + 1} / 9", 17, warmWhite, true)
        Key("下一页") { page = (page + 1) % 9 }
        Key("恢复原貌", enabled = seals.active >= 0) { wear(-1) }
    }
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        repeat(3) { i ->
            val code = page * 3 + i
            val best = seals.best(code)
            val active = seals.active == code
            Column(Modifier.fillMaxHeight().weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StarText(SwordSeals.title(code), 21, lanternGold, true)
                    when {
                        best == 12 -> StarText("金印 12/12", 16, lanternGold, true)
                        best < 0 -> StarText("未落款", 16, quietBlue)
                        else -> StarText("最佳 $best/12", 16, seaGlass)
                    }
                }
                SealBlade(SwordSeals.preview(sword.look, code, master = best == 12), inkAt(code, 2).tint(2),
                    Modifier.fillMaxWidth().weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(3) { stage ->
                        val ink = inkAt(code, stage)
                        StarText(ink.title, 17, lerp(ink.tint(stage), warmWhite, .51f), true)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Key("照谱刻铭", Modifier.weight(1f)) { follow(code) }
                    if (best >= 0) Key(if (active) "使用中" else "换上此铭", Modifier.weight(1f),
                        current = active, enabled = !active) { wear(code) }
                }
            }
        }
    }
    StarText("照谱会逐火提示选色。12 锤全精准得金印，每款只记最佳。换装立即生效。", 16, quietBlue)
}

@Composable
private fun ColumnScope.SealPlay(s: ForgeSession, r: SealRun, look: BladeLook) {
    val last = r.last
    val fault = last?.fault
    val ink = r.inks[r.stage]
    val warning = s.rig.warning(s.twinHammers)
    val input = when {
        s.sealPaused -> "抬锤后再继续"
        warning.isNotBlank() -> warning
        s.spotLocked -> "注视已锁定"
        last?.eye == true -> "上锤有注视"
        else -> last?.label ?: "手柄、裸手或追踪器"
    }
    KeyRow {
        StarText("${fires[r.stage]}   ·   ${layers[r.stage]}   ${ink.title}", 21, lanternGold, true)
        Spacer(Modifier.weight(1f))
        StarText(input, 17, if (warning.isBlank()) seaGlass else bronze, true)
        StarText("已敲 ${r.hits} / 4", 18, warmWhite, true)
    }
    KilnProgress(r.hits, 4)
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(.44f).fillMaxHeight()) {
            SealBlade(look, ink.tint(r.stage), Modifier.fillMaxWidth().weight(1f))
            SealRoute(ink, r.stage, r.hits)
        }
        Column(Modifier.weight(.56f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
            StarText("下一锤   ·   ${positions[r.lane]}", 27, lanternGold, true)
            StarText("圆心 ${r.centers} 次  ·  目标 ${r.need} 次  ·  连中 ${r.chain}", 18, warmWhite, true)
            val feedback = when {
                fault != null -> "${fault.short}   ·   本锤未计入"
                last == null -> "抬起锤面，对准剑上亮圈"
                last.center -> "精准   ·   ${last.offset()}"
                else -> "上一锤偏移  ·  ${last.offset()}"
            }
            StarText(feedback, 18, if (fault != null) bronze else seaGlass, true)
            val tip = when {
                s.sealPaused -> "继续会接着打当前锤。重选只清除本火成绩。"
                fault != null -> fault.tip
                last != null && !last.center -> "朝偏移的反方向微调。抬起锤面，轻敲新亮圈。"
                else -> "锤面向下，抬起一掌再轻敲。注视只作提示，此处停用辅助落锤。"
            }
            StarText(tip, 17, quietBlue, lines = 2)
        }
    }
    KeyRow {
        StarText("累计精准 ${r.total} / 12   ·   重选只清除本火成绩", 17, seaGlass, true)
        Spacer(Modifier.weight(1f))
        Key("重选本火", click = s::restrikeSeal)
        if (s.sealPaused) Key("继续", current = true, click = s::resumeSeal)
    }
}

@Composable
private fun ColumnScope.SealReview(s: ForgeSession, r: SealRun, sword: CollectedSword) {
    val done = r.step == SealStep.FINISH
    val ink = r.inks[r.stage]
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
        Column(Modifier.weight(.45f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            SealBlade(s.sealPreview ?: sword.showLook, ink.tint(r.stage), Modifier.fillMaxWidth().weight(1f))
            StarText(r.inks.mapIndexed { i, selected -> layers[i] + " " + selected.title }.joinToString("   "),
                17, warmWhite, true)
        }
        Column(Modifier.weight(.55f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
            if (done) {
                val best = sword.seals.best(r.code)
                StarText(SwordSeals.title(r.code), 32, lanternGold, true)
                StarText("${r.rank}   ·   精准 ${r.total} / 12", 23, if (r.total == 12) lanternGold else seaGlass, true)
                StarText(when {
                    best == 12 -> "此铭已有金印，保留最佳 12 / 12。"
                    r.total == 12 -> "12 锤全精准！落款后在剑脊留下金印。"
                    best < 0 -> "首次获得此铭，落款后收入铭谱。"
                    r.total > best -> "超过原纪录 $best / 12，落款后保存。"
                    else -> "换上此铭，保留最佳 $best / 12。"
                }, 18, warmWhite, true, 2)
                val goal = if (maxOf(best, r.total) == 12) "金印随此铭保留。" else "12 锤全精准可得金印。"
                StarText(goal + "铭谱可恢复原貌。", 17, quietBlue, lines = 2)
            } else {
                StarText("${fires[r.stage]}   ·   还差 ${r.need - r.centers} 次精准", 25, lanternGold, true)
                StarText("本火命中圆心 ${r.centers} 次   ·   目标 ${r.need} 次", 18, warmWhite, true)
                r.last?.let { StarText("最后一锤   ·   ${it.offset()}", 18, seaGlass) }
                StarText(if (r.stage == 0) "重选一条锤路，再轻敲 4 次。原剑不会受损。"
                    else "前面的锤印已经保留。重选这一火，再敲 4 次。", 17, quietBlue, lines = 2)
            }
        }
    }
    KeyRow {
        StarText(if (done) "重选本火只会重打辉光。" else "可重复试打，不扣矿石或金币。", 17, quietBlue)
        Spacer(Modifier.weight(1f))
        Key("重选本火", current = !done, click = s::restrikeSeal)
        if (done) Key("确认落款", current = true, click = s::signSeal)
    }
}

@Composable
internal fun SealSign(s: ForgeSession) {
    val r = s.seal?.takeIf { it.step == SealStep.PLAY && !s.sealPaused } ?: return
    val last = r.last
    val fault = last?.fault
    val status = when {
        fault != null -> fault.short
        s.spotLocked -> "注视已锁定"
        last == null -> "抬锤轻敲"
        last.center -> "精准   ·   连中 ${r.chain}"
        else -> last.offset()
    }
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(ForgeSwatch.FrenzyInk.color.copy(.93f))
        .padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            StarText("下一锤   ·   ${positions[r.lane]}", 23, lanternGold, true)
            StarText("${fires[r.stage]}   ${r.hits + 1} / 4", 21, warmWhite, true)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            StarText(status, 17, if (fault != null) bronze else seaGlass, true)
            StarText("圆心 ${r.centers} 次  ·  需 ${r.need} 次", 17, warmWhite, true)
        }
    }
}
