package com.pondledger.mr

/** IDs also address the four columns of each of the three rows of mineral_cuts. */
enum class Mineral(val title:String,val tint:Int,val flash:Int,val challenge:String){
    OBSIDIAN("夜曜石",0x252131,0xFFBB32,"文火，未损伤"),
    MALACHITE("孔雀翠",0x04C388,0xCBFF19,"首六锤精准至少 3 次"),
    LAPIS("青金砂",0x1753C5,0xFFCA21,"精饰时仍有 2 连精准"),
    JASPER("朱焰岩",0xEC3015,0xFFF24F,"烈火，达到 5 品"),
    FROST("霜月银",0xC8F0FF,0x40D7FF,"文火，精准至少 2 次"),
    OPAL("星海晶",0x05C6FC,0xE293FF,"精饰时仍有 3 连精准"),
    AMBER("金蜜珀",0xFFA00A,0xFFF67E,"未损伤，达到 4 品"),
    ROSE("桃花髓",0xFC398C,0xFFD4CA,"精饰时仍未损伤"),
    AMETHYST("紫电晶",0xA31EF5,0xF6B1FF,"进入过入神时刻"),
    MAGMA("熔日核",0xFF6518,0xFFF700,"烈火，精准至少 3 次"),
    VERDANT("翡翠心",0x00CB68,0xB8FF17,"文火，达到 4 品"),
    PRISM("虹霞玉",0xFF1B87,0x35FFDC,"精饰时有至少 2 格蓄能或正入神");

    val family get()=ordinal/4
    val base get()=Ore.entries[family]
    fun benefit(n:Int)=when(this){
        OBSIDIAN->"损伤时多保留 ${n*5}% 剑值，最多保留 98%。"
        MALACHITE->"本件第一次精准命中，多蓄能 $n 格。"
        LAPIS->"注视锁定时间缩短 ${n*5} 个百分点。两端标记精准多 ${4*n} 张大成功签。"
        JASPER->"上砧自带 $n 枚火种，但多 2 张损伤签。"
        FROST->"前 $n 锤的精准标记固定在正中。"
        OPAL->"每三连精准再存 $n 枚火种。"
        AMBER->"精饰后出售或寄售，基础售价加 ${n*8}%。"
        ROSE->"精饰时若未受损，剑值额外加 ${n*6}%。"
        AMETHYST->"入神时刻延长 ${n*250} 毫秒。"
        MAGMA->"每锤多 ${n*5} 张大成功签。首锤之后多 2 张损毁签，入神保护不变。"
        VERDANT->"文火时少 ${n*2} 张损伤签，烈火时不生效。"
        PRISM->"蓄满触发入神的那一锤，多 ${n*10} 张大成功签。"
    }
    fun matches(g:ForgeGame)=when(this){
        OBSIDIAN->g.method==ForgeMethod.STEADY && g.dents==0
        MALACHITE->g.bladePrecisionHits>=3
        LAPIS->g.chain>=2
        JASPER->g.method==ForgeMethod.BRIGHT && g.grade>=5
        FROST->g.method==ForgeMethod.STEADY && g.bladePrecisionHits>=2
        OPAL->g.chain>=3
        AMBER->g.dents==0 && g.grade>=4
        ROSE->g.dents==0
        AMETHYST->g.frenzyCount>0
        MAGMA->g.method==ForgeMethod.BRIGHT && g.bladePrecisionHits>=3
        VERDANT->g.method==ForgeMethod.STEADY && g.grade>=4
        PRISM->g.charge>=2 || g.isFrenzy
    }
    fun score(g:ForgeGame)=if(!matches(g))1 else if(g.bladePrecisionHits>=4)3 else 2
}

/** Immutable sample held by the current contract. Ranks in the shared journal can change independently. */
data class VeinSample(val id:Int= -1,val level:Int=0){
    val type get()=Mineral.entries.getOrNull(id)
    fun rank(m:Mineral)=if(m.ordinal==id)level else 0
    companion object {
        fun restore(id:Int,level:Int,slot:Int)=if(slot in 0..2 && level in 1..3 && Mineral.entries.getOrNull(id)?.family==slot)
            VeinSample(id,level) else VeinSample()
    }
}

enum class MineTrail(val title:String,val path:List<Int>,val target:Int){
    SOURCE("初探矿洞",listOf(0,4,8),1),
    STREAM("沿溪入林",listOf(5,10,1),1),
    FORGE("山腹流金",listOf(3,9,6),1),
    LIGHT("云顶霓光",listOf(11,2,7),1),
    NIGHT("月下回声",listOf(2,5,8,0),2),
    PEAK("天外星脉",listOf(3,4,10,7),3)
}

data class MineralBook(
    val ranks:List<Int> = Mineral.entries.map{if(it.ordinal%4==0)1 else 0},
    val rack:List<Int> = listOf(-1,-1,-1),val medals:List<Int> = List(12){0},
    val steps:List<Int> = List(6){0},val route:Int=0,val sand:Int=0,val refined:Int=0,val report:String=""
){
    val stars get()=medals.sum()
    val trail get()=MineTrail.entries[route]
    val request get()=trail.path.getOrNull(steps[route])?.let{Mineral.entries[it]}
    fun complete(t:MineTrail)=steps[t.ordinal]>=t.path.size
    fun select(t:MineTrail)=if(t==trail)this else copy(route=t.ordinal)
    fun pair(i:Int)=complete(MineTrail.entries[i*2]) && complete(MineTrail.entries[i*2+1])
    fun rank(k:Mineral)=ranks[k.ordinal]
    fun sample(slot:Int):VeinSample{
        val id=rack.getOrNull(slot) ?: -1
        return VeinSample.restore(id,ranks.getOrNull(id) ?:0,slot)
    }
    fun price(k:Mineral)=when(rank(k)){0->3;1->6;2->10;else->0}
    fun learn(k:Mineral):MineralBook{
        val cost=price(k)
        if(cost !in 1..sand)return this
        return copy(ranks=ranks.toMutableList().apply{this[k.ordinal]++},sand=sand-cost)
    }
    fun equip(k:Mineral):MineralBook{
        if(rank(k)==0)return this
        val sel=if(rack[k.family]==k.ordinal)-1 else k.ordinal
        return copy(rack=rack.toMutableList().apply{this[k.family]=sel})
    }

    internal fun polish(before:ForgeGame,after:ForgeGame):MineralBook{
        if(before.phase!=Phase.FORGE || before.strikes!=5 || after.phase!=Phase.FORGE || after.strikes!=6 ||
            before.blanks!=after.blanks || after.totalStrikes!=before.totalStrikes+1)return this
        val k=after.sample.type
        val stars=k?.score(after) ?: 0
        val gain=if(k==null)0 else (stars-medals[k.ordinal]).coerceAtLeast(0)
        val passed=k!=null && k==request && stars>=trail.target
        val finish=passed && steps[route]+1==trail.path.size
        val extra=(if(after.bladePrecisionHits>=3)1 else 0)+(if(after.dents==0)1 else 0)+gain+
            (if(passed)2 else 0)+(if(finish)4 else 0)
        val note=buildString{
            append(k?.let{"${it.title} $stars 星"} ?: "普通矿精饰")
            append("  +${1+extra} 晶砂")
            if(finish)append(" · ${trail.title} 完成")
            else if(passed)append(" · ${trail.title} ${steps[route]+1}/${trail.path.size}")
        }
        return copy(sand=(sand+1+extra).coerceAtMost(999999),refined=(refined+1).coerceAtMost(999999),
            medals=if(k!=null && gain>0)medals.toMutableList().apply{this[k.ordinal]=stars} else medals,
            steps=if(passed)steps.toMutableList().apply{this[route]++} else steps,report=note)
    }
}

internal fun ForgeAccount.withMine(m:MineralBook)=if(m==archive.mine)this else copy(archive=archive.copy(mine=m))

internal fun ForgeLedger.refine(before:ForgeGame):ForgeLedger{
    val book=account.archive.mine
    val after=book.polish(before,game)
    if(after===book)return this
    return copy(account=account.withMine(after),game=game.copy(last=after.report+" · "+game.last))
}
