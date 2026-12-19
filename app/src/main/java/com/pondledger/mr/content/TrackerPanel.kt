package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlin.math.roundToInt

private val RigStep.topic get()=when(this){
    RigStep.CONNECT->"tracker"
    RigStep.MOUNT->"tracker_mount"
    RigStep.ALIGN->"tracker_aim"
    RigStep.OFFSET->"tracker_offset"
    RigStep.TRY->"tracker_try"
}
private val RigStep.title get()=when(this){
    RigStep.CONNECT->"连接并分配"
    RigStep.MOUNT->"安装方式"
    RigStep.ALIGN->"校准朝向"
    RigStep.OFFSET->"调整落点"
    RigStep.TRY->"试锤三次"
}
private fun sideName(side:Int)=if(side==0)"左手" else "右手"

@Composable
internal fun TrackerPanel(s:ForgeSession){
    val rig=s.rig
    val step=rig.step
    val side=rig.side
    val setup=rig.profile(side)
    val first=step==RigStep.CONNECT
    val hand=sideName(side)
    val active=rig.live(side)
    val heading=if(!rig.enabled)"未开启" else if(first)"${rig.cards.count{it.live}} / ${rig.count} 颗已定位" else "$hand  ·  "+when{
        !rig.bound(side)->"未分配"
        !active->"等待追踪"
        setup.mount==TrackerMount.HEAD->"锤头安装"
        else->"手部佩戴"
    }
    GuideFocus(if(step==RigStep.OFFSET && rig.atR2)"tracker_r2" else step.topic)
    SkyPanel{
        Header("体感追踪器","${step.ordinal+1} / 5   ${step.title}    ·    $heading",rig::leave)
        KilnProgress(step.ordinal,RigStep.entries.size)
        // Keep the previous/next controls outside the scrollable text at all font scales.
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(24.dp),
            verticalAlignment=Alignment.CenterVertically){
            key(step,side){
                when(step){
                    RigStep.CONNECT->Connection(s)
                    RigStep.MOUNT->MountOptions(s,setup)
                    RigStep.ALIGN->AlignmentStep(rig,setup)
                    RigStep.OFFSET->OffsetStep(rig,setup)
                    RigStep.TRY->TrialStep(rig)
                }
            }
        }
        KeyRow{
            if(!rig.enabled){
                Key("连接单颗",Modifier.weight(1f),true){s.connectTrackers(1)}
                Key("连接两颗",Modifier.weight(1f)){s.connectTrackers(2)}
            }else{
                if(first)Key("关闭追踪",click=s::disableTrackers)
                else Key("上一步"){rig.go(RigStep.entries[step.ordinal-1])}
                val tip=when{
                    first && rig.identifying->"轻按一次${hand}追踪器上的按键。"
                    !first && !active->"将追踪器移回头显视野，确保没有遮挡。"
                    rig.notice.isNotBlank()->rig.notice
                    first && !rig.bound(side)->"先选手别，再点设备或按键识别。"
                    first->"已分给$hand。更换安装位置请重新校准。"
                    step==RigStep.MOUNT->"调好一侧后，回第一步配置另一侧。"
                    step==RigStep.ALIGN->"校准期间不计落锤。"
                    step==RigStep.OFFSET && rig.canUndoR2->"退出设置前，可撤回到使用 R2 前的三轴偏移。"
                    step==RigStep.OFFSET->"点「三轴归零」清除偏移，保留朝向。"
                    else->"试锤不损耗材料，也不计入道场成绩。"
                }
                Box(Modifier.weight(1f)){StarText(tip,16,seaGlass,lines=2)}
                if(first && setup.ready && rig.bound(side)){
                    Key("试锤",enabled=active){rig.go(RigStep.TRY)}
                }
                if(step==RigStep.TRY){
                    Key("完成",current=true,click=rig::leave)
                }else{
                    val next=RigStep.entries[step.ordinal+1]
                    val ready=when(step){
                        RigStep.ALIGN->setup.ready && !rig.aligning && active
                        RigStep.OFFSET->setup.ready && active
                        else->rig.bound(side)
                    }
                    Key(next.title+" ›",current=ready,enabled=ready){rig.go(next)}
                }
            }
        }
    }
}

@Composable
private fun RowScope.TrackerControls(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}

@Composable
private fun RowScope.Connection(s:ForgeSession){
    val rig=s.rig
    if(!rig.enabled){
        TrackerArt(TrackerMount.HEAD,Modifier.width(246.dp).fillMaxHeight())
        TrackerControls{
            StarText("把追踪器戴在手上，或装在道具锤上",21,lanternGold,true,2)
            StarText("先在系统里切换到独立追踪。全身动捕会暂停。菜单和取料仍用手柄或裸手。",17,warmWhite,lines=3)
            StarText("建议开启 MR 透视，清空挥动区域。只用轻质软锤，固定牢靠后在空中轻敲，不碰真实桌面。",17,seaGlass,lines=3)
            StarText("一颗就能开练，双锤也可配合另一只手。",16,quietBlue,lines=2)
        }
        return
    }
    Column(Modifier.width(262.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        StarText("独立追踪已开",21,lanternGold,true)
        StarText(rig.status.ifBlank{"等待追踪器响应"},17,seaGlass,lines=3)
        KeyRow{
            for(n in 1..2){
                val selected=rig.count==n
                val label=(if(selected)"重连" else "连接")+(if(n==1)"单颗" else "两颗")
                Key(label,Modifier.weight(1f),selected){s.connectTrackers(n)}
            }
        }
        StarText("切换设备或安装位置后请重新校准。",16,quietBlue,lines=2)
    }
    TrackerControls{
        KeyRow{
            for(i in 0..1){
                val label=when{
                    !rig.bound(i)->"未分配"
                    !rig.live(i)->"待追踪"
                    i==rig.primary->"主锤"
                    else->"已绑定"
                }
                Key("${sideName(i)} · $label",Modifier.weight(1f),rig.side==i){rig.select(i)}
            }
        }
        if(rig.cards.isEmpty())StarText("在系统中配对后回到工坊。把追踪器放在头显看得到的位置。",17,quietBlue,lines=3)
        else rig.cards.take(2).forEachIndexed{i,card->
            val state=when{
                !card.connected->"已断开"
                !card.live->"等待定位"
                else->"追踪中"
            }
            val power=card.battery?.takeIf{it.isFinite() && it in 0f..1f}?.let{
                (if(it<=.1f)"低电 " else "")+"${(it*100).roundToInt()}%"
            } ?: "电量未知"
            val label=if(card.side in 0..1)sideName(card.side) else "未分配"
            Key("设备 ${i+1}   ·   $label   ·   $state   ·   $power",Modifier.fillMaxWidth(),
                card.side==rig.side,card.connected){rig.bind(card.id)}
        }
        KeyRow{
            Key(if(rig.identifying)"取消识别" else "按键识别",Modifier.weight(1f),
                rig.identifying,rig.identifying || rig.cards.any{it.connected},click=rig::identify)
            Key("解除绑定",Modifier.weight(1f),enabled=rig.bound(rig.side),click=rig::unbind)
        }
    }
}

@Composable
private fun RowScope.MountOptions(s:ForgeSession,p:HammerCalibration){
    val rig=s.rig
    val head=p.mount==TrackerMount.HEAD
    val primary=rig.primary==rig.side
    TrackerArt(p.mount,Modifier.width(230.dp).fillMaxHeight())
    TrackerControls{
        KeyRow{
            Key("手部佩戴",Modifier.weight(1f),!head){rig.mount(TrackerMount.HAND)}
            Key("锤头安装",Modifier.weight(1f),head){rig.mount(TrackerMount.HEAD)}
        }
        StarText(if(head)"固定在轻质软锤上。追踪器中心默认是落点，可在第 4 步调到锤面。"
            else "绑在手背或手腕，像握锤一样抬手。转动手腕会带动锤头，不必捏合。",17,warmWhite,lines=3)
        if(head)KeyRow{
            for(mode in HammerVisibility.entries){
                val title=when(mode){
                    HammerVisibility.FULL->"完整"
                    HammerVisibility.GHOST->"半透明"
                    HammerVisibility.FACE->"仅锤面"
                }
                Key(title,Modifier.weight(1f),mode==p.visibility){rig.display(mode)}
            }
        }
        KeyRow{
            Key("单手持锤",Modifier.weight(1f),s.hammerMode==HammerMode.SINGLE){s.chooseHammerMode(HammerMode.SINGLE)}
            Key("双手持锤",Modifier.weight(1f),s.hammerMode==HammerMode.TWIN){s.chooseHammerMode(HammerMode.TWIN)}
            Key(if(primary)"已是主锤" else "设为主锤",Modifier.weight(1f),primary,click=rig::prefer)
        }
        StarText(if(s.twinHammers)"双锤可混用追踪器与另一侧的手柄或裸手。"
            else "单锤使用${sideName(rig.primary)}的追踪器。",16,quietBlue,lines=2)
    }
}

@Composable
private fun RowScope.AlignmentStep(rig:TrackerRig,p:HammerCalibration){
    val progress=if(rig.aligning)rig.progress.coerceIn(0f,1f) else if(p.ready)1f else 0f
    Box(Modifier.width(230.dp).height(226.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.size(205.dp)){
            val radius=size.minDimension*.47f
            val stroke=Stroke(5.dp.toPx(),cap=StrokeCap.Round)
            drawCircle(quietBlue.copy(.18f),radius,style=stroke)
            if(progress>0f)drawArc(seaGlass,-90f,360f*progress,false,
                center-Offset(radius,radius),Size(2*radius,2*radius),style=stroke)
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            StarText(if(p.ready && !rig.aligning)"已校准" else "${(progress*100).roundToInt()}%",32,seaGlass,true)
            StarText(if(rig.aligning)"稳住朝向" else sideName(rig.side),17,quietBlue)
        }
    }
    TrackerControls{
        StarText("让锤面朝下，锤柄指向自己",22,lanternGold,true)
        StarText(if(p.mount==TrackerMount.HAND)
            "面向铁砧，像握住参考锤那样摆好手。手背上的追踪器要露在外面。"
            else "面向铁砧，将软锤摆成参考锤的方向。让追踪器露在外面，手臂自然放松。",
            17,warmWhite,lines=3)
        StarText("点开始后保持约 1 秒。这里只记录朝向，不用碰到铁砧。",17,quietBlue,lines=2)
        val label=when{
            rig.aligning->"保持稳定…"
            p.ready->"重新校准"
            else->"开始校准"
        }
        Key(label,Modifier.fillMaxWidth(),!p.ready && !rig.aligning,!rig.aligning && rig.live(rig.side),rig::align)
    }
}

@Composable
private fun RowScope.OffsetStep(rig:TrackerRig,p:HammerCalibration){
    var step by remember{mutableIntStateOf(5)}
    Column(Modifier.width(279.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        StarText("对准虚拟靶心",21,lanternGold,true)
        StarText(if(p.mount==TrackerMount.HEAD)
            "保持校准姿势，调到真实锤面。顶装 R2 打印锤可从 Y −114 mm 起调，X、Z 归零。"
            else "保持校准时的握锤姿势。调整虚拟锤柄相对手背的位置。",17,warmWhite,lines=3)
        if(p.mount==TrackerMount.HEAD)KeyRow{
            Key("R2 预设",Modifier.weight(1f),current=rig.atR2,enabled=!rig.atR2,click=rig::applyR2)
            Key("撤回 R2",Modifier.weight(1f),enabled=rig.canUndoR2,click=rig::undoR2)
        }
        StarText("每次移动 $step 毫米",16,seaGlass,true)
        KeyRow{
            for(mm in listOf(1,5,10))Key(mm.toString(),Modifier.weight(1f),mm==step){step=mm}
        }
    }
    TrackerControls{
        val v=p.offset
        for(axis in 0..2){
            val value=when(axis){0->v.x;1->v.y;else->v.z}
            val mm=(value*1000f).roundToInt()
            val number=if(mm>0)"+$mm" else mm.toString()
            val less=when(axis){0->"左移";1->"下移";else->"远离"}
            val more=when(axis){0->"右移";1->"上移";else->"靠近"}
            KeyRow{
                Key("−  $less",Modifier.weight(1f)){rig.move(axis,-step)}
                Box(Modifier.width(134.dp),contentAlignment=Alignment.Center){
                    StarText("${"XYZ"[axis]}   $number mm",17,if(mm==0)warmWhite else seaGlass,true)
                }
                Key("+  $more",Modifier.weight(1f)){rig.move(axis,step)}
            }
        }
        Key("三轴归零",Modifier.fillMaxWidth(),enabled=v.x!=0f || v.y!=0f || v.z!=0f,click=rig::zero)
    }
}

@Composable
private fun RowScope.TrialStep(rig:TrackerRig){
    val shots=rig.shots
    val complete=shots.size==3
    val report=remember(shots){DojoRun(DojoCourse.FREE,DojoSetup(),hits=shots.size,tail=shots)}
    ImpactDial(report,Modifier.width(242.dp).fillMaxHeight())
    TrackerControls{
        val heading=if(complete)"平均偏差  ${shots.sumOf{it.range}/3} mm" else "轻敲靶心    ${shots.size} / 3"
        StarText(heading,22,lanternGold,true)
        StarText(if(complete)rig.trialAdvice()
            else "先抬锤，再朝虚拟剑面轻敲。白圈标出最近一锤。",17,if(complete)seaGlass else quietBlue,lines=2)
        repeat(3){i->
            val hit=shots.getOrNull(i)
            KeyRow{
                StarText("第 ${i+1} 锤",17,quietBlue)
                Box(Modifier.weight(1f)){
                    StarText(hit?.offset() ?: "待落锤",17,if(hit==null)quietBlue else warmWhite)
                }
                if(hit!=null)StarText("${hit.range} mm",17,if(hit.center)lanternGold else seaGlass,true)
            }
        }
        KeyRow{
            Key("重新试锤",Modifier.weight(1f),enabled=shots.isNotEmpty(),click=rig::retry)
            Key("配置另一侧",Modifier.weight(1f)){
                rig.go(RigStep.CONNECT)
                rig.select(1-rig.side)
            }
        }
    }
}

/** A labelled-in-context diagram for the device sheet and handbook. The cyan rings locate the puck. */
@Composable
internal fun TrackerArt(mount:TrackerMount,modifier:Modifier){
    val head=mount==TrackerMount.HEAD
    val ink=ForgeSwatch.FrenzyInk.color
    val leather=ForgeSwatch.MenuButton.color
    val copper=ForgeSwatch.MenuCopper.color
    val grip=ForgeSwatch.FrenzyRail.color
    val trim=lanternGold
    val light=seaGlass
    val diagram=if(head)"轻质软锤，青环标出固定在锤头的追踪器" else "手背佩戴，青环标出绑带上的追踪器"
    Canvas(modifier.semantics{contentDescription=diagram}){
        val factor=minOf(size.width/236f,size.height/212f)
        if(factor<=0f)return@Canvas
        val middle=center
        withTransform({
            translate(middle.x-118f*factor,middle.y-106f*factor)
            scale(factor,factor,Offset.Zero)
        }){
            fun rounded(x:Float,y:Float,w:Float,h:Float,r:Float,c:Color){
                drawRoundRect(c,Offset(x,y),Size(w,h),CornerRadius(r,r))
            }
            fun line(ax:Float,ay:Float,bx:Float,by:Float,w:Float,c:Color){
                drawLine(c,Offset(ax,ay),Offset(bx,by),w,StrokeCap.Round)
            }
            val anchor=if(head)Offset(109f,56f) else Offset(121f,127f)
            drawCircle(Brush.radialGradient(listOf(light.copy(.16f),Color.Transparent),anchor,91f),91f,anchor)
            if(head){
                // Padded head, chamfered end caps and a leather-wrapped handle.
                rounded(95f,66f,28f,135f,8f,copper)
                rounded(98f,82f,22f,112f,5f,grip)
                repeat(7){i->line(100f,112f+i*12,118f,104f+i*12,4f,glaze.copy(.48f))}
                rounded(90f,90f,38f,11f,4f,trim)
                rounded(91f,189f,36f,12f,4f,trim)
                rounded(36f,26f,146f,60f,15f,leather)
                rounded(43f,32f,133f,10f,4f,iris.copy(.45f))
                rounded(27f,20f,26f,72f,8f,copper)
                rounded(165f,20f,26f,72f,8f,copper)
                rounded(26f,20f,17f,72f,6f,trim)
                rounded(175f,20f,17f,72f,6f,trim)
                rounded(86f,22f,46f,68f,6f,ink)
                rounded(90f,22f,38f,68f,6f,grip)
                for(x in listOf(93f,125f))line(x,29f,x,82f,1.8f,copper)
            }else{
                // Back of a glove, with the strap across the metacarpals.
                val glove=Path().apply{
                    moveTo(88f,195f)
                    lineTo(87f,170f)
                    cubicTo(67f,157f,48f,127f,38f,97f)
                    cubicTo(33f,85f,47f,78f,56f,89f)
                    lineTo(76f,111f)
                    lineTo(164f,79f)
                    cubicTo(175f,118f,170f,148f,154f,176f)
                    lineTo(153f,195f)
                    close()
                }
                drawPath(glove,leather)
                drawPath(glove,trim,style=Stroke(3f))
                val heights=listOf(38f,24f,34f,54f)
                for(i in heights.indices){
                    val x=84f+i*24
                    val y=heights[i]
                    line(x,y,x+2f,106f,23f,trim)
                    line(x,y,x+2f,108f,18f,leather)
                    line(x-5f,y+18f,x+5f,y+18f,2f,iris)
                    line(x-5f,y+36f,x+5f,y+36f,2f,quietBlue)
                }
                rounded(82f,169f,78f,31f,7f,copper)
                rounded(85f,173f,72f,20f,5f,grip)
                rounded(70f,107f,101f,40f,7f,ink)
                for(y in listOf(113f,141f))line(76f,y,165f,y,2f,copper)
            }
            drawCircle(ink,27f,anchor)
            drawCircle(warmWhite,24f,anchor)
            drawCircle(quietBlue,19f,anchor)
            drawCircle(ink,16f,anchor)
            drawCircle(light,9f,anchor,style=Stroke(3.5f))
            drawCircle(light.copy(.90f),32f,anchor,style=Stroke(2.2f))
            drawCircle(light.copy(.40f),36f,anchor,style=Stroke(1f))
            line(anchor.x+22f,anchor.y+23f,anchor.x+58f,anchor.y+59f,2.4f,light)
            line(anchor.x+58f,anchor.y+59f,216f,anchor.y+59f,2.4f,light)
            drawCircle(light,5f,Offset(216f,anchor.y+59f))
        }
    }
}
