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
}
