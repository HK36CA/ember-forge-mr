package com.pondledger.mr

import androidx.compose.runtime.*
import kotlin.math.*

internal class ReefDesk(
    private val book:()->ReefBook,
    private val commit:(ReefBook)->Unit,
    private val audio:EmberAudio?
){
    private val gaze=GazeDwell()
    private val armed=BooleanArray(4)
    private var last=0L
    private var cooldown=0L
    private var ready=false
    var route by mutableIntStateOf(-1)
        private set
    var focus by mutableIntStateOf(-1)
        private set
    var glowing by mutableIntStateOf(0)
        private set
    var eyes by mutableStateOf(false)
        private set
    var message by mutableStateOf("")
        private set

    fun start(index:Int){
        val next=book().start(index)
        if(next.trip?.route!=index || next.trip.complete)return
        commit(next)
        clear()
        message=""
        route=index
    }
    fun clear(){
        focus=-1
        ready=false
        eyes=false
        last=0L
        glowing=0
        armed.fill(false)
        gaze.reset()
    }
    fun stop(){
        route=-1
        clear()
    }
    fun confirm(id:Int,now:Long){
        val trip=book().trip ?:return
        if(!ready || route!=trip.route || trip.complete || id !in 0..5 || now<cooldown || now-last>200L)return
        cooldown=now+320L
        val gold=glowing and (1 shl id)!=0
        val matched=id==trip.target?.ordinal
        val next=book().observe(id,gold)
        val name=SeaLife.entries[id].title
        message=when{
            !matched->"这是$name，再看看别的海灵。"
            gold->"金光记录 · $name"
            else->"已记录 · $name"
        }
        commit(next)
        if(matched)audio?.playNote(trip.step+1,gold) else audio?.play(EmberCue.HOLD,WorkSound.MENU)
        if(next.trip?.complete==true){
            audio?.play(EmberCue.WIN,WorkSound.MENU)
            stop()
        }
    }
    fun frame(now:Long,poses:List<MarinePose>,frames:WorkshopFrames,eye:Aim?,sample:Long,pointers:List<Pointer>,
              panelWidth:Float,panelHeight:Float){
        if(route<0 || poses.size!=6){if(ready)clear();return}
        if(now-last>250L)clear()
        ready=true
        last=now
        glowing=poses.fold(0){mask,p->if(p.gold)mask or (1 shl p.id) else mask}
        val floor=frames.floor()
        fun aim(ray:Aim?):Int? {
            if(ray==null || frames.overPanel(ray,panelWidth,panelHeight))return null
            val r=floor.localAim(ray)
            var best:MarinePose?=null
            var score=1f
            for(p in poses){
                val delta=p.center-r.origin
                val d=delta.dot(r.forward)
                if(d<.12f || d>7f)continue
                val miss=delta-r.forward*d
                val radius=maxOf(.34f*p.scale,d*.099f)
                val angle=miss.dot(miss)/(d*d)
                if(angle<score && miss.dot(miss)<=radius*radius){
                    score=angle
                    best=p
                }
            }
            return best?.id
        }
        // Use the same dwell duration for all six animals. Blade IDs occupy a different range.
        gaze.update(aim(eye)?.plus(32),now,sample)
        val seen=if(gaze.locked)gaze.target-32 else null
        var pointed:Int?=null
        var request:Int?=null
        var present=0
        for(pointer in pointers){
            val i=pointer.id
            if(i !in armed.indices)continue
            present=present or (1 shl i)
            val hovered=aim(pointer.ray)
            if(pointed==null)pointed=hovered
            val pressure=pointer.press
            if(pressure==null)armed[i]=false
            else if(pressure<=.28f)armed[i]=true
            else if(pressure>=.68f && armed[i]){
                armed[i]=false
                if(!frames.overPanel(pointer.ray,panelWidth,panelHeight))request=seen ?: hovered
            }
        }
        for(i in armed.indices)if(present and (1 shl i)==0)armed[i]=false
        focus=seen ?: request ?: pointed ?: -1
        eyes=seen!=null
        request?.let{confirm(it,now)}
    }
}
