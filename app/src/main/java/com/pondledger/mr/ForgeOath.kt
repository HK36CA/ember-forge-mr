package com.pondledger.mr

import java.math.BigInteger

enum class OathRule(val title:String,val risk:Int,val text:String) {
    DUE("重贡",2,"目标提高到平时的 1.8 倍，矿石底价不变。"),
    TWIN("双秤",3,"每件最多计入目标的 60%，含委托酬金。"),
    PURITY("精饰",2,"未满六锤的作品最多计入目标的 15%。"),
    DIVERSITY("异矿",2,"当天重复进贡同一种矿，重复件最多计入目标的 15%。"),
    AIM("心印",2,"精准不足三锤的作品最多计入目标的 15%。"),
    TEMPER("淬火",2,"未淬印的作品最多计入目标的 15%。"),
    SHORT("风烛",1,"入神时间缩短 1.5 秒，至少保留两秒。"),
    CLEAN("白手",1,"签约时不带入继承遗物，保留你的传承设置。");

    val flag get()=1 shl ordinal
    companion object {
        const val ALL=255
        val templates=listOf("初试" to 5,"两仪" to 10,"精工" to 54,"极限" to ALL)
    }
}

data class ForgeOath(val flags:Int=0,val ores:Int=0){
    val active get()=flags!=0
    fun has(rule:OathRule)=flags and rule.flag!=0
    val risk get()=OathRule.entries.sumOf{if(has(it))it.risk else 0}
    val summary get()=OathRule.entries.filter(::has).joinToString(" · "){it.title}
    fun add(ore:Int)=if(!active)this else copy(ores=ores or (1 shl ore))
    fun change(rule:OathRule)=ForgeOath(flags xor rule.flag)
    fun premium(days:Int)=risk*(if(days==24)2000 else 500)
    fun stamps(days:Int)=risk*(if(days==24)2 else 1)
}

internal val ForgeGame.shortfall:List<String> get()=buildList {
    if(oath.has(OathRule.PURITY) && strikes<6)add("还差 ${6-strikes} 锤")
    if(oath.has(OathRule.AIM) && bladePrecisionHits<3)add("还差 ${3-bladePrecisionHits} 次精准")
    if(oath.has(OathRule.TEMPER) && temper==Temper.NONE)add("尚未淬印")
    if(oath.has(OathRule.DIVERSITY) && (1 shl ore) and oath.ores!=0)add("此矿已交")
}
internal fun ForgeGame.oathCap():BigInteger?=when{
    !oath.active->null
    shortfall.isNotEmpty()->quota.percent(15)
    oath.has(OathRule.TWIN)->quota.percent(60)
    else->null
}

internal fun ForgeAccount.honor(g:ForgeGame,after:ForgeGame):ForgeAccount {
    if(!g.oath.active || g.days !in listOf(7,24) || g.endless || g.phase!=Phase.DUSK ||
        after.phase!=Phase.WON || g.day!=g.days)return this
    val risk=g.oath.risk
    val cleared=bench.copy(trials=bench.trials+1,secured=bench.secured or g.oath.flags,
        record7=if(g.days==7)maxOf(bench.record7,risk) else bench.record7,
        record24=if(g.days==24)maxOf(bench.record24,risk) else bench.record24)
    return copy(bench=cleared,coins=coins+g.oath.premium(g.days).toBigInteger()).earn(g.oath.stamps(g.days))
}
