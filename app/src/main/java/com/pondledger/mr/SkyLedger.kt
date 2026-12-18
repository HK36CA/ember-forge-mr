package com.pondledger.mr

enum class SkyStudy(val title:String,val text:String){
    FRAME("龙骨","船体上限和初值每阶多 1。"),
    CARGO("货舱","起航时每阶多带 1 枚铆钉。"),
    PATCH("船匠","修船每阶少花 1 枚铆钉。"),
    BUNKER("仓廪","起航时每阶多带 1 份炉砂。"),
    KILN("暖炉","每站第一块剑胚上砧多蓄能 1 格／阶。"),
    TRADE("通商","每站装满时，港口酬金提高 25%／阶。")
}

data class SkyJournal(val records:List<Int> = List(18){0},val ranks:List<Int> = List(6){0},
                      val wins:Int=0,val best:Int=0,val crowns:Int=0){
    val stars get()=records.sum()
    val available get()=stars-ranks.sumOf{n->when(n){2->8;1->2;else->0}.toLong()}.toInt()
    fun price(topic:SkyStudy)=listOf(2,6).getOrNull(ranks[topic.ordinal])
    fun learn(topic:SkyStudy):SkyJournal{
        val cost=price(topic) ?:return this
        if(available<cost)return this
        return copy(ranks=ranks.toMutableList().apply{this[topic.ordinal]++})
    }
    fun cleared(ship:SkyFleet)=wins and (1 shl ship.ordinal)!=0
    fun launch(v:SkyFleet,seed:Long):SkyTrip{
        val fleet=if(stars>=v.stars)v else SkyFleet.SUN
        return SkyTrip(ship=fleet.ordinal,hull=fleet.hull+ranks[SkyStudy.FRAME.ordinal],
            bolts=fleet.rivets+ranks[SkyStudy.CARGO.ordinal],seed=seed xor 0x367D54F37L,launch=ranks)
    }
}

internal data class CargoPlan(val added:List<Int> = listOf(0,0,0),val ink:Boolean=false,
                              val net:Boolean=false,val special:Boolean=false,val rivets:Int=0){
    val count get()=added.sum()
}
internal fun ForgeGame.planCargo():CargoPlan{
    val stop=air.stop ?:return CargoPlan()
    if(!airborne || phase!=Phase.FORGE || strikes<1 || air.full)return CargoPlan()
    val pack=mutableListOf(0,0,0)
    val missing=air.missing.toMutableList()
    val units=1+(if(bladePrecisionHits>=3 || strikes>=5)1 else 0)+(if(strikes>=6)1 else 0)+
        air.level(ShipKit.entries[ore])
    pack[ore]=minOf(units,missing[ore])
    missing[ore]-=pack[ore]
    // Spend adaptable boxes on the largest remaining shortage, stable in rack order for ties.
    fun wild(n:Int):Boolean{
        var used=false
        repeat(n){
            val i=missing.indices.maxBy{missing[it]}
            if(missing[i]>0){
                pack[i]++
                missing[i]--
                used=true
            }
        }
        return used
    }
    val special=stop.law.matches(this)
    if(special)wild(1+air.level(ShipKit.CHART))
    val ink=air.ship==1 && !air.usedInk && temper!=Temper.NONE && wild(1)
    val net=!air.usedNet && strikes>=6 && wild(air.level(ShipKit.NET))
    return CargoPlan(pack,ink,net,special,if(bladePrecisionHits>=3)air.level(ShipKit.INLAY) else 0)
}

internal fun ForgeGame.loadCargo():ForgeGame{
    val plan=planCargo()
    if(plan.count==0)return this
    val a=air.copy(packed=air.packed.mapIndexed{i,n->n+plan.added[i]},usedInk=air.usedInk || plan.ink,
        usedNet=air.usedNet || plan.net,bolts=air.bolts+plan.rivets,hints=air.hints+if(plan.special)1 else 0)
    val report="装船 ${plan.added.cargoText()}"+(if(a.full)" · 本港已装满" else " · 还差 ${a.missing.cargoText()}")+
        (if(plan.rivets>0)" · 铆钉 +${plan.rivets}" else "")
    return copy(air=a).spendSword(report)
}

internal val ForgeGame.airPay get()=if(air.full)(50*day*(if(air.danger)2 else 1)*(100+25*air.boost(SkyStudy.TRADE))/100) else 0
internal val ForgeGame.airFails get()=air.hull<=air.damage || day==9 && !air.full
internal val ForgeGame.airPoints get()=air.total*10+(if(air.full)50+(if(air.danger)50 else 0) else 0)+air.hints*5
internal val ForgeGame.airSand get()=if(air.full)1+(if(air.hints>0)1 else 0) else 0
internal val ForgeGame.shipMotion get()=if(airborne)ShipDisplay(air.ship,air.total,air.stop?.volume ?: 0,air.hull) else null

internal fun ForgeLedger.sail():ForgeLedger{
    val g=game
    val a=g.air
    if(!g.airborne || g.phase!=Phase.DUSK || a.stop==null)return this
    val journal=account.sky
    val win=!g.airFails && g.day==9
    val stars=a.stars
    val total=a.score+g.airPoints
    val update=journal.copy(records=journal.records.toMutableList().apply{this[a.port]=maxOf(this[a.port],stars)},
        best=maxOf(journal.best,total),wins=if(win)journal.wins or (1 shl a.ship) else journal.wins,
        crowns=journal.crowns+if(win)1 else 0)
    val wallet=account.copy(sky=update,coins=account.coins+g.airPay.toBigInteger())
        .earn((update.stars-journal.stars)+(if(win)6 else 0))
    val cleared=a.copy(hull=(a.hull-a.damage).coerceAtLeast(0),score=total,bolts=a.bolts+a.income,
        seals=a.seals+(if(a.full)1 else 0),storm=a.storm+(if(a.full && a.danger)1 else 0))
    val report="${a.stop?.name} · $stars 星  航分 +${g.airPoints}  铆钉 +${a.income}"+
        if(a.damage>0)"  船体 −${a.damage}" else ""
    val game=g.copy(air=cleared,loom=g.loom.add(g.airSand),last=report)
    return ForgeLedger(when{
        g.airFails->game.copy(phase=Phase.LOST,last=if(cleared.hull==0)"船体耗尽，停船返修。$report" else "最终港货单未满。$report")
        win->game.copy(phase=Phase.WON)
        else->game.nextHarbor().copy(shift=account.career.shift,seat=account.archive.letters.seat())
    },wallet)
}
