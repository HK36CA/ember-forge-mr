package com.pondledger.mr

import kotlin.math.max
import java.math.BigInteger
import kotlin.math.roundToLong
import kotlin.random.Random

enum class Phase { GIFT, MATERIAL, FORGE, RELICS, DUSK, WON, LOST, DRAGON, FREED }
enum class BladeStage(val title: String, val dye: Float) {
    BLANK("待锻剑胚", 0f), SHAPED("初成剑形", 0f), EDGED("刃线显现", .05f),
    FULLER("压出剑槽", .16f), PATTERNED("纹饰显现", .36f),
    FITTED("装上剑柄", .65f), FINISHED("精饰完成", 1f);

    companion object {
        fun fromStrikes(strikes: Int): BladeStage = entries[strikes.coerceIn(0, entries.lastIndex)]
    }
}

enum class Ore(val title: String, val detail: String) {
    IRON("磁铁矿", "组织致密，损毁权重减半。"),
    SILVER("星银矿", "起始贡值增加 35%。"),
    CRYSTAL("龙晶矿", "大成功权重翻倍，也更容易损毁。")
}
enum class Mark(val title: String) {
    BREAK("损毁"), DENT("损伤"), HOLD("维持"), RISE("成功"), BLOOM("大成功")
}

enum class Relic(val title: String, val text: String, val limit: Int = Int.MAX_VALUE, val needsEyes: Boolean = false) {
    SCALE("琉璃龙鳞", "降低损毁权重。与余烬珠同持时，损伤会额外充能。"),
    COAL("余烬珠", "每把剑首锤多充 2 格入神。"),
    BELL("铜风铃", "维持时，下次升值多升一级。"),
    INK("夜金墨", "提高大成功权重。入神时效果翻倍。"),
    TOLL("贡台银印", "每把进贡的剑获得 18% 额外贡值。"),
    MOTH("煤羽蛾", "损伤时收集火种，下次升值多升一级。"),
    GLASS("赤沙漏", "每层延长入神一秒。"),
    RING("折光指环", "提高成功权重；每层再增加新胚价值。"),
    LENS("凝光镜", "每层缩短 15% 的矿石与剑身标记注视锁定时间，最多三层。", 3, true),
    RULER("星孔尺", "每层扩大 12% 的矿石与剑身标记眼动识别半径，最多三层。", 3, true),
    PUPIL("观火瞳", "眼动锁定剑身标记后亲手落锤，每层额外充能一格，最多三层。", 3, true),
    SALT("淬火盐", "损伤时每层多保留 5% 原剑值，最多三层。", 3),
    ECHO("回音砧钉", "每把剑第三次落锤时，每层额外充能一格，最多三层。", 3),
    SUNSTONE("日珀", "每层让赤日金印再增加 5% 剑值。", 3),
    PURSE("行商钱匣", "整剑出售时，每层额外结算 6% 金币。", 3),
    CHIME("风吟铃", "每三次连续精准，每层为下一次升值积攒一枚火种。", 3),
    ASTROLABE("观星盘", "入神中目光锁靶后亲手精准击中，每层给这次大成功增加 5 签。", 3, true)
}

data class Lot(val weights: List<Int>) {
    fun percent(mark: Mark) = (weights[mark.ordinal] * 100.0 / weights.sum()).roundToLong().toInt()
    fun draw(roll: Int): Mark {
        var pick = roll % weights.sum()
        for (mark in Mark.entries) {
            pick -= weights[mark.ordinal]
            if (pick < 0) return mark
        }
        return Mark.RISE
    }
}

/** All amounts are fictional tribute points. The saved generator state makes a resumed strike deterministic. */
data class ForgeGame(
    val days: Int, val rng: Long, val phase: Phase = Phase.GIFT,
    val day: Int = 1, val blanks: Int = 3, val tribute: BigInteger = BigInteger.ZERO, val anger: Int = 0,
    val grade: Int = 0, val value: BigInteger = 6.toBigInteger(), val charge: Int = 0, val frenzyMs: Int = 0,
    val dents: Int = 0, val bonus: Int = 0, val strikes: Int = 0, val totalStrikes: Int = 0,
    val relics: List<Int> = List(Relic.entries.size) { 0 }, val shelf: List<Int> = listOf(0,1,2),
    val best: BigInteger = BigInteger.ZERO, val lifetime: BigInteger = BigInteger.ZERO, val last: String = "先挑选一件开炉赠礼。",
    val dragonHp: Int = 0, val shields: Int = 3, val rune: Int = 0, val endless: Boolean = false,
    val ore: Int = 0, val held: Int = -1,
    val tickets: List<Int> = listOf(0,0,0), val lastTradeDay: Int = 0,
    val spotLane: Int = 2, val precisionHits: Int = 0,
    val bladePrecisionHits: Int = 0, val commissionPaidDay: Int = 0,
    val commissionsCompleted: Int = 0, val commissionEarnings: BigInteger = BigInteger.ZERO,
    val look: BladeLook = BladeLook(rng), val hammerVariant: Int = 0,
    val grandfatheredQuota: BigInteger? = null,
    val method: ForgeMethod = ForgeMethod.CLASSIC,
    val temper: Temper = Temper.NONE, val ward: Boolean = false,
    val chain: Int = 0, val longestChain: Int = 0, val eyesOnSteel: Int = 0,
    val frenzyCount: Int = 0, val frenzyPrecision: Int = 0,
    val express: Boolean = false, val rushOrders: Int = 0, val clearDays: Int = 0,
    val lastRefreshDay: Int = 0, val echoRune: Int = -1, val sealChain: Int = 0,
    val studies: List<Int> = List(CraftStudy.entries.size) { 0 }
) {
    companion object {
        private val longTributes = listOf(20, 34, 58, 98, 167, 284, 483, 821, 1396, 2373, 4035, 6860, 11662, 19827, 33709, 57309, 97432, 165647, 281619, 478786, 813994, 1383888, 2352775, 4000000).map { it.toBigInteger() }
        fun start(days: Int, seed: Long = Random.nextLong(), inherited: List<Int> = emptyList(), hammerVariant: Int = 0): ForgeGame {
            var budget = 5
            val inventory = List(Relic.entries.size) { i ->
                val count = (inherited.getOrNull(i) ?: 0).coerceIn(0, minOf(budget, Relic.entries[i].limit))
                budget -= count
                count
            }
            return ForgeGame(days = if (days == 24 || days == 7) days else 3, rng = seed, relics = inventory,
                hammerVariant = hammerVariant.coerceIn(0,8)).newShelf()
        }
    }
    internal val baselineQuota: BigInteger get() {
        if (days == 3) return listOf(22,32,46)[(day-1).coerceIn(0,2)].toBigInteger()
        if (days == 7) return listOf(28,52,96,185,350,675,1350)[(day-1).coerceIn(0,6)].toBigInteger()
        if (day <= 24) return longTributes[(day-1).coerceAtLeast(0)]
        val n = day - 24
        val divisor = BigInteger.TEN.pow(n)
        return (longTributes.last() * 13.toBigInteger().pow(n) + divisor.shiftRight(1)) / divisor
    }
    val quota: BigInteger get() {
        grandfatheredQuota?.let { return it }
        if (days != 24 || day <= 6) return baselineQuota
        // From day 7 through 24, dragon demand ramps independently of raw ore: ×1 → ×7.
        val step = (day - 6).coerceIn(0,18)
        return baselineQuota.percent(324 + 6 * step * step,324)
    }
    val surplusPayout: BigInteger get() = (tribute - quota).max(BigInteger.ZERO) * surplusPercent.toBigInteger() / 100.toBigInteger()
    val bellStamps: Int get() = (if (tribute >= quota) 1 else 0) + (if (express && commissionPaid) 1 else 0)
    val bladeStage get() = BladeStage.fromStrikes(strikes)
    val swordName get() = if (bladeStage == BladeStage.BLANK) "剑胚"
        else listOf("灰铁", "赤铜", "流银", "星辉", "龙纹")[(grade / 3).coerceIn(0, 4)] + look.formName
    val isFrenzy get() = frenzyMs > 0
    val frenzyDurationMs get() = 4_000 + 1_000 * count(Relic.GLASS) + 300 * studies[CraftStudy.CLOCK.ordinal] +
        if (tide == ForgeTide.AURORA) 1_000 else 0
    val spotT get() = spotLane.coerceIn(0, 4) / 4f
    val commission get() = Commission.forDay(day, quota, express, tide == ForgeTide.ENVOY)
    val commissionPaid get() = commissionPaidDay == day
    val commissionReady get() = phase == Phase.FORGE && !commissionPaid &&
            commission.accepts(ore, grade, bladePrecisionHits)
    val commissionBonusNow get() = if (commissionReady) commission.reward else BigInteger.ZERO
    val totalOfferValue get() = offerValue + commissionBonusNow
    val merchantHere get() = (day % 4 == 0 || (days == 3 && day == 3) || tide == ForgeTide.MARKET) && lastTradeDay < day
    val merchantSlot get() = (day / 4) % 3
    val merchantMark get() = listOf(Mark.HOLD, Mark.RISE, Mark.BLOOM)[merchantSlot]
    val lot: Lot get() {
        val pressure = (strikes / 2 + dents * 2).coerceAtMost(19)
        val risk = max(1, 2 + pressure - count(Relic.SCALE) * 3)
        val hazard = when (ore) { 0 -> max(1, risk / 2); 2 -> risk + 5; else -> risk }
        val frenzyProtected = noLoss
        val steady = method == ForgeMethod.STEADY
        val bright = method == ForgeMethod.BRIGHT
        val breakWeight = when { steady -> max(1,hazard / 2); bright -> hazard + 3; else -> hazard }
        val dentWeight = 10 + pressure + (if (hammerVariant % 3 == 2) 3 else 0) -
            (if (hammerVariant / 3 == 2) 2 else 0) + (if (temper == Temper.SUN) 3 else 0) +
            (if (tide == ForgeTide.GALE) 4 else 0) + when { steady -> -5; bright -> 4; else -> 0 }
        val blooms = (7 + count(Relic.INK) * (if (frenzyProtected) 8 else 4)) * (if (ore == 2) 2 else 1) +
            tickets[2] + (if (hammerVariant % 3 == 2) 3 else 0) + (if (tide == ForgeTide.GALE) 6 else 0)
        return Lot(listOf(
            if (frenzyProtected || strikes == 0) 0 else breakWeight,
            if (frenzyProtected) 0 else dentWeight,
            18 + tickets[0], 45 + count(Relic.RING) * 5 + tickets[1],
            when { steady -> max(1,blooms / 2); bright -> blooms + 8; else -> blooms }
        ))
    }
    fun count(relic: Relic) = relics[relic.ordinal]
    val gazeDwellPercent get() = 100 - 15 * count(Relic.LENS)
    val gazeRadiusScale get() = 1f + .12f * count(Relic.RULER)
    val dentRetention get() = 75 + 5 * count(Relic.SALT)
    fun strikeLot(precise: Boolean, eyeHammer: Boolean = false): Lot {
        val base = lot
        // Integer tickets keep the relative destruction weight exactly halved, even with a single ticket.
        if (!precise) return base
        val star = if (noLoss && eyeHammer) 5 * (count(Relic.ASTROLABE) + if (RelicBond.STARS.active(this)) 1 else 0) else 0
        return Lot(base.weights.mapIndexed { i, w ->
            when (i) {
                Mark.BREAK.ordinal -> w
                Mark.BLOOM.ordinal -> (w + star + successiveBonus) * 2
                else -> w * 2
            }
        })
    }
    fun projectedValue(mark: Mark, precise: Boolean): BigInteger = when (mark) {
        Mark.BREAK -> BigInteger.ZERO
        Mark.DENT -> value.percent(dentRetention).max(BigInteger.ONE)
        Mark.HOLD -> value
        Mark.RISE, Mark.BLOOM -> {
            val charges = bonus.coerceIn(0,8)
            val weight = if (mark == Mark.BLOOM) 350 else 150
            var numerator = weight.toBigInteger() * 123.toBigInteger().pow(charges)
            var divisor = 100.toBigInteger().pow(charges + 1)
            if (precise) { numerator *= 125.toBigInteger(); divisor *= 100.toBigInteger() }
            if (precise && hammerVariant % 3 == 1) { numerator *= 112.toBigInteger(); divisor *= 100.toBigInteger() }
            if (hammerVariant / 3 == 1) { numerator *= 106.toBigInteger(); divisor *= 100.toBigInteger() }
            // Beyond 8 and 64 daily quotas, growth slows without deleting accumulated value.
            // Cross the first threshold on this strike before the premium is tempered.
            var gain = (value * (numerator - divisor) + divisor.shiftRight(1)) / divisor
            if (days == 24 && day > 6 && noLoss) {
                // Early gains on an under-valued sword stay intact; late contract frenzy
                // gradually tempers the portion above one third of today's target.
                val protectedGain = gain.min((quota / 3.toBigInteger() - value).max(BigInteger.ZERO))
                val previousFrenzies = if (isFrenzy) frenzyCount - 1 else frenzyCount
                val repeatPenalty = 8 * previousFrenzies.coerceIn(0,4)
                val factor = 100 - (day - 6).coerceIn(0,18) * 2 - repeatPenalty
                gain = protectedGain + (gain - protectedGain).percent(factor)
            }
            val knee = quota * 8.toBigInteger()
            val upper = knee * 8.toBigInteger()
            val ordinary = gain.min((knee - value).max(BigInteger.ZERO))
            val midGain = gain - ordinary
            val usable = midGain.min((upper - (value + ordinary)).max(BigInteger.ZERO) * 4.toBigInteger())
            val rare = midGain - usable
            value + (ordinary + usable.percent(1,4) + rare.percent(1,16)).max(BigInteger.ONE)
        }
    }
    fun tick(ms: Int): ForgeGame {
        if (phase != Phase.FORGE || !isFrenzy || ms <= 0) return this
        val remaining = (frenzyMs - ms).coerceAtLeast(0)
        return copy(frenzyMs = remaining, last = if (remaining == 0) "狂热入神结束，普通锻打概率已恢复。" else last)
    }
    // A 64-bit LCG, using upper bits for every bounded draw.
    internal fun advance() = rng * 6364136223846793005L + 1442695040888963407L
    private fun index(bits: Long, size: Int) = ((bits ushr 32) % size.toLong()).toInt()
    private fun newShelf(exclude: List<Int> = emptyList()): ForgeGame {
        val available = Relic.entries.filter { count(it) < it.limit && it.ordinal !in exclude }.toMutableList()
        var seed = rng
        var hasUniversal = false
        val choices = List(3) { slot ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            // Guarantee a usable choice for headsets without eye tracking.
            val pool = if (slot == 2 && !hasUniversal) available.filterNot { it.needsEyes } else available
            val picked = pool[index(seed, pool.size)]
            if (!picked.needsEyes) hasUniversal = true
            available.remove(picked)
            picked.ordinal
        }
        return copy(rng = seed, shelf = choices)
    }
    fun openRelics() = if (phase == Phase.FORGE) copy(phase = Phase.RELICS) else this
    fun cancelRelics() = if (phase == Phase.RELICS) copy(phase = Phase.FORGE) else this
    fun refreshShelf(): ForgeGame {
        if (phase !in listOf(Phase.GIFT, Phase.RELICS) || lastRefreshDay == day) return this
        return newShelf(shelf).copy(lastRefreshDay = day, last = "炉火更替，今天的重选已用完。")
    }
    fun buyTickets(slot: Int = merchantSlot): ForgeGame {
        if (phase != Phase.RELICS || !merchantHere || grade < 3 || slot !in tickets.indices) return this
        val count = if (slot == merchantSlot) 5 else 3
        val mark = listOf(Mark.HOLD, Mark.RISE, Mark.BLOOM)[slot]
        val bag = tickets.toMutableList().also { it[slot] += count }
        return copy(tickets = bag, lastTradeDay = day)
            .useBlade("幽商收下了剑。往后的每次锻打都多 $count 张${mark.title}签。")
    }
    fun takeRelic(slot: Int): ForgeGame {
        if (phase !in listOf(Phase.GIFT, Phase.RELICS) || slot !in shelf.indices) return this
        val relic = Relic.entries[shelf[slot]]
        if (count(relic) >= relic.limit) return this
        val inventory = relics.toMutableList().also { it[relic.ordinal]++ }
        val enhanced = copy(relics = inventory)
        return if (phase == Phase.GIFT) enhanced.newBlade().newShelf()
            .copy(last = "带上${relic.title}。从三块矿石中取一块上砧。")
        else enhanced.useBlade("献出${swordName}，获得${relic.title}。")
    }
    private fun newBlade(): ForgeGame {
        val base = when {
            days == 3 -> (5 + day).toBigInteger()
            days == 7 -> (baselineQuota / 12.toBigInteger()).max(6.toBigInteger())
            day <= 24 -> (baselineQuota / 7.toBigInteger()).max(6.toBigInteger())
            else -> {
                val n = day - 24
                (4_000_000.toBigInteger() * 5.toBigInteger().pow(n)) / (7.toBigInteger() * 4.toBigInteger().pow(n))
            }
        }
        return copy(phase = Phase.MATERIAL, held = -1, ore = 0, value = base + (count(Relic.RING) * 2).toBigInteger(),
            look = BladeLook(rng xor (day.toLong() shl 32) xor (blanks.toLong() shl 15)), grade = 0, dents = 0, bonus = 0,
            frenzyMs = 0, strikes = 0, charge = 0, bladePrecisionHits = 0,
            temper = Temper.NONE, ward = false, chain = 0, frenzyCount = 0, frenzyPrecision = 0)
    }
    fun grab(slot: Int) = if (phase == Phase.MATERIAL && held < 0 && slot in Ore.entries.indices)
        copy(held = slot, last = "已拿起${Ore.entries[slot].title}。移到铁砧松开，或选择「放上铁砧」。") else this
    fun drop() = if (phase == Phase.MATERIAL && held >= 0) copy(held = -1, last = "矿石已放回架上。") else this
    fun place() = if (phase == Phase.MATERIAL && held in Ore.entries.indices)
        copy(phase = Phase.FORGE, ore = held, held = -1, spotLane = index(rng,5), value = if (held == 1) value.percent(135) else value,
            charge = studies[CraftStudy.HEARTH.ordinal] + if (held == 1 && tide == ForgeTide.STAR) 2 else 0,
            last = "${Ore.entries[held].title}已上砧。敲中剑胚即可打出剑形，首锤无损毁风险。") else this
    internal fun spendSword(message: String) = if (phase == Phase.FORGE) copy(best = maxOf(best, value)).useBlade(message) else this
    private fun useBlade(message: String): ForgeGame {
        val remaining = blanks - 1
        val spent = copy(blanks = remaining, last = message, frenzyMs = 0, charge = 0)
        return if (remaining <= 0) spent.copy(phase = Phase.DUSK)
            else spent.newBlade().newShelf()
    }
    val offerValue: BigInteger get() = value.percent(100 + 18 * count(Relic.TOLL) + 6 * studies[CraftStudy.SCALES.ordinal])
    fun offer(): ForgeGame {
        if (phase != Phase.FORGE) return this
        val matched = commissionReady
        val premium = commissionBonusNow
        val payout = totalOfferValue
        val finished = copy(
            tribute = tribute + payout, best = maxOf(best, value),
            lifetime = lifetime + payout,
            commissionPaidDay = if (matched) day else commissionPaidDay,
            commissionsCompleted = commissionsCompleted + if (matched) 1 else 0,
            rushOrders = rushOrders + if (matched && express) 1 else 0,
            commissionEarnings = commissionEarnings + premium
        )
        val report = if (matched) "${commission.title}交付 · 贡盘 +${compactPoints(payout)}（含酬金 ${compactPoints(premium)}）。"
                     else "贡盘收入 ${compactPoints(payout)}，${swordName}已封存。"
        return finished.useBlade(report)
    }
    fun strike(precise: Boolean = false, eyeHammer: Boolean = false): ForgeGame {
        if (phase != Phase.FORGE) return this
        val ignite = charge >= 10 && !isFrenzy
        val hot = if (ignite) copy(charge = 0, frenzyMs = frenzyDurationMs, frenzyCount = frenzyCount + 1, frenzyPrecision = 0) else this
        val seed = advance()
        val odds = hot.strikeLot(precise, eyeHammer)
        val roll = odds.draw(index(seed, odds.weights.sum()))
        val saved = ward && (roll == Mark.DENT || roll == Mark.BREAK)
        val mark = if (saved) Mark.HOLD else roll
        val streak = if (precise) chain + 1 else 0
        val resonant = streak > 0 && streak % 3 == 0
        val sparks = if (resonant) count(Relic.CHIME) else 0
        val extra = (if (strikes == 0) count(Relic.COAL) * 2 else 0) +
            (if (mark == Mark.DENT && RelicBond.COALS.active(this)) 1 else 0) +
            (if (precise && eyeHammer) count(Relic.PUPIL) else 0) +
            (if (precise && tide == ForgeTide.ECHO) 1 else 0) +
            (if (resonant) 1 else 0) +
            (if (resonant && RelicBond.BELL.active(this)) 1 else 0) +
            (if (strikes == 2) count(Relic.ECHO) else 0)
        val next = hot.copy(rng = seed, totalStrikes = totalStrikes + 1, strikes = strikes + 1,
            ward = ward && !saved, chain = streak, longestChain = maxOf(longestChain, streak),
            eyesOnSteel = eyesOnSteel + if (eyeHammer && precise) 1 else 0,
            frenzyPrecision = hot.frenzyPrecision + if (hot.isFrenzy && precise) 1 else 0,
            spotLane = (spotLane + 1 + index(seed shl 11, 4)) % 5,
            precisionHits = precisionHits + if (precise) 1 else 0,
            bladePrecisionHits = bladePrecisionHits + if (precise) 1 else 0,
            charge = if (hot.isFrenzy) 0 else (charge + 1 + extra + if (precise) 1 else 0).coerceAtMost(10))
        val forging = when {
            next.bladeStage == bladeStage -> ""
            next.bladeStage == BladeStage.SHAPED -> "锻出${look.formName} · "
            else -> "${next.bladeStage.title} · "
        }
        val feedback = when {
            saved -> "护印挡下${roll.title} · "
            resonant -> "精准 $streak 连 · "
            precise -> "精准 · "
            else -> ""
        }
        val msg = (if (ignite) "狂热入神开启！" else "") + forging + feedback
        return when (mark) {
            Mark.BREAK -> next.useBlade("${msg}损毁！${swordName}化为碎屑。")
            Mark.DENT -> next.copy(grade = max(0, grade - 1), value = projectedValue(mark, precise),
                dents = (dents + 1).coerceAtMost(20), bonus = (bonus + count(Relic.MOTH) + sparks).coerceAtMost(8),
                last = "${msg}损伤 · 剑值降为 ${dentRetention}%。")
            Mark.HOLD -> next.copy(bonus = (bonus + count(Relic.BELL) + sparks).coerceAtMost(8), last = "${msg}维持 · 剑身承住了这一锤。")
            Mark.RISE, Mark.BLOOM -> {
                val amount = if (mark == Mark.BLOOM) 3 else 1
                val v = projectedValue(mark, precise)
                next.copy(value = v, grade = (grade + amount + bonus).coerceAtMost(299), bonus = sparks,
                    best = maxOf(best, v), last = "${msg}${mark.title} · ${compactPoints(value)} → ${compactPoints(v)}")
            }
        }
    }
    fun prepareBell() = if (phase == Phase.FORGE && tribute >= quota) copy(phase = Phase.DUSK, frenzyMs = 0) else this
    fun backFromBell() = if (phase == Phase.DUSK && blanks > 0) copy(phase = Phase.FORGE) else this
    fun ringBell(): ForgeGame {
        if (phase != Phase.DUSK) return this
        val paid = tribute >= quota
        val wrath = anger + if (paid) 0 else 1
        val report = if (paid) "第 ${day} 日贡额已清，超额分成 +${compactPoints(surplusPayout)} 入账户。" else "贡值不足，龙怒增加一格。"
        if (wrath >= 3) return copy(anger = wrath, phase = Phase.LOST, last = "三次失约，巨龙收回了工坊。")
        val streak = if (paid) clearDays + 1 else 0
        if (day == days && !endless) return copy(phase = Phase.WON, anger = wrath, last = report, clearDays = streak)
        return copy(day = day + 1, grandfatheredQuota = null, anger = wrath, blanks = 3, tribute = BigInteger.ZERO,
            phase = Phase.FORGE, last = report, clearDays = streak, express = false).newBlade().newShelf()
    }
    fun keepForging() = if (phase in listOf(Phase.WON, Phase.FREED) && days == 24)
        copy(endless = true, day = day + 1, grandfatheredQuota = null, blanks = 3, tribute = BigInteger.ZERO, phase = Phase.FORGE,
            last = "无尽契约生效，每日贡额增长 30%。", express = false).newBlade().newShelf() else this
    fun faceDragon(): ForgeGame {
        if (phase != Phase.WON || days == 3) return this
        val seed = advance()
        val hp = when {
            days == 7 -> if (rushOrders >= 3) 3 else 4
            best >= 4_000_000.toBigInteger() -> 4
            else -> 6
        }
        return copy(phase = Phase.DRAGON, dragonHp = hp, shields = 3, rng = seed, rune = index(seed,3),
            last = "巨龙现形。击中亮起的契印，破开龙契。")
    }
    fun hitRune(slot: Int): ForgeGame = respondToSeal(slot)
}
