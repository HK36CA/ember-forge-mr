package com.pondledger.mr

/** Three techniques for puzzle boards and nine seals for new contracts, one equipped at a time. */
enum class PrismSkill(val title:String,val effect:String) {
    FOCUS("独照","刻印时只改变当前一格。每级每道可用一次。"),
    LENS("明眸","契约中每级缩短 10% 注视锁定时间。"),
    SALT("霜甲","每级让损伤后保留的剑值增加 4%，上限 98%。"),
    QUIET("静雪","每级减少 1 张损伤签。"),
    ANCHOR("定风","刻印时暂停一次移位。每级每道可用一次。"),
    TRADE("云商","每级增加 4% 售出所得。"),
    MAP("流云","每级增加 12% 每日委托酬金。"),
    CALM("顺风","每级为每件作品的第一轮入神增加 0.25 秒。"),
    REVERSE("逆火","刻印时倒转日月变化方向。每级每道可用一次。"),
    COAL("熔芯","新胚上砧时每级增加 1 格蓄能。"),
    BLAZE("赤芒","龙晶矿的大成功每级增加 2 签。"),
    ECHO("余晖","第三锤起连续精准时，每级多 3 张大成功签。");

    val family get()=ordinal/4
    val technique get()=ordinal%4==0
    val chapter get()=ordinal%4+1
}

data class PrismSeal(val skill:PrismSkill?=null,val grade:Int=0) {
    fun rank(type:PrismSkill)=if(type==skill)grade.coerceIn(0,3) else 0
    val title get()=if(skill==null)"未佩印" else "${skill.title} $grade 阶"
}

/** The letters are moves, not trusted scores or target states. Replaying at most a few turns
 * rebuilds the exact position and lets a player undo the last physical strike. */
data class PrismRun(val key:Int,val lead:String="",val moves:String="",val hints:Boolean=false) {
    val part get()=if(lead.isEmpty())0 else 1
    internal val plate get()=PrismRoute.plate(key,part)
    internal val code:Int by lazy {
        val p=plate
        moves.fold(p.start) { state,ch ->
            val step=ch-'A'
            p.rule.step(state,step%5,step/5)
        }
    }
    val solved get()=code==plate.target
    val locked get()=solved || moves.length>=plate.par+6
    val cleared get()=part==1 && solved
    val count get()=moves.length+lead.length
    val par get()=PrismRoute.plate(key,0).par+PrismRoute.plate(key,1).par
    val stars get()=when {
        !cleared->0
        count<=par && !hints->3
        count<=par+3->2
        else->1
    }
    fun used(spell:Int)=moves.count { (it-'A')/5==spell }
    internal fun step(lane:Int,spell:Int,book:PrismBook):PrismRun {
        if(locked || lane !in 0..4 || spell !in 0..3)return this
        if(spell>0 && (used(spell)>=book.rank(PrismSkill.entries[(spell-1)*4]) ||
                (spell==2 && plate.rule.wind==0)))return this
        return copy(moves=moves+('A'+(spell*5+lane)))
    }
    fun next()=if(part==0 && solved)copy(lead=moves,moves="") else this
    fun undo()=if(moves.isEmpty())this else copy(moves=moves.dropLast(1))
}

data class PrismBook(
    val medals:List<Int> = List(PrismRoute.COUNT){0},
    val ranks:List<Int> = List(PrismSkill.entries.size){0},
    val equipped:PrismSkill?=null,
    val attempts:Map<Int,PrismRun> = emptyMap(),
    val last:Int=0
) {
    val stars get()=medals.sum()
    val dust get()=stars-ranks.sumOf { it*it }
    fun rank(skill:PrismSkill)=ranks[skill.ordinal]
    fun unlocked(key:Int)=when {
        key !in medals.indices->false
        key>=PrismRoute.CHAPTERS -> medals[key-PrismRoute.CHAPTERS]>0
        key%6==0->true
        else->medals[key-1]>0
    }
    fun ready(skill:PrismSkill)=medals[skill.family*6+skill.chapter-1]>0
    fun price(skill:PrismSkill)=rank(skill)*2+1
    val seal get()=equipped?.takeIf{ !it.technique && rank(it)>0 }?.let{PrismSeal(it,rank(it))} ?: PrismSeal()
    fun study(skill:PrismSkill):PrismBook {
        if(!ready(skill) || rank(skill)>=3 || price(skill)>dust)return this
        val newRanks=ranks.toMutableList()
        newRanks[skill.ordinal]++
        return copy(ranks=newRanks,equipped=if(!skill.technique && equipped==null)skill else equipped)
    }
    fun equip(skill:PrismSkill?)=when {
        skill==null->copy(equipped=null)
        skill.technique || rank(skill)==0->this
        else->copy(equipped=skill)
    }
    fun refund()=copy(ranks=List(ranks.size){0},equipped=null)
    fun track(run:PrismRun):PrismBook {
        if(!unlocked(run.key) || run.cleared)return this
        return copy(attempts=attempts+(run.key to run),last=run.key)
    }
}

internal data class PrismResult(val run:PrismRun,val dust:Int,val coins:Int,val stamps:Int,val trophy:String?)

internal fun ForgeAccount.engrave(run:PrismRun):Pair<ForgeAccount,PrismResult>? {
    if(!prism.unlocked(run.key) || !run.cleared) return null
    val key=run.key
    val old=prism.medals[key]
    val gain=(run.stars-old).coerceAtLeast(0)
    val bonus=if(PrismRoute.advanced(key))2 else 1
    val fee=gain*bonus*(60+PrismRoute.section(key)*40)
    val stamps=if(old<3 && run.stars==3)bonus else 0
    val medals=prism.medals.toMutableList().apply { this[key]=maxOf(old,run.stars) }
    val next=prism.copy(medals=medals,attempts=prism.attempts-key,last=key)
    val id="prism:$key"
    val gift=if(old==0 && key%6==5 && collection.none { it.id==id }){
        val family=PrismRoute.world(key)
        val model=BladeLook(332879L+key,if(bonus==2)8 else listOf(5,0,4)[family],
            if(bonus==2)listOf(4,7,6)[family] else listOf(6,5,7)[family])
        CollectedSword(id,PrismRoute.label(key)+" · "+model.formName,6,run.stars.toBigInteger(),
            family,model,makerMarks=run.count)
    }else null
    val settled=copy(prism=next,coins=coins+fee.toBigInteger(),
        collection=if(gift!=null)listOf(gift)+collection else collection,
        displaySwordId=gift?.id ?: displaySwordId).earn(stamps)
    return settled to PrismResult(run,gain,fee,stamps,gift?.name)
}
