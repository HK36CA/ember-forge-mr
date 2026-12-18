package com.pondledger.mr

import androidx.compose.runtime.*
import kotlinx.coroutines.delay

/** One presenter for practice and live concerts. Practice has no path to the settlement callback. */
internal class TideDesk(
    private val saved:()->TideRun?,
    private val account:()->TideBook,
    private val audio:EmberAudio?,
    private val store:(TideRun)->Unit,
    private val deliver:(Int)->Unit
){
    var live by mutableStateOf(false)
        private set
    private var draft by mutableStateOf<TideRun?>(null)
    val run get()=if(live)saved() else draft
    var active by mutableStateOf(false)
        private set
    var listening by mutableStateOf(false)
        private set
    var pulse by mutableIntStateOf(-1)
        private set
    var cursor by mutableIntStateOf(-1)
        private set
    var fault by mutableStateOf(false)
        private set
    var recent by mutableIntStateOf(-1)
        private set
    var serial by mutableIntStateOf(0)
        private set
    var revision by mutableIntStateOf(0)
        private set
    val conducting get()=active && run?.complete==false
    val ready get()=conducting && !listening
    val hint get()=run?.takeIf{it.assisted && ready}?.lane ?: -1
    val lit get()=if(listening)pulse else recent
    fun enter(workshop:Boolean) {
        stop()
        live=workshop
    }
    fun stop(){
        active=false
        listening=false
        draft=null
        reset()
    }
    private fun reset(){
        revision++
        pulse=-1
        cursor=-1
        fault=false
        recent=-1
    }
    fun begin(song:TideSong){
        if(live){
            if(saved()?.song!=song || saved()?.complete!=false)return
        }else draft=TideRun(song)
        active=true
        listen()
    }
    fun listen(){
        if(!conducting)return
        reset()
        listening=true
    }
    suspend fun demonstrate(){
        if(!listening || !conducting)return
        val track=run ?:return
        val token=revision
        val duration=410L+90L*account().level(TideArt.SLOW)
        delay(720)
        for((i,note) in track.notes.withIndex()){
            if(token!=revision || !listening)return
            cursor=i
            pulse=note-'1'
            audio?.playNote(pulse,false)
            delay(duration)
            if(token!=revision)return
            pulse=-1
            delay(176)
        }
        if(token==revision){
            cursor=-1
            listening=false
        }
    }
    fun ask(){
        if(!ready)return
        val t=run ?:return
        if(live)store(t.hint()) else draft=t.hint()
    }
    fun hit(lane:Int):Boolean{
        if(!ready || lane !in 0..4)return false
        val old=run ?:return false
        val hit=old.lane==lane
        if(live)deliver(lane) else draft=old.hit(lane)
        serial++
        fault=!hit
        recent=lane
        audio?.playNote(lane,hit && old.index+1==old.notes.length)
        if(!hit)audio?.play(EmberCue.DAMAGE,WorkSound.ANVIL)
        val after=run ?:return false
        if(after.complete){
            reset()
            audio?.play(EmberCue.WIN,WorkSound.ANVIL)
        }else if(after.phrase>old.phrase)listen()
        return hit && old.index+1==old.notes.length
    }
}
