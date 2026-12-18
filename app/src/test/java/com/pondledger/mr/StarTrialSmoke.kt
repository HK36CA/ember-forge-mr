package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class StarTrialSmoke {
    private val today = 20799L

    @Test fun playPauseAndResumeKeepTheBeatAndIgnoreStaleContact() {
        val c = StarConductor(StarRun(StarChart.WYRM, today, false))
        assertNull(c.strike(1000, true, false))
        assertNull(c.strike(1100, true, false))
        assertTrue(c.advance(1800, 90))
        assertFalse(c.advance(1830, 90))
        assertEquals(StarGrade.PERFECT, c.strike(1800, true, true))
        assertNull(c.strike(3020, true, false))
        assertEquals("PM", c.run.marks)
        val back = StarConductor(c.run)
        assertFalse(back.advance(50000))
        assertNull(back.strike(51000, true, false))
        assertEquals(StarGrade.EDGE, back.strike(51800, false, false))
        assertEquals("PME", back.run.marks)
        assertEquals(1, back.run.eyeHits)
        val practice = StarConductor(StarRun(StarChart.DAWN,today,true))
        assertNull(practice.strike(500000, false, false))
        assertEquals(StarGrade.PERFECT, practice.strike(900000, true, false))
        assertEquals(1, practice.run.index)
        val end=back.run.notes.drop(back.run.index).fold(back.run){ r,_ -> r.hit(0,true,false) }
        val drill=checkNotNull(end.rehearse())
        assertEquals(end.notes.take(4),drill.notes)
        assertTrue(drill.practice && drill.rehearsal)
        assertNull(drill.rehearse())
    }

    @Test fun medalsArePaidOnceAndGiftsDoNotCompleteTheHandmadeAtlas() {
        fun play(day:Long,chart:StarChart): StarRun {
            val run = StarRun(chart,day,false)
            assertTrue(run.notes.zipWithNext().all { (a,b) -> a!=b && a in '0'..'4' && b in '0'..'4' })
            return run.notes.fold(run){ r,_ -> r.hit(0,true,false) }
        }
        var wallet = ForgeAccount()
        assertEquals(6,StarChart.entries.map { it.keepsake.appearance.run { shape to motif } }.distinct().size)
        for (chart in StarChart.entries) {
            val run=play(today,chart)
            assertEquals(3,run.stars)
            assertSame(wallet,wallet.finishChart(run.copy(practice=true)).wallet)
            val first=wallet.finishChart(run).wallet
            assertTrue(first.archive.unlocked(chart.ordinal))
            wallet=first.finishChart(run).wallet
            assertEquals(first.coins,wallet.coins)
            assertEquals(first.guild,wallet.guild)
            assertEquals(first.collection,wallet.collection)
        }
        assertEquals(0,wallet.restoreAtlas().archive.discoveries)
        val tomorrow=wallet.finishChart(play(today+1,StarChart.DAILY)).wallet
        assertEquals(6,tomorrow.collection.size)
        assertEquals(wallet.coins+StarChart.DAILY.award.toBigInteger(),tomorrow.coins)
        assertSame(tomorrow,tomorrow.finishChart(play(today,StarChart.DAILY)).wallet)
        val atlas=(1L..512L).fold(tomorrow.archive) { a, seed -> a.learned(BladeLook(seed)) }
        assertTrue(atlas.unlocked(StarGlaze.MASTER.ordinal))
        assertEquals(16,atlas.discoveries)
        val second=(1L..4096L).fold(atlas) { a,seed -> a.learned(BladeLook.roll(seed)) }
        assertEquals(BladeLook.PATTERN_COUNT,second.discoveries)
        assertTrue(second.unlocked(StarGlaze.MASTER.ordinal) && second.unlocked(StarGlaze.ECLIPSE.ordinal))
        val focused=second.copy(focus=7).decorate(BladeLook.roll(27))
        assertEquals(7,focused.appearance.shape)
        assertEquals(BladeLook.roll(27).appearance.motif,focused.appearance.motif)
    }

    @Test fun onlyAcceptedWorkCountsAndEachDaySettlesOnce() {
        val day=today-today%9
        val game=ForgeGame.start(7,41L).takeRelic(0).grab(0).place()
        val before=game.copy(strikes=5,totalStrikes=5)
        val after=before.copy(strikes=6,totalStrikes=6,precisionHits=1)
        val wallet=ForgeAccount().visitWorkshop(before,after,day)
        assertEquals(1,wallet.archive.discoveries)
        assertEquals(1,wallet.archive.journal.counts[0])
        assertSame(wallet,wallet.visitWorkshop(after,after,day))
        val orders=wallet.archive.journal.orders
        val book=orders.fold(wallet.archive.journal) { b,job -> (1..job.goal).fold(b){ d,_ -> d.mark(job) } }
        val ready=wallet.copy(archive=wallet.archive.copy(journal=book))
        val paid=(0..2).fold(ready){ a,i -> a.redeem(i,day) }
        assertEquals(wallet.guild.stamps+2,paid.guild.stamps)
        assertEquals(wallet.coins+orders.sumOf { it.fee }.toBigInteger(),paid.coins)
        assertSame(paid,paid.redeem(2,day))
        assertSame(ready,ready.redeem(1,day+1))
        assertEquals(DayBook(day+1,lifetime=3),paid.archive.journal.forDate(day+1))
    }
}
