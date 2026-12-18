package com.pondledger.mr

/** A move listens to one real strike. Non-matching strikes leave the current phrase in place. */
enum class VerseHouse(val title:String,val rule:String){
    FLAME("丹凤","火种，强化后续升值"),
    TIDE("碧波","护印与蓄能"),
    LEAF("金叶","金币与炉砂"),
    SKY("紫微","延时与精准")
}

enum class VerseGift(val label:String){
    SPARK("火种"), ENERGY("蓄能"), MONEY("金币"), TIME("流光"), SAFE("护印"), POLISH("润色"), SAND("炉砂"), PURIFY("修补")
}

enum class VerseMove(val title:String,val need:String,val gift:VerseGift){
    EMBER("初焰","精准",VerseGift.SPARK),
    SUN("红日","第二锤起",VerseGift.ENERGY),
    GLOW("流丹","升值",VerseGift.POLISH),
    FLASH("燃羽","入神中",VerseGift.MONEY),
    DANCE("火舞","三连精准",VerseGift.SAFE),
    ASH("余霞","已淬印",VerseGift.SAND),

    REEF("听潮","任意落锤",VerseGift.ENERGY),
    SPRING("清泉","偶数锤",VerseGift.PURIFY),
    DEEP("潜龙","精准且已淬印",VerseGift.SAFE),
    FLOW("潮生","未升值",VerseGift.SPARK),
    RIVER("大江","累计两次精准",VerseGift.TIME),
    RAIN("雨花","入神中精准",VerseGift.POLISH),

    BUD("新芽","第三锤起",VerseGift.MONEY),
    TEA("煮茗","奇数锤",VerseGift.POLISH),
    COIN("金枝","两连精准",VerseGift.MONEY),
    WIND("松风","非正中精准",VerseGift.ENERGY),
    ROOT("落叶","曾受损或第六锤起",VerseGift.SAND),
    SEED("还春","累计四次精准",VerseGift.SAFE),

    MOON("弦月","精准或偶数锤",VerseGift.TIME),
    STAR("启明","升值且精准",VerseGift.SPARK),
    ECLIPSE("月食","入神或已淬印",VerseGift.SAND),
    POLE("北斗","正中精准",VerseGift.POLISH),
    BRIDGE("鹊桥","两端精准",VerseGift.SAFE),
    RING("星环","大成功或四连精准",VerseGift.MONEY);

    val house get()=VerseHouse.entries[ordinal/6]
    fun effect(rank:Int):String=when(gift){
        VerseGift.SPARK->"火种 +$rank"
        VerseGift.ENERGY->"蓄能 +$rank，入神中改加 ${150*rank} 毫秒"
        VerseGift.MONEY->"金币 +${12*rank}"
        VerseGift.TIME->"入神加 ${200*rank} 毫秒，未入神蓄能 +$rank"
        VerseGift.SAFE->"补一次护印，火种 +${rank-1}"
        VerseGift.POLISH->"润色 +${5*rank}%"
        VerseGift.SAND->"炉砂 +1，金币 +${10*(rank-1)}"
        VerseGift.PURIFY->"消去 $rank 层损伤，润色 +${3*rank}%"
    }.replace("，火种 +0","").replace("，金币 +0","")
    fun accepts(g:ForgeGame,lane:Int,precise:Boolean,mark:Mark):Boolean{
        val rise=mark==Mark.RISE || mark==Mark.BLOOM
        return when(this){
            EMBER->precise
            SUN->g.strikes>=2
            GLOW->rise
            FLASH->g.isFrenzy
            DANCE->precise && g.chain>=3
            ASH->g.temper!=Temper.NONE
            REEF->true
            SPRING->g.strikes%2==0
            DEEP->precise && g.temper!=Temper.NONE
            FLOW->!rise
            RIVER->g.bladePrecisionHits>=2
            RAIN->g.isFrenzy && precise
            BUD->g.strikes>=3
            TEA->g.strikes%2==1
            COIN->precise && g.chain>=2
            WIND->precise && lane!=2
            ROOT->g.strikes>=6 || g.dents>0
            SEED->g.bladePrecisionHits>=4
            MOON->precise || g.strikes%2==0
            STAR->precise && rise
            ECLIPSE->g.isFrenzy || g.temper!=Temper.NONE
            POLE->precise && lane==2
            BRIDGE->precise && (lane==0 || lane==4)
            RING->mark==Mark.BLOOM || precise && g.chain>=4
        }
    }
}

/** In a mono sequence the single family leads. In a trio of different families the final move leads. */
enum class VerseEnding(val title:String,val benefit:String){
    FIRE("凤凰涅槃","火种 +3，补护印"),LAKE("四海归潮","补护印，消去全部损伤"),
    FOREST("万树花开","金币 +80，炉砂 +1"),NIGHT("群星入梦","入神加 800 毫秒，未入神蓄能 +4"),
    SUN("赤羽双飞","火种 +2"),MOON("波光粼粼","补护印，蓄能 +1"),
    TREE("叶落生金","金币 +45"),LIGHT("双星相伴","润色 +12%"),
    SPARK("三昧真火","火种 +1，蓄能 +1"),SPRAY("长河入海","消去两层损伤，蓄能 +2"),
    FRUIT("花果满枝","金币 +25，润色 +6%"),RAIN("星落如雨","入神加 500 毫秒，未入神蓄能 +2");
    val house get()=VerseHouse.entries[ordinal%4]
    val kind get()=listOf("同门","双响","三彩")[ordinal/4]
    val recipe get()=when(ordinal/4){
        0->"三招皆为${house.title}"
        1->"两招${house.title}加一招外门"
        else->"三招各异，${house.title}收尾"
    }
    companion object{
        fun of(moves:List<VerseMove>):VerseEnding{
            val (a,b,c)=moves.map{it.house}
            return when{
                a==b && b==c->entries[a.ordinal]
                a==b || a==c->entries[4+a.ordinal]
                b==c->entries[4+b.ordinal]
                else->entries[8+c.ordinal]
            }
        }
    }
}

enum class VerseTask(val rule:String){
    TWO("两次精准"),LEVEL("平锻"),SHIFT("三彩收尾"),FULL("三连精准"),BLUE("文火"),
    TWINS("双响收尾"),GLOW("烈火"),STORM("入神中收尾"),SEAL("已淬印"),FLY("四锤内收尾"),
    SILVER("使用星银矿"),ROCK("使用磁铁矿"),GLASS("使用龙晶矿"),PURE("无损伤");
    fun fits(g:ForgeGame,ending:VerseEnding)=when(this){
        TWO->g.bladePrecisionHits>=2
        LEVEL->g.method==ForgeMethod.CLASSIC
        SHIFT->ending.ordinal>=8
        FULL->g.chain>=3
        BLUE->g.method==ForgeMethod.STEADY
        TWINS->ending.ordinal in 4..7
        GLOW->g.method==ForgeMethod.BRIGHT
        STORM->g.isFrenzy
        SEAL->g.temper!=Temper.NONE
        FLY->g.strikes<=4
        SILVER->g.ore==1
        ROCK->g.ore==0
        GLASS->g.ore==2
        PURE->g.dents==0
    }
}

enum class VerseStudy(val title:String,val detail:String){
    OPEN("起调","首招触发时，每阶多得 4 金币。"),
    ECHO("转调","第二招精准触发时，每阶润色 3%。"),
    CODE("尾声","同门收尾时，每阶多得 1 灵墨。"),
    COLOR("画谱","首次登记一种收尾时，每阶多得 1 印章。"),
    FAST("快板","三锤收尾时，每阶多得 12 金币。"),
    FIRE("丹心","丹凤收尾时，每阶润色 4%。"),
    WATER("听雨","碧波收尾时，每阶多消一层损伤并得 6 金币。"),
    GOLD("丰年","金叶收尾时，每阶多得 15 金币。"),
    DEEP("摘星","紫微收尾时，每阶入神加 150 毫秒或蓄能加 1。"),
    PASS("应和","完成当日题签时，每阶额外获得 1 灵墨。"),
    PAGE("推敲","当前契约换招次数上限每阶增加 1 次，每日刷新。"),
    LAST("回甘","第七锤或以后收尾，每阶增加 1 灵墨。")
}

data class VerseBook(
    val ink:Int=0,val learned:List<Int> = List(VerseStudy.entries.size){0},val seen:Int=0,
    val complete:Int=0,val tests:Int=0,val quick:Int=0,val discovered:Int=0,val strict:Int=0
){
    val count get()=Integer.bitCount(seen)
    fun rank(k:VerseStudy)=learned[k.ordinal]
    fun price(k:VerseStudy)=listOf(2,5,9,0)[rank(k)]
    fun train(k:VerseStudy):VerseBook{
        val cost=price(k)
        if(cost==0 || ink<cost)return this
        return copy(ink=ink-cost,learned=learned.toMutableList().apply{this[k.ordinal]++})
    }
    fun knows(e:VerseEnding)=seen and (1 shl e.ordinal)!=0
    val imprint get()=learned.foldIndexed(0){i,v,r->v or (r shl (2*i))}
}

private val opening=listOf(VerseMove.REEF,VerseMove.SUN,VerseMove.BUD)
private val initialRanks=VerseMove.entries.map{if(it in opening || it==VerseMove.EMBER || it==VerseMove.MOON || it==VerseMove.TEA)1 else 0}

/** This deck belongs to one contract. Its RNG never advances the strike RNG. */
data class Stanza(
    val seed:Long=0,val levels:List<Int> = initialRanks,val moves:List<VerseMove> = opening,
    val enabled:Boolean=true,val credits:Int=1,val page:Int=0,val swaps:Int=0,val passed:Int=0,
    val beat:Int=0,val imprint:Int=0,val written:Int=0,val strict:Boolean=false
){
    fun rank(k:VerseMove)=levels[k.ordinal]
    fun study(k:VerseStudy)=imprint ushr (2*k.ordinal) and 3
    val ending get()=VerseEnding.of(moves)
    val next get()=if(enabled)moves.getOrNull(beat) else null
    val room get()=levels.sumOf{3-it}
    fun task(day:Int)=VerseTask.entries[(day-1)%VerseTask.entries.size]
    fun left(day:Int,b:VerseBook)=(1+b.rank(VerseStudy.PAGE)-(if(day==page)swaps else 0)).coerceAtLeast(0)
    fun deck():List<VerseMove>{
        if(credits<=0)return emptyList()
        val r=java.util.Random(seed)
        val pool=VerseMove.entries.filter{rank(it)<3}.toMutableList()
        java.util.Collections.shuffle(pool,r)
        // Guarantee a fresh move and an upgrade whenever both are available.
        return listOfNotNull(pool.firstOrNull{rank(it)==0},pool.firstOrNull{rank(it)>0})
            .let{(it+pool).distinct().take(3)}
    }
    fun learn(m:VerseMove):Stanza{
        if(m !in deck())return this
        return copy(seed=nextSeed(),levels=levels.toMutableList().apply{this[m.ordinal]++},credits=credits-1)
    }
    private fun nextSeed()=seed*6364136223846793005L+1442695040888963407L
    fun reroll(day:Int,b:VerseBook):Stanza{
        if(left(day,b)<=0 || deck().size<2 || room==0)return this
        val old=deck().toSet()
        var n=this
        repeat(12){
            n=n.copy(seed=n.nextSeed())
            if(n.deck().toSet()!=old)return n.copy(page=day,swaps=if(day==page)swaps+1 else 1)
        }
        return this
    }
    fun slot(i:Int,m:VerseMove):Stanza{
        if(i !in moves.indices || rank(m)==0 || moves[i]==m)return this
        val old=moves.indexOf(m)
        return copy(moves=moves.toMutableList().apply{if(old>=0)this[old]=this[i];this[i]=m})
    }
    fun start(b:VerseBook)=copy(beat=0,imprint=b.imprint)
    fun rest()=copy(beat=0,imprint=0)
    fun draw()=if(credits<room)copy(credits=credits+1) else this
}
