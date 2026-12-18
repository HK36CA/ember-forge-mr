package com.pondledger.mr

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Practice is independent of contracts, collection unlocks, effects and the forge economy. */
internal enum class DojoCourse(val key:String,val title:String,val count:Int,val goal:String){
    FREE("free","自由试锤",0,"不限锤数，观察落点"),
    CENTER("center","一寸心",10,"固定圆心，练准度"),
    WALK("walk","逐刃行",12,"沿刃换位，追光点"),
    METER("meter","听风拍",16,"同一落点，练间隔"),
    PAIR("pair","燕回双响",12,"两锤一组，组间可休息"),
    DUET("duet","双燕合鸣",12,"双锤轮奏，先左后右");

    val timed get()=this==METER || this==PAIR
    fun lane(index:Int)=when(this){
        WALK -> route[index.mod(route.size)]
        DUET -> if(index%2==0)0 else 4
        else -> 2
    }
    companion object {
        const val DUET_RADIUS=.045f
        private val route=intArrayOf(2,1,0,1,2,3,4,3,2,0,4,2)
        val tempos=listOf(80,100,120,150)
    }
}

internal enum class DojoFault(val short:String,val tip:String){
    LOW("未抬足","把锤面抬离剑面一掌，再轻轻敲下。"),
    AIR("未触到","最低点仍在剑上方。试着再下沉一点。"),
    FLAT("侧面向下","转动手腕，让锤头的平面朝下。"),
    EDGE("擦过剑旁","把锤头移到剑上方，再垂直敲下。"),
    SLOW("只压未敲","先离开剑面，再用短促的落锤动作。"),
    BREAK("轨迹中断","让手回到视野内，抬锤后重新开始。"),
    DOUBLE("间隔过短","上一锤刚落下。抬起再敲，不必赶拍。"),
    SIDE("换手重敲","两手分开，左手敲左端，右手敲右端。"),
    TARGET("偏离目标","这次离亮圈太远，抬锤对准同一端再敲。")
}

/** Stable score suffixes. A mixed tracker round has one record, whichever other input joined it. */
internal enum class DojoGroup(val key:Int,val title:String){
    PAD(1,"手柄"), HAND(2,"裸手"), BOTH(3,"手柄+裸手"), TRACKER(4,"追踪器"), MIXED(5,"追踪器混用");

    fun withPrevious(previous:Int)=when{
        previous==0 || previous==key -> key
        this==TRACKER || previous==TRACKER.key || previous==MIXED.key -> MIXED.key
        else -> BOTH.key
    }
}

/** X/Z in bench space relative to the marker at impact. Only marks have positions.
 * Eye lock is a separate teaching signal and cannot turn a missed swing into a hit. */
internal data class DojoMark(
    val at:Long,val source:Int,val x:Float=0f,val z:Float=0f,
    val center:Boolean=false,val eye:Boolean=false,val fault:DojoFault?=null
) {
    val distance get()=hypot(x,z)
    val left get()=source==0 || source==2 || source==4
    val group get()=when(source){
        0,1 -> DojoGroup.PAD
        2,3 -> DojoGroup.HAND
        4,5 -> DojoGroup.TRACKER
        else -> null
    }
    val label get()=group?.let{(if(left)"左" else "右")+it.title} ?: "未知输入"
    val range get()=(distance*1000f).roundToInt()
    fun offset():String{
        fun side(value:Float,a:String,b:String):String {
            val mm=(abs(value)*1000f).roundToInt()
            return if(mm==0)"" else (if(value>0)b else a)+" $mm"
        }
        val parts=listOf(side(x,"左","右"),side(z,"远","近")).filter { it.isNotEmpty() }
        return if(parts.isEmpty())"正中靶心" else parts.joinToString("  ·  ")+" mm"
    }
    companion object{
        fun contact(at:Long,source:Int,hit:HammerImpact,spot:BladeSpot,eye:Boolean)=
            DojoMark(at,source,hit.face.x-spot.center.x,hit.face.z-spot.center.z,hit.centered,eye)
    }
}

internal data class DojoSetup(val hammer:Int=0,val form:Int=0,val tempo:Int=100){
    val look=BladeLook(650L+form,-1,form,form%4)
    val name get()=BladeLook.names[form]
    val tool get()=HammerCraft[hammer].title
    val split get()=30000/tempo
    fun toolShift(step:Int)=copy(hammer=(hammer+step).mod(HammerCraft.all.size))
    fun shapeShift(step:Int)=copy(form=(form+step).mod(BladeLook.FORM_COUNT))
    fun beatShift(step:Int)=copy(tempo=DojoCourse.tempos.let{it[(it.indexOf(tempo)+step).mod(it.size)]})
}

internal data class DojoRun(
    val course:DojoCourse,val setup:DojoSetup,
    val hits:Int=0,val centers:Int=0,val watched:Int=0,val chain:Int=0,val bestChain:Int=0,
    val points:Int=0,val sources:Int=0,val nearest:Int?=null,val totalMm:Long=0,
    val tail:List<DojoMark> = emptyList(),val advice:DojoFault?=null,
    val previous:Long?=null,val interval:Int?=null,val freshBest:Boolean=false,
    val splits:List<Int> = emptyList(),private val beforePair:DojoRun?=null
){
    val ended get()=course.count>0 && hits>=course.count
    val spot get()=course.lane(hits.coerceAtMost((course.count-1).coerceAtLeast(0)))
    val paired get()=course==DojoCourse.PAIR
    val duet get()=course==DojoCourse.DUET
    val leftNext get()=duet && !ended && spot==0
    // All twelve notes fit in the history. Count actual accepted sources independently
    // of the input group used for the local records.
    val leftHits get()=tail.count{it.left}
    val rightHits get()=tail.count{!it.left}
    val leftCenters get()=tail.count{it.left && it.center}
    val rightCenters get()=tail.count{!it.left && it.center}
    val answering get()=paired && hits%2==1
    val period get()=if(paired)setup.split else 60000/setup.tempo
    val tolerance get()=if(paired)period/5 else period/7
    val together get()=splits.count{abs(it-period)<=tolerance}
    val deviation get()=if(splits.isEmpty())0 else splits.sumOf{abs(it-period)}/splits.size
    val last get()=tail.lastOrNull()
    val delta get()=interval?.minus(period)
    val matched get()=delta?.let{abs(it)<=tolerance} ?: true
    val pct get()=if(hits==0)0 else (100L*centers/hits).toInt()
    val average get()=if(hits==0)0 else ((totalMm+hits/2)/hits).toInt()
    val bpm get()=interval?.let{(60000f/it).roundToInt()}
    val mark get()=if(hits==0)0 else points/hits
    val stars get()=when{mark>=90->3;mark>=75->2;mark>=50->1;else->0}
    val medal get()=listOf("练习中","铜印","银印","金印")[stars]
    val controls get()=DojoGroup.entries.firstOrNull{it.key==sources}?.title ?: "待落锤"
    val recordKey get()="dojo_"+course.key+"_"+(if(course.timed)setup.tempo else 0)+"_"+sources

    // Only one opening hit can be provisional. Pausing or reading help restores the last
    // complete pair, including its score, controller group and measured distances.
    fun breakTiming()=(beforePair ?: this).copy(previous=null,interval=null,advice=null,beforePair=null)
    private fun fault(reason:DojoFault):DojoRun {
        val missed=duet && (reason==DojoFault.SIDE || reason==DojoFault.TARGET)
        return copy(advice=reason,chain=if(missed)0 else chain)
    }
    fun record(event:DojoMark):DojoRun {
        val input=event.group ?: return this
        if(ended || last?.let{event.at<=it.at}==true)return this
        if(event.fault!=null)return fault(event.fault)
        if(!event.x.isFinite() || !event.z.isFinite())return this
        if(duet && event.left!=leftNext)return fault(DojoFault.SIDE)
        if(duet && event.distance>DojoCourse.DUET_RADIUS)return fault(DojoFault.TARGET)
        val gap=previous?.let{event.at-it}
        if(gap!=null && gap<ForgeCadence.MIN_STRIKE_MS)return copy(advice=DojoFault.DOUBLE)
        val opening=paired && !answering
        val timing=if(opening)null else gap?.coerceAtMost(60000L)?.toInt()
        val paced=course.timed
        val error=if(timing==null)0 else abs(timing-period)
        val steady=!paced || error<=tolerance
        val nextChain=if(event.center && steady)chain+1 else 0
        val aim=when {
            event.distance<=BladeSpot.RADIUS*.5f->100
            event.center->85
            else->(64-event.range).coerceAtLeast(10)
        }
        val beat=(100-error*200/period).coerceAtLeast(0)
        val award=when {
            course==DojoCourse.FREE -> 0
            // 80 points for aim plus 20 for each extension of the longest centre streak.
            // No timing bonus, and no penalty for taking a break between hands.
            duet -> (if(event.center)aim*4/5 else 40) + if(nextChain>bestChain)20 else 0
            // Two aimed hits contribute 40 points each. Only the interval INSIDE this pair adds 120.
            paired -> (aim*2 + if(answering && timing!=null)beat*6 else 0)/5
            paced && timing!=null -> (aim*2+beat*3)/5
            else->aim
        }
        return copy(hits=hits+1,centers=centers+if(event.center)1 else 0,
            watched=watched+if(event.eye)1 else 0,chain=nextChain,bestChain=maxOf(bestChain,nextChain),
            points=points+award,sources=input.withPrevious(sources),
            nearest=minOf(nearest ?: Int.MAX_VALUE,event.range),totalMm=totalMm+event.range,
            tail=tail.takeLast(11)+event,advice=null,previous=event.at,interval=timing,
            splits=if(answering && timing!=null)splits+timing else splits,
            beforePair=if(opening)this else null)
    }
}
