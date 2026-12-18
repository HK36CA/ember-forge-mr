package com.pondledger.mr

import kotlin.math.abs

internal object CatchLine {
    const val SPACE=.164f
    val sockets=List(3){ i->Point((i-1)*SPACE,AnvilDeck.Y+.075f,anvilTarget.z) }
    fun lane(head:Point?,last:Int):Int{
        if(head==null || !head.valid() || abs(head.x)>.342f ||
            abs(head.z-anvilTarget.z)>.292f || head.y-AnvilDeck.Y !in -.035f.. .43f)return -1
        if(last in 0..2 && abs(head.x-sockets[last].x)<SPACE*.5f+.012f)return last
        return if(head.x< -SPACE*.5f)0 else if(head.x>SPACE*.5f)2 else 1
    }
    fun title(i:Int)=when(i){0->"左";1->"中";2->"右";else->"未就位"}
    fun falling(lane:Int,shift:Int,fraction:Float):Point {
        val t=fraction.coerceIn(0f,1f)
        val u=(t/.76f).coerceAtMost(1f)
        val k=u*u*(3-2*u)
        val a=sockets[(lane+shift)%3]
        val b=sockets[lane]
        // A short braking arc over a shared rail allows a clean final approach.
        return Point(a.x+(b.x-a.x)*k,b.y+.371f*(1f-t*t),b.z-(if(shift==0)0f else .068f*(1-k)))
    }
}

internal data class SparkScore(val hits:Int,val misses:Int,val sour:Int,val snacks:Int,val chain:Int,val peak:Int,val points:Int)
data class SparkTrip(val course:Int,val moves:String="",val pace:Int=0){
    internal val notes get()=SparkCourses.notes(course)
    internal val total get()=SparkCourses.waves(course)
    internal val done get()=moves.length>=total
    internal val interval get()=SparkCourses.interval(course)+pace.coerceIn(0,6)*20L
    internal val score by lazy {
        var hits=0; var missed=0; var ash=0; var snacks=0;var chain=0;var high=0;var points=0
        val plan=notes
        moves.forEachIndexed { i,c->
            val wave=plan[i]
            val lane=c-'1'
            when(wave.kind(lane)){
                wave.meal->{
                    hits++;chain++
                    high=maxOf(high,chain)
                    points+=100+5*minOf(chain-1,8)
                }
                Cinder.ASH->{ash++;chain=0;points=(points-50).coerceAtLeast(0)}
                null->{missed++;chain=0}
                else->{snacks++;chain=0;points+=30}
            }
        }
        SparkScore(hits,missed,ash,snacks,chain,high,points)
    }
    internal val grade get()=when {
        !done->0
        score.hits*100>=total*90 && score.sour==0->3
        score.hits*100>=total*70->2
        score.hits*2>=total->1
        else->0
    }
    internal fun take(lane:Int)=if(done || lane !in -1..2)this else copy(moves=moves+('1'+lane))
    internal fun valid()=course in 0 until SparkCourses.COUNT && pace in 0..6 && !done && moves.all{ it in '0'..'3' }
}

internal data class CatchReceipt(val trip:SparkTrip,val fruit:Int,val stars:Int,val record:Boolean)
internal fun SpiritBook.reward(trip:SparkTrip):Pair<SpiritBook,CatchReceipt>?{
    if(!trip.done || !unlocked(trip.course))return null
    val id=trip.course
    val gain=(trip.grade-medals[id]).coerceAtLeast(0)
    val record=records[id]<trip.score.points
    val collected=trip.score.hits+trip.score.snacks
    val fruit=collected/4 + gain*3 + if(trip.score.hits==trip.total)2 else 0
    val next=copy(medals=medals.toMutableList().apply { this[id]=maxOf(this[id],trip.grade) },
        records=records.toMutableList().apply { this[id]=maxOf(this[id],trip.score.points) },
        gathered=gathered+collected,longest=maxOf(longest,trip.score.peak),trips=trips+1,
        last=id,resting=null).add(fruit)
    return next to CatchReceipt(trip,fruit,gain,record)
}

internal data class CatchView(val wave:SparkWave,val fraction:Float,val lane:Int,
    val previous:Int,val result:Int,val pulse:Float,val ready:Boolean)
