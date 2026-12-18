package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object SpireSave{
    fun write(b:SpireBook)=JSONObject().apply{
        put("stars",JSONArray(b.medals))
        put("ranks",JSONArray(b.ranks))
        put("light",b.light)
        put("epoch",b.epoch.toString())
        put("report",b.report)
        put("chain",b.best)
        put("wind",b.gales)
        put("perfect",b.perfect)
        put("end",b.ended)
        put("secret",b.hidden)
        b.run?.let{r->
            put("run",JSONObject().apply{
                put("city",r.city)
                put("step",r.step)
                put("gale",r.gale)
                put("lamps",r.lamps)
                put("max",r.max)
                put("cards",r.cards)
                put("spent",r.spent)
                put("chain",r.streak)
                put("draws",r.draws)
                put("saves",r.saves)
                put("seed",r.seed)
                put("paused",r.paused)
            })
        }
    }

    fun read(j:JSONObject?):SpireBook{
        j ?:return SpireBook()
        fun list(key:String,count:Int)=List(count){i->(j.optJSONArray(key)?.optInt(i) ?:0).coerceIn(0,3)}
        val stars=list("stars",100).toMutableList()
        for(i in 1..99)if(stars[i-1]==0)stars[i]=0
        fun value(key:String)=j.optInt(key).coerceIn(0,999999)
        val b=SpireBook(stars,list("ranks",SpireStudy.entries.size),value("light"),
            j.optString("epoch").toLongOrNull()?.coerceAtLeast(1L) ?:1L,
            report=j.optString("report","").take(160),best=j.optInt("chain").coerceIn(0,10),
            gales=value("wind"),perfect=value("perfect"),ended=j.optInt("end",-1).coerceIn(-1,9),
            hidden=j.optBoolean("secret"))
        val a=j.optJSONObject("run") ?:return b
        val city=a.optInt("city",-1)
        val step=a.optInt("step",-1)
        if(!b.open(city) || step !in 0..9 || step>0 && stars[city*10+step-1]==0)return b
        val cards=a.optInt("cards") and ((1 shl SpireBoon.entries.size)-1)
        val max=a.optInt("max").coerceIn(3,7)
        val lamps=a.optInt("lamps")
        if(lamps !in 1..max)return b
        val r=SpireRun(city,step,a.optBoolean("gale"),lamps,max,cards,a.optBoolean("spent"),
            a.optInt("chain").coerceIn(0,step),a.optInt("draws").coerceIn(0,4),
            a.optInt("saves").coerceIn(0,3),a.optInt("seed") and 65535,a.optBoolean("paused"))
        if(cards.countOneBits()!=r.expected && !(step in listOf(2,5,8) && cards.countOneBits()==r.expected-1))return b
        return b.copy(run=r,ended= -1)
    }

    fun encode(t:SpireAttempt)=JSONArray(listOf(t.epoch.toString(),t.n,t.hits,t.points))
    fun attempt(j:JSONArray?):SpireAttempt?{
        j ?:return null
        val epoch=j.optString(0).toLongOrNull() ?:return null
        val n=j.optInt(1,-1)
        val hits=j.optInt(2,-1)
        val points=j.optInt(3,-1)
        if(epoch<1 || n !in 0..7 || hits !in 0 until (1 shl n) || points !in 0..hits.countOneBits()*10)return null
        return SpireAttempt(epoch,n,hits,points)
    }
}
