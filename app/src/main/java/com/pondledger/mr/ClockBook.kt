package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

data class ClockBook(
    val medals:List<Int> = List(24){0},val lessons:List<Int> = List(RailLesson.entries.size){0},
    val farthest:Int=0,val winners:Int=0,val best:Int=0,val trip:RailTrip?=null
){
    val stars get()=medals.sum()
    val spare get()=stars-lessons.sumOf{it*(it+1)/2}
    fun level(k:RailLesson)=lessons[k.ordinal]
    fun learn(k:RailLesson):ClockBook{
        if(level(k)>=3 || level(k)>=spare)return this
        return copy(lessons=lessons.toMutableList().apply{this[k.ordinal]++})
    }
    fun launch(e:Engine,seed:Long):ClockBook{
        if(farthest<e.need || trip?.phase?.let{it!=RailPhase.LOST && it!=RailPhase.CROWN}==true)return this
        val ride=RailTrip(seed,e,lessons,gears=2*level(RailLesson.KIT))
        return copy(trip=ride.copy(body=ride.maxBody))
    }
    fun change(move:(RailTrip)->RailTrip):ClockBook{
        val old=trip ?:return this
        val after=move(old)
        if(after==old)return this
        if(!old.onTrack || !after.win)return copy(trip=after)
        val step=after.stop
        val stamps=if(step>12)medals else medals.toMutableList().apply{
            val key=(step-1)*2+after.side
            this[key]=maxOf(this[key],after.rating)
        }
        return copy(trip=after,medals=stamps,best=maxOf(best,after.tally),farthest=maxOf(step,farthest),
            winners=if(step==12)winners or (1 shl after.engine.ordinal) else winners)
    }
    fun close()=if(trip==null)this else copy(trip=null)
}

internal object ClockSave{
    fun write(book:ClockBook)=JSONObject().apply{
        put("scores",JSONArray(book.medals))
        put("lessons",JSONArray(book.lessons))
        put("farthest",book.farthest)
        put("tally",book.best)
        put("winners",book.winners)
        book.trip?.let{r->put("train",JSONObject().apply{
            put("seed",r.seed.toString())
            put("engine",r.engine.name)
            put("ranks",JSONArray(r.skills))
            put("stop",r.stop)
            put("phase",r.phase.name)
            put("side",r.side)
            put("kit",JSONArray(r.kit))
            put("body",r.body)
            put("gear",r.gears)
            put("score",r.tally)
            put("gain",r.reward)
            put("last",r.note)
            put("stars",r.rating)
            with(r.board){put("board",JSONArray(listOf(lane,stars,storm,steps,damage,
                reverse,shield,freeze,scans,suggested,if(stopped)1 else 0,previous,salvage)))}
        })}
    }
    fun read(j:JSONObject?):ClockBook{
        j ?: return ClockBook()
        fun ranks(o:JSONObject,name:String,n:Int)=List(n){(o.optJSONArray(name)?.optInt(it) ?: 0).coerceIn(0,3)}
        var book=ClockBook(medals=ranks(j,"scores",24),farthest=j.optInt("farthest").coerceIn(0,9999),
            winners=j.optInt("winners") and 7,best=j.optInt("tally").coerceIn(0,29997))
        val levels=ranks(j,"lessons",8)
        for(k in RailLesson.entries)repeat(levels[k.ordinal]){book=book.learn(k)}
        val t=j.optJSONObject("train") ?:return book
        val restored=runCatching{
            val party=ranks(t,"ranks",8).mapIndexed{i,v->minOf(v,book.lessons[i])}
            val b=t.getJSONArray("board")
            fun field(i:Int,max:Int,min:Int=0)=b.getInt(i).coerceIn(min,max)
            val state=RailBoard(field(0,7),field(1,255),field(2,255),field(3,100),field(4,100),field(5,20),
                field(6,8),field(7,5),field(8,10),field(9,7,-1),field(10,1)==1,field(11,7,-1),field(12,60))
            val r=RailTrip(t.getString("seed").toLong(),Engine.valueOf(t.getString("engine")),party,
                t.getInt("stop").coerceIn(1,9999),RailPhase.valueOf(t.getString("phase")),t.optInt("side",-1),
                ranks(t,"kit",12),t.getInt("body"),t.optInt("gear").coerceIn(0,1000000),state,
                t.optInt("score").coerceIn(0,29997),t.optInt("gain").coerceIn(0,100),t.optInt("stars").coerceIn(0,3),
                t.optString("last").take(128))
            require(r.body in 0..r.maxBody && (r.body==0)==(r.phase==RailPhase.LOST))
            require(if(r.phase==RailPhase.MAP)r.side== -1 else r.side in 0..1)
            require(!r.onTrack || state.stars>0 && state.stars and r.map.marks==state.stars)
            require(r.phase!=RailPhase.CROWN || r.stop==12)
            r
        }.getOrNull()
        return book.copy(trip=restored)
    }
}
