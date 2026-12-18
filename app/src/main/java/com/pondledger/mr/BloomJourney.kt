package com.pondledger.mr

internal fun ForgeAccount.grow(b:BloomGarden)=if(b==archive.garden)this else copy(archive=archive.copy(garden=b))

internal fun ForgeAccount.pickFlower(i:Int):ForgeAccount{
    val b=archive.garden
    val next=b.harvest(i)
    if(next===b)return this
    val rare=b.plots[i].flower?.tier==2
    val gold=if(rare)10*b.rank(BloomSkill.TREASURE) else 0
    val paid=grow(next)
    return if(gold>0)paid.copy(coins=coins+gold.toBigInteger()) else paid
}

internal fun ForgeAccount.pickAll()=archive.garden.plots.indices.fold(this){a,i->a.pickFlower(i)}

internal fun ForgeAccount.bloomPair(i:Int,j:Int):ForgeAccount{
    val b=archive.garden
    val child=b.pair(i,j) ?:return this
    val paid=pickFlower(i).pickFlower(j)
    val bud=BloomPot(child.ordinal).grow(b.rank(BloomSkill.SPROUT))
    return paid.grow(paid.archive.garden.copy(joined=(b.joined+1).coerceAtMost(999999),
        plots=paid.archive.garden.plots.toMutableList().apply{this[j]=bud}))
}

internal fun ForgeAccount.buyRain():ForgeAccount{
    val b=archive.garden
    if(guild.stamps<=0 || b.dew>999999-b.rate)return this
    return grow(b.sprinkle(b.rate)).copy(guild=guild.copy(stamps=guild.stamps-1))
}

internal fun ForgeAccount.sendFlowers(id:Int,old:Int):ForgeAccount{
    val b=archive.garden
    if(!b.canSend(id) || b.orders[id]!=old)return this
    val cost=old+1
    val items=b.bag.toMutableList()
    for(i in ordersOfBloom[id])items[i]-=cost
    val next=b.copy(orders=b.orders.toMutableList().apply{this[id]=cost},bag=items)
        .sprinkle(b.rank(BloomSkill.WELCOME)).dust(4*cost)
    val fee=40*cost+12*b.rank(BloomSkill.FESTIVAL)
    return grow(next).copy(coins=coins+fee.toBigInteger()).earn(1)
}

/** Grant exactly one pulse on the transition to a completed piece. No triggers from inspection or menus. */
internal fun ForgeLedger.bloomStrike(before:ForgeGame):ForgeLedger{
    if(before.phase!=Phase.FORGE || game.phase!=Phase.FORGE || game.strikes!=before.strikes+1)return this
    var b=account.archive.garden
    if(game.stanza?.beat==3 && before.stanza?.beat==2)b=b.dust(b.rank(BloomSkill.NOTE))
    if(game.strikes==6){
        val more=if(game.bladePrecisionHits>=4)b.rank(BloomSkill.STRIKE) else 0
        if(b.growing>0)b=b.copy(plots=b.plots.map{it.grow(1)})
        b=b.sprinkle(1+more)
    }
    return if(b===account.archive.garden)this else ForgeLedger(game,account.grow(b))
}

internal fun ForgeLedger.burnPerfume():ForgeLedger{
    val b=account.archive.garden
    val k=b.fragrance ?:return this
    val g=game
    if(g.phase!=Phase.FORGE || g.strikes!=0 || g.perfume!= -1)return this
    val ward=k==Perfume.VEIL || k==Perfume.PEARL
    val power=b.rank(BloomSkill.FORGE)+(if(g.hammerVariant==57)1 else 0)+when(k){Perfume.VEIL->1;Perfume.GALAXY->3;else->0}
    val sparks=b.rank(BloomSkill.SPARK)+if(k==Perfume.FLARE || k==Perfume.PEARL)2 else 0
    val sand=(if(g.hammerVariant==58)1 else 0)+when(k){Perfume.SAND->2;Perfume.GALAXY->1;else->0}
    val price=when(k){Perfume.CROWN->g.value.percent(125);Perfume.GALAXY->g.value.percent(130);else->g.value}
    val centered=k==Perfume.MIND || k==Perfume.PEARL
    val piece=g.copy(perfume=k.ordinal,ward=g.ward || ward,spotLane=if(centered)2 else g.spotLane,
        bonus=(g.bonus+sparks).coerceAtMost(8),charge=(g.charge+power).coerceAtMost(10),value=price,loom=g.loom.add(sand),
        last=g.last+" · ${k.title}花香生效")
    return ForgeLedger(piece,account.grow(b.copy(scent= -1,used=(b.used+1).coerceAtMost(999999))))
}

internal val ForgeGame.fragrantCenter get()=strikes<3 && (perfume==Perfume.MIND.ordinal || perfume==Perfume.PEARL.ordinal)
