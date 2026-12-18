package com.pondledger.mr

enum class CraftRole(val title:String,val art:String,val description:String) {
    SMITH("锻炉师","转焰","接下来 2 / 4 / 6 锤，损毁签改为维持，损伤签改为成功。不会消耗护印。"),
    SEER("观星师","点星","下 1 / 2 / 3 次精准锤，把维持签变为成功，成功签变为大成功。失准不扣次数。"),
    BROKER("行商","续单","交完首单，可再接一个不同的委托，酬金按标准的 60% / 80% / 100% 结算。"),
    CURATOR("典藏师","留影","本件达到 6 / 4 / 2 锤后，可以保存一份留影到藏剑架。原作继续锻造。")
}

enum class CareerGoal(val title:String,val guide:String,val badge:ForgeAchievement){
    FIRST("开炉","拿矿上砧，敲出器型。",ForgeAchievement.FIRST_STRIKE),
    POLISH("精饰","同一件作品打满六锤。",ForgeAchievement.FINISHED),
    HEAT("沸腾","蓄满十格后再敲一锤，进入入神。",ForgeAchievement.FRENZY),
    TEMPER("淬印","达到淬印条件后选一种印记。",ForgeAchievement.TEMPERED),
    SOCKET("锤芯","在商店给装备的锤子装一枚锤芯。",ForgeAchievement.SOCKET),
    CHORUS("和鸣","一把锤的三槽各装一枚同系锤芯。",ForgeAchievement.CHORUS),

    PRISM("刻印","在五曜刻印通过第一道星盘。",ForgeAchievement.STARCHASER),
    RHYTHM("旋律","星轨试炼正式曲目取得一星。",ForgeAchievement.STARDUST),
    FOCUS("凝神","一份契约内累计精准十二锤。",ForgeAchievement.PRECISE),
    STREAK("连星","同一件作品连续五锤精准。",ForgeAchievement.CHAIN),
    NOTES("绝奏","在任意一条星轨取得三星。",ForgeAchievement.VIRTUOSO),
    SEAL("星砂","在五曜刻印将一项技艺升到三阶。",ForgeAchievement.STAR_LORE),

    ORDER("首单","按今日委托的要求锻造，再进贡。",ForgeAchievement.COMMISSION),
    HAMMER("开张","卖作品赚金币，买一款新锤子。",ForgeAchievement.HAMMER),
    URGENT("加急","当天取第一块矿前改接加急单并交付。",ForgeAchievement.RUSH),
    PAID("守约","连续三天交够贡额。",ForgeAchievement.FAITHFUL),
    LETTER("回信","追踪并完成一封旅人来信。",ForgeAchievement.INK),
    OATH("立誓","在誓约挑战中完成任意等级契约。",ForgeAchievement.WITNESS),

    COLLECT("留念","敲出器型后，在锻造台选择永久收藏。",ForgeAchievement.COLLECTOR),
    LIGHT("花灯","花灯卷任一器型打满六锤或收藏。",ForgeAchievement.LIGHT_SHOW),
    EXHIBIT("布展","带三件馆藏去百器巡展，获得一星。",ForgeAchievement.OPENER),
    FORM("异形","藏剑架上集齐四种器型。",ForgeAchievement.FOUR_FORMS),
    ALBUM("成册","通过精饰或收藏点亮八格器谱。",ForgeAchievement.PATTERNS),
    TOUR("满座","四座展馆分别获得至少六星。",ForgeAchievement.CURATOR);

    val role get()=CraftRole.entries[ordinal/6]
    val bit get()=1 shl ordinal
    val coins get()=listOf(35,55,120,225,500,1200)[ordinal%6]
    val stamps get()=1+ordinal%6/2
}

data class CareerBook(val claimed:Int=0,val chosen:Int= -1) {
    fun done(g:CareerGoal)=claimed and g.bit!=0
    fun count(r:CraftRole)=Integer.bitCount((claimed ushr (6*r.ordinal)) and 63)
    fun rank(r:CraftRole)=count(r)/2
    val role get()=CraftRole.entries.getOrNull(chosen)?.takeIf{rank(it)>0}
    val shift get()=role?.let{CraftShift(it.ordinal,rank(it))} ?: CraftShift()
}

internal fun ForgeAccount.readyGoals()=CareerGoal.entries.filter{it.badge in achievements && !career.done(it)}
internal fun ForgeAccount.claimCareer(role:CraftRole):ForgeAccount{
    val goals=readyGoals().filter{it.role==role}
    if(goals.isEmpty())return this
    val book=career.copy(claimed=goals.fold(career.claimed){mask,g->mask or g.bit})
    return copy(coins=coins+goals.sumOf{it.coins}.toBigInteger(),career=book).earn(goals.sumOf{it.stamps})
}

data class CraftShift(val id:Int= -1,val level:Int=0,val used:Boolean=false,val left:Int=0) {
    val role get()=CraftRole.entries.getOrNull(id)?.takeIf{level in 1..3}
    val secondOrder get()=role==CraftRole.BROKER && used
    val copyAt get()=8-2*level
    val rate get()=40+level*20
    val max get()=when(role){
        CraftRole.SMITH->level*2
        CraftRole.SEER->level
        CraftRole.BROKER->1
        else->0
    }
    fun checked()=if(role==null)CraftShift() else copy(left=if(used)left.coerceIn(0,max) else 0)
    fun hit(precise:Boolean)=if(left>0 && (role==CraftRole.SMITH || (role==CraftRole.SEER && precise)))copy(left=left-1) else this
    fun resolve(lot:Lot,precise:Boolean):Lot {
        if(left<=0)return lot
        val w=lot.weights
        return when{
            role==CraftRole.SMITH->Lot(listOf(0,0,w[2]+w[0],w[3]+w[1],w[4]))
            role==CraftRole.SEER && precise->Lot(listOf(w[0],w[1],0,w[2],w[4]+w[3]))
            else->lot
        }
    }
}

internal val ForgeGame.canInvoke get()=!shift.used && when(shift.role) {
    null->false
    CraftRole.CURATOR->phase==Phase.FORGE && strikes>=shift.copyAt
    CraftRole.BROKER->(commissionPaid || tournament && gala.sent>0 || airborne && air.total>0) && (phase==Phase.FORGE || (phase==Phase.MATERIAL && !council))
    else->phase==Phase.FORGE
}
internal fun ForgeLedger.invokeRole():ForgeLedger{
    val s=game.shift
    val role=s.role ?:return this
    if(!game.canInvoke)return this
    if(game.tournament && role==CraftRole.BROKER){
        return copy(game=game.copy(shift=s.copy(used=true,left=0),loom=game.loom.add(s.level),
            last="行商补给 · 获得 ${s.level} 份炉砂。"))
    }
    if(game.airborne && role==CraftRole.BROKER){
        val a=game.air
        return copy(game=game.copy(shift=s.copy(used=true,left=0),air=a.copy(bolts=a.bolts+s.level),
            last="行商补给 · 获得 ${s.level} 枚铆钉。"))
    }
    val active=s.copy(used=true,left=s.max)
    val next=game.copy(shift=active)
    if(role==CraftRole.CURATOR){
        val trace=CollectedSword("sketch:"+java.util.UUID.randomUUID(),"留影 · "+game.swordName,
            game.grade,game.value,game.ore,game.look,game.day,game.bladePrecisionHits,game.temper)
        return ForgeLedger(next.copy(last="留影入架 · 原作仍在砧上。"),account.copy(
            collection=listOf(trace)+account.collection,displaySwordId=trace.id,archive=account.archive.learned(trace.look)))
    }
    val line=when(role){
        CraftRole.SMITH->"转焰 · 接下来 ${s.max} 锤损毁转维持，损伤转成功。"
        CraftRole.SEER->"点星 · 接下来 ${s.max} 次精准锤，维持升成功，成功升大成功。"
        else->"续单 · ${next.commission.title}，${next.commission.requirement}。"
    }
    return copy(game=next.copy(last=line))
}
