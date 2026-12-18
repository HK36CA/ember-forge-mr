package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class VistaGroup(val name:String,vararg val views:WorkshopVista)

private val vistas=listOf(
    VistaGroup("云海与雷霆",WorkshopVista.THUNDER,WorkshopVista.WHALE,WorkshopVista.AURORA,WorkshopVista.HARBOR),
    VistaGroup("水乡与花木",WorkshopVista.KITE,WorkshopVista.GROVE,WorkshopVista.FESTIVAL,WorkshopVista.JADE,WorkshopVista.REEF),
    VistaGroup("城邦与遗迹",WorkshopVista.PHOENIX,WorkshopVista.BAZAAR,WorkshopVista.CLOCK,WorkshopVista.PALACE,WorkshopVista.CALDERA)
)

@Composable
internal fun VistaPanel(s:ForgeSession) {
    var chosen by remember{mutableIntStateOf(vistas.indexOfFirst{s.vista in it.views}.coerceAtLeast(0))}
    SkyPanel {
        KeyRow{
            SparkMark()
            StarText("万象工坊",25,lanternGold,true)
            Box(Modifier.weight(1f)){StarText("当前   ·   ${s.vista.title}",17,seaGlass,true)}
            HelpButton(s)
            Key("返回",click=s::back)
        }
        KeyRow{
            vistas.forEachIndexed{i,group->
                Key("0${i+1}    ${group.name}",Modifier.weight(1f),chosen==i){chosen=i}
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(11.dp)){
            vistas[chosen].views.forEach{v->
                key(v){
                    Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
                        Box(Modifier.weight(1f).fillMaxWidth()){Horizon(v)}
                        Key(v.title,Modifier.fillMaxWidth(),current=v==s.vista){s.chooseVista(v)}
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),
            verticalAlignment=Alignment.CenterVertically) {
            for(v in listOf(WorkshopVista.MR,WorkshopVista.HALL))
                Key(v.title, Modifier.weight(1f),v==s.vista) { s.chooseVista(v) }
            if(s.vista==WorkshopVista.GROVE)Key("唤鹿合影",Modifier.weight(1f),true,click=s::callGrove)
            else Key("观澜手册",Modifier.weight(1f),s.vista==WorkshopVista.REEF,click=s::seaGuide)
            if(s.vista==WorkshopVista.PHOENIX)Key("唤凤合影",Modifier.weight(1.1f),true,click=s::callPhoenix)
            else if(s.vista==WorkshopVista.BAZAAR)Key("飞毯合影",Modifier.weight(1.1f),true,click=s::frameShot)
            else if(s.vista==WorkshopVista.KITE)Key("纸鸢合影",Modifier.weight(1.1f),true,click=s::frameShot)
            else if(s.vista==WorkshopVista.WHALE)Key("唤鲸合影",Modifier.weight(1.1f),true,click=s::callWhale)
            else Key("隐藏面板 12 秒",Modifier.weight(1.1f),click=s::frameShot)
        }
        val archive=s.account.archive
        Caption(when(s.vista){
            WorkshopVista.PHOENIX->"城灯 ${archive.spire.cities}/10。星渊百层每过一城，凤凰飞来。"
            WorkshopVista.BAZAAR->"商灯 ${archive.market.lights.countOneBits()}/8。夜市和新买家成交可点亮商灯。"
            WorkshopVista.WHALE->"星灯 ${archive.relay.badges}/14。三连接力会唤来云鲸。"
            WorkshopVista.GROVE->"玉石 ${archive.songs.count}/12。三段炉诀收尾时双鹿回应。"
            WorkshopVista.CLOCK->"游艺挑战第二页可进入时轮长旅。切回 MR 透视也能操作时轮。"
            WorkshopVista.PALACE->"旗上宝石显示 1、5、7 星里程碑，冠冕与奖杯记录擂台成绩。"
            WorkshopVista.KITE->"敲剑身左右两侧，燕子会跟着转向。连续精准三锤能听到花铃。「纸鸢合影」定格并隐藏面板 12 秒。"
            WorkshopVista.THUNDER->"连续精准三次唤雷。取消定形、预约，避开工单与化形，普通上砧即可锻雷器。"
            else->s.vista.note.ifBlank{"点地名立即切换，保留当前工位。进入沉浸场景前请留足挥锤空间。"}
        },muted=true,maxLines=2)
    }
}

@Composable
private fun Horizon(v:WorkshopVista) {
    val assets=LocalContext.current.assets
    val bitmap by produceState<ImageBitmap?>(null,v) {
        value=withContext(Dispatchers.IO) {
            runCatching {
                assets.open("forge/${v.horizon?.asset}.png").use {
                    BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=4})?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center) {
        if(bitmap==null)SparkMark()
        bitmap?.let { Image(it, v.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop) }
    }
}
