package com.pondledger.mr

import kotlin.random.Random

enum class Judge(val title:String,val school:String,val bonus:String,val epigraph:String){
    ANVIL("铜山翁","铁衣","磁铁矿上砧自带护印。","先让胚子站稳了，再谈颜色。"),
    KITE("青翎","飞羽","第三次精准命中后存两枚火种。","先听见落点，再落锤。"),
    SUN("赤霄","焰阳","烈火上砧多三格入神蓄能。","让炉火跟着你的呼吸走。"),
    WAVE("泷月","流波","淬印后返还三格蓄能。","潮水退去，留下的纹路最诚实。"),
    GEM("琢星","宝相","星银与龙晶上砧时存两枚火种。","透着光的那一面，留给观众。"),
    COURT("昭仪","凤台","精饰送评额外加十二分。","让每一件作品，都有值得记住的地方。");
    val hammerId get()="hammer-${33+ordinal}"
    val glaze get()=StarGlaze.COPPER_CLOUD.ordinal+ordinal
}

enum class Brief(val nameplate:String,val requirement:String,val accepts:(ForgeGame)->Boolean){
    FOUNDATION("山门试作","用磁铁矿，至少敲 3 锤",{it.ore==0 && it.strikes>=3}),
    CALM("慢火","文火完成 6 锤精饰",{it.method==ForgeMethod.STEADY && it.strikes>=6}),
    IRON("铁衣出山","磁铁矿精饰，品级至少 +4",{it.ore==0 && it.strikes>=6 && it.grade>=4}),
    THREE("风中取点","至少 3 次精准命中",{it.bladePrecisionHits>=3}),
    CHAIN("连珠","交件时保持 4 连精准",{it.chain>=4}),
    ARROW("长空","至少 5 次精准，交件时保持 2 连",{it.bladePrecisionHits>=5 && it.chain>=2}),
    RED("炉膛生花","烈火锻造，品级至少 +6",{it.method==ForgeMethod.BRIGHT && it.grade>=6}),
    LIGHT("日出","入神过的精饰作品",{it.frenzyCount>0 && it.strikes>=6}),
    DAWN("烈阳","用烈火入神，至少 4 次精准",{it.method==ForgeMethod.BRIGHT && it.frenzyCount>0 && it.bladePrecisionHits>=4}),
    LAKE("春水","精饰并附上任意淬印",{it.strikes>=6 && it.temper!=Temper.NONE}),
    RIVER("赤霞映水","赤日金印，至少 4 次精准",{it.temper==Temper.SUN && it.bladePrecisionHits>=4}),
    SEA("千层潮","潮汐护印，精饰且品级至少 +6",{it.temper==Temper.TIDE && it.grade>=6 && it.strikes>=6}),
    SILVER("星砂","星银矿精饰且品级至少 +8",{it.ore==1 && it.strikes>=6 && it.grade>=8}),
    GLOW("龙影","龙晶矿，至少 5 次精准",{it.ore==2 && it.bladePrecisionHits>=5}),
    CROWN("宝冠","星银矿或龙晶矿，品级 +10 且有淬印",{it.ore!=0 && it.grade>=10 && it.temper!=Temper.NONE}),
    RIBBON("绣绶","8 锤之内精饰，至少 4 次精准",{it.strikes in 6..8 && it.bladePrecisionHits>=4}),
    THRONE("登阶","入神过，品级至少 +10 且有淬印",{it.frenzyCount>0 && it.grade>=10 && it.temper!=Temper.NONE}),
    GRAND("凤鸣九霄","品级 +12、至少 6 次精准、有淬印",{it.grade>=12 && it.bladePrecisionHits>=6 && it.temper!=Temper.NONE});
    val judge get()=Judge.entries[ordinal/3]
    val decisive get()=ordinal%3==2
}

enum class GalaCard(val title:String,val rule:String,val score:(ForgeGame)->Int){
    MAGNET("黑金","磁铁矿 +10",{if(it.ore==0)10 else 0}),
    CLEAN("无瑕","精饰且无损伤记录 +11",{if(it.strikes>=6 && it.dents==0)11 else 0}),
    STEADY("文火帖","文火 +9",{if(it.method==ForgeMethod.STEADY)9 else 0}),
    REBOUND("百折","每处损伤 +5，最多 +15",{minOf(3,it.dents)*5}),
    EARLY("早钟","首件送评 +8",{if(it.gala.sent==0)8 else 0}),

    STREAK("穿云","每连击 +2，最多 +14",{minOf(7,it.chain)*2}),
    FOCUS("凝心","每 2 次精准 +3，最多 +15",{minOf(5,it.bladePrecisionHits/2)*3}),
    EXACT("风眼","正好敲 6 锤 +12",{if(it.strikes==6)12 else 0}),
    FLY("轻羽","精饰且全精准 +19",{if(it.strikes>=6 && it.strikes==it.bladePrecisionHits)19 else 0}),
    CHASE("追风","末枚剑胚 +13",{if(it.blanks==1)13 else 0}),

    BRIGHT("熔芯","烈火 +11",{if(it.method==ForgeMethod.BRIGHT)11 else 0}),
    FRENZY("余晖","入神过 +9",{if(it.frenzyCount>0)9 else 0}),
    HOT("沸腾","交件时仍在入神 +14",{if(it.isFrenzy)14 else 0}),
    SPARK("火花","有火种时 +9",{if(it.bonus>0)9 else 0}),
    ROAR("火山","敲到 10 锤以上 +12",{if(it.strikes>=10)12 else 0}),

    TIDAL("安澜","潮汐护印 +14",{if(it.temper==Temper.TIDE)14 else 0}),
    SUNSET("霞照","赤日金印 +16",{if(it.temper==Temper.SUN)16 else 0}),
    SEAL("水印","任意淬印 +8",{if(it.temper!=Temper.NONE)8 else 0}),
    SPRING("清泉","无淬印的精饰作品 +9",{if(it.temper==Temper.NONE && it.strikes>=6)9 else 0}),
    LOTUS("莲心","蓄能至少 6 格 +10",{if(it.charge>=6)10 else 0}),

    LUNAR("银辉","星银矿 +11",{if(it.ore==1)11 else 0}),
    EMBER("龙眼","龙晶矿 +13",{if(it.ore==2)13 else 0}),
    FULL("宝库","至少持有 5 件遗物 +8",{if(it.relics.sum()>=5)8 else 0}),
    RARE("留色","品级至少 +12 加 13 分",{if(it.grade>=12)13 else 0}),
    CRAFT("珐琅","使用过锤技 +11",{if(it.verse.uses>0)11 else 0}),

    REPLY("应题","满足评委要求 +12",{if(it.brief.accepts(it))12 else 0}),
    DUET("对仗","本场第二件送评 +12",{if(it.gala.sent==1)12 else 0}),
    AURA("鹤仪","平锻 +11",{if(it.method==ForgeMethod.CLASSIC)11 else 0}),
    SONG("朝歌","奏完鲛宫回响 +18",{if(it.tune?.complete==true)18 else 0}),
    AUDIENCE("压轴","每位评委的第三场 +12",{if(it.brief.decisive)12 else 0});
    val family get()=Judge.entries[ordinal/5]
}

enum class GalaStudy(val title:String,val rule:String){
    DRAW("换帖","本届额外换一批候选牌／阶。"),
    SPARE("备料","每阶可在本届损毁后补一枚剑胚。"),
    ENERGY("候场","本场首枚剑胚增加 1 格蓄能／阶。"),
    INK("点题","符合评委要求多得 2 分／阶。"),
    CLOCK("余裕","每件作品可再落一锤／阶。"),
    MARGIN("补白","非决胜场差距不超过每阶 3 分时可补足晋级。"),
    FUND("赞助","晋级奖金每阶增加 15%。"),
    SAND("细砂","每过一位评委，获得 1 份炉砂／阶。"),
    LUCK("彩头","每场首件精饰送评作品多得 2 分／阶。")
}

enum class Division(val title:String,val need:Int,val rate:Int){
    COPPER("青铜擂",0,100),SILVER("白银擂",12,136),GOLD("鎏金擂",30,183)
}

/** Draft and current round. The shuffled pool uses a separate seed, independent of forge luck. */
data class Gala(
    val seed:Long=0,val division:Division=Division.COPPER,val school:Judge=Judge.ANVIL,
    val deck:List<Int> = emptyList(),val ranks:List<Int> = List(GalaStudy.entries.size){0},
    val redraws:Int=0,val sent:Int=0,val fulfilled:Boolean=false,val fine:Boolean=false,
    val wins:List<Int> = emptyList()
){
    fun level(s:GalaStudy)=ranks[s.ordinal]
    fun held(j:Judge)=deck.count{it/5==j.ordinal}
    fun set(j:Judge)=held(j)>=3
    val strikeLimit get()=12+level(GalaStudy.CLOCK)
    val remaining get()=2+level(GalaStudy.DRAW)-redraws
    val points get()=wins.sum()
    val focus get()=Brief.entries[wins.size.coerceAtMost(17)]
    fun deal():List<GalaCard>{
        val pool=GalaCard.entries.filter{it.ordinal !in deck}
        var shown=emptyList<GalaCard>()
        repeat(redraws+1){pass->
            val options=pool.shuffled(Random(seed+deck.size*24971L+pass*38053L))
            val fresh=options.filter{it !in shown}
            val prime=fresh.firstOrNull{it.family==school} ?: fresh.first()
            val request=fresh.firstOrNull{it.family==focus.judge && it!=prime} ?: fresh.first{it!=prime}
            shown=listOf(prime,request,fresh.first{it!=prime && it!=request})
        }
        return shown
    }
}

data class GalaBook(
    val stars:List<Int> = List(54){0},val ranks:List<Int> = List(GalaStudy.entries.size){0},
    val learned:Int=0,val podiums:Int=0
){
    val total get()=stars.sum()
    val credits get()=total-ranks.sumOf{it*(it+1)/2}
    fun open(d:Division)=total>=d.need
    fun track(d:Division)=stars.subList(d.ordinal*18,d.ordinal*18+18)
    fun badge(j:Judge)=Division.entries.maxOf{d->track(d).subList(j.ordinal*3,j.ordinal*3+3).sum()}
    fun learned(c:GalaCard)=learned and (1 shl c.ordinal)!=0
    fun study(s:GalaStudy):GalaBook{
        val rank=ranks[s.ordinal]
        if(rank>=3 || credits<=rank)return this
        return copy(ranks=ranks.toMutableList().apply{this[s.ordinal]++})
    }
    fun record(d:Division,round:Int,mark:Int):GalaBook{
        val id=d.ordinal*18+round-1
        return copy(stars=stars.toMutableList().apply{this[id]=maxOf(this[id],mark)},
            podiums=if(round==18)(podiums+1).coerceAtMost(999999) else podiums)
    }
}

internal val ForgeGame.tournament get()=days==18
internal val ForgeGame.brief get()=Brief.entries[(day-1).coerceIn(0,17)]
internal val ForgeGame.pickingCard get()=tournament && phase==Phase.MATERIAL && held<0 && gala.deck.size<day
internal val ForgeGame.galaEnergy get()=if(!tournament)0 else
    (if(blanks==3)gala.level(GalaStudy.ENERGY) else 0)+(if(method==ForgeMethod.BRIGHT && gala.set(Judge.SUN))3 else 0)
internal val ForgeGame.outOfHits get()=tournament && strikes>=gala.strikeLimit
private val targets=listOf(51,64,80,93,101,111,116,123,131,137,143,150,156,161,166,171,178,186)
internal val ForgeGame.galaGoal get()=targets[brief.ordinal]*gala.division.rate/100
internal val ForgeGame.galaCap get()=when {
    day<4 -> 999
    day<10 -> (galaGoal*74+99)/100
    day<16 -> (galaGoal*62+99)/100
    gala.division==Division.GOLD -> (galaGoal*46+99)/100
    else -> (galaGoal*56+99)/100
}

internal fun ForgeLedger.pickCard(c:GalaCard):ForgeLedger{
    val g=game
    if(!g.pickingCard || c !in g.gala.deal())return this
    val chosen=g.gala.copy(deck=g.gala.deck+c.ordinal)
    val message=if(chosen.held(c.family)==3)" · ${c.family.school}成套，${c.family.bonus}" else ""
    val book=account.archive.gala
    val next=book.copy(learned=book.learned or (1 shl c.ordinal))
    return ForgeLedger(g.copy(gala=chosen,last="得「${c.title}」 ${c.rule}$message"),
        account.copy(archive=account.archive.copy(gala=next)))
}
internal fun ForgeGame.swapCards()=if(pickingCard && gala.remaining>0)
    copy(gala=gala.copy(redraws=gala.redraws+1),last="换帖 · 本届还可换 ${gala.remaining-1} 次") else this

/** Fixed judging scale keeps coin multipliers and repeat sales independent of match progression. */
internal data class Judgement(val craft:Int,val task:Int,val cards:Int,val extras:Int,val limit:Int){
    val raw get()=craft+task+cards+extras
    val score get()=minOf(raw,limit)
}
internal val ForgeGame.judgement:Judgement get(){
    if(strikes==0 || phase!=Phase.FORGE)return Judgement(0,0,0,0,galaCap)
    val craft=minOf(12,grade)*2+minOf(8,bladePrecisionHits)*3+minOf(2,strikes/3)*6
    val task=if(brief.accepts(this))18+gala.level(GalaStudy.INK)*2 else 0
    val boost=gala.deck.sumOf{GalaCard.entries[it].score(this)}
    val cards=if(boost<=40)boost else 40+(boost-40)/3
    val extras=if(strikes<6)0 else (if(gala.set(Judge.COURT))12 else 0)+(if(!gala.fine)gala.level(GalaStudy.LUCK)*2 else 0)
    return Judgement(craft,task,cards,extras,galaCap)
}
internal fun ForgeGame.sendJudges():ForgeGame{
    if(!tournament || phase!=Phase.FORGE || strikes==0 || gala.deck.size!=day)return this
    val tally=judgement
    val gain=tally.score.toBigInteger()
    val record=gala.copy(sent=gala.sent+1,fulfilled=gala.fulfilled || tally.task>0,fine=gala.fine || strikes>=6)
    return copy(gala=record,tribute=tribute+gain,lifetime=lifetime+gain)
        .spendSword("${brief.judge.title}给出 ${tally.score} 分"+(if(tally.task>0)" · 应题成功" else "")+
            if(tally.raw>tally.score)" · 单件封顶" else "")
}
internal val ForgeGame.qualified get()=tournament && if(brief.decisive)gala.fulfilled && paid
    else tribute+(3*gala.level(GalaStudy.MARGIN)).toBigInteger()>=quota
internal val ForgeGame.galaStars get()=if(!qualified)0 else
    1+(if(gala.fulfilled)1 else 0)+(if(tribute*4.toBigInteger()>=quota*5.toBigInteger())1 else 0)
internal val ForgeGame.galaPrize get()=if(qualified)(30+day*13)*gala.division.rate*(100+15*gala.level(GalaStudy.FUND))*galaStars/10000 else 0
internal val ForgeGame.galaSand get()=if(!qualified)0 else 1+if(brief.decisive)gala.level(GalaStudy.SAND) else 0

internal fun ForgeAccount.claimGalaTools():ForgeAccount{
    val free=Judge.entries.filter{archive.gala.badge(it)>=5 && it.hammerId !in ownedSkins}
    return if(free.isEmpty())this else copy(ownedSkins=ownedSkins+free.map{it.hammerId})
}

internal fun ForgeLedger.finishMatch():ForgeLedger{
    val g=game
    if(!g.tournament || g.phase!=Phase.DUSK)return this
    val a=g.gala
    if(!g.qualified){
        val lost=g.anger+1
        val reason=if(g.brief.decisive && !a.fulfilled)"缺少应题作品" else "总分不足"
        val result=if(lost>=3)g.copy(phase=Phase.LOST,anger=3,last="止步第 ${g.day} 场 · $reason")
            else g.nextMatch(a,g.day,lost,"$reason · 保留牌组重赛，剩 ${3-lost} 次机会。")
        return copy(game=result)
    }
    val stars=g.galaStars
    val history=account.archive.gala
    val after=history.record(a.division,g.day,stars)
    val wallet=account.copy(archive=account.archive.copy(gala=after),coins=account.coins+g.galaPrize.toBigInteger()).earn(stars).claimGalaTools()
    val gift=if(wallet.ownedSkins!=account.ownedSkins)" · 赠锤${HammerCraft[33+g.brief.judge.ordinal].title}" else ""
    val unlock=if(after.badge(g.brief.judge)>=7 && history.badge(g.brief.judge)<7)
        " · 解锁${StarGlaze.entries[g.brief.judge.glaze].title}" else ""
    val result="第 ${g.day} 场 $stars 星，+${g.galaPrize} 金币 +${g.galaSand} 炉砂$gift$unlock"
    val win=a.copy(wins=a.wins+stars)
    val paid=g.copy(loom=g.loom.add(g.galaSand))
    val next=if(g.day==18)paid.copy(phase=Phase.WON,gala=win,last=result)
        else paid.nextMatch(win,g.day+1,g.anger,result).copy(shift=wallet.career.shift,seat=wallet.archive.letters.seat())
    return ForgeLedger(next,wallet)
}
