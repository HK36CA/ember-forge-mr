package com.pondledger.mr

/** One decision per in-game day, port or match. A replay never refreshes the allowance. */
enum class Supply(val title:String,val hint:String){
    FLAME("炉心瓶","补入神蓄能，剩一锤时可以先蓄满保住下一锤。"),
    MOUNTAIN("青山佩","添加护印，修复损伤记录。已有护印时不会再叠一层。"),
    TIDE("凝潮露","淬印后存下火种。下一次成功或大成功会消耗火种。"),
    NORTH("定星仪","接下来的标记固定在中间。可直接击中，也可注视锁定后落锤。"),
    DUST("金砂盏","把精准次数变成额外剑值，最多计算六次。"),
    CLOCK("留光漏","将正在进行的入神延长，入神开始后才可使用。"),
    DREAM("回梦蝶","恢复已用尽的锤技。恢复后阶数不超过原招式，织梦按恢复阶数获得跳过次数。"),
    DYE("流彩笔","首锤之后可试选随机釉色和纹样，保留当前器型与品级。只改变本件。");

    fun detail(n:Int)=when(this){
        FLAME->"补 ${n+1} 格蓄能"
        MOUNTAIN->"护印一次，消除至多 $n 处损伤"
        TIDE->"淬印后积攒 ${n+1} 枚火种"
        NORTH->"标记居中 ${n+1} 锤"
        DUST->"每次精准升值 ${n+2}%，最多 ${(n+2)*6}%"
        CLOCK->"延长入神 ${600*n} 毫秒"
        DREAM->"恢复本件锤技，最高 $n 阶"
        DYE->"从 ${n+1} 款新外观中选一款"
    }
}

data class TravelKit(
    val ranks:List<Int> = listOf(1,0,0,0,0,0,0,0),
    val quick:List<Int> = listOf(0,-1),val used:Int=0
){
    fun rank(k:Supply)=ranks[k.ordinal]
    val spent get()=ranks.sumOf{it*(it+1)}
    val count get()=Integer.bitCount(used)
    fun tried(k:Supply)=used and (1 shl k.ordinal)!=0
    fun cost(k:Supply)=2*(rank(k)+1)
    fun choose(slot:Int,k:Supply):TravelKit{
        if(slot !in 0..1 || rank(k)==0)return this
        val other=1-slot
        val updated=quick.toMutableList()
        if(updated[slot]==k.ordinal)return this
        if(updated[other]==k.ordinal)updated[other]=updated[slot]
        updated[slot]=k.ordinal
        return copy(quick=updated)
    }
}
internal val ForgeAccount.freeKitPoints get()=(achievements.size+2-kit.spent).coerceAtLeast(0)
internal fun ForgeAccount.improveSupply(k:Supply):ForgeAccount{
    if(kit.rank(k)>=3 || freeKitPoints<kit.cost(k))return this
    val upgraded=kit.copy(ranks=kit.ranks.toMutableList().apply{this[k.ordinal]++})
    return copy(kit=if(kit.rank(k)==0 && -1 in kit.quick)upgraded.choose(kit.quick.indexOf(-1),k) else upgraded)
}

data class UsedSupply(val day:Int=0,val id:Int= -1,val centered:Int=0,val extended:Int=0){
    val item get()=Supply.entries.getOrNull(id)
    fun resetPiece()=if(centered==0 && extended==0)this else copy(centered=0,extended=0)
}
internal val ForgeGame.kitSpent get()=supply.day==day
internal val ForgeGame.kitCycle get()=if(tournament)"本场" else if(airborne)"本港" else "今日"
internal fun ForgeGame.supplyReason(k:Supply):String?=when{
    kitSpent->"$kitCycle 已用${supply.item?.title.orEmpty()}"
    phase!=Phase.FORGE ->"上砧后使用"
    k==Supply.FLAME && (noLoss || outOfHits)->if(outOfHits)"已到锤数上限" else "蓄满或入神中"
    k==Supply.MOUNTAIN && (ward && dents==0 || outOfHits && dents==0)->"无需防护"
    k==Supply.NORTH && outOfHits->"已到锤数上限"
    k==Supply.TIDE && (temper==Temper.NONE || bonus>=8 || outOfHits)->when{
        outOfHits->"已到锤数上限"
        bonus>=8->"火种已满"
        else->"请先淬印"
    }
    k==Supply.DUST && bladePrecisionHits<=0->"先精准落锤"
    k==Supply.CLOCK && (!isFrenzy || outOfHits)->if(outOfHits)"已到锤数上限" else "入神时可用"
    k==Supply.DREAM && (verse.art==null || !verse.spent || verse.left>0 || outOfHits)->"锤技耗尽后可用"
    k==Supply.DYE && strikes==0->"首锤后可用"
    else->null
}

internal fun ForgeGame.dyes(rank:Int):List<BladeLook>{
    if(rank !in 1..3 || supplyReason(Supply.DYE)!=null)return emptyList()
    val a=look.appearance
    return List(rank+1){i->
        val ink=look.seed xor (-7046029254386353131L*(i+1))
        BladeLook(ink,-1,a.shape,(a.motif+i+1)%4,look.inset)
    }
}

internal fun ForgeLedger.useSupply(k:Supply,pick:Int= -1):ForgeLedger{
    val g=game
    val kit=account.kit
    val n=kit.rank(k)
    if(n==0 || g.supplyReason(k)!=null)return this
    val used=UsedSupply(g.day,k.ordinal)
    val out=g.copy(supply=used,last="${k.title} · ${k.detail(n)}")
    val next=when(k){
        Supply.FLAME->out.copy(charge=minOf(10,g.charge+n+1))
        Supply.MOUNTAIN->out.copy(ward=true,dents=maxOf(0,g.dents-n))
        Supply.TIDE->out.copy(bonus=minOf(8,g.bonus+n+1))
        Supply.NORTH->out.copy(spotLane=2,supply=used.copy(centered=n+1))
        Supply.DUST->{
            val percent=(n+2)*minOf(6,g.bladePrecisionHits)
            val price=g.value.percent(100+percent).max(g.value+java.math.BigInteger.ONE)
            out.copy(value=price,best=maxOf(g.best,price),last="金砂盏 · ${g.bladePrecisionHits} 次精准，剑值 +${compactPoints(price-g.value)}")
        }
        Supply.CLOCK->out.copy(frenzyMs=g.frenzyMs+600*n,supply=used.copy(extended=600*n))
        Supply.DREAM->out.copy(verse=HammerVerse(g.verse.id,minOf(n,g.verse.rank)))
        Supply.DYE->{
            val changed=g.dyes(n).getOrNull(pick) ?:return this
            out.copy(look=changed,last="流彩笔 · ${changed.formName}换上了${changed.styleName}")
        }
    }
    val log=kit.copy(used=kit.used or (1 shl k.ordinal))
    return ForgeLedger(next,account.copy(kit=log))
}
