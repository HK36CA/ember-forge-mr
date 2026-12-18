package com.pondledger.mr

/** No strike RNG, prices or timing checks here. Resolve only after the hammer has registered. */
internal fun ForgeGame.finishVerse(before:ForgeGame,mark:Mark,precise:Boolean):ForgeGame{
    val old=before.stanza ?:return this
    if(mark==Mark.BREAK || !old.enabled || phase!=Phase.FORGE)return this
    val pending=if(strikes==6)old.draw() else old
    val k=old.next
    if(k==null || old.strict && !precise || !k.accepts(this,before.spotLane,precise,mark)){
        return if(old===pending)this else copy(stanza=pending,last=last+" · 得一张招帖")
    }
    val r=old.rank(k)
    val closing=old.beat==2
    val tail=old.ending
    val task=closing && old.passed!=day && strikes<=6 && old.task(day).fits(this,tail)
    var score=pending.copy(beat=old.beat+1)
    if(closing)score=score.copy(written=(old.written+1).coerceAtMost(999999))
    if(task)score=score.draw().copy(passed=day)
    if(closing && old.strict)score=score.draw()
    var sparks=0
    var power=0
    var time=0
    var protect=ward
    var sand=0
    var polish=if(precise && old.beat==1)3*old.study(VerseStudy.ECHO) else 0
    var repair=0
    fun energy(units:Int,milliseconds:Int=units*150){
        if(isFrenzy)time+=milliseconds else power+=units
    }
    when{
        old.beat==0 && hammerVariant==54->sparks+=2
        old.beat==1 && hammerVariant==55->protect=true
        closing && hammerVariant==56->energy(3,800)
    }
    when(k.gift){
        VerseGift.SPARK->sparks+=r
        VerseGift.ENERGY->energy(r)
        VerseGift.MONEY->Unit
        VerseGift.TIME->energy(r,r*200)
        VerseGift.SAFE->{protect=true;sparks+=r-1}
        VerseGift.POLISH->polish+=5*r
        VerseGift.SAND->sand++
        VerseGift.PURIFY->{repair+=r;polish+=3*r}
    }
    if(closing){
        when(tail){
            VerseEnding.FIRE->{sparks+=3;protect=true}
            VerseEnding.LAKE->{protect=true;repair+=dents}
            VerseEnding.FOREST->sand++
            VerseEnding.NIGHT->energy(4,800)
            VerseEnding.SUN->sparks+=2
            VerseEnding.MOON->{protect=true;energy(1)}
            VerseEnding.TREE->Unit
            VerseEnding.LIGHT->polish+=12
            VerseEnding.SPARK->{sparks++;energy(1)}
            VerseEnding.SPRAY->{repair+=2;energy(2)}
            VerseEnding.FRUIT->polish+=6
            VerseEnding.RAIN->energy(2,500)
        }
        when(tail.house){
            VerseHouse.FLAME->polish+=4*old.study(VerseStudy.FIRE)
            VerseHouse.TIDE->repair+=old.study(VerseStudy.WATER)
            VerseHouse.LEAF->Unit
            VerseHouse.SKY->energy(old.study(VerseStudy.DEEP))
        }
    }
    // One decorative bonus per step. A sword already worth many quotas never multiplies this bonus.
    val after=if(polish==0)value else value+value.min(quota).percent(polish)
    val note=if(closing)tail.title+if(task)" · 题签达成" else "" else "第${score.beat}段 · ${k.title}"
    return copy(stanza=score,ward=protect,bonus=(bonus+sparks).coerceAtMost(8),charge=(charge+power).coerceAtMost(10),
        frenzyMs=(frenzyMs+time).coerceAtMost(120000),dents=(dents-repair).coerceAtLeast(0),
        loom=loom.add(sand),value=after,best=if(after>value)best.max(after) else best,last=last+" · "+note)
}

internal fun ForgeAccount.withVerse(b:VerseBook)=if(b==archive.songs)this else copy(archive=archive.copy(songs=b))

/** Apply the account portion only on the exact strike that advanced a stanza. */
internal fun ForgeLedger.verseReward(before:ForgeGame):ForgeLedger{
    val old=before.stanza ?:return this
    val now=game.stanza ?:return this
    val k=old.next ?:return this
    if(game.phase!=Phase.FORGE || game.strikes!=before.strikes+1 || now.beat!=old.beat+1)return this
    val r=old.rank(k)
    var gold=when(k.gift){
        VerseGift.MONEY->12*r
        VerseGift.SAND->10*(r-1)
        else->0
    }
    if(old.beat==0)gold+=4*old.study(VerseStudy.OPEN)
    val book=account.archive.songs
    val mask=book.discovered or (1 shl k.ordinal)
    var b=if(mask==book.discovered)book else book.copy(discovered=mask)
    var stamps=0
    var ink=0
    if(now.beat==3){
        val end=now.ending
        val fresh=!book.knows(end)
        val trial=old.passed!=game.day && now.passed==game.day
        ink=2
        if(fresh){
            ink+=4
            stamps=1+old.study(VerseStudy.COLOR)
        }
        if(end.ordinal<4)ink+=old.study(VerseStudy.CODE)
        if(trial)ink+=3+old.study(VerseStudy.PASS)
        if(game.strikes>6)ink+=old.study(VerseStudy.LAST)
        if(old.strict)ink+=2
        gold+=when(end){
            VerseEnding.FOREST->80
            VerseEnding.TREE->45
            VerseEnding.FRUIT->25
            else->0
        }
        if(game.strikes==3)gold+=12*old.study(VerseStudy.FAST)
        if(end.house==VerseHouse.TIDE)gold+=6*old.study(VerseStudy.WATER)
        if(end.house==VerseHouse.LEAF)gold+=15*old.study(VerseStudy.GOLD)
        fun bump(n:Int,yes:Boolean=true)=if(yes)(n+1).coerceAtMost(999999) else n
        b=b.copy(ink=(b.ink+ink).coerceAtMost(999999),seen=b.seen or (1 shl end.ordinal),
            complete=bump(b.complete),tests=bump(b.tests,trial),strict=bump(b.strict,old.strict),
            quick=bump(b.quick,game.strikes==3))
    }
    val wallet=account.withVerse(b).earn(stamps)
    val paid=if(gold>0)wallet.copy(coins=wallet.coins+gold.toBigInteger()) else wallet
    val note=(if(ink>0)"  灵墨 +$ink" else "")+(if(gold>0)"  金币 +$gold" else "")+(if(stamps>0)"  印章 +$stamps" else "")
    return ForgeLedger(if(note.isEmpty())game else game.copy(last=game.last+note),paid)
}
