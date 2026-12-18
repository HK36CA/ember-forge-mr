package com.pondledger.mr

/** Two bits per seat. Zero means empty, the remaining values are stable across saves. */
enum class Gem(val tag:String,val cut:String,val tone:Int,val shade:Int){
    ROSE("红","圆钻",0xFF254F,0x9B0936),
    JADE("青","方晶",0x00FFDF,0x006EAD),
    SUN("金","星砂",0xFFD621,0xEB690E);
    val title get()=tag+cut
    companion object {
        fun at(code:Int,i:Int)=entries.getOrNull(((code ushr (2*i)) and 3)-1)
        fun packed(code:Int)=code in 1..1023 && (0..4).all{at(code,it)!=null}
        fun saved(code:Int)=if(packed(code))code else 0
    }
}

data class JewelRun(val plan:Int,val code:Int=0){
    fun set(i:Int,cut:Int):JewelRun {
        if(i !in 0..4 || cut !in -1..2)return this
        val shift=2*i
        return copy(code=(code and (3 shl shift).inv()) or ((cut+1) shl shift))
    }
    val gems get()=List(5){Gem.at(code,it)}
    val filled get()=gems.count{it!=null}
    fun amount(g:Gem)=gems.count{it==g}
    val pairs get()=gems.zipWithNext().count{it.first==it.second && it.first!=null}
    val mirror get()=Gem.packed(code) && gems==gems.reversed()
    val chart get()=JewelMap.routes[plan]
    val stars get()=when{
        !Gem.packed(code)->0
        !chart.colors(this)->1
        !chart.pattern(this)->2
        else->3
    }
}

/** A witness defines the clues. Any solution satisfying them earns the same rating. */
class JewelMap(val name:String,val witness:String,val kind:Int){
    private val row=witness.map{Gem.entries[it-'0']}
    val palette=Gem.entries.joinToString("   "){"${it.tag} × ${row.count{g->g==it}}"}
    private val pairs=row.zipWithNext().count{it.first==it.second}
    private val left=row.first()
    private val middle=row[2]
    private val right=row.last()
    val riddle=when(kind){
        0->"第 1 格是${left.tag}，第 3 格是${middle.tag}"
        1->"首尾${if(left==right)"相同" else "不同"}，相邻同色 ${pairs} 对"
        2->"左右对称，第 2 格是${row[1].tag}"
        3->"第 3 格是${middle.tag}，相邻同色 ${pairs} 对"
        4->"第 1 格是${left.tag}，奇数格有 ${listOf(left,middle,right).distinct().size} 色"
        else->"第 2 格是${row[1].tag}，第 4 格是${row[3].tag}，首尾${if(left==right)"相同" else "不同"}"
    }
    fun colors(r:JewelRun)=Gem.entries.all{r.amount(it)==row.count{g->g==it}}
    fun pattern(r:JewelRun):Boolean {
        if(!Gem.packed(r.code))return false
        val g=r.gems
        val ends=(g.first()==g.last())==(left==right)
        return when(kind){
            0->g[0]==left && g[2]==middle
            1->ends && r.pairs==pairs
            2->r.mirror && g[1]==row[1]
            3->g[2]==middle && r.pairs==pairs
            4->g[0]==left && setOf(g[0],g[2],g[4]).size==setOf(left,middle,right).size
            else->ends && g[1]==row[1] && g[3]==row[3]
        }
    }
    companion object{
        val halls=listOf("朝露","晚霞","星河","万花")
        val routes=listOf(
            JewelMap("初照","01210",0),JewelMap("萤光","12200",0),JewelMap("双燕","01120",1),
            JewelMap("碧影","10121",3),JewelMap("池中月","10201",2),JewelMap("雨后虹","00122",4),
            JewelMap("醉红","00012",1),JewelMap("晚风","02101",5),JewelMap("火树","20002",2),
            JewelMap("红锦","21000",4),JewelMap("落日","02021",3),JewelMap("天边雪","21122",1),
            JewelMap("织女","12120",5),JewelMap("双星","22100",3),JewelMap("鹊桥","01202",4),
            JewelMap("星轨","21212",2),JewelMap("流火","01112",1),JewelMap("玉衡","22201",5),
            JewelMap("春信","02120",2),JewelMap("寻芳","20211",4),JewelMap("蝶梦","10102",3),
            JewelMap("繁花","02002",5),JewelMap("并蒂","11220",1),JewelMap("长明","22011",4))
    }
}

enum class JewelArt(val title:String){
    DAWN("红焰"),DEW("凝露"),COIN("点金"),TWIN("并蒂"),
    MIRROR("明镜"),SAND("琉砂"),SEED("繁果"),SEAL("朱印");
    fun detail(n:Int)=when(this){
        DAWN->"每颗红钻使剑值多升 $n%"
        DEW->"有青晶时补 $n 格蓄能"
        COIN->"每颗金星获得 ${2*n} 金币"
        TWIN->"每对相邻同色使剑值多升 $n%"
        MIRROR->"左右对称使剑值多升 ${2*n}%"
        SAND->"二星以上获得 $n 份炉砂"
        SEED->"三色齐全获得 $n 枚星果"
        SEAL->"三星获得 $n 枚印章"
    }
}

data class JewelBook(
    val medals:List<Int> = List(JewelMap.routes.size){0},
    val levels:List<Int> = List(JewelArt.entries.size){0}
){
    val stars get()=medals.sum()
    val free get()=stars-levels.sumOf{it*(it+1)/2}
    fun hall(h:Int)=medals.drop(6*h).take(6).sum()
    fun open(i:Int)=i in medals.indices && (i%6==0 || medals[i-1]>=2)
    fun next()=medals.indices.firstOrNull{open(it) && medals[it]<2} ?:
        medals.indices.firstOrNull{medals[it]<3} ?: 0
    fun level(k:JewelArt)=levels[k.ordinal]
    fun train(k:JewelArt):JewelBook {
        val rank=level(k)
        if(rank>=3 || free<rank+1)return this
        return copy(levels=levels.toMutableList().apply{this[k.ordinal]++})
    }
    fun payoff(r:JewelRun):JewelPay {
        if(r.stars==0 || !open(r.plan))return JewelPay()
        return JewelPay(
            gain=2*r.stars+level(JewelArt.DAWN)*r.amount(Gem.ROSE)+level(JewelArt.TWIN)*r.pairs+
                if(r.mirror)2*level(JewelArt.MIRROR) else 0,
            charge=if(r.amount(Gem.JADE)>0)level(JewelArt.DEW) else 0,
            coins=2*level(JewelArt.COIN)*r.amount(Gem.SUN),
            sand=if(r.stars>=2)level(JewelArt.SAND) else 0,
            fruit=if(Gem.entries.all{r.amount(it)>0})level(JewelArt.SEED) else 0,
            stamp=if(r.stars==3)level(JewelArt.SEAL) else 0,
            stars=(r.stars-medals[r.plan]).coerceAtLeast(0))
    }
}

data class JewelPay(val gain:Int=0,val charge:Int=0,val coins:Int=0,val sand:Int=0,val fruit:Int=0,val stamp:Int=0,val stars:Int=0){
    val text get()=listOf("剑值 +$gain%","新增 $stars 星",
        if(charge>0)"蓄能 +$charge" else "",if(coins>0)"金币 +$coins" else "",
        if(sand>0)"炉砂 +$sand" else "",if(fruit>0)"星果 +$fruit" else "",
        if(stamp>0)"印章 +$stamp" else "").filter{it.isNotEmpty()}.joinToString("   ")
}

internal val ForgeGame.insetColors get()=JewelRun(0,look.inset).gems.filterNotNull().distinct().size

internal fun ForgeGame.estimateGems(book:JewelBook,run:JewelRun):JewelPay{
    val reward=book.payoff(run)
    if(run.stars==0 || !book.open(run.plan))return reward
    val river=if(Gem.entries.all{run.amount(it)>0})2*ink(SeasonSeal.RIVER) else 0
    return reward.copy(
        gain=reward.gain+river+if(hammerVariant==39)2*run.amount(Gem.ROSE) else 0,
        charge=reward.charge+if(hammerVariant==40)run.amount(Gem.JADE) else 0,
        stamp=reward.stamp+if(hammerVariant==41)run.amount(Gem.SUN) else 0)
}
internal val ForgeGame.canInlay get()=phase==Phase.FORGE && strikes>=6 && look.inset==0
internal fun ForgeLedger.sealGems():ForgeLedger {
    val g=game
    val run=g.inlay ?: return this
    val book=account.archive.jewels
    if(!g.canInlay || !book.open(run.plan) || run.stars==0)return this
    val p=g.estimateGems(book,run)
    val done=book.copy(medals=book.medals.toMutableList().apply{this[run.plan]+=p.stars})
    val v=g.value.percent(100+p.gain).max(g.value+java.math.BigInteger.ONE)
    return ForgeLedger(g.copy(value=v,best=maxOf(g.best,v),look=g.look.copy(inset=run.code),inlay=null,
        charge=minOf(10,g.charge+p.charge),loom=g.loom.add(p.sand),last="${run.chart.name} · ${run.stars} 星   ${p.text}"),
        account.copy(archive=account.archive.copy(jewels=done),coins=account.coins+p.coins.toBigInteger(),
            spirits=account.spirits.add(p.fruit)).earn(p.stamp))
}
