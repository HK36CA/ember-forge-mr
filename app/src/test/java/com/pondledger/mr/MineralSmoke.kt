package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class MineralSmoke{
    @Test fun sixTrailsUseTheCurrentPieceAndNeverReplaceTheBasicOre(){
        val fresh=ForgeGame.start(7,67L).takeRelic(0)
        var b=MineralBook(sand=400)
        for(k in Mineral.entries){
            repeat(3){b=b.learn(k)}
            b=b.equip(k)
            val sample=b.sample(k.family)
            val placed=fresh.grab(k.family).copy(sample=sample).place()
            assertEquals(k.family,placed.ore)
            assertEquals(k,placed.sample.type)
            assertEquals(0,placed.lot.weights[0])
            assertEquals(0,placed.copy(strikes=3,frenzyMs=1000).lot.weights[0])
            val (rock,seam)=ForgeOreGeometry.cut(k)
            assertTrue(seam.points.isNotEmpty())
            assertTrue(rock.points.all{it.valid() && it.y in -.03031f.. .04201f && it.x*it.x+it.z*it.z<.046f*.046f})
            assertTrue(rock.uvs.all{(u,v)->(u*4).toInt()==k.ordinal%4 && (v*3).toInt()==k.family})
        }
        for(t in MineTrail.entries){
            b=b.select(t)
            for(k in t.path.map{Mineral.entries[it]}){
                assertEquals(k,b.request)
                val old=fresh.grab(k.family).copy(sample=VeinSample(k.ordinal,3)).place()
                    .copy(strikes=5,grade=7,frenzyMs=2000,frenzyCount=1,bladePrecisionHits=5,chain=5,
                        method=if(k==Mineral.JASPER || k==Mineral.MAGMA)ForgeMethod.BRIGHT else ForgeMethod.STEADY)
                val next=old.strike(true)
                b=b.polish(old,next)
                assertSame(b,b.polish(next,next))
                val stored=ForgeLedger(next,ForgeAccount()).collect()
                assertEquals(old.sample,stored.account.collection.last().sample)
                assertNull(stored.game.sample.type)
            }
            assertTrue(b.complete(t))
        }
        assertEquals(36,b.stars)
        assertTrue((0..2).all(b::pair))
    }
}
