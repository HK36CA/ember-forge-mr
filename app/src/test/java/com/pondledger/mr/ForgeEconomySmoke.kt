package com.pondledger.mr

import java.math.BigInteger
import org.junit.Assert.*
import org.junit.Test

class ForgeEconomySmoke {
    private val huge = BigInteger.TEN.pow(88) + 123456789.toBigInteger()
    private fun sword() = ForgeGame.start(3,19).takeRelic(0).grab(0).place().copy(value = huge)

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
        assertEquals(account,account.equip(skin.id))
        val purchased = account.buy(skin.id)
        assertEquals(huge-skin.price,purchased.coins)
        assertEquals(purchased,purchased.buy(skin.id))
        assertEquals(skin,purchased.equip(skin.id).equippedSkin(SkinSlot.HAMMER))
        val ordinary=sword().copy(value=100.toBigInteger(),strikes=3)
        val tuned=ordinary.copy(hammerVariant=skin.variant)
        assertTrue(tuned.projectedValue(Mark.RISE,true)>ordinary.projectedValue(Mark.RISE,true))
        assertTrue(tuned.lot.weights[Mark.DENT.ordinal]<ordinary.lot.weights[Mark.DENT.ordinal])
    }
}
