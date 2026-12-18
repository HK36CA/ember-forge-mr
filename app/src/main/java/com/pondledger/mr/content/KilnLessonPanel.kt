package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*

@Composable
internal fun CourseShelf(s:ForgeSession){
    val book=s.academy
    val next=book.suggested
    val earned=SmithCourse.entries.count{it.key in book.earned}
    val underway=s.lesson?.takeIf{it.step!=KilnStep.FINISHED}
    SkyPanel{
        KeyRow{
            SparkMark()
            Box(Modifier.weight(1f)){StarText("小焰学堂   /   $earned · 6",26,lanternGold,true)}
            Key("听锤道场",click=s::openDojo)
            Key("翻阅指引"){book.openAt("welcome",index=true)}
            Key(if(underway!=null)"回到练习" else "返回"){book.dismiss()}
        }
        KilnProgress(earned,6)
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(24.dp),
            verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.width(259.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                GuidePlate(next?.article ?: "welcome",0,Modifier.fillMaxWidth().weight(1f),lesson=true)
                StarText(if(underway!=null)"切换课程会重开练习。"
                    else if(next!=null)"推荐   ${next.title} · ${next.count} 步" else "已出师，可随时重练。",17,seaGlass,true)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(11.dp)){
                StarText("任选一课。练习不消耗材料和金币。",18)
                DoorGrid(SmithCourse.entries.map { course->
                    val prefix=if(course.key in book.earned)"已学" else "0${course.ordinal+1}"
                    KilnLink("$prefix   ${course.title}",course.goal){s.beginCourse(course)}
                },next?.ordinal ?: -1)
            }
        }
    }
}

@Composable
private fun CourseEnd(s:ForgeSession,practice:FirstKiln,paused:Boolean){
    val course=practice.course
    val next=course.next ?: s.academy.suggested
    val done=SmithCourse.entries.count{it.key in s.academy.earned}
    KilnHero(0,lesson=true){
        StarText(if(paused)"小焰学堂   /   已暂停" else "小焰学堂   /   已学 $done 堂",18,seaGlass,true)
        StarText(if(paused)"炉火还在" else if(done==6)"六课出师" else "${course.title}完成",36,warmWhite,true)
        StarText(if(paused)"当前练习可以继续。退出后，这一课会从头开始，学过的课会保留。" else practice.result,18,lines=3)
        StarText("练习用的剑、金币和遗物都留在学堂。",16,lanternGold,true)
        if(paused)Key("继续练习",Modifier.fillMaxWidth().height(54.dp),true,click=s::resume)
        else if(next!=null)Key("下一课   ·   ${next.title}",Modifier.fillMaxWidth().height(54.dp),true){s.beginCourse(next)}
        else Key(if(s.canContinue)"继续原存档" else "开启三日短约",Modifier.fillMaxWidth().height(54.dp),true){s.leaveLesson(play=true)}
        KeyRow{
            Key("重新练习",Modifier.weight(1f)){s.beginCourse(course)}
            Key("全部课程",Modifier.weight(1f),click=s.academy::school)
            Key("本课指引",Modifier.weight(1f)){s.academy.openAt(course.article)}
        }
        KeyRow{
            if(next!=null && !paused)Key(if(s.canContinue)"继续原存档" else "开启三日短约",Modifier.weight(1.3f)){s.leaveLesson(play=true)}
            Key("返回主页",Modifier.weight(1f)){s.leaveLesson()}
        }
    }
}

private class Teaching(val art:Int,val title:String,val action:String,val feedback:String)

@Composable
internal fun KilnLessonPanel(s:ForgeSession,practice:FirstKiln){
    val g=practice.game
    val step=practice.step
    val course=practice.course
    val pause=s.page==Page.PAUSE && step!=KilnStep.FINISHED
    if(pause || step==KilnStep.FINISHED){
        CourseEnd(s,practice,pause)
        return
    }
    val live=s.eyeEnabled && s.eyeReport.health==EyeHealth.LIVE
    val guide=when(step){
        KilnStep.PICK -> Teaching(1,"拿起一块矿石",
            "指向料架，按住手柄握键，或用拇指与食指捏住。也能点下方矿石。",
            if(live)"看稳矿石，青环合拢后再握住或捏合。" else "第一次推荐磁铁矿，损毁风险低。")
        KilnStep.PLACE -> Teaching(2,"把矿石放上铁砧",
            "保持抓握，移到铁砧上方。松开握键或张开手指。看见红色剑胚就成功了。",
            "手里是${Ore.entries[g.held].title}。放回料架可以重选。")
        KilnStep.STRIKE -> when{
            course==SmithCourse.HEAT && g.isFrenzy -> Teaching(3,"趁保护追一锤",
                "入神期间免损。抬锤，瞄准新的亮点再敲一下。锤面敲中剑身也能完成练习。",
                "学堂中计时暂停。正式锻造时请看砧前倒计时。")
            course==SmithCourse.HEAT -> Teaching(3,"点燃入神时刻",
                "小焰已攒满十格炉火。锤面敲中红胚，看到彩光就进入保护期。",
                "炉火   ${g.charge} / 10    ·    下一锤点燃")
            else -> Teaching(3,when(course){
                SmithCourse.DISPLAY -> "敲出想收藏的器型"
                SmithCourse.SELL -> "给这把剑提价"
                else -> "让剑胚成形"
            },if(s.rig.enabled)"抬起约四厘米，将追踪锤的锤面朝下，在空中轻敲红胚。敲中亮点有精准加成。" else "锤面朝下轻敲红胚，抬起约四厘米再落下。敲中亮点有精准加成。够不到时点「辅助落锤」。",
                when{
                    s.spotLocked -> "已锁定亮点，敲中剑身就能精准命中。"
                    live -> "看稳亮点，等青环合拢后落锤。"
                    else -> "首锤安全。碰到的是锤面，手不必伸到铁砧上。"
                })
        }
        KilnStep.OFFER -> Teaching(4,"交出这件作品",
            "指向贡台扣扳机或捏合，用剑值抵扣贡额。也能点下方「进贡」。",
            "${if(g.temper==Temper.SUN)"金印生效" else if(g.precisionHits>0)"精准命中" else "首锤完成"}   ·   可交 ${compactPoints(g.totalOfferValue)}   /   目标 ${g.quota}")
        KilnStep.BELL -> Teaching(5,"敲钟收炉",
            "贡盘已满，点「敲钟结算」结束今天。正式契约会把部分超额换成金币。",
            "今日进贡  ${compactPoints(g.tribute)} / ${g.quota}   ·   已达标")
        KilnStep.TEMPER -> Teaching(3,"压下赤日金印",
            "小焰已落过第一锤。花 ${g.quenchCost} 格蓄能淬印，剑值立刻增加 ${g.sunBonus}%。",
            "炉火 ${g.charge}/10。之后每锤多三张损伤签。")
        KilnStep.SELL -> Teaching(4,"只收金币",
            "看一眼卖价。点「整剑卖出」，剑会从铁砧消失，贡盘不会增加。",
            "练习钱包 0   ·   本次可得 ${compactPoints(g.sellValue)} 金币")
        KilnStep.EXCHANGE -> Teaching(5,"把剑送到遗物炉",
            "点「换遗物」先看候选。正式锻造时可以返回继续打剑，选定后才会收走作品。",
            "这把剑已成形。兑换只强化本局。")
        KilnStep.CHOOSE -> Teaching(5,"为下一把剑做准备",
            "琉璃龙鳞能降低损毁风险，贡台银印能提高贡值。选一件带走。",
            "这把剑会换成遗物与一份炉砂。")
        KilnStep.DISPLAY -> Teaching(4,"收入藏剑架",
            "点「永久收藏」留住外观与记录。收藏不抵贡额，记得留够交贡的剑胚。",
            "${g.look.formName}   ·   已成形，可以收藏")
        KilnStep.FINISHED -> return
    }
    Column(Modifier.fillMaxSize().padding(23.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
        KeyRow{
            Box(Modifier.weight(1f)){StarText("第 ${course.ordinal+1} 课   ·   ${course.title}     ${practice.position+1} / ${course.count}",23,lanternGold,true)}
            Key("这步怎么做"){s.academy.openAt(practice.article)}
            Key("换课",click=s.academy::school)
            Key("退出练习"){s.leaveLesson()}
        }
        KilnProgress(practice.position,course.count)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(26.dp),verticalAlignment=Alignment.CenterVertically){
            GuidePlate(if(course==SmithCourse.FIRST)practice.article else course.article,
                guide.art,Modifier.size(253.dp),lesson=true)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(13.dp,Alignment.CenterVertically)){
                StarText(guide.title,33,warmWhite,true)
                StarText(guide.action,20,lines=3)
                StarText(guide.feedback,17,seaGlass,true,2)
                val action=Modifier.fillMaxWidth().height(54.dp)
                when(step){
                    KilnStep.PICK->KeyRow{
                        Ore.entries.forEachIndexed{i,ore->
                            Key(ore.title,Modifier.weight(1f).height(54.dp),if(s.selected in 0..2)s.selected==i else i==0){s.grab(i)}
                        }
                    }
                    KilnStep.PLACE->KeyRow{
                        Key("放上铁砧",Modifier.weight(2f).height(54.dp),true,click=s::place)
                        Key("放回料架",Modifier.weight(1f).height(54.dp),click=s::drop)
                    }
                    KilnStep.STRIKE->if(s.rig.enabled)Key("停用追踪器，切回普通锤",action,click=s::disableTrackers)
                        else Key("辅助落锤",action,true){s.action(0)}
                    KilnStep.OFFER->Key("进贡  +${compactPoints(g.totalOfferValue)}",action,true){s.action(1)}
                    KilnStep.BELL->Key("敲钟结算",action,true,click=s::ringPractice)
                    KilnStep.CHOOSE->KeyRow{
                        g.shelf.forEachIndexed{i,id->
                            Key(Relic.entries[id].title,Modifier.weight(1f).height(54.dp),i==0){s.practiceChoice(step,i)}
                        }
                    }
                    KilnStep.TEMPER->Key("淬印   ·   赤日",action,true){s.practiceChoice(step)}
                    KilnStep.SELL->Key("整剑卖出   +${compactPoints(g.sellValue)}",action,true){s.practiceChoice(step)}
                    KilnStep.EXCHANGE->Key("换遗物",action,true){s.practiceChoice(step)}
                    KilnStep.DISPLAY->Key("永久收藏",action,true){s.practiceChoice(step)}
                    KilnStep.FINISHED->Unit
                }
            }
        }
    }
}
