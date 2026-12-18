package com.pondledger.mr

/** Three independent sockets. A matched column adds a fourth effect. Save IDs are append-only. */
enum class HammerCore(val title:String,val effect:String) {
    HEAT("炉火","上砧时每阶多 1 格蓄能。"),
    SHELL("冰壳","前三锤每阶减少 2 张损伤签。"),
    EYE("镜瞳","每阶眼动锁定时间减 5%，注视半径加 5%。"),
    CRYSTAL("紫晶","龙晶每阶增加 3 张大成功签和 1 张损伤签。"),
    SILVER("银脉","星银起始剑值每阶增加 8%。"),
    SPAN("长燃","每阶延长入神 0.15 秒。"),
    SALT("寒露","受损保留比例每阶提高 3 个百分点，上限 98%。"),
    STREAK("连珠","第三锤连续精准起，每阶额外加 2 张大成功签。"),
    SUN("日纹","赤日金印的升值幅度每阶增加 7%。"),
    TOLL("领航","每日委托的酬金每阶提高 9%。"),
    BLAZE("流火","入神中的精准落锤，每阶再加 2 张大成功签。"),
    WATER("静水","文火起炉，自第六锤起每阶少 1 张损伤签。"),
    INLAY("点金","第六锤时若已有四次精准，每阶多增值 6%。"),
    FIRST("沸腾","烈火升值前两锤每阶额外增加 6%。"),
    SALE("银秤","精饰完成后，每阶提高卖价 8%。");

    val socket get()=ordinal/5
    val color get()=ordinal%5
    val family get()=FAMILIES[color]
    val position get()=SLOTS[socket]
    companion object {
        val SLOTS=listOf("起炉","锻造","收尾")
        val FAMILIES=listOf("长焰","坚冰","凝神","沸金","行商")
        val PERKS=listOf("第二锤多蓄能一格","磁铁矿上砧带一次护印","连续三次精准时额外增加一枚火种",
            "烈火起炉自带一枚火种","加急单酬金再提高 20%")
        val COSTS=listOf(45,800,12500,180000)
    }
}

data class CoreSet(val hammer:Int= -1,val choices:List<Int> = List(3){-1},val power:List<Int> = List(3){0}){
    fun rank(c:HammerCore)=if(choices[c.socket]==c.ordinal)power[c.socket] else 0
    val series:Int=if(choices[0]>=0 && choices.indices.all{i->choices[i]==5*i+choices[0] && power[i]>0})choices[0] else -1
    val text get()=choices.mapNotNull(HammerCore.entries::getOrNull).joinToString(" · "){it.title+rank(it)}
    fun validated():CoreSet{
        if(hammer !in HammerCraft.all.indices)return CoreSet()
        val ids=List(3){i->choices.getOrNull(i)?.takeIf { id ->
            id in HammerCore.entries.indices && id/5==i && (power.getOrNull(i) ?: 0) in 1..4
        } ?: -1}
        return CoreSet(hammer,ids,List(3){i->if(ids[i]<0)0 else power[i]})
    }
}

data class HammerBench(
    val ranks:List<Int> = List(HammerCore.entries.size){0},
    val training:List<Int> = List(HammerCraft.all.size){0},
    val slots:Map<Int,List<Int>> = emptyMap(),
    val record7:Int=0,val record24:Int=0,val trials:Int=0,val secured:Int=0,val artId:Int= -1,val artsUsed:Int=0
){
    fun level(c:HammerCore)=ranks[c.ordinal]
    fun available(c:HammerCore)=level(c)<3 || maxOf(record7,record24)>=4
    fun unlocked(i:Int)=when(training.getOrElse(i){0}){0,1->1;2,3,4->2;else->3}
    fun board(id:Int)=slots[id] ?: List(3){-1}
    fun snapshot(hammer:Int):CoreSet {
        val selected=board(hammer)
        return CoreSet(hammer,selected,selected.map{ranks.getOrNull(it) ?:0}).validated()
    }
    fun practice(i:Int):HammerBench{
        if(i !in training.indices || training[i]>=999999)return this
        return copy(training=training.toMutableList().apply{this[i]++})
    }
    fun set(i:Int,c:HammerCore):HammerBench{
        if(i !in training.indices || level(c)==0 || c.socket>=unlocked(i))return this
        val cells=board(i).toMutableList()
        cells[c.socket]=if(cells[c.socket]==c.ordinal) -1 else c.ordinal
        return copy(slots=if(cells.all{it<0})slots-i else slots+(i to cells))
    }
}

internal fun ForgeAccount.polish(c:HammerCore):ForgeAccount{
    val level=bench.level(c)
    val cost=HammerCore.COSTS.getOrNull(level)?.toBigInteger() ?:return this
    if(cost>coins || !bench.available(c))return this
    val next=bench.ranks.toMutableList().apply { this[c.ordinal]++ }
    return copy(bench=bench.copy(ranks=next),coins=coins-cost)
}
internal fun ForgeAccount.mount(c:HammerCore):ForgeAccount {
    val i=equippedSkin(SkinSlot.HAMMER).variant
    return copy(bench=bench.set(i,c))
}
internal fun ForgeAccount.practiceHammer(before:ForgeGame?,after:ForgeGame):ForgeAccount{
    if(before?.phase!=Phase.FORGE || after.phase!=Phase.FORGE || before.strikes!=5 || after.strikes!=6 ||
        after.totalStrikes!=before.totalStrikes+1)return this
    val id=before.cores.hammer.takeIf{it>=0} ?: before.hammerVariant
    return copy(bench=bench.practice(id))
}
