package com.pondledger.mr

import kotlin.math.roundToLong

internal data class TwinContact(val impact:HammerImpact,val at:Long,val source:Int,val buffered:Boolean)

/** One real tool per side. A hit can advance both the workpiece and the lesson, so
 * only unjudged poses, never hits or gaze locks, may cross a scene update. */
internal class TwinStroke {
    private class Tool(val side:Int) {
        val stroke=ForgeStroke()
        val coach=StrokeCoach()
        val pending=ArrayDeque<HammerSample>(24)
        var source= -1
        var pose:HammerPose?=null
        var previous:HammerSample?=null
        private var epoch:Long?=null
        private var through=Long.MIN_VALUE

        fun clear(){
            stroke.reset()
            coach.clear()
            pending.clear()
            previous=null
            pose=null
            source= -1
            epoch=null
            through=Long.MIN_VALUE
        }

        fun collect(bench:BenchPlacement,pointers:List<Pointer>,tracker:TrackerTool?,now:Long,required:Int,onAdvice:(DojoMark)->Unit){
            // A binding reserves this side even when its pose goes missing. On an
            // unbound side a controller takes priority over the fingers holding it.
            var selected:Pointer?=null
            if(tracker==null)for(p in pointers){
                if(p.id!=side && p.id!=side+2)continue
                val hammer=p.hammer ?: continue
                if(!hammer.position.valid() || !hammer.face.valid() || now-(p.hammerSampleAt ?: now)>96L)continue
                selected=p
                if(p.id==side)break
            }
            val next=tracker?.livePose(now) ?: selected?.hammer
            val nextId=if(next==null)-1 else tracker?.id ?: selected?.id ?: -1
            val path=if(next==null)null else tracker?.path ?: selected?.path
            val at=tracker?.at ?: selected?.hammerSampleAt ?: now
            val expired=pending.firstOrNull()?.let{now-it.at>190L}==true
            if(source!=nextId || epoch!=path?.epoch || expired){
                if(side==required && coach.lost())onAdvice(DojoMark(now,source,fault=DojoFault.BREAK))
                clear()
            }
            if(next==null || at<through)return
            source=nextId
            epoch=path?.epoch
            val current=next.inBench(bench)
            pose=current
            // The first endpoint after acquisition establishes a new baseline.
            // Earlier samples may have been collected before entering this round.
            if(through!=Long.MIN_VALUE && path!=null){
                for(s in path.intermediate){
                    if(s.at<=through || at-s.at !in 1L..144L || now-s.at>170L)continue
                    append(s.pose.inBench(bench),s.at)
                }
            }
            if(at>through)append(current,at)
        }

        private fun append(local:HammerPose,at:Long){
            val valid=local.position.valid() && local.face.valid()
            if(!valid || through!=Long.MIN_VALUE && at-through>96L){
                pending.clear()
                previous=null
                stroke.reset()
                coach.clear()
            }
            if(valid)pending.addLast(HammerSample(at,local))
            through=at
        }

        // Different providers can end overlapping sweeps on different ticks.
        // Use the crossing to order those sweeps, but leave authorization (including
        // all continuity, lift and rebound checks) exclusively to ForgeStroke.
        fun nextAt(surface:BladeSpot,shape:Int):Long {
            val b=pending.firstOrNull() ?: return Long.MAX_VALUE
            val a=previous ?: return b.at
            if(!stroke.primed || b.pose.face.y>surface.center.y+.045f || b.pose.face.y>=a.pose.face.y)return b.at
            val hit=BladeSpot.impact(a.pose,b.pose,surface,shape) ?: return b.at
            return a.at+((b.at-a.at)*hit.fraction).roundToLong()
        }
    }

    private val leftTool=Tool(0)
    private val rightTool=Tool(1)
    val left:HammerPose? get()=leftTool.pose
    val right:HammerPose? get()=rightTool.pose
    private var scene:ForgeSceneState?=null
    private var center:Point?=null
    private var yaw=0f
    private var lesson=false
    private var waitingSince:Long?=null
    private var lastHit=Long.MIN_VALUE/2

    fun clear(){
        leftTool.clear()
        rightTool.clear()
        scene=null
        waitingSince=null
        lastHit=Long.MIN_VALUE/2
    }

    private fun sameRound(bench:BenchPlacement,s:ForgeSceneState,now:Long,required:Int):Boolean {
        val old=scene ?: return false
        val delta=s.strikeSerial-old.strikeSerial
        val wait=waitingSince
        if(wait==null){
            if(delta!=0)return false
        }else if(delta !in 0..1 || now-wait !in 0L..96L || delta==0 && now-wait>52L)return false
        return bench.center==center && bench.yaw==yaw && lesson==(required>=0) &&
            old.boardRevision==s.boardRevision && old.recenterSerial==s.recenterSerial &&
            old.dojoId==s.dojoId && old.hasWorkpiece==s.hasWorkpiece && old.forgedOre==s.forgedOre &&
            old.bladeLook?.seed==s.bladeLook?.seed && old.bladeLook?.form==s.bladeLook?.form &&
            old.bladeStrikes<=s.bladeStrikes && old.precisionOn==s.precisionOn
    }

    /** required is -1 for contracts, 0 for a left note and 1 for a right note. */
    fun update(bench:BenchPlacement,state:ForgeSceneState,now:Long,pointers:List<Pointer>,spot:BladeSpot?,
               lift:Float,required:Int,hammerInput:HammerInputFrame=HammerInputFrame(),
               onAdvice:(DojoMark)->Unit):TwinContact? {
        if(!state.active || state.materialMode || state.dragon || state.demonstrating){
            clear()
            return null
        }
        if(!sameRound(bench,state,now,required))clear()
        if(scene?.strikeSerial!=state.strikeSerial)waitingSince=null
        scene=state
        center=bench.center
        yaw=bench.yaw
        lesson=required>=0
        val priorLeft=leftTool.pending.lastOrNull()?.at ?: Long.MIN_VALUE
        val priorRight=rightTool.pending.lastOrNull()?.at ?: Long.MIN_VALUE
        leftTool.collect(bench,pointers,hammerInput.bound(0),now,required,onAdvice)
        rightTool.collect(bench,pointers,hammerInput.bound(1),now,required,onAdvice)
        if(waitingSince!=null)return null

        val surface=spot ?: BladeSpot.onBlade(state,.5f,lift)
        val shape=state.contactShape
        while(leftTool.pending.isNotEmpty() || rightTool.pending.isNotEmpty()){
            val tool=when{
                leftTool.pending.isEmpty()->rightTool
                rightTool.pending.isEmpty()->leftTool
                else->{
                    val a=leftTool.nextAt(surface,shape)
                    val b=rightTool.nextAt(surface,shape)
                    if(a<b || a==b && required!=1)leftTool else rightTool
                }
            }
            val sample=tool.pending.removeFirst()
            tool.previous=sample
            val stroke=tool.stroke
            val ready=stroke.primed
            val hit=stroke.update(sample.pose,sample.at,surface,shape)
            if(lesson){
                val issue=tool.coach.observe(sample.pose,sample.at,surface,ready,stroke.interrupted,hit)
                if(issue!=null && tool.side==required)onAdvice(DojoMark(sample.at,tool.source,fault=issue))
            }
            if(hit==null)continue
            val at=stroke.contactAt
            val fault=when{
                lesson && tool.side!=required->DojoFault.SIDE
                at-lastHit<ForgeCadence.MIN_STRIKE_MS->DojoFault.DOUBLE
                lesson && DojoMark.contact(at,tool.source,hit,surface,false).distance>DojoCourse.DUET_RADIUS->DojoFault.TARGET
                else->null
            }
            if(fault!=null){
                if(lesson)onAdvice(DojoMark(at,tool.source,fault=fault))
                continue
            }
            lastHit=at
            waitingSince=now
            val through=if(tool.side==0)priorLeft else priorRight
            return TwinContact(hit,at,tool.source,at<=through)
        }
        return null
    }
}
