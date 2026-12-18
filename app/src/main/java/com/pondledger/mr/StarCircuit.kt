package com.pondledger.mr

import kotlin.math.abs

/** Four ports per tile, clockwise from the far edge (-Z). Coordinates are row-major. */
internal class StarCircuit(val id:Int) {
    val chapter=id/6
    val round=id%6
    val title get()=chapters[chapter]+" · "+listOf("壹","贰","叁","肆","伍","陆")[round]
    val source:Int
    val tree=IntArray(16)
    val set=IntArray(16){-1}
    val sign=IntArray(16){1}
    val rootCells:List<Int>
    val groups:List<IntArray>
    val initial:Int
    val par:Int
    val destinations:Int
    val editable:List<Int>
    val lesson get()=when(chapter){
        0->"从金色光源接通全部方块。带铜钉的机关固定。"
        1->"从边角找突破口。每条光路都要有另一端。"
        2->"同色边框两块同转。其余可分别调节。"
        3->"同色边框互为镜像，转动一块，另一块反转。"
        4->"三块同色机关联动，留意中心的反向标记。"
        else->"同时有同转与反转的组合。先接好固定端，再看分支。"
    }
    companion object{
        val chapters=listOf("初灯","长街","双星","映月","雁阵","万象")
        val levels by lazy{List(36){StarCircuit(it)}}
        fun spin(mask:Int,angle:Int):Int{
            val n=angle and 3
            return ((mask shl n) or (mask ushr (4-n))) and 15
        }
        fun next(cell:Int,d:Int)=when{
            d==0 && cell>=4->cell-4
            d==1 && cell%4!=3->cell+1
            d==2 && cell<12->cell+4
            d==3 && cell%4!=0->cell-1
            else-> -1
        }
    }
    init{
        // Stable generator. Connect exactly one new cell per edge, never an isolated island.
        var seed=62711L+id*43193L
        fun rand(n:Int):Int{
            seed=(seed*1664525+1013904223) and 0xffffffffL
            return ((seed ushr 11)%n).toInt()
        }
        source=listOf(5,6,9,10)[rand(4)]
        var marked=1 shl source
        repeat(15){
            val fringe=mutableListOf<Int>()
            for(i in 0..15)if(marked and (1 shl i)!=0)for(d in 0..3){
                val j=next(i,d)
                if(j>=0 && marked and (1 shl j)==0)fringe.add(i*4+d)
            }
            val edge=fringe[rand(fringe.size)]
            val i=edge/4
            val d=edge%4
            val j=next(i,d)
            tree[i]=tree[i] or (1 shl d)
            tree[j]=tree[j] or (1 shl (d xor 2))
            marked=marked or (1 shl j)
        }
        destinations=tree.indices.filter{it!=source && Integer.bitCount(tree[it])==1}.fold(0){mask,i->mask or (1 shl i)}
        val bag=tree.indices.filter{it!=source && tree[it]!=15}.toMutableList()
        for(i in bag.lastIndex downTo 1){
            val j=rand(i+1)
            val temp=bag[j]
            bag[j]=bag[i]
            bag[i]=temp
        }
        val total=minOf(bag.size,when(chapter){0->round+2;1->round+8;else->11+round})
        val joined=when(chapter){0,1->0;2,3->1+round/2;4->2+round/3;else->4}
        val links=mutableListOf<IntArray>()
        var offset=0
        while(offset<total){
            val k=links.size
            val size=when{
                k>=joined->1
                chapter==4 || chapter==5 && k%2==1->3
                else->2
            }.coerceAtMost(total-offset)
            val group=IntArray(size){j->
                val cell=bag[offset+j]
                set[cell]=k
                if(j==1 && (chapter in 3..4 || chapter==5 && (k!=0 || round%2==1)))sign[cell]= -1
                cell
            }
            links.add(group)
            offset+=size
        }
        groups=links
        rootCells=groups.map{it.first()}
        editable=set.indices.filter{set[it]>=0}
        var hash=0
        for((k,group) in groups.withIndex()){
            val amount=if(chapter==0 && round<2)3 else 1+rand(3)
            val delta=if(amount==2 && group.all{spin(tree[it],2)==tree[it]})1 else amount
            hash=hash or (delta shl (k*2))
        }
        initial=hash
        par=rootCells.sumOf{abs(correction(initial,it))}
    }
    fun linked(i:Int)=set[i]>=0 && groups[set[i]].size>1
    fun offset(hash:Int,i:Int)=if(set[i]<0)0 else (hash ushr (2*set[i]) and 3)*sign[i]
    fun adjust(hash:Int,i:Int,dir:Int):Int{
        if(i !in 0..15 || set[i]<0)return hash
        val shift=2*set[i]
        val n=((hash ushr shift)+sign[i]*dir) and 3
        return (hash and (3 shl shift).inv()) or (n shl shift)
    }
    fun correction(hash:Int,i:Int):Int{
        if(set[i]<0)return 0
        val n=(4-offset(hash,i)) and 3
        if(n==2 && groups[set[i]].all{spin(tree[it],2)==tree[it]})return 0
        return if(n==3)-1 else n
    }
    fun masks(hash:Int)=List(16){spin(tree[it],offset(hash,it))}
    fun light(ports:List<Int>):Int{
        var power=1 shl source
        var pending=power
        while(pending!=0){
            val i=Integer.numberOfTrailingZeros(pending)
            pending=pending and (pending-1)
            for(d in 0..3)if(ports[i] and (1 shl d)!=0){
                val j=next(i,d)
                if(j<0 || power and (1 shl j)!=0 || ports[j] and (1 shl (d xor 2))==0)continue
                power=power or (1 shl j)
                pending=pending or (1 shl j)
            }
        }
        return power
    }
}

/** The log contains one validated clockwise (A..P) or counterclockwise (a..p) move per step. */
data class CircuitRun(
    val id:Int,val log:String="",val undo:Int=0,val hints:Int=0,val aligned:Int=0,
    val suggested:Int= -1,val reverse:Boolean=false
){
    internal val board get()=StarCircuit.levels[id]
    val turns by lazy{
        var h=board.initial
        for(c in log)h=board.adjust(h,c.uppercaseChar()-'A',if(c.isLowerCase())-1 else 1)
        h
    }
    val ports by lazy{board.masks(turns)}
    val lit by lazy{board.light(ports)}
    val total get()=Integer.bitCount(lit)
    val done get()=lit==65535
    val full get()=log.length>=512
    val hintDir get()=if(suggested<0)0 else board.correction(turns,suggested)
    val help get()=if(suggested<0)board.lesson else
        "看白框  ·  第 ${suggested/4+1} 行第 ${suggested%4+1} 格   "+if(hintDir<0)"逆转一次" else "顺转 ${hintDir} 次"
    fun move(i:Int):CircuitRun{
        if(done || full || i !in board.editable)return this
        return copy(log=log+((if(reverse)'a' else 'A')+i),suggested= -1)
    }
    private fun choice()=board.rootCells.filter{board.correction(turns,it)!=0}.maxByOrNull{i->
        val touched=board.adjust(turns,i,board.correction(turns,i))
        Integer.bitCount(board.light(board.masks(touched)))*4+if(board.linked(i))1 else 0
    }
    fun hint():CircuitRun{
        if(done || full || suggested>=0)return this
        val i=choice() ?:return this
        return copy(suggested=i,hints=hints+1,reverse=board.correction(turns,i)<0)
    }
    fun align(book:CircuitBook):CircuitRun{
        if(done || aligned>=book.rank(CircuitArt.MEND))return this
        val i=suggested.takeIf{it>=0} ?:choice() ?:return this
        val n=board.correction(turns,i)
        if(log.length+abs(n)>512)return this
        val step=((if(n<0)'a' else 'A')+i).toString()
        return copy(aligned=aligned+1,log=log+step.repeat(abs(n)),suggested= -1)
    }
    fun rewind(book:CircuitBook):CircuitRun{
        if(done || undo>=book.rewinds || log.isEmpty())return this
        return copy(undo=undo+1,log=log.dropLast(1),suggested= -1)
    }
    fun stars(b:CircuitBook):Int{
        if(!done)return 0
        val excess=log.length-board.par-b.rank(CircuitArt.EASE)
        return when{
            excess>4->1
            excess>0 || hints>b.rank(CircuitArt.GUIDE)->2
            else->3
        }
    }
}

enum class CircuitArt(val title:String,val detail:String){
    EASE("留白","三星步数上限每阶多 1 步。二星允许再多 4 步。"),
    GUIDE("寻路","每局可用 1 次提示／阶而保留三星资格。"),
    MEND("归位","每局自动校正一组机关／阶，计入实际步数。"),
    SPOOL("回丝","每局多撤回 1 次／阶。撤回同时退回步数。"),
    CASH("金脉","每颗织星多领 12 金币／阶，已有织星追补。"),
    PINK("灯市","每累计 3 织星多领 1 朵灯花／阶，已有织星追补。"),
    HEART("灯心","本件第一次精准落锤在入神外多蓄能 1 格／阶。"),
    BANK("流金","第三锤起连续精准，再加 2 张大成功签／阶。"),
    GLASS("琉璃","本件没有损伤时，每阶少 1 张损伤签。"),
    DUSK("余晖","本件每次入神多持续 0.18 秒／阶。"),
    STREAM("星河","佩戴淬印后，精准升值额外增加 4%／阶。"),
    FOUR("四隅","两端精准命中时存下 1 枚火种／阶。");
    val forge get()=ordinal>=6
}

data class CircuitBook(
    val medals:List<Int> = List(36){0},val levels:List<Int> = List(CircuitArt.entries.size){0},
    val equipped:Int= -1,val run:CircuitRun?=null,val clears:Int=0,val perfect:Int=0
){
    val stars get()=medals.sum()
    val free get()=stars-levels.sumOf{it*it}
    val rewinds get()=1+rank(CircuitArt.SPOOL)
    fun rank(k:CircuitArt)=levels[k.ordinal]
    fun cost(k:CircuitArt)=rank(k)*2+1
    val gold get()=stars*(40+12*rank(CircuitArt.CASH))
    val petals get()=stars/3*rank(CircuitArt.PINK)
    val chosen get()=CircuitArt.entries.getOrNull(equipped)?.takeIf{it.forge && rank(it)>0}
    val sigil get()=chosen?.let{it.ordinal*4+rank(it)} ?:0
    fun open(i:Int)=i in 0..35 && (i==0 || medals[i-1]>0 || (i%6==0 && stars>=i*2))
    fun chapter(i:Int)=medals.subList(i*6,i*6+6).sum()
    fun start(id:Int)=if(!open(id))this else copy(run=CircuitRun(id))
    fun learn(k:CircuitArt):CircuitBook{
        if(rank(k)>=3 || cost(k)>free)return this
        return copy(levels=levels.toMutableList().apply{this[k.ordinal]++},
            equipped=if(k.forge && chosen==null)k.ordinal else equipped)
    }
    fun wear(k:CircuitArt):CircuitBook{
        if(!k.forge || rank(k)==0)return this
        return copy(equipped=if(equipped==k.ordinal)-1 else k.ordinal)
    }
    fun change(op:(CircuitRun)->CircuitRun):CircuitBook{
        val before=run ?:return this
        if(before.done)return this
        val after=op(before)
        if(after.id!=before.id || after==before)return this
        if(!after.done)return copy(run=after)
        val id=after.id
        val score=after.stars(this)
        return copy(run=after,medals=medals.toMutableList().apply{this[id]=maxOf(this[id],score)},
            clears=(clears+1).coerceAtMost(999999),perfect=if(after.hints+after.aligned+after.undo==0 &&
                after.log.length<=after.board.par)perfect or (1 shl after.board.chapter) else perfect)
    }
}

internal fun ForgeAccount.withCircuit(next:CircuitBook):ForgeAccount{
    val old=archive.circuit
    if(old==next)return this
    val earned=(next.gold-old.gold).coerceAtLeast(0)
    val flowers=(next.petals-old.petals).coerceAtLeast(0)
    return copy(archive=archive.copy(circuit=next),coins=coins+earned.toBigInteger(),
        lanterns=if(flowers==0)lanterns else lanterns.copy(petals=(lanterns.petals+flowers).coerceAtMost(999999)))
        .earn((next.stars-old.stars).coerceAtLeast(0))
}

internal fun ForgeGame.sigil(k:CircuitArt)=if(k.forge && glowSeal/4==k.ordinal)glowSeal and 3 else 0
