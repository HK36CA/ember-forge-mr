package com.pondledger.mr

import com.pondledger.mr.Delivery.*
import com.pondledger.mr.ForgeMethod.*
import com.pondledger.mr.Ore.*

/** One light is sampled per physical hit. A detached projection or a menu click alone cannot advance it. */
internal data class TaleTask(
    val name:String,val way:Delivery,val hits:Int,val tune:String="",
    val ore:Ore?=null,val fire:ForgeMethod?=null,val perfect:Int=0,val grade:Int=0,
    val chain:Int=0,val hot:Boolean=false,val seal:Boolean=false,val clean:Boolean=false
){
    fun missing(g:ForgeGame?):List<String> = buildList{
        if(g==null || g.strikes<hits)add("$hits 锤")
        if(ore!=null && g?.ore!=ore.ordinal)add(ore.title)
        if(fire!=null && g?.method!=fire)add(fire.title)
        if((g?.bladePrecisionHits ?:0)<perfect)add("精准 $perfect")
        if((g?.grade ?:0)<grade)add("品级 $grade")
        if((g?.chain ?:0)<chain)add("连准 $chain")
        if(hot && (g?.frenzyCount ?:0)==0)add("进入过入神")
        if(seal && (g==null || g.temper==Temper.NONE))add("任意淬印")
        if(clean && g?.dents!=0)add("无损伤")
        if(tune.isNotEmpty() && (g?.lantern?.lit ?:0)<tune.length)add("采灯 ${tune.length} 盏")
    }
    val request get()=missing(null).joinToString(" · ")+" 后"+way.title
    fun progress(g:ForgeGame):String{
        val left=missing(g)
        return when{
            left.isEmpty()->"可${way.title} · $name"
            ore!=null && g.ore!=ore.ordinal || fire!=null && g.method!=fire || clean && g.dents>0->"下件再试 · $request"
            else->"${way.title} · 还差 "+left.joinToString("、")
        }
    }
}

internal data class TaleRoute(
    val name:String,val path:String,val ending:String,val tasks:List<TaleTask>
)

internal data class TaleStory(val name:String,val opening:String,val roads:List<TaleRoute>)

internal object StoryShelf{
    private fun road(title:String,choice:String,end:String,vararg tasks:TaleTask)=
        TaleRoute(title,choice,end,tasks.toList())
    private fun story(name:String,begin:String,a:TaleRoute,b:TaleRoute)=TaleStory(name,begin,listOf(a,b))
    val books=listOf(
        story("兔灯过河","镇上最后一盏兔灯落了水。小姑娘举着空竹竿，河心有一点光在朝上游走。",
            road("渡口守夜","在岸上守着，给她架一座灯桥。","天亮时桥上全是湿脚印。最小的那双踩过你门槛，留下一枚糖做的月亮。",
                TaleTask("桥头铃",TRIBUTE,2,ore=IRON),
                TaleTask("引路芯",SELL,3,"01"),
                TaleTask("满月灯座",EXHIBIT,5,"012",grade=2)),
            road("追光入水","借船追上去，看看是谁提着灯。","兔子提着一尾干涸的小鱼。你把船头调向深水，小鱼的鳞片亮成了星图。",
                TaleTask("渡船钱",SELL,2,ore=SILVER),
                TaleTask("水影镜",TRIBUTE,3,"12",fire=CLASSIC),
                TaleTask("游鱼佩",RELIC,5,"021",perfect=1))),
        story("倒流的水车","飞鱼港的水轮开始倒转。旧日的雨一滴滴升回云端，屋顶长出小片的海。",
            road("留一口井","接下最后一场雨，分给港里的老井。","水面终于稳住了。井口映出每一家亮着的窗户，轮值守井的人再也不怕黑。",
                TaleTask("井栏锁",TRIBUTE,3,fire=STEADY),
                TaleTask("雨纹盘",EXHIBIT,4,"20",ore=SILVER),
                TaleTask("听泉盏",SELL,5,"102",perfect=2)),
            road("送鱼上天","修好最大的水斗，送飞鱼回天河。","天上多了一群鱼。每当云里的鱼摆尾，码头上就有人喊，快收衣服。",
                TaleTask("云梯扣",RELIC,3,ore=IRON),
                TaleTask("鱼鳞瓦",SELL,4,"02",perfect=1),
                TaleTask("踏浪环",TRIBUTE,6,"120",grade=4))),
        story("钟楼没有正午","燕子在空钟里筑巢。它要是飞走，山谷会迎来迟到一年的正午。",
            road("唤醒长街","替它另搭一间屋，让钟声穿过长街。","第一声钟响时，卖面的老人把歇业的招牌翻了过来。燕子在新屋里探头。",
                TaleTask("燕檐钩",EXHIBIT,4,ore=IRON),
                TaleTask("长街鼓",SELL,5,"010",fire=BRIGHT),
                TaleTask("迎昼钟",TRIBUTE,6,"201",perfect=2,grade=4)),
            road("借鸟传时","不动鸟巢，把报时的活交给群燕。","每家窗前都有一只报时的燕子。爱睡懒觉的人家，那只总是来得晚些。",
                TaleTask("铜哨",SELL,3,fire=CLASSIC),
                TaleTask("轻羽哨",TRIBUTE,4,"101",ore=CRYSTAL),
                TaleTask("千音铃",RELIC,6,"021",chain=2))),
        story("鹿角上的春天","一头白鹿在门外低了低头。角上只剩一朵玉兰，山坡下是整片冻住的果园。",
            road("留花过冬","护住花苞，陪白鹿走到雪线尽头。","花在最冷的晚上开了。鹿群循香而来，身后踩出一条通往山口的路。",
                TaleTask("暖枝笼",RELIC,4,fire=STEADY),
                TaleTask("雪线铃",TRIBUTE,5,"012",perfect=2),
                TaleTask("玉兰簪",EXHIBIT,6,"202",clean=true)),
            road("分春入土","把花瓣吹入果园，让每棵树记住春天。","来年白鹿又低下了头。这次孩子们把一整串果子挂到了它的角上。",
                TaleTask("风旗",TRIBUTE,4,ore=SILVER),
                TaleTask("花种盒",SELL,5,"210",grade=4),
                TaleTask("春风轮",EXHIBIT,6,"101",perfect=3))),
        story("开往昨天的车","云车上的旅客都拿着去年的票。车站只剩一次调头的蒸汽。",
            road("补上旧站","把车开回拆掉的车站，补一次错过的道别。","站台只出现了三分钟。最后一位旅客上车时，脸上带着很久没见的笑。",
                TaleTask("旧站牌",EXHIBIT,4,fire=CLASSIC),
                TaleTask("回声笛",RELIC,5,"102",chain=2),
                TaleTask("返程表",TRIBUTE,7,"2101",grade=5)),
            road("加一节车厢","带上站外没有票的人，一起开向明天。","新车厢没有座位，大家却舍不得下车。检票员在票根写下，前路任选。",
                TaleTask("联车环",SELL,5,ore=IRON),
                TaleTask("远路票夹",TRIBUTE,6,"120",seal=true),
                TaleTask("黎明车灯",SELL,7,"0120",perfect=3))),
        story("晶洞里的海岸","地底灯塔突然亮起。有人从岩层那边发来讯息，问这片海还记不记得船。",
            road("回应来客","把闪光译成灯谱，给迷路的船引航。","一只纸船钻出石缝。船上压着一封一百年前寄给第一任守塔人的信。",
                TaleTask("聚光片",RELIC,5,ore=CRYSTAL),
                TaleTask("信号灯",TRIBUTE,6,"0210",perfect=2),
                TaleTask("守塔徽",EXHIBIT,7,"1021",seal=true,grade=4)),
            road("寻找潮声","跟着回声往下走，寻找洞底的海。","你在晶壁里听到潮汐。敲下最后一锤时，远方的沙滩上多了许多紫色贝壳。",
                TaleTask("听潮管",SELL,5,fire=STEADY),
                TaleTask("亮晶索",EXHIBIT,6,"201",clean=true),
                TaleTask("洞海螺",TRIBUTE,7,"2102",hot=true))),
        story("鲸背来信","一头云鲸衔着七座城的信。风暴挡住了去路，它已经在你头顶盘旋了三天。",
            road("风中邮差","把信分给七支风筝，一起闯过风眼。","七座城里同时有人抬头。风筝带来的回信太多，云鲸只好笑着又绕了一圈。",
                TaleTask("风筝铃",TRIBUTE,5,ore=SILVER,perfect=2),
                TaleTask("七城邮印",SELL,7,"0121",chain=3),
                TaleTask("破云梭",EXHIBIT,8,"1202",hot=true,grade=6)),
            road("泊鲸休息","搭一处避风港，给云鲸一个好觉。","山谷随着鼾声起伏。醒来时，云鲸把你的小工坊轻轻顶到了彩云上。",
                TaleTask("系云桩",SELL,5,fire=STEADY,grade=4),
                TaleTask("摇星床",TRIBUTE,6,"1020",seal=true),
                TaleTask("好梦枕",RELIC,8,"2012",perfect=4))),
        story("工坊的第八盏灯","空中出现一道日轮。七处远方都传来火光，只差一盏灯，就能把八座城连起来。",
            road("万家同明","把炉里的第一粒火星送进千家万户。","远方亮起千万朵小小的火。你推开窗，看见河对岸也有人举起一盏兔灯。",
                TaleTask("归乡匙",EXHIBIT,6,ore=IRON,perfect=2),
                TaleTask("长明炉",RELIC,7,"01210",grade=6),
                TaleTask("万户灯",TRIBUTE,9,"20120",perfect=4,seal=true)),
            road("把白昼还给夜空","将灯挂在最高的云上，让工坊成为新的星座。","从此远行的人只要仰头，就能看见一扇开着的窗。窗边的人还在等下一位客人。",
                TaleTask("夜航仪",SELL,6,ore=CRYSTAL,grade=5),
                TaleTask("挂星索",TRIBUTE,7,"12012",perfect=3),
                TaleTask("天上人间",EXHIBIT,9,"02102",hot=true,chain=3)))
    )
    val routes=books.flatMap{it.roads}
    val tasks=routes.flatMap{it.tasks}
    const val COUNT=16
    val lights=listOf("焰","潮","星")
    fun score(tune:String)=tune.map{lights[it-'0']}.joinToString(" → ")
}
