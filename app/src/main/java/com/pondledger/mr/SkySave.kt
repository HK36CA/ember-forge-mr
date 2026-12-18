package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object SkySave{
    private fun JSONObject.numbers(name:String,size:Int,limit:Int)=List(size){
        (optJSONArray(name)?.optInt(it) ?: 0).coerceIn(0,limit)
    }
    fun write(a:SkyTrip)=JSONObject().apply{
        put("ship",a.ship)
        put("hull",a.hull)
        put("bolts",a.bolts)
        put("port",a.port)
        put("boxes",JSONArray(a.packed))
        put("ink",a.usedInk)
        put("net",a.usedNet)
        put("seed",a.seed.toString())
        put("kit",JSONArray(a.kit))
        put("worked",a.worked)
        put("points",a.score)
        put("seals",a.seals)
        put("storm",a.storm)
        put("routes",a.routes)
        put("hints",a.hints)
        put("launch",JSONArray(a.launch))
    }
    fun read(j:JSONObject?,day:Int):SkyTrip{
        if(j==null || day !in 1..9)return SkyTrip()
        val fleet=SkyFleet.entries.getOrElse(j.optInt("ship")){SkyFleet.SUN}
        val id=j.optInt("port",-1).takeIf{it in 2*(day-1)..2*(day-1)+1} ?: -1
        val boxes=j.numbers("boxes",3,4).mapIndexed{i,n->minOf(n,harbors.getOrNull(id)?.needs?.get(i) ?: 0)}
        val launch=j.numbers("launch",SkyStudy.entries.size,2)
        return SkyTrip(fleet.ordinal,j.optInt("hull",fleet.hull).coerceIn(0,fleet.hull+launch[0]),
            j.optInt("bolts").coerceIn(0,999),id,boxes,j.optBoolean("ink"),j.optBoolean("net"),
            j.optString("seed").toLongOrNull() ?: 1L,j.numbers("kit",ShipKit.entries.size,2),j.optBoolean("worked"),
            j.optInt("points").coerceIn(0,9999),j.optInt("seals").coerceIn(0,9),j.optInt("storm").coerceIn(0,9),
            j.optInt("routes") and 511,j.optInt("hints").coerceIn(0,3),launch)
    }
    fun encode(a:SkyJournal)=JSONObject().apply{
        put("records",JSONArray(a.records))
        put("ranks",JSONArray(a.ranks))
        put("wins",a.wins)
        put("best",a.best)
        put("crowns",a.crowns)
    }
    fun journal(j:JSONObject?):SkyJournal{
        if(j==null)return SkyJournal()
        val result=SkyJournal(j.numbers("records",harbors.size,3),j.numbers("ranks",SkyStudy.entries.size,2),
            j.optInt("wins") and 7,j.optInt("best").coerceIn(0,9999),j.optInt("crowns").coerceAtLeast(0))
        return if(result.available>=0)result else result.copy(ranks=SkyJournal().ranks)
    }
}
