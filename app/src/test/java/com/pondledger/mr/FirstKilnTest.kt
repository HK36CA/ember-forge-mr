package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class FirstKilnTest {
    @Test fun stepsRequireActualActionsAndCanBeRetried(){
        val start=FirstKiln.start()
        assertEquals(KilnStep.PICK,start.step)
        assertEquals(start,start.place().strike(true,false).offer().ring())
        val picked=start.pick(0)
        assertEquals(KilnStep.PLACE,picked.step)
        assertEquals(0,picked.pick(2).game.held)
        val ready=picked.putBack().pick(1).place()
        assertEquals(KilnStep.STRIKE,ready.step)
        assertEquals(1,ready.game.ore)
        assertEquals(ready,ready.offer().ring())
    }

    @Test fun anyOreAndAnyAimCanCompleteWithoutDuplicateHits(){
        for(ore in Ore.entries)for(hit in 0..2){
            val shaped=FirstKiln.start().pick(ore.ordinal).place().strike(hit>0,hit==2)
            assertEquals(KilnStep.OFFER,shaped.step)
            assertEquals(1,shaped.game.strikes)
            assertEquals(if(hit==2)1 else 0,shaped.game.eyesOnSteel)
            assertEquals(shaped,shaped.strike(true,true))
            val paid=shaped.offer()
            assertEquals(KilnStep.BELL,paid.step)
            assertTrue(paid.game.tribute>=paid.game.quota)
            assertEquals(paid,paid.offer())
            val finished=paid.ring()
            assertEquals(KilnStep.FINISHED,finished.step)
            assertEquals(finished,finished.ring().pick(0).place())
        }
    }
}
