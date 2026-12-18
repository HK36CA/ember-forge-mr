package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class MarketSmoke {
    @Test fun giftsFollowTheBuyerAndDoNotFillTheAtlas(){
        val blank=ForgeGame.start(7,19).takeRelic(0).grab(1).place()
        for(p in NightBuyer.entries){
            val i=p.ordinal
            var a=ForgeAccount().withMarket(MarketBook(records=List(24){1}).begin(i))
            val g=blank.copy(strikes=6,bladePrecisionHits=2,method=ForgeMethod.BRIGHT,grade=6,
                look=BladeLook(445L,p.glaze.ordinal,p.form,1))
            assertEquals(0,p.giftFor(g.copy(bladePrecisionHits=1),2))
            assertEquals(0,p.giftFor(g.copy(look=g.look.copy(glaze= -1)),2))
            for(n in 1..3){
                val lot=ForgeLedger(g,a).consign().account
                assertEquals(n,lot.archive.market.bids()!!.deal(0)!!.gift)
                a=lot.acceptBid(0)
                assertEquals(n,a.archive.market.gifts[i])
                assertTrue(a.archive.canSelect(p.form))
                assertEquals(n>=2,a.archive.unlocked(p.glaze.ordinal))
                assertEquals(n==3,a.archive.imprint(p.form))
                assertEquals(0,a.archive.discoveries)
                val m=a.archive.market
                if(n<3)a=a.withMarket(m.take(m.night!!.options.first()))
            }
            val atlas=a.archive.copy(focus=p.form,glaze=p.glaze.ordinal,print=3)
            assertEquals(p.form,atlas.decorate(BladeLook(301)).form)
            assertTrue(atlas.learned(atlas.decorate(BladeLook(301))).known(115+4*i))
        }
    }

    @Test fun saleAndPremiumAreSeparateAndEachNightCanBePlayed(){
        val g=ForgeGame.start(7,19).takeRelic(0).grab(1).place().copy(
            strikes=6,bladePrecisionHits=5,grade=8,method=ForgeMethod.STEADY,
            value="123456789123456789123456789".toBigInteger())
        var a=ForgeAccount().withMarket(MarketBook())
        for(id in 0..23){
            val m=a.archive.market
            assertTrue(m.open(id))
            if(id<23)assertFalse(m.open(id+1))
            a=a.withMarket(m.begin(id))
            repeat(3){piece->
                val r=a.archive.market.night!!
                assertEquals(3,r.buyers.distinct().size)
                assertNull(a.archive.market.opening(g.copy(strikes=2)))
                val deposit=ForgeLedger(g,a).consign()
                assertEquals(g.tribute,deposit.game.tribute)
                assertEquals(a.coins+g.sellValue,deposit.account.coins)
                assertSame(deposit,deposit.consign())
                a=deposit.account
                val bidding=a.archive.market.bids()!!
                val target=bidding.lot.light
                repeat(3){
                    val current=a.archive.market.bids()!!
                    a=a.withMarket(current.play(target,BidCall.PITCH))
                }
                val offer=a.archive.market.bids()!!
                assertSame(a.archive.market,offer.play(target,BidCall.SEAL))
                val expected=a.coins+offer.deal(target)!!.money
                a=a.acceptBid(target)
                assertEquals(expected,a.coins)
                assertSame(a,a.acceptBid(target))
                if(piece<2){
                    val b=a.archive.market
                    assertTrue(b.night!!.choose)
                    assertNull(b.opening(g))
                    a=a.withMarket(b.take(b.night.options.first()))
                }
            }
            assertNull(a.archive.market.night)
            assertTrue(a.archive.market.records[id]>0)
            if(id==0)a=a.withMarket(a.archive.market.copy(ranks=List(BazaarArt.entries.size){3}))
        }
        assertEquals(72,a.archive.market.sales)
    }
}
