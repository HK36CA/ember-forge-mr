package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class PrismSmoke {
    @Test fun everyBoardHasAnExactSolutionAndPaysForNewStarsOnly() {
        var wallet=ForgeAccount()
        val fingerprints=mutableSetOf<PrismPlate>()
        for(id in 0 until PrismRoute.COUNT) {
            assertTrue(wallet.prism.unlocked(id))
            var run=PrismRun(id)
            for(part in 0..1) {
                val plate=run.plate
                assertTrue("Duplicate board $id / $part",fingerprints.add(plate))
                val distance=plate.rule.paths(plate.start).first
                assertTrue("No recovery after a spell on $id / $part",distance.all { it>=0 })
                assertEquals(plate.par,distance[plate.target])
                repeat(plate.par) { run=run.step(plate.hint(run.code),0,wallet.prism) }
                assertTrue(run.solved)
                if(part==0)run=run.next()
            }
            assertEquals(3,run.stars)
            val award=wallet.engrave(run)!!
            wallet=award.first
            assertEquals(3,award.second.dust)
            assertEquals(wallet,wallet.engrave(run)!!.first)
        }
        assertEquals(6,wallet.collection.size)
        assertEquals(0,wallet.restoreAtlas().archive.discoveries)
        assertEquals(108,wallet.prism.dust)
        var book=wallet.prism
        PrismSkill.entries.forEach { skill->repeat(3){book=book.study(skill)} }
        assertEquals(0,book.dust)
        val plate=PrismRun(16)
        val step=plate.step(3,1,book)
        assertEquals(1,step.used(1))
        assertEquals(plate,step.undo())
        assertEquals(108,book.refund().dust)
    }

    @Test fun choiceFollowsFaceEyeOrPanelOnlyAfterContact() {
        val bench=BenchPlacement()
        val state=ForgeSceneState(active=true,precisionOn=true,eyeEnabled=true,assistedSwing=true,
            bladeLook=PrismRoute.look(0),hasWorkpiece=true,bladeStrikes=6,prismCode=0)
        val cells=List(5){ BladeSpot.onBlade(state,it*.25f,0f).center }
        for(source in listOf(1,3))for(lane in cells.indices) {
            val pick=ForgePicking()
            val seen=mutableListOf<ForgePress>()
            val eye=if(source==3)Aim(bench.world(cells[lane]+Point(0f,.50f,0f)),Point(0f,-1f,0f)) else null
            val center=cells[if(eye==null)lane else 2]
            for((t,h) in listOf(10L to .20f,107L to .16f,152L to .075f,175L to -.012f)){
                val pose=HammerPose.atFace(bench.world(center+Point(0f,h,0f)),HammerRotation.pitch(-90f))
                pick.acceptFrame(bench,state,t,eye,listOf(Pointer(null,pose.position,0f,source,hammer=pose)),
                    .82f,.40f,{},{seen+=it},{})
                if(t<175L)assertTrue(seen.isEmpty())
            }
            assertEquals(listOf(ForgePress(0,source,precise=true,eyeHammer=eye!=null,lane=lane)),seen)
        }
        val assisted=ForgePicking()
        val hits=mutableListOf<ForgePress>()
        fun frame(t:Long,serial:Int,epoch:Int=0)=assisted.acceptFrame(bench,state.copy(trialLane=4,panelStrikeSerial=serial,boardRevision=epoch),
            t,null,emptyList(),.82f,.40f,{},{hits+=it},{})
        frame(0L,0)
        frame(70L,1)
        assertTrue(hits.isEmpty())
        frame(70L+ForgeCadence.ASSIST_CONTACT_MS,1)
        assertEquals(4,hits.single().lane)
        frame(680L,1)
        frame(710L,2)
        frame(720L,2,1)
        frame(1000L,2,1)
        assertEquals(1,hits.size)
    }
}
