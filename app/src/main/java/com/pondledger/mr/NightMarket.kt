package com.pondledger.mr

import java.math.BigInteger

/** All buyer preferences refer to choices or results visible on the anvil. */
enum class NightBuyer(val nameTag:String,val street:String,val request:String,val custom:String,val greeting:String){
    FOX("绯茶","灯笼巷","星银矿 · 文火","第一件成交加 3 分","茶刚沏好。趁热，给我看看你的手艺。"),
    OWL("墨卷","问星楼","精准 2 锤 · 已淬印","三轮都议满再成交加 3 分","星图上缺了一笔，也许就藏在你的纹样里。"),
    PANDA("团青","翠竹里","磁铁矿 · 无损伤","两项偏好全中加 4 分","竹梢一摇，我就知道有好货来了。"),
    CRANE("丹羽","飞花桥","精饰完成 · 羽纹","卖给本夜的新客加 3 分","桥上要开戏了。让我挑个压轴的。"),
    DRAGON("澜珠","听潮埠","龙晶矿 · 烈火","封签成功后成交加 5 分","浪头越高，才越看得见珠光。"),
    STAG("秋实","鹿鸣坂","达到 5 品 · 无损伤","没用茶就成交加 3 分","这条街的老树，一年才落一次金叶。"),
    CAT("月梭","锦月坊","已镶嵌 · 星刻纹","三位客人都在场加 4 分","在月光下转个面。嗯，这一针够亮。"),
    LION("曜王","朝阳殿","精准 4 锤 · 精饰完成","卖给当夜东家加 4 分","请开匣。今日最后一声锣，由你来敲。");

    val form get()=28+ordinal
    val treasure get()=BladeLook.names[form]
    val glaze get()=StarGlaze.entries[StarGlaze.TEAFOX.ordinal+ordinal]
    fun reward(rank:Int)=when(rank){
        1->"定形 · $treasure"
        2->"星釉 · ${glaze.title}"
        3->"自由选纹 · $treasure"
        else->""
    }
    fun wish(rank:Int)=when(rank){
        0->"随意寄售一件，选我成交。"
        1->"把$treasure 卖给我，满足一项偏好。"
        2->"给$treasure 上${glaze.title}，锤满 6 次且精准 2 次，再卖给我。"
        else->"三礼已齐。$treasure 今后可自由选四种纹样。"
    }
    fun giftFor(g:ForgeGame,rank:Int):Int{
        if(rank==0)return 1
        if(g.look.appearance.shape!=form)return 0
        return when{
            rank==1 && fit(g).any{it}->2
            rank==2 && g.look.glaze==glaze.ordinal && g.strikes>=6 && g.bladePrecisionHits>=2->3
            else->0
        }
    }

    fun fit(g:ForgeGame):List<Boolean> = when(this){
        FOX->listOf(g.ore==Ore.SILVER.ordinal,g.method==ForgeMethod.STEADY)
        OWL->listOf(g.bladePrecisionHits>=2,g.temper!=Temper.NONE)
        PANDA->listOf(g.ore==Ore.IRON.ordinal,g.dents==0)
        CRANE->listOf(g.strikes>=6,g.look.appearance.motif==3)
        DRAGON->listOf(g.ore==Ore.CRYSTAL.ordinal,g.method==ForgeMethod.BRIGHT)
        STAG->listOf(g.grade>=5,g.dents==0)
        CAT->listOf(g.look.inset!=0,g.look.appearance.motif==1)
        LION->listOf(g.bladePrecisionHits>=4,g.strikes>=6)
    }
}

enum class BazaarArt(val title:String,val detail:String){
    OPEN("开张","每夜第一件，三家起报每阶加 1。"),
    HOST("东道","当夜东家的起报每阶加 1。"),
    TASTE("识货","两项偏好全中时，起报每阶加 1。"),
    INVITE("请客","每晚第 1 至第 3 件依次多 1 杯茶，每阶多覆盖一件。"),
    CALL("追光","在亮席荐货，每阶多涨 1。"),
    SEAL("心算","封签成功率每阶加 5 个百分点，最高 95%。"),
    RISK("奇货","封签成功时，每阶多涨 1。"),
    TEA("回甘","请茶时，每阶让当前选中客人的报价再涨 1。"),
    CROWD("满座","三家都在场成交，每阶多赚底价的 3%。"),
    FRIEND("故交","该客此前每成交 2 单，额外得底价的 3%，每阶多算一组。"),
    CHANGE("走街","本夜首次卖给该客时，每阶多得 1 分。"),
    FINALE("压轴","第三件成交，每阶多得 1 分和底价的 3%。")
}

enum class StallCharm(val title:String,val rule:String){
    NET("长虹","每件开局所有人多 1 耐心。"),
    BELL("金铃","亮席荐货多涨 3。"),
    BOOK("名帖","新客起报多 3。"),
    STEAM("香炉","新件多给 1 杯茶。请茶时三家多涨 1。"),
    CLOTH("锦缎","每符合一项偏好，起报多 2。"),
    FORTUNE("铜钱","封签成功率加 15 个百分点，最高 95%。"),
    SAIL("远帆","卖给东家以外的客人多 4 分。"),
    REUNION("同心","卖给本夜接待过的客人多 6 分。"),
    FISH("双鱼","成交报价达到 16，再得 2 市券和底价的 15%。")
}

data class NightSeat(val bid:Int,val patience:Int,val fit:Int,val gift:Int=0){
    val present get()=patience>0
}

data class NightLot(
    val name:String,val base:BigInteger,val seats:List<NightSeat>,val seed:Long,
    val turn:Int=0,val served:Boolean=false,val sealed:Boolean=false,val event:String=""
){
    val guests get()=seats.count{it.present}
    val over get()=turn>=3 || guests==0
    val light get()=Math.floorMod(seed,3L).toInt()
    val nextSeed get()=seed*6364136223846793005L+1442695040888963407L
    val roll get()=((nextSeed ushr 24)%100).toInt()
}

data class MarketNight(
    val id:Int,val sold:List<Int> = emptyList(),val score:Int=0,val tea:Int=2,
    val charms:Int=0,val lot:NightLot?=null
){
    val host get()=NightBuyer.entries[id%8]
    val tier get()=id/8
    val title get()=host.street+" · "+listOf("初市","闹市","盛会")[tier]
    val item get()=sold.size+1
    val choose get()=sold.size>charms.countOneBits()
    val buyers get()=listOf(host,NightBuyer.entries[(id+1+(sold.size*2+tier)%7)%8],
        NightBuyer.entries[(id+1+(sold.size*2+tier+3)%7)%8])
    val goals get()=listOf(26,40,54).map{it+tier*9+id%8}
    val stars get()=goals.count{score>=it}
    fun has(k:StallCharm)=charms and (1 shl k.ordinal)!=0
    val options get()=StallCharm.entries.indices.map{StallCharm.entries[(id*5+it*4+sold.size*2)%9]}.filterNot(::has).take(3)
    fun favor(k:StallCharm)=if(choose && k in options && lot==null)copy(charms=charms or (1 shl k.ordinal)) else this
}

data class MarketBook(
    val records:List<Int> = List(24){0},val ranks:List<Int> = List(BazaarArt.entries.size){0},
    val visits:List<Int> = List(8){0},val tickets:Int=0,val night:MarketNight?=null,
    val latest:Int= -1,val report:String="",val high:Int=0,val fullHouse:Boolean=false,val rescued:Boolean=false,
    val gifts:List<Int> = visits.map{if(it>0)1 else 0}
){
    val stars get()=records.sum()
    val sales get()=visits.sum()
    val lights get()=visits.indices.fold(0){bits,i->if(visits[i]>0)bits or (1 shl i) else bits}
    fun open(id:Int)=id in records.indices && (id==0 || records[id-1]>0)
    fun rank(k:BazaarArt)=ranks[k.ordinal]
    fun cost(k:BazaarArt)=if(rank(k)>=3)0 else (rank(k)+1)*2
    fun learn(k:BazaarArt):MarketBook{
        val n=cost(k)
        if(n==0 || n>tickets)return this
        return copy(ranks=ranks.toMutableList().also{it[k.ordinal]++},tickets=tickets-n)
    }
    fun begin(i:Int)=if(night==null && open(i))copy(night=MarketNight(i),report="") else this
    fun close()=if(night!=null && night.lot==null)copy(night=null,report="已收摊，之前的收益都已保留。") else this
    fun take(k:StallCharm)=if(night==null) this else copy(night=night.favor(k))
}

internal fun ForgeAccount.withMarket(b:MarketBook)=if(archive.market==b)this else copy(archive=archive.copy(market=b))
