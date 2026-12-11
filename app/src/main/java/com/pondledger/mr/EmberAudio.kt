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
    DAY(R.raw.ember_day,1380,.51f), WIN(R.raw.ember_win,2100,.62f,3), LOSE(R.raw.ember_lose,1840,.59f,3);

    fun forOre(index: Int): EmberCue = when (this) {
        PICK -> when (index) { 1 -> PICK_SILVER; 2 -> PICK_CRYSTAL; else -> PICK }
        STRIKE -> when (index) { 1 -> STRIKE_SILVER; 2 -> STRIKE_CRYSTAL; else -> STRIKE }
        else -> this
    }
}

/** Short original cues mix with the user's game/media volume. One instance per activity or stage. */
class EmberAudio(context: Context) : Closeable {
    private val score = ForgeScore(context)
    private val streams = arrayOfNulls<Stream>(8)
    private val pool = SoundPool.Builder()
        .setMaxStreams(streams.size + 1) // Reserve a voice for the room's persistent fire.
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val sounds = mutableMapOf<EmberCue, Int>()
    private val loaded = mutableSetOf<Int>()
    private data class Origin(val source:WorkSound,val index:Int)
    private data class Pending(val cue:EmberCue,val gain:StereoGain,val origin:Origin?,val requestedAt:Long)
    private data class Stream(val id:Int,val cue:EmberCue,val origin:Origin?,val started:Long,val until:Long)
    private var mix=WorkshopMix.CENTER
    private var pending:Pending?=null
    private var enabled=true
    private var musicEnabled=true
    private var foreground=false
    private var intense=false
    private var immersive=false
    private var hearthSample=0
    private var hearthStream=0
    private var closed = false

    init {
        pool.setOnLoadCompleteListener { _, sample, status ->
            synchronized(this) {
                if (!closed && status == 0) {
                    loaded += sample
                    if (sample == hearthSample) updateHearth()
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
        hearthSample = pool.load(context.applicationContext, R.raw.ember_hearth, 1)
    }

    @Synchronized fun setEnabled(value:Boolean) {
        enabled=value
        if(!value)stopAll()
        updateHearth()
    }

    @Synchronized fun setMusicEnabled(value: Boolean) {
        musicEnabled = value
        score.update(foreground && musicEnabled, intense)
    }

    @Synchronized fun setForeground(active: Boolean) {
        if (closed || foreground == active) return
        foreground = active
        if (!active) stopAll()
        score.update(foreground && musicEnabled, intense)
        updateHearth()
    }

    @Synchronized fun setScene(immersive: Boolean, intense: Boolean) {
        if (closed || (this.immersive == immersive && this.intense == intense)) return
        this.immersive = immersive
        this.intense = intense
        score.update(foreground && musicEnabled, intense)
        updateHearth()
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
            pool.setVolume(stream.id,stream.cue.volume*g.left,stream.cue.volume*g.right)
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
            if (cue != EmberCue.FRENZY && cue != EmberCue.FRENZY_TICK) {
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
        val id=pool.play(sample,cue.volume*gain.left.coerceIn(0f,1f),cue.volume*gain.right.coerceIn(0f,1f),cue.priority,0,rate)
        if(id!=0)streams[slot]=Stream(id,cue,origin,now,now+(cue.durationMs/rate).toLong())
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        pending = null
        score.close()
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}
