package com.pondledger.mr

/** Each beast has two trials per difficulty. IDs are persisted, never shuffled in-place. */
enum class Guardian(val title:String){
    BIRD("朱羽"),SHELL("玄甲"),FAWN("青麟"),STAR("星豹");
    val form get()=24+ordinal
    val color get()=StarGlaze.entries[StarGlaze.FIREBIRD.ordinal+ordinal]
    val treasure get()=BladeLook.names[form]
    fun gift(n:Int)=when(this){
        BIRD->"起炉蓄能 +${2+n}"
        SHELL->"护印一次"+if(n>0)"，蓄能 +$n" else ""
        FAWN->"初始剑值 +${20+10*n}%"
        STAR->"前 ${2+n} 锤标记居中"
    }
}

enum class RelayTrial(val title:String,val ask:String,val ok:(ForgeGame)->Boolean){
    LIGHT("点火","烈火起炉",{it.method==ForgeMethod.BRIGHT}),
    HEAT("开炉","至少 1 次精准",{it.bladePrecisionHits>=1}),
    IRON("藏锋","使用磁铁矿",{it.ore==0}),
    COOL("晚风","文火起炉",{it.method==ForgeMethod.STEADY}),
    MOON("银辉","使用星银矿",{it.ore==1}),
    REST("安澜","平锻起炉",{it.method==ForgeMethod.CLASSIC}),
    GAZE("寻星","至少 2 次精准",{it.bladePrecisionHits>=2}),
    STREAK("追光","交付时连准 ≥ 2",{it.chain>=2}),
    GLOW("破晓","本件进入过入神",{it.frenzyCount>0}),
    CRYSTAL("火晶","龙晶矿，品级 ≥ 4",{it.ore==2 && it.grade>=4}),
    PURE("净水","交付时没有损伤记录",{it.dents==0}),
    TIDE("潮歌","持有护印或已刻潮汐印",{it.ward || it.temper==Temper.TIDE}),
    SUMMER("繁茂","品级达到 6",{it.grade>=6}),
    BLOOM("春光","至少 3 次精准，品级 ≥ 4",{it.bladePrecisionHits>=3 && it.grade>=4}),
    EVEN("星桥","交付时连准 ≥ 3",{it.chain>=3}),
    DUSK("流星","至少 4 次精准",{it.bladePrecisionHits>=4}),
    FIRE("烈阳","烈火起炉，最近一次入神有精准",{it.method==ForgeMethod.BRIGHT && it.frenzyPrecision>=1}),
    SUN("金乌","赤日印，品级 ≥ 7",{it.temper==Temper.SUN && it.grade>=7}),
    CALM("滴水","无损伤记录，至少 4 次精准",{it.dents==0 && it.bladePrecisionHits>=4}),
    PEARL("珠帘","星银矿，交付时仍有护印",{it.ore==1 && it.ward}),
    CROWN("参天","品级达到 12",{it.grade>=12}),
    SHINE("玉叶","封存宝石，品级 ≥ 8",{it.look.inset!=0 && it.grade>=8}),
    BEAM("飞瀑","交付时连准 ≥ 5",{it.chain>=5}),
    SKY("星罗","精准 ≥ 5 次，带任意淬印",{it.bladePrecisionHits>=5 && it.temper!=Temper.NONE});

    val beast get()=Guardian.entries[ordinal/2%4]
    val tier get()=ordinal/8
    val hits get()=4+tier
    val price get()=when(tier){0->2;1->4;else->7}
    val need get()="${hits} 锤起 · $ask"
    fun passes(g:ForgeGame)=g.strikes>=hits && ok(g)
}

enum class RelayStudy(val title:String,val detail:String){
    FIRE("赤翎","朱羽祝福每阶多蓄能 1 格。"),
    SHIELD("水纹","玄甲祝福每阶附带 1 格蓄能。"),
    GROW("木华","青麟祝福每阶让初始剑值多加 10%。"),
    NIGHT("星环","星豹祝福每阶多保持居中 1 锤。"),
    TURN("引路","每件选题时可以额外再换一组／阶。"),
    KEEP("护薪","失约时保住待收余火的 20%／阶，向下取整。"),
    GOLD("商队","每次应约成功立即获得 10 金币／阶。"),
    DEEP("登峰","最难一列应约成功，额外存 1 余火／阶。"),
    FRESH("初见","每次首次完成一种题目，多得 2 余火／阶。升级后补领。"),
    THREE("齐鸣","三连完成后多领 1 枚印章／阶。"),
    SAND("飞砂","三连完成后本契约多得 1 炉砂／阶。"),
    WILD("灵犀","三连交付有三种不同守护灵，多领 2 余火／阶。")
}

data class RelayBook(
    val coal:Int=0,val trials:Int=0,val crests:Int=0,val successes:Int=0,
    val rounds:Int=0,val banked:Int=0,val hardest:Int=0,
    val skills:List<Int> = List(RelayStudy.entries.size){0}
){
    val kinds get()=Integer.bitCount(trials)
    val badges get()=Integer.bitCount(crests)
    fun found(t:RelayTrial)=trials and (1 shl t.ordinal)!=0
    fun affinity(beast:Guardian)=RelayTrial.entries.count{it.beast==beast && found(it)}
    fun badge(mask:Int)=crests and (1 shl mask)!=0
    fun rank(k:RelayStudy)=skills[k.ordinal]
    fun buff(g:Guardian)=skills[g.ordinal]
    fun cost(k:RelayStudy)=when(rank(k)){0->3;1->7;2->12;else->0}
    fun train(k:RelayStudy):RelayBook{
        val fee=cost(k)
        if(fee<=0 || coal<fee)return this
        val refund=if(k==RelayStudy.FRESH)2*kinds else 0
        return copy(coal=(coal-fee+refund).coerceAtMost(999999),skills=skills.toMutableList().apply{this[k.ordinal]++})
    }
}

/** The same three offers survive looking away, putting ore back, pausing and reloading.
 * Drawing uses the blank seed only and never advances the forge's outcome generator. */
data class RelayRun(
    val target:Int= -1,val wins:List<Int> = emptyList(),val pending:Int=0,
    val gift:Int= -1,val centered:Int=0,val changes:Int=0,val report:String="",
    // -2 follows the normal work order, -1 shapes a surprise print, 0..3 set the motif for one piece.
    val imprint:Int= -2,val matching:Boolean=false
){
    val trial get()=RelayTrial.entries.getOrNull(target)
    val waiting get()=Guardian.entries.getOrNull(gift)
    val step get()=wins.size+1
    val mask get()=wins.fold(0){m,id->m or (1 shl RelayTrial.entries[id].beast.ordinal)}
    fun drawn(seed:Long):List<RelayTrial>{
        val pool=Guardian.entries.toMutableList()
        val rng=java.util.Random(seed xor 0x75FE278A013DL)
        java.util.Collections.shuffle(pool,rng)
        val pair=rng.nextInt(8)
        // Cycle the missing beast on every redraw, including when all three choices were viewed.
        return List(3){i->
            val b=pool[(i+changes)%4]
            RelayTrial.entries[8*i+2*b.ordinal+(((pair shr i)+changes+changes/4) and 1)]
        }
    }
    fun gain(t:RelayTrial,book:RelayBook)=t.price+wins.size+(if(t.tier==2)book.rank(RelayStudy.DEEP) else 0)
    fun retained(book:RelayBook)=pending*book.rank(RelayStudy.KEEP)/5
    fun rerolls(book:RelayBook)=(1+book.rank(RelayStudy.TURN)-changes).coerceAtLeast(0)
    fun canChoose(g:ForgeGame)=g.phase==Phase.MATERIAL && g.held<0 && !g.council
}

internal fun crestTitle(mask:Int):String{
    val single=listOf("焰冠","玄渊","千叶","星河")
    val names=Guardian.entries.filter{mask and (1 shl it.ordinal)!=0}
    return when(names.size){
        1->"同心 · "+single[names.first().ordinal]
        2->"双生 · "+names.joinToString(""){it.title.first().toString()}
        3->"三彩 · "+names.joinToString(""){it.title.first().toString()}
        else->"未结印"
    }
}
internal fun ForgeAccount.withRelay(b:RelayBook)=if(archive.relay==b)this else copy(archive=archive.copy(relay=b))
internal fun ForgeGame.selectRelay(t:RelayTrial?):ForgeGame{
    if(!relay.canChoose(this) || t!=null && t !in relay.drawn(look.seed))return this
    return copy(relay=relay.copy(target=t?.ordinal ?: -1))
}
internal fun ForgeGame.shuffleRelay(b:RelayBook):ForgeGame{
    if(!relay.canChoose(this) || relay.trial!=null || relay.rerolls(b)<=0)return this
    return copy(relay=relay.copy(changes=relay.changes+1))
}
internal fun ForgeGame.planRegalia(archive:StarArchive,mark:Int,tint:Boolean):ForgeGame{
    val spirit=relay.waiting ?:return this
    if(!relay.canChoose(this) || mark !in -2..3)return this
    if(mark== -2)return copy(relay=relay.copy(imprint= -2,matching=false))
    val level=archive.relay.affinity(spirit)
    if(orderSlip!=null || archive.cases.draft>=0 || level<2 || mark>=0 && level<6 || tint && level<4)return this
    return copy(relay=relay.copy(imprint=mark,matching=tint))
}

internal fun ForgeGame.regalia(archive:StarArchive):BladeLook?{
    val spirit=relay.waiting ?:return null
    if(orderSlip!=null || archive.cases.draft>=0 || relay.imprint !in -1..3)return null
    val level=archive.relay.affinity(spirit)
    if(level<2)return null
    return look.copy(form=spirit.form,print=if(level>=6)relay.imprint else -1,
        glaze=if(relay.matching && level>=4)spirit.color.ordinal else archive.glaze)
}

internal fun ForgeLedger.bankRelay():ForgeLedger{
    val r=game.relay
    if(r.pending==0 || r.target>=0)return this
    val b=account.archive.relay
    val paid=b.copy(coal=(b.coal+r.pending).coerceAtMost(999999),banked=(b.banked+1).coerceAtMost(999999))
    val msg="收火 · 余火 +${r.pending}"
    return ForgeLedger(game.copy(relay=r.copy(wins=emptyList(),pending=0,report=msg),last=game.last+" · "+msg),account.withRelay(paid))
}
internal fun ForgeLedger.beginRelay():ForgeLedger{
    if(game.phase!=Phase.FORGE || game.strikes!=0)return this
    val settled=bankRelay()
    val g=settled.game
    val r=g.relay
    val beast=r.waiting
    if(beast==null && r.changes==0)return settled
    val rank=if(beast!=null)settled.account.archive.relay.buff(beast) else 0
    val boost=when(beast){Guardian.BIRD->2+rank;Guardian.SHELL->rank;else->0}
    val center=if(beast==Guardian.STAR)2+rank else 0
    val echo=beast!=null && g.look.form==beast.form && g.look.glaze==beast.color.ordinal &&
        settled.account.archive.relay.affinity(beast)>=4
    val text=if(beast!=null)" · ${beast.title} ${beast.gift(rank)}" else ""
    return settled.copy(game=g.copy(relay=r.copy(gift= -1,centered=center,changes=0,imprint= -2,matching=false),
        value=if(beast==Guardian.FAWN)g.value.percent(120+10*rank) else g.value,
        ward=g.ward || beast==Guardian.SHELL || beast!=null && g.hammerVariant==61,charge=(g.charge+boost).coerceAtMost(10),
        bonus=if(echo)(g.bonus+2).coerceAtMost(8) else g.bonus,
        spotLane=if(center>0)2 else g.spotLane,last=g.last+text+if(echo)" · 同灵火种 +2" else ""))
}

/** Only a real exit from this piece can settle a trial. Bell preview and the relic menu
 * can both be cancelled. A recovered blank is still a broken piece. */
internal fun ForgeLedger.finishRelay(before:ForgeGame?):ForgeLedger{
    val old=before ?:return this
    val r=old.relay
    if(r.target<0 && r.pending==0)return this
    val closing=old.phase==Phase.DUSK && game.phase!=Phase.DUSK && game.phase!=Phase.FORGE &&
        game.phase!=Phase.GIFT && (game.day!=old.day || game.phase==Phase.WON || game.phase==Phase.LOST)
    if(closing && r.trial==null)return if(game.phase==Phase.WON || game.phase==Phase.LOST)bankRelay() else this
    val trial=r.trial ?:return this
    val spent=(old.phase==Phase.FORGE || old.phase==Phase.RELICS) &&
        (game.phase==Phase.MATERIAL || game.phase==Phase.DUSK && game.blanks==0)
    if(!spent && !closing)return this
    val b=account.archive.relay
    if(closing || old.totalStrikes!=game.totalStrikes || !trial.passes(old)){
        val kept=r.retained(b)
        val msg=when{
            closing->"提前收炉"
            old.totalStrikes!=game.totalStrikes->"作品损毁"
            else->"未达成 · ${trial.title}"
        }+if(r.pending>0)" · 保留 $kept/${r.pending} 余火" else " · 接力中止"
        val wallet=if(kept>0)account.withRelay(b.copy(coal=(b.coal+kept).coerceAtMost(999999))) else account
        return ForgeLedger(game.copy(relay=RelayRun(report=msg),last=game.last+" · "+msg),wallet)
    }
    val wins=r.wins+trial.ordinal
    val done=wins.size==3
    val mask=r.mask or (1 shl trial.beast.ordinal)
    val first=if(b.found(trial))0 else 1+2*b.rank(RelayStudy.FRESH)
    val stamp=if(done)1+b.rank(RelayStudy.THREE) else 0
    val sand=if(done)1+b.rank(RelayStudy.SAND) else 0
    val gold=10*b.rank(RelayStudy.GOLD)
    val extra=if(!done)0 else when(Integer.bitCount(mask)){
        1->8
        2->5
        else->6+2*b.rank(RelayStudy.WILD)
    }
    val newBadge=done && !b.badge(mask)
    val prize=r.pending+r.gain(trial,b)+extra+(if(newBadge)5 else 0)
    val toolCoal=if(old.hammerVariant==62)2 else 0
    val actual=toolCoal+first+if(done)prize else 0
    val allDeep=done && wins.all{RelayTrial.entries[it].tier==2}
    val book=b.copy(coal=(b.coal+actual).coerceAtMost(999999),
        trials=b.trials or (1 shl trial.ordinal),crests=if(done)b.crests or (1 shl mask) else b.crests,
        successes=(b.successes+1).coerceAtMost(999999),rounds=(b.rounds+if(done)1 else 0).coerceAtMost(999999),
        hardest=(b.hardest+if(allDeep)1 else 0).coerceAtMost(999999))
    val msg=if(done)"${crestTitle(mask)} · 余火 +$actual · 印章 +$stamp · 炉砂 +$sand"
        else "${trial.beast.title}接力 ${wins.size}/3 · 待收 $prize"+if(first>0)" · 首成 +$first" else ""
    val step=if(first==0)"" else when(book.affinity(trial.beast)){
        2->" · 可化形"+trial.beast.treasure
        4->" · 获得"+trial.beast.color.title
        6->" · "+trial.beast.title+"可选纹"
        else->""
    }
    val report=msg+step+(if(!done && toolCoal>0)" · 玉角 +2" else "")+(if(newBadge)" · 新灵印" else "")+(if(gold>0)" · 金币 +$gold" else "")
    val next=RelayRun(wins=if(done)emptyList() else wins,pending=if(done)0 else prize,
        gift=trial.beast.ordinal,report=report)
    val reward=account.withRelay(book).let{if(gold>0)it.copy(coins=it.coins+gold.toBigInteger()) else it}
    return ForgeLedger(game.copy(relay=next,last=game.last+" · "+report,loom=game.loom.add(sand)),
        if(stamp>0)reward.earn(stamp) else reward)
}
