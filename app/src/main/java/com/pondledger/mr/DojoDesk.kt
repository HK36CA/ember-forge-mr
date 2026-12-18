package com.pondledger.mr

import android.content.SharedPreferences
import androidx.compose.runtime.*

internal enum class DojoScreen{ PICK, TOOLS, PLAY, PAUSED, REVIEW, RECORDS }

/** No world positions, timed samples or eye readings are persisted. */
internal class DojoRepository(private val prefs:SharedPreferences){
    fun score(key:String)=prefs.getInt(key,0).coerceIn(0,100)
    fun finish(run:DojoRun):DojoRun{
        if(!run.ended || run.mark<=score(run.recordKey))return run
        prefs.edit().putInt(run.recordKey,run.mark).apply()
        return run.copy(freshBest=true)
    }
}

/** The same desk is observed by both spatial panels. Only the current round may post hits. */
internal class DojoDesk(private val repository:DojoRepository){
    var screen by mutableStateOf(DojoScreen.PICK)
        private set
    var setup by mutableStateOf(DojoSetup())
        private set
    var run by mutableStateOf<DojoRun?>(null)
        private set
    var round by mutableIntStateOf(0)
        private set
    var group by mutableIntStateOf(0)
        private set
    private var recordTab=0
    var soundBeat by mutableStateOf(true)
        private set
    val playing get()=screen==DojoScreen.PLAY && run!=null
    val article get()=when{
        screen==DojoScreen.TOOLS->"dojo_kit"
        run?.duet==true->"dojo_duet"
        screen==DojoScreen.RECORDS || screen==DojoScreen.REVIEW->"dojo_medals"
        run?.advice!=null->"dojo_miss"
        run?.course==DojoCourse.PAIR->"dojo_pair"
        run?.course==DojoCourse.METER->"dojo_meter"
        playing || screen==DojoScreen.PAUSED->"dojo_map"
        else->"dojo"
    }
    fun open(hammer:Int){
        setup=setup.copy(hammer=HammerCraft.valid(hammer))
        menu()
    }
    fun menu(){
        screen=DojoScreen.PICK
        run=null
    }
    fun toggleBeat(){ soundBeat=!soundBeat }
    fun tools(){
        if(screen!=DojoScreen.PICK)return
        screen=DojoScreen.TOOLS
        group=0
    }
    fun group(i:Int){
        if(screen==DojoScreen.RECORDS && i in DojoGroup.entries.indices){
            group=i
            recordTab=i
        }else if(screen==DojoScreen.TOOLS && i in 0..2)group=i
    }
    fun records(){
        if(screen!=DojoScreen.PICK)return
        screen=DojoScreen.RECORDS
        group=recordTab
    }
    fun gear(next:DojoSetup){
        if(screen==DojoScreen.TOOLS || screen==DojoScreen.RECORDS)setup=next
    }
    fun start(course:DojoCourse){
        if(screen !in listOf(DojoScreen.PICK,DojoScreen.REVIEW,DojoScreen.PAUSED))return
        run=DojoRun(course,setup)
        resume()
    }
    fun pause(){
        if(!playing)return
        screen=DojoScreen.PAUSED
        breakBeat()
    }
    fun breakBeat(){ run=run?.breakTiming() }
    fun resume(){
        if(run?.ended!=false)return
        round=round%999999+1
        screen=DojoScreen.PLAY
    }
    fun submit(id:Int,mark:DojoMark):DojoRun?{
        val current=run ?: return null
        if(!playing || round!=id)return null
        val next=current.record(mark)
        if(next==current)return null
        val committed=if(next.ended)repository.finish(next) else next
        run=committed
        if(next.ended){
            recordTab=DojoGroup.entries.indexOfFirst{it.key==next.sources}.coerceAtLeast(0)
            screen=DojoScreen.REVIEW
        }
        return committed
    }
    fun best(course:DojoCourse,source:Int)=repository.score(DojoRun(course,setup,sources=source).recordKey)
}
