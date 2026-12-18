package com.pondledger.mr

internal fun ForgeAccount.withTower(b:SpireBook)=if(archive.spire==b)this else copy(archive=archive.copy(spire=b))

internal fun ForgeGame.atGate(b:SpireBook):ForgeGame{
    val r=b.run ?:return this
    if(!r.ready || phase!=Phase.FORGE || strikes!=0 || tournament || airborne || climb!=null)return this
    val centered=sample.type==Mineral.FROST || fragrantCenter || relay.centered>0 || ink(SeasonSeal.SNOW)>0 ||
        supply.centered>0 || seat.steady>0 || method==ForgeMethod.CLASSIC && lantern.rank(Keepsake.STATION)>0
    return copy(climb=SpireAttempt(b.epoch),spotLane=if(centered)2 else r.lane(0))
}

internal fun ForgeLedger.spireHit(before:ForgeGame,precise:Boolean):ForgeLedger{
    val b=account.archive.spire
    val r=b.run
    val t=before.climb ?:return this
    if(game.totalStrikes!=before.totalStrikes+1)return this
    if(r==null || !b.live(before)){
        return if(game.climb==null)this else copy(game=game.copy(climb=null))
    }
    if(game.phase!=Phase.FORGE || game.strikes!=before.strikes+1)return spireMiss(b,r,t,true)
    val hit=t.hit(b,before.spotLane,precise)
    val spring=precise && r.golden(t.n) && t.hits and r.gold==0 && r.has(SpireBoon.FOUNTAIN)
    val fresh=if(spring && !game.isFrenzy)game.copy(charge=(game.charge+2).coerceAtMost(10)) else game
    if(hit.n<r.limit){
        // Preserve the existing centring and replay effects, including temporary hammer techniques.
        val fixed=game.strikes<before.sample.rank(Mineral.FROST) || game.strikes<before.relay.centered ||
            before.fragrantCenter && game.strikes<3 || game.strikes<before.ink(SeasonSeal.SNOW) ||
            before.supply.centered>1 || before.seat.steady>1 || before.verse.centered && before.verse.left>1 ||
            precise && before.verse.repeated
        return copy(game=fresh.copy(climb=hit,spotLane=if(fixed)fresh.spotLane else r.lane(hit.n)))
    }
    val stars=hit.stars(r)
    return if(stars>0)copy(game=fresh).spirePass(b,r,hit,stars) else copy(game=fresh).spireMiss(b,r,hit,false)
}

private fun ForgeLedger.spireMiss(b:SpireBook,r:SpireRun,t:SpireAttempt,broken:Boolean):ForgeLedger{
    val shield=r.has(SpireBoon.SHIELD) && !r.spent
    val bell=!shield && r.gale && r.saves<b.rank(SpireStudy.BELL)
    val cost=when{shield->0;r.gale && !bell->2;else->1}
    val life=(r.lamps-cost).coerceAtLeast(0)
    val next=if(life==0)null else r.copy(lamps=life,spent=r.spent || shield,streak=0,saves=r.saves+if(bell)1 else 0)
    val text=buildString{
        append("第 ${r.floor+1} 层  ")
        append(if(broken)"作品损毁" else "${t.points}/${r.goal} 分")
        append(when{shield->" · 金钟护灯";bell->" · 清音护灯 −1";else->" · 灯火 −$cost"})
        append(if(next==null)" · 本城结束，星级保留" else " · 再试本层")
    }
    return copy(game=game.copy(climb=null,last="$text  ·  ${game.last}"),
        account=account.withTower(b.copy(run=next,epoch=b.nextEpoch,ended=if(next==null)r.city else -1,report=text)))
}

private fun ForgeLedger.spirePass(b:SpireBook,r:SpireRun,t:SpireAttempt,stars:Int):ForgeLedger{
    fun rank(k:SpireStudy)=b.rank(k)
    val upgraded=(stars-b.medals[r.floor]).coerceAtLeast(0)
    val best=b.medals.toMutableList().apply{this[r.floor]+=upgraded}
    val gold=t.hits and r.gold==r.gold
    val perfect=t.accurate==t.n
    val chain=r.streak+1
    val finished=r.step==9
    val bonus=1+2*upgraded+(if(r.gale)2+rank(SpireStudy.PEAK) else 0)+
        (if(r.boss)2+rank(SpireStudy.CROWN) else 0)+(if(r.has(SpireBoon.GOLD))1 else 0)+
        (if(chain in 2..(1+rank(SpireStudy.MERIT)))1 else 0)
    val restore=(if((perfect || r.boss) && r.has(SpireBoon.MOON))1 else 0)+
        (if(r.step in listOf(1,4,7).take(rank(SpireStudy.LIGHT)))1 else 0)
    val life=(r.lamps+restore).coerceAtMost(r.max)
    val next=if(finished)null else r.copy(step=r.step+1,lamps=life,streak=chain,saves=if(r.step==4)0 else r.saves)
    val text=buildString{
        append("第 ${r.floor+1} 层  $stars 星  ${t.points}/${r.goal} 分  +$bonus 星辉")
        if(life>r.lamps)append("  回灯 ${life-r.lamps}")
        if(finished)append(" · ${r.place.title}通关")
        else if(next?.choose==true)append(" · 待选加护")
    }
    val book=b.copy(medals=best,light=(b.light+bonus).coerceAtMost(999999),run=next,epoch=b.nextEpoch,
        perfect=(b.perfect+if(perfect)1 else 0).coerceAtMost(999999),
        gales=(b.gales+if(r.gale)1 else 0).coerceAtMost(999999),best=maxOf(chain,b.best),
        ended=if(finished)r.city else -1,report=text,hidden=b.hidden || finished && perfect && r.gale && r.lamps==1)
    val worked=game.copy(climb=null,last="$text  ·  ${game.last}",
        charge=if(gold && !game.isFrenzy)(game.charge+rank(SpireStudy.EMBER)).coerceAtMost(10) else game.charge,
        bonus=if(perfect)(game.bonus+rank(SpireStudy.COMET)).coerceAtMost(8) else game.bonus,
        frenzyMs=if(game.isFrenzy)game.frenzyMs+200*rank(SpireStudy.AURORA) else 0)
    val a=account.withTower(book)
    return ForgeLedger(worked,if(finished)a.earn(rank(SpireStudy.STAMP)) else a)
}
