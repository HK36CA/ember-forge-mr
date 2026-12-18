package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object MarketSave{
    fun write(b:MarketBook)=JSONObject().apply{
        put("records",JSONArray(b.records))
        put("visits",JSONArray(b.visits))
        put("gifts",JSONArray(b.gifts))
        put("ranks",JSONArray(b.ranks))
        put("tickets",b.tickets)
        put("latest",b.latest)
        put("report",b.report)
        put("high",b.high)
        put("full",b.fullHouse)
        put("rescue",b.rescued)
        b.night?.let{r->
            put("night",JSONObject().apply{
                put("id",r.id)
                put("sold",JSONArray(r.sold))
                put("score",r.score)
                put("tea",r.tea)
                put("charms",r.charms)
                r.lot?.let{put("lot",writeLot(it))}
            })
        }
    }
    private fun writeLot(l:NightLot)=JSONObject().apply{
        put("name",l.name)
        put("base",l.base.toString())
        put("seed",l.seed.toString())
        put("turn",l.turn)
        put("tea",l.served)
        put("sealed",l.sealed)
        put("event",l.event)
        put("seats",JSONArray().apply{
            for(s in l.seats)put(JSONArray(listOf(s.bid,s.patience,s.fit,s.gift)))
        })
    }
    private fun lot(j:JSONObject?):NightLot?{
        j ?:return null
        val seed=j.optString("seed","").toLongOrNull() ?:return null
        val base=j.optString("base","").toBigIntegerOrNull()?.takeIf{it.signum()>=0} ?:return null
        val seats=j.optJSONArray("seats") ?:return null
        val guests=List(3){
            val s=seats.optJSONArray(it) ?:return null
            NightSeat(s.optInt(0).coerceIn(0,80),s.optInt(1).coerceIn(0,5),s.optInt(2).coerceIn(0,2),s.optInt(3).coerceIn(0,3))
        }
        return NightLot(j.optString("name","").take(64),base,guests,seed,j.optInt("turn").coerceIn(0,3),
            j.optBoolean("tea"),j.optBoolean("sealed"),j.optString("event","").take(64))
    }
    fun book(j:JSONObject?):MarketBook{
        j ?:return MarketBook()
        fun nums(key:String,count:Int,limit:Int):List<Int>{
            val raw=j.optJSONArray(key)
            return List(count){(raw?.optInt(it) ?:0).coerceIn(0,limit)}
        }
        val records=nums("records",24,3).toMutableList()
        for(i in 1..23)if(records[i-1]==0)records[i]=0
        val visits=nums("visits",8,999999)
        val gifts=nums("gifts",8,3).mapIndexed{i,g->if(visits[i]==0)0 else g.coerceIn(1,minOf(3,visits[i]))}
        val b=MarketBook(records,nums("ranks",BazaarArt.entries.size,3),visits,
            j.optInt("tickets").coerceIn(0,999999),latest=j.optInt("latest",-1).takeIf{it in 0..23} ?: -1,
            report=j.optString("report","").take(180),high=j.optInt("high").coerceIn(0,80),
            fullHouse=j.optBoolean("full"),rescued=j.optBoolean("rescue"),gifts=gifts)
        val n=j.optJSONObject("night") ?:return b
        val id=n.optInt("id",-1)
        if(!b.open(id))return b
        val sold=n.optJSONArray("sold") ?:return b
        if(sold.length()>2)return b
        val history=List(sold.length()){sold.optInt(it,-1).coerceIn(-1,7)}
        val charms=n.optInt("charms") and ((1 shl StallCharm.entries.size)-1)
        if(charms.countOneBits() !in (history.size-1)..history.size)return b
        val r=MarketNight(id,history,n.optInt("score").coerceIn(0,250),n.optInt("tea").coerceIn(0,9),charms,
            lot(n.optJSONObject("lot")))
        return if(r.choose && r.lot!=null)b else b.copy(night=r)
    }
}
