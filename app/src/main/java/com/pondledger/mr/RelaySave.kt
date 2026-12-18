package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object RelaySave{
    fun write(b:RelayBook)=JSONObject().apply{
        put("coal",b.coal)
        put("trials",b.trials)
        put("crests",b.crests)
        put("success",b.successes)
        put("rounds",b.rounds)
        put("bank",b.banked)
        put("hard",b.hardest)
        put("levels",JSONArray(b.skills))
    }
    fun book(j:JSONObject?):RelayBook{
        if(j==null)return RelayBook()
        fun amount(key:String)=j.optInt(key).coerceIn(0,999999)
        val levels=j.optJSONArray("levels")
        return RelayBook(amount("coal"),j.optInt("trials") and 0xffffff,j.optInt("crests") and 0x7ffe,
            amount("success"),amount("rounds"),amount("bank"),amount("hard"),
            List(RelayStudy.entries.size){(levels?.optInt(it) ?:0).coerceIn(0,3)})
    }
    fun write(r:RelayRun)=JSONObject().apply{
        put("target",r.target)
        put("wins",JSONArray(r.wins))
        put("pending",r.pending)
        put("gift",r.gift)
        put("center",r.centered)
        put("changes",r.changes)
        put("report",r.report)
        put("imprint",r.imprint)
        put("matching",r.matching)
    }
    fun run(j:JSONObject?):RelayRun{
        if(j==null)return RelayRun()
        val a=j.optJSONArray("wins") ?:return RelayRun()
        if(a.length()>2)return RelayRun()
        val wins=List(a.length()){a.optInt(it,-1)}
        if(wins.any{it !in RelayTrial.entries.indices})return RelayRun()
        val amount=j.optInt("pending")
        val base=wins.sumOf{RelayTrial.entries[it].price}+if(wins.size==2)1 else 0
        if(amount !in base..(base+3*wins.count{it>=16}))return RelayRun()
        val target=j.optInt("target",-1)
        if(target !in -1 until RelayTrial.entries.size)return RelayRun()
        val gift=j.optInt("gift",-1).takeIf{it in Guardian.entries.indices} ?: -1
        val mark=j.optInt("imprint",-2).takeIf{gift>=0 && it in -1..3} ?: -2
        return RelayRun(target,wins,amount,gift,if(gift<0)j.optInt("center").coerceIn(0,5) else 0,
            j.optInt("changes").coerceIn(0,4),j.optString("report","").take(128),mark,mark>= -1 && j.optBoolean("matching",false))
    }
}
