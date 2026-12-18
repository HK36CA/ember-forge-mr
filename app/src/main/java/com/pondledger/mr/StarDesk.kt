package com.pondledger.mr

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One independent trial checkpoint shared by the three contract slots. */
internal class StarDesk(private val prefs: SharedPreferences, private val save: ForgeSave,
                        private val audio: EmberAudio?) {
    var pending by mutableStateOf(save.suspended()); private set
    var chosen by mutableStateOf(pending?.chart ?: StarChart.DAWN)
    var run by mutableStateOf<StarRun?>(null); private set
    var result by mutableStateOf<StarResult?>(null); private set
    var msToNote by mutableIntStateOf(0); private set
    var targetAt by mutableStateOf<Long?>(null); private set
    var armed by mutableStateOf(false); private set
    var hint by mutableStateOf(""); private set
    var impacts by mutableIntStateOf(0); private set
    var tickEnabled by mutableStateOf(prefs.getBoolean("beat_click",true)); private set
    var timing by mutableIntStateOf(prefs.getInt("beat_shift",0).coerceIn(-120,120)); private set
    private var time: StarConductor?=null
    private var contact=0L
    private var previousFrame=0L
    private var prompt=0
    val waitingForResume get() = pending!=null

    fun toggleClick() {
        tickEnabled=!tickEnabled
        prefs.edit().putBoolean("beat_click",tickEnabled).apply()
    }
    fun preview(lane: Int) {
        if (time==null && lane in 0..4) audio?.playNote(lane,false)
    }
    fun adjust(by: Int) {
        timing=(timing+by).coerceIn(-120,120)
        prefs.edit().putInt("beat_shift",timing).apply()
    }
    fun begin(value: StarRun) {
        if (value.finished) return
        val conductor=StarConductor(value)
        time=conductor
        run=value
        chosen=value.chart
        pending=value
        result=null
        armed=conductor.armed
        hint=conductor.last
        msToNote=value.span
        targetAt=null
        contact=0L
        previousFrame=0L
        prompt=-1
        save.checkpoint(value)
        audio?.play(EmberCue.STAR_OPEN,WorkSound.ANVIL)
    }
    fun pause() {
        val current=time?.run ?: return
        if(!current.finished) {
            pending=current
            save.checkpoint(current)
        }
        time=null
        run=null
    }
    fun clear() {
        pending=null
        save.checkpoint(null)
    }
    private fun update(clock: StarConductor, now: Long) {
        val next=clock.run
        val changed=next!=run
        armed=clock.armed
        hint=clock.last
        targetAt=clock.due
        msToNote=targetAt?.let { (it-now).toInt() } ?: next.span
        if(changed) {
            run=next
            if(!next.finished) {
                pending=next
                save.checkpoint(next)
            }
        }
    }
    /** A long render suspension must not silently consume all remaining notes. */
    fun step(now: Long): Boolean {
        val clock=time ?: return true
        if(previousFrame!=0L && now-previousFrame>1500L) return false
        previousFrame=now
        val old=clock.run
        if(clock.advance(now,timing) && tickEnabled) audio?.clickBeat(clock.beat%4==0)
        if(old.index!=clock.run.index && !clock.run.finished) audio?.play(EmberCue.STAR_MISS,WorkSound.ANVIL)
        update(clock,now)
        val due=clock.due
        if(due!=null && !clock.run.finished && prompt!=clock.run.index && due-now in 1..(old.span/2).toLong()) {
            prompt=clock.run.index
            if(tickEnabled) audio?.clickBeat(false, upbeat=true)
        }
        return true
    }
    fun hit(now: Long, precise: Boolean, eyes: Boolean): Boolean {
        val clock=time ?: return false
        val previous=clock.run
        if(previous.finished || (contact>0 && now-contact<ForgeCadence.MIN_STRIKE_MS)) return false
        contact=now
        impacts++
        val starting=!clock.armed
        val grade=clock.strike(if(starting) now else now-timing,precise,eyes)
        update(clock,now)
        when {
            starting -> audio?.play(EmberCue.PLACE,WorkSound.ANVIL)
            grade==null -> audio?.play(EmberCue.HOLD,WorkSound.ANVIL)
            grade==StarGrade.EDGE -> audio?.play(EmberCue.STRIKE,WorkSound.ANVIL)
            else -> audio?.playNote(previous.lane,grade==StarGrade.PERFECT)
        }
        val run=clock.run
        return grade==StarGrade.PERFECT && run.chain>0 && run.chain%4==0
    }
    fun settle(wallet: ForgeAccount): StarResult? {
        val current=time?.run ?: return null
        if(!current.finished) return null
        val report=wallet.finishChart(current)
        time=null
        pending=null
        result=report
        audio?.play(if(current.practice || current.stars>0) EmberCue.STAR_WIN else EmberCue.DAY, WorkSound.ANVIL)
        return report
    }
}
