package com.pondledger.mr

import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

internal fun BigInteger.percent(numerator: Int, denominator: Int = 100): BigInteger =
    (this * numerator.toBigInteger() + (denominator / 2).toBigInteger()) / denominator.toBigInteger()

fun points(n: BigInteger): String = NumberFormat.getIntegerInstance(Locale.US).format(n)
fun points(n: Long): String = points(n.toBigInteger())
fun compactPoints(n: BigInteger): String {
    val digits = n.abs().toString()
    if (digits.length <= 6) return points(n)
    val sign = if (n.signum() < 0) "−" else ""
    val group = (digits.length - 1) / 4
    val units = listOf("", "万", "亿", "兆", "京", "垓")
    if (group >= units.size) return "$sign${digits.first()}.${digits.substring(1, 4)}×10^${digits.length - 1}"
    val lead = digits.length - 4 * group
    val fraction = digits.substring(lead, lead + 1)
    return sign + digits.take(lead) + (if (fraction == "0") "" else ".$fraction") + units[group]
}

enum class SkinSlot(val title: String) {
    HAMMER("锻锤"), BENCH("锻造台"), TRAY("矿料架"), TRIBUTE("贡台"),
    RELIC("遗物炉"), BOARD("读数板"), RACK("藏剑架")
}

data class ForgeAppearance(val body: Int, val secondary: Int, val trim: Int, val glow: Int, val shape: Int, val motif: Int)

private val palettes = listOf(
    listOf(0xFFAA13, 0x8E2040, 0xFF5031, 0x00FFDC),
    listOf(0xF5233A, 0x75104D, 0xFFAD10, 0xFFEF23),
    listOf(0x00D7D5, 0x096D80, 0xFFC128, 0x35FF91),
    listOf(0x2E79F5, 0x393599, 0x12EEFF, 0xFF36B7),
    listOf(0xEF269D, 0x741889, 0xFFAB20, 0x33FFFF),
    listOf(0x14DF73, 0x097655, 0xFFCF22, 0x8BFF26),
    listOf(0x9941FF, 0x622183, 0x16DFEC, 0xFF62AC),
    listOf(0xFF631C, 0x91351D, 0xFFE51C, 0x30ECFF)
)
private val familyNames = listOf("曜金","赤焰","碧潮","霆蓝","绯霞","翡翠","紫电","熔橙")
private fun appearance(palette: Int, shape: Int, motif: Int): ForgeAppearance {
    val tone = palettes[palette]
    return ForgeAppearance(tone[0], tone[1], tone[2], tone[3], shape, motif)
}
data class BladeLook(val seed: Long) {
    private val mixed = (seed xor (seed ushr 29)) * -7046029254386353131L
    private fun part(shift: Int, limit: Int) = ((mixed ushr shift) % limit.toLong()).toInt()
    val appearance: ForgeAppearance = run {
        val rng = java.util.Random(mixed)
        val palette = palettes[part(5, palettes.size)]
        // Perturb hue rather than averaging complementary RGB values into grey.
        fun dye(index: Int): Int {
            val rgb = palette[index]
            val r = (rgb ushr 16 and 255) / 255.0
            val g = (rgb ushr 8 and 255) / 255.0
            val b = (rgb and 255) / 255.0
            val peak = maxOf(r,g,b)
            val range = peak-minOf(r,g,b)
            val sector = when (peak) { r -> (g-b)/range; g -> 2+(b-r)/range; else -> 4+(r-g)/range }
            val hue = (sector + 6.0 + (rng.nextDouble()-.5)*.68) % 6.0
            val sat = (range/peak + .18*(rng.nextDouble()-.4)).coerceIn(.74,1.0)
            val value = (peak*(.90+rng.nextDouble()*.17)).coerceIn(if (index==1) .38 else .84,1.0)
            fun channel(offset:Int):Int {
                val k = (offset + hue) % 6
                return (255 * value * (1-sat*minOf(k,4-k,1.0).coerceAtLeast(0.0))+.5).toInt()
            }
            return (channel(5) shl 16) or (channel(3) shl 8) or channel(1)
        }
        ForgeAppearance(dye(0), dye(1), dye(2), dye(3), part(19,4), part(35,4))
    }
    val formName get() = listOf("脊刃长剑","叶脉阔剑","弯月佩刀","焰纹仪剑")[appearance.shape]
    val styleName get() = familyNames[part(5, palettes.size)] +
        listOf("·流线","·星刻","·鳞纹","·羽纹")[part(35, 4)]
}

data class ForgeSkin(val slot: SkinSlot, val variant: Int, val title: String, val detail: String, val price: BigInteger) {
    val id get() = "${slot.name.lowercase(Locale.ROOT)}-$variant"
    val appearance get() = if (slot == SkinSlot.HAMMER)
        if (variant/3 == 0) ForgeAppearance(0x738399,0x843B29,0xF7A627,0xFF5A24,variant%3,0)
        else appearance(listOf(0, 5, 3)[variant / 3], variant % 3, variant / 3)
        else when (variant) {
            1 -> ForgeAppearance(0x228577,0x644634,0xE4B45F,0x86D7AE,1,1)
            2 -> ForgeAppearance(0x354F94,0x364553,0xBFCCD7,0x80ADF5,2,2)
            else -> ForgeAppearance(0x986849,0x414952,0xC79B61,0xD3AF79,0,0)
        }
    companion object {
        val catalog: List<ForgeSkin> = buildList {
            val profiles = listOf("横头锻锤", "球头锤", "双面方锤")
            val effects = listOf("均衡锻打", "精准升值额外 +12%", "大成功和损伤各加 3 签")
            val coats = listOf("原钢铜", "翠鳞珐琅", "青金嵌银")
            val coatEffects = listOf("", "，升值额外 +6%", "，损伤减 2 签")
            val prices = listOf(0L, 180L, 400L, 900L, 2800L, 9500L, 32000L, 160000L, 950000L)
            for (i in prices.indices) add(ForgeSkin(SkinSlot.HAMMER, i, "${coats[i/3]}·${profiles[i%3]}",
                effects[i%3] + coatEffects[i/3], prices[i].toBigInteger()))
            for (slot in SkinSlot.entries.drop(1)) {
                add(ForgeSkin(slot, 0, "炉匠原装·${slot.title}", "橡木、拉丝黄铜与铁灰五金，六件工位通用的免费外观", BigInteger.ZERO))
                val jade = when(slot) {
                    SkinSlot.BOARD -> "扇冠、描金侧框与翠色珐琅"
                    SkinSlot.RACK -> "拱顶屏风、六扇翠羽衬板与黄铜剑钩"
                    SkinSlot.TRAY -> "三格翠釉矿床与扇贝形靠背"
                    else -> "弧肩台面、铜脉扇饰与束腰木柱"
                }
                val lapis = when(slot) {
                    SkinSlot.BOARD -> "折角银框与青金罗盘冠"
                    SkinSlot.RACK -> "折角星图屏、六席剑托与银色星盘"
                    SkinSlot.TRAY -> "三座八角青金料座与银色护栏"
                    else -> "切角青金台面、罗盘嵌件与桁架脚"
                }
                add(ForgeSkin(slot, 1, "翠羽珐琅·${slot.title}", jade, (150L * slot.ordinal).toBigInteger()))
                add(ForgeSkin(slot, 2, "青金星仪·${slot.title}", lapis, (2200L * slot.ordinal).toBigInteger()))
            }
        }
        private val byId = catalog.associateBy { it.id }
        fun find(id: String) = byId[id]
        fun standard(slot: SkinSlot) = catalog.first { it.slot == slot && it.variant == 0 }
    }
}
data class CollectedSword(
    val id: String, val name: String, val grade: Int, val value: BigInteger, val ore: Int, val look: BladeLook,
    val forgedDay: Int = 0, val makerMarks: Int = 0, val temper: Temper = Temper.NONE, val favorite: Boolean = false
)

enum class CraftStudy(val title: String, val effect: String) {
    HEARTH("余火风箱", "每层让新坯自带一格蓄能"),
    SCALES("星纹秤", "每层让进贡时的剑值多计 6%"),
    CLOCK("摆轮钟", "每层将入神延长 0.3 秒")
}

data class Guild(val stamps: Int = 0, val earned: Int = 0, val ranks: List<Int> = List(CraftStudy.entries.size) { 0 }) {
    fun level(study: CraftStudy) = ranks[study.ordinal]
    fun price(study: CraftStudy) = listOf(1, 3, 6).getOrNull(level(study))
    fun credit(amount: Int) = if (amount <= 0) this else copy(stamps = stamps + amount, earned = earned + amount)
    fun study(technique: CraftStudy): Guild {
        val cost = price(technique) ?: return this
        if (cost > stamps) return this
        val upgraded = ranks.toMutableList()
        upgraded[technique.ordinal]++
        return copy(stamps = stamps - cost, ranks = upgraded)
    }
    val title get() = when {
        earned >= 30 -> "大工匠"
        earned >= 14 -> "铸印师"
        earned >= 6 -> "掌炉师"
        earned >= 1 -> "见习匠"
        else -> "学徒"
    }
}

data class ForgeAccount(
    val coins: BigInteger = BigInteger.ZERO,
    val record: BigInteger = BigInteger.ZERO,
    val collection: List<CollectedSword> = emptyList(),
    val ownedSkins: Set<String> = SkinSlot.entries.map { ForgeSkin.standard(it).id }.toSet(),
    val equipped: Map<SkinSlot,String> = emptyMap(),
    val relicPool: List<Int> = List(Relic.entries.size){0},
    val selectedRelics: List<Int> = List(Relic.entries.size){0},
    val displaySwordId: String? = null,
    val sourceSlot: Int? = null,
    val achievements: Set<ForgeAchievement> = emptySet(),
    val guild: Guild = Guild()
) {
    val displaySword get() = collection.firstOrNull { it.id == displaySwordId }
    val exhibition get() = collection.sortedByDescending { it.favorite }
    fun pinSword(id: String): ForgeAccount {
        val chosen = collection.firstOrNull { it.id == id } ?: return this
        if (!chosen.favorite && collection.count { it.favorite } >= 6) return this
        return copy(collection = collection.map { if (it.id == id) it.copy(favorite = !it.favorite) else it },
            displaySwordId = id)
    }
    fun earn(amount: Int) = if (amount > 0) copy(guild = guild.credit(amount)) else this
    fun equippedSkin(slot: SkinSlot) = equipped[slot]?.let(ForgeSkin::find)?.takeIf { it.slot == slot && it.id in ownedSkins } ?: ForgeSkin.standard(slot)
    fun buy(id: String): ForgeAccount {
        val skin = ForgeSkin.find(id) ?: return this
        if (id in ownedSkins || coins < skin.price) return this
        return copy(coins = coins - skin.price, ownedSkins = ownedSkins + id)
    }
    fun equip(id: String): ForgeAccount {
        val skin = ForgeSkin.find(id) ?: return this
        return if (id in ownedSkins) copy(equipped = equipped + (skin.slot to id)) else this
    }
    fun workshopSetPrice(variant: Int): BigInteger = ForgeSkin.catalog
        .filter { it.slot != SkinSlot.HAMMER && it.variant == variant && it.id !in ownedSkins }
        .fold(BigInteger.ZERO) { sum, skin -> sum + skin.price }

    fun equipWorkshopSet(variant: Int): ForgeAccount {
        val items = ForgeSkin.catalog.filter { it.slot != SkinSlot.HAMMER && it.variant == variant }
        if (items.isEmpty() || items.all { equippedSkin(it.slot).id == it.id }) return this
        val cost = workshopSetPrice(variant)
        if (coins < cost) return this
        return copy(coins = coins - cost, ownedSkins = ownedSkins + items.map { it.id },
            equipped = equipped + items.associate { it.slot to it.id })
    }
    fun changeInheritance(relic: Relic, delta: Int): ForgeAccount {
        val i = relic.ordinal
        if (delta != 1 && delta != -1) return this
        val n = selectedRelics[i] + delta
        if (n !in 0..relicPool[i] || selectedRelics.sum() + delta > 5) return this
        return copy(selectedRelics = selectedRelics.toMutableList().also { it[i] = n })
    }
    fun remember(game: ForgeGame) = if (record >= game.best) this else copy(record = game.best)
    fun inheritanceFrom(slot: Int?, source: ForgeGame?): ForgeAccount {
        val missing = source == null || slot == null || slot !in 0..2
        val chosen = if (missing) null else slot
        val pool = List(Relic.entries.size) { if (missing) 0 else source!!.relics[it].coerceIn(0,5) }
        val picks = pool.mapIndexed { i,n -> if (chosen == sourceSlot) selectedRelics[i].coerceIn(0,n) else 0 }
        return if (chosen == sourceSlot && pool == relicPool && picks == selectedRelics) this
            else copy(sourceSlot = chosen,relicPool = pool,selectedRelics = picks)
    }
    fun clearInheritance(relic: Relic): ForgeAccount {
        if (selectedRelics[relic.ordinal] == 0) return this
        return copy(selectedRelics=selectedRelics.toMutableList().also { it[relic.ordinal]=0 })
    }
}

/** Both parts of a transaction are persisted in the same SharedPreferences edit. */
internal data class ForgeLedger(val game: ForgeGame, val account: ForgeAccount) {
    fun sell(): ForgeLedger {
        if (game.phase != Phase.FORGE) return this
        return ForgeLedger(game.spendSword("出售${game.swordName}，账户 +${compactPoints(game.sellValue)}。今日贡盘未增加。"),
            account.copy(coins = account.coins + game.sellValue, record = maxOf(account.record, game.value)))
    }
    fun collect(): ForgeLedger {
        if (game.phase != Phase.FORGE || game.bladeStage == BladeStage.BLANK) return this
        val sword = CollectedSword(java.util.UUID.randomUUID().toString(), game.swordName, game.grade, game.value, game.ore, game.look,
            game.day, game.bladePrecisionHits, game.temper)
        return ForgeLedger(game.spendSword("${sword.name}收入藏剑架，已按完整装饰陈列。"),account.copy(
            collection = listOf(sword) + account.collection, displaySwordId = sword.id, record = maxOf(account.record, game.value)))
    }
    fun bell(): ForgeLedger {
        if (game.phase != Phase.DUSK) return this
        return ForgeLedger(game.ringBell(),account.copy(coins = account.coins + game.surplusPayout).earn(game.bellStamps))
    }
}
