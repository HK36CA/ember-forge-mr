package com.pondledger.mr

import com.pondledger.mr.LampStep.*

enum class LampStep(val title:String) {
    PLACE("上砧"),IRON("磁铁矿上砧"),SILVER("星银上砧"),CRYSTAL("龙晶上砧"),
    STRIKE("落锤"),AIM("精准"),PAIR("二连以上"),THREE("三连以上"),
    RISE("升值"),FRENZY("入神中落锤"),GILT("品级达到 +8"),SIX("第六锤起落锤"),
    ENGRAVE("淬印"),TIDE("淬潮汐印"),SUN("淬赤日印"),
    TRIBUTE("进贡"),SELL("出售"),KEEP("收藏"),RELIC("换取遗物");

    internal fun reached(a:ForgeGame,b:ForgeGame,event:Delivery?):Boolean{
        val placed=a.phase==Phase.MATERIAL && b.phase==Phase.FORGE && a.held==b.ore
        val hit=a.phase==Phase.FORGE && b.phase==Phase.FORGE && a.totalStrikes+1==b.totalStrikes && b.strikes==a.strikes+1
        val set=a.phase==Phase.FORGE && b.phase==Phase.FORGE && a.temper==Temper.NONE && b.temper!=Temper.NONE
        val spent=b.blanks<a.blanks && b.totalStrikes==a.totalStrikes
        return when(this){
            PLACE->placed
            IRON,SILVER,CRYSTAL->placed && b.ore==ordinal-1
            STRIKE->hit
            AIM->hit && b.precisionHits>a.precisionHits
            PAIR->hit && b.chain>=2 && b.precisionHits>a.precisionHits
            THREE->hit && b.chain>=3 && b.precisionHits>a.precisionHits
            RISE->hit && b.value>a.value
            FRENZY->hit && b.isFrenzy
            GILT->hit && b.grade>=8
            SIX->hit && b.strikes>=6
            ENGRAVE->set
            TIDE->set && b.temper==Temper.TIDE
            SUN->set && b.temper==Temper.SUN
            TRIBUTE->spent && (event==Delivery.TRIBUTE || a.tournament && b.gala.sent>a.gala.sent || a.airborne && b.air.total>a.air.total)
            SELL->spent && event==Delivery.SELL
            KEEP->spent && event==Delivery.EXHIBIT
            RELIC->spent && event==Delivery.RELIC
        }
    }
}

class LanternRoute(val title:String,vararg actions:LampStep){
    val steps=actions.toList()
    val blanks=1+steps.dropLast(1).count{it in listOf(TRIBUTE,SELL,KEEP,RELIC)}
    companion object{
        val chapters=listOf("初灯","星火","渡口","归舟")
        val all=listOf(
            LanternRoute("第一盏",PLACE,STRIKE,AIM,RISE,SIX),
            LanternRoute("银枝",SILVER,STRIKE,PAIR,ENGRAVE,TRIBUTE),
            LanternRoute("焰纹",CRYSTAL,AIM,SUN,GILT,KEEP),
            LanternRoute("双星",PLACE,AIM,PAIR,STRIKE,AIM),
            LanternRoute("流星雨",PLACE,RISE,THREE,FRENZY,AIM),
            LanternRoute("七星阵",IRON,THREE,FRENZY,PAIR,GILT),
            LanternRoute("灯船",PLACE,STRIKE,RISE,AIM,TRIBUTE),
            LanternRoute("开市",SILVER,ENGRAVE,SIX,SELL,PLACE),
            LanternRoute("摆渡人",IRON,TRIBUTE,SILVER,KEEP,CRYSTAL),
            LanternRoute("小团圆",PLACE,STRIKE,AIM,SIX,KEEP),
            LanternRoute("灯下约",PLACE,TIDE,TRIBUTE,PLACE,RELIC),
            LanternRoute("双城记",CRYSTAL,SUN,SELL,IRON,TRIBUTE))
    }
}

enum class LanternArt(val title:String,val text:String){
    FUEL("初火","第一盏点亮时，每阶立即蓄能一格。"),
    BUD("花蕊","在砧上点亮第二盏，每阶为本件作品加一枚火种。"),
    RING("灯芯","从第三盏起，精准落锤每阶多两张大成功签。"),
    GUARD("流苏","从第四盏起，损伤保留比例每阶提高三个点，上限 98%。"),
    MARKET("灯市","五盏全亮后，今天卖价每阶提高 10%。"),
    SHARE("满庭","五盏全亮时，每阶额外收获一颗星果。")
}

data class LanternBook(val petals:Int=0,val cleared:Int=0,val festivals:Int=0,
                       val ranks:List<Int> = List(LanternArt.entries.size){0}){
    val count get()=Integer.bitCount(cleared)
    fun completed(i:Int)=cleared and (1 shl i)!=0
    fun open(i:Int)=i in LanternRoute.all.indices && (i%3==0 || completed(i-1))
    fun cost(art:LanternArt)=listOf(2,5,9).getOrNull(ranks[art.ordinal])
    fun study(art:LanternArt):LanternBook{
        val price=cost(art) ?:return this
        if(petals<price)return this
        return copy(petals=petals-price,ranks=ranks.toMutableList().apply{this[art.ordinal]++})
    }
}

data class LanternRun(val id:Int= -1,val light:Int=0,val settled:Boolean=false,
                      val ranks:List<Int> = List(LanternArt.entries.size){0}){
    val route get()=LanternRoute.all.getOrNull(id)
    val active get()=route!=null
    val next get()=if(settled)null else route?.steps?.getOrNull(light)
    val multiplier get()=1+id%3
    val prize get()=multiplier*when(light){3->1;4->2;5->4;else->0}
    val canBank get()=active && !settled && light in 3..4
    fun rank(art:LanternArt)=if(active)ranks[art.ordinal] else 0
}

internal val ForgeGame.canLight get()=phase==Phase.MATERIAL && held<0 && !council &&
    !wish.settled && wish.light==0 && blanks>=1

internal fun ForgeLedger.hang(id:Int):ForgeLedger{
    val shelf=account.lanterns
    if(!game.canLight || !shelf.open(id))return this
    if(game.blanks<LanternRoute.all[id].blanks)return this
    val run=LanternRun(id,ranks=shelf.ranks)
    return copy(game=game.copy(wish=run,last="灯愿 · ${run.route?.title}，先${run.next?.title}。"))
}

internal fun ForgeLedger.bankLights():ForgeLedger{
    val run=game.wish
    if(!run.active || run.settled || run.light !in 3..5)return this
    val b=account.lanterns
    val full=run.light==5
    val fresh=full && !b.completed(run.id)
    val fruit=if(full)run.rank(LanternArt.SHARE) else 0
    val book=b.copy(petals=(b.petals+run.prize).coerceAtMost(999999),
        cleared=if(full)b.cleared or (1 shl run.id) else b.cleared,festivals=b.festivals+if(full)1 else 0)
    val note=" · ${if(full)"五灯齐明" else "提前收灯"} +${run.prize} 灯花"+
        (if(fresh)"，首通 +2 印章" else "")+(if(fruit>0)"，星果 +$fruit" else "")
    return ForgeLedger(game.copy(wish=run.copy(settled=true),last=game.last+note),
        account.copy(lanterns=book,spirits=account.spirits.add(fruit)).earn(if(fresh)2 else 0))
}

/** Only accepted input transitions are eligible. A single event lights at most one lamp. */
internal fun ForgeLedger.nextLight(before:ForgeGame?,delivery:Delivery?):ForgeLedger{
    val run=game.wish
    val step=run.next ?:return this
    if(before==null || before.day!=game.day || before.wish!=run || !step.reached(before,game,delivery))return this
    val n=run.light+1
    val progress=run.copy(light=n)
    val boost=if(n==1 && game.phase==Phase.FORGE && !game.isFrenzy)run.rank(LanternArt.FUEL) else 0
    val seeds=if(n==2 && game.phase==Phase.FORGE)run.rank(LanternArt.BUD) else 0
    val next=game.copy(wish=progress,charge=(game.charge+boost).coerceAtMost(10),bonus=(game.bonus+seeds).coerceAtMost(8))
    return if(n==5)copy(game=next).bankLights() else copy(game=next)
}
