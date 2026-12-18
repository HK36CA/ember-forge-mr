package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

/** Never trust a saved connectivity flag or award points when replaying a saved move list. */
internal object CircuitSave{
    fun write(book:CircuitBook)=JSONObject().apply{
        put("stars",JSONArray(book.medals))
        put("skills",JSONArray(book.levels))
        put("worn",book.equipped)
        put("clears",book.clears)
        put("perfect",book.perfect)
        book.run?.let{r->put("board",JSONObject().apply{
            put("level",r.id)
            put("path",r.log)
            put("undo",r.undo)
            put("hints",r.hints)
            put("aligned",r.aligned)
            put("suggest",r.suggested)
            put("reversed",r.reverse)
        })}
    }
    fun read(j:JSONObject?):CircuitBook{
        j ?:return CircuitBook()
        val m=j.optJSONArray("stars")
        val s=j.optJSONArray("skills")
        val book=CircuitBook(List(36){(m?.optInt(it) ?:0).coerceIn(0,3)},
            List(CircuitArt.entries.size){(s?.optInt(it) ?:0).coerceIn(0,3)},j.optInt("worn",-1),
            clears=j.optInt("clears").coerceIn(0,999999),perfect=j.optInt("perfect") and 63)
        val safe=if(book.free<0)book.copy(levels=CircuitBook().levels,equipped= -1)
            else book.copy(equipped=book.chosen?.ordinal ?: -1)
        val b=j.optJSONObject("board") ?:return safe
        val id=b.optInt("level",-1)
        if(!safe.open(id))return safe
        val graph=StarCircuit.levels[id]
        val log=b.optString("path","")
        if(log.length>512 || log.any{(it !in 'A'..'P' && it !in 'a'..'p') || it.uppercaseChar()-'A' !in graph.editable})return safe
        val r=CircuitRun(id,log,b.optInt("undo").coerceIn(0,safe.rewinds),b.optInt("hints").coerceIn(0,520),
            b.optInt("aligned").coerceIn(0,safe.rank(CircuitArt.MEND)),reverse=b.optBoolean("reversed"))
        if(r.done && safe.medals[id]==0)return safe
        val hint=b.optInt("suggest",-1).takeIf{
            !r.done && r.hints>0 && it in graph.editable && graph.correction(r.turns,it)!=0
        } ?: -1
        return safe.copy(run=r.copy(suggested=hint))
    }
}
