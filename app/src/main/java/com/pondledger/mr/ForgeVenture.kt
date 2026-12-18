package com.pondledger.mr

import java.math.BigInteger

/** Permanent studies are snapshotted at signature. Plans below live in one save slot. */
enum class ForgePlan(val title:String, val family:String, val description:String, val cap:Int=2) {
    COIL("复燃风室","蓄能","每层让每块新胚多 1 格蓄能。"),
    ECHO("双响砧","蓄能","每层让每次两连精准多蓄 1 格。"),
    TIME("长明炉","蓄能","每层让入神延长 0.4 秒。"),
    TAP("点火阀","主动","每剑一次，可在 7 至 9 格时提前蓄满。",1),
    SHELL("铁胎护膜","稳锻","磁铁矿首锤起自带一次护印，不占淬印位。",1),
    COLD("回水槽","稳锻","每层让损伤多保留 4% 剑值，最多保留 98%。"),
    RETURN("余烬回收","稳锻","每天首把损毁后返还一枚剑胚。",1),
    FOLD("折叠钢","稳锻","每层让前五锤维持时多留 1 枚火种。"),
    PRISM("晶簇砧","爆发","每层让龙晶大成功多 5 签，损伤也多 2 签。"),
    PULSE("跃迁锤","爆发","每层让三连精准多留 1 枚火种。"),
    MOON("月虹淬印","淬印","解锁月虹。淬印后连续精准时，维持转为成功。",1),
    AMBER("鎏金淬印","淬印","解锁鎏金。整剑卖价再加 70%，进贡时剑值少计 20%。",1),
    WAGON("双层货车","商路","每层让出售已精饰的剑多得 22% 金币。"),
    POST("急件工位","商路","每层让加急委托酬金再增加 20%。"),
    INLAY("四象镶嵌","商路","每层让精准达到四锤的剑进贡时多计 12%。"),
    STRIKE("刻度尺","精准","每层在精准锤上加 3 张大成功签。"),
    CHILL("静水磨石","精准","每层将文火损毁权重再减 1，最低为 1，并增加 4 张成功签。"),
    FORK("分流风道","主动","每剑一次，可用 3 格蓄能换 2 枚升值火种。",1)
}

enum class RoadEffect(val label:String, val text:String) {
    FIRE("拨火人","每枚新胚多 2 格蓄能"),
    CARGO("护送银车","售剑多得 45% 金币"),
    IRON("铁卫驻扎","磁铁矿自带一次护印"),
    MARKET("渡口集市","幽商今天营业一次，出售另加 20%"),
    GLASS("借天火","入神延长 1.2 秒"),
    BARTER("急递船","普通和加急委托酬金都增加 50%"),
    MIST("泉眼","每次淬印少耗 2 格，至少花 1 格"),
    RUNE("群星指路","精准时大成功多 7 签"),
    CACHE("拾荒小队","今天多一枚剑胚"),
    SPARK("焰井","每把剑的首锤自带 2 枚升值火种"),
    CRYSTAL("晶脉喷涌","龙晶大成功多 14 签，损伤多 5 签"),
    REST("歇脚驿站","立刻消去一格龙怒")
}

internal data class Passage(val title:String, val story:String, val safe:RoadEffect, val hazard:RoadEffect)
internal val passages=listOf(
    Passage("封港","浮冰封住港口。先帮船匠生炉，还是登上最后一艘破冰船？",RoadEffect.FIRE,RoadEffect.CACHE),
    Passage("夜市","商队被困在灯塔下。修好集市，或带信使走近道。",RoadEffect.MARKET,RoadEffect.BARTER),
    Passage("石桥关","守桥人要验手艺。用铁卫的护膜稳住剑胚，或借星图追求精准。",RoadEffect.IRON,RoadEffect.RUNE),
    Passage("盐路","两支驼队在盐原分道。一支运银，一支追逐地下晶脉。",RoadEffect.CARGO,RoadEffect.CRYSTAL),
    Passage("逆风井","井水与岩浆隔壁而居。今天只能引一道进炉。",RoadEffect.MIST,RoadEffect.GLASS),
    Passage("双河关","两座城要各收一种矿。去驿站补给，或下滩多捡一枚剑胚。",RoadEffect.REST,RoadEffect.CACHE),
    Passage("失火的驿馆","接下散落的急件，或者把尚未熄灭的炉芯接回工坊。",RoadEffect.BARTER,RoadEffect.SPARK),
    Passage("悬空集市","头顶是群星，脚下是不断起落的货船。",RoadEffect.RUNE,RoadEffect.CARGO),
    Passage("镜湖关","湖面倒映出最后的淬印。汲取泉水，或者取回湖底的余焰。",RoadEffect.MIST,RoadEffect.FIRE),
    Passage("碎星坡","拾荒队裹好余焰准备下山。山顶的天火仍在翻涌。",RoadEffect.SPARK,RoadEffect.GLASS),
    Passage("归乡客","在驿站放下行囊消去龙怒，或陪幽商赶最后一班夜市。",RoadEffect.REST,RoadEffect.MARKET),
    Passage("龙庭","众人在高台等候最后的礼物。带上铁卫，或押注最后一条晶脉。",RoadEffect.IRON,RoadEffect.CRYSTAL)
)
internal val expeditionRanks=listOf("行旅","险途","极夜")
internal val districts=listOf("雾港","白盐原","镜湖","龙脊")
internal val gateNames=listOf("石桥","双河","镜湖","龙庭")
internal val gateTasks=listOf("交一把至少精准 2 锤的剑","分别进贡两种矿石打造的剑","交一把已淬印且锻到第 4 锤的剑","交一把已精饰且精准至少 4 锤的剑")
internal val expQuotas=listOf(32L,55L,92L,155L,268L,456L,835L,1500L,2900L,5460L,9790L,18250L)

enum class VoyageEnd(val title:String, val ending:String, val legacy:String) {
    COMMON("万家灯火","你把炉火分给渡口的每一家小铺。入冬后，第一批自己打铁的学徒捎来了谢礼。","今后远征开局多一次改造"),
    TRADER("百港通商","四座城在你的账册上盖下印章。来年，载满矿石的船队不再绕过雾港。","今后远征每天多一次换图"),
    DRAGON("与龙同行","最后一声回响越过雪线。曾经索贡的龙在甲板落脚，护送你的工坊向北。","今后远征开局获得铁胎护膜")
}

/** Choices and their RNG are independent of hammer rolls. Never persist a timer or UI selection. */
data class ForgePath(
    val level:Int=0, val seed:Long=0L, val plans:List<Int> = emptyList(), val credits:Int=0,
    val redraws:Int=0, val deferred:Boolean=false, val used:Int=0, val changes:Int=0,
    val road:Int=0, val offerings:Int=0, val proven:Boolean=false, val seals:Int=0,
    val legacy:Int=0, val ending:VoyageEnd?=null, val recall:Int=-1, val guided:Boolean=false
) {
    fun count(plan:ForgePlan)=plans.count { it==plan.ordinal }
    fun has(plan:ForgePlan)=plan.ordinal in plans
    fun spent(bit:Int)=used and bit!=0
    fun turn()=seed*2862933555777941757L+3037000493L
    fun options(skipMoon:Boolean=false): List<ForgePlan> {
        val choices=ForgePlan.entries.filter { count(it)<it.cap && !(skipMoon && it==ForgePlan.MOON) }.toMutableList()
        java.util.Collections.shuffle(choices,java.util.Random(seed))
        return choices.take(3)
    }
    fun nextDay(creditsEarned:Int)=copy(credits=credits+creditsEarned,road=0,offerings=0,proven=false,
        seed=turn(),redraws=0,deferred=false,used=0,changes=0)
    fun legacyOf(e:VoyageEnd)=legacy and (1 shl e.ordinal)!=0
}

internal const val BELLOWS_USED=1
internal const val REPAIR_USED=2
internal const val SALVAGE_USED=4
internal const val VALVE_USED=8
internal const val FORK_USED=16

internal val ForgeGame.voyage get()=days==12
internal val ForgeGame.district get()=((day-1)/3).coerceIn(0,3)
internal val ForgeGame.passage get()=passages[(day-1).coerceIn(0,11)]
internal val ForgeGame.gate get()=voyage && day%3==0
internal val ForgeGame.roadEffect:RoadEffect? get()=if(!voyage) null else when(path.road) {
    1 -> passage.safe
    2 -> passage.hazard
    else -> null
}
internal val ForgeGame.roadPending get()=voyage && phase==Phase.MATERIAL && path.road==0
internal val ForgeGame.startingBlanks get()=if(roadEffect==RoadEffect.CACHE)4 else 3
internal val ForgeGame.moonKnown get()=hammerVariant==30 || power(RelicPath.MOON)>0 || path.has(ForgePlan.MOON) || studyLevel(CraftStudy.MOON)>0
internal val ForgeGame.redirects get()=(studyLevel(CraftStudy.REDIRECT)-path.changes).coerceAtLeast(0)
internal fun ForgeGame.redirect():ForgeGame {
    if(phase!=Phase.MATERIAL || held>=0 || commissionPaid || redirects==0 || council) return this
    val next=copy(path=path.copy(changes=path.changes+1))
    return next.copy(last="已改派 · ${next.commission.title}")
}
internal enum class Trick(val label:String,val flag:Int) {
    BELLOWS("鼓风",BELLOWS_USED), REPAIR("回炉",REPAIR_USED), VALVE("点火",VALVE_USED), FORK("分流",FORK_USED)
}
internal fun ForgeGame.ready(t:Trick):Boolean {
    if(phase!=Phase.FORGE || noLoss || path.spent(t.flag))return false
    return when(t) {
        Trick.BELLOWS -> studyLevel(CraftStudy.BELLOWS)>0
        Trick.REPAIR -> dents>0 && studyLevel(CraftStudy.REPAIR)>0
        Trick.VALVE -> path.has(ForgePlan.TAP) && charge>=7
        Trick.FORK -> path.has(ForgePlan.FORK) && charge>=3 && bonus<=6
    }
}
internal fun ForgeGame.trick(t:Trick):ForgeGame {
    if(!ready(t))return this
    val next=copy(path=path.copy(used=path.used or t.flag))
    return when(t) {
        Trick.BELLOWS -> next.copy(charge=(charge+studyLevel(CraftStudy.BELLOWS)).coerceAtMost(10),last="鼓风完毕。次日再用。")
        Trick.REPAIR -> {
            val level=studyLevel(CraftStudy.REPAIR)
            val gain=value.percent(100+6*level)
            next.copy(dents=(dents-level).coerceAtLeast(0),value=gain,best=best.max(gain),last="回炉整形完成。次日再用。")
        }
        Trick.VALVE -> next.copy(charge=10,last="点火阀已开，下一锤进入入神。")
        Trick.FORK -> next.copy(charge=charge-3,bonus=bonus+2,last="三格蓄能换来两枚火种。")
    }
}
internal fun ForgeGame.blueprints()=path.options(studyLevel(CraftStudy.MOON)>0)
internal val ForgeGame.upgradeRoom get()=ForgePlan.entries.sumOf { it.cap }-path.plans.size-
    if(studyLevel(CraftStudy.MOON)>0 && !path.has(ForgePlan.MOON))1 else 0
internal val ForgeGame.draftPending get()=phase==Phase.MATERIAL && held<0 && path.credits>0 && !path.deferred && upgradeRoom>0
internal val ForgeGame.council get()=pickingCard || inHarbor || roadPending || draftPending
internal val ForgeGame.paid get()=tribute>=quota
internal val ForgeGame.gatePassed get()=!gate || path.proven
internal val ForgeGame.angerCost get()=(if(paid) 0 else 1)+(if(gatePassed) 0 else 1)
internal val ForgeGame.dangerBonus get()=if (voyage && path.road==2 && paid && gatePassed) path.level+1 else 0
internal val ForgeGame.draftEarned get()=if(!paid || (day>=days && !endless) || !gatePassed) 0 else
    minOf((upgradeRoom-path.credits).coerceAtLeast(0),if(gate)2 else 1)
internal val ForgeGame.rerollLimit get()=if(voyage && path.legacyOf(VoyageEnd.TRADER)) 2 else 1
internal val ForgeGame.sealCount get()=Integer.bitCount(path.seals and 15)
internal val ForgeGame.hasLaw get()=voyage && path.level>0
internal fun districtLaw(district:Int,level:Int):String {
    if (level<=0) return "按正常贡值结算"
    val limit=if(level==1)40 else 25
    return when(district) {
        0 -> "至少锻 ${2+level} 锤，否则单剑最多抵 $limit% 贡额"
        1 -> "分批交剑，单剑最多抵 ${100-20*level}% 贡额"
        2 -> "未淬印的剑最多抵 $limit% 贡额"
        else -> "交剑时需 ${level+2} 连精准，否则单剑最多抵 $limit% 贡额"
    }
}

/** Collection, sale value and commission fees are independent of the regional tribute limit. */
internal fun ForgeGame.regionalCredit(raw:BigInteger):BigInteger {
    if(!hasLaw) return raw
    val cap=when(district) {
        0 -> if(strikes>=2+path.level) return raw else 0
        1 -> 100-20*path.level
        2 -> if(temper!=Temper.NONE) return raw else 0
        else -> if(chain>=2+path.level) return raw else 0
    }
    return raw.min(quota.percent(if(cap>0)cap else if(path.level==1)40 else 25))
}
internal fun ForgeGame.studyLevel(topic:CraftStudy)=studies.getOrElse(topic.ordinal){0}
internal fun ForgeGame.withWorkshop(ranks:List<Int>,difficulty:Int,unlocks:Int):ForgeGame {
    val start=ForgePath(level=if(voyage)difficulty.coerceIn(0,2) else 0,seed=rng xor 0x472FAC12BL,legacy=if(voyage)unlocks else 0)
    return copy(studies=ranks,path=start.copy(
        credits=if(!voyage) 0 else if(start.legacyOf(VoyageEnd.COMMON)) 2 else 1,
        plans=if(start.legacyOf(VoyageEnd.DRAGON)) listOf(ForgePlan.SHELL.ordinal) else emptyList()))
}

internal fun ForgeGame.chooseRoad(danger:Boolean):ForgeGame {
    if(!roadPending || held>=0) return this
    val effect=if(danger) passage.hazard else passage.safe
    return copy(path=path.copy(road=if(danger)2 else 1),anger=if(effect==RoadEffect.REST)(anger-1).coerceAtLeast(0) else anger,
        blanks=blanks+if(effect==RoadEffect.CACHE) 1 else 0,last="${effect.label} · ${effect.text}")
}
internal fun ForgeGame.choosePlan(plan:ForgePlan):ForgeGame {
    if (roadPending || !draftPending || plan !in blueprints()) return this
    return copy(path=path.copy(plans=path.plans+plan.ordinal,credits=path.credits-1,seed=path.turn()),
        last="本局改造 · ${plan.title} ${path.count(plan)+1} 阶")
}
internal fun ForgeGame.rerollPlans():ForgeGame {
    if (!draftPending || roadPending || path.redraws>=rerollLimit) return this
    val old=blueprints()
    var next=path.copy(redraws=path.redraws+1)
    repeat(16) {
        next=next.copy(seed=next.turn())
        if (next.options(studyLevel(CraftStudy.MOON)>0).none { it in old }) return copy(path=next)
    }
    return copy(path=next)
}
internal fun ForgeGame.postponePlan(wait:Boolean):ForgeGame {
    if (phase!=Phase.MATERIAL || held>=0 || path.credits==0 || roadPending) return this
    return copy(path=path.copy(deferred=wait))
}
internal fun ForgeGame.qualifies():Boolean = phase==Phase.FORGE && gate && when (district) {
    0 -> bladePrecisionHits>=2
    1 -> strikes>0 && path.offerings and (1 shl ore)==0 && path.offerings!=0
    2 -> strikes>=4 && temper!=Temper.NONE
    else -> strikes>=6 && bladePrecisionHits>=4
}
internal fun ForgeGame.afterOffer():ForgePath {
    if (!voyage || strikes<=0) return path
    return path.copy(offerings=path.offerings or (1 shl ore),proven=path.proven || qualifies())
}
internal fun ForgeGame.ventureQuota(danger:Boolean):BigInteger {
    val factor=100+2*(day-1)*(day-1)
    val normal=baselineQuota.percent(factor).percent(100+45*path.level)
    return if(danger) normal.percent(135) else normal
}
internal fun ForgeGame.closeGate():ForgePath {
    if(!gate || !path.proven || !paid)return path
    return path.copy(seals=path.seals or (1 shl district))
}
internal fun ForgeGame.canEnd(end:VoyageEnd)=voyage && phase==Phase.WON && when(end) {
    VoyageEnd.COMMON -> true
    VoyageEnd.TRADER -> commissionsCompleted>=4
    VoyageEnd.DRAGON -> sealCount==4
}
internal fun ForgeGame.conclude(end:VoyageEnd):ForgeGame {
    if (!canEnd(end)) return this
    if (end==VoyageEnd.DRAGON) return copy(phase=Phase.DRAGON,dragonHp=3,shields=3,rune=-1,
        rng=advance(),path=path.copy(recall=-1),last="听清三段回响，再依次回应三座工位。")
    return copy(phase=Phase.FREED,path=path.copy(ending=end),last=end.ending)
}
internal val ForgeGame.chant:List<Int> get() {
    val dice=java.util.Random(rng xor 0xC01D11L)
    var next=dice.nextInt(3)
    return List(3+(3-dragonHp).coerceIn(0,2)+path.level) {
        next=(next+1+dice.nextInt(2))%3
        next
    }
}
internal fun ForgeGame.listen(guidance:Boolean):ForgeGame {
    if (!voyage || phase!=Phase.DRAGON || path.recall>=0) return this
    return copy(rune=if(guidance)chant.first() else -1,path=path.copy(recall=0,guided=guidance),
        last=if(guidance)"跟随金色印记回应。" else "按刚才的顺序回应。")
}
internal fun ForgeGame.reply(slot:Int):ForgeGame {
    if (!voyage || phase!=Phase.DRAGON || path.recall !in chant.indices || slot !in 0..2) return this
    if (chant[path.recall]!=slot) {
        val left=(shields-1).coerceAtLeast(0)
        return copy(phase=if(left==0)Phase.LOST else phase,shields=left,rune=-1,path=path.copy(recall=-1),last="回响中断，失去一重护盾。可以再听一遍。")
    }
    val cursor=path.recall+1
    if (cursor<chant.size) return copy(path=path.copy(recall=cursor),rune=if(path.guided)chant[cursor] else -1,last="回响吻合 · $cursor / ${chant.size}")
    val won=dragonHp==1
    return copy(phase=if(won)Phase.FREED else phase,dragonHp=dragonHp-1,rune=-1,rng=advance(),
        path=path.copy(recall=-1,ending=if(won)VoyageEnd.DRAGON else null),
        last=if(won)VoyageEnd.DRAGON.ending else "这一段解开了。下一段多一个音。")
}

data class ExpeditionLog(val endings:Int=0,val bestDay:Int=0,val bestSeals:Int=0,val completed:Int=0,
                         val bestLevel:Int=-1,val upgrades:Int=0) {
    fun seen(end:VoyageEnd)=endings and (1 shl end.ordinal)!=0
}
internal fun ForgeAccount.voyageProgress(old:ForgeGame?,next:ForgeGame):ForgeAccount {
    var log=expeditions
    if(old!=null && old.path.plans.size<next.path.plans.size && old.phase==Phase.MATERIAL && old.path.credits>next.path.credits)
        log=log.copy(upgrades=log.upgrades+1)
    if (!next.voyage) return if(expeditions==log)this else copy(expeditions=log)
    log=log.copy(bestDay=maxOf(log.bestDay,next.day),bestSeals=maxOf(log.bestSeals,next.sealCount))
    val end=next.path.ending
    if(end==null || next.phase!=Phase.FREED || old?.phase !in listOf(Phase.DRAGON,Phase.WON) || old?.days!=12)
        return if(expeditions==log)this else copy(expeditions=log)
    val first=!log.seen(end)
    log=log.copy(endings=log.endings or (1 shl end.ordinal),bestLevel=maxOf(log.bestLevel,next.path.level),completed=log.completed+1)
    return copy(expeditions=log).earn((if(first) 4 else 1)+2*next.path.level)
}
