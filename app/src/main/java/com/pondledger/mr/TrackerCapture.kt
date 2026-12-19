package com.pondledger.mr

import java.util.concurrent.atomic.AtomicLong

internal data class TrackerSnapshot(
    val devices:List<TrackerDevice> = emptyList(),
    val status:String="",
    val pressed:Long?=null,
    val pending:Boolean=false
)

/** Raw tracker origin and orientation in Stage space. Applying a mount belongs to the tool, not the sensor. */
internal data class TrackerDevice(
    val id:Long,
    val connected:Boolean,
    val battery:Float?,
    val pose:HammerPose?,
    val at:Long,
    val path:HammerPath
)

private const val FRESH_MS=96L
private val epochs=AtomicLong()

/** A single assigned device. A fresh request must not reuse an epoch from an older provider session. */
private class TrackedUnit(val id:Long) {
    var connected=true
    var battery:Float?=null
    private val motion=ControllerMotion()
    private var epoch=epochs.incrementAndGet()
    private var latest:HammerPose?=null
    private var at=0L
    var validFrom=0L

    fun clear(){
        motion.capture(0L,null)
        latest=null
        at=0L
        epoch=epochs.incrementAndGet()
    }

    fun sample(time:Long,p:HammerPose?){
        if(!connected || time<validFrom)return
        val old=latest
        if(p==null || !p.position.valid()){
            if(old!=null)clear()
            return
        }
        if(old!=null){
            val dt=time-at
            if(dt<=0L)return
            val jump=p.position-old.position
            val limit=minOf(.46f,.026f+.0105f*dt)
            if(dt>FRESH_MS)clear()
            else if(jump.dot(jump)>limit*limit || !p.rotation.reachableFrom(old.rotation,dt)){
                // An outlier high above the blade must never arm the next downstroke.
                clear()
                validFrom=time+1L
                return
            }
        }
        at=time
        latest=p
        motion.capture(time,p)
    }

    fun drain(now:Long):TrackerDevice{
        if(latest!=null && now-at !in 0L..FRESH_MS){
            clear()
            // A late but individually fresh packet can predate the loss already shown
            // to the player. It must not prime a stroke in this new epoch.
            validFrom=now
        }
        return TrackerDevice(id,connected,battery,latest,at,HammerPath(epoch,motion.drain().intermediate))
    }
}

/** Serialized by MotionTrackerHub. Time comes from the SDK frame, never from the display tick. */
internal class TrackerCapture(private val requested:Int) {
    private var units=emptyList<TrackedUnit>()
    val ids get()=units.map{it.id}
    var awaiting=true
        private set
    val unassigned get()=!awaiting && units.isEmpty()
    // The SDK may send connection and charge events before the assignment result.
    private val earlyBattery=mutableMapOf<Long,Float>()
    private val earlyConnection=mutableMapOf<Long,Boolean>()
    private var pressed:Long?=null
    private var wallOffset:Long?=null
    private var previousUtc=0L
    private var earliest=0L

    fun complete(ids:List<Long>,now:Long){
        if(awaiting)assign(ids,now)
    }

    fun assign(ids:List<Long>,now:Long){
        awaiting=false
        units=ids.distinct().take(requested).map(::TrackedUnit)
        clear(now)
        for((id,online) in earlyConnection)connection(id,online,now)
        for((id,level) in earlyBattery)battery(id,level)
        earlyConnection.clear()
        earlyBattery.clear()
    }

    fun clear(now:Long){
        units.forEach{it.clear()}
        earliest=now
        pressed=null
        previousUtc=0L
        wallOffset=null
    }

    fun connection(id:Long,connected:Boolean,now:Long){
        if(awaiting){
            earlyConnection[id]=connected
            if(!connected)earlyBattery.remove(id)
            return
        }
        val unit=units.firstOrNull{it.id==id} ?:return
        if(unit.connected==connected)return
        if(pressed==id)pressed=null
        unit.clear()
        unit.connected=connected
        unit.validFrom=now
        if(!connected)unit.battery=null
    }

    fun battery(id:Long,level:Float){
        if(level !in 0f..1f)return
        if(awaiting){
            if(earlyConnection[id]!=false)earlyBattery[id]=level
        }else units.firstOrNull{it.id==id && it.connected}?.battery=level
    }

    fun key(id:Long){
        if(units.any{it.id==id && it.connected})pressed=id
    }

    fun frame(utc:Long,wall:Long,elapsed:Long,readPose:(Long)->HammerPose?){
        // Spatial 6.1 reports UTC milliseconds. Keep a fixed offset across a sweep to
        // avoid jitter when several physically separate samples arrive in one tick.
        val offset=wall-elapsed
        val base=wallOffset ?:offset.also{wallOffset=it}
        if(offset-base !in -8L..8L){
            clear(elapsed)
            return
        }
        // A late callback must not erase a newer, valid path. Check the clock
        // first, so a real wall-clock correction still breaks continuity.
        if(utc<=previousUtc)return
        if(utc !in (wall-FRESH_MS)..(wall+16L)){
            clear(elapsed)
            return
        }
        previousUtc=utc
        val at=minOf(elapsed,utc-base)
        if(at<earliest)return
        for(unit in units)if(unit.connected)unit.sample(at,readPose(unit.id))
    }

    fun drain(now:Long):TrackerSnapshot {
        val devices=units.map{it.drain(now)}
        val found=devices.count{it.pose!=null}
        val label=when{
            devices.isEmpty()->UNASSIGNED
            devices.size<requested->"只分配了 ${devices.size} / $requested 枚，请核对连接"
            devices.any{!it.connected}->"追踪器断开，请重新连接"
            found<devices.size->"可见 $found / $requested，请让头显看到追踪器"
            else->"追踪中  $found / $requested"
        }
        return TrackerSnapshot(devices,label,pressed).also{pressed=null}
    }

    companion object { const val UNASSIGNED="未分配追踪器，请重新连接" }
}
