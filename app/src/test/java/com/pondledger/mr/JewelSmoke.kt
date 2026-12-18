package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class JewelSmoke{
    @Test fun allCluesAndOneSealPerPiece(){
        val g=ForgeGame.start(7,89L).takeRelic(0).grab(2).place().copy(strikes=6)
        var a=ForgeAccount(kit=TravelKit(List(8){3}))
        JewelMap.routes.forEachIndexed{i,chart->
            assertTrue(a.archive.jewels.open(i))
            var run=JewelRun(i)
            for((j,c) in chart.witness.withIndex())run=run.set(j,c-'0')
            assertEquals(3,run.stars)
            assertEquals(0,run.set(0,-1).stars)
            val paid=ForgeLedger(g.copy(inlay=run),a).sealGems()
            assertSame(paid,paid.sealGems())
            assertEquals(g.rng,paid.game.rng)
            assertEquals(run.code,paid.useSupply(Supply.DYE,1).game.look.inset)
            assertEquals(0,paid.game.offer().grab(1).place().look.inset)
            a=paid.account
            assertEquals((i+1)*3,a.archive.jewels.free)
        }
        var arts=a.archive.jewels
        for(k in JewelArt.entries)repeat(4){arts=arts.train(k)}
        assertEquals(24,arts.levels.sum())
        assertTrue((0..3).all{a.archive.unlocked(StarGlaze.DEWDROP.ordinal+it)})
    }
    @Test fun releaseIntoSlot(){
        val bench=BenchPlacement()
        val frames=WorkshopFrames(bench,WorkshopLayout())
        for(source in listOf(1,3))for(mode in 0..2)for(i in 0..4){
            var state=ForgeSceneState(active=true,eyeEnabled=mode==2,materialMode=true,sockets=0,
                bladeLook=BladeLook(11),bladeStrikes=6,hasWorkpiece=true)
            val pick=ForgePicking()
            val events=mutableListOf<ForgePress>()
            val p=BladeSpot.glyph(state,i,0f)
            val ray=Aim(bench.world(p+Point(0f,.59f,0f)),Point(0f,-1f,0f))
            fun frame(t:Long,held:Float,at:Point,aim:Aim?=null,eye:Aim?=null){
                val hand=Pointer(aim,bench.world(at),if(source==1)0f else held,source,if(source==1)held else null)
                pick.acceptFrame(bench,state,t,eye,listOf(hand),.82f,.40f,{},{
                    events+=it
                    state=state.copy(heldMaterial=if(it.type==ForgeInputAction.Grab)it.station else -1)
                },{},frames=frames)
            }
            frame(20,0f,frames.oreInBench[1])
            frame(360,1f,frames.oreInBench[1])
            for(t in 400L..720L step 40L)frame(t,if(t==720L)0f else 1f,
                p+Point(0f,if(mode==0).02f else .32f,0f),ray.takeIf{mode==1},ray.takeIf{mode==2})
            assertEquals(listOf(ForgePress(1,source,ForgeInputAction.Grab),
                ForgePress(0,source,ForgeInputAction.Place,lane=i)),events)
        }
    }
}
