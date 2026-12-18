package com.pondledger.mr

import kotlin.random.Random

enum class Engine(val title:String,val detail:String,val need:Int){
    ROBIN("朱雀号","每站多 1 次倒车，抵达四站后开启下一辆。",0),
    PINE("苍松号","车体上限 +3，满车体出发。",4),
    AURORA("极光号","险路多赚 3 齿轮，每站一次免费停表。",8)
}

enum class RailLesson(val title:String){
    BODY("加固"),KIT("备料"),BRAKE("倒车"),DELAY("宽限"),GUIDE("领航"),WIND("护风"),CARE("保养"),TRADE("议价");
    fun desc(n:Int)=when(this){
        BODY->"初始车体和上限 +$n"
        KIT->"出发时多带 ${2*n} 齿轮"
        BRAKE->"每站倒车 +$n 次"
        DELAY->"前 ${4*n} 站各多 1 步"
        GUIDE->"每站导航 +$n 次"
        WIND->"每第 4 站获得 $n 层护盾"
        CARE->"每第 4 站过关修复 $n 点车体"
        TRADE->"维修价格降低 $n 齿轮"
    }
}

enum class ClockKit(val title:String,val cost:Int){
    BOILER("锅炉",6),SHIELD("挡风罩",7),BRAKE("逆转轴",5),SIGNAL("信号灯",4),
    ORBIT("陀飞轮",5),DYNAMO("发电机",6),STOCK("行李箱",4),REPAIR("修理臂",6),
    TRADE("货运仓",5),STORM("引雷针",5),RUSH("快件箱",4),PRECISION("校准器",6);
    fun detail(n:Int)=when(this){
        BOILER->"车体上限 +${2*n}，升级时修复 2 点"
        SHIELD->"每站开始获得 $n 层护盾"
        BRAKE->"每站倒车多 $n 次"
        SIGNAL->"每站导航多 $n 次"
        ORBIT->"每站停表多 $n 次"
        DYNAMO->"每站收齐前三枚星后补 $n 次倒车"
        STOCK->"每站收入额外 +$n 齿轮"
        REPAIR->"每站无损抵达修复 $n 点车体"
        TRADE->"险路多赚 ${2*n} 齿轮"
        STORM->"消耗一层护盾可回收 $n 齿轮"
        RUSH->"提前抵达多赚 ${2*n} 齿轮"
        PRECISION->"每站有 $n 步额外宽限"
    }
}

enum class RailPhase { MAP, TRACK, DEPOT, CROWN, LOST }
enum class RailRule(val title:String,val line:String){
    RIGHT("顺风","顺时针走 1 格或 3 格，倒车退 2 格"),
    BACK("逆风","逆时针走 1 格或 3 格，倒车退 2 格"),
    PULSE("摆钟","顺时针长跳在 3 格和 2 格之间交替"),
    BELL("钟楼","顺时针走 1 格或 3 格，风暴反向走 2 格")
}

data class RailMap(val rule:RailRule,val marks:Int,val danger:Int,val budget:Int,val station:String){
    val total get()=Integer.bitCount(marks)
    companion object {
        val towns=listOf("风铃站","织云桥","白鸥湾","晨钟楼","落霞坡","琉璃港","星垂谷","暮钟楼","极光原","北辰桥","梦海岸","天文钟")
        fun build(seed:Long,stop:Int,side:Int):RailMap {
            val dice=Random(seed xor (stop*-7046029254386353131L) xor (side.toLong() shl 41))
            val risk=side==1
            val rule=when{
                stop%4==0->RailRule.BELL
                stop==1 && !risk->RailRule.RIGHT
                else->RailRule.entries[dice.nextInt(3)]
            }
            val n=minOf(6,3+(stop-1)/4+side)
            val tiles=(1..7).shuffled(dice)
            fun mask(cells:List<Int>)=cells.fold(0){sum,i->sum or (1 shl i)}
            val wind=if(stop==1 && !risk)0 else minOf(4,1+side+(if(stop%4==0)1 else 0)+(stop-1)/12)
            return RailMap(rule,mask(tiles.take(n)),mask((0..7).shuffled(dice).take(wind)),
                maxOf(6,10-side*2-minOf(3,(stop-1)/12)),towns[(stop-1)%12])
        }
    }
}
internal fun Int.railBit(i:Int)=this and (1 shl i)!=0
private fun rotateRail(mask:Int,by:Int):Int {
    val step=by and 7
    return ((mask shl step) or (mask ushr (8-step))) and 255
}
data class RailBoard(val lane:Int=0,val stars:Int=0,val storm:Int=0,val steps:Int=0,val damage:Int=0,
    val reverse:Int=0,val shield:Int=0,val freeze:Int=0,val scans:Int=0,val suggested:Int= -1,
    val stopped:Boolean=false,val previous:Int= -1,val salvage:Int=0)

data class RailTrip(val seed:Long,val engine:Engine,val skills:List<Int>,
    val stop:Int=1,val phase:RailPhase=RailPhase.MAP,val side:Int= -1,
    val kit:List<Int> = List(ClockKit.entries.size){0},val body:Int=6,val gears:Int=0,
    val board:RailBoard=RailBoard(),val tally:Int=0,val reward:Int=0,val rating:Int=0,val note:String=""){
    fun level(k:ClockKit)=kit[k.ordinal]
    fun study(k:RailLesson)=skills[k.ordinal]
    val maxBody get()=6+study(RailLesson.BODY)+2*level(ClockKit.BOILER)+if(engine==Engine.PINE)3 else 0
    val map:RailMap by lazy{RailMap.build(seed,stop,side.coerceAtLeast(0))}
    val allowance get()=map.budget+level(ClockKit.PRECISION)+if(stop<=4*study(RailLesson.DELAY))1 else 0
    val onTrack get()=phase==RailPhase.TRACK
    val reverseSign get()=if(map.rule==RailRule.BACK)-1 else 1
    val drift get()=if(map.rule==RailRule.BELL)-2 else 1
    val canStop get()=onTrack && board.freeze>0 && !board.stopped
    val repairCost get()=5-study(RailLesson.TRADE)
    val win get()=phase==RailPhase.CROWN || phase==RailPhase.DEPOT
    val title get()=RailMap.towns[(stop-1)%12]
    fun change(k:ClockKit)=k.cost+level(k)*3
    fun prepare(which:Int):RailTrip{
        if(phase!=RailPhase.MAP || which !in 0..1)return this
        val line=RailMap.build(seed,stop,which)
        val b=RailBoard(stars=line.marks,storm=line.danger,
            reverse=1+level(ClockKit.BRAKE)+study(RailLesson.BRAKE)+if(engine==Engine.ROBIN)1 else 0,
            shield=level(ClockKit.SHIELD)+if(stop%4==0)study(RailLesson.WIND) else 0,
            freeze=level(ClockKit.ORBIT)+if(engine==Engine.AURORA)1 else 0,
            scans=1+level(ClockKit.SIGNAL)+study(RailLesson.GUIDE))
        return copy(side=which,phase=RailPhase.TRACK,board=b,note="收齐每座金星信标，避开红色风暴。")
    }
    fun jumps(b:RailBoard=board):List<Int>{
        val stride=if(map.rule==RailRule.PULSE && b.steps%2==1)2 else 3
        val choices=if(b.reverse>0)listOf(1,stride,-2) else listOf(1,stride)
        return choices.map{(b.lane+reverseSign*it) and 7}
    }
    fun cost(i:Int,b:RailBoard=board)=(if(b.storm.railBit(i) && b.shield==0)1 else 0)+(if(b.steps>=allowance)1 else 0)
    private fun step(b:RailBoard,i:Int):RailBoard{
        val back=(b.lane-2*reverseSign) and 7
        val charge=b.stars.railBit(i) && map.total-Integer.bitCount(b.stars)==2
        val deflect=b.storm.railBit(i) && b.shield>0
        return b.copy(lane=i,stars=b.stars and (1 shl i).inv(),storm=if(b.stopped)b.storm else rotateRail(b.storm,drift),
            steps=b.steps+1,damage=b.damage+cost(i,b),shield=b.shield-if(deflect)1 else 0,
            reverse=b.reverse-(if(i==back)1 else 0)+if(charge)level(ClockKit.DYNAMO) else 0,
            stopped=false,suggested= -1,previous=b.lane,salvage=b.salvage+if(deflect)level(ClockKit.STORM) else 0)
    }
    fun move(lane:Int):RailTrip{
        if(!onTrack || lane !in jumps())return this
        val b=step(board,lane)
        val hp=maxOf(0,body-cost(lane))
        val msg=when{
            hp==0->"车体耗尽，列车在${title}停靠。"
            hp<body->"车体 −${body-hp}"+if(b.stars!=board.stars)" · 收集信标" else ""
            b.shield<board.shield->"护盾抵消风暴"
            b.stars!=board.stars->"已收集信标"
            else->"转轨完成"
        }
        val next=copy(board=b,body=hp,note=msg)
        if(hp==0)return next.copy(phase=RailPhase.LOST)
        if(b.stars!=0)return next
        val earned=1+(if(b.damage==0)1 else 0)+(if(b.steps<=map.budget)1 else 0)
        val cargo=5+earned+level(ClockKit.STOCK)+b.salvage+
            (if(side==1)4+2*level(ClockKit.TRADE)+(if(engine==Engine.AURORA)3 else 0) else 0)+
            (if(b.steps<map.budget)2*level(ClockKit.RUSH) else 0)
        val repair=(if(b.damage==0)level(ClockKit.REPAIR) else 0)+(if(stop%4==0)study(RailLesson.CARE) else 0)
        return next.copy(phase=if(stop==12)RailPhase.CROWN else RailPhase.DEPOT,
            body=minOf(maxBody,hp+repair),gears=gears+cargo,reward=cargo,tally=tally+earned,rating=earned,
            note="${b.steps} 步 · 损伤 ${b.damage} · 车体修复 ${minOf(maxBody-hp,repair)}")
    }
    fun halt():RailTrip=if(!canStop)this else copy(board=board.copy(stopped=true,freeze=board.freeze-1,suggested= -1),
        note="本步风暴不会移动，当前红位仍有损伤。")
    fun repair():RailTrip=if(!win || body>=maxBody || gears<repairCost)this else
        copy(body=minOf(maxBody,body+3),gears=gears-repairCost)
    fun buy(k:ClockKit):RailTrip{
        val due=change(k)
        if(!win || level(k)>=3 || gears<due)return this
        return copy(kit=kit.toMutableList().apply{this[k.ordinal]++},gears=gears-due,
            body=if(k==ClockKit.BOILER)body+2 else body)
    }
    fun depart()=if(!win || stop>=9999)this else copy(phase=RailPhase.MAP,side= -1,stop=stop+1,board=RailBoard(),rating=0,reward=0,note="")
    /** Bounded lookahead, scoring remaining signals before cosmetic detours. No time passes while choosing. */
    fun scan():RailTrip{
        if(!onTrack || board.scans<=0 || board.suggested>=0)return this
        fun estimate(b:RailBoard,depth:Int):Int {
            if(b.stars==0 || depth==0)return 14*b.damage+Integer.bitCount(b.stars)*6
            return 1+jumps(b).minOf{estimate(step(b,it),depth-1)}
        }
        val best=jumps().minBy{estimate(step(board,it),5)}
        return copy(board=board.copy(scans=board.scans-1,suggested=best),note="紫环建议 · 第 ${best+1} 格")
    }
}
