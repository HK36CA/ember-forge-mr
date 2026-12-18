package com.pondledger.mr

/** Two items may be equipped. Each ending opens a separate skill and its two improvements. */
enum class Keepsake(val title:String,val power:String){
    RABBIT("糖月","起炉蓄能 +1／阶。"),
    FISH("星鳞","使用星银矿，初值提高 12%／阶。"),
    WELL("井绳","使用磁铁矿，达到 6 锤时获得 1 枚火种／阶。"),
    SKY("云斗","使用龙晶矿，起炉存 1 枚火种／阶。"),
    STREET("昼钟","烈火起炉，首个精准多蓄能 1 格／阶。"),
    SWIFT("燕羽","每 3 次连准存 1 枚火种／阶。"),
    BUD("冬玉","文火起炉，第 6、5、4 锤获得护印，按阶数提前。"),
    PETAL("花瓣","精饰时品级提高 1／阶。"),
    STATION("旧票","平锻起炉，前 1、2、3 锤标记居中。"),
    TRAIN("汽笛","第 4 锤前已有淬印，该锤存 1 枚火种／阶。"),
    SIGNAL("塔灯","入神中的首次精准存 1 枚火种／阶。"),
    TIDE("紫贝","护印挡下损伤或损毁，再蓄能 1 格／阶。"),
    MAIL("纸鸢","在两端标记精准命中时，蓄能 +1／阶。"),
    WHALE("鲸歌","无损伤精饰时，价值提高 8%／阶。"),
    CITY("灯窗","精饰后出售，加价 5%／阶。"),
    STAR("星图","每件第一次按谱采灯时，多存 1 枚火种／阶。")
}

data class TaleBook(
    val pages:List<Int> = List(StoryShelf.COUNT){0},
    val stars:Long=0L,val track:Int= -1,val wax:Int=0,
    val ranks:List<Int> = List(StoryShelf.COUNT){0},val worn:List<Int> = emptyList(),
    val recent:Int= -1
){
    val endings get()=pages.count{it==3}
    val chapters get()=(0..7).count{passed(it)}
    val perfect get()=stars.countOneBits()
    val active get()=track.takeIf(::available) ?: -1
    internal val quest get()=StoryShelf.tasks.getOrNull(active)
    fun passed(c:Int)=pages[c*2]==3 || pages[c*2+1]==3
    fun open(c:Int)=c in 0..7 && (c==0 || passed(c-1))
    fun star(id:Int)=id in 0..47 && stars and (1L shl id)!=0L
    fun cleared(id:Int)=id in 0..47 && pages[id/3]>id%3
    fun available(id:Int)=id in 0..47 && open(id/6) && id%3<=pages[id/3] && !star(id)
    fun follow(id:Int)=if(id<0 || available(id))copy(track=id.coerceAtLeast(-1)) else this
    fun rank(k:Keepsake)=ranks[k.ordinal]
    fun cost(k:Keepsake)=when(rank(k)){1->6;2->12;else->0}
    fun train(k:Keepsake):TaleBook{
        val fee=cost(k)
        if(fee==0 || fee>wax)return this
        return copy(wax=wax-fee,ranks=ranks.toMutableList().apply{this[k.ordinal]++})
    }
    fun toggle(k:Keepsake):TaleBook{
        val i=k.ordinal
        if(rank(k)==0)return this
        if(i in worn)return copy(worn=worn-i)
        return if(worn.size<2)copy(worn=worn+i) else this
    }
    fun light(id:Int,perfected:Boolean):TaleBook{
        if(!available(id))return this
        val route=id/3
        val first=!cleared(id)
        if(!first && !perfected)return this
        val stage=id%3
        val prize=if(first)3+2*stage else 0
        val next=when{
            track!=id->track
            first && stage<2->id+1
            else-> -1
        }
        val gift=first && stage==2
        return copy(pages=if(first)pages.toMutableList().apply{this[route]++} else pages,
            stars=if(perfected)stars or (1L shl id) else stars,track=next,recent=id,
            wax=wax+prize+if(perfected)1 else 0,
            ranks=if(gift)ranks.toMutableList().apply{this[route]=1} else ranks,
            worn=if(gift && worn.size<2)worn+route else worn)
    }
    // Freeze the two equipped ranks at placement, even across a later switch to another save slot.
    fun imprint()=worn.fold(0){bits,i->bits or (ranks[i] shl (2*i))}
}

data class TaleRun(val id:Int= -1,val lit:Int=0,val stamp:Int=0,val heldAt:Int=0){
    internal val task get()=StoryShelf.tasks.getOrNull(id)
    val tune get()=task?.tune.orEmpty()
    val next get()=tune.getOrNull(lit)?.let{it-'0'} ?: -1
    fun rank(k:Keepsake)=stamp ushr (2*k.ordinal) and 3
    val count get()=Integer.bitCount((stamp or (stamp ushr 1)) and 0x55555555)
    fun canCatch(n:Int)=n>heldAt && next==(n-1)%3
    fun waitCount(n:Int):Int{
        if(next<0)return 0
        return (1..3).first{(n+it-1)%3==next}
    }
}

internal val TaleTask.starGoal get()=(hits+1)/2+1
internal fun ForgeAccount.withTales(book:TaleBook)=if(book==archive.tales)this else copy(archive=archive.copy(tales=book))
internal fun ForgeGame.beginTale(book:TaleBook):ForgeGame{
    if(phase!=Phase.FORGE || strikes!=0)return this
    val r=TaleRun(if(airborne || tournament)-1 else book.active,stamp=book.imprint())
    if(r.id<0 && r.stamp==0)return this
    val silver=if(ore==1)12*r.rank(Keepsake.FISH) else 0
    return copy(lantern=r,
        value=if(silver>0)value.percent(100+silver) else value,
        charge=(charge+r.rank(Keepsake.RABBIT)).coerceAtMost(10),
        bonus=if(ore==2)(bonus+r.rank(Keepsake.SKY)).coerceAtMost(8) else bonus,
        spotLane=if(method==ForgeMethod.CLASSIC && r.rank(Keepsake.STATION)>0)2 else spotLane)
}

internal fun ForgeGame.catchLantern():ForgeGame{
    val run=lantern
    if(phase!=Phase.FORGE || !run.canCatch(strikes))return this
    val extra=(if(run.lit==0)run.rank(Keepsake.STAR) else 0)+if(hammerVariant==66)1 else 0
    val lift=if(hammerVariant==68 && run.lit+1==run.tune.length)3 else 0
    return copy(lantern=run.copy(lit=run.lit+1,heldAt=strikes),bonus=(bonus+extra).coerceAtMost(8),
        ward=ward || hammerVariant==67 && run.lit==0,grade=(grade+lift).coerceAtMost(299),
        last=last+" · 采"+StoryShelf.lights[run.next]+" ${run.lit+1}/${run.tune.length}")
}

internal fun ForgeGame.lanternHit(before:ForgeGame,precise:Boolean,saved:Boolean):ForgeGame{
    val run=lantern
    if(phase!=Phase.FORGE || run.id<0 && run.stamp==0)return this
    val take=precise || before.verse.art==HammerArt.GUIDE && before.verse.left>0
    if(run.stamp==0)return if(take)catchLantern() else this
    fun n(k:Keepsake)=run.rank(k)
    val extra=(if(hammerVariant==70 && strikes==6)run.count else 0)+
        (if(strikes==6 && ore==0)n(Keepsake.WELL) else 0)+
        (if(precise && chain%3==0)n(Keepsake.SWIFT) else 0)+
        (if(strikes==4 && temper!=Temper.NONE)n(Keepsake.TRAIN) else 0)+
        (if(precise && isFrenzy && frenzyPrecision==1)n(Keepsake.SIGNAL) else 0)
    val energy=(if(precise && bladePrecisionHits==1 && method==ForgeMethod.BRIGHT)n(Keepsake.STREET) else 0)+
        (if(saved)n(Keepsake.TIDE) else 0)+
        (if(precise && (before.spotLane==0 || before.spotLane==4))n(Keepsake.MAIL) else 0)
    val raise=if(strikes==6 && dents==0)8*n(Keepsake.WHALE) else 0
    val worth=if(raise>0)value.percent(100+raise) else value
    val after=copy(value=worth,best=if(raise>0)best.max(worth) else best,
        grade=if(strikes==6)(grade+n(Keepsake.PETAL)).coerceAtMost(299) else grade,
        charge=if(isFrenzy)charge else (charge+energy).coerceAtMost(10),
        bonus=(bonus+extra).coerceAtMost(8),
        ward=ward || method==ForgeMethod.STEADY && n(Keepsake.BUD)>0 && strikes==7-n(Keepsake.BUD),
        spotLane=if(method==ForgeMethod.CLASSIC && strikes<n(Keepsake.STATION))2 else spotLane)
    return if(take)after.catchLantern() else after
}

internal fun ForgeLedger.turnPage(old:ForgeGame?,delivery:Delivery?):ForgeLedger{
    val before=old ?:return this
    val task=before.lantern.task ?:return this
    val id=before.lantern.id
    val book=account.archive.tales
    if(delivery==null || before.day!=game.day || game.blanks!=before.blanks-1 ||
        before.totalStrikes!=game.totalStrikes || before.phase!=(if(delivery==Delivery.RELIC) Phase.RELICS else Phase.FORGE) ||
        !book.available(id))return this
    val perfect=before.bladePrecisionHits>=task.starGoal
    val fail=when{
        delivery!=task.way->"须"+task.way.title
        task.missing(before).isNotEmpty()->"还差 "+task.missing(before).joinToString("、")
        !perfect && book.cleared(id)->"补星需精准 ${task.starGoal} 次"
        else->null
    }
    if(fail!=null)return copy(game=game.copy(last=game.last+" · ${task.name}待续，$fail"))
    val next=book.light(id,perfect)
    val close=!book.cleared(id) && id%3==2
    val trail=if(close)" · 结局「${StoryShelf.routes[id/3].name}」 · 获得${Keepsake.entries[id/3].title}" else ""
    val message="${task.name} · 灯蜡 +${next.wax-book.wax}"+(if(perfect)" · 摘星" else "")+trail
    val wallet=account.withTales(next)
    return ForgeLedger(game.copy(last=game.last+" · "+message),if(close)wallet.earn(2) else wallet)
}
