package com.pondledger.mr

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Only transient selection lives here. Every successful move and every reward is one account write. */
internal class PrismDesk(
    private val wallet:()->ForgeAccount,
    private val commit:(ForgeAccount)->Unit,
    private val audio:EmberAudio?
) {
    val book get()=wallet().prism
    var key by mutableIntStateOf(book.last)
        private set
    var serial by mutableIntStateOf(0)
        private set
    var revision by mutableIntStateOf(0)
        private set
    var spell by mutableIntStateOf(0)
        private set
    var hint by mutableIntStateOf(-1)
        private set
    var recent by mutableIntStateOf(-1)
        private set
    var result by mutableStateOf<PrismResult?>(null)
        private set
    val run get()=result?.run ?: book.attempts[key] ?: PrismRun(key)
    private fun write(next:PrismBook) {
        if(next!=book)commit(wallet().copy(prism=next))
    }
    fun select(id:Int) {
        if(id !in book.medals.indices)return
        revision++
        result=null
        key=id
        recent=-1
        spell=0
        hint=-1
    }
    fun start(id:Int):Boolean {
        if(!book.unlocked(id))return false
        select(id)
        write(book.track(run))
        audio?.play(EmberCue.DAY,WorkSound.MENU)
        return true
    }
    fun study(skill:PrismSkill) {
        val next=book.study(skill)
        if(next==book)return
        write(next)
        audio?.play(EmberCue.BUY,WorkSound.MENU)
    }
    fun equip(skill:PrismSkill?) {
        write(book.equip(skill))
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun refund() {
        write(book.refund())
        audio?.play(EmberCue.BANK,WorkSound.MENU)
    }
    fun help() {
        if(run.locked)return
        revision++
        spell=0
        val plate=run.plate
        val (distance,first)=plate.rule.paths(run.code)
        hint=if(run.moves.length+distance[plate.target]>plate.par+6) -2 else first[plate.target]
        write(book.track(run.copy(hints=true)))
    }
    fun arm(id:Int) {
        if(id !in 1..3 || run.locked || (id==2 && run.plate.rule.wind==0))return
        if(run.used(id)>=book.rank(PrismSkill.entries[(id-1)*4]))return
        spell=if(spell==id)0 else id
        revision++
        hint=-1
        audio?.play(EmberCue.RUNE,WorkSound.MENU)
    }
    fun hit(lane:Int):Boolean {
        if(result!=null || lane !in 0..4)return false
        val old=run
        val next=old.step(lane,spell,book)
        if(next==old)return false
        recent=lane
        hint=-1
        spell=0
        serial++
        if(next.cleared) {
            val (account,receipt)=wallet().engrave(next) ?: return false
            result=receipt
            commit(account)
        } else write(book.track(next))
        audio?.playNote(lane,next.solved)
        if(next.solved)audio?.play(if(next.cleared) EmberCue.WIN else EmberCue.GREAT,WorkSound.ANVIL)
        return next.solved
    }
    private fun change(next:PrismRun) {
        if(result!=null)return
        revision++
        write(book.track(next))
        spell=0
        recent=-1
        hint=-1
        audio?.play(EmberCue.QUENCH,WorkSound.ANVIL)
    }
    fun undo()=change(run.undo())
    fun retry()=change(run.copy(moves=""))
    fun again() {
        result=null
        change(PrismRun(key))
    }
    fun advance()=change(run.next())
}
