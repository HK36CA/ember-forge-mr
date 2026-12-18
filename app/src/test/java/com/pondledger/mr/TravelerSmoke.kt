package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class TravelerSmoke {
    private fun forge(note:Letter,seed:Long):ForgeGame? {
        var g=ForgeGame.start(3,seed).takeRelic(0).methodForNextBlade(note.method ?: ForgeMethod.CLASSIC)
            .grab(note.ore?.ordinal ?: 0).place()
        repeat(note.limit.takeIf { it>0 } ?: 12){
            g=g.strike(precise=true)
            if(g.phase!=Phase.FORGE)return null
            if(note.temper!=null && g.canQuench)g=g.quench(note.temper)
            if(note.pending(g).isEmpty())return g
        }
        return null
    }
    @Test fun lettersPlayableWithoutLegacyUnlocksOrGaze(){
        var wallet=ForgeAccount()
        assertFalse(wallet.archive.letters.canPin(5))
        for(note in LetterShelf.items){
            val mail=wallet.archive.letters.follow(note.id)
            assertEquals(note,mail.current)
            val made=(1L..96L).firstNotNullOfOrNull { forge(note,it) } ?: error("No solution for "+note.title)
            val before=if(note.to==Delivery.RELIC)made.openRelics() else made
            val old=ForgeLedger(before,wallet.copy(archive=wallet.archive.copy(letters=mail)))
            val next=when(note.to) {
                Delivery.TRIBUTE->old.copy(game=before.offer())
                Delivery.SELL->old.sell()
                Delivery.EXHIBIT->old.collect()
                Delivery.RELIC->old.copy(game=before.takeRelic(0))
            }
            assertEquals(next.account,next.account.deliver(before,next.game,null))
            wallet=next.account.deliver(before,next.game,note.to)
            assertEquals(note.id+1,wallet.archive.letters.count)
            assertEquals(next.account.coins+note.fee.toBigInteger(),wallet.coins)
            assertEquals(wallet,wallet.deliver(before,next.game,note.to))
            note.prize?.let { assertTrue(wallet.archive.unlocked(it.ordinal)) }
            if(note.step==1)assertEquals(-1,wallet.archive.letters.pinned)
        }
        assertEquals(-1,wallet.archive.letters.done)
        assertEquals(8,StarGlaze.entries.count { wallet.archive.unlocked(it.ordinal) })
        assertEquals(wallet.archive.letters,wallet.archive.letters.checked())
    }

    @Test fun guestsHelpOnceADayAndForecastReadsTheRealDraw() {
        val raw=ForgeGame.start(3,314L).takeRelic(0).grab(0).place().strike()
        for(f in Favor.entries) {
            val ready=raw.copy(seat=TravelerSeat(f.person.ordinal,8),charge=6,chain=3,dents=1,
                temper=if(f==Favor.KILN)Temper.SUN else Temper.NONE,tribute=raw.quota,lastRefreshDay=1)
            val g=ready.call(f)
            assertTrue(f.title,g.seat.spent)
            assertFalse(Favor.entries.any(g::favorReady))
            assertEquals(ready.rng,g.rng)
            assertEquals(TravelerSeat(f.person.ordinal,8,true),g.offer().seat)
        }
        for(seed in 1L..24L)for(precision in 0..2){
            val g=raw.copy(rng=seed,charge=if(seed%2L==0L)10 else 2)
            val mark=g.forecast(precision>0,precision==2)
            val next=g.strike(precision>0,precision==2)
            if(mark==Mark.BREAK)assertTrue(next.blanks<g.blanks)
            else assertEquals(g.projectedValue(mark,precision>0),next.value)
        }
    }
}
