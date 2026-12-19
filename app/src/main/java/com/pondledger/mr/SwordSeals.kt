package com.pondledger.mr

/** A sword owns its inscriptions. Deactivating a finish never clears its high score. */
class SwordSeals private constructor(private val marks: String, val active: Int) {
    constructor() : this(EMPTY, -1)

    val count: Int get() = marks.count { it != '-' }
    fun best(code: Int): Int = marks.getOrNull(code)?.let { SCORES.indexOf(it) } ?: -1

    fun record(code: Int, precise: Int): SwordSeals {
        if (code !in CODES.indices || precise !in SCORES.indices) return this
        if (precise <= best(code)) return wear(code)
        return SwordSeals(marks.replaceRange(code, code + 1, SCORES[precise].toString()), code)
    }

    fun wear(code: Int): SwordSeals {
        if (code == active || (code != -1 && best(code) < 0)) return this
        return SwordSeals(marks, code)
    }

    override fun equals(other: Any?) = other is SwordSeals && active == other.active && marks == other.marks
    override fun hashCode() = 31 * marks.hashCode() + active

    // One active code + 27 fixed score positions. A damaged position cannot shift the others.
    internal fun encode(): String = (CODES.getOrNull(active) ?: '-') + marks

    companion object {
        private const val CODES = "0123456789abcdefghijklmnopq"
        private const val SCORES = "0123456789abc"
        private val EMPTY = "-".repeat(CODES.length)

        internal fun decode(raw: String?): SwordSeals {
            if (raw == null || raw.length != CODES.length + 1) return SwordSeals()
            val scores = buildString(CODES.length) {
                for (i in CODES.indices) append(raw[i + 1].takeIf { it in SCORES } ?: '-')
            }
            return SwordSeals(scores, -1).wear(CODES.indexOf(raw[0]))
        }

        // Persisted order is blade × 9 + trim × 3 + light. In each group the inks are
        // 朱焰, 碧潮, 紫电. Keep this table independent of the order of the game menus.
        private val titles = listOf(
            "长明昼火", "丹霞入海", "赤霄鸣雷",
            "霞照龙鳞", "烛海生潮", "焚江掣电",
            "流火飞星", "天火渡津", "赤龙破夜",

            "金鳞跃日", "金波映月", "金蛟引雷",
            "青川衔炬", "沧海澄澜", "碧落听雷",
            "鲛绡映火", "烟波过雨", "渊龙唤霆",

            "紫阙朝阳", "银河落水", "玉殿惊雷",
            "星汉流萤", "星河泛槎", "霜电穿云",
            "紫微烛夜", "星渚潮生", "九霄奔雷"
        )
        fun title(code: Int): String = titles.getOrNull(code) ?: "原色"

        // RGB as consumed by ForgeAppearance. Dark leather, saturated enamel and luminous
        // tracery stay distinct even when all three strikes use the same ink.
        private val blades = intArrayOf(0xFF371C, 0x00ACDD, 0x913BFF)
        private val grips = intArrayOf(0x881735, 0x04596B, 0x45167E)
        private val trims = intArrayOf(0xFFCB20, 0x48FF99, 0xFF3CAE)
        private val lights = intArrayOf(0xFF8360, 0x47FFFF, 0xEE9FFF)

        fun color(ink: Int, stage: Int): Int = when (stage) {
            0 -> blades
            1 -> trims
            2 -> lights
            else -> null
        }?.getOrNull(ink) ?: 0xB5BED0

        /** Negative code or no applied layers restores the exact original, including star glaze. */
        fun preview(base: BladeLook, code: Int, stages: Int = 3, master: Boolean = false): BladeLook {
            val depth = if (code in CODES.indices) stages.coerceIn(0, 3) else 0
            val id = if (depth > 0) code else -1
            val gold = depth == 3 && master
            if (base.sealCode == id && base.sealStages == depth && base.masterSeal == gold) return base
            return base.copy(sealCode = id, sealStages = depth, masterSeal = gold)
        }

        internal fun tint(original: ForgeAppearance, code: Int, stages: Int): ForgeAppearance {
            if (code !in CODES.indices || stages <= 0) return original
            return original.copy(
                body = blades[code / 9], secondary = grips[code / 9],
                trim = if (stages >= 2) trims[code / 3 % 3] else original.trim,
                glow = if (stages >= 3) lights[code % 3] else original.glow
            )
        }
    }
}
