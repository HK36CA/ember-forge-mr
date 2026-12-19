package com.pondledger.mr

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class TrackerRigTest {
    private class Source:TrackerSource {
        var generation=0L
        var data=TrackerSnapshot()
        override fun request(count:Int){ generation++ }
        override fun suspendInput(){ generation++ }
        override fun resumeInput(){ generation++ }
        override fun clearMotion(){ generation++ }
        override fun drain(now:Long)=data
        override fun close(){}
    }
    private fun memory():SharedPreferences {
        val map=HashMap<Any,Any?>()
        val editor=Proxy.newProxyInstance(javaClass.classLoader,arrayOf(SharedPreferences.Editor::class.java)){p,m,a->
            when(m.name){
                "putInt","putString"->{map[a!![0]]=a[1];p}
                "remove"->{map.remove(a!![0]);p}
                "apply"->null
                else->error(m.name)
            }
        }
        return Proxy.newProxyInstance(javaClass.classLoader,arrayOf(SharedPreferences::class.java)){_,m,a->
            when(m.name){
                "getInt","getString"->map[a!![0]] ?: a[1]
                "edit"->editor
                else->error(m.name)
            }
        } as SharedPreferences
    }

    @Test fun identifyCalibrateTrialAndReopenWithoutASlot(){
        val prefs=memory()
        val device=Source()
        val bench=BenchPlacement(Point(.05f,.7f,-.64f),.27f)
        val r=TrackerRig(prefs,device)
        val base=ForgeSceneState(active=true,precisionOn=true,spotT=.5f,bladeLook=DojoSetup().look,
            bladeStrikes=6,hasWorkpiece=true,dojoId=TrackerRig.TEST_ROUND)
        val target=requireNotNull(BladeSpot.from(base)).center
        fun frame(ms:Long,y:Float=.08f,key:Boolean=false,owner:TrackerRig=r,id:Long=721L):HammerInputFrame {
            val p=HammerPose(bench.world(target+Point(0f,y,0f)),HammerRotation.pitch(-32f))
            val raw=TrackerDevice(id,true,.7f,p,ms,HammerPath(device.generation,emptyList()))
            device.data=TrackerSnapshot(listOf(raw),pressed=if(key)id else null)
            return owner.frame(ms,bench,owner.preview)
        }
        assertFalse(r.enabled)
        r.visible=true
        r.connect(1)
        frame(10)
        r.select(0)
        r.identify()
        frame(21,key=true)
        assertTrue(r.bound(0) && !r.bound(1) && r.primary==0)
        r.go(RigStep.MOUNT)
        r.mount(TrackerMount.HEAD)
        r.display(HammerVisibility.GHOST)
        r.go(RigStep.ALIGN)
        r.align()
        for(i in 0..12)frame(100L+i*50)
        frame(800L,.15f)
        for(i in 1..19)frame(800L+i*50,.15f)
        assertFalse(r.profile(0).ready)
        frame(1800L,.15f)
        assertTrue(r.profile(0).ready)
        r.go(RigStep.OFFSET)
        assertEquals(Point(0f,0f,0f),r.profile(0).offset)
        r.move(0,5)
        r.go(RigStep.TRY)
        val picker=ForgePicking()
        fun draw(t:Long,y:Float){
            val input=frame(t,y)
            picker.acceptFrame(bench,base.copy(strikeSerial=r.shots.size),t,null,emptyList(),.8f,.4f,{},
                {assertTrue(r.mark(requireNotNull(it.drill)))},{},hammerInput=input)
        }
        repeat(3){
            draw(1900L+it*100,.08f)
            draw(1930L+it*100,-.01f)
        }
        assertEquals(listOf(5,5,5),r.shots.map{it.range})
        assertTrue(r.trialAdvice().contains("X 左移"))
        assertFalse(r.atTarget)
        r.close()
        val reopened=TrackerRig(prefs,device)
        assertFalse(reopened.enabled)
        reopened.connect(1)
        frame(3010L,owner=reopened)
        assertEquals(r.profile(0),reopened.profile(0))
        assertTrue(reopened.bound(0))
        reopened.connect(1)
        frame(3060L,owner=reopened,id=785L)
        assertFalse(reopened.bound(0))
        reopened.bind(785L)
        assertFalse(reopened.profile(0).ready)
        reopened.close()
    }

    private fun readyRig(prefs:SharedPreferences):TrackerRig {
        val source=Source()
        val pose=HammerPose(Point(.03f,.9f,-.5f),HammerRotation.pitch(-90f))
        source.data=TrackerSnapshot(listOf(711L,722L).map{
            TrackerDevice(it,true,.7f,pose,10L,HammerPath(0L,emptyList()))
        })
        return TrackerRig(prefs,source).apply {
            visible=true
            connect(2)
            frame(10L,BenchPlacement(Point(.05f,.7f,-.64f),0f),false)
        }
    }

    @Test fun r2OnlyChangesTheSelectedHeadAndCanUndoAfterTrial(){
        val prefs=memory()
        val store=RigProfiles(prefs)
        val left=HammerCalibration(offset=Point(-.014f,.02f,0f),ready=true)
        val right=HammerCalibration(TrackerMount.HEAD,offset=Point(.01f,-.08f,.02f),
            visibility=HammerVisibility.GHOST,ready=true)
        store.save(0,711L,left)
        store.save(1,722L,right)
        val rig=readyRig(prefs)
        rig.go(RigStep.OFFSET)
        assertFalse(rig.atR2 || rig.canUndoR2)
        rig.applyR2()
        val expected=right.copy(offset=Point(0f,-.114f,0f))
        assertTrue(rig.atR2 && rig.canUndoR2)
        assertEquals(expected,store.read(1,722L))
        val raw=HammerPose(Point(.03f,.9f,-.5f),HammerRotation.pitch(-90f))
        val face=rig.profile(1).pose(raw).face
        assertEquals(raw.position.y-.114f,face.y,.00001f)
        rig.move(0,5)
        rig.go(RigStep.TRY)
        rig.go(RigStep.OFFSET)
        rig.select(0)
        rig.go(RigStep.OFFSET)
        rig.applyR2()
        rig.undoR2()
        assertEquals(left,rig.profile(0))
        assertFalse(rig.atR2 || rig.canUndoR2)
        rig.select(1)
        rig.go(RigStep.OFFSET)
        rig.undoR2()
        assertEquals(right,store.read(1,722L))
        assertFalse(rig.canUndoR2)
        rig.applyR2()
        rig.leave()
        rig.visible=true
        rig.go(RigStep.OFFSET)
        assertTrue(rig.atR2)
        assertFalse(rig.canUndoR2)
        rig.zero()
        assertEquals(Point(0f,0f,0f),rig.profile(1).offset)
        rig.close()
    }

    @Test fun trialOnlySuggestsAnOppositeAdjustmentForARepeatableBias(){
        val prefs=memory()
        val original=HammerCalibration(TrackerMount.HEAD,ready=true)
        RigProfiles(prefs).save(1,722L,original)
        val rig=readyRig(prefs)
        rig.go(RigStep.TRY)
        fun advice(x:Float,z:Float,lastX:Float=x):String {
            rig.retry()
            assertFalse(rig.mark(DojoMark(20L,4,x,z)))
            repeat(3){i->assertTrue(rig.mark(DojoMark(30L+i,5,if(i==2)lastX else x,z)))}
            return rig.trialAdvice()
        }
        assertTrue(advice(.018f,-.005f).contains("X 左移 5"))
        assertTrue(advice(-.006f,0f).contains("X 右移 1"))
        assertTrue(advice(0f,.013f).contains("Z 远离"))
        assertTrue(advice(0f,-.012f).contains("Z 靠近"))
        assertFalse(advice(.013f,0f,-.012f).contains("左移"))
        assertFalse(advice(-.002f,.001f).contains("右移"))
        assertEquals(original,rig.profile(1))
        rig.close()
    }
}
