package com.pondledger.mr

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The live board and the panel share the same selection and transaction callbacks. */
internal class GardenDesk(
    private val current:()->ForgeAccount?,
    private val commit:(ForgeAccount,Int)->Unit
){
    var mode by mutableStateOf(GardenAction.TEND)
        private set
    var seed by mutableStateOf(Bloom.FIRE)
        private set
    var index by mutableIntStateOf(-1)
        private set
    var tab by mutableIntStateOf(0)
        private set
    var message by mutableStateOf("")
        private set
    var revision by mutableIntStateOf(0)
        private set
    fun open(){
        tab=0
        tool(GardenAction.TEND)
    }
    fun tool(next:GardenAction){
        mode=next
        index= -1
        message=""
        revision++
    }
    fun view(i:Int){
        if(i !in 0..5)return
        tab=i
        tool(GardenAction.TEND)
    }
    fun choose(k:Bloom){
        if(current()?.archive?.garden?.unlocked(k)!=true)return
        seed=k
        view(0)
        message="点空位种下${k.title}。花种可以反复使用。"
    }
    private fun change(next:ForgeAccount,msg:String,note:Int=1){
        val a=current() ?:return
        if(next==a)return
        commit(next,note)
        message=msg
        index= -1
        revision++
    }
    fun tap(i:Int){
        val a=current() ?:return
        val b=a.archive.garden
        if(tab!=0 || i !in b.plots.indices)return
        if(i>=b.spaces){message="在花圃研习里升级「藤架」可增加花位。";return}
        val pot=b.plots[i]
        val k=pot.flower
        if(mode!=GardenAction.TEND && index==i){tool(mode);return}
        when(mode){
            GardenAction.TEND->when{
                k==null->change(a.grow(b.plant(i,seed)),"已种下${seed.title}，还需 ${seed.turns} 轮。")
                pot.ripe->change(a.pickFlower(i),"采收${k.title}。"+if(b.unlocked(k))"花材已收入花袋。" else "已永久解锁花种！",4)
                else->message="${k.title}还差 ${pot.remaining} 轮。浇灌全园或回到契约精饰一件作品。"
            }
            GardenAction.MOVE->when{
                index<0 && k==null->message="先选有花的格子。"
                index<0->{index=i;message="选目标位移栽，已有花会互换。"}
                else->{
                    val moved=b.move(index,i)
                    if(moved==b)tool(mode) else change(a.grow(moved),"移栽成功，花期保留。",2)
                }
            }
            GardenAction.PAIR->when{
                !pot.ripe->message="请先让两朵花都开花。"
                index<0->{index=i;message="选上下左右相邻的另一朵成熟花。点原位取消。"}
                !b.adjacent(index,i)->message="只可上下左右相邻。可先移栽换位。"
                else->{
                    val child=b.pair(index,i)
                    if(child==null)message="这两种花不能合绽，查看花谱里的配方。点原位取消。"
                    else change(a.bloomPair(index,i),"两朵原花已采收，第 ${i+1} 格长出${child.title}。",4)
                }
            }
        }
    }
    fun fill(){
        val a=current() ?:return
        change(a.grow(a.archive.garden.fill(seed)),"空位已种满${seed.title}。")
    }
    fun gather(){
        val a=current() ?:return
        val b=a.archive.garden
        change(a.pickAll(),"采收 ${b.ripe} 朵花。新花种已登记。",4)
    }
    fun rain(){
        val a=current() ?:return
        val old=a.archive.garden
        val b=old.rain()
        change(a.grow(b),"全园生长一轮，新增 ${b.ripe-old.ripe} 朵成熟花。",3)
    }
    fun exchange(){
        val a=current() ?:return
        val n=a.archive.garden.rate
        change(a.buyRain(),"印章 −1   花露 +$n",2)
    }
    fun send(i:Int,rank:Int){
        val a=current() ?:return
        val n=a.sendFlowers(i,rank)
        change(n,"花笺升至 ${rank+1} 星   金币 +${n.coins-a.coins}   印章 +1",4)
    }
    fun perfume(i:Int){
        val a=current() ?:return
        val b=a.archive.garden.wear(i)
        change(a.grow(b),b.fragrance?.let{"已预留${it.title}。下件上砧时消耗。"} ?:"已取消，花材已退回。",2)
    }
    fun study(k:BloomSkill,r:Int){
        val a=current() ?:return
        val b=a.archive.garden
        if(b.rank(k)==r)change(a.grow(b.learn(k)),"${k.title} · ${r+1} 阶",3)
    }
}
