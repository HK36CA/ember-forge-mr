package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object VerseSave{
    private fun JSONObject.n(key:String,max:Int=999999)=optInt(key).coerceIn(0,max)
    private fun JSONObject.ranks(key:String,size:Int):List<Int>{
        val row=optJSONArray(key)
        return List(size){(row?.optInt(it) ?:0).coerceIn(0,3)}
    }
    fun write(s:Stanza)=JSONObject().apply{
        put("seed",s.seed.toString())
        put("grades",JSONArray(s.levels))
        put("slots",JSONArray(s.moves.map{it.ordinal}))
        put("on",s.enabled)
        put("credit",s.credits)
        put("page",s.page)
        put("swap",s.swaps)
        put("paid",s.passed)
        put("beat",s.beat)
        put("talents",s.imprint)
        put("done",s.written)
        put("strict",s.strict)
    }
    fun read(o:JSONObject?):Stanza?{
        o ?: return null
        val seed=o.optString("seed").toLongOrNull() ?:return null
        val levels=o.ranks("grades",VerseMove.entries.size)
        val slots=o.optJSONArray("slots") ?:return null
        val moves=List(3){i->VerseMove.entries.getOrNull(slots.optInt(i,-1)) ?:return null}
        if(moves.distinct().size!=3 || moves.any{levels[it.ordinal]==0})return null
        val room=levels.sumOf{3-it}
        return Stanza(seed,levels,moves,o.optBoolean("on",true),o.n("credit",room),o.n("page"),o.n("swap",4),
            o.n("paid"),o.n("beat",3),o.n("talents",0xffffff),o.n("done"),o.optBoolean("strict"))
    }
    fun write(b:VerseBook)=JSONObject().apply{
        put("ink",b.ink)
        put("ranks",JSONArray(b.learned))
        put("seen",b.seen)
        put("done",b.complete)
        put("tests",b.tests)
        put("quick",b.quick)
        put("moves",b.discovered)
        put("strict",b.strict)
    }
    fun book(o:JSONObject?)=if(o==null)VerseBook() else VerseBook(
        o.n("ink"),o.ranks("ranks",VerseStudy.entries.size),o.n("seen",4095),
        o.n("done"),o.n("tests"),o.n("quick"),o.n("moves",0xffffff),o.n("strict"))
}
