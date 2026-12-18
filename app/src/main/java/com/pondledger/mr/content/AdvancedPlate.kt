package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pondledger.mr.R

/** Match each lesson with its own illustrated action, including when reopened from the handbook. */
@Composable
internal fun GuidePlate(topicId:String,tile:Int,modifier:Modifier,lesson:Boolean=false){
    if(topicId=="dojo" || topicId.startsWith("dojo_")){
        DojoPicture(modifier)
        return
    }
    val frame=when(topicId){
        "temper" -> 0
        "sell","market" -> 1
        "exchange","relic","eyeRelic" -> 2
        "collect","collection","tour","trio" -> 3
        "heat" -> 4
        "thunder" -> 5
        else -> -1
    }
    if(frame<0){
        val fixed=when(topicId){"pick"->1;"place"->2;"strike","precision"->3;"offer"->4;"bell"->5;else->null}
        KilnArt(fixed ?: tile,modifier,lesson=lesson || fixed!=null)
        return
    }
    val sheet=panelAtlas(R.drawable.kiln_advanced)
    Canvas(modifier.clip(RoundedCornerShape(22.dp))){
        val bitmap=sheet ?: return@Canvas
        val w=bitmap.width/3
        val h=bitmap.height/2
        val scale=maxOf(size.width/(w-6),size.height/(h-6))
        if(scale<=0f)return@Canvas
        val sx=(size.width/scale).toInt().coerceIn(1,w-6)
        val sy=(size.height/scale).toInt().coerceIn(1,h-6)
        drawImage(bitmap,IntOffset(frame%3*w+(w-sx)/2,frame/3*h+(h-sy)/2),IntSize(sx,sy),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun DojoPicture(modifier:Modifier){
    val art=panelAtlas(R.drawable.kiln_dojo)
    Canvas(modifier.clip(RoundedCornerShape(22.dp))){
        val bitmap=art ?:return@Canvas
        val scale=maxOf(size.width/bitmap.width,size.height/bitmap.height)
        if(scale<=0f)return@Canvas
        val w=(size.width/scale).toInt().coerceIn(1,bitmap.width)
        val h=(size.height/scale).toInt().coerceIn(1,bitmap.height)
        drawImage(bitmap,IntOffset((bitmap.width-w)/2,(bitmap.height-h)/2),IntSize(w,h),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
    }
}
