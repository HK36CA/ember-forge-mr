package com.pondledger.mr

import kotlin.math.abs
import com.pondledger.mr.PrismLaw.*

/** Five ternary digits in sword-tip to grip order. A turn changes the inlay, then the wind shifts it. */
internal object PrismCells {
    const val COUNT=243
    private val place=intArrayOf(1,3,9,27,81)
    fun at(code:Int,i:Int)=code/place[i]%3
    fun pack(cells:List<Int>)=cells.indices.sumOf { cells[it]*place[it] }
    fun name(v:Int)=when(v){0->"空";1->"日";else->"月"}
    fun label(code:Int)=(0..4).joinToString(" ") { name(at(code,it)) }

    fun apply(code:Int,lane:Int,law:PrismLaw,wind:Int,spell:Int=0):Int {
        var result=0
        for(i in 0..4) {
            val change=when(spell) {
                1 -> if(i==lane)1 else 0       // Only touch the chosen cell.
                2 -> law.step(lane,i)         // Anchor the whole row against wind.
                3 -> -law.step(lane,i)        // Reverse the phase, keeping the wind direction.
                else -> law.step(lane,i)
            }
            val target=if(spell==2)i else (i+5+wind)%5
            result+=((at(code,i)+change+3)%3)*place[target]
        }
        return result
    }
}

internal enum class PrismLaw(val title:String,val guide:String) {
    POINT("独星","只变落点"),
    RIGHT("并蒂","落点和右一格同进"),
    LEFT("朔流","落点和左一格同进"),
    TAIL("长尾","落点及右边两格同进"),
    PAIR("反照","落点前进，右一格倒退"),
    CROSS("折光","落点与右一格前进，左一格倒退"),
    HALO("涟漪","落点及左右各一格同进"),
    LEAP("飞星","落点及左右隔一格同进"),
    ECHO("镜海","落点和镜像位同进，中央只变一次"),
    FORK("分流","落点前进，左右各一格倒退"),
    ARCS("长虹","落点和右二格前进，左二格倒退");

    fun step(lane:Int,i:Int):Int {
        if(i==lane)return 1
        val d=i-lane
        return when(this) {
            POINT -> 0
            RIGHT -> if(d==1)1 else 0
            LEFT -> if(d== -1)1 else 0
            TAIL -> if(d in 1..2)1 else 0
            PAIR -> if(d==1)-1 else 0
            CROSS -> if(abs(d)==1)d else 0
            HALO -> if(abs(d)==1)1 else 0
            LEAP -> if(abs(d)==2)1 else 0
            ECHO -> if(i==4-lane)1 else 0
            FORK -> if(abs(d)==1)-1 else 0
            ARCS -> if(abs(d)==2)d/2 else 0
        }
    }
}

internal data class PrismRule(val law:PrismLaw,val wind:Int=0) {
    val drift get()=when(wind) {
        0->"不移位"
        1->"随后整排右移一格"
        -1->"随后整排左移一格"
        2->"随后整排右移两格"
        else->"随后整排左移两格"
    }
    fun step(code:Int,lane:Int,spell:Int=0)=PrismCells.apply(code,lane,law,wind,spell)

    /** Bounded breadth-first search. Hints use the current state, even after a special move. */
    fun paths(start:Int):Pair<IntArray,IntArray> {
        val distance=IntArray(PrismCells.COUNT){-1}
        val first=IntArray(PrismCells.COUNT){-1}
        val queue=IntArray(PrismCells.COUNT)
        var head=0
        var tail=1
        queue[0]=start
        distance[start]=0
        while(head<tail){
            val old=queue[head++]
            for(i in 0..4){
                val next=step(old,i)
                if(distance[next]>=0)continue
                distance[next]=distance[old]+1
                first[next]=if(old==start)i else first[old]
                queue[tail++]=next
            }
        }
        return distance to first
    }
}

internal data class PrismPlate(val rule:PrismRule,val start:Int,val target:Int,val par:Int) {
    fun hint(now:Int):Int = rule.paths(now).second[target]
}

/** Narrative progression is authored. Deterministic distance buckets select two solvable
 * boards per chapter. The ID, rules and order below are part of the save format. */
internal object PrismRoute {
    const val CHAPTERS=18
    const val COUNT=CHAPTERS*2
    private data class Chapter(val title:String,val first:PrismRule,val second:PrismRule)
    private val chapters=run {
        listOf(
            Chapter("一线天光",PrismRule(POINT),PrismRule(POINT)),
            Chapter("冰桥双影",PrismRule(RIGHT),PrismRule(LEFT)),
            Chapter("月下流萤",PrismRule(POINT),PrismRule(RIGHT)),
            Chapter("衔尾星芒",PrismRule(RIGHT),PrismRule(TAIL)),
            Chapter("镜面寒潮",PrismRule(PAIR),PrismRule(LEFT)),
            Chapter("星仪守夜",PrismRule(TAIL),PrismRule(CROSS)),
            Chapter("离岸风",PrismRule(POINT,1),PrismRule(POINT,-1)),
            Chapter("双帆竞渡",PrismRule(RIGHT,1),PrismRule(LEFT,-1)),
            Chapter("云港潮汐",PrismRule(HALO,1),PrismRule(HALO,-1)),
            Chapter("浮岛信使",PrismRule(LEAP,1),PrismRule(LEAP,2)),
            Chapter("海市蜃楼",PrismRule(ECHO,-1),PrismRule(ECHO,1)),
            Chapter("天穹航线",PrismRule(TAIL,-1),PrismRule(HALO,2)),
            Chapter("余火逆行",PrismRule(PAIR),PrismRule(PAIR,1)),
            Chapter("双色熔流",PrismRule(CROSS),PrismRule(CROSS,-1)),
            Chapter("分岔焰河",PrismRule(FORK,-1),PrismRule(FORK,1)),
            Chapter("虹桥碎片",PrismRule(ARCS,1),PrismRule(ARCS,-1)),
            Chapter("灰烬王冠",PrismRule(FORK,2),PrismRule(CROSS,-2)),
            Chapter("落日归炉",PrismRule(ARCS,-2),PrismRule(FORK,2))
        )
    }
    val skies=listOf(WorkshopVista.AURORA,WorkshopVista.HARBOR,WorkshopVista.CALDERA)
    fun world(key:Int)=key%CHAPTERS/6
    fun title(key:Int)=chapters[key%CHAPTERS].title
    fun section(key:Int)=key%6+1
    fun advanced(key:Int)=key>=CHAPTERS
    fun label(key:Int)=(if(advanced(key))"大师 · " else "")+title(key)
    fun look(key:Int)=BladeLook(762901L+key*4327L,listOf(5,2,4)[world(key)],4+key%4)
    private val plates=Array(COUNT*2){ id->lazy { make(id/2,id%2) } }
    fun plate(key:Int,part:Int)=plates[key*2+part].value

    private fun make(key:Int,part:Int):PrismPlate {
        val chapter=chapters[key%CHAPTERS]
        val rule=if(part==0)chapter.first else chapter.second
        if(key==0)return if(part==0)PrismPlate(rule,0,9,1)
            else PrismPlate(rule,9,48,3)
        val start=if(key<2 && part==0)0 else (key*89+part*151+17)%PrismCells.COUNT
        val distance=rule.paths(start).first
        val desired=if(advanced(key)) 6+key%3+part else 2+key%6/2+part
        val par=minOf(desired,distance.max())
        val options=distance.indices.filter { distance[it]==par }
        val target=options[(key*117+part*31+7)%options.size]
        return PrismPlate(rule,start,target,par)
    }
}
