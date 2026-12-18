package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object MineralSave{
    fun write(m:MineralBook)=JSONObject().apply{
        put("ranks",JSONArray(m.ranks))
        put("rack",JSONArray(m.rack))
        put("stars",JSONArray(m.medals))
        put("steps",JSONArray(m.steps))
        put("route",m.route)
        put("sand",m.sand)
        put("refined",m.refined)
        put("report",m.report)
    }
    fun book(j:JSONObject?):MineralBook{
        j ?:return MineralBook()
        fun value(key:String,i:Int,fallback:Int=0)=j.optJSONArray(key)?.optInt(i,fallback) ?: fallback
        val ranks=List(12){i->value("ranks",i).coerceIn(if(i%4==0)1 else 0,3)}
        val rack=List(3){i->value("rack",i,-1).takeIf{it in ranks.indices && it/4==i && ranks[it]>0} ?: -1}
        return MineralBook(ranks,rack,List(12){value("stars",it).coerceIn(0,3)},
            MineTrail.entries.map{value("steps",it.ordinal).coerceIn(0,it.path.size)},
            j.optInt("route").coerceIn(0,MineTrail.entries.lastIndex),j.optInt("sand").coerceIn(0,999999),
            j.optInt("refined").coerceIn(0,999999),j.optString("report").take(128))
    }
    fun put(j:JSONObject,s:VeinSample){
        if(s.type!=null){
            j.put("rock",s.id)
            j.put("rockRank",s.level)
        }
    }
    fun sample(j:JSONObject,slot:Int)=VeinSample.restore(j.optInt("rock",-1),j.optInt("rockRank"),slot)
}
