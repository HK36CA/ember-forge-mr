package com.pondledger.mr

import android.content.SharedPreferences
import androidx.compose.runtime.*
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class RigStep { CONNECT, MOUNT, ALIGN, OFFSET, TRY }
internal data class TrackerCard(val id:Long,val connected:Boolean,val battery:Float?,val live:Boolean,val side:Int)

/** Session-owned, main thread only. Render poses are returned to the stage, never handed to Compose. */
internal class TrackerRig(prefs:SharedPreferences,private val hub:TrackerSource=MotionTrackerHub()):AutoCloseable {
    private val store=RigProfiles(prefs)
    private val hold=AlignmentHold()
    private val ids=mutableStateListOf<Long?>(null,null)
    private val profiles=mutableStateListOf(HammerCalibration(),HammerCalibration())
    // Undo belongs to this setup visit and binding. Only the active offsets are persisted.
    private val beforeR2=mutableStateListOf<Point?>(null,null)
    private var recover=false
    private var wasAtBench=false
    private var epoch=0
    var enabled by mutableStateOf(false);private set
    var visible by mutableStateOf(false)
    var step by mutableStateOf(RigStep.CONNECT);private set
    var primary by mutableIntStateOf(store.primary);private set
    var side by mutableIntStateOf(primary);private set
    var count by mutableIntStateOf(1);private set
    var cards by mutableStateOf<List<TrackerCard>>(emptyList());private set
    var identifying by mutableStateOf(false);private set
    var aligning by mutableStateOf(false);private set
    var progress by mutableFloatStateOf(0f);private set
    var shots by mutableStateOf<List<DojoMark>>(emptyList());private set
    var status by mutableStateOf("未开启");private set
    var notice by mutableStateOf("");private set
    var revision by mutableIntStateOf(0);private set
    val preview get()=visible && enabled && step in RigStep.ALIGN..RigStep.TRY
    val atTarget get()=preview && step==RigStep.TRY && shots.size<3
    private val acceptsR2 get()=preview && step==RigStep.OFFSET && bound(side) &&
        profile(side).ready && profile(side).mount==TrackerMount.HEAD
    val atR2 get()=acceptsR2 && profile(side).offset==R2_OFFSET
    val canUndoR2 get()=acceptsR2 && beforeR2[side]!=null
    fun profile(side:Int)=profiles[side]
    fun bound(side:Int)=ids[side]!=null
    fun live(side:Int)=ids[side]?.let{id->cards.any{it.id==id && it.live}}==true
    private fun sideName(i:Int)=if(i==0)"左" else "右"
    private fun invalidate(){
        epoch++
        hold.reset()
        if(aligning)progress=0f
        hub.clearMotion()
    }
    private fun changed(){
        aligning=false
        identifying=false
        progress=0f
        shots=emptyList()
        notice=""
        revision++
        invalidate()
    }
    fun connect(n:Int){
        changed()
        count=n.coerceIn(1,2)
        enabled=true
        step=RigStep.CONNECT
        cards=emptyList()
        ids[0]=null;ids[1]=null
        beforeR2.fill(null)
        recover=true
        side=primary
        status="等待系统分配追踪器"
        hub.request(count)
    }
    fun disable(){
        leaveSetup()
        beforeR2.fill(null)
        enabled=false
        hub.close()
        recover=false
        cards=emptyList()
        status="未开启"
    }
    private fun leaveSetup(){
        changed()
        step=RigStep.CONNECT
    }
    fun leave(){
        visible=false
        beforeR2.fill(null)
        if(enabled && !bound(0) && !bound(1))disable() else leaveSetup()
    }
    override fun close(){disable()}
    fun focused(value:Boolean){
        if(!enabled)return
        if(value)hub.resumeInput() else {
            hub.suspendInput()
            identifying=false
            cards=cards.map{it.copy(live=false)}
        }
        invalidate()
    }
    fun select(i:Int){
        if(i !in 0..1 || i==side)return
        changed()
        side=i
        if(!bound(side))step=RigStep.CONNECT
        else if(step!=RigStep.CONNECT)step=RigStep.MOUNT
    }
    fun identify(){
        if(!enabled)return
        identifying=!identifying
        notice=if(identifying)"轻按要分给${sideName(side)}手的追踪器按键" else ""
    }
    fun bind(id:Long){
        if(!enabled || cards.none{it.id==id && it.connected})return
        val other=1-side
        if(ids[other]==id){
            identifying=false
            notice="已分给${sideName(other)}手，请先在该侧解除绑定"
            return
        }
        val c=store.read(side,id)
        if(ids[side]!=id)beforeR2[side]=null
        ids[side]=id
        profiles[side]=c
        store.save(side,id,c)
        if(!bound(primary))prefer()
        changed()
        notice=if(c.ready)"${sideName(side)}手已绑定，请确认安装方向" else "${sideName(side)}手已绑定，请选择绑法并校准"
    }
    fun unbind(){
        beforeR2[side]=null
        ids[side]=null
        profiles[side]=HammerCalibration()
        store.forget(side)
        if(!bound(primary) && bound(1-side)){primary=1-side;store.prefer(primary)}
        leaveSetup()
    }
    fun prefer(){
        if(!bound(side))return
        primary=side
        store.prefer(primary)
        invalidate()
        notice="单锤使用${sideName(primary)}手"
    }
    private fun update(c:HammerCalibration){
        val id=ids[side] ?: return
        profiles[side]=c
        store.save(side,id,c)
        changed()
    }
    fun mount(value:TrackerMount){
        if(value==profile(side).mount)return
        beforeR2[side]=null
        update(HammerCalibration(mount=value))
        notice="安装方式已更改，请重新校准"
    }
    fun display(value:HammerVisibility){
        update(profile(side).copy(visibility=value))
    }
    fun go(target:RigStep){
        if(target!=RigStep.CONNECT && (!enabled || !bound(side))){
            notice="请先绑定这只手的追踪器";return
        }
        if(target>=RigStep.OFFSET && !profile(side).ready){
            notice="请先完成朝向校准";return
        }
        changed()
        step=target
    }
    fun align(){
        if(step!=RigStep.ALIGN || !live(side)){
            notice="请让头显看到这枚追踪器";return
        }
        changed()
        aligning=true
        notice="锤面朝下，柄朝自己，保持一秒"
    }
    fun move(axis:Int,mm:Int){
        val c=profile(side)
        val d=c.offset
        fun shift(x:Float)=(x+mm*.001f).coerceIn(-.25f,.25f)
        val next=when(axis){
            0->d.copy(x=shift(d.x))
            1->d.copy(y=shift(d.y))
            2->d.copy(z=shift(d.z))
            else->return
        }
        update(c.copy(offset=next))
    }
    fun zero(){update(profile(side).copy(offset=Point(0f,0f,0f)))}
    fun applyR2(){
        if(!acceptsR2 || atR2)return
        val c=profile(side)
        beforeR2[side]=c.offset
        update(c.copy(offset=R2_OFFSET))
        notice="${sideName(side)}手已使用 R2 预设，请对准靶心试锤。"
    }
    fun undoR2(){
        if(!acceptsR2)return
        val previous=beforeR2[side] ?: return
        beforeR2[side]=null
        update(profile(side).copy(offset=previous))
        notice="已恢复${sideName(side)}手应用 R2 前的三轴偏移。"
    }
    fun retry(){changed()}

    private fun settle(device:TrackerDevice?,bench:BenchPlacement){
        if(!aligning)return
        val raw=device?.pose
        if(raw==null){hold.reset();progress=0f;notice="看向追踪器，恢复后保持一秒";return}
        fun accept(sample:HammerSample):Boolean{
            val mean=hold.offer(sample,device.path.epoch) ?:return false
            val aligned=profile(side).aligned(mean,bench)
            if(!aligned.ready)return false
            update(aligned)
            progress=1f
            notice="朝向已保存，可调偏移或试锤"
            return true
        }
        for(s in device.path.intermediate)if(accept(s))return
        if(accept(HammerSample(device.at,raw)))return
        progress=hold.progress
        notice="锤面朝下，柄朝自己，保持一秒"
    }

    fun mark(event:DojoMark):Boolean {
        if(!atTarget || event.source!=4+side || !live(side) || event.fault!=null ||
            !event.x.isFinite() || !event.z.isFinite() ||
            event.at<=(shots.lastOrNull()?.at ?: Long.MIN_VALUE))return false
        shots=shots+event
        notice=if(shots.size==3)"试锤完成，偏移设置保持不变。" else event.offset()
        return true
    }

    /** DojoMark is face minus target, in bench axes. Suggest one small opposite step,
     * only on the axis with the strongest bias shared by all three hits. */
    fun trialAdvice():String {
        if(shots.size!=3)return ""
        fun bias(axis:(DojoMark)->Float):Int {
            val low=(shots.minOf(axis)*1000f).roundToInt()
            val high=(shots.maxOf(axis)*1000f).roundToInt()
            return when {
                low>=4->low
                high<=-4->high
                else->0
            }
        }
        val x=bias{it.x}
        val z=bias{it.z}
        if(x==0 && z==0)return if(shots.all{it.range<=5})"落点接近靶心，可以保留当前设置。"
            else "三锤没有一致偏向。保持锤面朝下，再试三次。"
        val horizontal=abs(x)>=abs(z)
        val error=if(horizontal)x else z
        val offset=profile(side).offset
        val current=((if(horizontal)offset.x else offset.z)*1000f).roundToInt()
        val room=if(error>0)250+current else 250-current
        if(room<=0)return "偏移已到边界，请检查安装位置并重新校准朝向。"
        val amount=if(abs(error)>=10 && room>=5)5 else 1
        val (miss,correction)=when {
            horizontal && x>0->"右" to "X 左移"
            horizontal->"左" to "X 右移"
            z>0->"近" to "Z 远离"
            else->"远" to "Z 靠近"
        }
        return "三锤都偏$miss，回上一步试试 $correction $amount 毫米。"
    }

    // No "first device is left" assumption. A new ID always requires the player to identify it.
    private fun observe(snapshot:TrackerSnapshot){
        val devices=snapshot.devices
        if(recover && devices.isNotEmpty()){
            recover=false
            for(i in 0..1){
                val id=devices.firstOrNull{store.matches(i,it.id)}?.id ?:continue
                if(ids[1-i]==id)continue
                ids[i]=id
                profiles[i]=store.read(i,id)
            }
            if(!bound(primary) && bound(1-primary))primary=1-primary
            side=primary
            notice=if(bound(primary))"已恢复绑定，安装有变化请重新校准" else "选择手别，再按键识别设备"
        }
        val next=devices.map{d->TrackerCard(d.id,d.connected,d.battery,d.pose!=null,ids.indexOf(d.id))}
        if(cards!=next)cards=next
        if(status!=snapshot.status)status=snapshot.status
        if(visible && step==RigStep.CONNECT && identifying)snapshot.pressed?.let(::bind)
    }

    /** A missing bound tool still occupies its side. Never silently hand its strike to a finger. */
    private var center:Point?=null
    private var yaw=0f
    fun frame(now:Long,bench:BenchPlacement,atBench:Boolean):HammerInputFrame {
        if(!enabled)return NO_INPUT
        if(atBench!=wasAtBench || bench.center!=center || bench.yaw!=yaw){
            wasAtBench=atBench
            center=bench.center
            yaw=bench.yaw
            invalidate()
        }
        val snapshot=hub.drain(now)
        observe(snapshot)
        if(!atBench)return NO_INPUT
        val test=preview
        val chosen=if(test)side else primary
        fun device(i:Int)=snapshot.devices.firstOrNull{it.id==ids[i]}
        if(test && step==RigStep.ALIGN)settle(device(chosen),bench)
        val tools=ArrayList<TrackerTool>(2)
        for(i in 0..1){
            if(i!=chosen && (test || !bound(i)))continue
            val raw=device(i)
            val c=profile(i)
            val pose=raw?.pose?.takeIf{c.ready || test && step==RigStep.ALIGN}?.let(c::pose)
            val path=if(raw==null || pose==null)HammerPath(raw?.path?.epoch ?: -1L,emptyList())
                else HammerPath(raw.path.epoch,raw.path.intermediate.map{HammerSample(it.at,c.pose(it.pose))})
            tools+=TrackerTool(i+4,pose,raw?.at ?: 0L,path)
        }
        return HammerInputFrame(tools,chosen,epoch)
    }

    fun warning(twin:Boolean):String {
        if(!enabled)return ""
        if(!bound(0) && !bound(1))return "尚未绑定追踪器"
        for(i in 0..1){
            if((!twin && i!=primary) || !bound(i))continue
            val name=sideName(i)
            if(!profiles[i].ready)return "${name}手尚未校准"
            val card=cards.firstOrNull{it.id==ids[i]}
            if(card==null || !card.connected)return "${name}侧追踪器未连接"
            if(!card.live)return "${name}侧追踪暂失"
        }
        return ""
    }

    companion object {
        const val TEST_ROUND= -690
        // R2 top mount, aligned pose. Nominal geometry, not a measured tracker origin.
        private val R2_OFFSET=Point(0f,-.114f,0f)
        private val NO_INPUT=HammerInputFrame()
    }
}
