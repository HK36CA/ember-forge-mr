package com.pondledger.mr

import com.pondledger.mr.ExhibitRule.*

/** Each slot judges an actual collection record. Ratings survive lineup changes. */
enum class ExhibitRule(val label:String, val match:(CollectedSword)->Boolean){
    ANY("任意馆藏",{true}),
    IRON("磁铁矿",{it.ore==0 && it.handmade}),
    SILVER("星银",{it.ore==1 && it.handmade}),
    CRYSTAL("龙晶",{it.ore==2 && it.handmade}),
    STARS("星刻纹",{it.look.appearance.motif==1}),
    FLOW("流线纹",{it.look.appearance.motif==0}),
    SCALE("鳞纹",{it.look.appearance.motif==2}),
    FEATHER("羽纹",{it.look.appearance.motif==3}),
    MARKED("精准三锤",{it.makerMarks>=3 && it.handmade}),
    HIGH("品级 +8",{it.grade>=8 && it.handmade}),
    QUENCHED("任意淬印",{it.temper!=Temper.NONE}),
    SUN("赤日金印",{it.temper==Temper.SUN}),
    TIDE("潮汐护印",{it.temper==Temper.TIDE}),
    AMBER("鎏金印",{it.temper==Temper.AMBER}),
    LATE("第七日后入藏",{it.forgedDay>=8}),
    EARLY("首日入藏",{it.forgedDay==1}),
    SOUVENIR("试炼或刻印纪念品",{!it.handmade}),
    COLOR("指定星釉",{it.look.glaze>=0}),
    ANCIENT("名剑卷",{it.look.appearance.shape<4}),
    ORBIT("异宝卷",{it.look.appearance.shape in 4..7}),
    FESTIVAL("花灯卷",{it.look.appearance.shape in 8..11}),
    BUTTERFLY("蝶梦灵刃",{it.look.appearance.shape==8}),
    WHALE("鲸歌琴弓",{it.look.appearance.shape==9}),
    LANTERN("流萤灯杖",{it.look.appearance.shape==10}),
    KITE("云鸢飞剑",{it.look.appearance.shape==11}),
    LUMINOUS("星釉花灯卷",{it.look.appearance.shape in 8..11 && it.look.glaze>=0}),
    STAR_SUN("星刻赤日印",{it.temper==Temper.SUN && it.look.appearance.motif==1}),
    PRECISE("六锤精准",{it.handmade && it.makerMarks>=6});
}

internal val CollectedSword.handmade get()=!id.startsWith("prism:") && !id.startsWith("trial:")

data class Exhibit(val title:String,val a:ExhibitRule,val b:ExhibitRule,val c:ExhibitRule) {
    val seats=listOf(a,b,c)
    companion object {
        val halls=listOf("炉边集市","海上剧院","巡星长廊","灯火天街")
        val shows=listOf(
                Exhibit("开市第一声",ANY,IRON,ANY),
                Exhibit("三色矿脉",IRON,SILVER,CRYSTAL),
                Exhibit("学徒出师",EARLY,MARKED,HIGH),
                Exhibit("潮起潮落",FLOW,ORBIT,SCALE),
                Exhibit("巨鲸和鸣",SILVER,WHALE,TIDE),
                Exhibit("银帆归港",SCALE,AMBER,COLOR),
                Exhibit("万象入画",ANCIENT,ORBIT,FESTIVAL),
                Exhibit("星河旧梦",STARS,SOUVENIR,FEATHER),
                Exhibit("七日之约",PRECISE,LATE,STAR_SUN),
                Exhibit("风起云端",FEATHER,KITE,QUENCHED),
                Exhibit("蝶入花灯",BUTTERFLY,LANTERN,SUN),
                Exhibit("长街不夜",HIGH,LUMINOUS,PRECISE)
            )
    }
}

enum class GalleryStudy(val title:String,val lesson:String){
    FORMS("临摹","逐阶开放名剑、异宝、花灯三卷的未收录器型定形。"),
    STAMP("拓纹","同一器型已知 3 / 2 / 1 种纹样后，可指定任意纹样。"),
    BOX("分红","收藏精饰作品时，每阶额外获得剑值 8% 的金币。"),
    FRUIT("果宴","收藏至少三次精准的作品，每阶额外收获一颗星果。"),
    MEDAL("行会","领取每日悬赏，每阶额外获得一枚工会印章。"),
    RESCUE("补胚","下份新契约每阶可在碎裂后补一枚剑胚。优先用远征回收。")
}

data class TourBook(
    val medals:List<Int> = List(Exhibit.shows.size){0},
    val ranks:List<Int> = List(GalleryStudy.entries.size){0},
    val show:Int=0,
    val seats:List<String> = List(3){""}
){
    val stars get()=medals.sum()
    val unspent get()=stars-ranks.sumOf{it*(it+1)/2}
    fun level(study:GalleryStudy)=ranks[study.ordinal]
    fun unlocked(i:Int)=i in medals.indices && (i%3==0 || medals[i-1]>=2)
    val current get()=Exhibit.shows[show]
    fun hall(i:Int)=medals.subList(i*3,i*3+3).sum()
    fun seat(slot:Int,key:String):TourBook{
        if(slot !in 0..2 || seats[slot]==key)return this
        val prev=seats.indexOf(key)
        return copy(seats=seats.toMutableList().apply{
            if(prev>=0 && key.isNotEmpty())this[prev]=this[slot]
            this[slot]=key
        })
    }
    fun lineup(items:List<CollectedSword>):List<CollectedSword?> = seats.map{key->
        if(key.isEmpty())null else items.firstOrNull{it.id==key}
    }
    fun starsOf(trio:List<CollectedSword?>):Int {
        if(trio.size!=3 || trio.any{it==null} || trio.map{it?.id}.distinct().size!=3)return 0
        return trio.indices.count{current.seats[it].match(requireNotNull(trio[it]))}
    }
    fun study(topic:GalleryStudy):TourBook {
        val rank=level(topic)
        if(rank>=3 || rank+1>unspent)return this
        return copy(ranks=ranks.toMutableList().apply{this[topic.ordinal]++})
    }
    private fun award(stars:Int)=stars.coerceIn(0,3)*100*(show%3+1)
    fun bonus(stars:Int)=if(stars>medals[show])award(stars)-award(medals[show]) else 0
}

internal fun ForgeAccount.openExhibit():ForgeAccount {
    val tour=archive.tour
    if(!tour.unlocked(tour.show))return this
    val rating=tour.starsOf(tour.lineup(collection))
    val bonus=tour.bonus(rating)
    if(bonus==0)return this
    val next=tour.copy(medals=tour.medals.toMutableList().apply{this[tour.show]=rating})
    return copy(archive=archive.copy(tour=next),coins=coins+bonus.toBigInteger()).earn(rating-tour.medals[tour.show])
}
