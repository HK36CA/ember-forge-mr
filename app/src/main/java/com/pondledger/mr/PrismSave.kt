package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

/** Decode this optional mode on its own. A bad puzzle must never make an old contract unreadable. */
internal object PrismSave {
    fun write(book:PrismBook)=JSONObject().apply {
        put("medals",JSONArray(book.medals))
        put("ranks",JSONArray(book.ranks))
        book.equipped?.let { put("worn",it.name) }
        put("last",book.last)
        put("runs",JSONArray().apply {
            book.attempts.values.forEach { run -> put(JSONObject().apply {
                put("id",run.key);put("lead",run.lead);put("steps",run.moves);put("help",run.hints)
            }) }
        })
    }
    fun read(data:JSONObject?):PrismBook {
        if(data==null)return PrismBook()
        fun values(key:String,n:Int)=List(n){ i->(data.optJSONArray(key)?.optInt(i) ?: 0).coerceIn(0,3) }
        val base=PrismBook(medals=values("medals",PrismRoute.COUNT))
        val ranks=values("ranks",PrismSkill.entries.size).mapIndexed { i,r ->
            if(base.ready(PrismSkill.entries[i]))r else 0
        }
        val learned=base.copy(ranks=ranks).takeIf{it.dust>=0} ?: base
        val worn=PrismSkill.entries.find { it.name==data.optString("worn") }
        val runs=mutableMapOf<Int,PrismRun>()
        val items=data.optJSONArray("runs") ?: JSONArray()
        for(i in 0 until minOf(items.length(),PrismRoute.COUNT)){
            val o=items.optJSONObject(i) ?: continue
            val k=o.optInt("id",-1)
            if(!base.unlocked(k))continue
            val p=PrismRun(k,o.optString("lead",""),o.optString("steps",""),o.optBoolean("help"))
            if(!valid(p))continue
            runs[k]=p
        }
        val last=data.optInt("last").takeIf(base::unlocked) ?: 0
        return learned.equip(worn).copy(attempts=runs,last=last)
    }
    private fun valid(run:PrismRun):Boolean {
        fun permitted(s:String,part:Int):Boolean {
            val plate=PrismRoute.plate(run.key,part)
            if(s.length>plate.par+6 || s.any { it !in 'A'..'T' })return false
            val used=IntArray(4)
            var code=plate.start
            for(ch in s){
                if(code==plate.target)return false
                val step=ch-'A'
                val skill=step/5
                if(skill>0 && ++used[skill]>3)return false
                if(skill==2 && plate.rule.wind==0)return false
                code=plate.rule.step(code,step%5,skill)
            }
            return if(part==0 && run.part==1)code==plate.target else part==0 || code!=plate.target
        }
        return (run.part==0 || permitted(run.lead,0)) && permitted(run.moves,run.part)
    }
    fun seal(data:JSONObject):PrismSeal {
        val skill=PrismSkill.entries.find{!it.technique && it.name==data.optString("seal")}
        val grade=data.optInt("sealRank")
        return if(skill==null || grade !in 1..3)PrismSeal() else PrismSeal(skill,grade)
    }
}
