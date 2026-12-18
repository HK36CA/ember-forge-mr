package com.pondledger.mr

import org.json.JSONArray
import org.json.JSONObject

/** Independent vitrines. They reference stable collection IDs and never consume the originals. */
enum class Cabinet(val title:String,val label:String,val request:String,val eligible:(CollectedSword)->Boolean){
    HOME("藏锋三友","名剑","至少一件有 3 次精准落锤",{it.makerMarks>=3}),
    SKY("星河访客","异宝","至少一件带有淬印",{it.temper!=Temper.NONE}),
    CITY("百灯长明","花灯","至少一件用了星釉",{it.look.glaze>=0}),
    BLUE("水府拾珍","潮生","至少一件封存宝石",{it.look.inset!=0}),
    LAND("四时为伴","四时","至少一件在第三天或之后制成",{it.forgedDay>=3}),
    MOON("天穹之约","天穹","至少一件镶嵌三色宝石",{s->Gem.entries.all{JewelRun(0,s.look.inset).amount(it)>0}}),
    PACT("四灵同契","四灵","至少一件使用同灵专属釉",{s->s.look.glaze==StarGlaze.FIREBIRD.ordinal+s.look.appearance.shape-24}),
    BAZAAR("东街雅集","东街","至少一件用了对应买家的星釉",{s->s.look.glaze==StarGlaze.TEAFOX.ordinal+s.look.appearance.shape-28}),
    DUNES("西市盛典","西市","至少一件有 5 次精准落锤",{it.makerMarks>=5});
    fun accepts(item:CollectedSword)=item.handmade && item.look.appearance.shape/4==ordinal
    fun rating(items:List<CollectedSword>):Int{
        if(items.size!=3 || items.map{it.id}.distinct().size!=3 || items.any{!accepts(it)})return 0
        if(items.map{it.look.appearance.shape}.distinct().size!=3)return 0
        return 1+(if(items.any(eligible))1 else 0)+(if(items.map{it.look.appearance.motif}.distinct().size==3)1 else 0)
    }
    val color get()=when(this){
        PACT->StarGlaze.PACT
        BAZAAR->StarGlaze.STREET
        DUNES->StarGlaze.SUNCOURT
        else->StarGlaze.entries[StarGlaze.INKSTONE.ordinal+ordinal]
    }
    /** At most sixteen candidates, even when the vault contains thousands of works.
     * Inside each form/motif pair the theme match dominates every other option. */
    fun best(items:List<CollectedSword>):List<CollectedSword>{
        val reduced=items.asSequence().filter(::accepts).groupBy{it.look.appearance.let{a->a.shape*4+a.motif}}.values
            .map{it.maxWith(compareBy<CollectedSword>{s->eligible(s)}.thenBy{s->s.favorite}.thenBy{s->s.value})}
            .sortedByDescending{it.value}
        var chosen=reduced.distinctBy{it.look.appearance.shape}.take(3)
        var score=rating(chosen)
        for(i in 0 until reduced.size-2)for(j in i+1 until reduced.lastIndex)for(k in j+1..reduced.lastIndex){
            val trio=listOf(reduced[i],reduced[j],reduced[k])
            val n=rating(trio)
            if(n>score){chosen=trio;score=n}
            if(score==3)return chosen
        }
        return chosen
    }
}

data class Museum(
    val displays:List<List<String>> = List(Cabinet.entries.size){List(3){""}},
    val records:List<Int> = List(Cabinet.entries.size){0},val index:Int=0,
    val draft:Int= -1,val deposit:Int=0,val used:Int=0
){
    val hall get()=Cabinet.entries[index]
    val ids get()=displays[index]
    val stars get()=records.sum()
    val fee get()=when{stars>=18->0;stars>=9->1;else->2}
    fun lineup(items:List<CollectedSword>)=ids.map{key->
        if(key.isEmpty())null else items.firstOrNull{it.id==key && hall.accepts(it)}
    }
    fun fill(keys:List<String>)=copy(displays=displays.toMutableList().apply{
        this[index]=List(3){keys.getOrNull(it).orEmpty()}
    })
    fun arrange(items:List<CollectedSword>,slot:Int,id:String):Museum{
        if(slot !in 0..2 || id.isNotEmpty() && items.none{it.id==id && hall.accepts(it)})return this
        val a=ids.toMutableList()
        val other=ids.indexOf(id)
        if(other>=0 && id.isNotEmpty())a[other]=a[slot]
        a[slot]=id
        return fill(a)
    }
}

internal fun ForgeAccount.curate(m:Museum)=if(m==archive.cases)this else copy(archive=archive.copy(cases=m))
internal fun ForgeAccount.certify():ForgeAccount{
    val b=archive.cases
    val rank=b.hall.rating(b.lineup(collection).filterNotNull())
    val n=rank-b.records[b.index]
    val secret=rank==3 && b.hall==Cabinet.MOON && b.lineup(collection).filterNotNull().all(b.hall.eligible)
    val stamped=if(secret && ForgeAchievement.MUSEUM_SECRET !in achievements)
        copy(achievements=achievements+ForgeAchievement.MUSEUM_SECRET) else this
    if(n<=0)return stamped
    val after=b.copy(records=b.records.toMutableList().apply{this[b.index]=rank})
    return stamped.curate(after).copy(coins=coins+(n*250).toBigInteger()).earn(n*2)
}
internal fun ForgeAccount.reserveForm(i:Int):ForgeAccount{
    val b=archive.cases
    if(i !in -1 until BladeLook.FORM_COUNT || b.draft==i)return this
    val fee=if(i<0)0 else b.fee
    if(guild.stamps+b.deposit<fee)return this
    return curate(b.copy(draft=i,deposit=fee)).copy(guild=guild.copy(stamps=guild.stamps+b.deposit-fee))
}
internal fun ForgeLedger.useDraft():ForgeLedger{
    val b=account.archive.cases
    if(b.draft<0 || game.phase!=Phase.FORGE || game.held>=0 || game.strikes!=0 || game.orderSlip!=null)return this
    val after=b.copy(draft= -1,deposit=0,used=(b.used+1).coerceAtMost(999999))
    val tool=game.hammerVariant
    val perk=when(tool){
        51->" · 弦月护印"
        52->" · 流环蓄能"
        53->" · 天阙火种"
        else->""
    }
    return ForgeLedger(game.copy(look=game.look.copy(form=b.draft,print= -1),
        ward=game.ward || tool==51,
        charge=if(tool==52)(game.charge+2).coerceAtMost(10) else game.charge,
        bonus=if(tool==53)(game.bonus+3).coerceAtMost(8) else game.bonus,
        last="藏阁预约 · ${BladeLook.names[b.draft]}  已上砧，首锤显形$perk"),account.curate(after))
}

internal object MuseumSave{
    fun write(b:Museum)=JSONObject().apply{
        put("display",JSONArray(b.displays.flatten()))
        put("best",JSONArray(b.records))
        put("room",b.index)
        put("draft",b.draft)
        put("deposit",b.deposit)
        put("used",b.used)
    }
    fun read(j:JSONObject?):Museum{
        j ?:return Museum()
        val arr=j.optJSONArray("display")
        val grades=j.optJSONArray("best")
        val form=j.optInt("draft",-1).takeIf{it in BladeLook.names.indices} ?: -1
        val rows=List(Cabinet.entries.size){row->
            val seen=mutableSetOf<String>()
            List(3){i->arr?.optString(3*row+i,"")?.takeIf{it.length<=128 && seen.add(it)}.orEmpty()}
        }
        return Museum(rows,List(Cabinet.entries.size){(grades?.optInt(it) ?:0).coerceIn(0,3)},j.optInt("room").coerceIn(Cabinet.entries.indices),
            form,if(form>=0)j.optInt("deposit").coerceIn(0,2) else 0,j.optInt("used").coerceIn(0,999999))
    }
}
