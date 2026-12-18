package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object CoreSave {
    fun write(set:CoreSet)=JSONObject().apply {
        put("tool",set.hammer)
        put("choices",JSONArray(set.choices))
        put("power",JSONArray(set.power))
    }
    fun active(j:JSONObject?):CoreSet {
        if(j==null)return CoreSet()
        val keys=j.optJSONArray("choices")
        val power=j.optJSONArray("power")
        return CoreSet(j.optInt("tool",-1),List(3){keys?.optInt(it,-1) ?: -1},
            List(3){power?.optInt(it) ?: 0}).validated()
    }
    fun vows(j:JSONObject):ForgeOath{
        if(j.optInt("days") !in listOf(7,24))return ForgeOath()
        val flags=j.optInt("oath") and OathRule.ALL
        return if(flags==0)ForgeOath() else ForgeOath(flags,j.optInt("ores") and 7)
    }
    fun encode(b:HammerBench)=JSONObject().apply {
        put("ranks",JSONArray(b.ranks))
        put("training",JSONArray(b.training))
        put("slots",JSONObject().apply {
            for((i,v) in b.slots)put(i.toString(),JSONArray(v))
        })
        put("seven",b.record7)
        put("long",b.record24)
        put("wins",b.trials)
        put("secured",b.secured)
        put("art",b.artId)
        put("uses",b.artsUsed)
    }
    fun read(j:JSONObject?):HammerBench {
        if(j==null)return HammerBench()
        val ranks=j.optJSONArray("ranks")
        val training=j.optJSONArray("training")
        val board=j.optJSONObject("slots")
        var b=HammerBench(
            ranks=List(HammerCore.entries.size){(ranks?.optInt(it) ?: 0).coerceIn(0,4)},
            training=List(HammerCraft.all.size){(training?.optInt(it) ?: 0).coerceIn(0,999999)},
            record7=j.optInt("seven").coerceIn(0,15),record24=j.optInt("long").coerceIn(0,15),
            trials=j.optInt("wins").coerceIn(0,999999),secured=j.optInt("secured") and OathRule.ALL,
            artId=j.optInt("art",-1),artsUsed=j.optInt("uses") and ((1 shl HammerArt.entries.size)-1))
        for(i in b.training.indices){
            val cell=board?.optJSONArray(i.toString()) ?: continue
            for(slot in 0 until b.unlocked(i)){
                val c=HammerCore.entries.getOrNull(cell.optInt(slot,-1)) ?: continue
                if(c.socket==slot)b=b.set(i,c)
            }
        }
        return b.copy(artId=b.chosenArt?.ordinal ?: -1)
    }
}
