package com.pondledger.mr

/** A specimen unlocks its own passive. Only the one selected in the guide is active. */
enum class SeaLife(val title:String,val clue:String,val gift:String,val hue:Int){
    WHALE("星潮鲸","蓝色的背上驮着一片星空，宽大的尾巴上下拍水。","入过神的作品完成第六锤时，每阶获得一枚工会印章。",0x3060FF),
    RAY("霞光鳐","两片长翅像绸扇，身后拖着一条细长飘带。","每件作品第三次精准命中后，每阶存一枚火种。",0xDB32CB),
    TURTLE("碧玉龟","绿宝石般的隆起甲壳，四片桨叶缓缓划水。","第六锤后每阶消除一处损伤，并相应恢复品级。",0x00CF8F),
    LANTERN("桃灯水母","粉色的云朵撑起伞，伞下有细长的流苏。","为作品淬印时，每阶额外获得一份炉砂。",0xFF4586),
    HORSE("金枝海马","直立的金色小客人，把尾巴卷成问号。","收藏精饰作品时，每阶获得一片水灯花瓣。",0xFF9627),
    ANGLER("引路灯鱼","夜色般的圆身，额前吊着一盏小灯。","出售品级至少 +6 的作品时，每阶多得售价 3% 的金币。",0x7444FF)
}

data class ReefTrip(val route:Int,val step:Int=0,val lights:Int=0,val misses:Int=0){
    val complete get()=step==3
    val path get()=routes[route]
    val target get()=if(complete)null else SeaLife.entries[path[step]-'0']
    val stars get()=if(!complete)0 else 1+(if(misses==0)1 else 0)+(if(lights==3)1 else 0)
    fun observe(id:Int,golden:Boolean):ReefTrip{
        if(complete || id !in SeaLife.entries.indices)return this
        if(target?.ordinal!=id)return copy(misses=(misses+1).coerceAtMost(999))
        return copy(step=step+1,lights=lights+if(golden)1 else 0)
    }
    companion object{
        val titles=listOf("初见潮汐","银沙之上","云朵的尾巴","海底灯会","过往的星光","王宫来客",
            "绸扇谜语","深水长梦","逐浪之歌","珊瑚迷航","夜海引路","潮生万象")
        val routes=listOf("021","234","305","453","510","142","134","025","201","342","503","415")
    }
}

data class ReefBook(
    val medals:List<Int> = List(ReefTrip.routes.size){0},
    val sightings:List<Int> = List(SeaLife.entries.size){0},
    val ranks:List<Int> = List(SeaLife.entries.size){0},
    val selected:Int= -1,
    val trip:ReefTrip?=null
){
    val stars get()=medals.sum()
    val points get()=stars-ranks.sumOf{it*(it+1)/2}
    val count get()=sightings.count{it>0}
    val companion get()=SeaLife.entries.getOrNull(selected)?.takeIf{ranks[selected]>0}
    fun open(route:Int)=route in medals.indices && (route%3==0 || medals[route-1]>0)
    fun start(i:Int):ReefBook{
        if(trip!=null || !open(i))return this
        return copy(trip=ReefTrip(i))
    }
    fun observe(id:Int,bright:Boolean):ReefBook{
        val journey=trip ?:return this
        val next=journey.observe(id,bright)
        if(next==journey)return this
        val raised=medals.toMutableList()
        if(next.complete)raised[next.route]=maxOf(raised[next.route],next.stars)
        val seen=sightings.toMutableList()
        if(next.step>journey.step)seen[id]=(seen[id]+1).coerceAtMost(999999)
        return copy(trip=next,medals=raised,sightings=seen)
    }
    fun study(life:SeaLife):ReefBook{
        val i=life.ordinal
        val level=ranks[i]
        if(level>=3 || points<=level || sightings[i]<1)return this
        return copy(ranks=ranks.toMutableList().apply{this[i]++})
    }
    fun choose(i:Int):ReefBook{
        if(i!= -1 && (i !in ranks.indices || ranks[i]==0))return this
        return copy(selected=i)
    }
}

internal fun ForgeLedger.reefGift(before:ForgeGame?,delivery:Delivery?):ForgeLedger{
    val book=account.archive.reef
    val guide=book.companion ?:return this
    if(before?.phase!=Phase.FORGE)return this
    val rank=book.ranks[guide.ordinal]
    val same=game.phase==Phase.FORGE && before.blanks==game.blanks
    val hit=same && game.totalStrikes>before.totalStrikes
    val last=hit && game.strikes==6
    fun report(reward:String)=game.last+"  ·  ${guide.title} $reward"
    return when(guide){
        SeaLife.WHALE->if(last && game.frenzyCount>0)copy(account=account.earn(rank),
            game=game.copy(last=report("印章 +$rank"))) else this
        SeaLife.RAY->if(hit && before.bladePrecisionHits==2 && game.bladePrecisionHits==3 && game.bonus<8){
            val fuel=minOf(8-game.bonus,rank)
            copy(game=game.copy(bonus=game.bonus+fuel,last=report("火种 +$fuel")))
        }else this
        SeaLife.TURTLE->if(last && game.dents>0){
            val n=minOf(rank,game.dents)
            copy(game=game.copy(dents=game.dents-n,grade=(game.grade+n).coerceAtMost(299),
                last=report("修复 $n 处")))
        }else this
        SeaLife.LANTERN->if(same && before.temper==Temper.NONE && game.temper!=Temper.NONE)
            copy(game=game.copy(loom=game.loom.add(rank),last=report("炉砂 +$rank"))) else this
        SeaLife.HORSE->if(delivery==Delivery.EXHIBIT && before.strikes>=6 && game.blanks<before.blanks)
            copy(account=account.copy(lanterns=account.lanterns.copy(petals=(account.lanterns.petals+rank).coerceAtMost(999999))),
                game=game.copy(last=report("花瓣 +$rank"))) else this
        SeaLife.ANGLER->if(delivery==Delivery.SELL && before.grade>=6 && game.blanks<before.blanks){
            val extra=before.sellValue.percent(3*rank)
            copy(account=account.copy(coins=account.coins+extra),game=game.copy(last=report("金币 +${compactPoints(extra)}")))
        }else this
    }
}
