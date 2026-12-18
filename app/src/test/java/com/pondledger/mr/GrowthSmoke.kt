package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class GrowthSmoke {
    @Test fun guideUsesTheSamePricesLevelsAndMilestonesAsEachSchool(){
        val a=ForgeAccount(coins=9000000.toBigInteger(),guild=Guild(500,500),
            achievements=ForgeAchievement.entries.toSet(),
            prism=PrismBook(medals=List(PrismRoute.COUNT){3}),bench=HammerBench(record7=4),
            lanterns=LanternBook(petals=200),sky=SkyJournal(List(18){3}),
            archive=StarArchive(spire=SpireBook(light=500),mine=MineralBook(sand=500),market=MarketBook(tickets=500),tales=TaleBook(pages=List(16){3},ranks=List(16){1},wax=288,stars=(1L shl 48)-1L),relay=RelayBook(coal=5000),garden=BloomGarden(pollen=5000),songs=VerseBook(ink=500),circuit=CircuitBook(List(36){3}),tour=TourBook(medals=List(12){3}),
                reef=ReefBook(medals=List(12){3},sightings=List(6){1}),
                jewels=JewelBook(List(24){3}),tide=TideBook(medals=List(16){3}),
                gala=GalaBook(stars=List(54){3}),rail=ClockBook(List(24){3})))
        val group=a.lessons()
        assertEquals(group.size,group.distinctBy{it.key}.size)
        assertEquals(School.entries.toSet(),group.filter{it.ready}.map{it.school}.toSet())
        var wallet=a
        for(lesson in group){
            var current=wallet.lessons().single{it.key==lesson.key}
            while(!current.full){
                assertTrue(current.toString(),current.ready)
                val next=wallet.trainFromGuide(current)
                assertSame(next,next.trainFromGuide(current))
                val raised=next.lessons().single{it.key==lesson.key}
                assertEquals(current.rank+1,raised.rank)
                assertEquals(current.balance-current.cost,raised.balance)
                wallet=next
                current=raised
            }
        }
        assertTrue(wallet.lessons().all{it.full && !it.ready})
        val restored=wallet.copy(achievements=emptySet()).recordAchievements(null)
        assertTrue(ForgeAchievement.GUIDE_ALL in restored.achievements)
        assertTrue(ForgeAchievement.GUIDE_TWELVE in restored.achievements)
        assertEquals(54,a.freeHammers().size)
        val spring=a.copy(archive=a.archive.copy(windWorks=5,swallow=15)).claimJourneyTools()
        assertTrue(listOf(78,79,81,82).all{"hammer-$it" in spring.ownedSkins})
        assertFalse("hammer-80" in spring.ownedSkins || "hammer-83" in spring.ownedSkins)
        val charged=a.copy(archive=a.archive.copy(stormWorks=6,thunder=15)).claimJourneyTools()
        assertTrue(listOf(72,73,75,76).all{"hammer-$it" in charged.ownedSkins})
        assertFalse("hammer-74" in charged.ownedSkins || "hammer-77" in charged.ownedSkins)
        assertEquals(a.coins,charged.coins)
        val day=DayBook(42L,WorkOrder.forDay(42L).map{it.goal})
        val fresh=ForgeAccount(achievements=setOf(ForgeAchievement.FIRST_STRIKE),archive=StarArchive(journal=day))
        val paid=fresh.collectGuide(42L)
        assertEquals((35+day.orders.sumOf{it.fee}).toBigInteger(),paid.coins)
        assertEquals(3,paid.guild.stamps)
        assertSame(paid,paid.collectGuide(42L))
    }

    @Test fun swallowToolsCountBothVolumesAndCanBeClaimedRetroactively(){
        val thresholds=listOf(3,12,24)
        for(n in 0..32){
            val thunder=(1 shl (n/2))-1
            val swallow=(1 shl (n-n/2))-1
            val start=ForgeAccount(coins=500000.toBigInteger(),archive=StarArchive(
                thunder=thunder,swallow=swallow,stormWorks=24,windWorks=24))
            val claimed=start.claimJourneyTools()
            for(i in 84..86){
                val goal=thresholds[i-84]
                assertEquals(n to goal,start.journeyProgress(i))
                assertEquals(n>=goal,"hammer-$i" in claimed.ownedSkins)
                if(n>=goal)assertSame(claimed,claimed.buy("hammer-$i"))
            }
            assertEquals(start.coins,claimed.coins)
            assertSame(claimed,claimed.claimJourneyTools())
        }
    }

    @Test fun returningRanksUseOnlyTheThreeSwallowHammers(){
        assertEquals(28,HammerArt.RETURNING.ordinal)
        assertEquals("燕归",HammerArt.RETURNING.family)
        val previous=HammerBench(training=List(84){4})
        assertNull(previous.technique(84).art)
        val cases=listOf(listOf(1,0,0) to 1,listOf(1,3,0) to 1,listOf(1,3,1) to 2,
            listOf(3,4,4) to 2,listOf(4,4,4) to 3)
        val blade=ForgeGame.start(3,19).copy(phase=Phase.FORGE,strikes=4,chain=2,frenzyMs=1200)
        for((practice,rank) in cases){
            val bench=previous.copy(training=previous.training+practice)
            for(i in 84..86)assertEquals(HammerVerse(28,rank),bench.technique(i))
            assertEquals(HammerVerse(28,rank),bench.copy(artId=28).technique(0))
            var piece=blade.copy(verse=bench.technique(84)).recite()
            repeat(rank){trip->
                assertEquals(2*(rank-trip),piece.verse.left)
                val outbound=piece.strike(true)
                assertTrue(outbound.verse.returning)
                assertEquals(piece.verse,outbound.strike(false).verse)
                val plain=outbound.copy(verse=HammerVerse()).strike(true)
                piece=outbound.strike(true)
                assertEquals(plain.grade+1,piece.grade)
                assertEquals(plain.bonus+1,piece.bonus)
            }
            assertEquals(0,piece.verse.left)
            assertSame(piece,piece.recite())
        }
    }
}
