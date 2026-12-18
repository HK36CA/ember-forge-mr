package com.pondledger.mr

/** Complete either side to advance a chapter. Revisit the other side to grow a different seal. */
enum class Almanac(val title:String,val opener:String,val chapters:List<String>,val dayEnd:String,val nightEnd:String){
    SPRING("花信","城南最后一对燕子衔来了无字信，信封里藏着半片桃花。",
        listOf("衔泥","归巢","剪雨","花信"),"燕群循花色找回旧巢，信纸上终于显出故人的名字。","你把花影留在窗前。第二天，整条街都收到了春信。"),
    SUMMER("莲渡","湖心莲灯一夜熄灭，摆渡人把一柄漏雨的伞交到你手里。",
        listOf("新荷","听雨","莲灯","渡口"),"雨珠沿伞骨滚进荷心，千万盏莲灯重新照亮渡口。","你撑开星光做的伞，渡船第一次走到了银河彼岸。"),
    AUTUMN("枫书","山脚的小戏台缺了最后一折。枫叶落在谱架上，像一行残缺的字。",
        listOf("采枫","寄声","排演","谢幕"),"扇面展开，戏台下的观众一起唱完了最后一折。","你听见扇中藏着旧日掌声。落幕时，一山红叶同时起舞。"),
    WINTER("雪候","钟楼的雪轮停在午夜。守钟人说，第一声春雷正困在冰里。",
        listOf("寻冰","霜痕","鸣钟","回春"),"金色晨光穿过雪轮，沉睡的城被第一声春雷唤醒。","钟声响起时，雪里先开出一朵桃花。燕子已经在路上。");
    val form get()=16+ordinal
    val glaze get()=StarGlaze.PETALS.ordinal+ordinal
}

enum class SeasonSeal(val title:String){
    BUD("早春"),BIRD("燕归"),LIGHT("炎阳"),DEW("夜露"),MARKET("丰市"),RIVER("秋水"),SNOW("初雪"),MOON("望月");
    val season get()=Almanac.entries[ordinal/2]
    val side get()=if(ordinal%2==0)"昼" else "夜"
    fun effect(n:Int)=when(this){
        BUD->"上砧时蓄能 +$n"
        BIRD->"第 ${7-n} 锤落下后得到护印"
        LIGHT->"本件第三次精准时获得 $n 枚火种"
        DEW->"入神时长增加 ${n*150} 毫秒"
        MARKET->"出售精饰成品多得 ${n*4}% 金币"
        RIVER->"镶满三色时额外升值 ${n*2}%"
        SNOW->"前 $n 锤精准点固定在中央"
        MOON->"注视锁定所需时间减少 ${n*4} 个百分点"
    }
}

enum class SeasonAim(val title:String){
    CLEAN("无损伤"),PRINT("完成任意淬印"),TIDE("演完一次鲛宫回响"),MIRROR("宝石左右对称"),
    COLORS("镶齐红青金三色"),FLOW("本件触发入神"),SUN("淬出赤日印"),LINE("宝石相邻不同色");
    fun met(g:ForgeGame)=when(this){
        CLEAN->g.dents==0
        PRINT->g.temper!=Temper.NONE
        TIDE->g.tune?.complete==true
        MIRROR->JewelRun(0,g.look.inset).mirror
        COLORS->Gem.entries.all{JewelRun(0,g.look.inset).amount(it)>0}
        FLOW->g.frenzyCount>0
        SUN->g.temper==Temper.SUN
        LINE->g.look.inset!=0 && JewelRun(0,g.look.inset).pairs==0
    }
}

data class SeasonOrder(val id:Int){
    val season get()=Almanac.entries[id/8]
    val chapter get()=id%8/2
    val seal get()=SeasonSeal.entries[season.ordinal*2+id%2]
    val title get()=season.chapters[chapter]+" · "+seal.side
    val target get()=when(chapter){
        0->null
        1->if(id%2==0)SeasonAim.PRINT else SeasonAim.CLEAN
        2->listOf(SeasonAim.MIRROR,SeasonAim.COLORS,SeasonAim.LINE,SeasonAim.MIRROR,SeasonAim.COLORS,
            SeasonAim.TIDE,SeasonAim.LINE,SeasonAim.TIDE)[seal.ordinal]
        else->listOf(SeasonAim.FLOW,SeasonAim.TIDE,SeasonAim.SUN,SeasonAim.MIRROR,SeasonAim.TIDE,
            SeasonAim.FLOW,SeasonAim.COLORS,SeasonAim.SUN)[seal.ordinal]
    }
    val ore get()=Ore.entries[(season.ordinal+chapter+id%2)%3]
    val method get()=ForgeMethod.entries[(season.ordinal+2*chapter+2*(id%2))%3]
    val marks get()=2+chapter
    val brief get()="${ore.title} · ${method.title} · 六锤 · 精准 $marks 次"+(target?.let{" · ${it.title}"} ?: "")
    val motif get()=(chapter+id%2)%4
    val payment get()=80+40*chapter
    fun style(base:BladeLook)=base.copy(form=season.form,print=motif)
    fun preview()=style(BladeLook(10911L+id,season.glaze))
    fun missing(g:ForgeGame):String?=when{
        g.seasonOrder!=id->"选料前接下此单"
        g.ore!=ore.ordinal || g.method!=method->"材料或火候不符"
        g.strikes<6->"再锻 ${6-g.strikes} 锤"
        g.bladePrecisionHits<marks->"还差 ${marks-g.bladePrecisionHits} 次精准"
        target?.met(g)==false->target?.title
        else->null
    }
    companion object{val all=List(32,::SeasonOrder)}
}

/** A stamp earns one permanent rank for its seal. Two selected seals are sampled only at placement. */
data class SeasonBook(val done:Long=0L,val slots:List<Int> = listOf(-1,-1)){
    fun complete(id:Int)=id in 0..31 && done and (1L shl id)!=0L
    fun open(id:Int)=id in 0..31 && (id%8<2 || complete((id/2-1)*2) || complete((id/2-1)*2+1))
    val count get()=java.lang.Long.bitCount(done)
    fun rank(k:SeasonSeal)=(0..3).count{complete(k.season.ordinal*8+2*it+k.ordinal%2)}
    fun finale(h:Int)=h in 0..3 && (complete(h*8+6) || complete(h*8+7))
    fun next(h:Int):Int {
        val ids=h*8 until h*8+8
        return ids.firstOrNull{open(it) && !complete(it) && !complete(it xor 1)}
            ?: ids.firstOrNull{open(it) && !complete(it)} ?: h*8
    }
    fun equip(i:Int,k:SeasonSeal?):SeasonBook{
        if(i !in 0..1 || k!=null && rank(k)==0)return this
        val id=k?.ordinal ?: -1
        val pair=slots.toMutableList()
        if(id>=0 && slots[1-i]==id)pair[1-i]=pair[i]
        pair[i]=id
        return copy(slots=pair)
    }
    fun record(q:SeasonOrder):SeasonBook{
        if(!open(q.id) || complete(q.id))return this
        val a=copy(done=done or (1L shl q.id))
        return if(-1 in slots && q.seal.ordinal !in slots)a.equip(slots.indexOf(-1),q.seal) else a
    }
    val ink get()=SeasonSeal.entries.fold(0){bits,item->
        if(item.ordinal in slots)bits or (rank(item) shl (3*item.ordinal)) else bits
    }
    val harmony get()=when{
        -1 in slots->"两枚不同季印可以合鸣"
        slots[0]/2==slots[1]/2->"同季 · 上砧时获得 1 枚火种"
        slots[0]%2==slots[1]%2->"同晖 · 上砧时额外蓄能 1 格"
        else->"昼夜 · 上砧时起始剑值提高 8%"
    }
}
internal val ForgeGame.orderSlip get()=SeasonOrder.all.getOrNull(seasonOrder)
internal fun ForgeGame.ink(k:SeasonSeal)=(seasonInk ushr (k.ordinal*3)) and 7
internal fun readSeasonInk(raw:Int):Int {
    val ranks=List(8){(raw ushr (3*it)) and 7}
    return if(ranks.count{it>0}<=2 && ranks.max()<=4)raw and 0xFFFFFF else 0
}
internal fun ForgeGame.seasonStart(book:SeasonBook):ForgeGame{
    if(phase!=Phase.FORGE || strikes!=0)return this
    val q=orderSlip?.takeIf{book.open(it.id) && it.ore.ordinal==ore && it.method==method}
    val cast=copy(seasonOrder=q?.id ?: -1,seasonInk=book.ink,look=q?.style(look) ?:look)
    val (a,b)=book.slots
    val pair=a>=0 && b>=0
    val day=pair && a/2==b/2
    val light=pair && !day && a%2==b%2
    return cast.copy(charge=minOf(10,charge+cast.ink(SeasonSeal.BUD)+(if(light)1 else 0)+
            (if(q!=null && hammerVariant==42)2 else 0)),
        ward=ward || pair && hammerVariant==44,
        bonus=minOf(8,bonus+if(day)1 else 0),value=if(pair && !light && !day)value.percent(108) else value,
        spotLane=if(cast.ink(SeasonSeal.SNOW)>0)2 else spotLane,
        last=when{
            q!=null->"四时 · ${q.title}   ${q.brief}"
            orderSlip!=null->"用料或火候改变，本件按普通作品锻造，可在下一件重接。"
            else->last
        })
}

internal fun ForgeLedger.signSeason():ForgeLedger{
    val q=game.orderSlip ?:return this
    val before=account.archive.seasons
    if(game.phase!=Phase.FORGE || q.missing(game)!=null || !before.open(q.id))return this
    val after=before.record(q)
    val first=after!=before
    val look=q.style(game.look)
    val book=account.archive.learned(look).copy(seasons=after)
    val reward=if(first)q.payment else 0
    val note=if(first)"${q.seal.title}升至 ${after.rank(q.seal)} 阶 · 金币 +$reward · 印章 +1" else "再次落款，已收录器谱"
    val lotus=game.hammerVariant==43
    val price=if(lotus)game.value.percent(112) else game.value
    return ForgeLedger(game.copy(look=look,value=price,best=maxOf(game.best,price),seasonOrder= -2,
        last="${q.title} · $note"+if(lotus)" · 莲心升值 12%" else ""),
        account.copy(coins=account.coins+reward.toBigInteger(),archive=book).earn(if(first)1 else 0))
}
