package com.pondledger.mr

/** IDs are append-only. A purchase remains valid if the matching milestone is earned later. */
internal fun ForgeAccount.journeyProgress(i:Int):Pair<Int,Int>?=when(i){
    in 39..41 -> archive.jewels.stars to listOf(3,18,48)[i-39]
    in 42..44 -> archive.seasons.count to listOf(1,8,16)[i-42]
    in 45..47 -> archive.rail.farthest to listOf(1,6,12)[i-45]
    in 48..50 -> archive.circuit.stars to listOf(3,24,72)[i-48]
    in 51..53 -> archive.cases.stars to listOf(1,6,15)[i-51]
    in 54..56 -> archive.songs.count to listOf(1,5,10)[i-54]
    in 57..59 -> archive.garden.stars to listOf(3,18,45)[i-57]
    in 60..62 -> archive.relay.badges to listOf(1,5,10)[i-60]
    in 63..65 -> archive.volume(6) to listOf(1,6,12)[i-63]
    in 66..68 -> archive.tales.chapters to listOf(1,4,8)[i-66]
    in 69..71 -> archive.tales.ranks.sum() to listOf(2,13,35)[i-69]
    in 72..74 -> archive.volume(9) to listOf(1,4,8)[i-72]
    in 75..77 -> archive.stormWorks to listOf(1,6,18)[i-75]
    in 78..80 -> archive.volume(10) to listOf(1,4,8)[i-78]
    in 81..83 -> archive.windWorks to listOf(1,5,12)[i-81]
    in 84..86 -> (archive.volume(9)+archive.volume(10)) to listOf(3,12,24)[i-84]
    else->null
}
internal fun ForgeAccount.journeyHint(i:Int):String{
    val (n,goal)=journeyProgress(i) ?:return ""
    val condition=when(i){
        in 39..41->"五彩镶嵌  $n/$goal 星"
        in 42..44->"四时工单  $n/$goal 张"
        in 45..47->"时轮长旅  $n/$goal 站"
        in 48..50->"星灯织阵  $n/$goal 星"
        in 51..53->"天穹藏阁  $n/$goal 星"
        in 54..56->"炉诀终章  $n/$goal 种"
        in 60..62->"薪火接力  $n/$goal 灵印"
        in 63..65->"四灵卷  $n/$goal 纹样"
        in 66..68->"万灯归途  $n/$goal 章"
        in 69..71->"结局信物  $n/$goal 阶"
        in 72..74->"雷霆卷  $n/$goal 纹样"
        in 75..77->"三连精准后交付  $n/$goal 件"
        in 78..80->"晴鸢卷  $n/$goal 纹样"
        in 81..83->"三段风印交付  $n/$goal 件"
        in 84..86->"雷霆卷与晴鸢卷合计  $n/$goal 纹样"
        else->"琉光花圃  $n/$goal 星"
    }
    return "$condition · 达标自动领取"
}
internal fun ForgeAccount.claimJourneyTools():ForgeAccount{
    var updated=ownedSkins
    for(i in 39 until HammerCraft.all.size){
        if("hammer-$i" in updated)continue
        val (n,goal)=journeyProgress(i) ?:continue
        if(n>=goal)updated=updated+"hammer-$i"
    }
    return if(updated===ownedSkins)this else copy(ownedSkins=updated)
}
internal fun ForgeAccount.stormDelivery(old:ForgeGame?,next:ForgeGame,delivery:Delivery?):ForgeAccount{
    if(delivery==null || old==null || !old.stormCharged || old.blanks<=next.blanks ||
        (old.phase!=Phase.FORGE && old.phase!=Phase.RELICS))return this
    return copy(archive=archive.copy(stormWorks=(archive.stormWorks+1).coerceAtMost(999999)))
}
internal val ForgeGame.trainPower get()=if(hammerVariant==47 && bladePrecisionHits>=4)13 else 0

internal val ForgeGame.mythSpan:Int get()=when(hammerVariant){
    65->if(look.form in 24..27 && look.glaze==StarGlaze.FIREBIRD.ordinal+look.form-24)800 else 0
    71->Keepsake.entries.count{lantern.rank(it)==3}*400
    else->0
}
internal fun ForgeGame.withMythTool():ForgeGame{
    if(phase!=Phase.FORGE || strikes!=0)return this
    return when(hammerVariant){
        60->if(relay.trial!=null)copy(charge=(charge+2).coerceAtMost(10)) else this
        63->if(look.form in 24..27)copy(loom=loom.add(1)) else this
        64->if(look.print in 0..3)copy(bonus=(bonus+2).coerceAtMost(8)) else this
        69->if(lantern.stamp!=0)copy(spotLane=2,relay=relay.copy(centered=maxOf(2,relay.centered))) else this
        else->this
    }
}
