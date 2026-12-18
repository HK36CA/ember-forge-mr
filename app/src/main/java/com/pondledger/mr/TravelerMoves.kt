package com.pondledger.mr

/** Today's guest and learned moves are frozen at dawn. Blade effects expire with the piece. */
data class TravelerSeat(
    val guest:Int= -1,val bond:Int=0,val spent:Boolean=false,
    val sight:Int=0,val steady:Int=0,val premium:Boolean=false,val sparks:Int=0,
    val extended:Int=0,val echo:Boolean=false
){
    val person get()=Traveler.entries.getOrNull(guest)
    fun clearPiece()=TravelerSeat(guest,bond,spent)
    fun check():TravelerSeat{
        if(person==null || bond !in 1..8)return TravelerSeat()
        if(!spent)return clearPiece()
        return copy(sight=sight.coerceIn(0,3),steady=steady.coerceIn(0,3),
            sparks=sparks.coerceIn(0,3),extended=extended.coerceAtLeast(0))
    }
    internal fun struck(savedChain:Boolean)=copy(sight=(sight-1).coerceAtLeast(0),
        steady=(steady-1).coerceAtLeast(0),sparks=(sparks-1).coerceAtLeast(0),
        echo=echo && !savedChain)
}
internal fun LetterBook.seat()=visitor?.let { TravelerSeat(it.ordinal,bond(it)) } ?: TravelerSeat()
internal val ForgeGame.canWelcome get()=phase==Phase.MATERIAL && held<0 && !council && !seat.spent && blanks==startingBlanks

internal enum class Favor(val title:String,val text:String) {
    FORESEE("观星","预看接下来三锤各自的普通、精准结果。"),
    STILL("定星","把标记移到正中，接下来三锤固定在这里。"),
    MOON("借月","用 2 格蓄能淬月虹印，无须预先解锁。"),
    COMETS("群星","消耗 3 格蓄能，接下来三锤的精准大成功签增加 12。"),
    MARKET("抬价","本件卖出加价 35%，进贡不变。"),
    REFRESH("换柜","恢复今日遗物重选机会。"),
    LANTERN("货灯","付出当前剑值的 15%，换两枚火种。"),
    HOLD("添舱","今日贡额已清后，再得一个剑胚。"),
    COAL("焐火","增加两格蓄能，最多蓄满十格。"),
    MEND("补瓷","清除损伤记录，同时扣两格蓄能。"),
    WARD("封釉","消耗 3 格蓄能，加一次护印，保留淬印位置。"),
    KILN("双彩","赤日作品加护印，潮汐作品则增值 25%。"),
    ECHO("续拍","本件下一次失准可保留当前连击，不增加精准数。"),
    RELEASE("回拨","清空当前蓄能，换三枚火种，限蓄能至少六格。"),
    TIME("慢钟","本件下一轮入神延长 1.2 秒。"),
    SWIFT("快钟","已有三连且蓄能过半时直接蓄满。");

    val person get()=Traveler.entries[ordinal/4]
    val need get()=when(ordinal%4){0->1;1->3;2->5;else->8}
}

internal fun ForgeGame.favorReady(f:Favor):Boolean{
    if(phase!=Phase.FORGE || seat.spent || seat.person!=f.person || seat.bond<f.need || strikes==0 || isFrenzy)return false
    return when(f) {
        Favor.MOON -> temper==Temper.NONE && charge in 2..9
        Favor.COMETS,Favor.WARD -> charge in 3..9 && (f!=Favor.WARD || !ward)
        Favor.REFRESH -> lastRefreshDay==day
        Favor.LANTERN -> bonus<=6 && value>=5.toBigInteger()
        Favor.HOLD -> paid
        Favor.COAL -> charge<10
        Favor.MEND -> dents>0 && charge in 2..9
        Favor.KILN -> temper==Temper.TIDE || (temper==Temper.SUN && !ward)
        Favor.RELEASE -> charge in 6..9 && bonus<=5
        Favor.SWIFT -> chain>=3 && charge in 5..9
        else -> true
    }
}

internal fun ForgeGame.call(f:Favor):ForgeGame{
    if(!favorReady(f))return this
    val used=seat.copy(spent=true)
    val g=copy(seat=used,last="${f.person.title} · ${f.title}  ${f.text}")
    return when(f) {
        Favor.FORESEE -> g.copy(seat=used.copy(sight=3))
        Favor.STILL -> g.copy(spotLane=2,seat=used.copy(steady=3))
        Favor.MOON -> g.copy(temper=Temper.MOON,charge=charge-2)
        Favor.COMETS -> g.copy(charge=charge-3,seat=used.copy(sparks=3))
        Favor.MARKET -> g.copy(seat=used.copy(premium=true))
        Favor.REFRESH -> g.copy(lastRefreshDay=0)
        Favor.LANTERN -> g.copy(bonus=bonus+2,value=value.percent(85))
        Favor.HOLD -> g.copy(blanks=blanks+1)
        Favor.COAL -> g.copy(charge=(charge+2).coerceAtMost(10))
        Favor.MEND -> g.copy(dents=0,charge=charge-2)
        Favor.WARD -> g.copy(ward=true,charge=charge-3)
        Favor.KILN -> if(temper==Temper.SUN)g.copy(ward=true) else {
            val v=value.percent(125)
            g.copy(value=v,best=best.max(v))
        }
        Favor.ECHO -> g.copy(seat=used.copy(echo=true))
        Favor.RELEASE -> g.copy(charge=0,bonus=bonus+3)
        Favor.TIME -> g.copy(seat=used.copy(extended=frenzyCount+1))
        Favor.SWIFT -> g.copy(charge=10)
    }
}
