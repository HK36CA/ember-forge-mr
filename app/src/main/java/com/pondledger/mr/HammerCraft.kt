package com.pondledger.mr

/** A variant is a persistent shop id. Body style and enchantment are independent of its price. */
internal data class HammerCraft(
    val title: String, val effect: String, val cost: Long,
    val dents: Int = 0, val blooms: Int = 0, val precise: Int = 0, val premium: Int = 0,
    val spark: Int = 0, val duration: Int = 0, val retention: Int = 0,
    val streak: Int = 0, val safeBlooms: Int = 0, val sight: Int = 0, val first: Int = 0
) {
    companion object {
        val all = buildList {
            val styles = listOf("横头锻锤","球头锤","双面方锤")
            val powers = listOf("均衡锻打","精准升值额外 +12%","大成功和损伤各加 3 签")
            val titles = listOf("原钢铜","翠鳞珐琅","青金嵌银")
            val coats = listOf("","，升值额外 +6%","，损伤减 2 签")
            val prices = listOf(0L,180L,400L,900L,2800L,9500L,32000L,160000L,950000L)
            for ((i,price) in prices.withIndex()) {
                val style=i%3
                val coat=i/3
                val risky=if(style==2)3 else 0
                add(HammerCraft("${titles[coat]}·${styles[style]}", powers[style]+coats[coat], price,
                    dents=risky-if(coat==2)2 else 0,blooms=risky,precise=if(style==1)12 else 0,
                    premium=if(coat==1)6 else 0))
            }
            add(HammerCraft("赤曜·炉心","上砧蓄能 +2，损伤加 2 签",650,spark=2,dents=2))
            add(HammerCraft("赤曜·焰冠","大成功加 6 签，损伤加 5 签",5200,blooms=6,dents=5))
            add(HammerCraft("赤曜·不熄","入神延长 0.6 秒，入神前损伤加 3 签",68000,duration=600,dents=3))
            add(HammerCraft("霜华·雪莲","损伤时额外保留 10% 剑值，上限 98%",1250,retention=10))
            add(HammerCraft("霜华·冰灯","损伤减 4 签，初始大成功减 2 签",8300,dents=-4,blooms=-2))
            add(HammerCraft("霜华·极光","前 3 锤升值额外 +14%，损伤减 2 签",120000,dents=-2,first=14))
            add(HammerCraft("星轨·引星","注视半径增加 20%，精准升值额外 +5%",1950,sight=20,precise=5))
            add(HammerCraft("星轨·双子","第三次起连续精准时，大成功加 9 签",14600,streak=9))
            add(HammerCraft("星轨·天枢","无损状态下精准落锤，大成功加 12 签",210000,safeBlooms=12))
            add(HammerCraft("翠羽·风翎","起始蓄能 +1，眼动范围 +16%，损伤加 1 签",4600,spark=1,sight=16,dents=1))
            add(HammerCraft("翠羽·孔雀","精准连击从第三锤起加 11 张大成功签，起始减 2 签",76000,streak=11,blooms=-2))
            add(HammerCraft("翠羽·归林","前 3 锤升值额外 +16%，损伤时多保留 6%",360000,first=16,retention=6))
            add(HammerCraft("鸣钟·晨曦","开局蓄能 +1，入神延长 0.3 秒，损伤加 2 签",6900,spark=1,duration=300,dents=2))
            add(HammerCraft("鸣钟·晚祷","损伤减 3 签，精准升值额外 +9%，大成功减 1 签",99000,dents=-3,precise=9,blooms=-1))
            add(HammerCraft("鸣钟·永昼","入神延长 0.45 秒，无损时精准加 10 张大成功签，损伤加 3 签",520000,duration=450,safeBlooms=10,dents=3))
            add(HammerCraft("海潮·旋螺","淬印返还 1 格蓄能，损伤减 1 签",950,dents=-1))
            add(HammerCraft("海潮·鲸歌","潮汐护印生效时存 3 枚火种，损伤时多保留 8%",16500,retention=8))
            add(HammerCraft("海潮·涌泉","带淬印时精准升值再加 17%，入神延长 0.25 秒",132000,duration=250))
            add(HammerCraft("金乌·曦轮","烈火开局多 2 格蓄能，前 3 锤升值额外 +9%",2300,first=9))
            add(HammerCraft("金乌·展翼","赤日印再多升值 21%，大成功和损伤各加 3 签",27500,blooms=3,dents=3))
            add(HammerCraft("金乌·扶桑","入神精准每逢三连存 2 枚火种，无损精准大成功加 6 签",327000,safeBlooms=6))
            add(HammerCraft("月庭·弦月","解锁月虹印，眼动范围 +14%",3500,sight=14))
            add(HammerCraft("月庭·星冕","精准命中两端时大成功加 14 签，连续精准第三锤起加 4 签",42600,streak=4))
            add(HammerCraft("月庭·望舒","入神结束保留 2 格蓄能，精准升值额外 +12%，大成功减 2 签",451000,precise=12,blooms=-2))
            add(HammerCraft("御铸·铜山","磁铁矿开炉自带护印，损伤保留额外 6%",2900,retention=6))
            add(HammerCraft("御铸·青翎","连准起步时大成功加 8 签，眼动范围扩大 22%",7400,sight=22))
            add(HammerCraft("御铸·赤霄","烈火开炉多存一枚火种，入神延长 0.4 秒",18400,duration=400))
            add(HammerCraft("华章·泷月","用潮汐护印返还 2 格蓄能，损伤减 2 签",49000,dents=-2))
            add(HammerCraft("华章·琢星","星银和龙晶第六锤升值额外 20%，精准升值再加 7%",139000,precise=7))
            add(HammerCraft("华章·凤仪","已有淬印时连续精准每三锤再存两枚火种，大成功加 3 签",389000,blooms=3))
            add(HammerCraft("琉彩·赤心","每镶一颗红宝石封存升值多 2%，精准升值再加 5%",3200,precise=5))
            add(HammerCraft("琉彩·碧海","每颗青宝石封存多得 1 格蓄能，损伤减 2 签",23500,dents=-2))
            add(HammerCraft("琉彩·金曜","封存时每颗金宝石多得 1 枚印章，大成功加 2 签",172000,blooms=2))
            add(HammerCraft("花信·桃夭","工单上砧蓄能 +2，前 3 锤升值再加 8%",4400,first=8))
            add(HammerCraft("花信·莲心","工单落款时升值 12%，入神延长 0.35 秒",34500,duration=350))
            add(HammerCraft("花信·飞霜","带双季印上砧自带护印，眼动范围扩大 16%",236000,sight=16))
            add(HammerCraft("时轮·晨钟","中央精准多蓄能 1 格，开局蓄能 +1",5800,spark=1))
            add(HammerCraft("时轮·行星","两端精准多存一枚火种，连续精准第三锤起大成功加 4 签",45600,streak=4))
            add(HammerCraft("时轮·飞翼","本件第五次精准起升值再加 13%，入神延长 0.55 秒",346000,duration=550))
            add(HammerCraft("织灯·萤火","佩戴灯诀起炉多 1 枚火种，损伤减 2 签",3600,dents=-2))
            add(HammerCraft("织灯·连珠","佩戴灯诀，连续精准每两锤存 1 枚火种，注视范围 +18%",32500,sight=18))
            add(HammerCraft("织灯·长明","按灯诀每阶延长入神 0.22 秒，无损精准大成功加 6 签",286000,safeBlooms=6))
            add(HammerCraft("星仪·弦月","藏阁预约上砧时自带护印，损伤多保留 6%",4800,retention=6))
            add(HammerCraft("星仪·流环","藏阁预约多 2 格蓄能，前 3 锤升值额外 +10%",42500,first=10))
            add(HammerCraft("星仪·天阙","藏阁预约多 3 枚火种，精准升值额外 +9%",389000,precise=9))
            add(HammerCraft("弦音·拨云","炉诀首段多 2 枚火种，起始蓄能 +1",3900,spark=1))
            add(HammerCraft("弦音·合奏","炉诀第二段额外获得护印，精准升值额外 +6%",36800,precise=6))
            add(HammerCraft("弦音·绝响","炉诀收式多 3 格蓄能，入神中改加 0.8 秒，大成功加 3 签",331000,blooms=3))
            add(HammerCraft("芳灵·丹霞","带花香上砧多 1 格蓄能，前 3 锤升值额外 +9%",3900,first=9))
            add(HammerCraft("芳灵·玉露","带花香上砧多 1 份炉砂，损伤减 3 签",28900,dents=-3))
            add(HammerCraft("芳灵·花后","带花香时每次精准三连多存 2 枚火种，入神延长 0.45 秒",308000,duration=450))
            add(HammerCraft("灵契·焰尾","带接力题上砧时蓄能 +2，精准升值额外 +5%",3200,precise=5))
            add(HammerCraft("灵契·龟甲","承接任意祝福时获得护印，损伤多保留 8%",35600,retention=8))
            add(HammerCraft("灵契·玉角","成功应约立即多得 2 余火，连续精准第三锤起大成功加 6 签",329000,streak=6))
            add(HammerCraft("宝匣·青玉","制作四灵器型时起炉多 1 份炉砂，损伤减少 2 签",5200,dents=-2))
            add(HammerCraft("宝匣·六棱","使用指定纹样时存 2 枚火种，前 3 锤升值额外 +8%",44900,first=8))
            add(HammerCraft("宝匣·星阙","四灵器型使用同灵专属釉时入神延长 0.8 秒，起炉蓄能 +1",395000,spark=1))
            add(HammerCraft("归灯·兔影","成功采灯存 1 枚火种，注视范围 +18%",3200,sight=18))
            add(HammerCraft("归灯·飞轮","本件首次采灯获得护印，精准升值额外 +7%",42000,precise=7))
            add(HammerCraft("归灯·云车","采齐一段灯谱升品 3 级，入神延长 0.4 秒",398000,duration=400))
            add(HammerCraft("天愿·晶塔","佩戴信物起炉时正中标记维持 2 锤，损伤减少 2 签",6400,dents=-2))
            add(HammerCraft("天愿·鲸舟","精饰时，每件已佩戴信物带来 1 枚火种，无损精准大成功加 5 签",58600,safeBlooms=5))
            add(HammerCraft("天愿·万家","每件三阶信物延长入神 0.4 秒，精准升值额外 +10%",555000,precise=10))
            add(HammerCraft("惊雷·霆牙","注视范围 +20%，起炉蓄能 +1",3800,sight=20,spark=1))
            add(HammerCraft("惊雷·鸣鼓","精准升值额外 +6%，三连精准起大成功加 4 签",36200,precise=6,streak=4))
            add(HammerCraft("惊雷·金翅","损伤减 2 签，三连精准起大成功加 7 签",389000,dents=-2,streak=7))
            add(HammerCraft("流电·贯星","前 3 锤升值额外 +8%，无损精准大成功加 2 签",5200,first=8,safeBlooms=2))
            add(HammerCraft("流电·双环","起炉蓄能 +2，入神延长 0.5 秒",56200,spark=2,duration=500))
            add(HammerCraft("流电·极光","精准升值额外 +9%，无损精准大成功加 6 签",530000,precise=9,safeBlooms=6))
            add(HammerCraft("纸鸢·菱风","注视范围 +16%，前 3 锤升值额外 +6%",3800,sight=16,first=6))
            add(HammerCraft("纸鸢·燕翅","起炉蓄能 +1，三连精准起大成功加 5 签",42000,spark=1,streak=5))
            add(HammerCraft("纸鸢·云轴","损伤减少 2 签，精准升值额外 +8%",399000,dents=-2,precise=8))
            add(HammerCraft("花雨·五瓣","起炉蓄能 +1，精准升值额外 +5%",5900,spark=1,precise=5))
            add(HammerCraft("花雨·风铃","入神延长 0.6 秒，无损精准大成功加 4 签",65000,duration=600,safeBlooms=4))
            add(HammerCraft("花雨·回澜","集齐三段风印时额外存 2 枚火种，注视范围 +18%，精准升值额外 +8%",560000,sight=18,precise=8))
            add(HammerCraft("燕归·青羽","注视范围 +18%，精准升值额外 +5%",4600,sight=18,precise=5))
            add(HammerCraft("燕归·金鼓","起炉蓄能 +1，大成功加 3 签",49000,spark=1,blooms=3))
            add(HammerCraft("燕归·夜翎","损伤时多保留 8% 剑值，三连精准起大成功加 6 签",468000,retention=8,streak=6))
        }

        fun valid(i:Int) = i.takeIf { it in all.indices } ?: 0
        operator fun get(i:Int) = all[valid(i)]

        fun colors(i:Int):ForgeAppearance {
            val style=i%3
            val series=i/3
            if(series==0) return ForgeAppearance(0x738399,0x843B29,0xF7A627,0xFF5A24,style,0)
            if(series<=2) return appearance(if(series==1)5 else 3,style,series)
            val tones=when(series) {
                3->listOf(0xE5381B,0x642338,0xFFAF25,0xFFED36)
                4->listOf(0x1DA7FB,0x163D75,0xB2FCFF,0x4FFCC3)
                6->listOf(0x00C49A,0x163752,0xFFCB47,0xA4FF47)
                7->listOf(0xED2E78,0x411548,0xFFD360,0xFFB3FA)
                8->listOf(0x00BCCD,0x0C3462,0xFFE677,0x51FFF1)
                9->listOf(0xFF4612,0x66122F,0xFFB02E,0xFFF85A)
                10->listOf(0x9432F0,0x321063,0xF8CEFF,0x4AD5FF)
                11,12->{
                    val glaze=StarGlaze.entries[StarGlaze.COPPER_CLOUD.ordinal+i-33]
                    listOf(glaze.body,glaze.grip,glaze.trim,glaze.glow)
                }
                in 13..15->{
                    val glaze=when(i){
                        39->StarGlaze.VERMILION_SKY
                        40->StarGlaze.DEWDROP
                        41->return ForgeAppearance(0xFFBC00,0x731956,0xFFEA79,0xFF2DAB,style+3,series)
                        42->StarGlaze.PETALS
                        43->StarGlaze.LOTUS_SKY
                        44->StarGlaze.FROST_WHEEL
                        45->StarGlaze.COPPERBELL
                        46->StarGlaze.LATEBELL
                        else->StarGlaze.NIGHTTRAIN
                    }
                    listOf(glaze.body,glaze.grip,glaze.trim,glaze.glow)
                }
                in 16..19->{
                    val glaze=when(i){
                        48->StarGlaze.EVERDAWN
                        49->StarGlaze.GEMINI
                        50->StarGlaze.FIRSTLIGHT
                        51->StarGlaze.MOONGLASS
                        52->StarGlaze.FLOCK
                        53->StarGlaze.GALAXY
                        54->StarGlaze.INKSTONE
                        55->StarGlaze.COSMOS
                        56->StarGlaze.MILKYWAY
                        57->StarGlaze.GARDEN_RED
                        58->StarGlaze.GARDEN_JADE
                        else->StarGlaze.GARDEN_MOON
                    }
                    listOf(glaze.body,glaze.grip,glaze.trim,glaze.glow)
                }
                in 20..23->when(i){
                    60->listOf(0xFF2909,0x7B0A3F,0xFFBE13,0xFFEF40)
                    61->listOf(0x0ECFFF,0x1D134C,0x4AFFAF,0xFFE80B)
                    62->listOf(0x58FA23,0x0D5847,0xFFCF1D,0xFE5AAF)
                    63->listOf(0x09E988,0x03554B,0xFFFC91,0x16F9FF)
                    64->listOf(0xF637B0,0x3E0D57,0xFEB90B,0xC1FF21)
                    65->listOf(0x413AFA,0x120B4A,0xF9D33B,0x53FCFF)
                    66->listOf(0xFF1845,0x940E36,0xFFCC4B,0xFFF6B2)
                    67->listOf(0x0571FF,0x311483,0x27FFC9,0xF9E82F)
                    68->listOf(0xFF8A07,0x431C56,0xFCE844,0x56FFE7)
                    69->listOf(0x9B32FF,0x3C116F,0xFC8BF7,0x73FDF9)
                    70->listOf(0x01CAFE,0x163372,0xFFED67,0xF251FF)
                    else->listOf(0xF33D20,0x672275,0xFFF341,0x00FFCD)
                }
                in 24..25->when(i){
                    72->listOf(0x0056EB,0x151556,0xFFC831,0x46FEFF)
                    73->listOf(0xAC12E8,0x35165B,0xFFAE14,0xFF70DA)
                    74->listOf(0xFF8000,0x292064,0xFFE959,0x16FFE9)
                    75->listOf(0x00BDA3,0x0D3756,0xD9FDFF,0xBDFF19)
                    76->listOf(0xEE1550,0x331978,0xFFC963,0x56FFFF)
                    else->listOf(0x3B34FB,0x160E48,0x04FFD0,0xFF4BE5)
                }
                in 26..27->when(i){
                    78->listOf(0xFB204A,0x173962,0xFFCC31,0x3EFFF6)
                    79->listOf(0x077BF3,0x320962,0xFFC448,0xFF4791)
                    80->listOf(0x00D59F,0x143567,0xFFF147,0xC2FFEB)
                    81->listOf(0xFF2681,0x57285F,0xFFBB3B,0xFFDF94)
                    82->listOf(0xFF860B,0x5B2341,0xFFF9AC,0x3DFFEF)
                    else->listOf(0x21A5FD,0x0B388E,0xFFDF68,0x70FF76)
                }
                28->when(i){
                    84->listOf(0x123C61,0x891725,0xFFC156,0xF11425)
                    85->listOf(0xEE4A15,0x7C1420,0xFFDB53,0x07EE99)
                    else->listOf(0x492680,0x271253,0xE2C4FF,0x507BFF)
                }
                else->listOf(0x823AF2,0x3B2067,0xFFC644,0xFC50EC)
            }
            return ForgeAppearance(tones[0],tones[1],tones[2],tones[3],style+3,series)
        }
    }
}
