package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object BloomSave{
    fun write(b:BloomGarden)=JSONObject().apply{
        put("pots",JSONArray(b.plots.map{if(it.id<0)0 else (it.id+1)*8+it.steps}))
        put("bag",JSONArray(b.bag))
        put("known",b.known)
        put("dew",b.dew)
        put("dust",b.pollen)
        put("school",JSONArray(b.skills))
        put("jobs",JSONArray(b.orders))
        put("picked",b.picked)
        put("pairs",b.joined)
        put("scent",b.scent)
        put("used",b.used)
    }
    fun read(j:JSONObject?):BloomGarden{
        j ?:return BloomGarden()
        fun n(k:String)=j.optInt(k).coerceIn(0,999999)
        fun row(name:String,size:Int,cap:Int):List<Int>{
            val a=j.optJSONArray(name)
            return List(size){(a?.optInt(it) ?:0).coerceIn(0,cap)}
        }
        val ranks=row("school",BloomSkill.entries.size,3)
        val slots=6+ranks[BloomSkill.TRELLIS.ordinal]
        val pots=j.optJSONArray("pots")
        val grid=List(9){i->
            val item=pots?.optInt(i) ?:0
            val k=Bloom.entries.getOrNull(item/8-1)
            if(i>=slots || k==null)BloomPot() else BloomPot(k.ordinal,(item%8).coerceIn(0,k.turns))
        }
        return BloomGarden(grid,row("bag",12,999999),15 or (j.optInt("known") and 4095),
            j.optInt("dew",9).coerceIn(0,999999),n("dust"),ranks,row("jobs",24,3),n("picked"),n("pairs"),
            j.optInt("scent",-1).takeIf{it in Perfume.entries.indices} ?: -1,n("used"))
    }
}
