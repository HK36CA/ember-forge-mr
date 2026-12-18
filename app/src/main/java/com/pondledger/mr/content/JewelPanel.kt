package com.pondledger.mr.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val fire get()=ForgeSwatch.MenuGold.color
private val water get()=ForgeSwatch.FrenzyIce.color
private val pale get()=ForgeSwatch.MenuCream.color

internal fun DrawScope.gemGlyph(gem:Gem,p:Offset,r:Float){
    val count=when(gem){Gem.ROSE->12; Gem.JADE->4; Gem.SUN->10}
    val a=if(gem==Gem.JADE)PI*.25 else -PI*.5
    fun tip(i:Int,scale:Float):Offset{
        val t=a+2.0*PI*i/count
        val u=r*scale*(if(gem==Gem.SUN && i%2==1).52f else 1f)
        return p+Offset(cos(t).toFloat()*u,sin(t).toFloat()*u)
    }
    val bright=Color(0xFF000000.toInt() or gem.tone)
    val dark=Color(0xFF000000.toInt() or gem.shade)
    for(i in 0 until count){
        val x=tip(i,1f)
        val y=tip(i+1,1f)
        drawPath(Path().apply{
            moveTo(p.x,p.y)
            lineTo(x.x,x.y)
            lineTo(y.x,y.y)
            close()
        },if(i%2==1)bright else dark)
    }
    drawCircle(bright,.34f*r,p)
    drawCircle(Color.White,.16f*r,p+Offset(-.17f*r,-.23f*r))
}

@Composable
internal fun JewelPanel(s:ForgeSession){
    GuideFocus(if(s.gemBook)"jewelBook" else "jewels")
    val book=s.account.archive.jewels
    val r=s.jewelRun ?:return
    val h=r.plan/6
    val plan=r.chart
    val live=s.jewelLive
    val holding=Gem.entries.getOrNull(s.gemHand)
    SkyPanel{
        Header(if(live)"五彩镶嵌" else "镶嵌试排",
            "图谱 ${book.stars}/72 星    可用 ${book.free} 星    技艺 ${book.levels.sum()}/24 阶",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
            JewelMap.halls.forEachIndexed{i,name->
                Key("$name ${book.hall(i)}/18",Modifier.weight(1f),!s.gemBook && h==i){
                    s.jewelStudy(false)
                    if(i!=h)s.jewelPlan((6*i until 6*i+6).firstOrNull{book.open(it) && book.medals[it]<2} ?: 6*i)
                }
            }
            Key("研习技艺",Modifier.weight(1f),s.gemBook){s.jewelStudy(!s.gemBook)}
        }
        if(s.gemBook)JewelSchool(s,book)
        else Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.width(201.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                for(i in 6*h until 6*h+6){
                    val suffix=if(!book.open(i))"待解锁" else "${book.medals[i]} 星"
                    Key("${JewelMap.routes[i].name}   $suffix",Modifier.fillMaxWidth(),i==r.plan,book.open(i)){s.jewelPlan(i)}
                }
            }
            key(r.plan){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    StarText("一星填满    二星配色    ${plan.palette}   "+if(plan.colors(r))"✓" else "",17,if(plan.colors(r))water else pale,true)
                    StarText("三星再满足    ${plan.riddle}   "+if(plan.pattern(r))"✓" else "",17,if(plan.pattern(r))water else pale)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        for(i in 0..4){
                            val gem=Gem.at(r.code,i)
                            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                                Canvas(Modifier.size(28.dp)){
                                    if(gem!=null)gemGlyph(gem,center,size.width*.48f)
                                    else drawCircle(pale.copy(alpha=.25f),size.width*.26f)
                                }
                                Key("${i+1} ${gem?.tag ?: "空"}",Modifier.fillMaxWidth(),false,holding!=null || gem!=null){
                                    if(holding!=null)s.putGem(i) else s.removeGem(i)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        for(gem in Gem.entries)Key(gem.title,Modifier.weight(1f),holding==gem){
                            if(holding==gem)s.drop() else s.grab(gem.ordinal)
                        }
                        Key(if(holding!=null)"放回" else "清空",Modifier.weight(1f),false,holding!=null || r.code!=0){
                            if(holding!=null)s.drop() else s.jewelPlan(r.plan,true)
                        }
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        Column(Modifier.weight(1f)){
                            val msg=when{
                                holding!=null->"拿着${holding.title} · 靠近、指向或看稳镶座后松手，也可点格。"
                                r.stars==0->"架上取宝石或点选色，再放到格中。空手点格可取下。"
                                live->"${r.stars} 星   ${s.game?.estimateGems(book,r)?.text.orEmpty()}"
                                else->"试排 ${r.stars} 星 · 正式锻满六锤后可封存领奖。"
                            }
                            StarText(msg,16,fire,true,2)
                        }
                        if(live)Key("封存 ${r.stars} 星",current=r.stars>0,enabled=r.stars>0 && holding==null,click=s::sealGems)
                    }
                    StarText(if(live)"每件只封存一次。返回可续排，交付时未封存的宝石会退回。" else "试排不消耗资源。正式镶嵌获二星开启下一题，累计十二星解锁本册釉色。",15,pale,lines=2)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.JewelSchool(s:ForgeSession,book:JewelBook){
    var k by remember{mutableStateOf(JewelArt.DAWN)}
    val n=book.level(k)
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp)){
        Column(Modifier.width(330.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            for(row in JewelArt.entries.chunked(2))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(item in row)Key("${item.title}  ${book.level(item)} 阶",Modifier.weight(1f),item==k){k=item}
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
            StarText("${k.title}   ·   封存时生效",20,fire,true)
            for(i in 1..3)StarText("$i 阶    ${k.detail(i)}",16,if(i<=n)water else pale)
            Key(if(n>=3)"已满阶" else "花 ${n+1} 星研习",current=book.free>n && n<3,enabled=book.free>n && n<3){s.learnGem(k)}
            StarText("同一图谱只追加比上次多出的星数。学会的技艺跨存档保留，消耗星数不会影响解锁釉色。",15,lines=3)
        }
    }
}
