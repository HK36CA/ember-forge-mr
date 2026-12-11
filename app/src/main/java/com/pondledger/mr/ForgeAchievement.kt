package com.pondledger.mr

enum class ForgeAchievement(val title: String, val requirement: String, val secretHint: String? = null) {
    FIRST_STRIKE("开炉第一锤", "让第一块剑胚显出剑型。"),
    FINISHED("出炉见真色", "将一把剑锻至第六锤，完成精饰。"),
    PRECISE("锤眼相应", "在同一份契约内累计打出十二记精准锤。"),
    EYE_HAMMER("目光落处", "用眼动锁定钢面靶点，再亲自挥锤敲中剑身。"),
    FRENZY("炉火入神", "亲手敲响触发狂热入神的那一锤。"),
    COMMISSION("如约交货", "完成一份当日委托。"),
    COLLECTOR("架上有剑", "第一次把一把剑收入藏剑架。"),
    FOUR_FORMS("四刃同堂", "在藏剑架上集齐四种不同剑型。"),
    HAMMER("好钢配好锤", "在商店买下一款非初始锤子。"),
    FREED("龙印已破", "在契约终章击破最后一道龙印。"),
    CHAIN("星火相连", "在同一把剑上连续五次精准锻打。"),
    TEMPERED("水火相济", "在铁砧上完成一次淬印。"),
    RUSH("飞鸽急件", "交付第一份加急委托。"),
    FAITHFUL("三日守约", "三天连续缴清贡额。"),
    SEVEN("巡炉七夜", "完成一份七夜巡炉契约。"),
    SCHOLAR("师门传人", "在工匠行会把一门技艺学到三阶。"),
    CABINET("镇店之宝", "在藏剑架上置顶六件藏品。"),
    EYES("凝神定火", "同一契约累计完成二十次眼动锁靶的手动精准锤。"),
    TIDE_SAVED("潮退留痕", "让潮汐护印成功挡住一次损毁或损伤。", "试着让水替你承受一次坏运气。"),
    SURGE("星雨落砧", "在一次狂热入神中打出八次精准。", "听见倒计时之前，星火要落在同一把剑上。"),
    CLEAN("完璧归来", "完好保留三层护盾解开最后一道龙印。", "回应龙吟时，让三盏灯都留到最后。"),
    FIRST_SIGHT("一锤钟情", "只打一锤就将这把剑收入藏剑架。", "有些剑，第一眼就值得留下。"),
    EXACT("分毫不差", "敲钟时，贡盘里的贡值恰好等于当日贡额。", "巨龙也喜欢刚刚好的账目。"),
    SIX_TRUE("六点成星", "一把剑的前六锤全部精准，并完成精饰。", "从剑胚到精饰，每次落锤都有一个准星。")
}

/** Facts visible in an old save can be restored. One-off deeds are supplied by the action that succeeded. */
internal fun ForgeAccount.recordAchievements(
    game: ForgeGame?,
    deed: ForgeAchievement? = null,
    inventoryChanged: Boolean = false
): ForgeAccount {
    val found = achievements.toMutableSet()
    if (deed != null) found.add(deed)
    if (game != null) {
        if (game.totalStrikes > 0) found.add(ForgeAchievement.FIRST_STRIKE)
        val liveBlade = game.phase == Phase.FORGE || game.phase == Phase.RELICS ||
            (game.phase == Phase.DUSK && game.blanks > 0)
        if (liveBlade && game.strikes >= 6) {
            found.add(ForgeAchievement.FINISHED)
            if (game.strikes == game.bladePrecisionHits) found.add(ForgeAchievement.SIX_TRUE)
        }
        if (game.precisionHits >= 12) found.add(ForgeAchievement.PRECISE)
        if (game.isFrenzy) found.add(ForgeAchievement.FRENZY)
        if (game.commissionsCompleted > 0) found.add(ForgeAchievement.COMMISSION)
        if (game.phase == Phase.FREED) found.add(ForgeAchievement.FREED)
        if (game.longestChain >= 5) found.add(ForgeAchievement.CHAIN)
        if (game.temper != Temper.NONE) found.add(ForgeAchievement.TEMPERED)
        if (game.temper == Temper.TIDE && !game.ward) found.add(ForgeAchievement.TIDE_SAVED)
        if (game.rushOrders > 0) found.add(ForgeAchievement.RUSH)
        if (game.clearDays >= 3) found.add(ForgeAchievement.FAITHFUL)
        if (game.days == 7 && game.phase in listOf(Phase.WON,Phase.DRAGON,Phase.FREED)) found.add(ForgeAchievement.SEVEN)
        if (game.eyesOnSteel >= 20) found.add(ForgeAchievement.EYES)
        if (game.frenzyPrecision >= 8) found.add(ForgeAchievement.SURGE)
        if (game.phase == Phase.FREED && game.shields == 3) found.add(ForgeAchievement.CLEAN)
    }
    if (guild.ranks.any { it >= 3 }) found.add(ForgeAchievement.SCHOLAR)
    if (inventoryChanged) {
        if (collection.isNotEmpty()) {
            if (collection.count { it.favorite } >= 6) found.add(ForgeAchievement.CABINET)
            found.add(ForgeAchievement.COLLECTOR)
            if (ForgeAchievement.FOUR_FORMS !in found &&
                collection.asSequence().map { it.look.appearance.shape }.distinct().take(4).count() == 4
            ) found.add(ForgeAchievement.FOUR_FORMS)
        }
        if (ownedSkins.any { id -> ForgeSkin.find(id)?.let { it.slot == SkinSlot.HAMMER && it.variant != 0 } == true }) {
            found.add(ForgeAchievement.HAMMER)
        }
    }
    return if (found == achievements) this else copy(achievements = found)
}
