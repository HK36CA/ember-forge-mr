package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object VentureSave {
    fun encode(p:ForgePath)=JSONObject().apply {
        put("risk",p.level);put("seed",p.seed.toString());put("plans",JSONArray(p.plans))
        put("credits",p.credits);put("reroll",p.redraws);put("later",p.deferred);put("spent",p.used)
        put("changes",p.changes);put("road",p.road);put("offered",p.offerings);put("proof",p.proven)
        put("seals",p.seals);put("legacy",p.legacy);p.ending?.let { put("end",it.name) }
        put("recall",p.recall);put("help",p.guided)
    }
    fun read(o:JSONObject?):ForgePath {
        if(o==null) return ForgePath()
        val ids=o.optJSONArray("plans")
        val plans=mutableListOf<Int>()
        if(ids!=null) for(i in 0 until ids.length().coerceAtMost(64)) {
            val perk=ForgePlan.entries.getOrNull(ids.optInt(i,-1)) ?: continue
            if(plans.count { it==perk.ordinal }<perk.cap) plans.add(perk.ordinal)
        }
        return ForgePath(o.optInt("risk").coerceIn(0,2),o.optString("seed").toLongOrNull() ?: 0L,plans,
            o.optInt("credits").coerceAtLeast(0),o.optInt("reroll").coerceIn(0,2),o.optBoolean("later"),
            o.optInt("spent") and 31,o.optInt("changes").coerceIn(0,3),o.optInt("road").coerceIn(0,2),
            o.optInt("offered") and 7,o.optBoolean("proof"),o.optInt("seals") and 15,o.optInt("legacy") and 7,
            VoyageEnd.entries.firstOrNull { it.name==o.optString("end") },o.optInt("recall",-1).coerceIn(-1,6),o.optBoolean("help"))
    }
    fun log(record:ExpeditionLog)=JSONObject().apply {
        put("ends",record.endings);put("furthest",record.bestDay);put("pass",record.bestSeals)
        put("won",record.completed);put("rank",record.bestLevel);put("total",record.upgrades)
    }
    fun history(o:JSONObject?):ExpeditionLog=if(o==null)ExpeditionLog() else
        ExpeditionLog(o.optInt("ends") and 7,o.optInt("furthest").coerceIn(0,12),o.optInt("pass").coerceIn(0,4),
            o.optInt("won").coerceAtLeast(0),o.optInt("rank",-1).coerceIn(-1,2),o.optInt("total").coerceAtLeast(0))
}
