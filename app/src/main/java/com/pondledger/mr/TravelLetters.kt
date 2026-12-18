package com.pondledger.mr

/** Eight letters per correspondent. The two endings have independent prerequisites. */
enum class Traveler(val title:String,val trade:String,val north:String,val south:String) {
    LAN("岚","星图师","点亮星台","海上的星"),
    TANG("老唐","飞船船长","追风邮路","归港庆典"),
    XIN("辛婆婆","窑主","开新窑","补旧盏"),
    TICK("砾砾","钟塔信使","寄往昨天","寄往明天");

    internal fun route(n:Int)=when(n){0,1->"初识";in 2..4->north;else->south}
    internal val ids get()=ordinal*8 until (ordinal+1)*8
    internal fun at(n:Int)=ids.first+n
}

internal enum class Delivery(val title:String) {
    TRIBUTE("进贡"), SELL("卖出"), EXHIBIT("收藏"), RELIC("换遗物")
}

internal data class Letter(
    val id:Int,val title:String,val request:String,val reply:String,
    val to:Delivery,val hits:Int,val ore:Ore?=null,val marks:Int=0,
    val method:ForgeMethod?=null,val temper:Temper?=null,val streak:Int=0,
    val frenzy:Boolean=false,val limit:Int=0,val spotless:Boolean=false
) {
    val traveler get()=Traveler.entries[id/8]
    val step get()=id%8
    val previous get()=when(step) { 0-> -1; 5->id-4; else->id-1 }
    val branch get()=traveler.route(step)
    val prize get()=when(step) { 4,7 -> StarGlaze.entries[StarGlaze.COMET.ordinal+2*traveler.ordinal+(if(step==7)1 else 0)];else->null }
    val fee get()=when(step){0,1->100;4,7->700;else->250}
    val stamps get()=if(prize==null)1 else 2
    val pay get()="${fee} 金币 · ${stamps} 印章"+(prize?.let{" · 星釉「${it.title}」"} ?: "")

    private fun needs(g:ForgeGame?,report:(String,Boolean)->Unit){
        if(ore!=null)report(ore.title,g?.ore==ore.ordinal)
        if(method!=null)report(method.title,g?.method==method)
        report(if(limit==0)"至少 ${hits} 锤" else "${hits} 至 ${limit} 锤",
            g!=null && g.strikes>=hits && (limit==0 || g.strikes<=limit))
        if(marks>0)report("精准 ${marks} 锤",g!=null && g.bladePrecisionHits>=marks)
        if(streak>0)report("当前 ${streak} 连",g!=null && g.chain>=streak)
        if(temper!=null)report(temper.label,g?.temper==temper)
        if(frenzy)report("曾入神",g!=null && g.frenzyCount>0)
        if(spotless)report("无损伤",g?.dents==0)
    }
    fun conditions()=buildList { needs(null){ s,_-> add(s) } }.joinToString(" · ")
    fun pending(g:ForgeGame)=buildList { needs(g){ s,ok->if(!ok)add(s) } }
    fun progress(g:ForgeGame):String {
        val work=g.phase==Phase.FORGE || g.phase==Phase.RELICS
        val list=if(work)pending(g).joinToString(" · ") else conditions()
        val missed=work && (ore!=null && g.ore!=ore.ordinal || method!=null && method!=g.method ||
            limit>0 && g.strikes>limit || temper!=null && g.temper!=Temper.NONE && temper!=g.temper)
        return when {
            list.isEmpty() -> "${traveler.title} · 现在${to.title}即可回信"
            missed -> "下件再试 · ${to.title} · "+conditions()
            else -> "${traveler.title} · ${to.title} · $list"
        }
    }
}

data class LetterBook(val done:Int=0,val pinned:Int= -1,val guest:Int= -1,val recent:Int= -1) {
    fun finished(id:Int)=id in 0..31 && done and (1 shl id)!=0
    val count get()=Integer.bitCount(done)
    fun bond(t:Traveler)=t.ids.count(::finished)
    fun canPin(id:Int):Boolean{
        val note=LetterShelf.items.getOrNull(id) ?: return false
        return !finished(id) && (note.previous<0 || finished(note.previous))
    }
    internal val current get()=LetterShelf.items.getOrNull(pinned)?.takeIf{canPin(it.id)}
    internal val visitor get()=Traveler.entries.getOrNull(guest)?.takeIf{bond(it)>0}
    fun follow(id:Int)=if(id== -1 || canPin(id))copy(pinned=id) else this
    fun invite(id:Int)=if(id== -1 || Traveler.entries.getOrNull(id)?.let{bond(it)>0}==true)copy(guest=id) else this
    internal fun advance(letter:Letter):LetterBook {
        if(letter.id!=pinned || !canPin(letter.id))return this
        val t=letter.traveler
        val next=copy(done=done or (1 shl letter.id),pinned= -1,recent=letter.id,guest=if(count==0)t.ordinal else guest)
        // Pause at the fork, leaving the reply open for the player's choice.
        val choices=t.ids.filter(next::canPin)
        return next.follow(choices.singleOrNull() ?: -1)
    }
    internal fun checked():LetterBook {
        var legal=0
        for(n in LetterShelf.items) if(finished(n.id) && (n.previous<0 || legal and (1 shl n.previous)!=0))
            legal=legal or (1 shl n.id)
        val safe=LetterBook(legal)
        return safe.copy(recent=recent.takeIf(safe::finished) ?: -1).follow(pinned).invite(guest)
    }
}

/** Only a successful disposition of this very workpiece can complete a tracked request.
 * The account result is written in the same edit as the consumed blank. */
internal fun ForgeAccount.deliver(before:ForgeGame?,after:ForgeGame,action:Delivery?):ForgeAccount {
    val letter=archive.letters.current ?: return this
    if(before==null || action!=letter.to || before.day!=after.day || after.blanks!=before.blanks-1 ||
        before.totalStrikes!=after.totalStrikes || before.phase!=(if(action==Delivery.RELIC) Phase.RELICS else Phase.FORGE) ||
        letter.pending(before).isNotEmpty())return this
    val book=archive.letters.advance(letter)
    return copy(archive=archive.copy(letters=book),coins=coins+letter.fee.toBigInteger()).earn(letter.stamps)
}
