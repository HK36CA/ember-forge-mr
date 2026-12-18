package com.pondledger.mr

import kotlin.math.min

enum class SkyFleet(val title:String,val lore:String,val hull:Int,val rivets:Int,val stars:Int,val ending:String){
    SUN("丹霞号","加厚船板，最能抵挡缺货时的风暴。",7,3,0,"云隙透出金光。沿岸千盏纸灯接力，把你的航线画进第一张民用航图。"),
    RAIN("听泉号","每站首次交付带印作品，多补 1 格任意货。",5,3,3,"瀑布第一次倒映出帆影。断航百年的峡湾里，摆渡船又点起了灯。"),
    STAR("织夜号","起航铆钉更多，险港装满再得 2 枚。",4,7,10,"星灯依次熄灭，一条新银河在船后长出来。你的名字成了新的方位。")
}

enum class SkyLaw(val title:String,val tip:String){
    HAND("巧手","本件精准达到 3 次"),
    SHINE("鎏光","品级达到 +6"),
    SOFT("无瑕","落锤至少四次且没有损伤"),
    SEAL("花印","带任意淬印"),
    HEAT("焰心","本件触发过入神"),
    RHYTHM("合拍","交货时保持三连精准"),
    TEMPER("绛霞","带赤日印"),
    STILL("细作","文火锻造至少四锤"),
    BRISK("风火","烈火锻造至少四锤");

    fun matches(g:ForgeGame)=when(this){
        HAND->g.bladePrecisionHits>=3
        SHINE->g.grade>=6
        SOFT->g.strikes>=4 && g.dents==0
        SEAL->g.temper!=Temper.NONE
        HEAT->g.frenzyCount>0
        RHYTHM->g.chain>=3
        TEMPER->g.temper==Temper.SUN
        STILL->g.method==ForgeMethod.STEADY && g.strikes>=4
        BRISK->g.method==ForgeMethod.BRIGHT && g.strikes>=4
    }
}

class SkyPort(val name:String,val tale:String,val law:SkyLaw,vararg order:Int){
    val needs=order.toList()
    val volume=needs.sum()
    val manifest get()=needs.cargoText()
}
internal fun List<Int>.cargoText()=mapIndexedNotNull{i,n->if(n>0)listOf("铁","银","晶")[i]+n else null}.joinToString("  ")

internal val harbors=listOf(
    SkyPort("枫湾","桥上的邮差要赶上第一班云船。",SkyLaw.HAND,2,1,0),
    SkyPort("栖鹤渡","鹤群迁徙，浮桥要在天黑前升起。",SkyLaw.SOFT,0,2,2),
    SkyPort("绢风埠","绣坊借早潮送出第一批云锦。",SkyLaw.SEAL,1,0,3),
    SkyPort("雁尾集","集市的星灯随时可能熄灭。",SkyLaw.SHINE,3,2,0),
    SkyPort("红叶关","第一道风门等两岸的钟声相合。",SkyLaw.STILL,3,2,1),
    SkyPort("赤潮隘","赤云封路，领航员愿为你冒险。",SkyLaw.BRISK,2,2,3),
    SkyPort("悬潭","山城的蓄水轮停在半空。",SkyLaw.RHYTHM,0,3,2),
    SkyPort("龙鳞岛","飞瀑下急需架起一排避雨廊。",SkyLaw.HEAT,3,0,3),
    SkyPort("雾松涧","一座新桥将两座岛连在一起。",SkyLaw.SOFT,3,2,0),
    SkyPort("沉香湾","香船逆流而上，只等最后一阵东风。",SkyLaw.TEMPER,0,3,3),
    SkyPort("瀑布关","玉阶之上，三座风车必须同时转动。",SkyLaw.SEAL,2,3,2),
    SkyPort("流云峡","漩涡即将吞没最后一座灯塔。",SkyLaw.RHYTHM,3,2,3),
    SkyPort("星桥","月落前，修好为夜船引路的长桥。",SkyLaw.HEAT,3,0,3),
    SkyPort("流萤集","攒够流光，才能送走迷路的萤群。",SkyLaw.HAND,0,4,3),
    SkyPort("太白台","老匠人要为明天的日出校准星盘。",SkyLaw.SHINE,3,3,0),
    SkyPort("乌金渡","赶在蚀影之前，点燃引航的火炬。",SkyLaw.BRISK,4,0,3),
    SkyPort("天枢门","九座云港等你敲响归航的钟声。",SkyLaw.TEMPER,3,3,3),
    SkyPort("紫微宫","跨过最后的星海，让迷失的孤岛重新亮起。",SkyLaw.RHYTHM,3,4,3)
)

/** One installation per stop. A new set of offers is dealt only when leaving port. */
enum class ShipKit(val title:String,val price:Int,val lore:String){
    IRON("压舱石",2,"铁货每件多 1 格"),
    SILVER("月纹帆",2,"银货每件多 1 格"),
    CRYSTAL("棱镜舵",2,"晶货每件多 1 格"),
    CHART("星图",4,"符合港规多补 1 格任意货"),
    NET("云网",4,"首件精饰多补 1 格任意货"),
    WIND("借东风",3,"装满后离港多得 1 铆钉"),
    REED("苇盾",4,"缺货受损减少 1 点"),
    ORB("萤石",3,"开工多蓄能 1 格"),
    ROPE("缆绳",3,"淬印少花 1 格蓄能"),
    INLAY("漆金",3,"精准三次后装船多得 1 铆钉"),
    OVEN("炉匣",4,"每站头一件开工多存 1 火种"),
    ECHO("追风铃",3,"首次入神多 0.4 秒")
}

data class SkyTrip(
    val ship:Int=0,val hull:Int=7,val bolts:Int=3,val port:Int= -1,
    val packed:List<Int> = listOf(0,0,0),val usedInk:Boolean=false,val usedNet:Boolean=false,
    val seed:Long=1,val kit:List<Int> = List(ShipKit.entries.size){0},val worked:Boolean=false,
    val score:Int=0,val seals:Int=0,val storm:Int=0,val routes:Int=0,val hints:Int=0,
    val launch:List<Int> = List(SkyStudy.entries.size){0}
){
    val vessel get()=SkyFleet.entries[ship]
    val stop get()=harbors.getOrNull(port)
    val danger get()=port>=0 && port%2==1
    val capacity get()=vessel.hull+boost(SkyStudy.FRAME)
    val missing get()=stop?.needs?.mapIndexed{i,n->(n-packed[i]).coerceAtLeast(0)} ?: listOf(0,0,0)
    val total get()=packed.sum()
    val gap get()=(stop?.volume ?: 0)-total
    val full get()=stop!=null && gap==0
    val damage get()=if(gap<=0)0 else (gap+(if(danger)1 else 0)-level(ShipKit.REED)).coerceAtLeast(0)
    val stars get()=if(full)3 else if(gap==1)2 else if(total>0)1 else 0
    val income get()=if(full)(if(danger)5+(if(ship==2)2 else 0) else 3)+level(ShipKit.WIND) else if(total>0)1 else 0
    fun boost(topic:SkyStudy)=launch[topic.ordinal]
    fun level(part:ShipKit)=kit[part.ordinal]
    fun nextSeed()=seed*6364136223846793005L+1442695040888963407L
    fun options():List<ShipKit>{
        val pool=ShipKit.entries.filter{level(it)<2}.toMutableList()
        var bits=seed
        return List(min(3,pool.size)){
            bits=bits*2862933555777941757L+3037000493L
            pool.removeAt(((bits ushr 32)%pool.size).toInt())
        }
    }
    val repairCost get()=3-boost(SkyStudy.PATCH)
    val nextStep get()=copy(seed=nextSeed(),port= -1,hints=0,packed=listOf(0,0,0),usedNet=false,usedInk=false,worked=false)
}

data class ShipDisplay(val ship:Int,val loaded:Int,val capacity:Int,val hull:Int)

internal val ForgeGame.airborne get()=days==9
internal val ForgeGame.inHarbor get()=airborne && phase==Phase.MATERIAL && held<0 && air.stop==null
internal val ForgeGame.airBlanks get()=if(day%3==0)3 else 2
internal fun ForgeGame.pickPort(index:Int):ForgeGame{
    if(!inHarbor || index !in 0..1)return this
    val id=2*(day-1)+index
    val stop=harbors[id]
    return copy(air=air.copy(port=id,routes=air.routes or (index shl (day-1))),blanks=airBlanks,
        last="${stop.name} · ${stop.law.tip}，多装一格任意货。")
}

internal fun ForgeGame.install(part:ShipKit?):ForgeGame{
    val a=air
    if(!inHarbor || a.worked)return this
    val n=if(part==null){
        if(a.bolts<a.repairCost || a.hull>=a.capacity)return this
        a.copy(hull=min(a.capacity,a.hull+2),bolts=a.bolts-a.repairCost)
    }else{
        if(part !in a.options() || a.bolts<part.price)return this
        a.copy(kit=a.kit.toMutableList().apply{this[part.ordinal]++},bolts=a.bolts-part.price)
    }
    return copy(air=n.copy(worked=true),last=if(part==null)"已修复船体。" else "装上${part.title}。")
}
