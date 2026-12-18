package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class CircuitSmoke{
    @Test fun allLayoutsStartDarkAndSolveWithinParByTurningLinkedPieces(){
        var b=CircuitBook()
        for(g in StarCircuit.levels){
            assertTrue(b.open(g.id))
            assertEquals(65535,g.light(g.masks(0)))
            assertFalse(CircuitRun(g.id).done)
            b=b.start(g.id)
            for(i in g.rootCells){
                val dir=g.correction(b.run!!.turns,i)
                repeat(kotlin.math.abs(dir)){
                    b=b.change{it.copy(reverse=dir<0).move(i)}
                }
            }
            assertTrue(b.run!!.done)
            assertEquals(3,b.medals[g.id])
            var hinted=CircuitRun(g.id)
            repeat(g.par){
                if(!hinted.done){
                    val step=hinted.hint()
                    assertTrue(step.suggested in g.editable)
                    hinted=step.move(step.suggested)
                }
            }
            assertTrue(hinted.done)
        }
        assertEquals(108,b.stars)
        assertEquals(63,b.perfect)
        val a=ForgeAccount().withCircuit(b)
        assertEquals(4320.toBigInteger(),a.coins)
        assertEquals(108,a.guild.stamps)
        val rich=a.withCircuit(b.learn(CircuitArt.CASH).learn(CircuitArt.PINK))
        assertEquals(36,rich.lanterns.petals)
        assertEquals(5616.toBigInteger(),rich.coins)
        assertSame(rich,rich.withCircuit(rich.archive.circuit))
    }
    @Test fun tabletopAndEyesShareTheSameCellsButRequireExplicitConfirmation(){
        val bench=BenchPlacement()
        val r=CircuitRun(35)
        val cfg=ForgeSceneState(active=true,circuit=r,eyeEnabled=true)
        for(i in 0..15){
            val origin=bench.world(CircuitMesh.centers[i]+Point(0f,.50f,0f))
            val ray=Aim(origin,Point(0f,-1f,0f))
            for(input in listOf(0,2)){
                val pick=ForgePicking()
                val hits=mutableListOf<ForgePress>()
                for(t in 20L..460L step 40L){
                    val p=Pointer(if(input==0)ray else null,origin,if(t<420L)0f else 1f,input)
                    pick.acceptFrame(bench,cfg,t,if(input==0)null else ray,listOf(p),.82f,.40f,{},hits::add,{})
                    if(t<420L)assertTrue(hits.isEmpty())
                }
                if(i in r.board.editable)assertEquals(i,hits.single().lane) else assertTrue(hits.isEmpty())
            }
        }
    }
}
