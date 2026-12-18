package com.pondledger.mr

/** A tile stores one purely magical gem flower. Growth advances on a forge event, never on wall time. */
enum class Bloom(val title:String,val tint:Int,val petals:Int,val a:Int= -1,val b:Int= -1){
    FIRE("焰心牡丹",0xFF2739,9),
    ICE("霜铃花",0x96EAFF,6),
    SUN("琥珀葵",0xFFBD12,12),
    MOON("紫月兰",0xAD47FF,5),
    ROSE("霞光莲",0xFF7AC2,8,0,1),
    DAHLIA("赤金焰",0xFF611F,11,0,2),
    RUBY("绯辰星",0xE6196D,4,0,3),
    JADE("翠云菊",0xADFF35,12,1,2),
    LAKE("深海莲",0x325CFF,8,1,3),
    TWIST("霓虹轮",0xFF3DA4,5,2,3),
    MAGNOLIA("珍珠玉兰",0xFFF6EE,6,4,7),
    PRISM("夜虹晶莲",0x5925C9,10,6,8);

    val tier get()=when(ordinal){in 0..3->0;in 4..9->1;else->2}
    val turns get()=2+tier
    val recipe get()=if(a<0)"初始花种" else entries[a].title+" ＋ "+entries[b].title
    val core get()=when(this){
        ICE,ROSE->0x1366EF
        SUN->0xFE6400
        MOON,RUBY->0xFFFFED
        JADE->0x02F3E7
        LAKE->0xFBFEFF
        MAGNOLIA->0xFFA6AC
        PRISM->0x36FFF4
        else->0xFFEB45
    }
    companion object{
        fun pair(i:Int,j:Int)=if(i==j || i<0 || j<0)null else entries.find{it.a==minOf(i,j) && it.b==maxOf(i,j)}
    }
}

data class BloomPot(val id:Int= -1,val steps:Int=0){
    val flower get()=Bloom.entries.getOrNull(id)
    val ripe get()=flower?.let{steps>=it.turns}==true
    val remaining get()=flower?.let{(it.turns-steps).coerceAtLeast(0)} ?:0
    fun grow(n:Int)=if(n<=0 || remaining==0)this else copy(steps=steps+minOf(remaining,n))
}

enum class BloomSkill(val title:String,val detail:String){
    STEM("晨露","每次用印章兑换花露，每阶多得 1 滴。"),
    TRELLIS("藤架","每阶多开放 1 个花位。"),
    SPROUT("新芽","每阶让合绽后的新花提前生长 1 轮。"),
    SUN("丰收","额外获得一朵花。各阶分别每采收 4、3、2 次触发。"),
    FESTIVAL("花市","每阶让每颗花笺星额外获得 12 金币。"),
    STRIKE("珠雨","契约中精饰且精准至少四次，每阶多存 1 滴花露。"),
    SHINE("琉光","每回采收时，每阶多得 1 花粉。"),
    TREASURE("珍藏","采收珍稀花时，每阶多得 10 金币。"),
    FORGE("留香","使用花香上砧时，每阶另有 1 格蓄能。"),
    SPARK("余温","使用花香上砧时，每阶另得 1 枚火种。"),
    NOTE("余韵","在契约中完成炉诀收尾时，每阶多得 1 花粉。"),
    WELCOME("迎客","交付一张花笺时，每阶回赠 1 滴花露。")
}

enum class Perfume(val title:String,val detail:String,vararg val flowers:Int){
    FLARE("暖阳","新胚火种 +2",0,2),
    VEIL("雾月","新胚自带护印，蓄能 +1",1,3),
    CROWN("朝霞","新胚价值 +25%",4,5),
    MIND("凝心","前三锤标记居中",6,7),
    SAND("星尘","上砧时炉砂 +2",8,9),
    PEARL("珍珠","护印，前三锤标记居中，火种 +2",10),
    GALAXY("虹光","新胚价值 +30%，蓄能 +3，炉砂 +1",11)
}

enum class BloomChapter(val title:String,val jobs:List<List<Int>>){
    FIRST("初晴",listOf(listOf(0),listOf(1),listOf(2),listOf(3))),
    SONG("四象",listOf(listOf(0,1),listOf(1,2),listOf(2,3),listOf(0,3))),
    DAWN("日出",listOf(listOf(4),listOf(5),listOf(6),listOf(4,5,6))),
    DUSK("入夜",listOf(listOf(7),listOf(8),listOf(9),listOf(7,8,9))),
    FAIR("夜市",listOf(listOf(4,2,0),listOf(5,3,9),listOf(6,8,1),listOf(9,7,0))),
    RARE("星海",listOf(listOf(10),listOf(11),listOf(4,7,10),listOf(6,8,11)));
    val glaze get()=StarGlaze.entries[StarGlaze.GARDEN_RED.ordinal+ordinal]
}
internal val ordersOfBloom=BloomChapter.entries.flatMap{it.jobs}
internal enum class GardenAction(val label:String){TEND("播种采收"),PAIR("合绽"),MOVE("移栽")}

data class BloomGarden(
    val plots:List<BloomPot> = List(9){BloomPot()},val bag:List<Int> = List(12){0},val known:Int=15,
    val dew:Int=9,val pollen:Int=0,val skills:List<Int> = List(BloomSkill.entries.size){0},
    val orders:List<Int> = List(24){0},val picked:Int=0,val joined:Int=0,val scent:Int= -1,val used:Int=0
){
    fun rank(k:BloomSkill)=skills[k.ordinal]
    fun price(k:BloomSkill)=listOf(12,30,60,0)[rank(k)]
    fun unlocked(k:Bloom)=known and (1 shl k.ordinal)!=0
    val spaces get()=6+rank(BloomSkill.TRELLIS)
    val ripe get()=plots.count{it.ripe}
    val growing get()=plots.count{it.remaining>0}
    val stars get()=orders.sum()
    val total get()=Integer.bitCount(known)
    val fragrance get()=Perfume.entries.getOrNull(scent)
    fun chapter(i:Int)=orders.drop(i*4).take(4).sum()
    fun learn(k:BloomSkill):BloomGarden{
        val cost=price(k)
        if(cost==0 || pollen<cost)return this
        return copy(pollen=pollen-cost,skills=skills.toMutableList().apply{this[k.ordinal]++})
    }
    private fun put(i:Int,p:BloomPot)=copy(plots=plots.toMutableList().apply{this[i]=p})
    fun plant(i:Int,k:Bloom):BloomGarden{
        if(i !in 0 until spaces || plots[i].id>=0 || !unlocked(k))return this
        return put(i,BloomPot(k.ordinal))
    }
    fun fill(k:Bloom)=plots.indices.fold(this){b,i->b.plant(i,k)}
    fun move(i:Int,j:Int):BloomGarden{
        if(i !in 0 until spaces || j !in 0 until spaces || i==j || plots[i].id<0)return this
        return copy(plots=plots.toMutableList().apply{this[i]=plots[j];this[j]=plots[i]})
    }
    fun adjacent(i:Int,j:Int)=i in 0 until spaces && j in 0 until spaces &&
        kotlin.math.abs(i%3-j%3)+kotlin.math.abs(i/3-j/3)==1
    fun pair(i:Int,j:Int):Bloom?{
        if(!adjacent(i,j) || !plots[i].ripe || !plots[j].ripe)return null
        return Bloom.pair(plots[i].id,plots[j].id)
    }
    fun rain():BloomGarden{
        if(dew<=0 || growing==0)return this
        return copy(plots=plots.map{it.grow(1)},dew=dew-1)
    }
    fun sprinkle(n:Int)=if(n<=0)this else copy(dew=(dew+n).coerceAtMost(999999))
    fun dust(n:Int)=if(n<=0)this else copy(pollen=(pollen+n).coerceAtMost(999999))
    val rate get()=3+rank(BloomSkill.STEM)
    val bonusEvery get()=if(rank(BloomSkill.SUN)==0)0 else 5-rank(BloomSkill.SUN)
    fun harvest(i:Int):BloomGarden{
        val pot=plots.getOrNull(i) ?:return this
        if(!pot.ripe || i>=spaces)return this
        val k=pot.flower ?:return this
        val n=(picked+1).coerceAtMost(999999)
        val bonus=if(bonusEvery>0 && n%bonusEvery==0)1 else 0
        val items=bag.toMutableList().apply{this[k.ordinal]=(this[k.ordinal]+1+bonus).coerceAtMost(999999)}
        return put(i,BloomPot()).copy(bag=items,picked=n,known=known or (1 shl k.ordinal))
            .dust(1+k.tier*2+rank(BloomSkill.SHINE))
    }
    fun covers(ids:List<Int>,n:Int)=ids.isNotEmpty() && ids.all{bag[it]>=n}
    fun canSend(index:Int)=index in orders.indices && orders[index]<3 && covers(ordersOfBloom[index],orders[index]+1)
    fun canWear(k:Perfume)=k.flowers.all{bag[it]>0 || fragrance?.flowers?.contains(it)==true}
    fun wear(id:Int):BloomGarden{
        if(id==scent || id!= -1 && Perfume.entries.getOrNull(id)?.let(::canWear)!=true)return this
        val herbs=bag.toMutableList()
        fragrance?.flowers?.forEach{herbs[it]=(herbs[it]+1).coerceAtMost(999999)}
        Perfume.entries.getOrNull(id)?.flowers?.forEach{herbs[it]--}
        return copy(scent=id,bag=herbs)
    }
}
