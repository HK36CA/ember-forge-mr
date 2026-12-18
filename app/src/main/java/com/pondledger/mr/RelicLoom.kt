package com.pondledger.mr

import com.pondledger.mr.Relic.*

/** A school counts stacked layers, while the permanent museum counts different relics. */
enum class RelicHouse(val title:String,vararg val pieces:Relic){
    FIRE("丹焰",COAL,Relic.INK,GLASS,STARFIRE,CINDER,PLUME),
    WATERWAY("潮汐",SCALE,SALT,WATER,SUNSTONE,DEW,PEARL),
    NIGHT("星轨",LENS,RULER,PUPIL,ASTROLABE,ORBIT,MERIDIAN),
    MARKET("商路",TOLL,PURSE,MAP,FLAG,SEAL,AMULET),
    SONG("鸣律",BELL,ECHO,CHIME,FIREFLY,TASSEL,DRUM),
    STONEWORK("翠玉",MOTH,RING,DUST,CRUCIBLE,STONE,MOSS,JADECORE);

    val mask=pieces.fold(0L){mask,r->mask or (1L shl r.ordinal)}
    fun layers(g:ForgeGame):Int{
        var n=0
        for(r in pieces)n+=g.count(r).coerceAtMost(6)
        return n
    }
    fun rank(g:ForgeGame)=(layers(g)/2).coerceAtMost(3)
}
internal val Relic.house get()=RelicHouse.entries.first{this in it.pieces}

enum class RelicPath(val title:String,val lore:String){
    SUSTAIN("长明","每阶为每件的首次入神延长 0.4 秒。"),
    IGNITE("飞焰","每次点燃入神存 2 枚火种／阶，但入神缩短 0.3 秒／阶。"),
    RIPPLE("浅汐","淬印消耗每阶少 1 格，最低 1 格。"),
    SURGE("返潮","淬印后多得 2 格蓄能／阶，可直接蓄满。"),
    MOON("镜月","解锁月虹印。带月虹印时，每阶多 3 张成功签。"),
    HUNT("追星","精准命中两端或眼动锁定后精准命中，多 5 张大成功签／阶。"),
    ROYAL("御用","所有委托的酬金提高 18%／阶。"),
    DEALER("远贩","卖价提高 12%／阶，超贡分成每阶多 3 个百分点。"),
    ENCORE("续拍","每阶让每件作品多保留一次中断的精准连击。"),
    CODA("终曲","每逢连续精准第四锤，多 8 张大成功签／阶。"),
    MEND("金缮","每件前几次损伤不掉品级并多存 1 枚火种，每阶生效一次。"),
    POLISH("精雕","第六锤成剑时，若已有四次精准，剑值再提高 12%／阶。");

    val house get()=RelicHouse.entries[ordinal/2]
}

data class RelicLoom(val sand:Int=0,val branches:Int=0,val echoes:Int=0,val built:Int=0){
    fun path(h:RelicHouse):RelicPath?{
        val n=(branches ushr (2*h.ordinal)) and 3
        return if(n in 1..2)RelicPath.entries[2*h.ordinal+n-1] else null
    }
    fun choose(p:RelicPath):RelicLoom{
        val shift=p.house.ordinal*2
        return copy(branches=(branches and (3 shl shift).inv()) or ((1+p.ordinal%2) shl shift))
    }
    fun add(n:Int)=if(n<=0)this else copy(sand=(sand+n).coerceAtMost(999))
    companion object{const val PRICE=3}
}

internal fun ForgeGame.power(p:RelicPath):Int=if(loom.path(p.house)==p)p.house.rank(this) else 0
internal val ForgeGame.sandReward get()=(if(paid)1 else 0)+(if(commissionPaid)1 else 0)
internal val ForgeGame.loomReady get()=phase==Phase.MATERIAL && held<0 && !council
internal val ForgeGame.needsChoice get()=loomReady && RelicHouse.entries.any{loom.path(it)==null && it.rank(this)>0}

internal fun ForgeGame.tune(p:RelicPath):ForgeGame{
    if(!loomReady || p.house.rank(this)==0 || loom.path(p.house)==p)return this
    return copy(loom=loom.choose(p),last="${p.house.title} · ${p.title} 已启用，当前 ${p.house.rank(this)} 阶。")
}

internal fun ForgeGame.synthesize(r:Relic):ForgeGame{
    if(!loomReady || loom.sand<RelicLoom.PRICE || count(r)>=r.limit)return this
    val stock=relics.toMutableList().apply{this[r.ordinal]++}
    val replace=r.ordinal in shelf && stock[r.ordinal]>=r.limit
    // Preserve the other two offers and the saved strike RNG if a capped item leaves the shelf.
    val updated=if(!replace)shelf else {
        val spare=Relic.entries.first{!it.needsEyes && it.ordinal !in shelf && stock[it.ordinal]<it.limit}
        shelf.map{if(it==r.ordinal)spare.ordinal else it}
    }
    return copy(relics=stock,shelf=updated,loom=loom.copy(sand=loom.sand-RelicLoom.PRICE,built=loom.built+1),
        value=if(r==RING)value+2.toBigInteger() else value,last="熔成${r.title} · ${r.house.title}增加一层。")
}

data class RelicAlbum(val seen:Long=0L,val peaks:List<Int> = List(RelicPath.entries.size){0}){
    fun known(r:Relic)=seen and (1L shl r.ordinal)!=0L
    fun count(h:RelicHouse)=java.lang.Long.bitCount(seen and h.mask)
    fun complete(h:RelicHouse)=seen and h.mask==h.mask
    val size get()=java.lang.Long.bitCount(seen)
    fun record(g:ForgeGame):RelicAlbum{
        var bits=seen
        for(r in Relic.entries)if(g.count(r)>0)bits=bits or (1L shl r.ordinal)
        val improved=peaks.toMutableList()
        for(h in RelicHouse.entries){
            val i=g.loom.path(h)?.ordinal ?:continue
            improved[i]=maxOf(improved[i],h.rank(g))
        }
        return if(bits==seen && peaks==improved)this else RelicAlbum(bits,improved)
    }
}

/** Completed collections grant a permanent one-sand rebate on the opening gift of that school. */
internal fun ForgeAccount.catalog(g:ForgeGame):ForgeAccount{
    val book=album.record(g)
    if(book===album)return this
    val newSets=RelicHouse.entries.count{!album.complete(it) && book.complete(it)}
    return copy(album=book).earn(newSets*5)
}
