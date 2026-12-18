package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TaleSmoke{
    @Test fun lanternsRequireFreshHitsAndOnlyCompletedDeliveriesAdvanceTheBook(){
        val a=ForgeAccount(archive=StarArchive(tales=TaleBook().follow(0)))
        val g=ForgeGame.start(3,5498).takeRelic(0).grab(0).place().beginTale(a.archive.tales)
            .copy(strikes=2,bladePrecisionHits=2)
        val result=ForgeLedger(g.offer(),a)
        assertSame(a,result.turnPage(g,Delivery.SELL).account)
        val won=result.turnPage(g,Delivery.TRIBUTE)
        val b=won.account.archive.tales
        assertEquals(4,b.wax)
        assertEquals(1,b.active)
        assertSame(won,won.turnPage(g,Delivery.TRIBUTE))
        val second=g.copy(strikes=1,lantern=TaleRun(id=1))
        val lit=second.catchLantern()
        assertEquals(1,lit.lantern.lit)
        assertSame(lit,lit.catchLantern())
        val automatic=lit.copy(strikes=2).lanternHit(lit,true,false)
        assertEquals(2,automatic.lantern.lit)
        assertEquals(0,b.follow(3).pages[1])
        var total=TaleBook()
        for(i in 0..47)total=total.light(i,true)
        assertEquals(48,total.perfect)
        assertEquals(16,total.endings)
        for(k in Keepsake.entries)total=total.train(k).train(k)
        assertEquals(0,total.wax)
        assertEquals(48,total.ranks.sum())
    }
}
