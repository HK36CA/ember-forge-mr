package com.pondledger.mr

/** Daily, account-wide requests. Counts only come from accepted actions, never from loaded totals. */
enum class WorkOrder(val title: String, val goal: Int, val fee: Int) {
    MARKS("契约中精准锻打", 6, 90),
    FORMS("锻到第六锤", 2, 120),
    DUES("交付一份委托", 1, 110),
    SALES("整剑或剑胚出售", 2, 80),
    WARD("完成一次淬印", 1, 95),
    EXHIBIT("收藏一把契约剑", 1, 125),
    BLAZE("进入一次入神", 1, 125),
    LORE("从遗物炉换取遗物", 1, 110),
    CHAIN("达成三连精准", 1, 95);

    companion object {
        fun forDay(day: Long): List<WorkOrder> {
            val start = Math.floorMod(day, 9L).toInt()
            return listOf(entries[start%3], entries[3+(start+start/3)%3], entries[6+(2*start+start/3)%3])
        }
    }
}

data class DayBook(
    val date: Long = 0, val counts: List<Int> = listOf(0,0,0),
    val claimed: Int = 0, val lifetime: Int = 0
) {
    val orders get() = WorkOrder.forDay(date)
    fun forDate(today: Long) = if (date < today) DayBook(today,lifetime=lifetime) else this
    fun paid(i: Int) = claimed and (1 shl i) != 0
    fun ready(i: Int) = i in counts.indices && !paid(i) && counts[i] >= orders[i].goal
    fun mark(event: WorkOrder): DayBook {
        val i=orders.indexOf(event)
        if (i<0 || counts[i]>=event.goal) return this
        return copy(counts=counts.toMutableList().also { it[i]++ })
    }
}

data class StarArchive(
    val records: List<String> = List(StarChart.entries.size) { "" },
    val dailyDate: Long = 0,
    val completed: Int = 0,
    val constellation: Int = 0,
    val glaze: Int = -1,
    val patterns: Int = 0,
    val journal: DayBook = DayBook(),
    val focus: Int = -1,
    val letters:LetterBook=LetterBook(),
    val festival:Int=0, val print:Int= -1,val tour:TourBook=TourBook(),
    val marine:Int=0,val tide:TideBook=TideBook(),val reef:ReefBook=ReefBook(),val gala:GalaBook=GalaBook(),
    val jewels:JewelBook=JewelBook(),val calendar:Int=0,val seasons:SeasonBook=SeasonBook(),
    val rail:ClockBook=ClockBook(),val circuit:CircuitBook=CircuitBook(),
    val celestial:Int=0,val cases:Museum=Museum(),val songs:VerseBook=VerseBook(),
    val garden:BloomGarden=BloomGarden(),val relay:RelayBook=RelayBook(),val spirits:Int=0,
    val tales:TaleBook=TaleBook(),val market:MarketBook=MarketBook(),val bazaar:Int=0,
    val mine:MineralBook=MineralBook(),val spire:SpireBook=SpireBook(),
    val thunder:Int=0,val stormWorks:Int=0,
    val swallow:Int=0,val windWorks:Int=0
) {
    // Keep the original signed 32-bit registration map independent from the festival volume.
    val firstThree get()=classicComplete && festival==65535
    val discoveries get() = Integer.bitCount(patterns)+Integer.bitCount(festival)+Integer.bitCount(marine)+Integer.bitCount(calendar)+Integer.bitCount(celestial)+Integer.bitCount(spirits)+Integer.bitCount(bazaar)+Integer.bitCount(thunder)+Integer.bitCount(swallow)
    fun volume(i:Int) = when(i){
        0,1->Integer.bitCount((patterns ushr (i*16)) and 65535)
        2->Integer.bitCount(festival)
        3->Integer.bitCount(marine)
        4->Integer.bitCount(calendar)
        5->Integer.bitCount(celestial)
        6->Integer.bitCount(spirits)
        9->Integer.bitCount(thunder)
        10->Integer.bitCount(swallow)
        7,8->Integer.bitCount((bazaar ushr ((i-7)*16)) and 65535)
        else->0
    }
    val classicComplete get()=patterns== -1
    fun known(i:Int)=when(i){
        in 0..31->patterns and (1 shl i)!=0
        in 32..47->festival and (1 shl (i-32))!=0
        in 48..63->marine and (1 shl (i-48))!=0
        in 64..79->calendar and (1 shl (i-64))!=0
        in 80..95->celestial and (1 shl (i-80))!=0
        in 96..111->spirits and (1 shl (i-96))!=0
        in 112..143->bazaar and (1 shl (i-112))!=0
        in 144..159->thunder and (1 shl (i-144))!=0
        in 160 until BladeLook.PATTERN_COUNT->swallow and (1 shl (i-160))!=0
        else->false
    }
    fun styles(i:Int)=(0..3).count{known(i*4+it)}
    private fun patron(i:Int)=market.gifts.getOrNull(i-28) ?: 0
    fun canSelect(i:Int) = i == -1 || (i in BladeLook.names.indices && (styles(i)>0 || patron(i)>0 || tour.level(GalleryStudy.FORMS)>i/4))
    fun imprint(i:Int):Boolean{
        if(patron(i)==3)return true
        val skill=tour.level(GalleryStudy.STAMP)
        return skill>0 && i in BladeLook.names.indices && styles(i)>=4-skill
    }
    fun decorate(look:BladeLook):BladeLook {
        val selected=focus.takeIf{it>=0 && canSelect(it)}
        return look.copy(glaze=glaze,form=selected ?: look.form,
            print=if(selected!=null && imprint(selected))print else look.print)
    }
    fun unlocked(i: Int) = when {
        i == -1 -> true
        i == StarGlaze.MASTER.ordinal -> volume(0) == 16
        i == StarGlaze.PRISM.ordinal -> volume(1) == 16
        i == StarGlaze.ECLIPSE.ordinal -> classicComplete
        i == StarGlaze.FESTIVAL.ordinal -> volume(2)==16
        i in StarGlaze.SAFFRON.ordinal..StarGlaze.LANTERN.ordinal -> tour.hall(i-StarGlaze.SAFFRON.ordinal)>=6
        i == StarGlaze.KITE.ordinal -> tour.stars==36
        i == StarGlaze.NEBULA.ordinal -> firstThree
        i in StarGlaze.CORAL.ordinal..StarGlaze.MANTA.ordinal -> tide.score(i-StarGlaze.CORAL.ordinal)>=6
        i == StarGlaze.ABYSS.ordinal -> tide.stars==48
        i in StarGlaze.COPPER_CLOUD.ordinal..StarGlaze.PHOENIX.ordinal -> gala.badge(Judge.entries[i-StarGlaze.COPPER_CLOUD.ordinal])>=7
        i in StarGlaze.DEWDROP.ordinal..StarGlaze.PEONY.ordinal -> jewels.hall(i-StarGlaze.DEWDROP.ordinal)>=12
        i in StarGlaze.PETALS.ordinal..StarGlaze.FROST_WHEEL.ordinal -> seasons.finale(i-StarGlaze.PETALS.ordinal)
        i in StarGlaze.COPPERBELL.ordinal..StarGlaze.NIGHTTRAIN.ordinal -> rail.farthest>=4*(i-StarGlaze.COPPERBELL.ordinal+1)
        i in StarGlaze.FIRSTLIGHT.ordinal..StarGlaze.COSMOS.ordinal -> circuit.chapter(i-StarGlaze.FIRSTLIGHT.ordinal)>=12
        i == StarGlaze.EVERDAWN.ordinal -> rail.stars==72
        i in StarGlaze.GARDEN_RED.ordinal..StarGlaze.GARDEN_MIDNIGHT.ordinal -> garden.chapter(i-StarGlaze.GARDEN_RED.ordinal)>=8
        i == StarGlaze.GALAXY.ordinal -> volume(5)==16
        i in StarGlaze.FIREBIRD.ordinal..StarGlaze.PANTHER.ordinal -> relay.affinity(Guardian.entries[i-StarGlaze.FIREBIRD.ordinal])>=4
        i == StarGlaze.GUARDIANS.ordinal -> volume(6)==16
        i == StarGlaze.FOURTEEN.ordinal -> relay.badges==14
        i in StarGlaze.GATE.ordinal..StarGlaze.SOVEREIGN.ordinal -> spire.cleared(i-StarGlaze.GATE.ordinal)
        i in StarGlaze.GEODE.ordinal..StarGlaze.TOURMALINE.ordinal -> mine.pair(i-StarGlaze.GEODE.ordinal)
        i in StarGlaze.TEAFOX.ordinal..StarGlaze.SUNLION.ordinal -> market.gifts[i-StarGlaze.TEAFOX.ordinal]>=2
        i == StarGlaze.MARKET_DAWN.ordinal -> volume(7)==16
        i == StarGlaze.MARKET_DUSK.ordinal -> volume(8)==16
        i == StarGlaze.STORM.ordinal -> volume(9)==16
        i == StarGlaze.MEADOW.ordinal -> volume(10)==16
        i == StarGlaze.STREET.ordinal -> cases.records.getOrNull(Cabinet.BAZAAR.ordinal)==3
        i == StarGlaze.SUNCOURT.ordinal -> cases.records.getOrNull(Cabinet.DUNES.ordinal)==3
        i == StarGlaze.PACT.ordinal -> cases.records.getOrNull(Cabinet.PACT.ordinal)==3
        i in StarGlaze.INKSTONE.ordinal..StarGlaze.MILKYWAY.ordinal -> cases.records[i-StarGlaze.INKSTONE.ordinal]==3
        i == StarGlaze.YEAR.ordinal -> volume(4)==16
        i == StarGlaze.PEARL.ordinal -> volume(3)==16
        i in StarChart.entries.indices -> constellation and (1 shl i) != 0
        i in StarGlaze.COMET.ordinal..StarGlaze.LETTER.ordinal -> LetterShelf.unlocks(i)?.let{letters.finished(it.id)}==true
        else -> false
    }
    fun best(chart: StarChart, day: Long) = if (chart == StarChart.DAILY && dailyDate != day) "" else records[chart.ordinal]
    fun learned(look: BladeLook): StarArchive {
        val id=look.appearance.shape*4+look.appearance.motif
        return when {
            known(id)->this
            id<32->copy(patterns=patterns or (1 shl id))
            id<48->copy(festival=festival or (1 shl (id-32)))
            id<64->copy(marine=marine or (1 shl (id-48)))
            id<80->copy(calendar=calendar or (1 shl (id-64)))
            id<96->copy(celestial=celestial or (1 shl (id-80)))
            id<112->copy(spirits=spirits or (1 shl (id-96)))
            id<144->copy(bazaar=bazaar or (1 shl (id-112)))
            id<160->copy(thunder=thunder or (1 shl (id-144)))
            else->copy(swallow=swallow or (1 shl (id-160)))
        }
    }
}

/** Restore the atlas only from owned blades. Medal gifts do not count as handmade discoveries. */
internal fun ForgeAccount.restoreAtlas(): ForgeAccount {
    var a = archive
    for (item in collection) if (!item.id.startsWith("trial:") && !item.id.startsWith("prism:")) a=a.learned(item.look)
    return if (archive == a) this else copy(archive=a)
}

internal fun ForgeAccount.visitWorkshop(before: ForgeGame?, after: ForgeGame, day: Long,
                                         sale: Boolean = false, shelved: Boolean = false): ForgeAccount {
    if (before == null) return this
    var atlas=archive
    var book=atlas.journal.forDate(day)
    if (before.phase == Phase.FORGE) {
        if (after.totalStrikes > before.totalStrikes) {
            if (after.precisionHits > before.precisionHits) book=book.mark(WorkOrder.MARKS)
            if (after.chain == 3) book=book.mark(WorkOrder.CHAIN)
            if (after.isFrenzy && !before.isFrenzy) book=book.mark(WorkOrder.BLAZE)
            if (after.strikes == 6 && after.blanks==before.blanks && after.phase==Phase.FORGE) {
                book=book.mark(WorkOrder.FORMS)
                atlas=atlas.learned(after.look)
            }
        }
        if (after.commissionsCompleted > before.commissionsCompleted) book=book.mark(WorkOrder.DUES)
        if (before.temper==Temper.NONE && after.temper!=Temper.NONE && after.phase==Phase.FORGE) book=book.mark(WorkOrder.WARD)
        if (sale && after.blanks<before.blanks) book=book.mark(WorkOrder.SALES)
        if (shelved && after.blanks<before.blanks) {
            book=book.mark(WorkOrder.EXHIBIT)
            atlas=atlas.learned(before.look)
        }
    }
    if (before.phase==Phase.RELICS && after.phase!=Phase.GIFT && after.blanks<before.blanks && after.relics.sum()>before.relics.sum()) book=book.mark(WorkOrder.LORE)
    if (book!=atlas.journal) atlas=atlas.copy(journal=book)
    return if (atlas==archive) this else copy(archive=atlas)
}

internal fun ForgeAccount.redeem(i: Int, day: Long): ForgeAccount {
    val book=archive.journal
    if (day!=book.date || !book.ready(i)) return this
    val paid=book.copy(claimed=book.claimed or (1 shl i), lifetime=book.lifetime+1)
    return copy(archive=archive.copy(journal=paid),coins=coins+book.orders[i].fee.toBigInteger())
        .earn(archive.tour.level(GalleryStudy.MEDAL)+(if (paid.claimed==7) 2 else 0))
}

internal data class StarResult(val wallet: ForgeAccount, val previous: String, val rewards: String)

internal fun ForgeAccount.finishChart(run: StarRun): StarResult {
    val chart=run.chart
    val original=archive.best(chart,run.day)
    if (!run.finished || run.practice) return StarResult(this,original,"练习不消耗剑胚，不影响个人纪录。")
    if(chart==StarChart.DAILY && run.day<archive.dailyDate)
        return StarResult(this,original,"已完成更新日期的星图，保留新纪录。")
    val previous=trackStars(original)
    val stars=run.stars
    val first=stars>=1 && previous==0
    val medal=stars>=2 && previous<2
    val expert=stars==3 && previous<3
    val records=archive.records.toMutableList()
    if(original.isEmpty() || run.score>trackScore(original)) records[chart.ordinal]=run.marks
    val badge=1 shl chart.ordinal
    val book=archive.copy(records=records,completed=archive.completed+1,
        dailyDate=if(chart==StarChart.DAILY) run.day else archive.dailyDate,
        constellation=if(stars>0) archive.constellation or badge else archive.constellation)
    val prizeId="trial:"+chart.name
    val gift=medal && collection.none { it.id==prizeId }
    val items=if(gift) listOf(CollectedSword(prizeId,chart.title+" · "+chart.keepsake.formName,
        6,run.score.toBigInteger(),chart.ordinal%3,chart.keepsake, makerMarks=run.marks.count{it=='P' || it=='T'}))+collection else collection
    val credit=if(first) chart.award else 0
    val stamps=(if (medal) 1 else 0)+(if(expert) 2 else 0)
    val prizes=buildList {
        if (stars>0 && !archive.unlocked(chart.ordinal)) add("解锁"+chart.palette.title)
        if (credit>0) add("+$credit 金币")
        if (gift) add("纪念剑已入藏")
        if (stamps>0) add("+$stamps 工会印章")
    }
    val wallet=copy(archive=book,coins=coins+credit.toBigInteger(),collection=items,
        displaySwordId=if(gift) prizeId else displaySwordId).earn(stamps)
    val summary=prizes.joinToString("  ·  ").ifEmpty {
        if (stars==0) "达到 ${run.notes.length*320} 分可得首星。" else "本档奖励已领取，继续挑战个人纪录。"
    }
    return StarResult(wallet,original,summary)
}
