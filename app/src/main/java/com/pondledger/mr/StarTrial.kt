package com.pondledger.mr

import java.time.LocalDate
import kotlin.math.abs

/** Each numeral indexes one of the same five contact positions used by contract forging. */
enum class StarChart(val title: String, val subtitle: String, val interval: Int, private val path: String) {
    DAWN("晨星", "循序滑向两端", 1500, "123432101232"),
    WAVE("潮汐", "来回起伏，留意折返", 1250, "0123432121012321"),
    FEATHER("风羽", "越过一格再回到中央", 1100, "02421310243102421320"),
    CROWN("星冠", "高低交错，连续换向", 950, "203142031420423120314203"),
    WYRM("龙吟", "先扫过全刃，再回身折返", 800, "0123420134210420314201234312"),
    DAILY("今日星图", "按本地日期每天换一条星轨", 1000, "");

    fun notes(day: Long): String {
        if (this != DAILY) return path
        val generator = java.util.Random(day xor 0x4E434F4D4554L)
        return buildString {
            var lane = 2
            repeat(24) {
                append(lane)
                lane = (lane + 1 + generator.nextInt(4)) % 5
            }
        }
    }
    val palette get() = StarGlaze.entries[ordinal]
    val award get() = 100 + 50 * ordinal
    // Permanent editions. The seed fixes both the silhouette and filigree of an award.
    val keepsake by lazy {
        BladeLook(when (this) {
            DAWN -> 25430L
            WAVE -> 25426L
            FEATHER -> 25437L
            CROWN -> 25448L
            WYRM -> 25755L
            DAILY -> 25423L
        },ordinal)
    }
}

enum class StarGlaze(val title: String, val body: Int, val grip: Int, val trim: Int, val glow: Int) {
    DAWN("曙光琉璃", 0xFF773A,0x65235C,0xFFE284,0x56FFF0),
    WAVE("深海月珀", 0x1976EB,0x193E70,0x7AF8FD,0xF3FC9C),
    FEATHER("孔雀流羽", 0x10C4A2,0x18314B,0xFFD665,0x88FF6A),
    CROWN("紫晶王冕", 0x8945FC,0x551958,0xFFC247,0xFF68DA),
    WYRM("赤龙星焰", 0xFA184E,0x351F35,0xFF9E17,0xE8FF57),
    DAILY("北极天光", 0x2E3589,0x4C2469,0x27DAB2,0x93FEFF),
    MASTER("万象鎏金", 0xFFBF27,0x523780,0xE6F6FF,0xF65AFE),
    PRISM("虹断天河", 0x16EBEF,0x362F91,0xF949BB,0xFFFD83),
    ECLIPSE("日蚀流火", 0xC235FD,0x3B1845,0xFF8E16,0x41FFE0),
    COMET("彗尾霜华",0x5361FB,0x231748,0xF6E6B8,0x00FFEF),
    CHART("浮灯星海",0x19D8FF,0x27144E,0xFEEA55,0xFF4684),
    SKYMAIL("邮路晴风",0x11EBA5,0x2A2761,0xFFFADA,0xF65524),
    FIREWORK("百港烟花",0xFB225A,0x35318D,0xFFD133,0x2CFFF1),
    APRICOT("窑变春杏",0xFF6624,0x63152E,0xFAFFA1,0xA1F547),
    GILDED("雪里金枝",0xE2F9FF,0x7D0043,0xFFA31C,0xFF1549),
    TICKTOCK("旧钟铜羽",0xCB7328,0x3A263D,0xFFE25E,0x00FEC4),
    LETTER("未寄流霞",0xFB3AB7,0x430C77,0xE3FDFF,0xFFD923),
    FESTIVAL("上元花灯",0xFF283C,0x531C74,0xFFE843,0x47FFEE),
    SAFFRON("橘糖晚市",0xFD7805,0x742546,0xFFE640,0x83FF89),
    WHALE("鲸落天蓝",0x1378FF,0x2B237D,0x58FFDC,0xFFED51),
    IRIS("蝶翅幻彩",0xA435FA,0x161E6A,0xFF5ABE,0x53FFF8),
    LANTERN("焰火金街",0xD90E79,0x591256,0xFFD937,0xFBFF6D),
    KITE("风过晴川",0x00E6AA,0x1555B8,0xF5FF49,0xFF70B3),
    NEBULA("星河初晓",0x5139FF,0x432058,0xFA9133,0xFF56F6),
    CORAL("绯红珊瑚",0xFF2856,0x650B6B,0xFFCB3C,0xFFD49B),
    CONCH("虹贝晚霞",0xE833FA,0x552378,0xFFD15B,0x42FFDA),
    MOONSEA("月涌沧海",0x2149F1,0x15104B,0x63E7FF,0xFF89FC),
    MANTA("青空飞鱼",0x1BDFB8,0x0D398E,0xFFC345,0xE5FF68),
    ABYSS("鲛宫夜宴",0x9213FF,0x3D166A,0xFF8A17,0x38FFE1),
    PEARL("万里明珠",0xACE9FF,0x202375,0xFFD142,0xFF4399),
    COPPER_CLOUD("铜山云火",0xF97021,0x542537,0xFFE267,0x44FFFF),
    AZURE_WING("青翎凌风",0x00E6BA,0x184487,0xFFEF89,0xE4FF46),
    RED_SUN("赤霄飞焰",0xFF153C,0x630969,0xFFA900,0x5BF1FF),
    MOONFALL("泷月垂珠",0x377BFF,0x2D207C,0xAFFEFE,0xFF6EFB),
    STARLIGHT("琢星琉璃",0xBB31FF,0x412099,0xFFD936,0x77FFDE),
    PHOENIX("凤台朝阳",0xFF197D,0x591842,0xFFF163,0xFD6D02),
    DEWDROP("荷间清露",0x00F3D4,0x006677,0xFFEF7A,0xFF66E4),
    VERMILION_SKY("胭脂暮云",0xFF323C,0x721052,0xFFE144,0xFF85FA),
    SAPPHIRE_SKY("碎星夜海",0x4741F4,0x3B1467,0x2EFCFF,0xFDFF7C),
    PEONY("洛城花雨",0xFF50D5,0x922972,0xFFE77A,0x2CFFCA),
    PETALS("桃花照水",0xFF4E90,0x922264,0xFFDC5C,0x56FFD3),
    LOTUS_SKY("雨过荷塘",0x06EFA6,0x006E89,0xFFE961,0xFF65BC),
    MAPLE("枫染千山",0xFF4815,0x8C1333,0xFFE34D,0x74FFFF),
    FROST_WHEEL("霜轮月白",0x4DCBFF,0x1F2AB9,0xF1FFFF,0xCD68FF),
    YEAR("流年锦绣",0xC447FF,0x6E1879,0xFFE24B,0x4DFFDF),
    COPPERBELL("晨钟流金",0xFFA832,0x592742,0xFFF68B,0x33FFE4),
    LATEBELL("暮钟蔷薇",0xFA215C,0x681D69,0xFFCE56,0xB7FFFF),
    NIGHTTRAIN("银河快车",0x2464FF,0x281566,0x4DFFFA,0xFF5ADD),
    EVERDAWN("长明之城",0x12EEBB,0x083E8F,0xFFBE3C,0xFFFF8F),
    FIRSTLIGHT("晨星入盏",0xFF7733,0x582466,0xFFE335,0x58FFFF),
    RIVERROAD("翠火连街",0x13F3C8,0x172F75,0xFFC859,0xFE4CDC),
    GEMINI("双星交辉",0x9855FC,0x3A1672,0x57FAFF,0xFFF426),
    MOONGLASS("月镜花影",0xFF258C,0x36125B,0xFFEA76,0x21FFE4),
    FLOCK("雁踏霜天",0x2974FF,0x24135E,0xACEBFF,0xFF8CD5),
    COSMOS("万象极光",0x3AFF83,0x143C73,0xF9EF40,0xFD37FF),
    GALAXY("万星归一",0x421BFF,0x580987,0xFFED83,0x26FFF4),
    INKSTONE("丹心照雪",0xFD2847,0x271551,0xFFF9DA,0xF5CC32),
    SORCERER("紫气东来",0xAC22FF,0x17127C,0xFEA729,0x62FFE0),
    PARADE("绛灯映碧",0xF421AC,0x561859,0x35FBCA,0xFFFF3C),
    MARINE("海上生辉",0x2FBCFE,0x18158C,0xEAFFF9,0x90FF53),
    LOTUSBUD("时雨成花",0x1CFF87,0x27276D,0xFFDB43,0xFA3AB2),
    MILKYWAY("星海无边",0xFF9D09,0x370F9D,0x04E2FC,0xFF47C6),
    GARDEN_RED("红玉初绽",0xFF1946,0x400931,0xFFA900,0x6EE3FF),
    GARDEN_SNOW("飞霜流萤",0x8AEAFF,0x180E6F,0xEEEFFF,0xF42BED),
    GARDEN_SUN("曜日金葵",0xFFAB0C,0x933114,0xFFF055,0xFF2B6A),
    GARDEN_MOON("紫月鸣兰",0xBA18FF,0x261F8E,0xEDFAFF,0x3EFFDA),
    GARDEN_JADE("翡翠春深",0x43FD33,0x093343,0xFFF451,0x3EFFF7),
    GARDEN_MIDNIGHT("七色花灯",0x6122EA,0x2B0858,0xFE35B0,0x12FFE9),
    FIREBIRD("朱羽朝阳",0xFF2708,0x8C0959,0xFFCB12,0xFFFF82),
    TURTLE("碧海玄甲",0x00EFE4,0x07256D,0xFFB635,0x46FF96),
    KIRIN("青麟含春",0x45F332,0x095C47,0xFFF685,0xFF48BB),
    PANTHER("星豹踏月",0xA424FF,0x260A86,0x81FAFF,0xFF40AC),
    GUARDIANS("四灵流彩",0xFE196B,0x360091,0xFFE41A,0x07FFE7),
    FOURTEEN("万印归心",0x0070FF,0x2D0069,0xFF5A15,0xBBFF26),
    PACT("琉璃百兽",0xD8FA04,0x096B7B,0xFF5092,0x73FEFF),
    TEAFOX("山茶流火",0xFF3624,0x790048,0xFFCC09,0x47FFE5),
    INKOWL("深空秘墨",0x6322FF,0x091456,0x30E9FC,0xFFF629),
    GREENPANDA("嫩竹沁玉",0x04D978,0x024951,0xC8FF13,0xFFB132),
    BLOOMCRANE("丹霞飞花",0xFF288E,0x821147,0xFFF5B7,0x29F7E2),
    SEADRAGON("潮音龙焰",0x00B2F6,0x221875,0xFFC309,0x75FF76),
    MAPLESTAG("金枫拾秋",0xFF8C02,0x852200,0xFFFF53,0x01F9C3),
    DREAMCAT("锦月幻夜",0xDA16FF,0x460D7D,0x4AEEFF,0xFFF948),
    SUNLION("旭日焚金",0xFFE600,0x9D2001,0xFF5222,0x5BF9FF),
    MARKET_DAWN("东街拂晓",0xFF4997,0x371398,0xFFBD26,0x94FAFF),
    MARKET_DUSK("西市落霞",0x7F30FF,0x112E69,0xFF4368,0xFFE31A),
    STREET("花灯结彩",0xFF2156,0x6400A9,0x12F5A3,0xFFF741),
    SUNCOURT("万国鎏金",0x0FF4E9,0x0A408B,0xFFE603,0xFC407D),
    GEODE("幽谷晶泉",0x09FF9E,0x013154,0xFFE21E,0x08F6FF),
    FIRESKY("日熔琉璃",0xFF480D,0x93035D,0xF3FF1D,0x07FFCE),
    TOURMALINE("霓虹星脉",0xFF0085,0x340D8B,0x13FFE7,0xFFFD4F),
    GATE("晨钟鎏光",0xFF8518,0xB50C54,0xFFE23B,0xB4FFFA),
    SKY_CONCH("碧海星螺",0x01F0FC,0x034677,0xFFFDEB,0xFF468A),
    LOTUS_CROWN("莲心浮翠",0x7FF100,0x10453C,0xFFCF1E,0x1EFAFB),
    CALDERA_RING("焰山赤霄",0xFF3824,0x4E0A35,0xFFC007,0xFEFF4A),
    GLACIER("冰原流萤",0xD1FAFF,0x09279C,0x04FF7E,0x28DEFF),
    DREAMFLY("幻蝶紫梦",0xAF36FC,0x271073,0xFF8CC7,0x18FFFA),
    HOURGLASS("时砂碎金",0xFFC628,0x51214C,0xFF671A,0xFFFBCC),
    MOONWHALE("沧溟月华",0x2067FB,0x12084B,0xA3F3FF,0x16FFCE),
    BLOSSOMS("绮云桃夭",0xFF309A,0x700751,0xFFE08A,0xF9F8FF),
    SOVEREIGN("蚀日王辉",0xFFB100,0x150937,0xFA1A57,0xFFE60F),
    STORM("紫霄鸣雷",0x4734FE,0x200D6C,0xFFB700,0x0CFFFF),
    MEADOW("花信春风",0x06D2AA,0x153469,0xFFB617,0xFF4086)
}

internal fun forgeDay() = LocalDate.now().toEpochDay()

internal enum class StarGrade(val symbol: Char, val label: String, val points: Int) {
    PERFECT('P',"正拍精准",1000), TRUE('T',"精准",700), EDGE('E',"擦边",350), MISS('M',"漏拍",0);

    companion object {
        fun from(letter: Char) = entries.firstOrNull { it.symbol == letter } ?: MISS
    }
}

internal fun trackScore(marks: String) = marks.sumOf { StarGrade.from(it).points }
internal fun trackStars(marks: String): Int {
    if (marks.isEmpty()) return 0
    val avg = trackScore(marks) / marks.length
    return when { avg >= 880 -> 3; avg >= 620 -> 2; avg >= 320 -> 1; else -> 0 }
}
internal fun trackCombo(marks: String): Int {
    var best=0
    var chain=0
    for (letter in marks) {
        chain=if (letter=='P' || letter=='T') chain + 1 else 0
        best=maxOf(chain,best)
    }
    return best
}

/** No wall-clock or monotonic timestamps are persisted. Re-entering a track always gives a fresh pickup. */
internal data class StarRun(
    val chart: StarChart,
    val day: Long,
    val practice: Boolean,
    val marks: String = "",
    val offsets: List<Int> = emptyList(),
    val eyeHits: Int = 0,
    val strikes: Int = 0,
    val focusBits: Int = 0
) {
    val notes = chart.notes(day).let { path ->
        if (practice && focusBits!=0) path.filterIndexed { i,_ -> focusBits and (1 shl i)!=0 } else path
    }
    val rehearsal get() = practice && focusBits!=0
    val canRehearse get() = finished && !practice && marks.any { it=='E' || it=='M' }
    fun rehearse(): StarRun? {
        if (!canRehearse) return null
        // Include the neighbouring transitions, merging overlaps to avoid repeated fragments.
        var selected=0
        marks.forEachIndexed { i,m ->
            if (m=='M' || m=='E') for (j in (i-1)..(i+1)) {
                if (j in notes.indices) selected=selected or (1 shl j)
            }
        }
        return StarRun(chart,day,true,focusBits=selected)
    }
    val index get() = marks.length
    val finished get() = index >= notes.length
    val lane get() = notes.getOrNull(index)?.digitToInt() ?: 2
    val span get() = chart.interval
    val window get() = span * 39 / 100
    val perfect get() = minOf(165,span * 16 / 100)
    val score get() = trackScore(marks)
    val stars get() = trackStars(marks)
    val chain get() = marks.takeLastWhile { it == 'P' || it == 'T' }.length
    val early get() = offsets.count { it < -perfect }
    val late get() = offsets.count { it > perfect }
    val patternName get() = chart.title + (if (chart == StarChart.DAILY) " · " + LocalDate.ofEpochDay(day) else "") +
        if (rehearsal) " · 错拍复练" else ""
    fun miss() = if (practice || finished) this else copy(marks=marks+"M", offsets=offsets+0)
    fun hit(offset: Int, precise: Boolean, eyes: Boolean): StarRun {
        if (finished || (!practice && abs(offset) > window)) return this
        if (practice && !precise) return copy(strikes=strikes+1)
        val hit = when {
            !precise -> StarGrade.EDGE
            practice || abs(offset) <= perfect -> StarGrade.PERFECT
            else -> StarGrade.TRUE
        }
        return copy(marks=marks+hit.symbol,offsets=offsets+offset, strikes=strikes+1,
            eyeHits=eyeHits+if (precise && eyes) 1 else 0)
    }
}

/** The chart runs on the elapsed-realtime clock. Animation frames never determine the next deadline. */
internal class StarConductor(initial: StarRun) {
    var run = initial
        private set
    var due: Long? = null
        private set
    var beat = -1
        private set
    private var beatAt:Long?=null
    var last = if (run.practice) "敲中亮点才前进，不限时。" else "先敲一锤起拍，这一锤不计分。"
        private set
    val armed get() = run.practice || due != null
    fun advance(now: Long, compensation: Int = 0): Boolean {
        val deadline=due ?: return false
        if (run.finished) return false
        var next=deadline
        while (!run.finished && now-compensation > next + run.window) {
            run=run.miss()
            next+=run.span
            last="漏拍 · 看下一颗星"
        }
        due=next
        // Early contact advances the next target immediately. Keep the audible pulse on its own grid.
        val pulse=beatAt ?: return false
        if (run.finished || now<pulse) return false
        val beats=(now-pulse)/run.span+1
        beatAt=pulse+beats*run.span
        beat+=beats.toInt()
        return true
    }
    fun strike(now: Long, precise: Boolean, eyes: Boolean): StarGrade? {
        if (run.finished) return null
        if (!armed) {
            due=now+run.span
            beatAt=due
            beat=run.index-1
            last="已起拍 · 光圈收拢时落锤"
            return null
        }
        val delta=(now-(due ?: now)).coerceIn(-10000L,10000L).toInt()
        if (!run.practice && delta < -run.window) {
            last="太早了 · 再等一拍"
            return null
        }
        if (!run.practice && delta > run.window) {
            // The physical strike referred to the expired target. Never reinterpret it on a new lane.
            advance(now)
            return null
        }
        val before=run.index
        run=run.hit(delta,precise,eyes)
        if (before==run.index) {
            last="请瞄准发亮的星点"
            return null
        }
        due=due?.plus(run.span)
        val mark=StarGrade.from(run.marks.last())
        last=when {
            run.practice -> "命中 · 下一颗星"
            mark==StarGrade.EDGE -> "节奏对了，再靠近光环一些"
            mark==StarGrade.PERFECT -> "正拍精准 · ${run.chain} 连"
            delta<0 -> "精准 · 早 ${-delta} ms"
            else -> "精准 · 晚 $delta ms"
        }
        return mark
    }
}
