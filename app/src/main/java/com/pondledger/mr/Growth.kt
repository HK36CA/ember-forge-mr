package com.pondledger.mr

/** Menu ordering is separate from the persistent names used for a single personal goal. */
internal enum class School(val title:String,val hint:String){
    GUILD("工会研习","交委托、领生涯与悬赏，攒印章。研习在新契约生效。"),
    CORE("锤芯改造","出售作品赚金币。学完记得装进手锤，下一件上砧生效。"),
    KIT("随身匣","每项成就给 1 点。学会后可放入快捷栏，每日限用一件。"),
    PRISM("五曜刻印","挑战星盘获得星砂。秘印需佩戴，新契约生效。"),
    JEWEL("五彩镶嵌","契约精饰到第六锤，封存宝石赚星。练习可熟悉图谱。"),
    LAMP("五灯许愿","完成愿笺，收取灯花。灯艺会在下次接愿时生效。"),
    REEF("观澜手册","观澜航程里找到海灵，获得海星。学完可选同行。"),
    TIDE("鲛宫回响","完成回响曲目赚音贝，在契约中演奏获得加成。"),
    TOUR("藏剑巡展","收藏三件作品，参加百器巡展，按展位布置赚展星。"),
    SKY("九港云舟","运货达标取得航星。研习会在下次起航时生效。"),
    GALA("百工擂台","满足评委的要求获得比赛星。研习用于新一届擂台。"),
    RAIL("时轮长旅","收集信标通关得星。研习会在下趟列车出发时生效。"),
    CIRCUIT("星灯织阵","转动机关接通全阵得到织星。灯诀须佩戴，下一件上砧生效。"),
    STANZA("三段炉诀","选料前打开炉诀，接连触发三招可得灵墨。学成后下一件生效。"),
    GARDEN("琉光花圃","采收和交付花笺获得花粉。酿制花香后，在下一件上砧生效。"),
    RELAY("薪火接力","契约选料时接题，完成后收火或争取三连。祝福研习在下一件上砧生效。"),
    TALES("万灯归途","完成故事取得信物。采灯、交付并摘星可积攒灯蜡，至多佩戴两件。"),
    MARKET("百面夜市","在契约中至少打三锤，去夜市寄售。议价成交、刷新星级都能赚市券。"),
    MINE("十二奇矿","每次精饰可得晶砂。解锁后把奇矿放在对应料位，下一件上砧生效。"),
    SPIRE("星渊百层","开启一座浮城，按剑胚上的标记精准落锤。通过每层都会获得星辉。")
}

internal data class Lesson(
    val school:School,val item:Enum<*>,val name:String,val text:String,val rank:Int,
    val cost:Int,val currency:String,val balance:Int,val cap:Int=3,
    val lock:String?=null,val extra:Int=0,val cashMissing:Boolean=false
){
    val key get()=school.name+"/"+item.name
    val full get()=rank>=cap
    val ready get()=!full && lock==null && balance>=cost && !cashMissing
    val price get()=if(full)"已经满阶" else "$cost $currency"+if(extra>0)" ＋ $extra 金币" else ""
    val state get()=when{
        full->"已满阶"
        lock!=null->lock
        balance<cost->"还差 ${cost-balance} $currency"
        cashMissing->"金币不足"
        else->"可升至 ${rank+1} 阶"
    }
    val progress get()="$name  "+when{
        full->"已满阶"
        lock!=null->"还未解锁"
        ready->"可以升级"
        cashMissing && balance>=cost->"还差金币"
        else->"$balance/$cost $currency"
    }
}

internal fun ForgeAccount.lessons():List<Lesson>{
    val wallet=this
    val gold=coins.min(Int.MAX_VALUE.toBigInteger()).toInt()
    val a=archive
    return buildList{
        for(k in SpireStudy.entries){
            val b=a.spire
            add(Lesson(School.SPIRE,k,k.title,k.detail,b.rank(k),b.price(k),"星辉",b.light))
        }
        for(k in Mineral.entries){
            val b=a.mine
            add(Lesson(School.MINE,k,k.title,k.benefit((b.rank(k)+1).coerceAtMost(3)),b.rank(k),b.price(k),"晶砂",b.sand))
        }
        for(k in BazaarArt.entries){
            val b=a.market
            add(Lesson(School.MARKET,k,k.title,k.detail,b.rank(k),b.cost(k),"市券",b.tickets))
        }
        for(k in CraftStudy.entries){
            val price=guild.coinsFor(k)
            val lock=if(guild.open(k))null else "先将${k.parent?.title}升到 ${k.required} 阶"
            add(Lesson(School.GUILD,k,k.title,k.effect,guild.level(k),guild.price(k) ?:0,"印章",guild.stamps,
                lock=lock,extra=price,cashMissing=price>gold))
        }
        for(k in HammerCore.entries){
            val n=bench.level(k)
            add(Lesson(School.CORE,k,k.title,k.effect,n,HammerCore.COSTS.getOrNull(n) ?:0,"金币",gold,4,
                if(bench.available(k))null else "先完成 4 级誓约挑战"))
        }
        for(k in Supply.entries){
            val n=kit.rank(k)
            add(Lesson(School.KIT,k,k.title,k.detail(minOf(3,n+1)),n,kit.cost(k),"成就点",wallet.freeKitPoints))
        }
        for(k in PrismSkill.entries){
            val lock=if(prism.ready(k))null else "先过${PrismRoute.skies[k.family].title}普通第 ${k.chapter} 关"
            add(Lesson(School.PRISM,k,k.title,k.effect,prism.rank(k),prism.price(k),"星砂",prism.dust,lock=lock))
        }
        for(k in JewelArt.entries){
            val n=a.jewels.level(k)
            add(Lesson(School.JEWEL,k,k.title,k.detail(minOf(3,n+1)),n,n+1,"镶嵌星",a.jewels.free))
        }
        for(k in LanternArt.entries)
            add(Lesson(School.LAMP,k,k.title,k.text,lanterns.ranks[k.ordinal],lanterns.cost(k) ?:0,"灯花",lanterns.petals))
        for(k in SeaLife.entries){
            val n=a.reef.ranks[k.ordinal]
            add(Lesson(School.REEF,k,k.title,k.gift,n,n+1,"海星",a.reef.points,lock=
                if(a.reef.sightings[k.ordinal]>0)null else "先在航程中找到${k.title}"))
        }
        for(k in TideArt.entries){
            val n=a.tide.level(k)
            add(Lesson(School.TIDE,k,k.title,k.detail,n,n+1,"音贝",a.tide.shells))
        }
        for(k in GalleryStudy.entries){
            val n=a.tour.level(k)
            add(Lesson(School.TOUR,k,k.title,k.lesson,n,n+1,"展星",a.tour.unspent))
        }
        for(k in SkyStudy.entries)
            add(Lesson(School.SKY,k,k.title,k.text,sky.ranks[k.ordinal],sky.price(k) ?:0,"航星",sky.available,2))
        for(k in GalaStudy.entries){
            val n=a.gala.ranks[k.ordinal]
            add(Lesson(School.GALA,k,k.title,k.rule,n,n+1,"比赛星",a.gala.credits))
        }
        for(k in Keepsake.entries){
            val b=a.tales
            val lock=if(b.rank(k)==0)"达成结局「${StoryShelf.routes[k.ordinal].name}」" else null
            add(Lesson(School.TALES,k,k.title,k.power,b.rank(k),b.cost(k),"灯蜡",b.wax,lock=lock))
        }
        for(k in RelayStudy.entries){
            val b=a.relay
            add(Lesson(School.RELAY,k,k.title,k.detail,b.rank(k),b.cost(k),"余火",b.coal))
        }
        for(k in BloomSkill.entries){
            val b=a.garden
            add(Lesson(School.GARDEN,k,k.title,k.detail,b.rank(k),b.price(k),"花粉",b.pollen))
        }
        for(k in VerseStudy.entries){
            val b=a.songs
            add(Lesson(School.STANZA,k,k.title,k.detail,b.rank(k),b.price(k),"灵墨",b.ink))
        }
        for(k in CircuitArt.entries){
            val n=a.circuit.rank(k)
            add(Lesson(School.CIRCUIT,k,k.title,k.detail,n,a.circuit.cost(k),"织星",a.circuit.free))
        }
        for(k in RailLesson.entries){
            val n=a.rail.level(k)
            add(Lesson(School.RAIL,k,k.title,k.desc(minOf(3,n+1)),n,n+1,"车站星",a.rail.spare))
        }
    }
}

/** Re-read the chosen price, gate and level. Stale confirmations never buy the following rank. */
internal fun ForgeAccount.trainFromGuide(shown:Lesson):ForgeAccount{
    val l=lessons().firstOrNull{it.key==shown.key} ?:return this
    if(!l.ready || l.rank!=shown.rank || l.price!=shown.price)return this
    return when(val k=l.item){
        is CraftStudy->learn(k)
        is HammerCore->polish(k)
        is Supply->improveSupply(k)
        is PrismSkill->copy(prism=prism.study(k))
        is JewelArt->copy(archive=archive.copy(jewels=archive.jewels.train(k)))
        is LanternArt->copy(lanterns=lanterns.study(k))
        is SeaLife->copy(archive=archive.copy(reef=archive.reef.study(k)))
        is TideArt->copy(archive=archive.copy(tide=archive.tide.learn(k)))
        is GalleryStudy->copy(archive=archive.copy(tour=archive.tour.study(k)))
        is SkyStudy->copy(sky=sky.learn(k))
        is GalaStudy->copy(archive=archive.copy(gala=archive.gala.study(k)))
        is SpireStudy->withTower(archive.spire.learn(k))
        is Mineral->withMine(archive.mine.learn(k))
        is BazaarArt->withMarket(archive.market.learn(k))
        is Keepsake->withTales(archive.tales.train(k))
        is RelayStudy->withRelay(archive.relay.train(k))
        is BloomSkill->grow(archive.garden.learn(k))
        is VerseStudy->withVerse(archive.songs.train(k))
        is CircuitArt->withCircuit(archive.circuit.learn(k))
        is RailLesson->copy(archive=archive.copy(rail=archive.rail.learn(k)))
        else->this
    }
}

internal data class GiftHammer(val id:Int,val source:String,val done:Int,val goal:Int,val owned:Boolean){
    val key get()="tool/$id"
    val progress get()=HammerCraft[id].title.substringAfter("·")+if(owned)"  已拥有" else "  $done/$goal"
    val path get()=when(id){
        in 33..38->"同一难度下，${Judge.entries[id-33].title}的三场比赛累计五星。"
        in 39..41->"在契约中敲满六锤，选择镶嵌并封存，累计图谱星数。"
        in 42..44->"在取矿前接四时工单，达成要求后落款。不同工单分别计数。"
        in 45..47->"在时轮长旅通关指定站。不同车型共享最远纪录。"
        in 48..50->"解开星灯织阵的棋盘，累计织星。每关取最好成绩。"
        in 51..53->"在天穹藏阁用三件藏品布展，按七座展柜的最高星数累计。"
        in 54..56->"按顺序完成三段炉诀。调整招式门派搭配，发现不同终章。"
        in 60..62->"在薪火接力连续应约三件，以不同守护灵组合收集灵印。"
        in 63..65->"在万象器谱登记四灵卷的不同纹样，化形或预约均可。"
        in 66..68->"在万灯归途中完成每章任意一条路线，点亮城池。"
        in 69..71->"万灯归途每个结局解锁信物，用灯蜡升级。合计所有信物的阶数。"
        in 72..74->"在雷鸣铸岛普通起炉，精饰或收藏，登记雷霆卷的不同纹样。"
        in 75..77->"同一把剑连续精准命中三锤，再交付这把剑。每件只计一次。"
        in 78..80->"在花溪鸢野普通起炉，精饰或收藏，登记晴鸢卷的不同纹样。"
        in 81..83->"在同一件晴鸢器上集齐左、中、右三段风印，再交付这件作品。"
        in 84..86->"精饰或收藏新纹样。在万象器谱翻到第 3 页，雷霆卷和晴鸢卷已登记的格数相加。"
        else->"在琉光花圃种花，交付花笺。每张花笺按最高阶累计星数。"
    }
}
internal fun ForgeAccount.freeHammers()=(33 until HammerCraft.all.size).map{i->
    val (n,goal)=journeyProgress(i) ?: (archive.gala.badge(Judge.entries[i-33]) to 5)
    val name=when(i){
        in 33..38->"百工擂台"
        in 39..41->"镶嵌星"
        in 42..44->"四时工单"
        in 45..47->"列车站"
        in 48..50->"织星"
        in 51..53->"藏阁星"
        in 54..56->"终章"
        in 60..62->"灵印"
        in 63..65->"四灵纹样"
        in 66..68->"归途章节"
        in 69..71->"信物总阶"
        in 72..74->"雷霆卷"
        in 75..77->"三连交付"
        in 78..80->"晴鸢卷"
        in 81..83->"风印交付"
        in 84..86->"两卷合计"
        else->"花笺星"
    }
    GiftHammer(i,name,n,goal,"hammer-$i" in ownedSkins)
}
internal fun ForgeAccount.collectGuide(day:Long):ForgeAccount{
    val after=CraftRole.entries.fold(this){wallet,role->wallet.claimCareer(role)}
    return (0..2).fold(after){wallet,index->wallet.redeem(index,day)}
}
