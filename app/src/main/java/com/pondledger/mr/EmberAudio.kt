package com.pondledger.mr

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import java.io.Closeable
import kotlin.random.Random

enum class EmberCue(val resource:Int,val durationMs:Int,val volume:Float=.67f,val priority:Int=2) {
    PICK(R.raw.ember_pick,240,.58f), PICK_SILVER(R.raw.ember_pick_silver,360,.48f),
    PICK_CRYSTAL(R.raw.ember_pick_crystal,424,.45f), PLACE(R.raw.ember_place,675),
    STRIKE(R.raw.ember_strike,680), STRIKE_SILVER(R.raw.ember_strike_silver,760),
    STRIKE_CRYSTAL(R.raw.ember_strike_crystal,780), PRECISE(R.raw.ember_precise,770),
    GREAT(R.raw.ember_great,925), HOLD(R.raw.ember_hold,340,.61f),
    DAMAGE(R.raw.ember_damage,570), BREAK(R.raw.ember_break,1140,.69f,3),
    BANK(R.raw.ember_bank,830), OFFER(R.raw.ember_offer,1040,.48f),
    DRAGON(R.raw.ember_frenzy,1460,.65f,3), RUNE(R.raw.ember_rune,930),
    CHAIN(R.raw.ember_chain,676,.37f), QUENCH(R.raw.ember_quench,1340,.63f),
    SELL(R.raw.ember_sell,760), BUY(R.raw.ember_buy,520), EQUIP(R.raw.ember_equip,436),
    COLLECT(R.raw.ember_collect,1050,.55f), ACHIEVEMENT(R.raw.ember_achievement,1368,.42f,3),
    FRENZY(R.raw.ember_frenzy_enter,1030,.56f,3), FRENZY_TICK(R.raw.ember_frenzy_tick,96,.39f,3),
    STAR_1(R.raw.star_key0,1140,.73f), STAR_2(R.raw.star_key1,1140,.73f),
    STAR_3(R.raw.star_key2,1140,.73f), STAR_4(R.raw.star_key3,1140,.73f), STAR_5(R.raw.star_key4,1140,.73f),
    DOWN(R.raw.star_down,115,.43f,1), UP(R.raw.star_up,115,.28f,1),
    STAR_MISS(R.raw.star_miss,580,.52f), STAR_OPEN(R.raw.star_open,1420,.52f),
    STAR_WIN(R.raw.star_clear,2200,.65f,3),
    WHALE(R.raw.whale_call,2680,.46f,2),
    THUNDER(R.raw.thunder_call,2000,.39f,2),
    KITE(R.raw.kite_call,1900,.39f,2),
    PHOENIX(R.raw.phoenix_call,2380,.46f,2),
    DEER(R.raw.grove_call,1860,.42f,2),
    DAY(R.raw.ember_day,1380,.51f), WIN(R.raw.ember_win,2100,.62f,3), LOSE(R.raw.ember_lose,1840,.59f,3),
    DUET_BRONZE_D(R.raw.duet_bronze_d4,840,.80f,3), DUET_CELADON_A(R.raw.duet_celadon_a4,765,.80f,3),
    DUET_BRONZE_A(R.raw.duet_bronze_a4,770,.80f,3), DUET_CELADON_E(R.raw.duet_celadon_e5,710,.80f,3),
    DUET_RETURN(R.raw.duet_return_d5,1320,.80f,3);

    fun forOre(index: Int): EmberCue = when (this) {
        PICK -> when (index) { 1 -> PICK_SILVER; 2 -> PICK_CRYSTAL; else -> PICK }
        STRIKE -> when (index) { 1 -> STRIKE_SILVER; 2 -> STRIKE_CRYSTAL; else -> STRIKE }
        else -> this
    }
}

// Each row is a left bronze call and a right celadon answer. Rates are 2^(semitones/12).
private val duetScore = arrayOf(
    EmberCue.DUET_BRONZE_D to 1f,        EmberCue.DUET_CELADON_A to 1f,        // D4  A4
    EmberCue.DUET_BRONZE_D to 1.259921f, EmberCue.DUET_CELADON_A to 1.122462f, // F#4 B4
    EmberCue.DUET_BRONZE_A to 1f,        EmberCue.DUET_CELADON_E to 1f,        // A4  E5
    EmberCue.DUET_BRONZE_A to 1.122462f, EmberCue.DUET_CELADON_E to 1.122462f, // B4  F#5
    EmberCue.DUET_BRONZE_A to 1f,        EmberCue.DUET_CELADON_E to 1f,        // A4  E5
    EmberCue.DUET_BRONZE_D to 1.259921f, EmberCue.DUET_RETURN to 1f            // F#4 D5
)

/** Short original cues mix with the user's game/media volume. One instance per activity or stage. */
class EmberAudio(context: Context) : Closeable {
    private val score = ForgeScore(context)
    private val streams = arrayOfNulls<Stream>(8)
    private val pool = SoundPool.Builder()
        .setMaxStreams(streams.size + 1) // One persistent environmental loop.
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val sounds = mutableMapOf<EmberCue, Int>()
    private val loaded = mutableSetOf<Int>()
    private data class Origin(val source:WorkSound,val index:Int,val left:Float=1f,val right:Float=1f)
    private data class DuetHit(val index:Int,val centered:Boolean,val requestedAt:Long)
    private val waitingDuet=ArrayDeque<DuetHit>()
    private data class Pending(val cue:EmberCue,val gain:StereoGain,val origin:Origin?,val requestedAt:Long)
    private data class Stream(val id:Int,val cue:EmberCue,val origin:Origin?,val started:Long,val until:Long)
    private var mix=WorkshopMix.CENTER
    private var pending:Pending?=null
    private var enabled=true
    private var musicEnabled=true
    private var foreground=false
    private var intense=false
    private var stars=false
    private val notes=listOf(EmberCue.STAR_1,EmberCue.STAR_2,EmberCue.STAR_3,EmberCue.STAR_4,EmberCue.STAR_5)
    private var room=WorkshopVista.MR
    private val roomSounds=IntArray(WorkshopVista.entries.size)
    private val hearthSample get()=roomSounds[room.ordinal]
    private val immersive get()=room!=WorkshopVista.MR
    private var hearthStream=0
    private var closed = false

    init {
        pool.setOnLoadCompleteListener { _, sample, status ->
            synchronized(this) {
                if (!closed && status == 0) {
                    loaded += sample
                    if (sample == hearthSample) updateHearth()
                    if (waitingDuet.isNotEmpty()) flushDuet()
                    val queued = pending
                    if (queued != null && sounds[queued.cue] == sample) {
                        pending = null
                        if (SystemClock.uptimeMillis() - queued.requestedAt < 300) playAt(queued.cue,queued.gain,queued.origin)
                    }
                }
            }
        }
        EmberCue.values().forEach { cue ->
            sounds[cue] = pool.load(context.applicationContext, cue.resource, 1)
        }
        for (world in WorkshopVista.entries) {
            val res=when(world){
                WorkshopVista.MR -> continue
                WorkshopVista.HALL -> R.raw.ember_hearth
                WorkshopVista.AURORA -> R.raw.vista_aurora
                WorkshopVista.HARBOR -> R.raw.vista_harbor
                WorkshopVista.CALDERA -> R.raw.vista_caldera
                WorkshopVista.FESTIVAL -> R.raw.vista_festival
                WorkshopVista.JADE -> R.raw.vista_jade
                WorkshopVista.REEF -> R.raw.vista_reef
                WorkshopVista.PALACE -> R.raw.vista_palace
                WorkshopVista.CLOCK -> R.raw.vista_clock
                WorkshopVista.GROVE -> R.raw.vista_grove
                WorkshopVista.WHALE -> R.raw.vista_whale
                WorkshopVista.BAZAAR -> R.raw.vista_bazaar
                WorkshopVista.PHOENIX -> R.raw.vista_phoenix
                WorkshopVista.THUNDER -> R.raw.vista_thunder
                WorkshopVista.KITE -> R.raw.vista_kite
            }
            roomSounds[world.ordinal]=pool.load(context.applicationContext,res,1)
        }
    }

    @Synchronized fun setEnabled(value:Boolean) {
        enabled=value
        if(!value)stopAll()
        updateHearth()
    }

    @Synchronized fun setMusicEnabled(value: Boolean) {
        musicEnabled = value
        score.update(foreground && musicEnabled, intense, stars)
    }

    @Synchronized fun setForeground(active: Boolean) {
        if (closed || foreground == active) return
        foreground = active
        if (!active) stopAll()
        score.update(foreground && musicEnabled, intense, stars)
        updateHearth()
    }

    @Synchronized fun setScene(room: WorkshopVista, intense: Boolean, stars: Boolean = false) {
        if (closed || (this.room == room && this.intense == intense && this.stars==stars)) return
        if(this.room!=room){
            if(hearthStream!=0)pool.stop(hearthStream)
            hearthStream=0
            this.room=room
        }
        this.intense = intense
        this.stars = stars
        score.update(foreground && musicEnabled, intense, stars)
        updateHearth()
    }

    @Synchronized fun clickBeat(accent: Boolean, upbeat: Boolean=false) {
        val cue=if(upbeat) EmberCue.UP else EmberCue.DOWN
        val source=WorkSound.ANVIL
        playAt(cue,mix.at(source),Origin(source,-1),if (accent) 1.335f else 1f)
    }
    @Synchronized fun playNote(lane: Int, perfect: Boolean) {
        val cue=notes[lane.coerceIn(0,4)]
        val source=WorkSound.ANVIL
        playAt(cue,mix.at(source),Origin(source,-1),1f)
        if(perfect) playAt(EmberCue.CHAIN,mix.at(source),Origin(source,-1),1.06f)
    }

    /** One accepted hit, one stream. Accuracy changes dynamics without detuning the phrase. */
    @Synchronized fun playDuet(index:Int,centered:Boolean) {
        if (closed || !enabled || !foreground || index !in duetScore.indices) return
        if (waitingDuet.isEmpty() && sounds.getValue(duetScore[index].first) in loaded) {
            soundDuet(index,centered)
        } else {
            // A cold load can span multiple hits. Keep their order apart from the generic pending cue.
            waitingDuet.addLast(DuetHit(index,centered,SystemClock.uptimeMillis()))
            flushDuet()
        }
    }

    private fun flushDuet() {
        val now=SystemClock.uptimeMillis()
        while (waitingDuet.isNotEmpty()) {
            val hit=waitingDuet.first()
            if (now-hit.requestedAt<300) {
                if (sounds.getValue(duetScore[hit.index].first) !in loaded) return
                soundDuet(hit.index,hit.centered)
            }
            waitingDuet.removeFirst()
        }
    }

    private fun soundDuet(index:Int,centered:Boolean) {
        val (cue,rate)=duetScore[index]
        val near=if (centered) 1f else .72f
        val far=near * (if (index==duetScore.lastIndex) .84f else .64f)
        val source=WorkSound.ANVIL
        val origin=if (index%2==0) Origin(source,-1,near,far) else Origin(source,-1,far,near)
        playAt(cue,mix.at(source),origin,rate)
    }

    private fun updateHearth() {
        if (closed) return
        if (!foreground || !immersive || !enabled) {
            if (hearthStream != 0) pool.stop(hearthStream)
            hearthStream = 0
            return
        }
        if (hearthSample !in loaded) return
        val gain = mix.at(WorkSound.HEARTH)
        val level = if (intense) .24f else .39f
        if (hearthStream == 0) {
            hearthStream = pool.play(hearthSample, gain.left * level, gain.right * level, 4, -1, 1f)
        } else {
            pool.setVolume(hearthStream, gain.left * level, gain.right * level)
        }
    }

    @Synchronized fun stopAll() {
        pending = null
        waitingDuet.clear()
        if (closed) return
        for (i in streams.indices) {
            streams[i]?.let { pool.stop(it.id) }
            streams[i] = null
        }
    }

    @Synchronized fun stopFrenzy() {
        if (closed) return
        for (i in streams.indices) {
            val stream = streams[i] ?: continue
            if (stream.cue == EmberCue.FRENZY || stream.cue == EmberCue.FRENZY_TICK) {
                pool.stop(stream.id)
                streams[i] = null
            }
        }
    }

    @Synchronized fun frenzyBeat(previousMs: Int, remainingMs: Int) {
        val beat = FrenzyRhythm.beat(previousMs, remainingMs) ?: return
        val source = WorkSound.ANVIL
        playAt(EmberCue.FRENZY_TICK, mix.at(source), Origin(source, -1), .95f + beat * .045f)
    }

    /** Rebalance ringing cues as the listener turns before their recorded tail ends. */
    @Synchronized fun updateMix(value:WorkshopMix){
        val moved = mix.at(WorkSound.HEARTH) != value.at(WorkSound.HEARTH)
        mix=value
        if(closed || !enabled || !foreground)return
        if (moved && immersive) updateHearth()
        val now=SystemClock.uptimeMillis()
        for(i in streams.indices){
            val stream=streams[i] ?:continue
            if(now>=stream.until){streams[i]=null;continue}
            val origin=stream.origin ?:continue
            val g=value.at(origin.source,origin.index)
            pool.setVolume(stream.id,stream.cue.volume*g.left*origin.left,stream.cue.volume*g.right*origin.right)
        }
    }
    @Synchronized fun play(cue:EmberCue,source:WorkSound,oreIndex:Int=-1) {
        playAt(cue.forOre(oreIndex),mix.at(source,oreIndex),if(source==WorkSound.MENU)null else Origin(source,oreIndex))
    }
    @Synchronized fun play(cue:EmberCue,gain:StereoGain=StereoGain()) = playAt(cue,gain,null)
    private fun playAt(cue:EmberCue,fallback:StereoGain,origin:Origin?,fixedRate:Float?=null) {
        if (closed || !enabled || !foreground) return
        val sample = sounds[cue] ?: return
        if (sample !in loaded) {
            if (cue != EmberCue.FRENZY && cue != EmberCue.FRENZY_TICK && cue != EmberCue.DOWN && cue != EmberCue.UP) {
                pending = Pending(cue, fallback, origin, SystemClock.uptimeMillis())
            }
            return
        }
        val rate = fixedRate ?: when (cue) {
            EmberCue.STRIKE, EmberCue.STRIKE_SILVER, EmberCue.STRIKE_CRYSTAL -> .972f + Random.nextFloat() * .056f
            EmberCue.HOLD, EmberCue.PLACE, EmberCue.PRECISE, EmberCue.GREAT, EmberCue.DAMAGE -> {
                val metal = when (origin?.index) { 1 -> 1.062f; 2 -> 1.122f; else -> 1f }
                metal * (.988f + Random.nextFloat() * .024f)
            }
            else -> 1f
        }
        val gain=origin?.let{mix.at(it.source,it.index)} ?:fallback
        val now=SystemClock.uptimeMillis()
        val vacant = streams.indices.firstOrNull { (streams[it]?.until ?: 0L) <= now }
        val slot = vacant ?: streams.indices.minWith(compareBy({ streams[it]!!.cue.priority }, { streams[it]!!.started }))
        if (vacant == null) {
            val displaced = streams[slot]!!
            if (displaced.cue.priority > cue.priority) return
            pool.stop(displaced.id)
            streams[slot] = null
        }
        val left=cue.volume*gain.left.coerceIn(0f,1f)*(origin?.left ?: 1f)
        val right=cue.volume*gain.right.coerceIn(0f,1f)*(origin?.right ?: 1f)
        val id=pool.play(sample,left,right,cue.priority,0,rate)
        if(id!=0)streams[slot]=Stream(id,cue,origin,now,now+(cue.durationMs/rate).toLong())
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        pending = null
        waitingDuet.clear()
        score.close()
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}
