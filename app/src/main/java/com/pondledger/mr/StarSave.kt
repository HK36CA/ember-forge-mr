package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

internal object StarSave {
    const val KEY = "star_track_suspend_v1"
    private fun validMarks(s: String) = s.all { it in "PTEM" }

    fun encode(run: StarRun) = JSONObject().apply {
        put("chart",run.chart.name);put("date",run.day)
        put("practice",run.practice);put("results",run.marks)
        put("focus",run.focusBits)
        put("timing",JSONArray(run.offsets));put("eyes",run.eyeHits);put("strikes",run.strikes)
    }.toString()

    fun decode(text: String): StarRun {
        val o=JSONObject(text)
        val chart=StarChart.valueOf(o.getString("chart"))
        val day=o.getLong("date")
        val marks=o.getString("results")
        val strikes=o.optInt("strikes")
        val practice=o.optBoolean("practice")
        val focus=o.optInt("focus")
        require(day in 1L..3650000L && validMarks(marks))
        val count=chart.notes(day).length
        require(focus==0 || (practice && focus in 1 until (1 shl count) && Integer.bitCount(focus)>=2))
        require(marks.length < (if(focus==0) count else Integer.bitCount(focus)))
        val timing=o.getJSONArray("timing")
        require(timing.length()==marks.length && strikes>=marks.count { it!='M' })
        val offsets=List(marks.length) { timing.getInt(it).coerceIn(-chart.interval,chart.interval) }
        return StarRun(chart,day,practice,marks,offsets,
            o.optInt("eyes").coerceIn(0,marks.length),strikes,focus)
    }

    fun performance(t:TideRun)=JSONObject().apply {
        put("song",t.song.ordinal)
        put("phrase",t.phrase)
        put("index",t.index)
        put("mistakes",t.mistakes)
        put("hints",t.hints)
        put("assisted",t.assisted)
        put("rating",t.rating)
        put("chosen",t.chosen)
    }
    fun performance(o:JSONObject?):TideRun?{
        if(o==null)return null
        val song=TideSong.entries.getOrNull(o.optInt("song",-1)) ?:return null
        val phrase=o.optInt("phrase",-1)
        val index=o.optInt("index",-1)
        val done=phrase==song.lines.size
        if(if(done)index!=0 else index !in song.lines.getOrNull(phrase).orEmpty().indices)return null
        val rating=o.optInt("rating")
        if(if(done)rating !in 1..3 else rating!=0)return null
        val hints=o.optInt("hints").coerceIn(0,999)
        return TideRun(song,phrase,index,o.optInt("mistakes").coerceIn(0,999),hints,
            !done && hints>0 && o.optBoolean("assisted"),rating,done && o.optBoolean("chosen"))
    }
    private fun readMusic(o:JSONObject?):TideBook{
        if(o==null)return TideBook()
        val medals=List(TideSong.entries.size){(o.optJSONArray("stars")?.optInt(it) ?: 0).coerceIn(0,3)}
        var book=TideBook(medals=medals,cleared=o.optInt("count").coerceIn(0,999999),changed=o.optInt("changed") and 15)
        for(art in TideArt.entries)repeat((o.optJSONArray("arts")?.optInt(art.ordinal) ?: 0).coerceIn(0,3)){
            book=book.learn(art)
        }
        return book
    }

    private fun sanctuary(o:JSONObject?):ReefBook{
        if(o==null)return ReefBook()
        fun list(k:String,size:Int,max:Int)=List(size){(o.optJSONArray(k)?.optInt(it) ?: 0).coerceIn(0,max)}
        val total=SeaLife.entries.size
        var book=ReefBook(medals=list("medals",ReefTrip.routes.size,3),sightings=list("seen",total,999999))
        val ranks=list("ranks",total,3)
        for(life in SeaLife.entries)repeat(ranks[life.ordinal]){book=book.study(life)}
        val active=o.optJSONArray("trip")
        val trip=active?.let{
            val route=it.optInt(0,-1)
            val step=it.optInt(1,-1)
            if(!book.open(route) || step !in 0..3)null
            else ReefTrip(route,step,it.optInt(2).coerceIn(0,step),it.optInt(3).coerceIn(0,999))
        }
        return book.choose(o.optInt("selected",-1)).copy(trip=trip)
    }

    fun archive(data: StarArchive) = JSONObject().apply {
        put("best",JSONArray(data.records));put("day",data.dailyDate)
        put("done",data.completed);put("unlocked",data.constellation)
        put("glaze",data.glaze);put("atlas",data.patterns)
        put("focus",data.focus)
        put("festival",data.festival)
        put("marine",data.marine)
        put("calendar",data.calendar)
        put("celestial",data.celestial)
        put("spirits",data.spirits)
        put("bazaar",data.bazaar)
        put("thunder",data.thunder)
        put("stormWorks",data.stormWorks)
        put("swallow",data.swallow);put("windWorks",data.windWorks)
        put("cases",MuseumSave.write(data.cases))
        put("songs",VerseSave.write(data.songs))
        put("garden",BloomSave.write(data.garden))
        put("relay",RelaySave.write(data.relay))
        put("tales",TaleSave.write(data.tales))
        put("market",MarketSave.write(data.market))
        put("mine",MineralSave.write(data.mine))
        put("spire",SpireSave.write(data.spire))
        put("seasonJobs",data.seasons.done)
        put("seasonSlots",JSONArray(data.seasons.slots))
        put("gala",GalaSave.write(data.gala))
        put("rail",ClockSave.write(data.rail))
        put("circuit",CircuitSave.write(data.circuit))
        put("jewelStars",JSONArray(data.jewels.medals))
        put("jewelArts",JSONArray(data.jewels.levels))
        put("reef",JSONObject().apply{
            put("medals",JSONArray(data.reef.medals))
            put("seen",JSONArray(data.reef.sightings))
            put("ranks",JSONArray(data.reef.ranks))
            put("selected",data.reef.selected)
            data.reef.trip?.let{put("trip",JSONArray(listOf(it.route,it.step,it.lights,it.misses)))}
        })
        put("music",JSONObject().apply{
            put("stars",JSONArray(data.tide.medals))
            put("arts",JSONArray(data.tide.ranks))
            put("count",data.tide.cleared)
            put("changed",data.tide.changed)
        })
        put("print",data.print)
        put("tour",JSONObject().apply {
            put("seats",JSONArray(data.tour.seats))
            put("show",data.tour.show)
            put("ranks",JSONArray(data.tour.ranks))
            put("medals",JSONArray(data.tour.medals))
        })
        put("letters",JSONObject().apply {
            put("done",data.letters.done)
            put("pin",data.letters.pinned)
            put("guest",data.letters.guest)
            put("last",data.letters.recent)
        })
        put("journal",JSONObject().apply {
            put("date",data.journal.date);put("counts",JSONArray(data.journal.counts))
            put("paid",data.journal.claimed);put("total",data.journal.lifetime)
        })
    }
    private fun tour(j:JSONObject?):TourBook {
        if(j==null)return TourBook()
        val used=mutableSetOf<String>()
        val seats=List(3){i->j.optJSONArray("seats")?.optString(i,"")?.takeIf{it.length<=128 && used.add(it)} ?: ""}
        val medals=List(Exhibit.shows.size){i->(j.optJSONArray("medals")?.optInt(i) ?: 0).coerceIn(0,3)}
        var b=TourBook(medals=medals,seats=seats)
        for(skill in GalleryStudy.entries)repeat((j.optJSONArray("ranks")?.optInt(skill.ordinal) ?: 0).coerceIn(0,3)){
            b=b.study(skill)
        }
        return b.copy(show=j.optInt("show").takeIf(b::unlocked) ?: 0)
    }
    fun read(data: JSONObject?): StarArchive {
        if (data==null) return StarArchive()
        val o=data.optJSONObject("journal") ?: JSONObject()
        val date=o.optLong("date").coerceIn(0,3650000)
        val daily=data.optLong("day").coerceIn(0,3650000)
        val jobs=WorkOrder.forDay(date)
        val counts=List(3){ i -> (o.optJSONArray("counts")?.optInt(i) ?: 0).coerceIn(0,jobs[i].goal) }
        val records=StarChart.entries.map { chart ->
            val marks=data.optJSONArray("best")?.optString(chart.ordinal).orEmpty()
            if(marks.length==chart.notes(daily).length && validMarks(marks)) marks else ""
        }
        val letters=data.optJSONObject("letters")?.let {
            LetterBook(it.optInt("done"),it.optInt("pin",-1),it.optInt("guest",-1),it.optInt("last",-1)).checked()
        } ?: LetterBook()
        val result=StarArchive(records,daily,data.optInt("done").coerceAtLeast(0),letters=letters,
            constellation=data.optInt("unlocked") and 63,patterns=data.optInt("atlas"),
            festival=data.optInt("festival") and 65535,tour=tour(data.optJSONObject("tour")),
            marine=data.optInt("marine") and 65535,tide=readMusic(data.optJSONObject("music")),
            gala=GalaSave.book(data.optJSONObject("gala")),
            rail=ClockSave.read(data.optJSONObject("rail")),
            circuit=CircuitSave.read(data.optJSONObject("circuit")),
            calendar=data.optInt("calendar") and 65535,
            spirits=data.optInt("spirits") and 65535,bazaar=data.optInt("bazaar"),
            swallow=data.optInt("swallow") and 65535,windWorks=data.optInt("windWorks").coerceIn(0,999999),
            thunder=data.optInt("thunder") and 65535,stormWorks=data.optInt("stormWorks").coerceIn(0,999999),
            celestial=data.optInt("celestial") and 65535,cases=MuseumSave.read(data.optJSONObject("cases")),
            songs=VerseSave.book(data.optJSONObject("songs")),
            garden=BloomSave.read(data.optJSONObject("garden")),
            relay=RelaySave.book(data.optJSONObject("relay")),
            tales=TaleSave.book(data.optJSONObject("tales")),
            market=MarketSave.book(data.optJSONObject("market")),
            mine=MineralSave.book(data.optJSONObject("mine")),
            spire=SpireSave.read(data.optJSONObject("spire")),
            seasons=run {
                val marks=SeasonBook(data.optLong("seasonJobs") and 0xFFFFFFFFL)
                val seen=mutableSetOf<Int>()
                marks.copy(slots=List(2){i->
                    val id=data.optJSONArray("seasonSlots")?.optInt(i,-1) ?: -1
                    val k=SeasonSeal.entries.getOrNull(id)
                    if(k!=null && marks.rank(k)>0 && seen.add(id))id else -1
                })
            },
            jewels=run {
                val medals=data.optJSONArray("jewelStars")
                var book=JewelBook(List(JewelMap.routes.size){(medals?.optInt(it) ?: 0).coerceIn(0,3)})
                val ranks=data.optJSONArray("jewelArts")
                for(k in JewelArt.entries)repeat((ranks?.optInt(k.ordinal) ?: 0).coerceIn(0,3)){book=book.train(k)}
                book
            },
            reef=sanctuary(data.optJSONObject("reef")),
            journal=DayBook(date,counts,o.optInt("paid") and 7,o.optInt("total").coerceAtLeast(0)))
        return result.copy(glaze=data.optInt("glaze",-1).takeIf(result::unlocked) ?: -1,
            focus=data.optInt("focus",-1).takeIf(result::canSelect) ?: -1,
            print=data.optInt("print",-1).takeIf{ it in 0..3 && result.imprint(data.optInt("focus",-1)) } ?: -1)
    }
}
