package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

@Composable
internal fun LanternPanel(s:ForgeSession){
    val book=s.account.lanterns
    val g=s.game?.takeIf { s.atWishStand }
    val wish=g?.wish?.takeIf { it.active }
    var id by remember{mutableIntStateOf(wish?.id ?: 0)}
    var art by remember{mutableIntStateOf(-1)}
    SkyPanel{
        Header("五灯许愿","灯花 ${book.petals}    ·    愿笺 ${book.count}/12    ·    灯艺 ${book.ranks.sum()}/18 阶",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            LanternRoute.chapters.forEachIndexed{i,name->
                Key(name,Modifier.weight(1f),art<0 && id/3==i){
                    art= -1
                    id=wish?.id?.takeIf{it/3==i} ?: (3*i..3*i+2).firstOrNull{!book.completed(it)} ?: (3*i)
                }
            }
            Key("灯艺研习",Modifier.weight(1.3f),art>=0){art=0}
        }
        if(art>=0){
            for(r in 0..1)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                repeat(3){c->
                    val i=r*3+c
                    Key(LanternArt.entries[i].title+"   ${book.ranks[i]}/3", Modifier.weight(1f),art==i){art=i}
                }
            }
            val topic=LanternArt.entries[art]
            val cost=book.cost(topic)
            StarText(topic.text,19,ForgeSwatch.MenuGold.color,true,2)
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.weight(1f)){Caption("研习永久保留，下次接愿时生效。每张愿笺首通另得 2 印章。",muted=true,maxLines=2)}
                Key(if(cost==null)"已满阶" else "研习 · $cost 灯花",enabled=cost!=null && cost<=book.petals){s.lampStudy(topic)}
            }
        }else{
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                for(i in id/3*3..id/3*3+2){
                    val label=when{
                        i==wish?.id->"今日 · "
                        !book.open(i)->"待解 · "
                        book.completed(i)->"✓ "
                        else->""
                    }
                    Key(label+LanternRoute.all[i].title+"  ×${i%3+1}",Modifier.weight(1f),id==i){id=i}
                }
            }
            val route=LanternRoute.all[id]
            val viewing=wish?.takeIf{it.id==id}
            Row(Modifier.fillMaxWidth().background(ForgeSwatch.MenuDark.color,RoundedCornerShape(15.dp))
                .padding(vertical=7.dp)){
                route.steps.forEachIndexed{i,act->
                    val lit=i<(viewing?.light ?: 0)
                    val current=i==viewing?.light && !viewing.settled
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                        PaperLamp(lit,current)
                        StarText(if(g?.tournament==true && act==LampStep.TRIBUTE)"送评" else if(g?.airborne==true && act==LampStep.TRIBUTE)"装船" else act.title,16,if(current || lit)ForgeSwatch.MenuGold.color else ForgeSwatch.MenuCream.color,current)
                    }
                }
            }
            val n=1+id%3
            Caption("按顺序点灯，至少 ${route.blanks} 块胚。三灯可收 $n，四灯收 ${2*n}，五灯自动收 ${4*n} 灯花。",muted=true)
            val note=when{
                g==null->"进入契约后，从选矿面板接愿。每天一张，各场景通用。"
                wish?.settled==true->"今天已收灯。明天选矿时可以再接一张。"
                wish!=null && wish.light>0->"今日 · ${wish.route?.title}  ${wish.light}/5。敲钟前记得收灯。"
                !book.open(id)->"先点满本章前一张愿笺的五盏灯。"
                g.blanks<route.blanks->"还差 ${route.blanks-g.blanks} 块剑胚，请换一张愿笺。"
                else->"每天一张，首灯亮起前可更换。敲钟后进度清空。"
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Box(Modifier.weight(1f)){StarText(note,16,ForgeSwatch.MenuGold.color,lines=2)}
                if(wish?.canBank==true)Key("提前收灯 +${wish.prize}",click=s::collectWish)
                else if(g?.canLight==true)Key(if(wish==null)"接愿" else if(viewing!=null)"已接愿" else "更换愿笺",
                    current=true,enabled=book.open(id) && g.blanks>=route.blanks && viewing==null){s.joinWish(id)}
            }
        }
    }
}

@Composable
private fun PaperLamp(lit:Boolean,current:Boolean){
    val gold=ForgeSwatch.MenuGold.color
    val dim=ForgeSwatch.MenuButton.color
    Canvas(Modifier.fillMaxWidth().height(53.dp)){
        val h=size.height
        val p=Offset(center.x,h*.44f)
        val a=Offset(p.x-h*.35f,p.y-h*.30f)
        val extent=Size(h*.70f,h*.60f)
        val rim=if(lit || current)gold else ForgeSwatch.MenuMuted.color.copy(alpha=.6f)
        drawLine(rim,Offset(0f,h*.08f),Offset(size.width,h*.08f),1.4.dp.toPx())
        if(lit)drawCircle(Brush.radialGradient(listOf(gold.copy(alpha=.62f),Color.Transparent),p,h*.88f),h*.88f,p)
        drawOval(if(lit)gold else dim,a,extent)
        drawOval(rim,a,extent,style=Stroke(if(current)2.6.dp.toPx() else 1.dp.toPx()))
        drawOval(if(lit)ForgeSwatch.MenuCopper.color else rim,Offset(p.x-h*.17f,a.y),Size(h*.34f,extent.height),style=Stroke(1.dp.toPx()))
        listOf(.09f,.74f).forEach{y->drawRect(rim,Offset(p.x-h*.16f,h*y),Size(h*.32f,h*.06f))}
        drawLine(rim,Offset(p.x,h*.8f),Offset(p.x,h*.98f),2.2.dp.toPx())
    }
}
