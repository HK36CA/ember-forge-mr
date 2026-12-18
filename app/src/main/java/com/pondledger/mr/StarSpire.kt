package com.pondledger.mr

/** Five anvil targets, numbered from left to right. Each city has its own repeating phrase.
 * The phrase changes direction, starting lane and gold notes on successive floors. */
enum class SkyCity(val title:String,val guardian:String,val path:String,val colorTitle:String){
    DAWN("云门初晓","鸣钟人","21232301234","晨钟鎏光"),
    SHELL("螺旋海塔","听潮人","01234321023","碧海星螺"),
    LEAF("悬树莲池","守林人","20241423132","莲心浮翠"),
    FIRE("绯红炎口","逐火人","04132420314","焰山赤霄"),
    ICE("雪夜天宫","掌灯人","01432104312","冰原流萤"),
    DREAM("蝶镜星湖","织梦人","13120242431","幻蝶紫梦"),
    TIME("流沙王城","司时人","43202140312","时砂碎金"),
    WHALE("鲸影月湾","渡星人","23210430142","沧溟月华"),
    CLOUD("落英仙桥","绣云人","01243202134","绮云桃夭"),
    ECLIPSE("日蚀王座","余烬之主","40314203124","蚀日王辉")
}

enum class SpireBoon(val title:String,val detail:String){
    EDGE("雁返","精准命中两端标记，每次多得 1 分。"),
    CENTER("定盘","精准命中正中的标记，每次多得 1 分。"),
    SUN("日照","精准命中金点，每次多得 1 分。"),
    RHYTHM("余音","在本层连续精准，每逢第 2、4、6、8 锤多得 1 分。"),
    FINISH("归弦","末锤精准多得 2 分。"),
    GOLD("点金","过层额外得 1 星辉。"),
    FANG("踏险","走险道时，首个精准落锤多得 3 分。"),
    MOON("拾月","全中或过守门层回复 1 格灯火。"),
    CLOVER("长青","立刻增加 1 格灯火上限并回满灯火。"),
    WIND("顺风","第 5、10 层守门人门槛降低 2 分。"),
    SHIELD("金钟","抵消一次失手的掉灯惩罚。"),
    FOUNTAIN("灵泉","每层第一次命中金点时，作品多蓄能 2 格。")
}

enum class SpireStudy(val title:String,val detail:String){
    LAMP("长明","新登一城时，每阶多 1 格灯火。"),
    MERIT("连城","从二连胜起，每阶多覆盖一层，每层额外获得 1 星辉。"),
    CROWN("冠冕","守门层过关时，每阶额外获得 1 星辉。"),
    ROAD("问路","每阶每城可多重抽一次三选一。"),
    ECHO("回响","每阶每城前 1、2、3 层的首锤精准多得 1 分。"),
    PEAK("逐风","走险道过关每阶额外获得 1 星辉。"),
    EMBER("温炉","金点全中过关，作品每阶多蓄能 1 格。"),
    COMET("流星","过关时若全精准，作品每阶多储存 1 枚火种。"),
    AURORA("极光","过关时若正在入神，每阶延长 0.2 秒。"),
    BELL("清音","每五层有每阶一次清音保护，险道失手时只扣 1 格灯火。"),
    STAMP("云印","每到一城第 10 层过关，额外获得每阶 1 枚工会印章。"),
    LIGHT("明镜","每阶依次解锁第 2、5、8 层的回复，过关多回 1 格灯火。")
}

/** Only one active city, shared by all contracts. A new epoch invalidates other slots'
 * unfinished attempts after a gate or route change. */
data class SpireRun(
    val city:Int,val step:Int=0,val gale:Boolean=false,val lamps:Int=3,val max:Int=3,
    val cards:Int=0,val spent:Boolean=false,val streak:Int=0,val draws:Int=0,val saves:Int=0,
    val seed:Int=0,val paused:Boolean=false
){
    val place get()=SkyCity.entries[city]
    val floor get()=city*10+step
    val boss get()=step==4 || step==9
    val expected get()=when(step){in 0..1->0;in 2..4->1;in 5..7->2;else->3}
    val choose get()=cards.countOneBits()<expected
    val limit get()=4+city/4+(if(boss)1 else 0)+(if(gale)1 else 0)
    val goal get()=limit+city/3+(if(boss)2 else 0)+(if(gale)3 else 0)-
        (if(boss && has(SpireBoon.WIND))2 else 0)
    val mask get()=(1 shl limit)-1
    val gold get()=(1 shl ((city+step*2)%(limit-1))) or (1 shl (limit-1))
    val ready get()=!paused && !choose
    val options get()=SpireBoon.entries.filterNot(::has).shuffled(kotlin.random.Random(seed+floor*283+draws*1669)).take(3)
    fun has(k:SpireBoon)=cards and (1 shl k.ordinal)!=0
    fun lane(n:Int):Int{
        val p=place.path
        val offset=(step*3+if(gale)5 else 0)%p.length
        val index=Math.floorMod(offset+if(step%2==0)n else -n,p.length)
        val x=p[index]-'0'
        return if((step/2+if(gale)1 else 0)%2==1)4-x else x
    }
    fun golden(n:Int)=n in 0 until limit && gold and (1 shl n)!=0
    fun take(k:SpireBoon):SpireRun{
        if(!choose || k !in options)return this
        val more=k==SpireBoon.CLOVER
        return copy(cards=cards or (1 shl k.ordinal),max=if(more)max+1 else max,lamps=if(more)max+1 else lamps)
    }
}

data class SpireBook(
    val medals:List<Int> = List(100){0},val ranks:List<Int> = List(SpireStudy.entries.size){0},
    val light:Int=0,val epoch:Long=1L,val run:SpireRun?=null,val report:String="",
    val best:Int=0,val gales:Int=0,val perfect:Int=0,val ended:Int= -1,val hidden:Boolean=false
){
    val stars get()=medals.sum()
    val highest get()=medals.indexOfLast{it>0}+1
    val gateLights get()=SkyCity.entries.fold(0){mask,city->if(cleared(city.ordinal))mask or (1 shl city.ordinal) else mask}
    val cities get()=gateLights.countOneBits()
    val nextEpoch get()=if(epoch==Long.MAX_VALUE)1L else epoch+1
    fun rank(k:SpireStudy)=ranks[k.ordinal]
    fun price(k:SpireStudy)=when(rank(k)){0->4;1->10;2->18;else->0}
    fun cleared(i:Int)=medals.getOrNull(i*10+9)?.let{it>0}==true
    fun open(i:Int)=i in SkyCity.entries.indices && (i==0 || cleared(i-1))
    fun cityStars(i:Int)=medals.drop(i*10).take(10).sum()
    fun learn(k:SpireStudy):SpireBook{
        val cost=price(k)
        if(cost !in 1..light)return this
        return copy(light=light-cost,ranks=ranks.toMutableList().apply{this[k.ordinal]++})
    }
    fun enter(i:Int):SpireBook{
        if(run!=null || !open(i))return this
        val life=3+rank(SpireStudy.LAMP)
        return copy(run=SpireRun(i,lamps=life,max=life,seed=nextEpoch.toInt() and 0xffff),
            epoch=nextEpoch,report="本城每件新作试一层。过层后，作品仍由你处置。",ended= -1)
    }
    fun leave():SpireBook{
        if(run==null)return this
        return copy(run=null,epoch=nextEpoch,report="已离开${run.place.title}，保留星级与星辉。",ended=run.city)
    }
    fun route(fast:Boolean):SpireBook{
        val r=run ?:return this
        if(!r.ready || r.gale==fast)return this
        return copy(run=r.copy(gale=fast),epoch=nextEpoch,report="已选择"+(if(fast)"险道" else "石桥")+"，下一件生效。")
    }
    fun pause():SpireBook{
        val r=run ?:return this
        // Pausing suspends this piece too. A still-live attempt can be continued before another hit.
        return copy(run=r.copy(paused=!r.paused))
    }
    fun take(k:SpireBoon):SpireBook{
        val r=run ?:return this
        val boosted=r.take(k)
        if(boosted===r)return this
        return copy(run=boosted,epoch=nextEpoch,report="本城获得「${k.title}」  ${k.detail}")
    }
    fun shuffle():SpireBook{
        val r=run ?:return this
        if(!r.choose || r.draws>=1+rank(SpireStudy.ROAD))return this
        val more=r.copy(draws=r.draws+1)
        return copy(run=if(more.options.toSet()!=r.options.toSet())more else
            (1..24).map{more.copy(seed=(r.seed+it) and 65535)}.firstOrNull{it.options.toSet()!=r.options.toSet()} ?:more)
    }
    fun live(g:ForgeGame?):Boolean{
        val r=run ?:return false
        val t=g?.climb ?:return false
        return g.phase==Phase.FORGE && r.ready && t.epoch==epoch && t.n==g.strikes && t.n<r.limit
    }
}

data class SpireAttempt(val epoch:Long,val n:Int=0,val hits:Int=0,val points:Int=0){
    val accurate get()=hits.countOneBits()
    val streak get()=if(n==0)0 else Integer.numberOfLeadingZeros((hits.inv() and ((1 shl n)-1)) shl (32-n)).coerceAtMost(n)

    fun hit(b:SpireBook,lane:Int,precise:Boolean):SpireAttempt{
        val r=b.run ?:return this
        if(!precise)return copy(n=n+1)
        val shine=r.golden(n)
        var gain=if(shine)3 else 2
        if(n==0 && r.step<b.rank(SpireStudy.ECHO))gain++
        if((lane==0 || lane==4) && r.has(SpireBoon.EDGE))gain++
        if(lane==2 && r.has(SpireBoon.CENTER))gain++
        if(shine && r.has(SpireBoon.SUN))gain++
        if(streak%2==1 && r.has(SpireBoon.RHYTHM))gain++
        if(n==r.limit-1 && r.has(SpireBoon.FINISH))gain+=2
        if(r.gale && hits==0 && r.has(SpireBoon.FANG))gain+=3
        return copy(n=n+1,hits=hits or (1 shl n),points=points+gain)
    }
    fun stars(r:SpireRun):Int{
        if(n!=r.limit || points<r.goal)return 0
        val gold=hits and r.gold==r.gold
        return when{
            accurate==n || r.gale && gold && accurate>=n-1->3
            gold->2
            else->1
        }
    }
}
