package com.pondledger.mr

import java.math.BigInteger
import org.junit.Assert.*
import org.junit.Test

class ForgeEconomySmoke {
    private val huge = BigInteger.TEN.pow(88) + 123456789.toBigInteger()
    private fun sword() = ForgeGame.start(3,19).takeRelic(0).grab(0).place().copy(value = huge)

    @Test fun newRelicsApplyOnTheAdvertisedActions() {
        val levels=Relic.entries.map { if (it.ordinal >= Relic.LENS.ordinal) 2 else 0 }
        val blade=sword().copy(relics=levels,strikes=2,charge=0,value=100.toBigInteger(),rng=0)
        assertEquals(70,blade.gazeDwellPercent)
        assertEquals(1.24f,blade.gazeRadiusScale,.0001f)
        assertEquals(85.toBigInteger(),blade.projectedValue(Mark.DENT,false))
        assertEquals(4,blade.strike(true).charge)
        assertEquals(6,blade.strike(true,true).charge)
        assertEquals(2,blade.copy(strikes=0).strike(true).charge)
        for (seed in 0L..45L) {
            val shelf=ForgeGame.start(3,seed).shelf
            assertTrue(shelf.any { !Relic.entries[it].needsEyes })
            assertEquals(3,shelf.distinct().size)
        }
    }

    @Test fun achievementsSurviveNewContractsAndRequireEvidence() {
        val blank = sword()
        val fresh = ForgeAccount()
        assertTrue(fresh.recordAchievements(blank).achievements.isEmpty())
        val six = blank.copy(strikes=6, totalStrikes=6, bladePrecisionHits=6, precisionHits=6)
        val forged = fresh.recordAchievements(six)
        assertTrue(ForgeAchievement.FINISHED in forged.achievements)
        assertTrue(ForgeAchievement.SIX_TRUE in forged.achievements)
        assertFalse(ForgeAchievement.EYE_HAMMER in forged.achievements)
        assertFalse(ForgeAchievement.SIX_TRUE in fresh.recordAchievements(six.copy(bladePrecisionHits=5)).achievements)
        assertFalse(ForgeAchievement.FINISHED in fresh.recordAchievements(six.copy(phase=Phase.DUSK, blanks=0)).achievements)
        assertSame(forged, forged.recordAchievements(ForgeGame.start(3,21)))
        val museum = ForgeLedger(six,forged).collect().account.recordAchievements(null,inventoryChanged=true)
        assertTrue(ForgeAchievement.COLLECTOR in museum.achievements)
        assertFalse(ForgeAchievement.FIRST_SIGHT in museum.achievements)
        assertTrue(ForgeAchievement.EXACT in museum.recordAchievements(null,ForgeAchievement.EXACT).achievements)
    }

    @Test fun largeAmountsAndDispositionAreConserved() {
        val blade = sword()
        val initial = ForgeLedger(blade,ForgeAccount())
        assertEquals(BladeStage.BLANK,blade.bladeStage)
        assertEquals("剑胚",blade.swordName)
        assertEquals("剑胚",blade.openRelics().swordName)
        assertSame(initial,initial.collect())
        val sold = initial.sell()
        assertEquals(huge,sold.account.coins)
        assertEquals(BigInteger.ZERO,sold.game.tribute)
        assertFalse(sold.game.last.contains(blade.look.formName))
        assertEquals(sold,sold.sell())
        val firstHit = blade.strike()
        assertEquals(BladeStage.SHAPED,firstHit.bladeStage)
        assertTrue(firstHit.swordName.endsWith(blade.look.formName))
        assertTrue(firstHit.last.contains(blade.look.formName))
        assertEquals(blade.look,firstHit.look)
        val kept = ForgeLedger(firstHit,initial.account).collect()
        assertEquals(blade.look,kept.account.displaySword!!.look)
        assertEquals(firstHit.value,kept.account.collection.single().value)
        assertEquals(firstHit.swordName,kept.account.collection.single().name)
        assertEquals(BladeStage.BLANK,kept.game.bladeStage)
        assertEquals(kept,kept.collect().sell())
        assertEquals(BigInteger.ZERO,kept.account.coins)
        val tray = blade.offer()
        assertEquals(blade.totalOfferValue, tray.tribute)
        val atBell = ForgeLedger(tray.copy(phase=Phase.DUSK,day=3),ForgeAccount())
        val finished = atBell.bell()
        assertEquals(Phase.WON,finished.game.phase)
        assertEquals((tray.tribute-46.toBigInteger())*7.toBigInteger()/10.toBigInteger(),finished.account.coins)
        assertEquals(finished,finished.bell())
        val next = blade.projectedValue(Mark.BLOOM,true)
        assertTrue(next > huge && next < huge * 2.toBigInteger())
        val legacy = """{"tribute":$huge,"last":"旧档字段 \"value\":27","best":7.99001E32}"""
        val protected = ForgeSave.protectLegacyAmounts(legacy)
        assertTrue(protected.contains(""""tribute":"$huge""""))
        assertTrue(protected.contains("""\"value\":27"""))
        assertEquals(BigInteger("799001"+"0".repeat(27)),ForgeSave.amount("7.99001E32"))
        assertTrue(blade.copy(days=24,day=200).quota > Long.MAX_VALUE.toBigInteger())
    }

    @Test fun inheritanceAndShopRespectOwnershipAndBudgets() {
        val inventory = List(Relic.entries.size){2}
        var account = ForgeAccount(coins=huge).inheritanceFrom(0,sword().copy(relics=inventory))
        repeat(2) { account=account.changeInheritance(Relic.RING,1).changeInheritance(Relic.TOLL,1) }
        account=account.changeInheritance(Relic.BELL,1)
        assertEquals(account,account.changeInheritance(Relic.SCALE,1))
        assertEquals(0,account.inheritanceFrom(1,sword()).selectedRelics.sum())
        assertEquals(0,account.inheritanceFrom(null,null).relicPool.sum())
        val fresh = ForgeGame.start(24,9,account.selectedRelics)
        assertEquals(5,fresh.relics.sum())
        val skin = ForgeSkin.catalog.first { it.slot==SkinSlot.HAMMER && it.variant==7 }
        val hammers=ForgeSkin.catalog.filter { it.slot==SkinSlot.HAMMER }
        assertEquals((0..86).toList(),hammers.map { it.variant })
        assertEquals(3,(84..86).map{HammerCraft.colors(it).body}.distinct().size)
        assertEquals(6,(78..83).map{HammerCraft.colors(it)}.distinct().size)
        assertEquals(29,HammerArt.entries.map{it.family}.distinct().size)
        assertEquals(6,(72..77).map{HammerCraft.colors(it)}.distinct().size)
        val record=GalaBook().record(Division.COPPER,1,3).record(Division.COPPER,2,2)
        val winner=account.copy(archive=account.archive.copy(gala=record)).claimGalaTools()
        assertTrue(Judge.ANVIL.hammerId in winner.ownedSkins)
        assertFalse(Judge.KITE.hammerId in winner.ownedSkins)
        assertEquals(account.coins,winner.coins)
        assertSame(winner,winner.buy(Judge.ANVIL.hammerId))
        assertSame(winner,winner.claimGalaTools())
        val forge=ForgeGame.start(3,67L).copy(phase=Phase.FORGE,chain=2)
        assertTrue(forge.copy(hammerVariant=16).strikeLot(true).weights[4] > forge.strikeLot(true).weights[4])
        assertEquals(forge.strikeLot(false),forge.copy(hammerVariant=16).strikeLot(false))
        assertTrue(forge.copy(hammerVariant=11).frenzyDurationMs>forge.frenzyDurationMs)
        assertTrue(forge.copy(hammerVariant=15).gazeRadiusScale>forge.gazeRadiusScale)
        assertEquals(account,account.equip(skin.id))
        val purchased = account.buy(skin.id)
        assertEquals(huge-skin.price,purchased.coins)
        assertEquals(purchased,purchased.buy(skin.id))
        assertEquals(skin,purchased.equip(skin.id).equippedSkin(SkinSlot.HAMMER))
        val ordinary=sword().copy(value=100.toBigInteger(),strikes=3)
        val tuned=ordinary.copy(hammerVariant=skin.variant)
        assertTrue(tuned.projectedValue(Mark.RISE,true)>ordinary.projectedValue(Mark.RISE,true))
        assertTrue(tuned.lot.weights[Mark.DENT.ordinal]<ordinary.lot.weights[Mark.DENT.ordinal])
        val partOwned = purchased.equip(skin.id).buy("bench-1")
        val missingCost = ForgeSkin.catalog.filter { it.slot != SkinSlot.HAMMER && it.slot != SkinSlot.BENCH && it.variant == 1 }
            .fold(BigInteger.ZERO) { sum, item -> sum + item.price }
        assertEquals(missingCost, partOwned.workshopSetPrice(1))
        val coordinated = partOwned.equipWorkshopSet(1)
        assertEquals(partOwned.coins - missingCost, coordinated.coins)
        assertTrue(SkinSlot.entries.filter { it != SkinSlot.HAMMER }.all { coordinated.equippedSkin(it).variant == 1 })
        assertEquals(skin, coordinated.equippedSkin(SkinSlot.HAMMER))
        assertSame(coordinated,coordinated.equipWorkshopSet(1))
        assertEquals(ForgeAccount(),ForgeAccount().equipWorkshopSet(1))
    }

    @Test fun swallowHammersCanBePurchasedAndEquippedBeforeTheVolumesAreFilled(){
        val names=listOf("燕归·青羽","燕归·金鼓","燕归·夜翎")
        val prices=listOf(4600,49000,468000)
        for(i in 84..86){
            val id="hammer-$i"
            val price=prices[i-84].toBigInteger()
            val coins=ForgeAccount(coins=price)
            val short=coins.copy(coins=price-BigInteger.ONE)
            assertSame(short,short.buy(id))
            val bought=coins.buy(id).equip(id)
            assertEquals(BigInteger.ZERO,bought.coins)
            assertEquals(names[i-84],bought.equippedSkin(SkinSlot.HAMMER).title)
            assertSame(bought,bought.buy(id))
            val complete=bought.copy(archive=StarArchive(thunder=65535,swallow=65535)).claimJourneyTools()
            assertEquals(bought.coins,complete.coins)
            assertEquals(i,complete.equippedSkin(SkinSlot.HAMMER).variant)
        }
    }
}
