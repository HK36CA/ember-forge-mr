# 余烬工坊 MR

一款以《ForgeTax》的锻造、遗物构筑和巨龙贡契为基础设计的中文单人 MR 游戏。面向 PICO Space Pro 的 PICO OS 6 原生空间运行时，使用 PICO CLI 的 Stage 模板和 Spatial SDK 6.1.9。手机 Android 与 PICO OS 5 头显不在此包的运行范围内。[PICO 设备与系统说明](https://developer.picoxr.com/document/discover/faqs-for-project-swan-and-pico-os-6/)

## 安装与开局

将签名 APK 侧载到头显，打开应用库中的「余烬工坊 MR」。也可在开启开发者模式、允许 USB 调试后，在 APK 所在目录运行以下命令。

```powershell
pico-cli app install ".\EmberForgeMR-2.0.0-arm64.apk" --replace
```

2.0.0 可以直接覆盖安装到 1.3.0 上。原有的三个存档、金币、收藏和已购外观继续可用。更早的 RC4 单契约会迁入第一个存档，房间锚点和输入设置继续有效。RC1 单独移过的工作台、料盒及读数板保留原来的自定义摆位，新增的贡台和遗物台从旧工作台向两侧展开。首次打开可先选「布置工坊」，使用初始摆法则可直接签「三日短约」。主菜单、暂停和选开炉赠礼的界面默认显示在面前 56 厘米。「设备与定位」中可以在 45、56 和 72 厘米间切换。点主页「启用眼动」，同意系统授权后，依次看设备页左、中、右三个点。白点随真实目光移动。设备页可区分未授权、未收到样本和头显当前不提供数据。手柄和裸手都可通过指向完成整局。

RC3 把游戏中的注视判定半径扩大一倍。看矿料时，视线距矿心 17.2 厘米以内即可进入候选，相邻矿料的范围重合时优先选择中心更接近视线方向的可见矿料。看剑上判定点时，视线在剑面上的交点距靶心 4.8 厘米以内，青色锁定环就开始合拢。RC4 将锁定从 175 毫秒缩短至约 88 毫秒，选料仍为 220 毫秒。随后仍需用锤面敲中剑身，才能吃到这次注视的精准加成。

## 2.0.0 七夜巡炉

从 [GitHub Release](https://github.com/HK36CA/ember-forge-mr/releases/tag/v2.0.0) 下载 ARM64 安装包与校验文件。2.0.0 沿用 1.3.0 的包名和签名，升级时请直接覆盖安装，保留应用数据。

- **三种契约**　新手可选三日短约。七夜巡炉每日更换炉况，依次经历星落、灯市、炉风、回响、使节、月蚀和极光。二十四日长约从第四天开始轮换炉况，期满后可以续签无尽。
- **炉前决策**　每天第一块矿石上砧前，可以把普通单改为加急单，查看新的矿种、品级、精准要求和三倍酬金。每把剑都能选平锻、文火或烈火，连续精准会提高大成功机会，每三连额外蓄能。
- **淬印与入神**　保留十格蓄能，下一锤可开启入神。也可在首锤后提前花费蓄能，潮汐护印能抵挡一次损伤或损毁，赤日金印立即提升剑值并增加损伤风险。每把剑只能淬印一次。
- **遗物与幽商**　共 17 种遗物、5 组共鸣。赠礼和遗物架共享一次每日重选。幽商收购品级达到 +3 的剑，玩家可选一类签，主推项给五张，其他项给三张。
- **工会与龙印**　按日完贡和交付加急单各得一枚印章，解开全部龙印再得三枚。三门技艺由三个存档共享，下次新签契约时生效。七夜与长约均可挑战守印巨龙，最后三印各要回应两枚符文。全游戏共有 24 项成就，其中 6 项隐藏。
- **工坊与鉴赏**　重建拱顶炉厅、壁炉、窗景、六个工位、三种矿簇、铁砧、九款锤子、四类剑型与四种纹章。商店可以实景预览锤子和整套家具。藏剑架可置顶六把，选择「上砧鉴赏」可旋转与定格。在鉴赏和实景预览时，支持隐藏面板 12 秒录制特写。
- **声音与显示**　两首原创循环配乐随入神和龙印挑战切换。炉火与 28 个动作音效随工位变化。设备页可以分别控制配乐、音效、手柄振动，并切换炫彩和柔和特效。

旧版本玩法记录中的数值以游戏内当日账板为准。日常超贡分成为 70%，极光日为 85%，「商路通达」共鸣额外增加五个百分点。灯市卖剑另有 25% 加价。整剑出售仍然不会计入贡盘。

## 1.3.0 炉火、工位套装与成就

- 矿石放上铁砧后先形成烧红的剑胚。钢坯的热纹从暗红侧壁过渡到橙黄芯部，表面的细碎氧化皮仍能辨认。第一锤显出剑型，随后逐锤显出剑槽、装具和剑的独立配色。砧面扩大到约 56.6 × 28.1 厘米，近手和射线投料都跟随新砧面。锤面仍须接触在制品。台前的「狂热入神」字牌宽 36.5 厘米、高 8.3 厘米，朝玩家上仰，留出观察剑身的视线。
- 免费「炉匠原装」让料架、锻造台和藏剑架共用橡木、黄铜与铁灰色。付费「翠羽珐琅」使用描金扇面和束腰弯木支架，「青金星仪」使用八芒罗盘和银色三角支架。打开「锤子皮肤商店」，点「看家具外观」，可以单独换一件，也可一次装备同款六件工位。整套购买只收取未拥有部件的合计价格，操作前可见总额。
- 沉浸炉厅里，两盏吊灯从两侧打亮工作区，靠炉火的一侧偏暖，另一侧偏冷。第三盏光源从炉口照亮周围的砌石。切回 MR 透视会同时关闭这三盏灯。
- 主菜单或暂停页的「成就册」记录十项工坊成就和三项隐藏成就。隐藏页先给线索，达成后揭晓名称和做法。成就由三个存档共享。旧档中能够从契约或收藏还原的解锁条件会自动补记。
- 启用眼动后，朝矿石或剑上靶点看会显示相应提示，移开目光后游戏视野恢复干净。「设备与定位」仍能用白点检查实际眼动。用目光选料后，以手柄握键或裸手捏合取矿。眼动锁住剑面靶点后，仍要挥动手里的锤子敲到剑身。
- 遗物由八种增至十三种。「凝光镜」每层缩短 15% 注视锁定时间，「星孔尺」每层扩大 12% 眼动识别半径。「观火瞳」在目光锁靶后亲手敲中剑身时，每层多充一格入神。「淬火盐」每层让损伤锤多保住原剑值的 5%，「回音砧钉」在一把剑的第三锤为每层多充一格。这五种遗物各可叠三层。

## 1.2.1 上砧与锤子商店

- 放矿后，砧上和读数板都显示同一种未成形的剑胚。第一记有效落锤打出这把剑独有的轮廓并揭晓剑名。第二到第六锤依次开刃、压出剑槽、显出纹饰、装柄并完成配色。判定点跟随当前钢面的形状。重新打开存档会接着上次的成形阶段锻打。
- 第一锤后即可把剑收入藏剑架，架上陈列完整外观。尚未落锤的剑胚也可按当前价值进贡、出售或换取遗物。
- 主菜单点「锤子皮肤商店」可直接挑选锤型和材质。锻造途中也可从读数板或暂停菜单进入。买下的皮肤由各存档共享。

## 1.2 工坊、收藏与账房

- **每剑单独配色。** 四种剑型可搭配四类饰纹。曜金、赤焰、碧潮、霆蓝、绯霞、翡翠、紫电与熔橙八个色系各有独立变体。刃身、握柄、金属饰边与发光镶嵌各自生成色调，收藏和读档会还原该剑的外观。「藏剑架」每页陈列六把，可以选中和翻页。
- **四种处置。** 进贡会累计当日贡值，敲钟时超出额度的部分按 70% 向下取整计入账房。选择全额出售会直接取得当前剑值对应的金币。遗物炉可收剑换遗物，也可以将剑永久收藏。每把剑只能处置一次。
- **装扮。** 锤子和工位的外观使用三个存档共享的金币购买。横头锻锤、球头锤和双面方锤各有原钢铜、翠鳞珐琅、青金嵌银三款外观，商品页列出了对应的精准收益、升值或抽签效果。锻造台、矿料架、贡台、遗物炉、读数板和藏剑架也能分别换装。在「设备与定位」可切换石砌炉厅和 MR 透视。
- **存档传承。** 在主菜单选择目标存档，打开「遗物传承」，从一个已有存档实际持有的遗物中选至多五层。回到目标存档签订新契约后生效。已在进行的契约沿用原有遗物。
- **长约与连击。** 从第七天开始，二十四日长约的贡额逐渐提高，第二十四天需缴 2,800 万。剑价、贡额和金币按任意精度整数保存。有效锤击最短间隔为 90 毫秒，须重新扬锤并用锤面接触剑身。

## 把工坊摆进房间

- **抓把手。** 锻造台、矿料架、贡台、遗物台和读数板各有自己的把手。主锻造台面为 98 × 56 厘米，三格料架为 64 × 34 厘米，贡台为 48 × 38 厘米，遗物台为 54 × 46 厘米。用手柄握键或裸手捏住，移动、转腕、松开。远处可对准把手抓取。改变料盒位置时，矿石和它们的选中框一起移动。
- **贴实桌。** 四个实体工位都有各自的落地支架。将其中一个移到真实桌面或柜面上方，再点「贴到实桌」，贴合成功后会收起该工位支架。也可在布置面板手动切换支架和桌放。头显须已识别出能承托家具的桌面或柜面。扫描暂不可用时，可用「微调」设定高度、前后、左右和朝向。
- **保存。** 「保存」记住家具之间的摆法。「保存并固定到房间」另外请求房间锚点，下次启动尝试找回真实位置。当前房间未识别时仍可玩，回到原处可在设备页点「找回房间」。在一次布置中可撤销，点「取消」会回到上次保存的布局。
- **找回面板。** 同时握紧两个手柄的握键，或双手同时捏合，保持 1.5 秒，可在面前呼出布置面板。在布局页可把单件家具带到面前，设备页也可把整间工坊移到面前。

## 一把剑怎么玩

1. **取料。** 指向矿石，或启用眼动后直接看向矿石。专用青色分段环从亮起到合拢表示目光已锁定。握住手柄握键或裸手捏合，移到锻造台的铁砧上方松开。坐得较远时，也可以在板上选择「取料」「放上铁砧」。
2. **落锤。** 剑胚上砧后，握柄随手柄或手掌移动，转腕会带动锤头。抬起一小段再落锤，让正面的银色锤面敲到剑身。锤面敲中光环，或用眼动看稳光环后敲中剑身，都能得到精准加成。精准锤将损毁签的相对权重减半，成功或大成功时结算剑值再乘 1.25，入神前另加一格蓄能。每次有效落锤会更新光环位置。需要坐在较远处时，可在设备页主动开启「辅助落锤」，再用扳机、捏合或板上按钮让辅助锤挥下。
3. **收手。** 到有铁栏龙眼窗的贡台可以把剑值存入当日贡盘。三格陈列柜前的遗物炉收下一把剑，换取贯穿本次契约的遗物。每件遗物都写明效果。幽商到访时，可用 +3 或以上的剑换取永久影响本局概率的签券。
4. **敲钟。** 每天有三枚剑胚。日末核算当日贡值，三次欠贡会失去契约。长约持续二十四日，完成后可续签无尽，或用自己锻出的最高价值挑战守印巨龙。

三种矿会改变同一套锻造规则。磁铁矿更稳，星银矿提高起价，龙晶矿同时增加大成功和碎裂的机会。同一把剑蓄满十格后，下一锤进入狂热。基础持续 4 秒，有对应遗物可延长。点燃狂热的那一锤会在砧脚激起一道向外扩开的火弧和短火星，伴随金属起音。使用手柄时，持锤一侧还有一次更有分量的振动。砧边和账板同时亮起「狂热入神」，字面沿高饱和色相环变色，同色辉光从深色轮廓向外散开。一束窄彩光穿过字面，倒计时在最后两秒随节拍跳动，剑身也会变色。最后两秒能听到六声逐渐加紧的短音，字牌同步跳动，砧边火带在末段向内收束。在倒计时内，损伤和损毁概率都为零，仍可能抽到维持、成功或大成功。倒计时结束后恢复普通赔率。

持锤后，把锤面抬到剑面上方约五厘米或更高再下落。另一侧手柄握住握键，或另一只裸手持续捏合约半秒，即可换手。普通锤与精准锤的火花有不同颜色，火花从实际敲中的位置迸出。

每天有一份可选委托。看读数板上的指定矿种、品级或单剑精准锤次数，把符合条件的剑放进贡盘，当日就能额外得一次贡值。转动头部或改变料盒位置时，耳机里锤声、取料声与敲钟的位置感也会随之变化。

## 改编依据

五类结果、单剑入神、以剑换遗物、贡钟、二十四日契约和幽商签券均参考原作资料。早期实玩资料描述必须预热。开发者十一月更新取消了这一步，本版也允许剑坯上砧后直接锻造。三日短约、矿石差异、锤面精准判定、遗物的数值与组合、终章破印玩法均为本作的房间尺度 MR 改编。场景模型、矿石纹理、界面、封面和音效为本项目制作的资源。[Steam 商店](https://store.steampowered.com/app/5245810/ForgeTax/) · [开发者更新与平衡说明](https://steamcommunity.com/app/5245810/allnews/) · [玩家实玩记录](https://vgtip.3loumao.org/article/forgetax-kuai-su-shang-shou-zhi-nan.html)

RC2 的工位地标、锤击反馈与蓄能读数参考了官方逐帧实录。原作的基础狂热防碎，仍可损伤。本版按玩家反馈，在整段狂热中也免除损伤。[官方锻打实录](https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/5245810/extras/2b4d792f6f7ecc29df69ab0634fc4bb8.mp4) · [遗物柜实录](https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/5245810/extras/57f26ebd25e178d3e2e93824d4821d18.mp4) · [11 月 12 日官方更新](https://store.steampowered.com/news/app/5245810/view/670633736808694118) · [基础狂热机制](https://www.forgetax.tools/guides/frenzy)

## 工程

`app/src/main/java/com/pondledger/mr` 包含可重放的游戏规则、保存逻辑、SpatialUI 读数板、场景与追踪输入。纹理在 `app/src/main/assets/forge`，本地音效在 `app/src/main/res/raw`。已配置 Android SDK 35 和 PICO Spatial 工具链的本机可在工程根目录运行 `.\gradlew.bat assembleDebug` 生成开发安装包。

<details>
<summary>游戏材质与生成提示</summary>

工坊使用十八张 GPT Image 生成的基础色纹理。1.3 另为热坯制作了独立的温度与氧化纹贴图，同时驱动钢面底色和自发光。1.2 新增翠鳞珐琅、青金嵌银、花纹钢和石砌炉墙。RC3 新增橡木、山核桃木、黄铜、铜、打磨钢、发黑铁、皮革、酒红色毛毡、耐火砖和青绿色搪瓷，搭配原有的锤纹铁与三种矿石。金属度和粗糙度按表面单独设置。沿板长的木纹、顺锤柄展开的纹理和顺剑身延展的磨纹使用各自的 UV。锤面、剑身和黄铜镶边各有不同的反光，炉内耐火砖与贡盘毡衬呈哑光。

**锻铁面**

> Generate one square, edge-to-edge, seamless tileable BASE COLOR / ALBEDO texture for a tabletop video game asset. A close orthographic scan of a single continuous sheet of aged blue-grey hand-forged iron with subtle variations of gunmetal charcoal, scattered tiny silvery hammer dimples, restrained local copper-brown oxidation and polished rubbed areas. Scale feels like 20 cm of work surface. Medium grey overall (clearly visible), low-frequency variation and tactile detail, no busy high contrast. Even neutral diffuse scanner illumination, no directional lighting, no shiny hotspots, no cast shadow. Absolutely no objects, borders, ornament, holes, lettering, text, grid or atlas divisions. The entire frame is the raw flat material, all edges continue naturally. Physically plausible, artisanal dark-fantasy foundry.

**矿石纹理图集**

> Create a game production material texture sheet, a wide 3:1 landscape image split at exactly one-third and two-thirds into THREE equal square edge-to-edge mineral albedo tiles (triptych, perfectly straight abutting vertical divisions). No outlines or gaps. Camera top-down flat macro material scan, even diffuse light. Left third: raw magnetite, charcoal charcoal-blue crystalline ironstone, silver metallic flecks, granular magnetite crystals and granular grey mineral veins. Center third: a luminous grey silver-bearing rock, pale silver-white native metal veins in cool teal schist, large diagonal wandering vein, clear value contrast. Right third: dragon crystal, deep wine red volcanic matrix with vivid vermilion to honey amber angular quartz veins and red crystal facets, visibly different from silver. Each is a continuous natural surface across its entire tile, not an isolated object. Realistic, crafted, tactile, suitable for wrapping on low-poly mineral pickup items in an MR tabletop game. No text, objects, background, ambient light gradient, bloom, reflections, frames, engraving, film effects, gaps.

</details>
