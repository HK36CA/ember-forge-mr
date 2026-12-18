package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object TaleSave{
    fun write(b:TaleBook)=JSONObject().apply{
        put("pages",JSONArray(b.pages))
        put("stars",b.stars.toString())
        put("track",b.track)
        put("ranks",JSONArray(b.ranks))
        put("worn",JSONArray(b.worn))
        put("recent",b.recent)
    }
    fun book(j:JSONObject?):TaleBook{
        j ?:return TaleBook()
        val raw=j.optJSONArray("pages") ?:return TaleBook()
        val levels=j.optJSONArray("ranks")
        val equipped=j.optJSONArray("worn")
        val pages=MutableList(StoryShelf.COUNT){0}
        var mask=0L
        var wax=0
        for(i in pages.indices){
            val prev=i/2*2-2
            if(prev>=0 && pages[prev]<3 && pages[prev+1]<3)break
            val count=raw.optInt(i).coerceIn(0,3)
            pages[i]=count
            mask=mask or (((1L shl count)-1L) shl (3*i))
            wax+=count*(count+2)
        }
        val stars=(j.optString("stars","").toLongOrNull() ?:0L) and mask
        wax+=stars.countOneBits()
        // The balance can be reconstructed exactly, including optional stars earned after an ending.
        val ranks=List(pages.size){i->
            if(pages[i]!=3)0 else {
                var n=(levels?.optInt(i) ?:1).coerceIn(1,3)
                if(n==3 && wax<18)n=2
                if(n==2 && wax<6)n=1
                wax-=n*(n-1)*3
                n
            }
        }
        val slots=List(2){equipped?.optInt(it,-1) ?: -1}.distinct().filter{it in ranks.indices && ranks[it]>0}
        val b=TaleBook(pages,stars,wax=wax,ranks=ranks,worn=slots)
        return b.copy(recent=j.optInt("recent",-1).takeIf(b::cleared) ?: -1).follow(j.optInt("track",-1))
    }
    fun write(r:TaleRun)=JSONObject().apply{
        put("id",r.id)
        put("lit",r.lit)
        put("at",r.heldAt)
        put("stamp",r.stamp)
    }
    fun run(j:JSONObject?,strikes:Int):TaleRun{
        j ?:return TaleRun()
        val id=j.optInt("id",-1).takeIf{it in StoryShelf.tasks.indices} ?: -1
        val stamp=j.optInt("stamp").takeIf{word->(0..15).count{(word ushr (2*it)) and 3!=0}<=2} ?:0
        val r=TaleRun(id,stamp=stamp)
        val n=j.optInt("lit")
        val at=j.optInt("at")
        if(n !in 1..r.tune.length || at !in n..strikes || (at-1)%3!=r.tune[n-1]-'0')return r
        var earliest=0
        for(i in 0 until n)earliest+=1+Math.floorMod(r.tune[i]-'0'-earliest,3)
        return if(earliest<=at)r.copy(lit=n,heldAt=at) else r
    }
}
