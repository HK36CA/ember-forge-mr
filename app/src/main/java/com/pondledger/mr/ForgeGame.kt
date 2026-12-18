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
    ASTROLABE("观星盘", "入神中目光锁靶后亲手精准击中，每层给这次大成功增加 5 签。", 3, true),
    MAP("蜡封路引","每层给委托交付多加 8% 酬金。",3),
    FLAG("织金商旗","出售精饰成剑时，每层额外获得 12% 金币。",3),
    DUST("银砂","每层让星银矿上砧时的起始价值增加 12%。",3),
    CRUCIBLE("黑曜坩埚","使用龙晶矿时，每层少 1 张损毁签。",3),
    STARFIRE("长明星","每层让每把剑首次入神延长 0.25 秒。",3),
    FIREFLY("炉边萤","入神中精准落锤，每层再加 2 张大成功签。",3),
    WATER("月泉瓶","每层让文火少 1 张损伤签。",3),
    STONE("砺锋石","每层让第六锤成剑时的剑值增加 5%。",3),
    CINDER("烛心","入神结束后，每层保留 1 格蓄能。",3),
    PLUME("丹羽","蓄满后点燃入神的那一锤，每层增加 4 张大成功签。",3),
    DEW("凝露盏","淬印时，每层积攒 1 枚火种。",3),
    PEARL("涟漪珠","护印挡下损伤或损毁时，每层额外蓄能 2 格。",3),
    ORBIT("月轨针","精准命中最左或最右的标记，每层增加 4 张大成功签。",3),
    MERIDIAN("中天仪","精准命中正中标记，每层为之后的升值存 1 枚火种。",3),
    SEAL("驿站金券","交付加急委托，每层多得 12% 酬金。",3),
    AMULET("琥珀钱","出售带有任意淬印的作品，每层多得 9% 货币。",3),
    TASSEL("流苏铃","精准连击达到第二锤时，每层存下 1 枚火种。",3),
    DRUM("花鼓","连续精准每满四锤，每层额外蓄能 1 格。",3),
    MOSS("青苔玉","每层提高磁铁矿上砧初值 15%。",3),
    JADECORE("翠髓","龙晶矿成剑时，每层再增加 9% 剑值。",3)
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
    val chain: Int = 0, val stormCharged: Boolean = false, val windMask:Int=0, val longestChain: Int = 0, val eyesOnSteel: Int = 0,
    val frenzyCount: Int = 0, val frenzyPrecision: Int = 0,
    val express: Boolean = false, val rushOrders: Int = 0, val clearDays: Int = 0,
    val lastRefreshDay: Int = 0, val echoRune: Int = -1, val sealChain: Int = 0,
    val studies: List<Int> = List(CraftStudy.entries.size) { 0 },
    val path:ForgePath=ForgePath(),
    val seal:PrismSeal=PrismSeal(),
    val seat:TravelerSeat=TravelerSeat(),
    val familiar:HearthBond=HearthBond(),
    val cores:CoreSet=CoreSet(),val oath:ForgeOath=ForgeOath(),
    val rescue:Int=0, val shift:CraftShift=CraftShift(),val wish:LanternRun=LanternRun(),
    val loom:RelicLoom=RelicLoom(),val air:SkyTrip=SkyTrip(),val verse:HammerVerse=HammerVerse(),
    val tune:TideRun?=null,val gala:Gala=Gala(),val supply:UsedSupply=UsedSupply(),val inlay:JewelRun?=null,
    val seasonOrder:Int= -1,val seasonInk:Int=0,val glowSeal:Int=0,val stanza:Stanza?=null,val perfume:Int= -1,
    val relay:RelayRun=RelayRun(),val lantern:TaleRun=TaleRun(),val sample:VeinSample=VeinSample(),
    val climb:SpireAttempt?=null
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
            return ForgeGame(days = if (days == 24 || days == 7 || days == 12 || days == 9 || days==18) days else 3, rng = seed, relics = inventory,
                hammerVariant = HammerCraft.valid(hammerVariant)).newShelf()
        }
    }
    internal val baselineQuota: BigInteger get() {
        if(tournament)return galaGoal.toBigInteger()
        if (days == 3) return listOf(22,32,46)[(day-1).coerceIn(0,2)].toBigInteger()
        if (days == 7) return listOf(28,52,96,185,350,675,1350)[(day-1).coerceIn(0,6)].toBigInteger()
        if (airborne) return (50*day*day+20).toBigInteger()
        if (voyage) return expQuotas[(day-1).coerceIn(0,11)].toBigInteger()
        if (day <= 24) return longTributes[(day-1).coerceAtLeast(0)]
        val n = day - 24
        val divisor = BigInteger.TEN.pow(n)
        return (longTributes.last() * 13.toBigInteger().pow(n) + divisor.shiftRight(1)) / divisor
    }
    val quota: BigInteger get() {
        grandfatheredQuota?.let { return it }
        if (voyage) return ventureQuota(path.road==2)
        val due=if(oath.has(OathRule.DUE))baselineQuota.percent(180) else baselineQuota
        if (days != 24 || day <= 6) return due
        // From day 7 through 24, dragon demand ramps independently of raw ore: ×1 → ×7.
        val step = (day - 6).coerceIn(0,18)
        return due.percent(324 + 6 * step * step,324)
    }
    val surplusPayout: BigInteger get() = (tribute - quota).max(BigInteger.ZERO) * surplusPercent.toBigInteger() / 100.toBigInteger()
    val bellStamps: Int get() = (if (paid) 1 else 0) + (if (express && commissionPaid) 1 else 0) +
        dangerBonus + if (gate && gatePassed && paid) 1 else 0
    val bladeStage get() = BladeStage.fromStrikes(strikes)
    val swordName get() = if (bladeStage == BladeStage.BLANK) "剑胚"
        else listOf("灰铁", "赤铜", "流银", "星辉", "龙纹")[(grade / 3).coerceIn(0, 4)] + look.formName
    private val hammer get() = HammerCraft[hammerVariant]
    val isFrenzy get() = frenzyMs > 0
    val frenzyDurationMs get() = 250*sample.rank(Mineral.AMETHYST)+mythSpan+supply.extended+verse.time+(if(hammerVariant==50)220*(glowSeal and 3) else 0)+180*sigil(CircuitArt.DUSK)+150*ink(SeasonSeal.DEW)+(4_000 + hammer.duration + 1_000 * count(Relic.GLASS) + 300 * studies[CraftStudy.CLOCK.ordinal] +
        150*cores.rank(HammerCore.SPAN) - 300*power(RelicPath.IGNITE) - (if(oath.has(OathRule.SHORT))1500 else 0)+
        400*path.count(ForgePlan.TIME)+(if (roadEffect==RoadEffect.GLASS) 1200 else 0)+
        (if (frenzyCount==0 || (isFrenzy && frenzyCount==1)) 250*(count(Relic.STARFIRE)+seal.rank(PrismSkill.CALM))+400*(power(RelicPath.SUSTAIN)+air.level(ShipKit.ECHO)) else 0)+
        (if (tide == ForgeTide.AURORA) 1_000 else 0)+
        (if(seat.extended>0 && seat.extended==frenzyCount+(if(isFrenzy)0 else 1))1200 else 0)).coerceAtLeast(2000)
    val spotT get() = spotLane.coerceIn(0, 4) / 4f
    val commission get() = Commission.forDay(day, quota, express, tide == ForgeTide.ENVOY,
        path.changes+(if(shift.secondOrder)1 else 0), voyage).let {
        val boost=18*power(RelicPath.ROYAL)+(if(express)12*count(Relic.SEAL)+(if(RelicBond.COURIER.active(this))15 else 0) else 0)+
            12*seal.rank(PrismSkill.MAP)+8*studyLevel(CraftStudy.POST)+8*count(Relic.MAP)+(if(express)20*path.count(ForgePlan.POST) else 0)+
            (if(roadEffect==RoadEffect.BARTER)50 else 0)+(if(RelicBond.CARAVAN.active(this))10 else 0)+
            9*cores.rank(HammerCore.TOLL)+(if(express && cores.series==4)20 else 0)
        val base=if(boost>0)it.reward.percent(100+boost) else it.reward
        val reward=if(shift.secondOrder)base.percent(shift.rate).max(BigInteger.ONE) else base
        if(reward==it.reward)it else it.copy(reward=reward)
    }
    val commissionPaid get() = commissionPaidDay == day
    val orderClosed get()=commissionPaid && !(shift.secondOrder && shift.left>0)
    val commissionReady get() = !tournament && phase == Phase.FORGE && !orderClosed &&
            commission.accepts(ore, grade, bladePrecisionHits)
    val commissionBonusNow:BigInteger get() {
        if(!commissionReady)return BigInteger.ZERO
        val reward=commission.reward
        val ceiling=oathCap() ?:return reward
        return reward.min((ceiling-offerValue).max(BigInteger.ZERO))
    }
    val totalOfferValue get() = offerValue + commissionBonusNow
    val merchantHere get() = (day % 4 == 0 || (days == 3 && day == 3) || tide == ForgeTide.MARKET || roadEffect==RoadEffect.MARKET) && lastTradeDay < day
    val merchantSlot get() = (day / 4) % 3
    val merchantMark get() = listOf(Mark.HOLD, Mark.RISE, Mark.BLOOM)[merchantSlot]
    val lot: Lot get() {
        val pressure = (strikes / 2 + dents * 2).coerceAtMost(19)
        val risk = max(1, 2 + pressure - count(Relic.SCALE) * 3)
        val hazard = when (ore) { 0 -> max(1, risk / 2); 2 -> max(1,risk + 5-studyLevel(CraftStudy.CRYSTAL)-count(Relic.CRUCIBLE)); else -> risk }
        val frenzyProtected = noLoss
        val steady = method == ForgeMethod.STEADY
        val bright = method == ForgeMethod.BRIGHT
        val breakWeight = (if(sample.type==Mineral.MAGMA)2 else 0)+when { steady -> max(1,hazard / 2-path.count(ForgePlan.CHILL)); bright -> hazard + 3; else -> hazard }
        val dentWeight = 10 + (if(sample.type==Mineral.JASPER)2 else 0) - (if(steady)2*sample.rank(Mineral.VERDANT) else 0) + pressure + hammer.dents - (if(dents==0)sigil(CircuitArt.GLASS) else 0) - seal.rank(PrismSkill.QUIET) + (if (temper == Temper.SUN) 3 else 0) +
            (if(ore==2)cores.rank(HammerCore.CRYSTAL) else 0) -
            (if(strikes<3)2*cores.rank(HammerCore.SHELL) else 0) -
            (if(steady && strikes>=5)cores.rank(HammerCore.WATER) else 0) +
            (if (tide == ForgeTide.GALE) 4 else 0) + when { steady -> -5-count(Relic.WATER); bright -> 4; else -> 0 } +
            (if(ore==0) -studyLevel(CraftStudy.IRON) else if(ore==2) 2*path.count(ForgePlan.PRISM)+(if(roadEffect==RoadEffect.CRYSTAL)5 else 0) else 0)
        val blooms = (7 + count(Relic.INK) * (if (frenzyProtected) 8 else 4)) * (if (ore == 2) 2 else 1) +
            tickets[2] + hammer.blooms + (if(charge>=10 && !isFrenzy)4*count(Relic.PLUME) else 0)+ (if (tide == ForgeTide.GALE) 6 else 0) + (if(ore==2)3*cores.rank(HammerCore.CRYSTAL) else 0)+
            (if (ore==2) 5*path.count(ForgePlan.PRISM)+2*studyLevel(CraftStudy.CRYSTAL)+2*seal.rank(PrismSkill.BLAZE)+(if(roadEffect==RoadEffect.CRYSTAL)14 else 0) else 0)
        return Lot(listOf(
            if (frenzyProtected || strikes == 0) 0 else breakWeight+(if(voyage)path.level+district else 0),
            if (frenzyProtected) 0 else dentWeight.coerceAtLeast(0),
            18 + tickets[0], 45 + count(Relic.RING) * 5 + tickets[1]+(if(steady)4*path.count(ForgePlan.CHILL) else 0)+
                (if(temper==Temper.MOON)3*(studyLevel(CraftStudy.MOON)+power(RelicPath.MOON)) else 0),
            when { steady -> max(1,blooms / 2); bright -> blooms + 8; else -> blooms } + 5*sample.rank(Mineral.MAGMA) +
                (if(charge>=10 && !isFrenzy)10*sample.rank(Mineral.PRISM) else 0)
        ))
    }
    fun count(relic: Relic) = relics[relic.ordinal]
    val gazeDwellPercent get() = (100 - 5*sample.rank(Mineral.LAPIS) - 4*ink(SeasonSeal.MOON) - 15*count(Relic.LENS) - 10*seal.rank(PrismSkill.LENS)-5*cores.rank(HammerCore.EYE)).coerceAtLeast(25)
    val gazeRadiusScale get() = 1f + .12f*count(Relic.RULER) + hammer.sight*.01f+.05f*cores.rank(HammerCore.EYE)
    val dentRetention get() = (75 + 5*sample.rank(Mineral.OBSIDIAN) + verse.retention + hammer.retention + 4*seal.rank(PrismSkill.SALT) + 5 * count(Relic.SALT)+4*path.count(ForgePlan.COLD)+
        3*cores.rank(HammerCore.SALT)+(if(wish.light>=4)3*wish.rank(LanternArt.GUARD) else 0)+
        (if(temper==Temper.TIDE && !ward)familiar.bonus(Hearthling.BUNNY) else 0)).coerceAtMost(98)
    fun strikeLot(precise: Boolean, eyeHammer: Boolean = false): Lot {
        val base = lot
        // Integer tickets keep the relative destruction weight exactly halved, even with a single ticket.
        if (!precise) return verse.modify(shift.resolve(base,false),false)
        val star = if (noLoss && eyeHammer) 5 * (count(Relic.ASTROLABE) + if (RelicBond.STARS.active(this)) 1 else 0) else 0
        val edge=spotLane==0 || spotLane==4
        val pinpoint=(if(hammerVariant==34 && chain==0)8 else 0)+(if(edge)4*(count(Relic.ORBIT)+sample.rank(Mineral.LAPIS))+(if(hammerVariant==31)14 else 0) else 0)+
            (if((edge || spotLane==2) && RelicBond.ECLIPSE.active(this))3 else 0)+
            (if(edge || eyeHammer)5*power(RelicPath.HUNT) else 0)+
            (if((chain+1)%4==0)8*power(RelicPath.CODA) else 0)
        return verse.modify(shift.resolve(Lot(base.weights.mapIndexed { i, w ->
            when (i) {
                Mark.BREAK.ordinal -> w
                Mark.RISE.ordinal -> (w+2*studyLevel(CraftStudy.LINE))*2
                Mark.BLOOM.ordinal -> (w + star + pinpoint + (if(wish.light>=3)2*wish.rank(LanternArt.RING) else 0)+
                    successiveBonus+3*path.count(ForgePlan.STRIKE)+(if(seat.sparks>0)12 else 0)+
                    (if(noLoss)2*cores.rank(HammerCore.BLAZE) else 0)+(if(chain>=2)2*cores.rank(HammerCore.STREAK) else 0)+
                    (if(chain>=2)hammer.streak+2*sigil(CircuitArt.BANK)+3*seal.rank(PrismSkill.ECHO) else 0)+(if(noLoss)hammer.safeBlooms else 0)+
                    (if(roadEffect==RoadEffect.RUNE)7 else 0)+(if(strikes>=3)familiar.bonus(Hearthling.CAT) else 0)+
                    (if(noLoss)2*count(Relic.FIREFLY)+(if(RelicBond.GLOW.active(this))3 else 0) else 0)) * 2
                else -> w * 2
            }
        }),true),true,kiteBlade && windMask==WindSeal.ALL)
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
            if (precise && hammer.precise+trainPower>0) { numerator *= (100+hammer.precise+trainPower).toBigInteger(); divisor *= 100.toBigInteger() }
            val uplift=hammer.premium+(if(precise && temper!=Temper.NONE)4*sigil(CircuitArt.STREAM) else 0)+(if(hammerVariant==26 && temper!=Temper.NONE && precise)17 else 0)+(if(strikes<3)hammer.first else 0)+
                (if(strikes<2 && method==ForgeMethod.BRIGHT)6*cores.rank(HammerCore.FIRST) else 0)
            if (uplift>0) { numerator *= (100+uplift).toBigInteger(); divisor *= 100.toBigInteger() }
            // Beyond 8 and 64 daily quotas, growth slows without deleting accumulated value.
            // Cross the first threshold on this strike before the premium is tempered.
            var gain = (value * (numerator - divisor) + divisor.shiftRight(1)) / divisor
            if ((days == 24 && day > 6 || voyage) && noLoss) {
                // Early gains on an under-valued sword stay intact; late contract frenzy
                // gradually tempers the portion above one third of today's target.
                val protectedGain = gain.min((quota / 3.toBigInteger() - value).max(BigInteger.ZERO))
                val previousFrenzies = if (isFrenzy) frenzyCount - 1 else frenzyCount
                val repeatPenalty = 8 * previousFrenzies.coerceIn(0,4)
                val factor = if(voyage) (90-day*3-path.level*9-repeatPenalty).coerceAtLeast(14)
                    else 100 - (day - 6).coerceIn(0,18) * 2 - repeatPenalty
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
        return copy(frenzyMs=remaining,supply=if(remaining==0 && supply.extended>0)supply.copy(extended=0) else supply,verse=if(remaining==0 && verse.time>0)verse.copy(left=0) else verse,
            charge=if(remaining==0)((if(hammerVariant==32)2 else 0)+familiar.bonus(Hearthling.OWL)+count(Relic.CINDER)+
            (if(RelicBond.AFTERGLOW.active(this))1 else 0)).coerceAtMost(10) else charge,
            last=if(remaining==0)"狂热入神结束，普通锻打概率已恢复。" else last)
    }
    // A 64-bit LCG, using upper bits for every bounded draw.
    internal fun advance() = rng * 6364136223846793005L + 1442695040888963407L
    private fun index(bits: Long, size: Int) = ((bits ushr 32) % size.toLong()).toInt()
    private fun newShelf(exclude: List<Int> = emptyList(),house:RelicHouse?=null): ForgeGame {
        val available = Relic.entries.filter { count(it) < it.limit && it.ordinal !in exclude }.toMutableList()
        var seed = rng
        var hasUniversal = false
        val choices = List(3) { slot ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            // Guarantee a usable choice for headsets without eye tracking.
            val legal = if (slot == 2 && !hasUniversal) available.filterNot { it.needsEyes } else available
            val pool=when{
                house==null->legal
                slot<2->legal.filter{it in house.pieces}.ifEmpty{legal}
                else->legal.filter{r->RelicBond.entries.any{it.completes(this,r)}}.ifEmpty{legal}
            }
            val picked = pool[index(seed, pool.size)]
            if (!picked.needsEyes) hasUniversal = true
            available.remove(picked)
            picked.ordinal
        }
        return copy(rng = seed, shelf = choices)
    }
    fun openRelics() = if (phase == Phase.FORGE) copy(phase = Phase.RELICS) else this
    fun cancelRelics() = if (phase == Phase.RELICS) copy(phase = Phase.FORGE) else this
    fun refreshShelf(house:RelicHouse?=null): ForgeGame {
        if (phase !in listOf(Phase.GIFT, Phase.RELICS) || lastRefreshDay == day) return this
        return newShelf(shelf,house).copy(lastRefreshDay = day, last = "炉火更替，今天的重选已用完。")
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
        else enhanced.copy(loom=loom.add(1)).useBlade("献出${swordName}，获得${relic.title} · 炉砂 +1。")
    }
    private fun newBlade(): ForgeGame {
        val base = when {
            tournament -> (6+3*day).toBigInteger()
            days == 3 -> (5 + day).toBigInteger()
            days == 7 || voyage || airborne -> (baselineQuota / 12.toBigInteger()).max(6.toBigInteger())
            day <= 24 -> (baselineQuota / 7.toBigInteger()).max(6.toBigInteger())
            else -> {
                val n = day - 24
                (4_000_000.toBigInteger() * 5.toBigInteger().pow(n)) / (7.toBigInteger() * 4.toBigInteger().pow(n))
            }
        }
        return copy(phase = Phase.MATERIAL,climb=null, sample=VeinSample(), lantern=TaleRun(),relay=if(relay.centered>0)relay.copy(centered=0) else relay, perfume= -1, stanza=stanza?.rest(), cores=CoreSet(),verse=HammerVerse(),supply=supply.resetPiece(),inlay=null,seasonOrder= -1,seasonInk=0,tune=null,loom=loom.copy(echoes=0), held = -1, ore = 0, value = base + (count(Relic.RING) * 2).toBigInteger(),
            look = BladeLook.roll(rng xor (day.toLong() shl 32) xor (blanks.toLong() shl 15)), grade = 0, dents = 0, bonus = 0,
            frenzyMs = 0, strikes = 0, charge = 0, bladePrecisionHits = 0, seat=seat.clearPiece(),
            temper = Temper.NONE, ward = false, chain = 0, stormCharged = false, windMask=0, frenzyCount = 0, frenzyPrecision = 0)
    }
    fun grab(slot: Int) = if (phase == Phase.MATERIAL && !pickingCard && !inHarbor && !roadPending && held < 0 && slot in Ore.entries.indices)
        copy(held = slot, last = "已拿起${Ore.entries[slot].title}。移到铁砧松开，或选择「放上铁砧」。") else this
    fun drop() = if (phase == Phase.MATERIAL && held >= 0) copy(held = -1, last = "矿石已放回架上。") else this
    fun place() = if (phase == Phase.MATERIAL && held in Ore.entries.indices)
        copy(phase = Phase.FORGE, ore = held, held = -1, spotLane = if(sample.type==Mineral.FROST)2 else index(rng,5), value = when {
                held==0 && count(Relic.MOSS)>0 -> value.percent(100+15*count(Relic.MOSS))
                held==1 -> value.percent(135+8*cores.rank(HammerCore.SILVER)+10*studyLevel(CraftStudy.SILVER)+12*count(Relic.DUST))
                held==2 && RelicBond.BLEND.active(this) -> value.percent(125)
                else -> value
            },
            path=path.copy(used=path.used and (VALVE_USED or FORK_USED).inv()),
            bonus=sample.rank(Mineral.JASPER)+(if(hammerVariant==48 && glowSeal>0)1 else 0)+(if(hammerVariant==35 && method==ForgeMethod.BRIGHT)1 else 0)+(if(tournament && held!=0 && gala.set(Judge.GEM))2 else 0)+(if(airborne && blanks==airBlanks)air.level(ShipKit.OVEN) else 0)+(if(roadEffect==RoadEffect.SPARK)2 else 0)+(if(cores.series==3 && method==ForgeMethod.BRIGHT)1 else 0),
            ward=held==0 && (hammerVariant==33 || tournament && gala.set(Judge.ANVIL) || cores.series==1 || path.has(ForgePlan.SHELL) || roadEffect==RoadEffect.IRON),
            charge = (galaEnergy+hammer.spark+(if(hammerVariant==27 && method==ForgeMethod.BRIGHT)2 else 0)+air.level(ShipKit.ORB)+(if(airborne && blanks==airBlanks)air.boost(SkyStudy.KILN) else 0)+
                cores.rank(HammerCore.HEAT)+seal.rank(PrismSkill.COAL)+studyLevel(CraftStudy.HEARTH)+path.count(ForgePlan.COIL)+(if(roadEffect==RoadEffect.FIRE)2 else 0)+
                (if(held==0 && RelicBond.MOUNTAIN.active(this))1 else 0)+
                (if (held == 1 && tide == ForgeTide.STAR) 2 else 0)).coerceAtMost(10),
            last = "${sample.type?.title ?: Ore.entries[held].title}已上砧。敲中剑胚即可打出剑形，首锤无损毁风险。") else this
    internal fun spendSword(message: String) = if (phase == Phase.FORGE) copy(best = maxOf(best, value)).useBlade(message) else this
    private fun useBlade(message: String): ForgeGame {
        val remaining = blanks - 1
        val spent = copy(blanks = remaining, last = message, frenzyMs = 0, charge = 0,climb=null)
        return if (remaining <= 0) spent.copy(phase = Phase.DUSK)
            else spent.newBlade().newShelf()
    }
    val unrestrictedOffer: BigInteger get() = value.percent(100 + 18 * count(Relic.TOLL) + 6 * studyLevel(CraftStudy.SCALES)+
        (if(bladePrecisionHits>=4)12*path.count(ForgePlan.INLAY) else 0)-(if(temper==Temper.AMBER)20 else 0))
    val offerValue:BigInteger get(){
        val credit=regionalCredit(unrestrictedOffer)
        return oathCap()?.min(credit) ?: credit
    }
    fun offer(): ForgeGame {
        if(tournament)return sendJudges()
        if(airborne)return loadCargo()
        if (phase != Phase.FORGE) return this
        val matched = commissionReady
        val premium = commissionBonusNow
        val payout = totalOfferValue
        val finished = copy(
            path=afterOffer(), oath=oath.add(ore),
            shift=if(matched && shift.secondOrder)shift.copy(left=0) else shift,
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
    private fun heat()=if(charge>=10 && !isFrenzy)
        copy(charge=0,frenzyMs=frenzyDurationMs,frenzyCount=frenzyCount+1,frenzyPrecision=0) else this
    private fun drawNext(seed:Long,precise:Boolean,eyeHammer:Boolean):Mark{
        val odds=strikeLot(precise,eyeHammer)
        return odds.draw(index(seed,odds.weights.sum()))
    }
    private fun shields(roll:Mark)=ward && (roll==Mark.DENT || roll==Mark.BREAK)
    private fun actual(roll:Mark,precise:Boolean)=when {
        shields(roll) -> Mark.HOLD
        roll==Mark.HOLD && temper==Temper.MOON && precise && chain>0 -> Mark.RISE
        else -> roll
    }
    internal fun forecast(precise:Boolean,eye:Boolean=false)=actual(drawNext(advance(),precise,eye),precise)
    fun strike(precise: Boolean = false, eyeHammer: Boolean = false): ForgeGame {
        if (phase != Phase.FORGE || outOfHits) return this
        val hot=heat()
        val ignite=hot!==this
        val seed=advance()
        // The pre-ignition lot already applies protection and includes the one-shot plume bonus.
        val roll=drawNext(seed,precise,eyeHammer)
        val saved=shields(roll)
        val mark=actual(roll,precise)
        val springKeeps=!precise && chain>0 && verse.flowering
        val guestKeeps=!springKeeps && !precise && chain>0 && seat.echo
        val encore=!springKeeps && !guestKeeps && !precise && chain>0 && loom.echoes<power(RelicPath.ENCORE)
        val kept=springKeeps || guestKeeps || encore
        val mend=mark==Mark.DENT && dents<power(RelicPath.MEND)
        val streak=if(precise)chain+1 else if(kept)chain else 0
        val resonant = precise && streak % 3 == 0
        val wings=if(kiteBlade && precise)WindSeal.add(windMask,spotLane) else windMask
        val tied=wings==WindSeal.ALL && windMask!=WindSeal.ALL
        val steer=precise && verse.art==HammerArt.LINE && verse.left>1
        val sparks = (if(tied && hammerVariant==83)2 else 0)+
            (if(hammerVariant==49 && glowSeal>0 && precise && streak%2==0)1 else 0)+
            (if(hammerVariant==59 && perfume>=0 && resonant)2 else 0)+
            (if(precise && (spotLane==0 || spotLane==4))sigil(CircuitArt.FOUR)+(if(hammerVariant==46)1 else 0) else 0)+
            (if(precise && bladePrecisionHits==2)ink(SeasonSeal.LIGHT) else 0)+
            (if(hammerVariant==38 && temper!=Temper.NONE && resonant)2 else 0)+
            (if(tournament && precise && bladePrecisionHits==2 && gala.set(Judge.KITE))2 else 0)+
            (if(verse.tidal && precise)1 else 0)+(if(saved && hammerVariant==25)3 else 0)+
            (if(hammerVariant==29 && hot.isFrenzy && resonant)2 else 0)+
            (if(ignite)2*power(RelicPath.IGNITE)+(if(RelicBond.PHOENIX.active(this))1 else 0) else 0)+
            (if(saved && RelicBond.SHELLSONG.active(this))2 else 0)+(if(mend)1 else 0)+
            (if(precise && spotLane==2)count(Relic.MERIDIAN) else 0)+
            (if(precise && eyeHammer && RelicBond.HIGHNOON.active(this))1 else 0)+
            (if(precise && streak==2)count(Relic.TASSEL)+(if(RelicBond.RIBBON.active(this))1 else 0) else 0)+
            (if (resonant) sample.rank(Mineral.OPAL)+count(Relic.CHIME)+path.count(ForgePlan.PULSE)+(if(cores.series==2)1 else 0) else 0)+
            (if(precise && streak%4==0) studyLevel(CraftStudy.STREAK) else 0)
        val extra = (if(precise && verse.art==HammerArt.LINE && verse.left>0)2 else 0)+
            (if(precise && bladePrecisionHits==0)sigil(CircuitArt.HEART)+sample.rank(Mineral.MALACHITE) else 0)+
            (if(precise && verse.flowering)1 else 0)+(if(hammerVariant==45 && precise && spotLane==2)1 else 0)+
            (if(verse.tidal && precise)1 else 0)+(if(saved)2*count(Relic.PEARL) else 0)+
            (if(precise && streak%4==0)count(Relic.DRUM)+(if(RelicBond.FEST.active(this))1 else 0) else 0)+
            (if (strikes == 0) count(Relic.COAL) * 2 else 0) +
            (if (strikes == 1 && cores.series==0) 1 else 0) +
            (if (mark == Mark.DENT && RelicBond.COALS.active(this)) 1 else 0) +
            (if (precise && eyeHammer) count(Relic.PUPIL) else 0) +
            (if (precise && tide == ForgeTide.ECHO) 1 else 0) +
            (if (resonant) 1+familiar.bonus(Hearthling.FOX) else 0) +
            (if (resonant && RelicBond.BELL.active(this)) 1 else 0) +
            (if (precise && streak%2==0) path.count(ForgePlan.ECHO) else 0) +
            (if (strikes == 2) count(Relic.ECHO) else 0)
        val next = hot.copy(rng = seed, totalStrikes = totalStrikes + 1, strikes = strikes + 1,
            windMask=wings,
            ward = tied || ward && !saved || ink(SeasonSeal.BIRD)>0 && strikes+1==7-ink(SeasonSeal.BIRD), chain = streak, stormCharged = stormCharged || streak>=3, longestChain = maxOf(longestChain, streak),
            eyesOnSteel = eyesOnSteel + if (eyeHammer && precise) 1 else 0,
            frenzyPrecision = hot.frenzyPrecision + if (hot.isFrenzy && precise) 1 else 0,
            verse=verse.progress(precise,lantern.count==2),
            supply=if(supply.centered>0)supply.copy(centered=supply.centered-1) else supply,
            spotLane = if(steer)WindSeal.target(wings) else if(strikes+1<sample.rank(Mineral.FROST) || strikes+1<relay.centered || fragrantCenter && strikes+1<3 || strikes+1<ink(SeasonSeal.SNOW) || supply.centered>1 || seat.steady>1 || verse.centered && verse.left>1)2
                else if(precise && verse.repeated)spotLane else (spotLane + 1 + index(seed shl 11, 4)) % 5,
            seat=seat.struck(guestKeeps),shift=shift.hit(precise),
            loom=if(encore)loom.copy(echoes=loom.echoes+1) else loom,
            precisionHits = precisionHits + if (precise) 1 else 0,
            bladePrecisionHits = bladePrecisionHits + if (precise) 1 else 0,
            charge = if (hot.isFrenzy) 0 else (charge + 1 + extra + if (precise) 1 else 0).coerceAtMost(10))
        val forging = when {
            next.bladeStage == bladeStage -> ""
            next.bladeStage == BladeStage.SHAPED -> "锻出${look.formName} · "
            else -> "${next.bladeStage.title} · "
        }
        val feedback = when {
            tied -> "三风印齐 · 获护印 · "
            saved -> "护印挡下${roll.title} · "
            mend -> "金缮保级 · "
            kept -> "续拍保留 $streak 连 · "
            resonant -> "精准 $streak 连 · "
            precise -> "精准 · "
            else -> ""
        }
        val msg = (if (ignite) "狂热入神开启！" else "") + forging + feedback
        val outcome=when (mark) {
            Mark.BREAK -> if (path.has(ForgePlan.RETURN) && !path.spent(SALVAGE_USED))
                next.copy(blanks=blanks+1,path=path.copy(used=path.used or SALVAGE_USED)).useBlade("余烬回收 · 返还一枚剑胚。")
                else if(rescue>0)next.copy(blanks=blanks+1,rescue=rescue-1)
                    .useBlade("补胚 · 返还一枚剑胚。剩余 ${rescue-1} 次。")
                else next.useBlade("${msg}损毁！${swordName}化为碎屑。")
            Mark.DENT -> next.copy(grade = if(mend)grade else max(0, grade - 1), value = projectedValue(mark, precise),
                dents = (dents + 1).coerceAtMost(20), bonus = (bonus + count(Relic.MOTH) + sparks).coerceAtMost(8),
                last = "${msg}损伤 · 剑值降为 ${dentRetention}%。")
            Mark.HOLD -> next.copy(bonus = (bonus + count(Relic.BELL) + sparks + if(strikes<5)path.count(ForgePlan.FOLD) else 0).coerceAtMost(8), last = "${msg}维持 · 剑身承住了这一锤。")
            Mark.RISE, Mark.BLOOM -> {
                val amount = if (mark == Mark.BLOOM) 3 else 1
                val v = projectedValue(mark, precise)
                next.copy(value = v, grade = (grade + amount + bonus).coerceAtMost(299), bonus = sparks.coerceAtMost(8),
                    best = maxOf(best, v), last = "${msg}${mark.title} · ${compactPoints(value)} → ${compactPoints(v)}")
            }
        }
        var result=if(verse.art==HammerArt.SEAL && verse.left>0 && precise && mark!=Mark.BREAK)
            outcome.copy(grade=(outcome.grade+1).coerceAtMost(299),last=outcome.last+" · 点睛 +1")
        else if(outcome.strikes==1 && familiar.kind==Hearthling.FAWN)
            outcome.copy(bonus=(outcome.bonus+familiar.bonus(Hearthling.FAWN)).coerceAtMost(8)) else outcome
        if(verse.art==HammerArt.RETURNING && verse.left>0 && mark!=Mark.BREAK){
            result=when{
                precise && verse.returning->{
                    val rankText=if(result.grade<299)"升品 +1" else "品级已满"
                    val sparkText=if(result.bonus<8)"火种 +1" else "火种已满"
                    result.copy(grade=(result.grade+1).coerceAtMost(299),bonus=(result.bonus+1).coerceAtMost(8),
                        last=result.last+" · 归雁回响 · $rankText · $sparkText")
                }
                precise->result.copy(last=result.last+" · 归雁去程 · 再精准一锤")
                verse.returning->result.copy(last=result.last+" · 归雁失准 · 本趟重来")
                else->result
            }
        }
        if (mark!=Mark.BREAK && result.strikes==6) {
            val lift=(if(result.dents==0)6*sample.rank(Mineral.ROSE) else 0)+(if(hammerVariant==37 && ore!=0)20 else 0)+5*(studyLevel(CraftStudy.POLISH)+count(Relic.STONE))+(if(RelicBond.SPRING.active(this))12 else 0)+
                (if(result.bladePrecisionHits>=4)6*cores.rank(HammerCore.INLAY)+12*power(RelicPath.POLISH) else 0)+
                (if(ore==2)9*count(Relic.JADECORE)+(if(RelicBond.JADE.active(this))12 else 0) else 0)
            if(lift>0) {
                val polished=result.value.percent(100+lift)
                result=result.copy(value=polished,best=result.best.max(polished),last=result.last+" · 精饰 +$lift%")
            }
        }
        return result.finishVerse(this,mark,precise).lanternHit(this,precise,saved)
    }
    internal fun nextHarbor():ForgeGame{
        val start=copy(air=air.nextStep,day=day+1,phase=Phase.FORGE,wish=LanternRun())
        return start.copy(blanks=start.airBlanks).newBlade().newShelf()
    }
    internal fun nextMatch(record:Gala,round:Int,lost:Int,report:String):ForgeGame{
        val retry=round==day
        return copy(day=round,anger=lost,blanks=3,tribute=BigInteger.ZERO,phase=Phase.MATERIAL,
            wish=if(retry)wish else LanternRun(),method=ForgeMethod.CLASSIC,express=false,last=report,
            gala=record.copy(sent=0,fulfilled=false,fine=false)).newBlade().newShelf()
    }
    fun prepareBell()=when{
        tournament -> if(qualified && phase==Phase.MATERIAL && held<0)copy(phase=Phase.DUSK) else this
        airborne && phase==Phase.MATERIAL && held<0 && air.full->copy(phase=Phase.DUSK)
        !airborne && phase==Phase.FORGE && tribute>=quota->copy(phase=Phase.DUSK,frenzyMs=0)
        else->this
    }
    fun backFromBell() = if (phase == Phase.DUSK && blanks > 0) copy(phase = if(airborne || tournament)Phase.MATERIAL else Phase.FORGE) else this
    fun ringBell(): ForgeGame {
        if (phase != Phase.DUSK || airborne || tournament) return this
        val wrath = (anger+angerCost).coerceAtMost(3)
        val report = (if (paid) "第 ${day} 日贡额已清，超额分成 +${compactPoints(surplusPayout)} 入账户。" else "贡值不足，龙怒增加一格。")+
            (if(!gatePassed)"未完成关印，龙怒增加一格。" else if(gate && paid)"获得${gateNames[district]}关印。" else "")
        val settled=closeGate()
        val reward=loom.add(sandReward)
        if (wrath >= 3) return copy(phase = Phase.LOST, loom=reward, anger = wrath,path=settled, last = "龙怒已满。$report")
        val streak = if (paid && gatePassed) clearDays + 1 else 0
        if (day == days && !endless) return copy(phase = Phase.WON, loom=reward, anger = wrath, last = report, clearDays = streak,path=settled)
        return copy(day = day + 1, loom=reward, grandfatheredQuota = null, anger = wrath, blanks = 3, tribute = BigInteger.ZERO,
            shift=shift.copy(used=false,left=0),wish=LanternRun(),oath=oath.copy(ores=0),path=settled.nextDay(draftEarned),phase = Phase.FORGE, last = report, clearDays = streak, express = false).newBlade().newShelf()
    }
    fun keepForging() = if (phase in listOf(Phase.WON, Phase.FREED) && days == 24)
        copy(endless = true, day = day + 1, grandfatheredQuota = null, blanks = 3, tribute = BigInteger.ZERO, phase = Phase.FORGE,
            shift=shift.copy(used=false,left=0),wish=LanternRun(),oath=oath.copy(ores=0),path=path.nextDay(if(paid && upgradeRoom>path.credits)1 else 0),last = "无尽契约生效，每日贡额增长 30%。", express = false).newBlade().newShelf() else this
    fun faceDragon(): ForgeGame {
        if (voyage) return conclude(VoyageEnd.DRAGON)
        if (phase != Phase.WON || days == 3 || tournament) return this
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
