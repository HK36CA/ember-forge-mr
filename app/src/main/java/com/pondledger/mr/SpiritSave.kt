package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object SpiritSave{
    fun encode(b:SpiritBook)=JSONObject().apply {
        put("fruit",b.fruit)
        put("ranks",JSONArray(b.ranks))
        put("pet",b.pet)
        put("medals",JSONArray(b.medals));put("records",JSONArray(b.records))
        put("trips",b.trips);put("collected",b.gathered);put("chain",b.longest);put("last",b.last)
        b.resting?.let { put("tour",it.course);put("pace",it.pace);put("moves",it.moves) }
    }
    fun bond(j:JSONObject):HearthBond{
        val kind=j.optInt("familiar",-1)
        val rank=j.optInt("rank")
        return if(kind in Hearthling.entries.indices && rank in 1..6)HearthBond(kind,rank) else HearthBond()
    }
    fun read(j:JSONObject?):SpiritBook{
        if(j==null)return SpiritBook()
        fun values(id:String,n:Int,top:Int):List<Int>{
            val a=j.optJSONArray(id)
            return List(n){(a?.optInt(it) ?: 0).coerceIn(0,top)}
        }
        val b=SpiritBook(fruit=j.optInt("fruit",2).coerceIn(0,999999),
            ranks=values("ranks",Hearthling.entries.size,6),
            medals=values("medals",SparkCourses.COUNT,3),
            records=values("records",SparkCourses.COUNT,10000),
            trips=j.optInt("trips").coerceAtLeast(0),gathered=j.optInt("collected").coerceAtLeast(0),
            longest=j.optInt("chain").coerceIn(0,30),last=j.optInt("last").coerceIn(0,SparkCourses.COUNT-1))
            .bring(j.optInt("pet",-1))
        val trip=SparkTrip(j.optInt("tour",-1),j.optString("moves",""),j.optInt("pace"))
        return if(trip.valid() && b.unlocked(trip.course)) b.copy(resting=trip) else b
    }
}
