package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class GardenSmoke{
    @Test fun playFromFirstSeedThroughRareFlowersPackingAndPerfume(){
        var w=ForgeAccount()
        var b=w.archive.garden.copy(dew=100)
        assertEquals(6,b.spaces)
        for(k in Bloom.entries.filter{it.a>=0}){
            val l=Bloom.entries[k.a]
            val r=Bloom.entries[k.b]
            assertTrue(b.unlocked(l) && b.unlocked(r))
            b=b.plant(0,l).plant(4,r)
            repeat(4){b=b.rain()}
            assertNull(b.pair(0,4))
            b=b.move(4,1)
            assertEquals(k,b.pair(0,1))
            w=w.grow(b).bloomPair(0,1)
            b=w.archive.garden
            assertEquals(k,b.plots[1].flower)
            assertFalse(b.unlocked(k))
            repeat(4){b=b.rain()}
            w=w.grow(b).pickAll()
            b=w.archive.garden
            assertTrue(b.unlocked(k))
        }
        assertEquals(12,b.total)
        assertEquals(b,b.wear(Perfume.PEARL.ordinal).wear(-1))
        assertEquals(b.wear(Perfume.GALAXY.ordinal),b.wear(Perfume.PEARL.ordinal).wear(Perfume.GALAXY.ordinal))
        val charm=w.grow(b.wear(Perfume.PEARL.ordinal))
        val g=ForgeGame.start(7,573).takeRelic(0).grab(1).place()
        val play=ForgeLedger(g,charm).burnPerfume()
        assertSame(play,play.burnPerfume())
        assertEquals(-1,play.account.archive.garden.scent)
        var hot=play.game.copy(frenzyMs=3100,frenzyCount=1)
        repeat(3){assertEquals(2,hot.spotLane);hot=hot.strike()}
        repeat(2){hot=hot.strike()}
        val harvest=ForgeLedger(hot.strike(),w.grow(b.plant(3,Bloom.SUN))).bloomStrike(hot)
        assertEquals(1,harvest.account.archive.garden.plots[3].steps)
        val all=ordersOfBloom.indices.fold(w.grow(b.copy(bag=List(12){99}))){a,i->
            (0..2).fold(a){s,n->s.sendFlowers(i,n).also{assertSame(it,it.sendFlowers(i,n))}}
        }
        assertEquals(72,all.archive.garden.stars)
        for(ch in BloomChapter.entries)assertTrue(all.archive.unlocked(ch.glaze.ordinal))
    }

    @Test fun plotsShareTheSameTargetsForHandsControllersAndGaze(){
        val bench=BenchPlacement()
        val g=BloomGarden(plots=List(9){BloomPot(it,Bloom.entries[it].turns)},skills=List(12){3})
        val cfg=ForgeSceneState(active=true,garden=g,eyeEnabled=true)
        for(i in 0..8){
            val origin=bench.world(GardenMesh.centers[i]+Point(0f,.50f,0f))
            val ray=Aim(origin,Point(0f,-1f,0f))
            for(input in 0..3){
                val pick=ForgePicking()
                val hits=mutableListOf<ForgePress>()
                for(t in 20L..460L step 40L){
                    val p=Pointer(if(input%2==0)ray else null,origin,if(t<420L)0f else 1f,input)
                    pick.acceptFrame(bench,cfg,t,if(input%2==0)null else ray,listOf(p),.82f,.40f,{},hits::add,{})
                    if(t<420L)assertTrue(hits.isEmpty())
                }
                assertEquals(i,hits.single().lane)
            }
        }
    }
}
