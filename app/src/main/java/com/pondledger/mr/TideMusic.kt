package com.pondledger.mr

/** Five notes are stored as one-based strings so a song can be read straight off the score. */
enum class TideRule(val title:String,val guide:String) {
    DIRECT("同奏","按亮灯顺序敲回。"),
    REVERSE("倒奏","从最后亮起的灯开始，倒着敲回。"),
    MIRROR("镜奏","顺序不变，左右换位。1 ↔ 5，2 ↔ 4，3 不变。"),
    BOTH("双影","先倒序，再左右换位。1 ↔ 5，2 ↔ 4，3 不变。");
    fun reply(notes:String):String {
        val line=if(this==REVERSE || this==BOTH)notes.reversed() else notes
        return if(this==MIRROR || this==BOTH)line.map { '5'-(it-'1') }.joinToString("") else line
    }
}

enum class TideSong(val title:String,val lines:List<String>){
    SPRAY("浅滩初雪",listOf("135","1243","31524")),
    POOL("潮池",listOf("213","3421","51232")),
    SHOAL("红枝摇",listOf("321","2345","13542")),
    REEF("珊瑚城",listOf("412","2351","34125")),
    SAIL("海风入帘",listOf("1512","32415","135243")),
    BELL("贝铃",listOf("2523","15234","215243")),
    FOLD("落霞扇",listOf("4231","12321","524132")),
    CLOUD("云帆归",listOf("5132","25431","413254")),
    RAIN("明珠雨",listOf("1232","45412","513143")),
    WELL("深海之眼",listOf("5124","21534","341253")),
    LUNAR("水月",listOf("2435","14532","325142")),
    EBB("月食",listOf("3125","45324","234152")),
    FIN("游鱼出水",listOf("13531","253142","3152413")),
    JUMP("跃浪",listOf("15243","134253","2314352")),
    SKY("天河来客",listOf("25134","253421","1435142")),
    DAWN("鲛宫破晓",listOf("34315","521342","3251431"));

    val family get()=ordinal/4
    val rule get()=TideRule.entries[ordinal%4]
    val form get()=12+family
    val glaze get()=StarGlaze.CORAL.ordinal+family
    val treasure get()=BladeLook.names[form]
    fun sample(base:BladeLook)=base.copy(form=form)
}

enum class TideArt(val title:String,val detail:String) {
    SLOW("慢板","示范每个音延长 90 毫秒／阶。"),
    GRACE("宽律","每首曲子可免除 1 次错音扣星／阶。"),
    HINT("引音","每首曲子可免除 1 次提示扣星／阶。"),
    SPARK("火铃","奏完多存 1 枚火种／阶，上限 8。"),
    GOLD("金声","每阶给当前作品再加 3% 价值。"),
    SAND("洗沙","二星及以上，每阶获得 1 份炉砂。"),
    FRUIT("拾果","每阶获得 1 颗炉灵星果。"),
    STAMP("宫印","三星演奏每阶获得 1 枚工会印章。")
}

data class TideBook(
    val medals:List<Int> = List(TideSong.entries.size){0},
    val ranks:List<Int> = List(TideArt.entries.size){0},
    val cleared:Int=0,
    val changed:Int=0
){
    fun level(art:TideArt)=ranks[art.ordinal]
    val stars get()=medals.sum()
    val shells get()=stars-ranks.sumOf{it*(it+1)/2}
    fun score(family:Int)=medals.subList(4*family,4*family+4).sum()
    fun unlocked(song:TideSong)=song.rule==TideRule.DIRECT || medals[song.ordinal-1]>0
    fun learn(art:TideArt):TideBook {
        val n=level(art)
        if(n>=3 || shells<n+1)return this
        return copy(ranks=ranks.toMutableList().apply{this[art.ordinal]++})
    }
    fun record(run:TideRun):TideBook{
        val i=run.song.ordinal
        val stars=run.stars(this)
        return copy(medals=medals.toMutableList().apply{this[i]=maxOf(this[i],stars)},
            cleared=(cleared+1).coerceAtMost(999999))
    }
}

/** Listening can restart freely. Only a confirmed impact advances the persistent answer. */
data class TideRun(val song:TideSong,val phrase:Int=0,val index:Int=0,val mistakes:Int=0,
                   val hints:Int=0,val assisted:Boolean=false,val rating:Int=0,val chosen:Boolean=false) {
    val complete get()=phrase==song.lines.size
    val notes get()=song.lines.getOrNull(phrase).orEmpty()
    val answer get()=song.rule.reply(notes)
    val lane get()=answer.getOrNull(index)?.let{it-'1'} ?: -1
    fun hint()=if(complete || assisted)this else copy(assisted=true,hints=(hints+1).coerceAtMost(999))
    fun hit(pick:Int):TideRun{
        if(complete || pick !in 0..4)return this
        if(pick!=lane)return copy(mistakes=(mistakes+1).coerceAtMost(999))
        return if(index+1==notes.length) copy(phrase=phrase+1,index=0,assisted=false)
        else copy(index=index+1,assisted=false)
    }
    fun stars(book:TideBook):Int{
        if(!complete)return 0
        if(rating>0)return rating
        val misses=(mistakes-book.level(TideArt.GRACE)).coerceAtLeast(0)
        val help=(hints-book.level(TideArt.HINT)).coerceAtLeast(0)
        return when(misses+help){0->3;in 1..2->2;else->1}
    }
}

internal val ForgeGame.canPlayTide get()=phase==Phase.FORGE && strikes>=6
internal fun ForgeGame.startTide(song:TideSong,book:TideBook):ForgeGame{
    if(!canPlayTide || tune!=null || !book.unlocked(song))return this
    return copy(tune=TideRun(song))
}

/** Settle the final note and the account in the same write. Neither listening nor notes roll forge RNG. */
internal fun ForgeLedger.playTide(lane:Int):ForgeLedger{
    val before=game.tune ?:return this
    if(!game.canPlayTide || before.complete)return this
    val end=before.hit(lane)
    if(end==before)return this
    if(!end.complete)return copy(game=game.copy(tune=end))
    val book=account.archive.tide
    val stars=end.stars(book)
    val updated=book.record(end)
    val peak=updated.stars-book.stars
    val shift=2*stars+3*book.level(TideArt.GOLD)
    val extra=if(stars>=2)book.level(TideArt.SAND) else 0
    val amount=book.level(TideArt.FRUIT)
    val stamp=if(stars==3)book.level(TideArt.STAMP) else 0
    val c=game.copy(tune=end.copy(rating=stars),value=game.value.percent(100+shift),
        loom=game.loom.add(extra),bonus=(game.bonus+book.level(TideArt.SPARK)).coerceAtMost(8),
        last="《${end.song.title}》$stars 星 · 剑值 +$shift% · 音贝 +$peak · 炉砂 +$extra · 星果 +$amount · 印章 +$stamp")
    val a=account.copy(archive=account.archive.copy(tide=updated),spirits=account.spirits.add(amount)).earn(stamp)
    return ForgeLedger(c,a)
}

internal fun ForgeLedger.shapeTide(change:Boolean,glazed:Boolean=false):ForgeLedger{
    val t=game.tune ?:return this
    if(!game.canPlayTide || !t.complete || t.chosen || t.rating==0)return this
    if(glazed && (!change || !account.archive.unlocked(t.song.glaze)))return this
    val base=game.look
    val look=if(change)t.song.sample(base).copy(glaze=if(glazed)t.song.glaze else base.glaze) else base
    val book=account.archive.tide
    val atlas=if(change)account.archive.learned(look).copy(tide=book.copy(changed=book.changed or (1 shl t.song.family))) else account.archive
    return ForgeLedger(game.copy(look=look,tune=t.copy(chosen=true)),account.copy(archive=atlas))
}
