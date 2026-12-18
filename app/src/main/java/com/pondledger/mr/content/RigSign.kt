package com.pondledger.mr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

@Composable
private fun RigPlaque(heading:String,body:String,alert:Boolean=false) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
        .background(ForgeSwatch.FrenzyInk.color.copy(.95f))
        .padding(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.SpaceEvenly){
        StarText(heading,23,if(alert)lanternGold else seaGlass,true)
        StarText(body,17,warmWhite)
    }
}

@Composable
internal fun TrackingNotice(reason:String) {
    RigPlaque(reason,when{
        "绑定" in reason || "校准" in reason -> "请回设备设置完成绑定和校准"
        "未连接" in reason -> "请在设备设置里重新连接追踪器"
        else -> "移回视野，重新抬锤后再轻敲"
    },true)
}

@Composable
internal fun RigSign(rig:TrackerRig){
    val hand=if(rig.side==0)"左手" else "右手"
    val count=rig.shots.size
    val last=rig.shots.lastOrNull()
    when{
        !rig.live(rig.side)->RigPlaque("$hand · 等待追踪","让头显看到追踪器，保持无遮挡",true)
        rig.step==RigStep.ALIGN->RigPlaque("$hand · "+when{
            rig.aligning -> "保持稳定  ${(rig.progress*100).toInt()}%"
            rig.profile(rig.side).ready -> "朝向已校准"
            else -> "跟随参考锤"
        },"锤面向下，锤柄朝自己")
        rig.step==RigStep.OFFSET->RigPlaque("$hand · 落点预览","对准亮圈移动锤面，此时不计分")
        last==null->RigPlaque("$hand · 试锤   0 / 3","抬起约四厘米，在空中轻敲亮圈")
        else->RigPlaque((if(count==3)"完成" else hand)+" · $count / 3     ${last.range} mm",last.offset())
    }
}
