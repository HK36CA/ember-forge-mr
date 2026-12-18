package com.pondledger.mr

import java.math.BigInteger

enum class ForgeMethod(val title: String, val detail: String) {
    CLASSIC("平锻", "按矿石本身的特性起炉。"),
    STEADY("文火", "损伤少 5 签，损毁权重减半，大成功也减半。"),
    BRIGHT("烈火", "大成功加 8 签，损伤加 4 签，损毁加 3 签。")
}

enum class Temper(val label: String) {
    NONE("未淬印"), TIDE("潮汐护印"), SUN("赤日金印"), MOON("月虹印"), AMBER("鎏金印")
}

enum class ForgeTide(val title: String, val effect: String) {
    STILL("平潮", "炉况平稳。"),
    STAR("星落", "星银矿上砧时自带 2 格蓄能。"),
    MARKET("灯市", "整剑出售多得 25% 金币。"),
    GALE("炉风", "大成功多 6 签，损伤多 4 签。"),
    ECHO("回响", "精准锤额外积攒 1 格蓄能。"),
    ENVOY("使节", "交付委托的酬金翻倍。"),
    VEIL("月蚀", "每把剑首次淬印只消耗 2 格蓄能。"),
    AURORA("极光", "入神延长 1 秒，日终超额分成提高到 85%。")
}

/** Short contracts teach the normal rules. The other contracts rotate through the seven skies. */
val ForgeGame.tide: ForgeTide get() = when {
    tournament -> listOf(ForgeTide.STAR,ForgeTide.MARKET,ForgeTide.GALE,ForgeTide.ECHO,ForgeTide.VEIL,ForgeTide.AURORA)[(day-1)%6]
    days == 7 || voyage || endless -> ForgeTide.entries[1 + (day - 1) % 7]
    days == 24 && day >= 4 -> ForgeTide.entries[1 + (day - 4) % 7]
    else -> ForgeTide.STILL
}

/** Active pairs are derived from owned relics, including inherited ones, without duplicating save data. */
enum class RelicBond(val title: String, val a: Relic, val b: Relic, val effect: String) {
    COALS("鳞下余火", Relic.COAL, Relic.SCALE, "受损时额外积攒一格蓄能"),
    TWINS("日月同辉", Relic.SUNSTONE, Relic.SALT, "淬印少花一格蓄能"),
    PACT("商路通达", Relic.TOLL, Relic.PURSE, "超额进贡的分成提高五个百分点"),
    STARS("星河和鸣", Relic.ASTROLABE, Relic.CHIME, "入神时，眼动锁靶后亲手精准锻打再加五张大成功签"),
    BELL("晨钟暮鼓", Relic.BELL, Relic.ECHO, "每次精准三连再额外积攒一格蓄能"),
    CARAVAN("百港来信",Relic.MAP,Relic.FLAG,"委托酬金再增加 10%"),
    BLEND("星银合流",Relic.DUST,Relic.CRUCIBLE,"上砧时龙晶起始剑值增加 25%"),
    GLOW("星火长歌",Relic.STARFIRE,Relic.FIREFLY,"入神时精准落锤再增加 3 张大成功签"),
    SPRING("泉上磨锋",Relic.WATER,Relic.STONE,"第六锤成剑时再增加 12% 剑值"),
    PHOENIX("丹凤朝阳",Relic.PLUME,Relic.COAL,"每次点燃入神再存 1 枚火种"),
    AFTERGLOW("余光不熄",Relic.CINDER,Relic.STARFIRE,"入神结束再留 1 格蓄能"),
    RAIN("及时雨",Relic.DEW,Relic.SUNSTONE,"淬赤日印再存 2 枚火种"),
    SHELLSONG("贝壳听潮",Relic.PEARL,Relic.SCALE,"护印生效时再存 2 枚火种"),
    ECLIPSE("日月相望",Relic.ORBIT,Relic.MERIDIAN,"精准命中两端或中心时，再加 3 张大成功签"),
    HIGHNOON("天极",Relic.MERIDIAN,Relic.PUPIL,"目光锁靶后精准落锤，再存 1 枚火种"),
    COURIER("风驰",Relic.SEAL,Relic.MAP,"加急委托酬金再提高 15%"),
    BAZAAR("夜市",Relic.AMULET,Relic.PURSE,"淬印作品出售时再多得 12%"),
    RIBBON("结彩",Relic.TASSEL,Relic.CHIME,"精准二连时再存 1 枚火种"),
    FEST("花朝",Relic.DRUM,Relic.ECHO,"每逢连续精准第四锤再多蓄能 1 格"),
    MOUNTAIN("青山",Relic.MOSS,Relic.WATER,"磁铁矿上砧时多蓄能 1 格"),
    JADE("璞玉",Relic.JADECORE,Relic.CRUCIBLE,"龙晶成剑时再增加 12% 剑值");

    fun active(game: ForgeGame) = game.count(a) > 0 && game.count(b) > 0
    fun completes(game: ForgeGame, addition: Relic): Boolean = game.count(addition) == 0 &&
        ((addition == a && game.count(b) > 0) || (addition == b && game.count(a) > 0))
}

val ForgeGame.quenchCost get() = ((if (tide == ForgeTide.VEIL) 2 else 4) - (if (RelicBond.TWINS.active(this)) 1 else 0) -
    (if(roadEffect==RoadEffect.MIST)2 else 0)-power(RelicPath.RIPPLE)-air.level(ShipKit.ROPE)).coerceAtLeast(1)
val ForgeGame.quenchRefund get()=minOf(quenchCost,familiar.bonus(Hearthling.RAY)+if(hammerVariant==24)1 else 0)
val ForgeGame.canQuench get() = phase == Phase.FORGE && (strikes >= 1 || tournament && charge==10) && temper == Temper.NONE &&
    !isFrenzy && charge in quenchCost..(if(tournament)10 else 9)
val ForgeGame.noLoss get() = isFrenzy || charge >= 10
val ForgeGame.sellValue: BigInteger get() = value.percent(100 + (if(strikes>=6)8*sample.rank(Mineral.AMBER) else 0) + (if(strikes>=6)5*lantern.rank(Keepsake.CITY) else 0) + 4*seal.rank(PrismSkill.TRADE) + (if(seat.premium)35 else 0) +
    12*power(RelicPath.DEALER)+(if(temper!=Temper.NONE)9*count(Relic.AMULET)+(if(RelicBond.BAZAAR.active(this))12 else 0) else 0)+
    (if (tide == ForgeTide.MARKET) 25 else 0) + 6 * count(Relic.PURSE)+4*studyLevel(CraftStudy.MARKET)+
    (if(strikes>=6)4*ink(SeasonSeal.MARKET)+8*cores.rank(HammerCore.SALE)+22*path.count(ForgePlan.WAGON)+12*count(Relic.FLAG) else 0)+
    (if(wish.light==5)10*wish.rank(LanternArt.MARKET) else 0)+(if(temper==Temper.AMBER)70 else 0)+when(roadEffect){RoadEffect.CARGO->45;RoadEffect.MARKET->20;else->0})
val ForgeGame.sunBonus get()=30+(if(hammerVariant==28)21 else 0)+5*count(Relic.SUNSTONE)+7*cores.rank(HammerCore.SUN)
val ForgeGame.surplusPercent get() = (if (tide == ForgeTide.AURORA) 85 else 70) + 3*power(RelicPath.DEALER) + if (RelicBond.PACT.active(this)) 5 else 0
val ForgeGame.successiveBonus get() = if (chain >= 2) (chain / 2).coerceAtMost(3) else 0
val ForgeGame.runeName get() = listOf("铁砧", "贡台", "遗物炉").getOrNull(rune) ?: "回响"
val ForgeGame.dragonAwake get() = phase == Phase.DRAGON && dragonHp <= 3

fun ForgeGame.methodForNextBlade(choice: ForgeMethod): ForgeGame =
    if (phase == Phase.MATERIAL && held < 0) copy(method = choice) else this

fun ForgeGame.quench(kind: Temper): ForgeGame {
    if (kind == Temper.NONE || !canQuench) return this
    if (kind==Temper.TIDE && ward && !tournament) return this
    if(kind==Temper.MOON && !moonKnown || kind==Temper.AMBER && !path.has(ForgePlan.AMBER)) return this
    val solar = kind == Temper.SUN
    val newValue = if (solar) value.percent(100 + sunBonus) else value
    val result = when(kind) {
        Temper.SUN -> "赤日金印 +$sunBonus% · 剑值升至 ${compactPoints(newValue)}，随后每锤损伤加 3 签。"
        Temper.MOON -> "月虹印 · 精准连击中，维持会转为成功。"
        Temper.AMBER -> "鎏金印 · 整剑卖价加 70%，进贡剑值少计 20%。"
        else -> "潮汐护印 · 抵住下一次损毁或损伤。"
    }
    val refund=quenchRefund+(if(hammerVariant==36 && kind==Temper.TIDE)2 else 0)
    val seeds=(count(Relic.DEW)+(if(solar && RelicBond.RAIN.active(this))2 else 0)).coerceAtMost(8-bonus)
    val energy=(charge-quenchCost+refund+2*power(RelicPath.SURGE)+(if(tournament && gala.set(Judge.WAVE))3 else 0)).coerceAtMost(10)
    return copy(temper = kind, ward = ward || kind==Temper.TIDE, charge = energy, value = newValue,
        bonus=bonus+seeds,best = best.max(newValue), last = result+(if(seeds>0)" 火种 +$seeds" else ""))
}

fun ForgeGame.chooseOrder(rush: Boolean): ForgeGame {
    if (tournament || phase != Phase.MATERIAL || held >= 0 || commissionPaid || blanks != startingBlanks) return this
    return copy(express = rush)
}

internal val ForgeGame.waitingForSeal get() = phase == Phase.DRAGON && echoRune >= 0

/** A short echo follows each of the final three seals. Mistakes spend a shield and restart that pair. */
internal fun ForgeGame.respondToSeal(slot: Int): ForgeGame {
    if(voyage) return reply(slot)
    if (phase != Phase.DRAGON || slot !in 0..2) return this
    if (slot != rune) {
        val lost = shields <= 1
        return copy(shields = (shields - 1).coerceAtLeast(0), phase = if (lost) Phase.LOST else phase,
            rune = if (waitingForSeal) echoRune else rune, echoRune = -1, sealChain = 0,
            last = if (lost) "最后一重护盾熄灭了。" else "错印 · 失去一重护盾，请看亮起的印记。")
    }
    val seed = advance()
    val target = (slot + 1 + ((seed ushr 32) % 2).toInt()) % 3
    if (dragonAwake && !waitingForSeal) {
        return copy(rng = seed, rune = target, echoRune = slot, last = "听到回响了。再点亮第二枚印记。")
    }
    val freed = dragonHp == 1
    val restored = !freed && sealChain == 2 && shields < 3
    return copy(dragonHp = dragonHp - 1, phase = if (freed) Phase.FREED else phase,
        rng = seed, rune = target, echoRune = -1, shields = if (restored) shields + 1 else shields,
        sealChain = (sealChain + 1) % 3,
        last = when {
            freed -> "契印尽碎，工坊重获自由。"
            restored -> "连续解开三印，重燃一重护盾。"
            dragonHp == 4 -> "龙灵苏醒，余下每道封印都需连点两枚符文。"
            else -> "印记已解开。留意下一道金光。"
        })
}
