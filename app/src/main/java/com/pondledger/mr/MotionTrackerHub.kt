package com.pondledger.mr

import android.os.SystemClock
import com.pico.spatial.tracking.DataProvider
import com.pico.spatial.tracking.motion.MotionTrackerConnectionState
import com.pico.spatial.tracking.motion.MotionTrackingData
import com.pico.spatial.tracking.motion.MotionTrackingProvider
import com.pico.spatial.tracking.motion.MotionTrackingStartInfo

internal interface TrackerSource:AutoCloseable {
    fun request(count:Int)
    fun suspendInput()
    fun resumeInput()
    fun clearMotion()
    fun drain(now:Long):TrackerSnapshot
}

/**
 * One owner per Stage. Lifecycle calls run on the main thread. Each provider request
 * owns a separate inbox, so an already dispatched callback cannot affect its successor.
 */
internal class MotionTrackerHub:TrackerSource {
    @Volatile private var active:Request?=null
    @Volatile private var error=""
    @Volatile private var suspended=false
    private var count=0
    private var resumeIds=emptyList<Long>()
    private var deferred=false

    override fun request(count:Int){
        require(count in 1..2)
        stop()
        this.count=count
        error=""
        resumeIds=emptyList()
        deferred=suspended
        if(!suspended)open()
    }

    private fun open(){
        try {
            val next=Request(count,resumeIds)
            active=next
            next.start()
        }catch(_:Exception){
            stop()
            error="无法启动追踪器，请检查配对和独立追踪模式"
        }catch(_:LinkageError){
            stop()
            error="此系统不支持独立追踪"
        }
    }

    override fun suspendInput(){
        if(suspended)return
        suspended=true
        val live=active ?:return
        synchronized(live.capture){
            live.capture.clear(SystemClock.elapsedRealtime())
            // Pairing itself can take focus. Keep its completion listener until the return.
            if(live.capture.awaiting)return
            resumeIds=live.capture.ids
            if(live.capture.unassigned)error=TrackerCapture.UNASSIGNED
        }
        stop()
    }

    override fun resumeInput(){
        if(!suspended)return
        val live=active
        if(live!=null)synchronized(live.capture){
            live.capture.clear(SystemClock.elapsedRealtime())
            live.since=SystemClock.elapsedRealtime()
        }
        suspended=false
        if(live==null && (deferred || resumeIds.isNotEmpty())){
            deferred=false
            open()
        }
    }

    override fun clearMotion(){
        val capture=active?.capture ?:return
        synchronized(capture){capture.clear(SystemClock.elapsedRealtime())}
    }

    override fun drain(now:Long):TrackerSnapshot{
        val live=active ?:return if(error.isEmpty())EMPTY else TrackerSnapshot(status=error)
        if(suspended)return EMPTY
        val reason=try{live.unavailable()}catch(_:Exception){"暂时无法读取追踪器，请重新连接"}
        val snapshot=synchronized(live.capture){
            if(suspended || active!==live)return@synchronized EMPTY
            val time=maxOf(now,SystemClock.elapsedRealtime())
            // Allow a manual retry without dropping an outstanding pairing callback.
            val waiting=live.capture.awaiting && time-live.since<15000L
            when {
                live.capture.unassigned->null
                reason!=null->{
                    live.capture.clear(time)
                    TrackerSnapshot(status=reason,pending=waiting)
                }
                waiting->TrackerSnapshot(status="等待分配 $count 枚追踪器",pending=true)
                live.capture.awaiting->TrackerSnapshot(status="暂未收到配对结果，请重试")
                else->live.capture.drain(time)
            }
        }
        if(snapshot!=null)return snapshot
        // Empty is a completed request, even if the system has already stopped the
        // provider. Release outside its callback lock and keep the retry hint on focus changes.
        error=TrackerCapture.UNASSIGNED
        stop()
        return TrackerSnapshot(status=error)
    }

    private fun stop(){
        val old=active ?:return
        active=null
        old.release()
    }

    override fun close(){
        stop()
        resumeIds=emptyList()
        suspended=false
        deferred=false
        count=0
        error=""
    }

    private inner class Request(val requested:Int,restored:List<Long>){
        val capture=TrackerCapture(requested)
        var since=SystemClock.elapsedRealtime()
        private val explicit=restored.isEmpty()
        private val provider=MotionTrackingProvider
        init{if(!explicit)capture.assign(restored,since)}

        private val complete=MotionTrackingProvider.TrackerRequestCompleteListener{result->
            synchronized(capture){
                if(active===this)capture.complete(result.ids,SystemClock.elapsedRealtime())
            }
        }
        private val connection=MotionTrackingProvider.TrackerConnectionInfoListener{event->
            synchronized(capture){
                if(active===this){
                    val online=event.connectionState==MotionTrackerConnectionState.CONNECTED
                    capture.connection(event.id,online,SystemClock.elapsedRealtime())
                }
            }
        }
        private val battery=MotionTrackingProvider.TrackerBatteryInfoListener{event->
            synchronized(capture){
                if(active===this)capture.battery(event.id,event.batteryLevel)
            }
        }
        private val key=MotionTrackingProvider.TrackerKeyEventListener{event->
            synchronized(capture){if(active===this && !suspended)capture.key(event.id)}
        }
        private val frames=DataProvider.DataListener<MotionTrackingData>{data->
            synchronized(capture){
                if(active===this && !suspended && !capture.awaiting){
                    capture.frame(data.timestamp,System.currentTimeMillis(),SystemClock.elapsedRealtime()){id->
                        val raw=data.poses.firstOrNull{it.id==id} ?:return@frame null
                        val p=raw.position
                        val q=raw.rotation
                        val r=HammerRotation.normalized(q.x,q.y,q.z,q.w) ?:return@frame null
                        HammerPose(Point(p.x,p.y,p.z),r)
                    }
                }
            }
        }

        fun start(){
            if(explicit)provider.addRequestCompleteListener(complete)
            provider.addConnectionInfoListener(connection)
            provider.addBatteryInfoListener(battery)
            provider.addKeyEventListener(key)
            provider.addListener(frames)
            // Only a deliberate user request asks the system for a device count.
            // A normal focus return listens for existing IDs without requesting a new pairing.
            if(explicit)provider.start(MotionTrackingStartInfo.Builder().apply{
                requestDeviceCount=requested
            }.build()) else provider.start()
        }

        fun unavailable():String?=when(provider.supportState){
            DataProvider.SupportState.DEVICE_NOT_SUPPORTED->"检查追踪器连接及独立追踪模式"
            DataProvider.SupportState.NOT_IN_FULL_SPACE->"回到工坊全空间后恢复追踪"
            DataProvider.SupportState.WITHOUT_PERMISSION->"请在系统中允许追踪权限"
            DataProvider.SupportState.SUPPORTED->when(provider.state){
                DataProvider.State.STARTED->null
                DataProvider.State.STOPPED->"追踪已停止，请重新连接"
                else->"等待追踪器就绪"
            }
            else->"等待系统提供追踪数据"
        }

        fun release(){
            if(explicit)runCatching{provider.removeRequestCompleteListener(complete)}
            runCatching{provider.removeConnectionInfoListener(connection)}
            runCatching{provider.removeBatteryInfoListener(battery)}
            runCatching{provider.removeKeyEventListener(key)}
            runCatching{provider.removeListener(frames)}
            runCatching{provider.stop()}
        }
    }

    private companion object { val EMPTY=TrackerSnapshot() }
}
