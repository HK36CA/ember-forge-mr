package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val gold get()=ForgeSwatch.MenuGold.color
private val dark get()=ForgeSwatch.MenuDark.color
private val cream get()=ForgeSwatch.MenuCream.color
private val tabs=listOf("开炉签约","游艺挑战","养成与旅人","收藏与布置")

@Composable
internal fun ChapterArt(n:Int,headline:String,text:String,modifier:Modifier){
    val resources=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,resources){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(resources,R.drawable.career_atlas)?.asImageBitmap()
        }
    }
    Box(modifier.clip(RoundedCornerShape(19.dp)).background(ForgeSwatch.MenuButton.color)){
        Canvas(Modifier.fillMaxSize()){
            val art=sheet ?:return@Canvas
            val w=art.width/2
            val h=art.height/2
            val scale=maxOf(size.width/(w-8),size.height/(h-8))
            val dx=(size.width/scale).toInt().coerceAtLeast(1)
            val dy=(size.height/scale).toInt().coerceAtLeast(1)
            drawImage(art,srcOffset=IntOffset(n%2*w+(w-dx)/2,n/2*h+(h-dy)/2),srcSize=IntSize(dx,dy),
                dstSize=IntSize(size.width.toInt(),size.height.toInt()))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent,dark.copy(alpha=.96f)),startY=size.height*.55f))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal=13.dp,vertical=10.dp)){
            StarText(headline,22,cream,true)
            StarText(text,15,gold,true)
        }
    }
}

private fun nextTask(g:ForgeGame):String=when {
    g.phase in listOf(Phase.WON,Phase.LOST,Phase.FREED)->"本次契约已结束，查看结算。"
    g.pickingCard -> "挑选一张招式牌，准备下一场。"
    g.inHarbor -> "选择航线，为下一港整备。"
    g.council || g.roadPending -> "先做出今天的选择，再回到铁砧。"
    g.phase==Phase.GIFT -> "先选一件赠礼，整局都能用。"
    g.phase==Phase.DUSK -> "今天已收炉，敲钟结算。"
    g.phase==Phase.RELICS -> "挑选遗物，或回到铁砧。"
    g.phase==Phase.DRAGON -> "观察亮起的符文，按顺序回应。"
    g.phase==Phase.FORGE -> if(g.strikes==0)"剑胚已上砧，落下第一锤。" else "已锻 ${g.strikes} 锤，继续锻造或交付。"
    g.airborne || g.tournament -> "从料架选一块矿石，开始新一炉。"
    g.tribute>=g.quota -> "今日贡额已满，可以自由锻造。"
    else -> "今天的贡额还差 ${compactPoints(g.quota-g.tribute)}。去料架挑一块矿石。"
}

@Composable
private fun FrontDoor(s:ForgeSession,choose:()->Unit){
    val first=s.newcomer
    val g=s.game?.takeIf{s.canContinue}
    val slot=s.activeSlot
    val blocked=s.unavailable(slot) || s.isProtectedSlot(slot) && g==null
    val count=SmithCourse.entries.count{it.key in s.academy.earned}
    var shortcuts by remember{mutableStateOf(false)}
    Row(Modifier.fillMaxSize().padding(22.dp),horizontalArrangement=Arrangement.spacedBy(28.dp)){
        Column(Modifier.width(302.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(13.dp)){
            KilnArt(if(first)0 else if(g?.phase==Phase.FORGE)3 else 0,
                Modifier.fillMaxWidth().weight(1f),lesson=first || g?.phase==Phase.FORGE)
            KilnProgress(count,SmithCourse.entries.size)
            Key("小焰学堂     $count / 6     ·     选课 / 试锤",
                Modifier.fillMaxWidth().height(54.dp),click=s.academy::school)
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.SpaceBetween){
            KeyRow{
                SparkMark()
                Box(Modifier.weight(1f)){
                    StarText(when{
                        first->"小焰学堂   /   初次见面"
                        g==null->"工坊已就绪"
                        else->"${g.contractName}  ·  第 ${g.day} "+if(g.airborne)"港" else if(g.tournament)"场" else "天"
                    },18,seaGlass,true)
                }
                HelpButton(s,if(g!=null)tableArticle(g) else "welcome")
            }
            StarText("余烬工坊",43,warmWhite,true)
            StarText(when{
                first->"我是小焰。先用一枚练习胚，\n跟我打一把自己的剑。"
                g!=null->nextTask(g)
                blocked->"当前存档不可用，请选择另一个槽位。"
                s.game!=null->"上次契约已结束。换个存档或签一份新约吧。"
                else->"从三日短约开始，每天按时交够贡额。"
            },20,lines=2)
            StarText(if(first)"五步上手，练习不会消耗存档资源。" else currentAward(s) ?:
                "存档 ${slot+1}  ·  ${s.badges[slot].title}"+if(g!=null)"  ·  余胚 ${g.blanks}" else "  ·  ${compactPoints(s.account.coins)} 金币",
                17,lanternGold,true)
            Key(when{
                first->"开始第一炉"
                g!=null->if(g.phase in listOf(Phase.WON,Phase.FREED))"查看结算" else "继续游戏"
                blocked->"选择存档"
                else->"开启三日短约"
            },Modifier.fillMaxWidth().height(58.dp),true){
                when{first->s.beginLesson();g!=null->s.resume();blocked->choose();else->s.start(3)}
            }
            if(first){
                KeyRow{
                    Key("跳过练习",Modifier.weight(1f)){s.start(3)}
                    Key(if(shortcuts)"收起选项" else "设备与总览",Modifier.weight(1f)){shortcuts=!shortcuts}
                }
                if(shortcuts)KeyRow{
                    Key("设备与眼动",Modifier.weight(1f)){s.details(Page.DEVICES)}
                    Key("工坊总览",Modifier.weight(1f)){s.switchHomeTab(0)}
                }else StarText("扣扳机或用拇指和食指捏合来确认。",16,quietBlue)
            }else{
                KeyRow{
                    Key("新契约",Modifier.weight(1f)){s.switchHomeTab(1)}
                    Key("工坊总览",Modifier.weight(1f)){s.switchHomeTab(0)}
                }
                KeyRow{
                    Key("契约存档",Modifier.weight(1f),click=choose)
                    Key("设备与眼动",Modifier.weight(1f)){s.details(Page.DEVICES)}
                }
            }
        }
    }
}

@Composable
internal fun WorkshopHome(s:ForgeSession){
    val tab=s.homeTab
    var choosing by remember{mutableStateOf(false)}
    if(choosing){
        GuideFocus("saves")
        ContractPicker(s,false){choosing=false}
        return
    }
    if(tab<0){FrontDoor(s){choosing=true};return}
    val a=s.account
    val lessons=remember(a){a.lessons()}
    val gifts=remember(a){a.freeHammers()}
    if(tab==6){GrowthPanel(s,lessons,gifts){s.switchHomeTab(3)};return}
    val available=lessons.count{it.ready}
    val pinned=lessons.firstOrNull{it.key==s.studyTarget}?.progress ?:gifts.firstOrNull{it.key==s.studyTarget}?.progress
    val due=(0..2).count(a.archive.journal::ready)
    val ready=a.readyGoals().size
    val leaf=s.libraryLeaf
    val links=when(tab){
        0->listOf(
            KilnLink(tabs[0],"选规则与难度"){s.switchHomeTab(1)},KilnLink(tabs[1],"独立玩法与考验"){s.switchHomeTab(2)},
            KilnLink(tabs[2],"成长与新能力"){s.switchHomeTab(3)},KilnLink(tabs[3],"作品与沉浸场景"){s.switchHomeTab(4)},
            KilnLink("锤子商店","买锤 · 看家具",s::openHammerShop),KilnLink("设备与帮助","交互与存档"){s.switchHomeTab(5)}
        )
        1->listOf(
            KilnLink("三日短约","入门 · 熟悉选矿和锻造"){s.start(3)},
            KilnLink("七夜巡炉","炉况每天变化"){s.start(7)},
            KilnLink("十二日远征","选路线 · 改造工坊"){s.details(Page.EXPEDITION)},
            KilnLink("24 日长约","期满可续签无尽"){s.start(24)},
            KilnLink("誓约挑战","自选条款 · 最高十五级"){s.details(Page.OATH)},
            KilnLink("百工擂台","牌组与评审"){s.details(Page.GALA)}
        )
        2->if(leaf==0)listOf(
            KilnLink("星渊百层","逐层挑战"){s.details(Page.SPIRE)},
            KilnLink("万灯归途","${a.archive.tales.chapters}/8 章"){s.details(Page.TALES)},
            KilnLink("薪火接力","${a.archive.relay.badges}/14 灵印"){s.details(Page.RELAY)},
            KilnLink("星灯织阵","${a.archive.circuit.stars}/108 星"){s.details(Page.CIRCUIT)},
            KilnLink(if(s.trials.waitingForResume)"续奏星轨" else "星轨试炼","已完成 ${a.archive.completed} 首"){s.tracks()},
            KilnLink("九港云舟","航星 ${a.sky.stars}/54"){s.details(Page.SKY)}
        ) else listOf(
            KilnLink("时轮长旅",if(a.archive.rail.trip!=null)"继续旅程" else "开启旅程"){s.details(Page.RAIL)},
            KilnLink("炉灵接星","${a.spirits.stars}/108 星",s::spirits),
            KilnLink("鲛宫回响","跟着节拍演奏",s::concert),
            KilnLink("五曜刻印","星盘解谜 · ${a.prism.stars}/108 星"){s.details(Page.PRISM)},
            KilnLink("四时宝鉴","已落款 ${a.archive.seasons.count}/32",s::seasonPage),
            KilnLink("五灯许愿","愿笺 ${a.lanterns.count}/12"){s.details(Page.WISHES)}
        )
        3->if(leaf==0)listOf(
            KilnLink("成长手册",if(available>0)"$available 项可领取" else "查看下一步"){s.refreshCalendar();s.switchHomeTab(6)},
            KilnLink("匠人生涯",if(ready>0)"$ready 项可领取" else "印记与出任"){s.details(Page.CAREER)},
            KilnLink("工会研习","技艺 ${a.guild.ranks.sum()}/45 阶"){s.details(Page.GUILD)},
            KilnLink("遗物传承","携带 ${a.selectedRelics.sum()}/5"){s.details(Page.INHERIT)},
            KilnLink("六脉熔炉","遗物 ${a.album.size}/${Relic.entries.size}"){s.details(Page.BOOK)},
            KilnLink("今日悬赏",if(due>0)"可领取 $due 份" else "每日三份委托"){s.journal(0)}
        ) else listOf(
            KilnLink("随身匣","${a.kit.ranks.sum()}/24 阶"){s.kitPanel()},
            KilnLink("五彩镶嵌","${a.archive.jewels.stars}/72 星",s::openJewels),
            KilnLink("十二奇矿","${a.archive.mine.sand} 晶砂"){s.details(Page.MINE)},
            KilnLink("琉光花圃","培育与调香"){s.details(Page.GARDEN)},
            KilnLink("旅人来信","已回信 ${a.archive.letters.count}/32 封"){s.letters()},
            KilnLink("炉灵驿站","${a.spirits.fruit} 星果",s::spirits)
        )
        4->if(leaf==0)listOf(
            KilnLink("藏剑巡展","刻铭 · 布展 · 鉴赏"){s.details(Page.COLLECTION)},
            KilnLink("成就册","${a.achievements.size}/${ForgeAchievement.entries.size} 项"){s.details(Page.ACHIEVEMENTS)},
            KilnLink("天穹藏阁","${a.archive.cases.stars}/${Cabinet.entries.size*3} 星",s::cabinets),
            KilnLink("换场景","透视与沉浸工坊",s::vistas),
            KilnLink("布置工坊","调整工位位置",s::editWorkshop),
            KilnLink("百面夜市","访客与交易"){s.details(Page.MARKET)}
        ) else listOf(
            KilnLink("万象器谱","收集 ${a.archive.discoveries}/${BladeLook.PATTERN_COUNT}"){s.journal(1)},
            KilnLink("星釉工坊","解锁 ${StarGlaze.entries.indices.count(a.archive::unlocked)}/${StarGlaze.entries.size}"){s.journal(2)},
            KilnLink("观澜手册","探索海底",s::seaGuide),
            KilnLink("锤芯改造","锤芯 ${a.bench.ranks.sum()}/60 阶",s::coreShortcut),
            KilnLink("锤子商店","试用 · 装备",s::openHammerShop),
            KilnLink("锤谱","查看锤技与解锁条件"){s.details(Page.ARTS)}
        )
        else->listOf(
            KilnLink("设备与眼动","权限 · 交互 · 声音"){s.details(Page.DEVICES)},
            KilnLink("操作指南","按主题查阅"){s.details(Page.GUIDE)},
            KilnLink("小焰学堂","六堂独立实训",s.academy::school),
            KilnLink("契约存档","管理与防覆盖"){choosing=true},
            KilnLink("工坊定位","把整间工坊移到面前",s::recenter),
            KilnLink("场景切换","当前 · ${s.vista.title}",s::vistas)
        )
    }
    val title=when(tab){0->"工坊总览";5->"设备与帮助";else->tabs[tab-1]}
    val status=when(tab){
        1->"当前存档 ${s.activeSlot+1}  ·  ${s.badges[s.activeSlot].title}"
        3->pinned ?: "${a.guild.stamps} 印章  ·  ${compactPoints(a.coins)} 金币"
        4->"最高剑值  ${compactPoints(s.record)}"
        5->s.hardwareHint
        else->currentAward(s) ?: "${compactPoints(a.coins)} 金币"
    }
    SkyPanel{
        KeyRow{
            GuideSeal(when(tab){0,1->0;2->2;3->3;4->4;else->5},Modifier.size(39.dp))
            Box(Modifier.weight(1f)){StarText(title,28,lanternGold,true)}
            StarText(if(tab in 2..4)"第 ${leaf+1} / 2 页" else "工坊总览",17,seaGlass,true)
            HelpButton(s)
            Key("返回"){s.switchHomeTab(if(tab==0)-1 else 0)}
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(26.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.width(250.dp).height(298.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                val tile=when(tab){0->2;1->0;2->if(leaf==0)1 else 5;3->2;4->if(leaf==0)3 else 4;else->5}
                KilnArt(tile,Modifier.fillMaxWidth().weight(1f))
                StarText(status,16,seaGlass,true,2)
                if(tab==1)KeyRow{
                    Key("换存档",Modifier.weight(1f)){choosing=true}
                    val next=s.firstEmpty
                    if(next!=null && next!=s.activeSlot)Key("空档 ${next+1}",Modifier.weight(1f)){s.switchSlot(next);s.switchHomeTab(1)}
                }
                if(tab in 2..4){
                    val turn=when(tab){
                        2->if(leaf==0)"去演奏与解谜" else "回远行与试炼"
                        3->if(leaf==0)"去工具与伙伴" else "回技艺与研习"
                        else->if(leaf==0)"去器谱与锤技" else "回陈列与场景"
                    }
                    Key(turn,Modifier.fillMaxWidth(),click=s::turnLibrary)
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(14.dp)){
                StarText(when(tab){
                    0->"今天，想在工坊做点什么？"
                    1->"首次推荐三日短约，签约前先看存档。"
                    2->if(leaf==0)"远行与试炼" else "演奏与解谜"
                    3->if(leaf==0)"技艺与研习" else "工具与伙伴"
                    4->if(leaf==0)"陈列与场景" else "器谱与锤技"
                    else->"调整设备，或回到学堂练一课。"
                },19)
                DoorGrid(links,if(tab==1)0 else -1,if(tab==0)listOf(0,2,3,4,1,5) else emptyList())
            }
        }
    }
}
