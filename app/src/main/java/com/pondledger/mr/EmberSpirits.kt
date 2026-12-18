package com.pondledger.mr

import kotlin.math.*

enum class Hearthling(val title:String,val valley:String,val color:Int,val trim:Int,val gift:String,val giftText:String){
    FOX("焰耳狐","晚霞坡",0xFF6025,0xFFDB59,"引燃","每三次连续精准额外蓄能，满阶时再多一格。"),
    BUNNY("霜团兔","雪绒原",0x9DEFFF,0xFF98C3,"覆雪","用完潮汐护印后，后续损伤的剑值保留比例提高。"),
    FAWN("青芽鹿","苔泉谷",0x22CD86,0xECFF68,"新芽","第一锤后送火种，满阶时再送一枚。"),
    RAY("澜翼鳐","海天镜",0x2984FF,0x66FFF7,"潮回","淬印时返还蓄能，满阶时多返还一格。"),
    CAT("玄铃猫","月影巷",0x8653F7,0xFF82F4,"藏星","每件作品第四锤起，精准时增加大成功签。"),
    OWL("日轮鸮","日晷塔",0xF7A328,0xFFF5C6,"昼长","当一轮入神自然结束时，为下一轮留下蓄能。");

    fun power(rank:Int)=when(this){
        FOX,FAWN,RAY,OWL->if(rank>=6)2 else 1
        BUNNY->3+rank
        CAT->1+rank
    }
    fun unit()=when(this){BUNNY->"%";CAT->" 签";FAWN->" 枚";else->" 格"}
    fun effect(rank:Int)="$gift · +${power(rank)}${unit()}"
}

data class HearthBond(val pet:Int= -1,val rank:Int=0) {
    val kind get()=Hearthling.entries.getOrNull(pet)
    fun bonus(t:Hearthling)=if(kind==t && rank in 1..6)t.power(rank) else 0
}

data class SpiritBook(
    val fruit:Int=2,val ranks:List<Int> = List(Hearthling.entries.size){0},
    val pet:Int= -1,val medals:List<Int> = List(SparkCourses.COUNT){0},
    val records:List<Int> = List(SparkCourses.COUNT){0},val trips:Int=0,
    val gathered:Int=0,val longest:Int=0,val last:Int=0,val resting:SparkTrip?=null
){
    val stars get()=medals.sum()
    val bond get()=if(pet in ranks.indices && ranks[pet]>0)HearthBond(pet,ranks[pet]) else HearthBond()
    fun price(index:Int)=ranks.getOrNull(index)?.let { COSTS.getOrNull(it) }
    fun feed(index:Int):SpiritBook{
        val cost=price(index) ?:return this
        if(fruit<cost)return this
        val levels=ranks.toMutableList()
        levels[index]++
        return copy(fruit=fruit-cost,ranks=levels,pet=if(pet<0)index else pet)
    }
    fun bring(id:Int)=if(id== -1 || id in ranks.indices && ranks[id]>0)copy(pet=id) else this
    fun unlocked(id:Int)=when{
        id !in medals.indices -> false
        id>=SparkCourses.NORMAL -> medals[id-SparkCourses.NORMAL]>=2
        id%3==0 -> true
        else -> medals[id-1]>0
    }
    fun add(amount:Int)=if(amount<=0)this else copy(fruit=(fruit.toLong()+amount).coerceAtMost(999999).toInt())
    companion object {private val COSTS=listOf(2,5,8,12,16,22)}
}

internal fun ForgeAccount.tend(before:ForgeGame?,after:ForgeGame):ForgeAccount{
    if(before?.phase!=Phase.FORGE || after.phase!=Phase.FORGE || before.strikes!=5 || after.strikes!=6 ||
        before.totalStrikes+1!=after.totalStrikes)return this
    return copy(spirits=spirits.add(if(after.bladePrecisionHits>=4)2 else 1))
}

internal enum class Cinder(val label:String,val hue:Int){
    SUN("金星",0xFFBA17),ICE("冰晶",0x25E9FF),BUD("青叶",0x64FF69),ASH("紫叉",0xCB45FF)
}

internal data class SparkWave(val target:Int,val meal:Cinder,val other:Int,val extra:Cinder,val shift:Int){
    fun kind(lane:Int):Cinder?=when(lane){target->meal;other->extra;else->null}
}

internal object SparkCourses {
    const val NORMAL=18
    const val COUNT=NORMAL*2
    private val roads=listOf("0102120212010201021210","21012010121012020121","10201210120210212010",
        "02012101210210120120","12021021201021202101","20121021201012012102")
    fun home(id:Int)=Hearthling.entries[(id%NORMAL)/3]
    fun name(id:Int)=(if(id>=NORMAL)"疾风 · " else "")+home(id).valley+" · "+listOf("拾光","岔路","追虹")[id%3]
    fun waves(id:Int)=16+id%3*4+(if(id>=NORMAL)6 else 0)
    fun interval(id:Int)=(1680-id%3*150-(id%NORMAL)/3*53-(if(id>=NORMAL)305 else 0)).toLong()
    private val courses=Array(COUNT){id->lazy { build(id) }}
    fun notes(id:Int)=courses[id].value
    private fun build(id:Int):List<SparkWave>{
        val world=home(id).ordinal
        val hard=id>=NORMAL
        val road=roads[world]
        return List(waves(id)){i->
            val slot=(i+id*5)%road.length
            val lane=if(hard)2-(road[road.lastIndex-slot]-'0') else road[slot]-'0'
            val kind=(i+world+(i/3)*2)%3
            val both=hard || id%3>0 || i>=8
            val bonus=when{
                id%3==0 || (i+world)%4==0 -> Cinder.ASH
                else -> Cinder.entries[(kind+1+i%2)%3]
            }
            val side=if(both)(lane+1+(world+i*3+i/2)%2)%3 else -1
            val shift=if(id%3==2 || hard && i%3==0) 1+i%2 else 0
            SparkWave(lane,Cinder.entries[kind],side,bonus,shift)
        }
    }
}
