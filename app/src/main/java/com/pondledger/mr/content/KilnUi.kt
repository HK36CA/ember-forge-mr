package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawWithCache
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.R

internal val lanternGold get()=ForgeSwatch.MenuGold.color
internal val seaGlass get()=ForgeSwatch.FrenzyIce.color
internal val warmWhite get()=ForgeSwatch.MenuCream.color
internal val quietBlue get()=ForgeSwatch.MenuMuted.color
private val deep get()=ForgeSwatch.MenuDark.color
private class KilnPrints(val steps:ImageBitmap?,val sites:ImageBitmap?)
private val prints=staticCompositionLocalOf { KilnPrints(null,null) }
private val copper get()=ForgeSwatch.FrenzyAmber.color
internal val iris get()=lerp(ForgeSwatch.FrenzyBlue.color,warmWhite,.42f)
internal val glaze get()=lerp(ForgeSwatch.FrenzyLilac.color,warmWhite,.3f)
internal val bronze get()=lerp(copper,warmWhite,.27f)
internal val forgeTints get()=listOf(lanternGold,bronze,iris,seaGlass,glaze,quietBlue)

/** Static brass sight and forged sparks. Cache paths so a changing score never rebuilds the drawing. */
private fun Modifier.dial()=drawWithCache{
    val c=Offset(size.width*.90f,size.height*.14f)
    val r=size.height*.44f
    val soot=Brush.linearGradient(listOf(ForgeSwatch.FrenzyInk.color,deep,ForgeSwatch.WorkshopFace.color))
    val ice=Brush.radialGradient(listOf(seaGlass.copy(alpha=.14f),Color.Transparent),c,r*1.64f)
    val fire=Offset(size.width*.04f,size.height*1.05f)
    val flare=Brush.radialGradient(listOf(copper.copy(alpha=.18f),Color.Transparent),fire,r*2.07f)
    val dial=Path()
    val marks=Path()
    repeat(72){i->
        val a=i*PI/36
        val d=Offset(cos(a).toFloat(),sin(a).toFloat())*r
        val start=c+d*(if(i%6==0).80f else .89f)
        val end=c+d*.945f
        val path=if(i%6==0)marks else dial
        path.moveTo(start.x,start.y)
        path.lineTo(end.x,end.y)
    }
    val hairline=Stroke(.85.dp.toPx())
    val tick=Stroke(1.7.dp.toPx())
    onDrawBehind{
        drawRect(soot)
        drawCircle(ice,r*1.64f,c)
        drawCircle(flare,r*2.07f,fire)
        drawCircle(lanternGold.copy(alpha=.14f),r,c,style=hairline)
        drawCircle(seaGlass.copy(alpha=.12f),r*.74f,c,style=hairline)
        drawPath(dial,lanternGold.copy(alpha=.16f),style=hairline)
        drawPath(marks,lanternGold.copy(alpha=.31f),style=tick)
        repeat(49){i->
            val p=Offset(((i*37+13)%103)/103f*size.width,((i*i*13+i*7+17)%107)/107f*size.height)
            drawCircle(if(i%3==0)lanternGold.copy(alpha=.22f) else seaGlass.copy(alpha=.15f),
                if(i%6==1)1.4.dp.toPx() else .8.dp.toPx(),p)
        }
    }
}

/** Keep the two sampled atlas pages resident for the panel, including while switching chapters. */
@Composable
internal fun KilnPanel(content:@Composable ()->Unit) {
    val steps=panelAtlas(R.drawable.kiln_lesson)
    val sites=panelAtlas(R.drawable.kiln_places)
    val gallery=remember(steps,sites){KilnPrints(steps,sites)}
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).dial()){
        CompositionLocalProvider(prints provides gallery,content=content)
    }
}

@Composable
internal fun KilnArt(tile:Int,modifier:Modifier,lesson:Boolean=false,hero:Boolean=false){
    val image=if(lesson)prints.current.steps else prints.current.sites
    Canvas(if(hero)modifier else modifier.clip(RoundedCornerShape(22.dp))){
        val sheet=image ?: return@Canvas
        val cols=if(lesson)3 else 2
        val w=sheet.width/cols
        val h=sheet.height/(6/cols)
        val scale=maxOf(size.width/(w-8),size.height/(h-8))
        if(scale<=0)return@Canvas
        val x=(size.width/scale).toInt().coerceIn(1,w-8)
        val y=(size.height/scale).toInt().coerceIn(1,h-8)
        drawImage(sheet,IntOffset(tile%cols*w+(w-x)/2,tile/cols*h+(h-y)/2),IntSize(x,y),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
        if(hero)drawRect(Brush.horizontalGradient(listOf(Color.Transparent,deep),startX=size.width*.70f))
    }
}

@Composable
internal fun SparkMark(){
    Canvas(Modifier.size(20.dp)){
        val w=size.width
        val star=Path().apply{
            moveTo(w*.50f,0f)
            lineTo(w*.63f,w*.37f)
            lineTo(w,w*.50f)
            lineTo(w*.63f,w*.63f)
            lineTo(w*.50f,w)
            lineTo(w*.37f,w*.63f)
            lineTo(0f,w*.50f)
            lineTo(w*.37f,w*.37f)
            close()
        }
        drawPath(star,lanternGold)
        drawCircle(deep,w*.089f)
    }
}

@Composable
internal fun KilnProgress(done:Int,total:Int,modifier:Modifier=Modifier){
    Canvas(modifier.fillMaxWidth().height(7.dp)){
        val gap=7.dp.toPx()
        val w=(size.width-(total-1)*gap)/total
        repeat(total){i->
            val x=i*(w+gap)
            drawLine(when{ i<done->seaGlass; i==done->lanternGold; else->ForgeSwatch.MenuButton.color },
                Offset(x,size.height/2),Offset(x+w,size.height/2),size.height)
        }
    }
}

@Composable
internal fun KilnHero(art:Int,lesson:Boolean=false,body:@Composable ColumnScope.()->Unit){
    Row(Modifier.fillMaxSize()){
        KilnArt(art,Modifier.width(346.dp).fillMaxHeight(),lesson,hero=true)
        Column(Modifier.weight(1f).fillMaxHeight().padding(26.dp),
            verticalArrangement=Arrangement.SpaceBetween,content=body)
    }
}

@Composable
internal fun KeyRow(body:@Composable RowScope.()->Unit){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),
        verticalAlignment=Alignment.CenterVertically,content=body)
}

internal class KilnLink(val name:String,val note:String="",val click:()->Unit)

/** At most two columns of three choices, with action and purpose on separate lines. */
@Composable
internal fun DoorGrid(links:List<KilnLink>,highlight:Int= -1,emblems:List<Int> = emptyList()){
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)){
        links.chunked(2).forEachIndexed{row,pair->
            KeyRow{
                pair.forEachIndexed { col,link->
                    val bright=2*row+col==highlight
                    val emblem=emblems.getOrNull(2*row+col)
                    val ink=emblem?.let{forgeTints[it]} ?: seaGlass
                    val tint=if(emblem!=null)lerp(deep,ink,.19f) else ForgeSwatch.MenuButton.color
                    Button(onClick=link.click,modifier=Modifier.weight(1f).height(if(link.note.isBlank())52.dp else 74.dp),
                        colors=ButtonDefaults.buttonColors(
                            containerColor=if(bright)lanternGold else tint,
                            contentColor=if(bright)deep else warmWhite)){
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            if(emblem!=null)GuideSeal(emblem,Modifier.size(34.dp))
                            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                                StarText(link.name,19,if(bright)deep else warmWhite,true)
                                if(link.note.isNotBlank())StarText(link.note,15,if(bright)deep else ink)
                            }
                        }
                    }
                }
                if(pair.size==1)Spacer(Modifier.weight(1f))
            }
        }
    }
}
