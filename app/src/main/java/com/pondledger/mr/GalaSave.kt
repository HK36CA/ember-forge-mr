package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object GalaSave {
    private fun JSONObject.ranks()=List(GalaStudy.entries.size){i->(optJSONArray("ranks")?.optInt(i) ?: 0).coerceIn(0,3)}
    fun write(b:GalaBook)=JSONObject().apply{
        put("stars",JSONArray(b.stars))
        put("ranks",JSONArray(b.ranks))
        put("learned",b.learned)
        put("wins",b.podiums)
    }
    fun book(o:JSONObject?):GalaBook{
        if(o==null)return GalaBook()
        val b=GalaBook(List(54){i->(o.optJSONArray("stars")?.optInt(i) ?: 0).coerceIn(0,3)},
            o.ranks(),o.optInt("learned") and 0x3fffffff,o.optInt("wins").coerceIn(0,999999))
        return if(b.credits>=0)b else b.copy(ranks=List(GalaStudy.entries.size){0})
    }
    fun write(g:Gala)=JSONObject().apply{
        put("seed",g.seed.toString())
        put("division",g.division.ordinal)
        put("school",g.school.ordinal)
        put("deck",JSONArray(g.deck))
        put("ranks",JSONArray(g.ranks))
        put("redraws",g.redraws)
        put("sent",g.sent)
        put("fulfilled",g.fulfilled)
        put("fine",g.fine)
        put("wins",JSONArray(g.wins))
    }
    fun read(o:JSONObject,day:Int,phase:Phase):Gala{
        require(day in 1..18)
        val draft=o.getJSONArray("deck")
        val min=if(phase==Phase.MATERIAL || phase==Phase.GIFT)day-1 else day
        require(draft.length() in min..day)
        val cards=List(draft.length()){draft.getInt(it)}
        require(cards.distinct().size==cards.size && cards.all{it in GalaCard.entries.indices})
        val wins=o.getJSONArray("wins")
        require(wins.length()==if(phase==Phase.WON)18 else day-1)
        val ranks=o.ranks()
        return Gala(o.getString("seed").toLong(),Division.entries[o.getInt("division")],Judge.entries[o.getInt("school")],
            cards,ranks,o.optInt("redraws").coerceIn(0,2+ranks[GalaStudy.DRAW.ordinal]),
            o.optInt("sent").coerceIn(0,3),o.optBoolean("fulfilled"),o.optBoolean("fine"),
            List(wins.length()){wins.getInt(it).coerceIn(1,3)})
    }
}
