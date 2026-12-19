package com.pondledger.mr

enum class ForgeAchievement(val title: String, val requirement: String, val secretHint: String? = null) {
    FIRST_STRIKE("开炉第一锤", "让第一块剑胚显出剑型。"),
    FINISHED("出炉见真色", "将一把剑锻至第六锤，完成精饰。"),
    PRECISE("锤眼相应", "在同一份契约内累计打出十二记精准锤。"),
    EYE_HAMMER("目光落处", "用眼动锁定钢面靶点，再亲自挥锤敲中剑身。"),
    FRENZY("炉火入神", "亲手敲响触发狂热入神的那一锤。"),
    COMMISSION("如约交货", "完成一份当日委托。"),
    COLLECTOR("架上有剑", "第一次把一把剑收入藏剑架。"),
    FOUR_FORMS("四刃同堂", "在藏剑架上集齐四种不同剑型。"),
    HAMMER("好钢配好锤", "在商店买下一款非初始锤子。"),
    FREED("龙印已破", "在契约终章击破最后一道龙印。"),
    CHAIN("星火相连", "在同一把剑上连续五次精准锻打。"),
    TEMPERED("水火相济", "在铁砧上完成一次淬印。"),
    RUSH("飞鸽急件", "交付第一份加急委托。"),
    FAITHFUL("三日守约", "三天连续缴清贡额。"),
    SEVEN("巡炉七夜", "完成一份七夜巡炉契约。"),
    SCHOLAR("师门传人", "在工匠行会把一门技艺学到三阶。"),
    CABINET("镇店之宝", "在藏剑架上置顶六件藏品。"),
    EYES("凝神定火", "同一契约累计完成二十次眼动锁靶的手动精准锤。"),
    STARDUST("引星人", "在任意正式星轨试炼取得一星。"),
    SKYLINE("五曜齐明", "在五条常驻星轨上都取得至少一星。"),
    VIRTUOSO("心有节拍", "在任一星轨上取得三星。"),
    PATTERNS("纹章学者", "通过精饰或收藏亲手点亮八格剑谱。"),
    REQUESTS("有求必应", "累计领取九份每日悬赏。"),
    PIONEER("雾港到龙庭", "抵达十二日远征的第十二天。"),
    PLAN("拆了再装", "累计装配二十次炉心改造。"),
    MASTER("开宗立派", "将任一条新增工会专精的三门技艺全部升满。"),
    FOUR_SEALS("四城来贺", "在一次远征中收集全部四枚关印。"),
    NORTHERN("极夜归航", "在极夜难度下完成一次远征。"),
    HISTORIAN("三封来信", "解锁远征的全部三个结局。","同一条通往龙庭的路，藏着三个不同的答案。"),
    POLARIS("不落的北辰", "在同一次正式演奏中打出每一颗正拍精准。", "有一条星轨，可以从头到尾都听见同样清脆的声音。"),
    ARCHIVIST("十六瓣花", "完成四种剑型与四种纹章的全部十六个组合。", "空白的格子，等着最后一个印记。"),
    TIDE_SAVED("潮退留痕", "让潮汐护印成功挡住一次损毁或损伤。", "试着让水替你承受一次坏运气。"),
    SURGE("星雨落砧", "在一次狂热入神中打出八次精准。", "听见倒计时之前，星火要落在同一把剑上。"),
    CLEAN("完璧归来", "完好保留三层护盾解开最后一道龙印。", "回应龙吟时，让三盏灯都留到最后。"),
    FIRST_SIGHT("一锤钟情", "只打一锤就将这把剑收入藏剑架。", "有些剑，第一眼就值得留下。"),
    EXACT("分毫不差", "敲钟时，贡盘里的贡值恰好等于当日贡额。", "巨龙也喜欢刚刚好的账目。"),
    SIX_TRUE("六点成星", "一把剑的前六锤全部精准，并完成精饰。", "从剑胚到精饰，每次落锤都有一个准星。"),
    FIRST_RELIC_FORM("星海来客","在异宝卷中登记第一枚纹样。"),
    PANTHEON("八方荟萃","在两卷器谱中各登记四种器型。"),
    ORBITAL("斗转星移","收齐异宝卷的十六个组合。"),
    COMPLETE_SET("万象入匣","点亮名剑卷和异宝卷的三十二格器谱。","翻完两卷，再抬头看看星空。"),
    STARCHASER("五曜初明","完成任意一关五曜刻印。"),
    PERFECT_SEAL("落子无悔","任意一关刻印获得三星。"),
    THREE_GATES("巡境者","普通难度下通过三境的最后一关。"),
    STAR_LORE("星砂成印","将一种星砂技艺升至三阶。"),
    DEEP_SKY("夜航星河","通过全部十八关大师刻印。"),
    CONSTELLATIONS("一百零八宿","五曜刻印的全部关卡获得三星。","天空不留一颗暗星。"),
    INK("见字如面","第一次给旅人回信。"),
    TABLE_FOR_FIVE("满座","给四位旅人各回过信。"),
    TRAVELING("一臂之力","在锻造中请同行旅人相助。"),
    TWO_ROADS("两封回礼","完成同一位旅人的两条支线。"),
    CLOCKSMITH("昨天与明天","让砾砾送完两条时间邮路上的信。","有人会在昨天等你的回信。"),
    CORRESPONDENT("炉边故事集","读完三十二封来信并兑现全部约定。"),
    FIRST_PET("破壳时刻","孵化一只炉灵。"),
    SIX_PETS("炉边热闹","让六种炉灵都破壳。"),
    CROWN_PET("最好的伙伴","任意一只炉灵成长到第六阶。"),
    GREEN_RAIL("接风","接星挑战中连续接对十颗火星。"),
    HURRICANE("疾风驭手","任意疾风关获得三星。"),
    FIREKEEPER("小小星河","在接星挑战中完成所有三十六关。","把六处山谷的夜色收进驿站。"),
    SOCKET("匠心初醒","任意锤子装上一枚锤芯。"),
    OLD_FRIEND("老搭档","同一把锤完成五件精饰，开启第三锤芯槽。"),
    CHORUS("和鸣","在同一把锤上配齐三枚同系锤芯。"),
    MASTER_CORE("炉心通明","将任意一枚锤芯研习到四阶。"),
    WITNESS("信守誓言","完成一份带有誓约的契约。"),
    GRANITE("重诺如山","通关一份十级及以上的誓约。"),
    TWIN_CROWN("双冠匠人","七夜与长约分别达成十五级誓约。","在两端的天平上都放满砝码。"),
    LIGHT_SHOW("灯火初上","首次登记花灯卷器物。"),
    LANTERNS("花灯如昼","收齐花灯卷 16 个组合。"),
    FULL_GALLERY("满室生辉","完成三卷共 48 格器谱。"),
    OPENER("今日开张","首次在巡展中获得星级。"),
    CURATOR("四方策展人","四座展馆分别累计获得至少六星。"),
    PATRON("满堂彩","十二场巡展全部三星。","每盏灯都有人点亮。"),
    ACADEMY("学艺有成","任意一项巡展研习升至三阶。"),
    APPRENTICE("领到行牌","在匠人生涯中解锁第一个职业。"),
    PROFESSIONAL("炉边宗师","任一职业升到三阶。"),
    VERSATILE("百工皆通","领齐四个职业的二十四枚印记。"),
    DOUBLE_ORDER("门庭若市","使用行商续单，在同一天完成两份委托。"),
    SKETCH("一器二影","用典藏师留影把副本收入展架。"),
    FIVE_LIGHTS("一河灯影","首次点亮一张愿笺的全部五盏灯。"),
    FOUR_BENDS("舟过四湾","四章灯愿各完成一张愿笺。"),
    FULL_FESTIVAL("十二阑珊","完成全部十二张愿笺。"),
    LAMP_MASTER("掌灯人","任意一项灯艺升至三阶。"),
    HOME_EARLY("留灯待明日","正好亮起第四盏时提前收灯。","天色将明，少一盏也无妨。"),
    TUNED("择一而行","启用一条遗物分支。"),
    WEAVER("炉砂成器","首次用炉砂定向熔成一件遗物。"),
    MASTER_WEAVER("炉中藏珍","在同一份契约中熔成六件遗物。"),
    HOUSE("一脉相承","在图鉴中集齐任意一系遗物。"),
    ANTIQUARIAN("百宝阁主","在图鉴中收齐三十七件遗物。"),
    CROSSROADS("异曲同工","令同一系两种分支都曾达到三阶。"),
    SIXFOLD("六脉齐鸣","在一份契约中同时激活六系分支。","六座炉台，奏出同一支曲子。"),
    VIRTUOSITY("熔炉全书","遗物十二条分支均曾达到三阶。"),
    PORT("泊云","在任意云港获得一颗航星。"),
    PILOT("首航归来","成功完成九港云舟航程。"),
    SHIPYARD("天工船坞","任一船坞研习达到二阶。"),
    FLEET("三帆并举","三艘船分别成功通航。"),
    NINE("不落一箱","一次航行中九座港口全部满载。"),
    STORM("逆风客","同一航次满载通过六座险港。"),
    CHARTED("云上舆图","十八座云港全部获得三星。"),
    WING("一线天","恰好剩一点船体时通航。","星门打开时，船舷只剩最后一道光。"),
    DEBUT("初试锤技","在契约中第一次使用锤技。"),
    BORROW("他山之石","在其他系列的锤子上使用一招固定锤技。"),
    ELEVEN("融会贯通","亲手用遍最初的十一种锤技。"),
    MASTERPIECE("出师","任一种锤技达到三阶。"),
    SKYSMITH("云上工匠","海潮、金乌、月庭三系均解锁锤技。"),
    HAMMERS("百炼藏锋","拥有最初的 33 把锻造锤。"),
    DREAM("改写梦境","同一件作品上使用三次织梦。","再来一次，也许会遇到另一个梦。"),
    OVERTURE("潮声初起","奏完一首鲛宫乐曲。"),
    SEA_MIRROR("深海两重天","双影乐曲不出错、不看提示完成三段。","最后一个音，在镜中最先响起。"),
    NIGHT_SONG("灯下夜宴","在鲛宫回响取得 48 星。"),
    PEARLS("月照千川","收齐潮生卷 16 种组合。"),
    MERMAID("鲛人之手","在回响中点化过四种潮生珍宝。"),
    MAESTRO("宫廷乐师","将任意一项音律研习升到三阶。"),
    CATALOG("四海归藏","完成四卷共 64 格器谱。"),
    FOUR_SEAS("踏遍四海","四套鲛宫乐曲各取得至少六星。"),
    REEF_ENTRY("蓝色来客","首次记录一只海灵。"),
    POD("海底朋友","集齐六种海灵的观察记录。"),
    STILL_WATER("静水流金","在一条观察路线上获得三星。"),
    AMBER_TIDE("金色潮汐","十二条观澜路线全部取得三星。"),
    SEA_COMPANION("一路有你","带一位满阶海灵同行。"),
    REEF_ATLAS("无声的向导","六条谜语路线全部完成。","读懂动作比叫出名字更重要。"),
    ENTRY_PASS("登上擂台","赢得一场百工擂台赛。"),
    TRIAD("流派初成","同一届擂台赛集齐三张同派牌。"),
    FOUR_SCHOOLS("兼收并蓄","同一届擂台赛激活四个流派。"),
    LAUREL("十八场后","在任意擂台夺冠。"),
    GILT_CROWN("金榜题名","在鎏金擂夺冠。"),
    ALMANAC("百工全书","不同届累计选过全部三十张牌。"),
    ROBES("六色锦衣","解锁六位评委的专属星釉。"),
    UNBEATEN("一气呵成","不重赛夺冠。","让评委一次就记住你。"),
    COURT_TOOL("百工赐锤","同一擂级中，一位评委的三场合计获得五星。"),
    SIX_EMBLEMS("六徽归一","集齐御铸与华章的六把锻造锤。"),
    FESTIVE_ART("两脉相传","使用过点睛和华彩两种锤技。"),
    IMPERIAL("金阙宗师","御铸与华章的两种锤技全部升到三阶。"),
    SUNRISE("云上朝会","在擂台决胜场获得三星。"),
    LAST_LIGHT("余韵未尽","在本件最后一锤完成决胜题并送评。","留给评委一次压轴的惊喜。"),
    TREASURY("开匣","使用一件随身道具。"),
    PIGMENT("点染春色","用流彩笔替换一件作品的纹样和釉色。"),
    MEMENTOS("整装待发","将两种不同的道具放到快捷栏。"),
    POCKET_MASTER("百宝匠","把一件随身道具升到三阶。"),
    WAYFARER("奇物之旅","八种道具全部使用过。"),
    INVENTOR("琳琅满目","八种道具全部升到三阶。"),
    JEWELRY("第一颗星","在一件作品上完成镶嵌。"),
    FULL_GEM("三彩流光","任一镶嵌图谱达到三星。"),
    FOUR_GEMS("春来四野","四册镶嵌图谱各完成一题。"),
    GEM_ART("巧手","把一项镶嵌技艺升至三阶。"),
    GEM_COLOR("百花争艳","解锁四种镶嵌釉色。"),
    GEM_TRAIL("满天星","全部二十四张图谱获得三星。"),
    GEM_MASTER("点石成金","学满八项镶嵌技艺。"),
    GEM_SECRET("五方照日","把五枚金星镶在同一件作品上。","不妨放下图谱，让它独占舞台。"),
    SEASON_FIRST("笔落生花","给一件四时工单作品落款。"),
    SEASON_PAIR("斗转星移","装备两枚季印。"),
    SEASON_RANK("节气匠人","将一枚季印升至四阶。"),
    SEASON_END("寒来暑往","读完四季故事，每季至少完成一次终幕。"),
    SEASON_BOTH("两种黎明","看过同一季的昼夜两种结局。","换个时辰再来。"),
    SEASON_ALL("四时无缺","给全部三十二张工单落款。"),
    SEASON_ATLAS("一年好景","集齐四时卷的十六种组合。"),
    GRAND_ATLAS("百工传世","完成五卷共八十格器谱。"),
    ALL_ABOARD("准点发车","在时轮长旅收齐一站的信标。"),
    CLOCK_REPAIR("百炼机师","把任意一件列车改装升到三级。"),
    CLOCK_SUN("朝发","通过晨钟楼。"),
    CLOCK_EVE("夕至","通过暮钟楼。"),
    CLOCK_CLEAR("穿过长夜","时轮长旅通过天文钟。"),
    CLOCK_TRAIN("三色车票","用每一辆列车抵达天文钟。"),
    CLOCK_ROAD("星轨彼端","继续行驶，抵达第十六站。"),
    CLOCK_GOLD("车站长","时轮长旅两条路线全部三星。"),
    CLOCK_LORE("钟表大师","学满全部八门铁路研习。"),
    CLOCK_HIDDEN("逆行的时针","倒车收集本站最后一枚信标。","试着倒着走过终点。"),
    JEWEL_TOOLS("琉彩三光","集齐琉彩的三把锤。"),
    SPRING_TOOLS("花信有期","集齐花信的三把锤。"),
    RAIL_TOOLS("钟摆归位","集齐时轮的三把锤。"),
    JOURNEY_TOOLS("九锤同归","集齐琉彩、花信和时轮九把旅途锤。"),
    RAINBOW_TOOL("一锤三色","以三色宝石封存后施展折光。","让三种光留在同一件作品上。"),
    GUIDE_ANVIL("炉边三课","工会、锤芯、随身匣每条路线各学满一项技艺。"),
    GUIDE_GLOW("华灯照玉","刻印、镶嵌、灯艺各学满一项技艺。"),
    GUIDE_TIDE("宝船归港","观澜、回响、巡展各学满一项技艺。"),
    GUIDE_GALA("远行归来","云舟、擂台、列车各学满一项技艺。"),
    GUIDE_TWELVE("博采众长","成长手册最初的十二条路线各学满一项技艺。"),
    GUIDE_ALL("百工之师","成长手册最初的十二条路线全部学满。","每一门技艺都值得精进。"),
    CIRCUIT_BIRTH("灯火初明","解开一张星灯织阵。"),
    CIRCUIT_CHAIN("千丝引","通过一阵联动机关。"),
    CIRCUIT_REV("镜花水月","解开映月章的全部机关。"),
    CIRCUIT_ALL("一灯万象","通过全部三十六阵。"),
    CIRCUIT_SILK("三十六景","织阵六章全部获得十二星以上。"),
    CIRCUIT_GOLD("璀璨星河","收齐 108 颗织星。"),
    CIRCUIT_WISE("机关巧手","十二门织阵研习全部满阶。"),
    CIRCUIT_FORGE("心灯","佩戴灯诀精饰一件作品。"),
    CIRCUIT_PERFECT("暗室生辉","每章至少一阵不用提示、归位或撤回，在标准步数内过关。","六座灯城都在等着一位独行匠。"),
    MUSEUM_OPEN("三件成章","天穹藏阁有一套陈列获得星级。"),
    MUSEUM_TITLE("展台新星","任意套藏获得三星。"),
    MUSEUM_HALF("六卷琳琅","六个主题展柜各自获得至少一星。"),
    MUSEUM_CROWN("藏尽星辉","天穹藏阁集齐十八颗馆星。"),
    MUSEUM_DRAFT("依图而作","用藏阁预约完成一次上砧。"),
    MUSEUM_SKY("天穹初见","登记一件天穹卷作品。"),
    MUSEUM_ATLAS("摘星成图","收齐天穹卷全部十六种纹样。"),
    MUSEUM_MASTER("九十六景","收齐六卷九十六种器谱。"),
    MUSEUM_SECRET("满天繁星","三件天穹藏品都镶有三种颜色的宝石，并在同一柜获得三星。","三次折光，同台相聚。"),
    VERSE_FIRST("初成一曲","在契约中打出第一次炉诀收尾。"),
    VERSE_FAST("一气呵成","用三锤完成炉诀收尾。"),
    VERSE_STRICT("分毫不差","在全精准下完成十次炉诀收尾。"),
    VERSE_SAME("四门宗师","登记丹凤、碧波、金叶、紫微四种同门收尾。"),
    VERSE_COMPLETE("十二宫商","集齐全部十二种炉诀收尾。"),
    VERSE_TASK("应题之才","完成十四次炉诀题签。"),
    VERSE_MOVES("炉火百变","实际触发全部二十四招。"),
    VERSE_GOLD("开堂授业","把十二项灵墨研习升至满阶。"),
    VERSE_GIFT("在水一方","在全精准模式下让碧波同门在三锤内收尾。","三滴水落在相同的节拍上。"),
    BLOOM_PICK("第一朵花","从琉光花圃采收一朵花。"),
    BLOOM_PAIR("花开两色","第一次让两朵成熟花合绽。"),
    BLOOM_RARE("稀世芳华","采收珍珠玉兰或夜虹晶莲。"),
    BLOOM_ALL("十二花神","永久解锁十二种花种。"),
    BLOOM_GOLD("花笺满匣","收齐七十二颗花笺星。"),
    BLOOM_POT("方寸成园","开放九个花位。"),
    BLOOM_FORGE("余香未尽","给十件作品用上花香。"),
    BLOOM_STUDY("春风有信","所有花圃研习达到三阶。"),
    BLOOM_SECRET("一庭九色","九个花位同时盛开九种不同的花。","不同的花，可以在同一天盛开。"),
    LAMP_TOOLS("流光百转","集齐织灯三锤。"),
    ORBIT_TOOLS("满天星斗","集齐星仪三锤。"),
    CHORD_TOOLS("高山流水","集齐弦音三锤。"),
    PETAL_TOOLS("花神来访","集齐芳灵三锤。"),
    MIRACLES("万象归心","集齐十二把万象锤。"),
    ART_TOUR("融会贯通","分别使出点灯、摘星、合鸣和绽香。"),
    ART_MASTER("四艺同修","把四种万象锤技全都升到三阶。"),
    ART_SECRET("花开三度","带花香时，一次绽香转化三枚火种。","等花香与三颗火种一同入炉。"),
    RELAY_FIRST("薪尽火传","完成第一次守护灵接力题。"),
    RELAY_BANK("见好就收","三连前成功收火一次。"),
    RELAY_LOOP("火种相传","连续应约三次，结成一枚灵印。"),
    RELAY_TOUR("四灵来朝","四位守护灵的题目各完成一次。"),
    RELAY_MANY("十四灵印","点亮全部十四枚灵印。"),
    RELAY_EACH("灵兽百问","完成全部二十四道接力题。"),
    RELAY_DEEP("烛照千里","三棒都选择最难一列并成功。","沿着最右边的火光走到底。"),
    RELAY_MAX("薪火不息","将十二项余火研习全部升至三阶。"),
    RELAY_SAME("念念不忘","收齐四位守护灵的同心印。"),
    SPIRIT_FIRST("信物","在四灵卷登记第一种纹样。"),
    SPIRIT_DANCE("四方相会","四位守护灵的器型都登记过。"),
    SPIRIT_COLOR("流霞满室","取得四种守护灵专属星釉。"),
    SPIRIT_PRINT("百变之形","在四灵卷集齐一种器型的四种纹样。"),
    SPIRIT_ALL("朝暮有灵","集齐四灵卷十六种纹样。"),
    SPIRIT_CASE("以色相认","在四灵展柜获得三星。"),
    SPIRIT_VAULT("七曜琳琅","七个展柜全部获得三星。"),
    SPIRIT_ALBUM("万象皆明","收齐七卷共一百一十二种纹样。"),
    TALE_STEP("桥边灯火","完成第一件故事委托。"),
    TALE_LAMP("萤火如豆","达成任意一条故事结局。"),
    TALE_BOTH("灯下重逢","看完一章里的两个结局。"),
    TALE_HALF("鹿角开花","在万灯归途中点亮前四城。"),
    TALE_SUN("长夜将明","一路点亮八座城。"),
    TALE_ALL("另一个我","达成全部十六种故事结局。"),
    TALE_GLOW("星落灯前","摘下第一颗故事星。"),
    TALE_SKY("天幕如昼","集齐四十八颗故事星。"),
    TALE_RANK("一寸光阴","将任意一件信物升至三阶。"),
    TALE_COMPLETE("长明之火","将十六件信物都升至三阶。"),
    TALE_SECRET("鱼跃鲸歌","同时佩戴星鳞和鲸歌。","河里的小鱼，天上的大鱼。"),
    PACT_TOOLS("灵火相随","获得三款灵契系列锤。"),
    CACHE_TOOLS("金匣藏春","获得三款宝匣系列锤。"),
    CITY_TOOLS("花灯如海","获得三款归灯系列锤。"),
    MYTH_TOOLS("愿望成真","获得三款天愿系列锤。"),
    LAMP_JOURNEY("灯旅匠人","获得全部十二把灯旅锤。"),
    LAMP_ART("薪火有光","各使用一次合契、描金、引灯、同愿。"),
    PILGRIM_MASTER("四愿皆圆","四招灯旅锤技都升至三阶。"),
    LAMP_SECRET("画了又画","在同一件作品上使用三次描金。","在精饰前看看每一种纹样。"),
    MARKET_FIRST("开张大吉","在百面夜市与第一位买家成交。"),
    MARKET_EIGHT("八街熟客","与八位买家都完成过交易。"),
    MARKET_STAR("天街灯火","夜市累计获得 24 星。"),
    MARKET_ALL("万家来贺","夜市 24 场全部三星。"),
    MARKET_BID("一锤定音","以 25 或更高的报价成交。"),
    MARKET_GUILD("金算盘","学满全部 12 项夜市技艺。"),
    MARKET_GUEST("满堂彩","一夜三件作品各卖给不同买家。"),
    MARKET_SECRET("再续一盏","用一杯茶请回离席的买家。","人走茶未凉。"),
    PATRON_COLOR("知音赠彩","拿到一位买家的第二份回礼。"),
    PATRON_PRINT("独家定制","集齐一位买家的三份回礼。"),
    PATRON_FAMILY("八方故交","集齐八位买家的全部二十四份回礼。"),
    PATRON_EAST("东街晓色","登记东街卷全部十六种纹样。"),
    PATRON_WEST("西市晚风","登记西市卷全部十六种纹样。"),
    PATRON_CASE("双街争艳","东街和西市的专柜都拿到三星。"),
    PATRON_ALL("九卷奇珍","收齐九卷一百四十四种纹样。"),
    PATRON_SECRET("一身是月","用锦月幻夜给月猫梦铃上釉，印上星刻纹并镶嵌宝石，完成精饰。","月梭说，月亮上还差一颗星。"),
    MINE_GEM("原石初绽","用任意奇矿完成精饰。"),
    MINE_FAMILY("琳琅三色","三个料位各装备一种奇矿。"),
    MINE_MAP("踏遍千山","完成六条勘矿路线。"),
    MINE_FULL("千岩争辉","十二奇矿全部升到三阶。"),
    MINE_TWELVE("收藏标本","十二种奇矿都获得鉴定星。"),
    MINE_STARS("晶河灿烂","集齐 36 颗鉴定星。"),
    MINE_HEART("一颗真心","收藏用桃花髓和翡翠心分别制成的作品。","一红一绿，两心相印。"),
    MINE_OVER("云巅之上","走完天外星脉。"),
    SPIRE_START("叩响天门","通过星渊百层第一层。"),
    SPIRE_GUARD("守门之约","通过第一座城的中段守门层。"),
    SPIRE_CITY("晨曦使者","通过第一座浮城。"),
    SPIRE_FIFTY("半壁星河","通过第五座浮城。"),
    SPIRE_CENTURY("一百层之上","通过日蚀王座。"),
    SPIRE_CROWN("十城尽明","在星渊百层摘满 300 星。"),
    SPIRE_GALE("迎风而行","险道累计过关 12 次。"),
    SPIRE_RHYTHM("百发百中","全精准过关 25 次。"),
    SPIRE_STREAK("一气呵成","单城连续通过全部十层。"),
    SPIRE_STUDY("天文台长","星渊的 12 项研习全部升至三阶。"),
    SPIRE_SECRET("最后一盏","只剩一格灯火时，在险道全精准通过一座城的第十层。","最后一盏灯，照亮最险的路。"),
    STORM_START("电光初现","登记一款雷霆卷纹样。"),
    STORM_ALBUM("紫霄雷谱","收齐雷霆卷的 16 款纹样。"),
    STORM_SHIP("三声雷响","单件兵器连续精准三锤后，进贡、出售、换遗物或收藏。"),
    STORM_SMITH("掌中风暴","累计交付 18 件达成三连精准的兵器。"),
    STORM_ART("引雷入火","分别使出唤雷和蓄电锤技。","雷电也能成为锻炉的火种。"),
    FIRST_KITE("纸上生翼","登记一款晴鸢卷纹样。"),
    MEADOW_BOOK("花信春风","收集晴鸢卷全部 16 款纹样。"),
    KITE_KNOT("东风初起","同一件晴鸢兵器集齐左、中、右三段风印并交付。"),
    KITE_WORK("十二花信","交付 12 件集齐风印的晴鸢兵器。"),
    KITE_ART("双燕报春","先后施放引线和报春。","双燕在空中相遇。"),
    HIDDEN_KITE("纸上有眼","仅用前三锤，精准点亮左、中、右三段风印。","让燕子第一次展翼就走遍三方。"),
    SEAL_FIRST("旧剑新铭","给一把藏剑完成三火刻铭并落款。"),
    SEAL_RAINBOW("三色同炉","在一次落款中用齐朱焰、碧潮与紫电。"),
    SEAL_MASTER("十二声清响","落款时三火共十二锤全部精准。"),
    SEAL_ALBUM("一剑千面","让同一件藏品解锁全部 27 种铭号。"),
    SEAL_SECRET("三生万物","让同一把剑拥有长明昼火、沧海澄澜和九霄奔雷。","一把剑，三次落款。每次只用一种颜色。")
}

/** Facts visible in an old save can be restored. One-off deeds are supplied by the action that succeeded. */
internal fun ForgeAccount.recordAchievements(
    game: ForgeGame?,
    deed: ForgeAchievement? = null,
    inventoryChanged: Boolean = false
): ForgeAccount {
    val found = achievements.toMutableSet()
    if (deed != null) found.add(deed)
    if (game != null) {
        if(game.seat.spent)found.add(ForgeAchievement.TRAVELING)
        if (game.totalStrikes > 0) found.add(ForgeAchievement.FIRST_STRIKE)
        val liveBlade = game.phase == Phase.FORGE || game.phase == Phase.RELICS ||
            (game.phase == Phase.DUSK && game.blanks > 0)
        if (liveBlade && game.strikes >= 6) {
            found.add(ForgeAchievement.FINISHED)
            if (game.strikes == game.bladePrecisionHits) found.add(ForgeAchievement.SIX_TRUE)
        }
        if (game.precisionHits >= 12) found.add(ForgeAchievement.PRECISE)
        if (game.isFrenzy) found.add(ForgeAchievement.FRENZY)
        if (game.commissionsCompleted > 0) found.add(ForgeAchievement.COMMISSION)
        if (game.phase == Phase.FREED) found.add(ForgeAchievement.FREED)
        if (game.longestChain >= 5) found.add(ForgeAchievement.CHAIN)
        if (game.temper != Temper.NONE) found.add(ForgeAchievement.TEMPERED)
        if (game.temper == Temper.TIDE && !game.ward) found.add(ForgeAchievement.TIDE_SAVED)
        if (game.rushOrders > 0) found.add(ForgeAchievement.RUSH)
        if (game.clearDays >= 3) found.add(ForgeAchievement.FAITHFUL)
        if (game.days == 7 && game.phase in listOf(Phase.WON,Phase.DRAGON,Phase.FREED)) found.add(ForgeAchievement.SEVEN)
        if (game.eyesOnSteel >= 20) found.add(ForgeAchievement.EYES)
        if (game.frenzyPrecision >= 8) found.add(ForgeAchievement.SURGE)
        if (game.phase == Phase.FREED && game.shields == 3) found.add(ForgeAchievement.CLEAN)
    }
    if(4 in bench.ranks && 3 in guild.ranks && 3 in kit.ranks)found.add(ForgeAchievement.GUIDE_ANVIL)
    if(3 in prism.ranks && 3 in archive.jewels.levels && 3 in lanterns.ranks)found.add(ForgeAchievement.GUIDE_GLOW)
    if(3 in archive.reef.ranks && 3 in archive.tide.ranks && 3 in archive.tour.ranks)found.add(ForgeAchievement.GUIDE_TIDE)
    if(2 in sky.ranks && 3 in archive.gala.ranks && 3 in archive.rail.lessons)found.add(ForgeAchievement.GUIDE_GALA)
    if(ForgeAchievement.GUIDE_ANVIL in found && ForgeAchievement.GUIDE_GLOW in found &&
        ForgeAchievement.GUIDE_TIDE in found && ForgeAchievement.GUIDE_GALA in found){
        found.add(ForgeAchievement.GUIDE_TWELVE)
        if(ForgeAchievement.GUIDE_ALL !in found && guild.ranks.all{it==3} && bench.ranks.all{it==4} &&
            kit.ranks.all{it==3} && lanterns.ranks.all{it==3} && prism.ranks.all{it==3} &&
            archive.jewels.levels.all{it==3} && archive.reef.ranks.all{it==3} && archive.tide.ranks.all{it==3} &&
            archive.tour.ranks.all{it==3} && sky.ranks.all{it==2} && archive.gala.ranks.all{it==3} &&
            archive.rail.lessons.all{it==3})found.add(ForgeAchievement.GUIDE_ALL)
    }
    val jewels=archive.jewels
    if(jewels.stars>0)found.add(ForgeAchievement.JEWELRY)
    if(3 in jewels.medals)found.add(ForgeAchievement.FULL_GEM)
    if((0..3).all{jewels.hall(it)>0})found.add(ForgeAchievement.FOUR_GEMS)
    if(3 in jewels.levels)found.add(ForgeAchievement.GEM_ART)
    if((0..3).all{jewels.hall(it)>=12})found.add(ForgeAchievement.GEM_COLOR)
    if(jewels.stars==72)found.add(ForgeAchievement.GEM_TRAIL)
    if(jewels.levels.all{it==3})found.add(ForgeAchievement.GEM_MASTER)
    if(game?.look?.inset==1023)found.add(ForgeAchievement.GEM_SECRET)
    if(kit.used!=0)found.add(ForgeAchievement.TREASURY)
    if(kit.tried(Supply.DYE))found.add(ForgeAchievement.PIGMENT)
    if(kit.quick.none{it<0})found.add(ForgeAchievement.MEMENTOS)
    if(kit.ranks.any{it==3})found.add(ForgeAchievement.POCKET_MASTER)
    if(kit.count==8)found.add(ForgeAchievement.WAYFARER)
    if(kit.ranks.all{it==3})found.add(ForgeAchievement.INVENTOR)
    val book=archive.gala
    if(book.total>0)found.add(ForgeAchievement.ENTRY_PASS)
    if(book.podiums>0)found.add(ForgeAchievement.LAUREL)
    if(book.track(Division.GOLD).last()>0)found.add(ForgeAchievement.GILT_CROWN)
    if(Integer.bitCount(book.learned)==30)found.add(ForgeAchievement.ALMANAC)
    if(book.total>=42 && Judge.entries.all{book.badge(it)>=7})found.add(ForgeAchievement.ROBES)
    if(game?.tournament==true){
        val sets=Judge.entries.count(game.gala::set)
        if(sets>=1)found.add(ForgeAchievement.TRIAD)
        if(sets>=4)found.add(ForgeAchievement.FOUR_SCHOOLS)
        if(game.phase==Phase.WON && game.anger==0)found.add(ForgeAchievement.UNBEATEN)
    }
    if(sky.stars>0)found.add(ForgeAchievement.PORT)
    if(sky.wins!=0)found.add(ForgeAchievement.PILOT)
    if(sky.ranks.any{it==2})found.add(ForgeAchievement.SHIPYARD)
    if(sky.wins==7)found.add(ForgeAchievement.FLEET)
    if(sky.stars==54)found.add(ForgeAchievement.CHARTED)
    if(game?.airborne==true){
        if(game.air.seals==9)found.add(ForgeAchievement.NINE)
        if(game.air.storm>=6)found.add(ForgeAchievement.STORM)
        if(game.phase==Phase.WON && game.air.hull==1)found.add(ForgeAchievement.WING)
    }
    if(album.peaks.any{it>0})found.add(ForgeAchievement.TUNED)
    if((game?.loom?.built ?: 0)>0)found.add(ForgeAchievement.WEAVER)
    if((game?.loom?.built ?: 0)>=6)found.add(ForgeAchievement.MASTER_WEAVER)
    if(RelicHouse.entries.any{album.complete(it)})found.add(ForgeAchievement.HOUSE)
    if(album.size==Relic.entries.size)found.add(ForgeAchievement.ANTIQUARIAN)
    if(RelicHouse.entries.any{album.peaks[2*it.ordinal]==3 && album.peaks[2*it.ordinal+1]==3})found.add(ForgeAchievement.CROSSROADS)
    if(game!=null && RelicHouse.entries.all{game.loom.path(it)!=null && it.rank(game)>0})found.add(ForgeAchievement.SIXFOLD)
    if(album.peaks.all{it>=3})found.add(ForgeAchievement.VIRTUOSITY)
    if(lanterns.count>0)found.add(ForgeAchievement.FIVE_LIGHTS)
    if((0..3).all{lanterns.completed(it*3)})found.add(ForgeAchievement.FOUR_BENDS)
    if(lanterns.count==LanternRoute.all.size)found.add(ForgeAchievement.FULL_FESTIVAL)
    if(lanterns.ranks.any{it==3})found.add(ForgeAchievement.LAMP_MASTER)
    if(game?.wish?.light==4 && game.wish.settled)found.add(ForgeAchievement.HOME_EARLY)
    if(CraftRole.entries.any{career.rank(it)>0})found.add(ForgeAchievement.APPRENTICE)
    if(CraftRole.entries.any{career.rank(it)==3})found.add(ForgeAchievement.PROFESSIONAL)
    if(career.claimed==0xFFFFFF)found.add(ForgeAchievement.VERSATILE)
    if(game!=null && game.shift.secondOrder && game.orderClosed)found.add(ForgeAchievement.DOUBLE_ORDER)
    if(inventoryChanged && collection.any{it.id.startsWith("sketch:")})found.add(ForgeAchievement.SKETCH)
    if (guild.ranks.any { it >= 3 }) found.add(ForgeAchievement.SCHOLAR)
    if (archive.constellation!=0) found.add(ForgeAchievement.STARDUST)
    if (archive.constellation and 31 == 31) found.add(ForgeAchievement.SKYLINE)
    if (archive.records.any { trackStars(it)==3 }) found.add(ForgeAchievement.VIRTUOSO)
    if (archive.records.any { it.isNotEmpty() && it.all { mark -> mark=='P' } }) found.add(ForgeAchievement.POLARIS)
    if (archive.discoveries>=8) found.add(ForgeAchievement.PATTERNS)
    if (archive.volume(0)==16) found.add(ForgeAchievement.ARCHIVIST)
    if (archive.volume(1)>0) found.add(ForgeAchievement.FIRST_RELIC_FORM)
    if ((0..7).all{archive.styles(it)>0}) found.add(ForgeAchievement.PANTHEON)
    if (archive.volume(1)==16) found.add(ForgeAchievement.ORBITAL)
    if (archive.classicComplete) found.add(ForgeAchievement.COMPLETE_SET)
    if(archive.festival!=0)found.add(ForgeAchievement.LIGHT_SHOW)
    if(archive.volume(2)==16)found.add(ForgeAchievement.LANTERNS)
    if(archive.firstThree)found.add(ForgeAchievement.FULL_GALLERY)
    val reef=archive.reef
    if(reef.count>0)found.add(ForgeAchievement.REEF_ENTRY)
    if(reef.count==6)found.add(ForgeAchievement.POD)
    if(3 in reef.medals)found.add(ForgeAchievement.STILL_WATER)
    if(reef.stars==36)found.add(ForgeAchievement.AMBER_TIDE)
    if(reef.companion!=null && reef.ranks[reef.selected]==3)found.add(ForgeAchievement.SEA_COMPANION)
    if(reef.medals.drop(6).all{it>0})found.add(ForgeAchievement.REEF_ATLAS)
    if(archive.firstThree && archive.volume(3)==16)found.add(ForgeAchievement.CATALOG)
    val cases=archive.cases
    val tales=archive.tales
    if(tales.recent>=0){
        found.add(ForgeAchievement.TALE_STEP)
        if(tales.endings>0)found.add(ForgeAchievement.TALE_LAMP)
        if(tales.endings>tales.chapters)found.add(ForgeAchievement.TALE_BOTH)
        if(tales.chapters>=4)found.add(ForgeAchievement.TALE_HALF)
        if(tales.chapters==8)found.add(ForgeAchievement.TALE_SUN)
        if(tales.endings==16)found.add(ForgeAchievement.TALE_ALL)
        if(tales.stars!=0L)found.add(ForgeAchievement.TALE_GLOW)
        if(tales.perfect==48)found.add(ForgeAchievement.TALE_SKY)
        if(3 in tales.ranks)found.add(ForgeAchievement.TALE_RANK)
        if(tales.ranks.all{it==3})found.add(ForgeAchievement.TALE_COMPLETE)
        if(Keepsake.FISH.ordinal in tales.worn && Keepsake.WHALE.ordinal in tales.worn)
            found.add(ForgeAchievement.TALE_SECRET)
    }
    val relay=archive.relay
    if(relay.successes>0){
        found.add(ForgeAchievement.RELAY_FIRST)
        if(relay.banked>0)found.add(ForgeAchievement.RELAY_BANK)
        if(relay.rounds>0)found.add(ForgeAchievement.RELAY_LOOP)
        if(relay.kinds>=4 && Guardian.entries.all{b->RelayTrial.entries.any{it.beast==b && relay.found(it)}})found.add(ForgeAchievement.RELAY_TOUR)
        if(relay.badges==14)found.add(ForgeAchievement.RELAY_MANY)
        if(relay.kinds==24)found.add(ForgeAchievement.RELAY_EACH)
        if(relay.hardest>0)found.add(ForgeAchievement.RELAY_DEEP)
        if(relay.skills.all{it==3})found.add(ForgeAchievement.RELAY_MAX)
        if(Guardian.entries.all{relay.badge(1 shl it.ordinal)})found.add(ForgeAchievement.RELAY_SAME)
    }
    val garden=archive.garden
    if(garden.picked>0)found.add(ForgeAchievement.BLOOM_PICK)
    if(garden.joined>0)found.add(ForgeAchievement.BLOOM_PAIR)
    if(garden.unlocked(Bloom.MAGNOLIA) || garden.unlocked(Bloom.PRISM))found.add(ForgeAchievement.BLOOM_RARE)
    if(garden.total==12)found.add(ForgeAchievement.BLOOM_ALL)
    if(garden.stars==72)found.add(ForgeAchievement.BLOOM_GOLD)
    if(garden.spaces==9){
        found.add(ForgeAchievement.BLOOM_POT)
        if(garden.skills.all{it==3})found.add(ForgeAchievement.BLOOM_STUDY)
        if(garden.ripe==9 && garden.plots.map{it.id}.distinct().size==9)found.add(ForgeAchievement.BLOOM_SECRET)
    }
    if(garden.used>=10)found.add(ForgeAchievement.BLOOM_FORGE)
    val songs=archive.songs
    if(songs.complete>0)found.add(ForgeAchievement.VERSE_FIRST)
    if(songs.quick>0)found.add(ForgeAchievement.VERSE_FAST)
    if(songs.strict>=10)found.add(ForgeAchievement.VERSE_STRICT)
    if(songs.seen and 15==15)found.add(ForgeAchievement.VERSE_SAME)
    if(songs.count==12)found.add(ForgeAchievement.VERSE_COMPLETE)
    if(songs.tests>=14)found.add(ForgeAchievement.VERSE_TASK)
    if(songs.discovered==0xffffff)found.add(ForgeAchievement.VERSE_MOVES)
    if(songs.learned.all{it==3})found.add(ForgeAchievement.VERSE_GOLD)
    if(game?.stanza?.let{it.enabled && it.beat==3 && it.strict && it.ending==VerseEnding.LAKE}==true && game.strikes==3)
        found.add(ForgeAchievement.VERSE_GIFT)
    if(cases.stars>0)found.add(ForgeAchievement.MUSEUM_OPEN)
    if(3 in cases.records)found.add(ForgeAchievement.MUSEUM_TITLE)
    if(cases.records.take(6).all{it>0})found.add(ForgeAchievement.MUSEUM_HALF)
    if(cases.stars>=18)found.add(ForgeAchievement.MUSEUM_CROWN)
    if(cases.used>0)found.add(ForgeAchievement.MUSEUM_DRAFT)
    if(archive.celestial!=0)found.add(ForgeAchievement.MUSEUM_SKY)
    if(archive.celestial==65535)found.add(ForgeAchievement.MUSEUM_ATLAS)
    if((0..5).all{archive.volume(it)==16})found.add(ForgeAchievement.MUSEUM_MASTER)
    if(archive.spirits!=0){
        found.add(ForgeAchievement.SPIRIT_FIRST)
        if(Guardian.entries.all{archive.styles(it.form)>0})found.add(ForgeAchievement.SPIRIT_DANCE)
        if(Guardian.entries.any{archive.styles(it.form)==4})found.add(ForgeAchievement.SPIRIT_PRINT)
        if(archive.spirits==65535)found.add(ForgeAchievement.SPIRIT_ALL)
        if((0..6).all{archive.volume(it)==16})found.add(ForgeAchievement.SPIRIT_ALBUM)
    }
    if(relay.kinds>=16 && Guardian.entries.all{relay.affinity(it)>=4})found.add(ForgeAchievement.SPIRIT_COLOR)
    if(cases.records.getOrNull(6)==3)found.add(ForgeAchievement.SPIRIT_CASE)
    if(cases.records.take(7).all{it==3} && cases.records.size>=7)found.add(ForgeAchievement.SPIRIT_VAULT)
    val c=archive.circuit
    if(c.clears>0)found.add(ForgeAchievement.CIRCUIT_BIRTH)
    if(c.medals.indices.any{it>=12 && c.medals[it]>0})found.add(ForgeAchievement.CIRCUIT_CHAIN)
    if((18..23).all{c.medals[it]>0})found.add(ForgeAchievement.CIRCUIT_REV)
    if(c.medals.all{it>0})found.add(ForgeAchievement.CIRCUIT_ALL)
    if((0..5).all{c.chapter(it)>=12})found.add(ForgeAchievement.CIRCUIT_SILK)
    if(c.stars==108)found.add(ForgeAchievement.CIRCUIT_GOLD)
    if(c.levels.all{it==3})found.add(ForgeAchievement.CIRCUIT_WISE)
    if(game!=null && game.glowSeal>0 && game.strikes>=6)found.add(ForgeAchievement.CIRCUIT_FORGE)
    if(c.perfect==63)found.add(ForgeAchievement.CIRCUIT_PERFECT)
    val rail=archive.rail
    if(rail.farthest>=1)found.add(ForgeAchievement.ALL_ABOARD)
    if(rail.trip?.kit?.contains(3)==true)found.add(ForgeAchievement.CLOCK_REPAIR)
    if(rail.farthest>=4)found.add(ForgeAchievement.CLOCK_SUN)
    if(rail.farthest>=8)found.add(ForgeAchievement.CLOCK_EVE)
    if(rail.farthest>=12)found.add(ForgeAchievement.CLOCK_CLEAR)
    if(rail.winners==7)found.add(ForgeAchievement.CLOCK_TRAIN)
    if(rail.farthest>=16)found.add(ForgeAchievement.CLOCK_ROAD)
    if(rail.stars==72)found.add(ForgeAchievement.CLOCK_GOLD)
    if(rail.lessons.all{it==3})found.add(ForgeAchievement.CLOCK_LORE)
    rail.trip?.let{t->if(t.win && t.board.previous>=0 && ((t.board.previous-2*t.reverseSign) and 7)==t.board.lane)
        found.add(ForgeAchievement.CLOCK_HIDDEN)}
    val seasons=archive.seasons
    if(seasons.count>0)found.add(ForgeAchievement.SEASON_FIRST)
    if(seasons.slots.none{it<0})found.add(ForgeAchievement.SEASON_PAIR)
    if(SeasonSeal.entries.any{seasons.rank(it)==4})found.add(ForgeAchievement.SEASON_RANK)
    if((0..3).all(seasons::finale))found.add(ForgeAchievement.SEASON_END)
    if((0..3).any{seasons.complete(it*8+6) && seasons.complete(it*8+7)})found.add(ForgeAchievement.SEASON_BOTH)
    if(seasons.count==32)found.add(ForgeAchievement.SEASON_ALL)
    if(archive.volume(4)==16)found.add(ForgeAchievement.SEASON_ATLAS)
    if((0..4).all{archive.volume(it)==16})found.add(ForgeAchievement.GRAND_ATLAS)
    if(archive.volume(3)==16)found.add(ForgeAchievement.PEARLS)
    val tide=archive.tide
    if(tide.stars>0)found.add(ForgeAchievement.OVERTURE)
    if(tide.stars==48)found.add(ForgeAchievement.NIGHT_SONG)
    if(tide.changed==15)found.add(ForgeAchievement.MERMAID)
    if(3 in tide.ranks)found.add(ForgeAchievement.MAESTRO)
    if((0..3).all{tide.score(it)>=6})found.add(ForgeAchievement.FOUR_SEAS)
    game?.tune?.let{if(it.complete && it.mistakes+it.hints==0 && it.song.rule==TideRule.BOTH)
        found.add(ForgeAchievement.SEA_MIRROR)}
    if(archive.tour.stars>0)found.add(ForgeAchievement.OPENER)
    if(archive.tour.stars==36)found.add(ForgeAchievement.PATRON)
    if(archive.tour.stars>=24 && (0..3).all{archive.tour.hall(it)>=6})found.add(ForgeAchievement.CURATOR)
    if(3 in archive.tour.ranks)found.add(ForgeAchievement.ACADEMY)
    if (prism.stars>0) found.add(ForgeAchievement.STARCHASER)
    if (3 in prism.medals) found.add(ForgeAchievement.PERFECT_SEAL)
    if (listOf(5,11,17).all { prism.medals[it]>0 }) found.add(ForgeAchievement.THREE_GATES)
    if (3 in prism.ranks) found.add(ForgeAchievement.STAR_LORE)
    if (prism.medals.drop(PrismRoute.CHAPTERS).all{it>0}) found.add(ForgeAchievement.DEEP_SKY)
    if (prism.stars==PrismRoute.COUNT*3) found.add(ForgeAchievement.CONSTELLATIONS)
    val mail=archive.letters
    if(mail.count>0)found.add(ForgeAchievement.INK)
    if(Traveler.entries.all { mail.bond(it)>0 })found.add(ForgeAchievement.TABLE_FOR_FIVE)
    if(Traveler.entries.any { mail.bond(it)==8 })found.add(ForgeAchievement.TWO_ROADS)
    if(mail.bond(Traveler.TICK)==8)found.add(ForgeAchievement.CLOCKSMITH)
    if(mail.count==32)found.add(ForgeAchievement.CORRESPONDENT)
    if(spirits.ranks.any{it>0})found.add(ForgeAchievement.FIRST_PET)
    if(spirits.ranks.all{it>0})found.add(ForgeAchievement.SIX_PETS)
    if(6 in spirits.ranks)found.add(ForgeAchievement.CROWN_PET)
    if(spirits.longest>=10)found.add(ForgeAchievement.GREEN_RAIL)
    if(spirits.medals.drop(SparkCourses.NORMAL).any{it==3})found.add(ForgeAchievement.HURRICANE)
    if(spirits.medals.all{it>0})found.add(ForgeAchievement.FIREKEEPER)
    if(bench.slots.isNotEmpty())found.add(ForgeAchievement.SOCKET)
    if(bench.artsUsed>0)found.add(ForgeAchievement.DEBUT)
    if(book.total>=5 && Judge.entries.any{book.badge(it)>=5})found.add(ForgeAchievement.COURT_TOOL)
    if(book.stars.indices.any{it%3==2 && book.stars[it]==3})found.add(ForgeAchievement.SUNRISE)
    if(bench.artsUsed and 6144==6144)found.add(ForgeAchievement.FESTIVE_ART)
    if(HammerArt.SEAL.rank(bench)==3 && HammerArt.PARADE.rank(bench)==3)found.add(ForgeAchievement.IMPERIAL)
    if(inventoryChanged){
        if((39..41).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.JEWEL_TOOLS)
        if((42..44).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.SPRING_TOOLS)
        if((45..47).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.RAIL_TOOLS)
        if((39..47).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.JOURNEY_TOOLS)
        if((48..50).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.LAMP_TOOLS)
        if((51..53).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.ORBIT_TOOLS)
        if((54..56).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.CHORD_TOOLS)
        if((57..59).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.PETAL_TOOLS)
        if((48..59).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.MIRACLES)
        if((60..62).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.PACT_TOOLS)
        if((63..65).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.CACHE_TOOLS)
        if((66..68).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.CITY_TOOLS)
        if((69..71).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.MYTH_TOOLS)
        if((60..71).all{"hammer-$it" in ownedSkins})found.add(ForgeAchievement.LAMP_JOURNEY)
    }
    val tower=archive.spire
    if(tower.highest>0)found.add(ForgeAchievement.SPIRE_START)
    if(tower.highest>=5)found.add(ForgeAchievement.SPIRE_GUARD)
    if(tower.cleared(0))found.add(ForgeAchievement.SPIRE_CITY)
    if(tower.cleared(4))found.add(ForgeAchievement.SPIRE_FIFTY)
    if(tower.cleared(9))found.add(ForgeAchievement.SPIRE_CENTURY)
    if(tower.stars==300)found.add(ForgeAchievement.SPIRE_CROWN)
    if(tower.gales>=12)found.add(ForgeAchievement.SPIRE_GALE)
    if(tower.perfect>=25)found.add(ForgeAchievement.SPIRE_RHYTHM)
    if(tower.best>=10)found.add(ForgeAchievement.SPIRE_STREAK)
    if(tower.ranks.all{it==3})found.add(ForgeAchievement.SPIRE_STUDY)
    if(tower.hidden)found.add(ForgeAchievement.SPIRE_SECRET)
    if(archive.swallow!=0)found.add(ForgeAchievement.FIRST_KITE)
    if(archive.volume(10)==16)found.add(ForgeAchievement.MEADOW_BOOK)
    if(archive.windWorks>=1)found.add(ForgeAchievement.KITE_KNOT)
    if(archive.windWorks>=12)found.add(ForgeAchievement.KITE_WORK)
    if((bench.artsUsed ushr HammerArt.LINE.ordinal) and 3==3)found.add(ForgeAchievement.KITE_ART)
    if(game?.kiteBlade==true && game.strikes==3 && game.windMask==WindSeal.ALL)found.add(ForgeAchievement.HIDDEN_KITE)
    if(archive.thunder!=0)found.add(ForgeAchievement.STORM_START)
    if(archive.volume(9)==16)found.add(ForgeAchievement.STORM_ALBUM)
    if(archive.stormWorks>=1)found.add(ForgeAchievement.STORM_SHIP)
    if(archive.stormWorks>=18)found.add(ForgeAchievement.STORM_SMITH)
    if((bench.artsUsed ushr HammerArt.THUNDER.ordinal) and 3==3)found.add(ForgeAchievement.STORM_ART)
    val mine=archive.mine
    if(mine.stars>0)found.add(ForgeAchievement.MINE_GEM)
    if(mine.rack.all{it>=0})found.add(ForgeAchievement.MINE_FAMILY)
    if(mine.complete(MineTrail.PEAK))found.add(ForgeAchievement.MINE_OVER)
    if(MineTrail.entries.all(mine::complete))found.add(ForgeAchievement.MINE_MAP)
    if(mine.ranks.all{it==3})found.add(ForgeAchievement.MINE_FULL)
    if(mine.medals.all{it>0})found.add(ForgeAchievement.MINE_TWELVE)
    if(mine.stars==36)found.add(ForgeAchievement.MINE_STARS)
    if(inventoryChanged && collection.any{it.sample.type==Mineral.ROSE} && collection.any{it.sample.type==Mineral.VERDANT})
        found.add(ForgeAchievement.MINE_HEART)
    val district=archive.market
    if(district.sales>0)found.add(ForgeAchievement.MARKET_FIRST)
    if(district.visits.all{it>0})found.add(ForgeAchievement.MARKET_EIGHT)
    if(district.stars>=24)found.add(ForgeAchievement.MARKET_STAR)
    if(district.stars==72)found.add(ForgeAchievement.MARKET_ALL)
    if(district.high>=25)found.add(ForgeAchievement.MARKET_BID)
    if(district.ranks.all{it==3})found.add(ForgeAchievement.MARKET_GUILD)
    if(district.fullHouse)found.add(ForgeAchievement.MARKET_GUEST)
    if(district.rescued)found.add(ForgeAchievement.MARKET_SECRET)
    if(district.gifts.any{it>=2})found.add(ForgeAchievement.PATRON_COLOR)
    if(3 in district.gifts)found.add(ForgeAchievement.PATRON_PRINT)
    if(district.gifts.all{it==3})found.add(ForgeAchievement.PATRON_FAMILY)
    if(archive.volume(7)==16)found.add(ForgeAchievement.PATRON_EAST)
    if(archive.volume(8)==16)found.add(ForgeAchievement.PATRON_WEST)
    if(cases.records.getOrNull(7)==3 && cases.records.getOrNull(8)==3)found.add(ForgeAchievement.PATRON_CASE)
    if((0..8).all{archive.volume(it)==16})found.add(ForgeAchievement.PATRON_ALL)
    if(game!=null && game.strikes>=6 && game.look.appearance.shape==NightBuyer.CAT.form &&
        game.look.glaze==StarGlaze.DREAMCAT.ordinal && NightBuyer.CAT.fit(game).all{it})found.add(ForgeAchievement.PATRON_SECRET)
    if((bench.artsUsed ushr HammerArt.PACT.ordinal) and 15==15)found.add(ForgeAchievement.LAMP_ART)
    if((20..23).all{HammerArt.entries[it].rank(bench)==3})found.add(ForgeAchievement.PILGRIM_MASTER)
    if(game!=null && game.verse.art==HammerArt.PAINT && game.verse.uses>=3)found.add(ForgeAchievement.LAMP_SECRET)
    if(inventoryChanged && Judge.entries.all{it.hammerId in ownedSkins})found.add(ForgeAchievement.SIX_EMBLEMS)
    if((bench.artsUsed ushr HammerArt.LIGHT.ordinal) and 15==15)found.add(ForgeAchievement.ART_TOUR)
    if((16..19).all{HammerArt.entries[it].rank(bench)==3})found.add(ForgeAchievement.ART_MASTER)
    if(bench.artsUsed and 2047==2047)found.add(ForgeAchievement.ELEVEN)
    if(game!=null && game.verse.uses>0 && game.cores.hammer>=0 && game.cores.hammer/3!=game.verse.id)
        found.add(ForgeAchievement.BORROW)
    if(game!=null && game.verse.art==HammerArt.WEAVE && game.verse.uses>=3)found.add(ForgeAchievement.DREAM)
    if(HammerArt.entries.any{it.rank(bench)==3})found.add(ForgeAchievement.MASTERPIECE)
    if((8..10).all{HammerArt.entries[it].rank(bench)>0})found.add(ForgeAchievement.SKYSMITH)
    if(inventoryChanged && ForgeSkin.catalog.all{it.slot!=SkinSlot.HAMMER || it.variant>=33 || it.price.signum()==0 || it.id in ownedSkins})
        found.add(ForgeAchievement.HAMMERS)
    if(bench.training.any{it>=5})found.add(ForgeAchievement.OLD_FRIEND)
    if(ForgeAchievement.CHORUS !in found && bench.slots.values.any{v->v[0]>=0 && v[1]==v[0]+5 && v[2]==v[0]+10})
        found.add(ForgeAchievement.CHORUS)
    if(4 in bench.ranks)found.add(ForgeAchievement.MASTER_CORE)
    if(bench.trials>0)found.add(ForgeAchievement.WITNESS)
    if(maxOf(bench.record7,bench.record24)>=10)found.add(ForgeAchievement.GRANITE)
    if(minOf(bench.record7,bench.record24)>=15)found.add(ForgeAchievement.TWIN_CROWN)
    if (archive.journal.lifetime>=9) found.add(ForgeAchievement.REQUESTS)
    if (expeditions.bestDay>=12) found.add(ForgeAchievement.PIONEER)
    if (expeditions.upgrades>=20) found.add(ForgeAchievement.PLAN)
    if (guild.ranks.drop(3).chunked(3).any { it.sum()==9 }) found.add(ForgeAchievement.MASTER)
    if (expeditions.bestSeals==4) found.add(ForgeAchievement.FOUR_SEALS)
    if (expeditions.bestLevel>=2) found.add(ForgeAchievement.NORTHERN)
    if (expeditions.endings==7) found.add(ForgeAchievement.HISTORIAN)
    if (inventoryChanged) {
        if (collection.isNotEmpty()) {
            if (collection.count { it.favorite } >= 6) found.add(ForgeAchievement.CABINET)
            found.add(ForgeAchievement.COLLECTOR)
            for (sword in collection) {
                val seals = sword.seals
                if (seals.count == 0) continue
                found.add(ForgeAchievement.SEAL_FIRST)
                if (seals.count == 27) found.add(ForgeAchievement.SEAL_ALBUM)
                if (seals.best(0) >= 0 && seals.best(13) >= 0 && seals.best(26) >= 0)
                    found.add(ForgeAchievement.SEAL_SECRET)
                if (ForgeAchievement.SEAL_MASTER !in found && (0..26).any { seals.best(it) == 12 })
                    found.add(ForgeAchievement.SEAL_MASTER)
                if (ForgeAchievement.SEAL_RAINBOW !in found && (0..26).any { code ->
                    val a = code / 9
                    val b = code / 3 % 3
                    val c = code % 3
                    a != b && a != c && b != c && seals.best(code) >= 0
                }) found.add(ForgeAchievement.SEAL_RAINBOW)
            }
            if (ForgeAchievement.FOUR_FORMS !in found &&
                collection.asSequence().map { it.look.appearance.shape }.distinct().take(4).count() == 4
            ) found.add(ForgeAchievement.FOUR_FORMS)
        }
        if (ownedSkins.any { id -> ForgeSkin.find(id)?.let { it.slot == SkinSlot.HAMMER && it.variant != 0 } == true }) {
            found.add(ForgeAchievement.HAMMER)
        }
    }
    return if (found == achievements) this else copy(achievements = found)
}
