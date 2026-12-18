package com.pondledger.mr

/** One technique is chosen for each piece. Experience comes from sixth hits, including old saves. */
enum class HammerArt(val title:String,val effect:String){
    GUARD("守炉","每阶护住一锤，把损毁和损伤签变成维持。"),
    GROW("叠翠","立即增加 1 枚火种／阶，最多存 8 枚。"),
    REPAIR("补金","每阶消除一次损伤记录并恢复一级品级。消除记录也会降低风险。"),
    COAL("添薪","立刻蓄能 2 格／阶，最多 10 格。"),
    SNOW("覆雪","附加一次护印，本件损伤保留比例增加 3 个百分点／阶。"),
    CENTER("定星","标记点移到中央，并为接下来每阶两锤保持居中。"),
    WING("翻羽","接下来每阶一次精准锤的维持签改为成功签。"),
    CHIME("余音","入神期间使用，本次入神延长 0.7 秒／阶。"),
    TIDE("回潮","接下来每阶两次精准锤各存一枚火种，入神外还多蓄能一格。"),
    DAWN("日轮","接下来每阶一锤把一半成功签转为大成功签，向下取整。"),
    WEAVE("织梦","显示下一锤的三种判定预报，每阶可以跳过一次当前结果。"),
    SEAL("点睛","接下来每阶一次精准落锤，在原有结果上另加一级品级，失手不消耗次数。"),
    PARADE("华彩","立即增加 5% 剑值／阶，本件已有淬印时效果翻倍。"),
    REFRACT("折光","立即升值 3%／阶，每种已封存的宝石颜色再加 2%／阶。"),
    SPRING("春回","接下来每阶两锤失准保住连击，精准时入神外额外蓄能一格。"),
    REPEAT("回针","每阶两次精准锤后标记留在原位，失准不消耗次数。"),
    LIGHT("点灯","接下来每阶一锤把一半维持签改成大成功签。佩戴灯诀时作用锤数翻倍。"),
    ORBIT("摘星","每阶一次精准落锤把损毁签和损伤签改成成功签。普通落锤仍有风险，且不扣次数。"),
    CADENCE("合鸣","立即升品 1 级／阶，本件每完成一段炉诀再升 1 级。收式后使用还可补一张招帖，满额除外。"),
    PETAL("绽香","每阶最多消耗 1 枚已有火种，每枚转为 9% 润色，带花香时为 14%。仅对当日供额内的剑值生效。"),
    PACT("合契","立刻蓄能 1 格／阶，此前每次接力成功再多 1 格。已接题时还会附上护印。"),
    PAINT("描金","精饰前换成下一种纹样，每阶可换一次。保留器型、釉色和宝石。四时工单会锁定纹样。"),
    GUIDE("引灯","接下来每阶两锤，灯色匹配时普通落锤也能自动采灯。没有待采灯时改为立即存 1 枚火种／阶。"),
    OMEN("同愿","接下来每阶一锤，精准命中可把维持签变成大成功。佩戴两件信物时，失准不会消耗次数。"),
    THUNDER("唤雷","接下来每阶一锤，精准时将损伤签和维持签转为大成功。失准不消耗次数，仍须防范损毁。"),
    CAPACITOR("蓄电","取得护印，并将当前精准连击存为火种，每阶可存 2 枚，最多持有 8 枚。"),
    LINE("引线","标记移至缺少的风印。每阶一次精准额外蓄能两格，未集齐风印时继续指向缺印。普通器型指向中央。"),
    FLOWER("报春","接下来每阶一次精准，把损毁签转为维持。落锤前已集齐风印时改为大成功。失准不扣次数。"),
    RETURNING("归雁","出招后连续两锤精准算一趟，回程升品 1 级、存 1 枚火种。一至三阶可走 1／2／3 趟。失准重打本趟，不能防损毁。");

    val family get()=HammerCraft.all[ordinal*3].title.substringBefore("·")
    fun practice(bench:HammerBench):Int{
        val start=ordinal*3
        return (bench.training.getOrNull(start) ?: 0)+(bench.training.getOrNull(start+1) ?: 0)+(bench.training.getOrNull(start+2) ?: 0)
    }
    fun rank(bench:HammerBench):Int{
        val n=practice(bench)
        return when{n>=12->3;n>=5->2;n>=1->1;else->0}
    }
}

data class HammerVerse(val id:Int= -1,val rank:Int=0,val uses:Int=0,val left:Int=0){
    val art get()=HammerArt.entries.getOrNull(id)?.takeIf{rank in 1..3}
    val limit get()=if(art==HammerArt.WEAVE || art==HammerArt.PAINT)rank else 1
    val spent get()=uses>=limit
    val centered get()=art==HammerArt.CENTER && left>0
    val flowering get()=art==HammerArt.SPRING && left>0
    val repeated get()=art==HammerArt.REPEAT && left>0
    val tidal get()=art==HammerArt.TIDE && left>0
    // Odd remaining hits mean the outbound hit landed. This also survives a mid-pair save.
    val returning get()=art==HammerArt.RETURNING && left%2==1
    val retention get()=if(art==HammerArt.SNOW && uses>0)3*rank else 0
    val time get()=if(art==HammerArt.CHIME && left>0)700*rank else 0
    fun progress(precise:Boolean,pair:Boolean=false):HammerVerse{
        if(!precise && art==HammerArt.RETURNING)return if(returning)copy(left=left+1) else this
        if(!precise && (art==HammerArt.LINE || art==HammerArt.FLOWER || art==HammerArt.THUNDER || art==HammerArt.OMEN && pair))return this
        if(left==0 || time>0 || !precise && (art==HammerArt.WING || art==HammerArt.SEAL || art==HammerArt.ORBIT || tidal || repeated))return this
        return copy(left=left-1)
    }
    fun modify(lot:Lot,precise:Boolean,fullWind:Boolean=false):Lot{
        if(left<=0)return lot
        val w=lot.weights
        return when(art){
            HammerArt.FLOWER->when{
                !precise -> lot
                fullWind -> Lot(listOf(0,w[1],w[2],w[3],w[4]+w[0]))
                else -> Lot(listOf(0,w[1],w[2]+w[0],w[3],w[4]))
            }
            HammerArt.THUNDER->if(precise)Lot(listOf(w[0],0,0,w[3],w[4]+w[1]+w[2])) else lot
            HammerArt.OMEN->if(precise)Lot(listOf(w[0],w[1],0,w[3],w[4]+w[2])) else lot
            HammerArt.LIGHT->Lot(listOf(w[0],w[1],w[2]-w[2]/2,w[3],w[4]+w[2]/2))
            HammerArt.ORBIT->if(precise)Lot(listOf(0,0,w[2],w[0]+w[1]+w[3],w[4])) else lot
            HammerArt.GUARD->Lot(listOf(0,0,w[0]+w[1]+w[2],w[3],w[4]))
            HammerArt.WING->if(precise)Lot(listOf(w[0],w[1],0,w[2]+w[3],w[4])) else lot
            HammerArt.DAWN->Lot(listOf(w[0],w[1],w[2],w[3]-w[3]/2,w[4]+w[3]/2))
            else->lot
        }
    }
}

internal val HammerBench.chosenArt get()=HammerArt.entries.getOrNull(artId)?.takeIf{it.rank(this)>0}
internal fun HammerBench.technique(id:Int):HammerVerse{
    val art=chosenArt ?: HammerArt.entries.getOrNull(id/3) ?:return HammerVerse()
    val rank=art.rank(this)
    return if(rank==0) HammerVerse() else HammerVerse(art.ordinal,rank)
}

internal val ForgeGame.skillMeter get()=(strikes+bladePrecisionHits).coerceAtMost(4)
internal val ForgeGame.verseBlock:String? get()=when{
    phase!=Phase.FORGE || verse.art==null->"未习得"
    verse.spent->"已使出"
    skillMeter<4->"蓄势 $skillMeter/4"
    verse.art==HammerArt.PAINT && orderSlip!=null->"工单锁纹"
    verse.art==HammerArt.PAINT && strikes>=6->"精饰前使用"
    verse.art==HammerArt.PACT && noLoss && (relay.trial==null || ward)->"入神结束可用"
    verse.art==HammerArt.PETAL && bonus==0->"需要火种"
    verse.art==HammerArt.CAPACITOR && chain==0->"先精准命中"
    verse.art==HammerArt.CAPACITOR && ward && bonus>=8->"护印与火种已满"
    verse.art==HammerArt.GROW && bonus>=8->"火种已满"
    verse.art==HammerArt.REPAIR && dents==0->"损伤后可用"
    verse.art==HammerArt.COAL && noLoss->"入神结束可用"
    verse.art==HammerArt.CHIME && !isFrenzy->"入神中可用"
    else->null
}

internal fun ForgeGame.recite():ForgeGame{
    val art=verse.art ?:return this
    if(verseBlock!=null)return this
    val n=verse.rank
    val next=copy(verse=verse.copy(uses=verse.uses+1,left=when(art){
        HammerArt.GUARD,HammerArt.DAWN,HammerArt.WING,HammerArt.SEAL,HammerArt.ORBIT->n
        HammerArt.LIGHT->if(glowSeal>0)2*n else n
        HammerArt.GUIDE->if(lantern.next>=0)2*n else 0
        HammerArt.OMEN,HammerArt.THUNDER,HammerArt.LINE,HammerArt.FLOWER->n
        HammerArt.TIDE,HammerArt.CENTER,HammerArt.SPRING,HammerArt.REPEAT,HammerArt.RETURNING->n*2
        HammerArt.CHIME->1
        else->0
    }),last="锤技 · ${art.title} $n 阶")
    return when(art){
        HammerArt.LINE->next.copy(spotLane=WindSeal.target(windMask))
        HammerArt.CAPACITOR->{
            val gain=minOf(2*n,chain,8-bonus)
            next.copy(ward=true,bonus=bonus+gain,last="蓄电 · 护印就绪 · 火种 +$gain")
        }
        HammerArt.PACT->next.copy(ward=ward || relay.target>=0,
            charge=if(isFrenzy)charge else (charge+n+relay.wins.size).coerceAtMost(10))
        HammerArt.PAINT->{
            val painted=look.copy(print=(look.appearance.motif+1)%4)
            next.copy(look=painted,last="描金 · ${painted.styleName} · 余 ${verse.limit-next.verse.uses} 次")
        }
        HammerArt.GUIDE->if(lantern.next<0)next.copy(bonus=(bonus+n).coerceAtMost(8)) else next
        HammerArt.CADENCE->{
            val beats=stanza?.beat ?:0
            val newGrade=(grade+n+beats).coerceAtMost(299)
            val score=if(beats==3)stanza?.draw() else stanza
            val more=if(score!=stanza)" · 招帖 +1" else ""
            next.copy(grade=newGrade,stanza=score,last="合鸣 · 升品 ${newGrade-grade} 级$more")
        }
        HammerArt.PETAL->{
            val cost=minOf(n,bonus)
            val amount=value.min(quota).percent(cost*if(perfume>=0)14 else 9)
            val price=value+amount
            next.copy(bonus=bonus-cost,value=price,best=best.max(price),last="绽香 · 消耗 $cost 枚火种 · 剑值 +${compactPoints(amount)}")
        }
        HammerArt.GROW->next.copy(bonus=(bonus+n).coerceAtMost(8))
        HammerArt.REPAIR->next.copy(grade=(grade+minOf(n,dents)).coerceAtMost(299),dents=(dents-n).coerceAtLeast(0))
        HammerArt.COAL->next.copy(charge=(charge+2*n).coerceAtMost(10))
        HammerArt.SNOW->next.copy(ward=true)
        HammerArt.CENTER->next.copy(spotLane=2)
        HammerArt.CHIME->next.copy(frenzyMs=frenzyMs+700*n)
        HammerArt.WEAVE->next.copy(rng=advance())
        HammerArt.REFRACT->{
            val rate=n*(3+2*insetColors)
            val price=value.percent(100+rate)
            next.copy(value=price,best=maxOf(best,price),last="折光 · ${insetColors} 色 · 剑值 +$rate%")
        }
        HammerArt.PARADE->{
            val rate=n*if(temper==Temper.NONE)5 else 10
            val price=value.percent(100+rate)
            next.copy(value=price,best=maxOf(best,price),last="华彩 · 剑值 +$rate%")
        }
        else->next
    }
}
