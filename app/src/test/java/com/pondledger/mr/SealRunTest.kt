package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SealRunTest {
    @Test fun allSignaturesUseTheChosenRoutesAndRequireAnExplicitChoice() {
        for(code in 0..26) {
            var run=SealRun("old-sword")
            for(stage in 0..2) {
                assertEquals(SealStep.CHOOSE,run.step)
                assertSame(run,run.mark(DojoMark(9999L,1,center=true)))
                assertEquals(stage+1,run.need)
                val place=listOf(9,3,1)[stage]
                val ink=SealInk.entries[code/place%3]
                run=run.choose(ink)
                assertEquals(code/place*place,run.code)
                assertSame(run,run.choose(ink))
                repeat(4) { i ->
                    assertEquals(SealStep.PLAY,run.step)
                    assertEquals(ink.path[i],run.lane)
                    assertTrue(run.lane in 0..4)
                    val serial=run.serial
                    run=run.mark(DojoMark(100L+64L*serial,serial%6,center=true))
                    assertEquals(serial+1,run.serial)
                }
            }
            assertEquals(SealStep.FINISH,run.step)
            assertEquals(code,run.code)
            assertEquals(12,run.total)
            assertEquals(12,run.chain)
            assertEquals("无瑕",run.rank)
            assertSame(run,run.mark(DojoMark(2000L,0,center=true)))
        }
    }

    @Test fun retryRedoesOnlyThisFireEvenAfterFinishing() {
        var run=SealRun("keepsake")
        fun play(ink:SealInk,precision:Int) {
            run=run.choose(ink)
            repeat(4) { i ->
                val center=i>=4-precision
                run=run.mark(DojoMark(100L*run.serial,4,x=if(center)0f else .06f,center=center,eye=true))
            }
        }
        for(stage in 0..2) {
            val before=run
            play(SealInk.VOLT,stage)
            assertEquals(SealStep.RETRY,run.step)
            assertEquals(stage,run.centers)
            assertSame(run,run.mark(DojoMark(4000L,0,center=true)))
            run=run.retry()
            assertEquals(before.serial+5,run.serial)
            assertEquals(before.inks,run.inks)
            assertEquals(before.total,run.total)
            assertEquals(before.chain,run.chain)
            assertSame(run,run.retry())
            play(SealInk.TIDE,stage+1)
        }
        assertEquals(SealStep.FINISH,run.step)
        assertEquals(6,run.total)
        assertEquals("初成",run.rank)
        assertEquals(13,run.code)
        run=run.retry()
        assertEquals(3,run.total)
        play(SealInk.VOLT,4)
        assertEquals(SealStep.FINISH,run.step)
        assertEquals(7,run.total)
        assertEquals(14,run.code)
    }

    @Test fun faultsDoNotConsumeHitsAndChangingSourceCannotReplayTheSameHand() {
        val start=SealRun("blade").choose(SealInk.FLAME)
        for(invalid in listOf(DojoMark(-1,1),DojoMark(Long.MAX_VALUE,1),
            DojoMark(1,-1),DojoMark(1,6),DojoMark(1,0,x=Float.NaN),DojoMark(1,1,z=Float.POSITIVE_INFINITY)))
            assertSame(start,start.mark(invalid))
        val one=start.mark(DojoMark(100,0,center=true))
        assertSame(one,one.mark(DojoMark(100,1,center=true)))
        val advice=one.mark(DojoMark(400,5,fault=DojoFault.BREAK))
        assertEquals(DojoFault.BREAK,advice.last?.fault)
        assertEquals(one,advice.copy(last=one.last))
        val both=advice.mark(DojoMark(135,5,center=true))
        assertEquals(2,both.hits)
        val double=both.mark(DojoMark(163,2,center=true))
        assertEquals(DojoFault.DOUBLE,double.last?.fault)
        assertEquals(2,double.serial)
        val reset=double.retry().choose(SealInk.TIDE)
        assertEquals(0,reset.mark(DojoMark(163,4,center=true)).hits)
        assertEquals(1,reset.mark(DojoMark(164,4,center=true)).hits)
    }
}
