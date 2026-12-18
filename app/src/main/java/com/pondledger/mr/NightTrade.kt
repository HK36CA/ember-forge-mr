package com.pondledger.mr

import java.math.BigInteger

enum class BidCall { PITCH, SEAL, TEA }

internal fun MarketBook.opening(g:ForgeGame):NightLot?{
    val r=night ?:return null
    if(g.phase!=Phase.FORGE || g.strikes<3 || r.lot!=null || r.choose)return null
    val seats=r.buyers.map{b->
        val fit=b.fit(g).count{it}
        var start=2+2*fit
        if(r.item==1)start+=rank(BazaarArt.OPEN)
        if(b==r.host)start+=rank(BazaarArt.HOST)
        if(fit==2)start+=rank(BazaarArt.TASTE)
        if(b.ordinal !in r.sold && r.has(StallCharm.BOOK))start+=3
        if(r.has(StallCharm.CLOTH))start+=fit*2
        val extra=if(r.has(StallCharm.NET))1 else 0
        NightSeat(start,2+extra+(if(fit>=1)1 else 0)-(if(r.tier==2 && fit==0)1 else 0),fit,b.giftFor(g,gifts[b.ordinal]))
    }
    val seed=g.look.seed xor (r.id*7919L+r.item*47L)
    return NightLot(g.swordName,g.sellValue,seats,seed)
}

/** Use the regular sale once. Only the premium is still due when bidding ends. */
internal fun ForgeLedger.consign():ForgeLedger{
    val b=account.archive.market
    val r=b.night ?:return this
    val lot=b.opening(game) ?:return this
    val bonus=(if(r.item<=b.rank(BazaarArt.INVITE))1 else 0)+(if(r.has(StallCharm.STEAM))1 else 0)
    val sold=sell()
    val next=r.copy(tea=r.tea+bonus,lot=lot)
    return sold.copy(account=sold.account.withMarket(b.copy(night=next,report="")),
        game=sold.game.copy(last="夜市寄售 · ${lot.name}，底价 ${compactPoints(lot.base)} 金币已入账，不计进贡。"))
}

internal class Bidding(private val b:MarketBook,val run:MarketNight,val lot:NightLot){
    fun glow(i:Int)=i==lot.light
    fun pitch(i:Int)=if(glow(i))4+b.rank(BazaarArt.CALL)+(if(run.has(StallCharm.BELL))3 else 0) else 2
    fun chance(i:Int)=(55+10*lot.seats[i].fit+5*b.rank(BazaarArt.SEAL)+(if(run.has(StallCharm.FORTUNE))15 else 0)
        -5*run.tier+(if(glow(i))10 else 0)).coerceAtMost(95)
    val jump get()=7+b.rank(BazaarArt.RISK)
    val brew get()=2+if(run.has(StallCharm.STEAM))1 else 0
    val focusTea get()=brew+b.rank(BazaarArt.TEA)
    fun play(i:Int,move:BidCall):MarketBook{
        if(i !in 0..2 || lot.over || b.night!=run || run.lot!=lot)return b
        if(move==BidCall.TEA && run.tea<=0 || move!=BidCall.TEA && !lot.seats[i].present)return b
        val tea=move==BidCall.TEA
        val yes=move==BidCall.SEAL && lot.roll<chance(i)
        val next=lot.seats.mapIndexed{slot,s->
            when{
                tea->s.copy(bid=s.bid+(if(slot==i)focusTea else brew),patience=(s.patience+1).coerceAtMost(5))
                !s.present->s
                move==BidCall.PITCH && slot==i->s.copy(bid=s.bid+pitch(i))
                move==BidCall.PITCH->s.copy(patience=s.patience-1)
                slot!=i->s
                yes->s.copy(bid=s.bid+jump)
                else->s.copy(patience=0)
            }
        }
        val name=run.buyers[i].nameTag
        val note=when{
            tea->"请茶 · 全场回席，$name 加 $focusTea"
            move==BidCall.PITCH->"荐货 · $name 加 ${pitch(i)}"
            yes->"封签成功 · $name 加 $jump"
            else->"封签落空 · $name 离席"
        }
        val fresh=lot.copy(seats=next,turn=lot.turn+1,seed=lot.nextSeed,sealed=lot.sealed || yes,
            served=lot.served || tea,event=note)
        return b.copy(night=run.copy(lot=fresh,tea=run.tea-if(tea)1 else 0),
            rescued=b.rescued || (tea && lot.guests<3))
    }

    fun district(i:Int):Int{
        val who=run.buyers[i]
        return when(run.host){
            NightBuyer.FOX->if(run.item==1)3 else 0
            NightBuyer.OWL->if(lot.turn==3)3 else 0
            NightBuyer.PANDA->if(lot.seats[i].fit==2)4 else 0
            NightBuyer.CRANE->if(who.ordinal !in run.sold)3 else 0
            NightBuyer.DRAGON->if(lot.sealed)5 else 0
            NightBuyer.STAG->if(!lot.served)3 else 0
            NightBuyer.CAT->if(lot.guests==3)4 else 0
            NightBuyer.LION->if(who==run.host)4 else 0
        }
    }
    fun deal(i:Int):NightDeal?{
        if(i== -1 && lot.guests==0)return NightDeal(-1,0,0,1,BigInteger.ZERO)
        if(i !in 0..2 || !lot.seats[i].present)return null
        val buyer=run.buyers[i].ordinal
        val s=lot.seats[i]
        var points=s.bid+district(i)
        var premium=minOf(90,s.bid*3)
        var tickets=1+s.fit+(if(s.bid>=14)1 else 0)
        if(buyer !in run.sold)points+=b.rank(BazaarArt.CHANGE)
        else if(run.has(StallCharm.REUNION))points+=6
        if(run.has(StallCharm.SAIL) && buyer!=run.host.ordinal)points+=4
        if(run.item==3){
            points+=b.rank(BazaarArt.FINALE)
            premium+=3*b.rank(BazaarArt.FINALE)
        }
        if(lot.guests==3)premium+=3*b.rank(BazaarArt.CROWD)
        premium+=3*minOf(b.visits[buyer]/2,b.rank(BazaarArt.FRIEND))
        if(run.has(StallCharm.FISH) && s.bid>=16){
            premium+=15
            tickets+=2
        }
        // Old auctions stored only prices. First contact needs no item details.
        val rank=b.gifts[buyer]
        val gift=if(rank==0)1 else if(rank<3 && s.gift==rank+1)s.gift else 0
        return NightDeal(buyer,points,premium,tickets,lot.base.percent(premium),gift)
    }
}
internal data class NightDeal(val buyer:Int,val points:Int,val premium:Int,val tickets:Int,val money:BigInteger,val gift:Int=0)
internal fun MarketBook.bids():Bidding?=night?.let{r->r.lot?.let{Bidding(this,r,it)}}

internal fun ForgeAccount.acceptBid(i:Int):ForgeAccount{
    val b=archive.market
    val board=b.bids() ?:return this
    val d=board.deal(i) ?:return this
    val r=board.run
    val next=r.copy(sold=r.sold+d.buyer,score=r.score+d.points,lot=null)
    val done=next.sold.size==3
    val stars=if(done)next.stars else 0
    val value=maxOf(0,stars-b.records[r.id])*2+d.tickets
    val scores=b.records.toMutableList().apply{this[r.id]=maxOf(stars,this[r.id])}
    val counts=b.visits.toMutableList().apply{if(d.buyer>=0)this[d.buyer]=(this[d.buyer]+1).coerceAtMost(999999)}
    val patron=NightBuyer.entries.getOrNull(d.buyer)
    val name=patron?.nameTag ?: "仅底价"
    val gifts=b.gifts.toMutableList()
    val gift=if(patron!=null && d.gift>0){
        gifts[d.buyer]=d.gift
        "  +${patron.reward(d.gift)}"
    }else ""
    val reward="$name  +${d.points} 分 · 另得 ${compactPoints(d.money)} 金币 · $value 市券$gift"
    val report=if(!done)reward else "${r.title}   ${next.score} 分  $stars 星\n$reward"
    val ledger=b.copy(records=scores,visits=counts,gifts=gifts,report=report,high=maxOf(b.high,board.lot.seats.getOrNull(i)?.bid ?:0),
        tickets=(b.tickets+value).coerceAtMost(999999),night=next.takeUnless{done},latest=if(done)r.id else b.latest,
        fullHouse=b.fullHouse || (done && -1 !in next.sold && next.sold.distinct().size==3))
    return copy(coins=coins+d.money).withMarket(ledger)
}
