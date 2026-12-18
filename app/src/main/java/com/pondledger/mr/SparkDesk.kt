package com.pondledger.mr

import androidx.compose.runtime.*
import kotlin.math.min

/** A display frame advances the local clock, never a menu recomposition. The checkpoint
 * stores resolved lanes only. Resuming rewinds the falling wave to its starting height. */
internal class SparkDesk(
    private val wallet:()->ForgeAccount,private val commit:(ForgeAccount)->Unit,private val sound:EmberAudio?
){
    val book get()=wallet().spirits
    var course by mutableIntStateOf(book.resting?.course ?: book.last)
        private set
    var selected by mutableIntStateOf(book.pet.coerceAtLeast(0))
        private set
    var trip by mutableStateOf<SparkTrip?>(null)
        private set
    var result by mutableStateOf<CatchReceipt?>(null)
        private set
    var armed by mutableStateOf(false)
        private set
    var lane by mutableIntStateOf(-1)
        private set
    var guide by mutableIntStateOf(-1)
        private set
    var countdown by mutableIntStateOf(0)
        private set
    var waitingForHammer by mutableStateOf(false)
        private set
    var recent by mutableIntStateOf(0)
        private set
    private var previous= -1
    private var elapsed=0L
    private var last:Long?=null
    private var impactAge=1000L
    private var settling=false

    private fun write(next:SpiritBook) {
        if(book!=next)commit(wallet().copy(spirits=next))
    }
    fun pick(index:Int){if(index in book.ranks.indices)selected=index}
    fun choose(id:Int){if(id in book.medals.indices)course=id}
    fun feed(){
        val next=book.feed(selected)
        if(next==book)return
        write(next)
        sound?.play(EmberCue.STAR_OPEN,WorkSound.ANVIL)
    }
    fun bring(index:Int){
        write(book.bring(index))
        sound?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun start(resume:Boolean):Boolean{
        if(trip!=null)return false
        val play=if(resume)book.resting ?:return false else {
            if(!book.unlocked(course))return false
            SparkTrip(course,pace=book.bond.rank)
        }
        course=play.course
        trip=play
        result=null
        armed=false
        waitingForHammer=false
        settling=false
        previous= -1;recent=0;impactAge=1000L
        elapsed=0;last=null;countdown=0
        lane= -1;guide= -1
        write(book.copy(resting=play,last=play.course))
        return true
    }
    fun go(){
        if(trip==null || armed)return
        elapsed= -2400L
        countdown=3
        last=null
        armed=true
        sound?.play(EmberCue.DAY,WorkSound.MENU)
    }
    fun move(i:Int){
        if(i !in -1..2 || trip==null || i==guide)return
        guide=i
        sound?.play(EmberCue.UP,WorkSound.ANVIL)
    }
    fun pause(){
        trip?.let { if(!it.done)write(book.copy(resting=it)) }
        trip=null
        armed=false
        last=null
    }
    fun finish(){result=null}
    fun freeze(){last=null}

    fun frame(now:Long,physical:Int,tracked:Boolean=true,onHit:(Boolean)->Unit):CatchView?{
        var current=trip ?: return null
        // Missing poses are different from moving a tracked hammer out of the rail.
        // Keep assisted controls usable even on a device with no current pose.
        val waiting=armed && guide<0 && !tracked
        waitingForHammer=waiting
        val tick=if(waiting)0L else last?.let { (now-it).coerceIn(0,85) } ?:0L
        last=if(waiting)null else now
        if(armed)elapsed+=tick
        impactAge=min(1000L,impactAge+tick)
        val remaining=if(elapsed<0)((799L-elapsed)/800L).toInt() else 0
        if(remaining!=countdown) {
            countdown=remaining
            sound?.clickBeat(remaining==0)
        }
        lane=if(guide>=0)guide else physical
        if(elapsed>=current.interval && !settling) {
            val wave=current.notes[current.moves.length]
            val kind=wave.kind(lane)
            previous=lane
            impactAge=0
            recent=when(kind) {
                wave.meal->1
                Cinder.ASH-> -2
                null-> -1
                else->2
            }
            elapsed-=current.interval
            if(recent>0){
                sound?.playNote(if(recent==1)lane*2 else 1,false)
                onHit(recent==1)
            }else sound?.play(if(recent== -1)EmberCue.STAR_MISS else EmberCue.DAMAGE,WorkSound.ANVIL)
            current=current.take(lane)
            if(current.done) {
                settling=true
                val award=checkNotNull(book.reward(current))
                write(award.first)
                result=award.second
                trip=null
                armed=false
                sound?.play(if(current.grade>0) EmberCue.STAR_WIN else EmberCue.HOLD,WorkSound.MENU)
                return null
            }
            trip=current
            if(current.moves.length%5==0)write(book.copy(resting=current))
        }
        return CatchView(current.notes[current.moves.length],(elapsed/current.interval.toFloat()).coerceIn(0f,1f),
            lane,previous,recent,(1f-impactAge/340f).coerceAtLeast(0f),armed && elapsed>=0)
    }
}
