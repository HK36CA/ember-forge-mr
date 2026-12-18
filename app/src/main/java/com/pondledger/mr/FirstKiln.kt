package com.pondledger.mr

/** Stable IDs survive adding or rearranging lessons. Game and account objects here are private to practice. */
internal enum class SmithCourse(val key:String,val title:String,val goal:String,val count:Int,val article:String){
    FIRST("first","第一炉","把作品交到贡台",5,"pick"),
    TEMPER("temper","淬印","把火候换成剑值",2,"temper"),
    SELL("sell","出售","分清金币和贡额",2,"sell"),
    EXCHANGE("exchange","换遗物","用一把剑换能力",2,"exchange"),
    DISPLAY("display","藏剑","留下喜欢的器型",2,"collect"),
    HEAT("heat","入神","满火蓄能后追击",2,"heat");

    val next get()=entries.getOrNull(ordinal+1)
}

internal enum class KilnStep { PICK, PLACE, STRIKE, OFFER, BELL, FINISHED, TEMPER, SELL, EXCHANGE, CHOOSE, DISPLAY }

internal data class FirstKiln(
    val game:ForgeGame,
    val course:SmithCourse=SmithCourse.FIRST,
    private val purse:ForgeAccount=ForgeAccount()
) {
    val step:KilnStep get()=when {
        game.day>1 -> KilnStep.FINISHED
        game.phase==Phase.DUSK -> if(course==SmithCourse.FIRST)KilnStep.BELL else KilnStep.FINISHED
        course==SmithCourse.HEAT -> if(game.isFrenzy && game.strikes>=2)KilnStep.FINISHED else KilnStep.STRIKE
        game.phase==Phase.RELICS -> KilnStep.CHOOSE
        game.phase==Phase.FORGE -> when {
            game.strikes==0 -> KilnStep.STRIKE
            course==SmithCourse.TEMPER && game.temper==Temper.NONE -> KilnStep.TEMPER
            course==SmithCourse.SELL -> KilnStep.SELL
            course==SmithCourse.EXCHANGE -> KilnStep.EXCHANGE
            course==SmithCourse.DISPLAY -> KilnStep.DISPLAY
            else -> KilnStep.OFFER
        }
        game.held>=0 -> KilnStep.PLACE
        else -> KilnStep.PICK
    }
    val position get()=when{
        step==KilnStep.FINISHED -> course.count
        course==SmithCourse.FIRST -> step.ordinal
        course==SmithCourse.HEAT -> game.strikes.coerceIn(0,1)
        step in listOf(KilnStep.STRIKE,KilnStep.TEMPER,KilnStep.EXCHANGE) -> 0
        else -> 1
    }
    val article get()=when(step){
        KilnStep.PICK -> "pick"
        KilnStep.PLACE -> "place"
        KilnStep.STRIKE -> if(course==SmithCourse.HEAT)"heat" else "strike"
        KilnStep.OFFER -> "offer"
        KilnStep.BELL -> "bell"
        else -> course.article
    }
    val result get()=when(course){
        SmithCourse.FIRST -> "你已经会从取矿到敲钟了。正式开炉要在每天结束前凑齐贡额。"
        SmithCourse.TEMPER -> "金印提升了剑值。你交出了 ${compactPoints(game.tribute)} 贡值，避开了继续落锤的额外风险。"
        SmithCourse.SELL -> "练习钱包有 ${compactPoints(purse.coins)} 金币，贡额仍为 0。正式契约先留够达标的胚，再卖多余的剑。"
        SmithCourse.EXCHANGE -> game.last
        SmithCourse.DISPLAY -> "练习架上多了一把${purse.collection.firstOrNull()?.name.orEmpty()}。正式收藏后，去「藏剑巡展」鉴赏或布展。"
        SmithCourse.HEAT -> "已在保护中再落一锤。正式锻造时留意倒计时，保护结束后再看损毁概率。"
    }

    fun pick(i:Int)=if(step==KilnStep.PICK)copy(game=game.grab(i)) else this
    fun putBack()=if(step==KilnStep.PLACE)copy(game=game.drop()) else this
    fun place()=if(step==KilnStep.PLACE)copy(game=game.place()) else this
    fun strike(precise:Boolean,eye:Boolean)=if(step==KilnStep.STRIKE)copy(game=game.strike(precise,eye)) else this
    fun offer()=if(step==KilnStep.OFFER)copy(game=game.offer()) else this
    fun ring()=if(step==KilnStep.BELL)copy(game=game.ringBell()) else this
    fun choose(expected:KilnStep,slot:Int=0):FirstKiln {
        if(expected!=step)return this
        return when(step){
            KilnStep.TEMPER -> copy(game=game.quench(Temper.SUN))
            KilnStep.EXCHANGE -> copy(game=game.openRelics())
            KilnStep.CHOOSE -> copy(game=game.takeRelic(slot))
            KilnStep.SELL, KilnStep.DISPLAY -> {
                val ledger=ForgeLedger(game,purse)
                val next=if(step==KilnStep.SELL)ledger.sell() else ledger.collect()
                copy(game=next.game,purse=next.account)
            }
            else -> this
        }
    }

    companion object {
        fun start(course:SmithCourse=SmithCourse.FIRST):FirstKiln {
            val practice=ForgeGame.start(3,630L).copy(
                blanks=1, grandfatheredQuota=3.toBigInteger(), shelf=listOf(Relic.COAL.ordinal)
            ).takeRelic(0)
            if(course==SmithCourse.FIRST)return FirstKiln(practice)
            val blank=practice.grab(if(course==SmithCourse.SELL)1 else 0).place()
            val ready=when(course){
                SmithCourse.TEMPER -> blank.strike().copy(charge=5)
                SmithCourse.EXCHANGE -> blank.strike().copy(shelf=listOf(Relic.SCALE.ordinal,Relic.TOLL.ordinal))
                SmithCourse.HEAT -> blank.copy(charge=10)
                else -> blank
            }
            return FirstKiln(ready,course)
        }
    }
}
