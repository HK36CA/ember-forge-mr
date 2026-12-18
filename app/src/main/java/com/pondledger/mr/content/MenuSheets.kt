package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
private fun Sections(names:List<String>,selected:Int,select:(Int)->Unit){
    KeyRow{
        names.forEachIndexed{i,label->Key(label,Modifier.weight(1f),i==selected){select(i)}}
    }
}

@Composable
internal fun DeviceSheet(s:ForgeSession){
    var section by remember{mutableIntStateOf(0)}
    if(s.rig.visible){
        TrackerPanel(s)
        return
    }
    GuideFocus(when(section){1->"sound";2->"distance";3->"twin";else->"device"})
    SkyPanel{
        Header("设备设置",s.hardwareHint.ifBlank{"更改会立即生效"},s::back)
        val categories=listOf("交互与眼动","声音与特效","空间与距离","持锤方式","体感追踪器")
        KeyRow{
            for(i in listOf(0,3,4,1,2))Key(categories[i],Modifier.weight(1f),i==section){
                if(i==4)s.rig.visible=true else section=i
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(22.dp),verticalAlignment=Alignment.CenterVertically){
            val picture=Modifier.width(205.dp).height(218.dp)
            if(section==3)DojoPicture(picture) else KilnArt(listOf(5,4,1)[section],picture)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
                when(section){
                    0->{
                        StarText("手柄与裸手均可操作",21,lanternGold,true)
                        EyeDeviceReadout(s)
                        KeyRow{
                            Key(if(s.eyeEnabled)"关闭眼动" else if(s.wantsEye)"请求眼动权限" else "启用眼动",Modifier.weight(1f),!s.eyeEnabled,click=s::toggleEye)
                            Key(s.hammerMode.title+" ›",Modifier.weight(1f)){section=3}
                            Key(if(s.haptics)"振动 · 开" else "振动 · 关",Modifier.weight(1f),click=s::toggleHaptics)
                        }
                        StarText(if(s.rig.enabled)"独立追踪已开，点「体感追踪器」检查连接。"
                            else "想用手背或道具锤控制落点？点「体感追踪器」。",16,seaGlass,lines=2)
                    }
                    3->{
                        StarText("上砧后怎样持锤",22,lanternGold,true)
                        KeyRow{
                            HammerMode.entries.forEach{mode->
                                Key(mode.title,Modifier.weight(1f),mode==s.hammerMode){s.chooseHammerMode(mode)}
                            }
                        }
                        StarText(if(s.rig.enabled)when(s.hammerMode){
                            HammerMode.SINGLE->"用主锤侧的追踪器敲击。到「体感追踪器」选择手别、更换主锤或校准。"
                            HammerMode.TWIN->"绑定侧只跟随追踪器。未绑定的一侧可用手柄或裸手。左右手分开，轮流轻敲。"
                            HammerMode.ASSIST->"使用辅助落锤前，请先关闭独立追踪。"
                        }else when(s.hammerMode){
                            HammerMode.SINGLE->"一把锤自动跟手。另一只手先松开，再按住握键或捏合片刻，就能接过锤子。"
                            HammerMode.TWIN->"正式锻造时左右手各持一把锤。把双手分开，轮流轻敲。单手也可敲，触发键和捏合不代挥。"
                            HammerMode.ASSIST->"指向铁砧，扣扳机或捏合，虚拟锤会替你落下。也可以亲手抬锤再轻敲。"
                        },18,warmWhite,lines=3)
                        StarText(if(s.rig.enabled)"切换到「辅助落锤」会关闭独立追踪。"
                            else "想先练双锤，去「听锤道场」选「双燕合鸣」。",16,seaGlass,lines=2)
                    }
                    1->{
                        StarText("调节工坊氛围",23,lanternGold,true)
                        StarText("柔和模式会减少入神期间的闪动，以及远景中的旋转和飘落。",18,lines=3)
                        KeyRow{
                            Key(if(s.sound)"音效 · 开" else "音效 · 关",Modifier.weight(1f),click=s::toggleSound)
                            Key(if(s.music)"配乐 · 开" else "配乐 · 关",Modifier.weight(1f),click=s::toggleMusic)
                        }
                        Key(if(s.reducedEffects)"特效 · 柔和" else "特效 · 炫彩",Modifier.fillMaxWidth(),click=s::toggleEffects)
                    }
                    else->{
                        StarText("当前场景   ·   ${s.vista.title}",22,lanternGold,true)
                        StarText(s.workshop.roomStatus,17,lines=3)
                        KeyRow{
                            Key(s.menuDistanceLabel,Modifier.weight(1f),click=s::cycleMenuDistance)
                            Key("切换场景",Modifier.weight(1f),click=s::vistas)
                        }
                        KeyRow{
                            Key("整坊移到面前",Modifier.weight(1f),click=s::recenter)
                            if(s.workshop.reference!=null)Key("找回房间",Modifier.weight(1f),click=s.workshop::restore)
                        }
                        StarText("点菜单距离可循环调整远近。",16,seaGlass)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RestSheet(s:ForgeSession){
    var group by remember{mutableIntStateOf(0)}
    val g=s.game
    val where=if(g?.tournament==true)"擂台 · 第 ${g.day} 场" else if(g?.airborne==true)"云舟 · 第 ${g.day} 港" else "第 ${g?.day} 日"
    val links=when(group){
        0->listOf(
            KilnLink("继续游戏",click=s::resume),
            if(g?.tournament==true)KilnLink("擂台牌组"){s.details(Page.HAND)} else KilnLink("本局流派"){s.details(Page.PATH)},
            KilnLink("随身匣"){s.kitPanel()},KilnLink("遗物册"){s.details(Page.BOOK)},
            KilnLink("设备设置"){s.details(Page.DEVICES)},KilnLink("操作指南"){s.academy.openAt("pause",index=true)}
        )
        1->listOf(
            KilnLink("匠人生涯"){s.details(Page.CAREER)},KilnLink("旅人来信"){s.letters()},
            KilnLink("工会研习"){s.details(Page.GUILD)},KilnLink("悬赏与器谱"){s.details(Page.JOURNAL)},
            KilnLink("遗物传承"){s.details(Page.INHERIT)},KilnLink("成就册"){s.details(Page.ACHIEVEMENTS)}
        )
        else->listOf(
            KilnLink("锤子商店",click=s::openHammerShop),KilnLink("藏剑架"){s.details(Page.COLLECTION)},
            KilnLink("切换场景",click=s::vistas),KilnLink("布置工坊",click=s::editWorkshop)
        )
    }
    SkyPanel{
        KeyRow{
            SparkMark()
            StarText("炉火暂歇",26,lanternGold,true)
            Box(Modifier.weight(1f)){StarText("$where   ·   已保存至 ${s.activeSlot+1} 号",17,quietBlue)}
            if(group!=0)Key("继续游戏",current=true,click=s::resume)
            Key("回到主页",click=s::home)
        }
        Sections(listOf("当前契约","养成与成就","外观与布置"),group){group=it}
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(22.dp),verticalAlignment=Alignment.CenterVertically){
            KilnArt(listOf(0,2,4)[group],Modifier.width(249.dp).height(220.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(13.dp)){
                StarText(when(group){
                    0->"${g?.contractName.orEmpty()}   ·   余胚 ${g?.blanks}"
                    1->"印章 ${s.account.guild.stamps}   ·   金币 ${compactPoints(s.account.coins)}"
                    else->s.workshop.roomStatus
                },17,seaGlass,true,2)
                DoorGrid(links,if(group==0)0 else -1)
            }
        }
    }
}

@Composable
internal fun KilnGuide(s:ForgeSession){
    LaunchedEffect(Unit){if(!s.academy.open)s.academy.openAt("guide",index=true)}
}

@Composable
internal fun ReplaceSheet(s:ForgeSession){
    val slot=s.activeSlot
    val locked=s.isProtectedSlot(slot) || s.unavailable(slot)
    val empty=s.firstEmpty
    KilnHero(1){
        StarText("存档 ${slot+1}   ·   ${s.badges[slot].title}",18,seaGlass,true)
        StarText(if(locked)"选择其他存档" else "重新签约？",34,lanternGold,true)
        StarText(when{
            s.unavailable(slot)->"${slot+1} 号暂时无法读取。原有数据已保留。"
            locked->"此存档已防覆盖。你可以回到主页继续游戏，也可以进存档页解除保护。"
            else->"会替换 ${slot+1} 号的${s.game?.contractName}进度。金币、藏剑与外观保留。"
        },19,lines=3)
        if(s.startOath.active)StarText("誓约 ${s.startOath.risk} 级  ·  ${s.startOath.summary}"+
            if(s.startOath.has(OathRule.CLEAN))"  ·  不携带传承遗物" else "",16,seaGlass,lines=3)
        if(empty!=null)Key("改用空档 ${empty+1}",Modifier.fillMaxWidth(),true){s.startInEmpty(empty)}
        KeyRow{
            Key("返回",Modifier.weight(1f),empty==null,click=s::back)
            if(!locked)Key("覆盖 ${slot+1} 号",Modifier.weight(1f),click=s::confirmStart)
        }
    }
}
