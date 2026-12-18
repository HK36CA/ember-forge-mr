package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val crown get()=ForgeSwatch.MenuGold.color
private val dawn get()=ForgeSwatch.FrenzyIce.color
private val cloud get()=ForgeSwatch.MenuCream.color
private val pad get()=ForgeSwatch.MenuButton.color
private val frame=RoundedCornerShape(15.dp)

@Composable
internal fun cityAtlas():ImageBitmap?=panelAtlas(R.drawable.star_cities)

@Composable
internal fun panelAtlas(resource:Int):ImageBitmap?{
    val res=LocalContext.current.resources
    val image by produceState<ImageBitmap?>(null,res,resource){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,resource,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return image
}

@Composable
internal fun AtlasTile(image:ImageBitmap?,index:Int,mod:Modifier){
    Canvas(mod.clip(frame).background(pad)){
        if(image==null)return@Canvas
        val w=image.width/4
        val h=image.height/3
        drawImage(image,IntOffset(index%4*w+5,index/4*h+5),IntSize(w-10,h-10),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
internal fun ClimbStatus(b:SpireBook,g:ForgeGame){
    if(g.tournament || g.airborne)return
    val r=b.run
    if(g.phase==Phase.FORGE && g.strikes>0 && b.report.startsWith("第 ") && g.last.startsWith(b.report)){
        StarText(b.report,16,dawn,true)
        return
    }
    if(r==null || r.paused)return
    if(r.choose){
        StarText("星渊 · 左栏选一张加护后继续登塔，本件可照常锻造。",15,crown,true)
        return
    }
    val way=if(r.gale)"险道" else "石桥"
    if(g.phase==Phase.MATERIAL){
        StarText("${r.place.title} ${r.floor+1} 层  ·  $way    ${r.limit} 锤拿 ${r.goal} 分   ·   灯火 ${r.lamps}",16,dawn,true)
    }else if(b.live(g)){
        val t=g.climb ?:return
        val next=if(r.golden(t.n))"星芒 +3" else "普通 +2"
        StarText("${r.floor+1} 层   ${t.points}/${r.goal} 分   余 ${r.limit-t.n} 锤    $next    灯火 ${r.lamps}",16,
            if(r.golden(t.n))crown else dawn,true)
    }
}

@Composable
internal fun SpirePanel(s:ForgeSession){
    val b=s.account.archive.spire
    val r=b.run
    val atlas=cityAtlas()
    var tab by remember{mutableIntStateOf(0)}
    var leave by remember(r){mutableStateOf(false)}
    GuideFocus(if(tab==1 || leave || r!=null)"spireRoute" else "spire")
    SkyPanel{
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                StarText("星渊百层",24,crown,true)
                StarText("${b.stars}/300 星   ${b.cities}/10 城   ${b.light} 星辉",16,dawn)
            }
            if(r!=null && tab==0 && !leave)Key("离城"){leave=true}
            if(tab!=0 || leave)Key(if(r==null)"十城图" else "回到本城",current=true){tab=0;leave=false}
            else Key("天文台 · ${b.ranks.sum()}/36"){tab=1}
            if(tab!=2 && !leave)Key("玩法"){tab=2}
            Key(if(s.towerTable)"回工坊" else "返回",click=s::back)
        }
        when{
            leave && r!=null->{
                Spacer(Modifier.weight(1f))
                StarText("离开${r.place.title}？",23,crown,true)
                Caption("已获得的星级和星辉保留，城内进度、灯火和加护会清空。下次进入会从本城第一层开始。只想回去锻造，直接点右上角返回即可。")
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Key("继续本城",current=true){leave=false}
                    Key("确认离城"){s.climb(b){it.leave()}}
                }
                Spacer(Modifier.weight(1f))
            }
            tab==1->Observatory(s,b)
            tab==2->TowerRules()
            r==null->Cities(s,b,atlas)
            r.choose->Boons(s,b,r)
            else->Gate(s,b,r,atlas)
        }
    }
}

@Composable
private fun ColumnScope.Cities(s:ForgeSession,b:SpireBook,image:ImageBitmap?){
    var id by remember{mutableIntStateOf(SkyCity.entries.indices.last(b::open))}
    val c=SkyCity.entries[id]
    val finished=b.ended>=0 && b.cleared(b.ended)
    if(b.report.isNotEmpty())StarText(b.report,16,crown,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            for(row in 0 until 5){
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    for(col in 0..1){
                        val i=row*2+col
                        Row(Modifier.weight(1f).fillMaxHeight().clip(frame).background(if(id==i)crown.copy(alpha=.24f) else pad)
                            .clickable{id=i}.padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            AtlasTile(image,i,Modifier.size(37.dp))
                            StarText("${i+1} ${SkyCity.entries[i].title}",16,if(b.open(i))cloud else dawn,b.open(i))
                            Spacer(Modifier.weight(1f))
                            StarText(if(b.open(i))"${b.cityStars(i)} 星" else "待解锁",14,crown)
                        }
                    }
                }
            }
        }
        Column(Modifier.width(281.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(5.dp)){
            Box(Modifier.weight(1f),contentAlignment=Alignment.Center){
                AtlasTile(image,if(finished && b.cities==10 && id==9)11 else id,Modifier.fillMaxHeight().aspectRatio(1f))
            }
            StarText("${c.title}    ${id*10+1}–${id*10+10} 层",18,crown,true)
            StarText("守门人 · ${c.guardian}   过城得${c.colorTitle}",15,dawn)
            Key(when{!b.open(id)->"先过上一城";b.cleared(id)->"重登补星";else->"进入浮城"},
                Modifier.fillMaxWidth(),b.open(id),b.open(id)){s.climb(b){it.enter(id)}}
        }
    }
    StarText("普通契约每件新作挑战一层。爬塔进度共享，可随时换契约接着爬。",15,cloud)
}

@Composable
private fun ColumnScope.Gate(s:ForgeSession,b:SpireBook,r:SpireRun,image:ImageBitmap?){
    val g=s.game
    val live=b.live(g)
    val current=g?.climb?.takeIf{it.epoch==b.epoch && it.n==g.strikes && g.phase==Phase.FORGE}
    val cards=SpireBoon.entries.filter(r::has)
    val way=if(r.gale)"险道" else "石桥"
    val canResume=s.canContinue && g!=null && !g.tournament && !g.airborne
    val hint=when{
        r.paused->"登塔已暂停。恢复前落锤会跳过当前作品。"
        live->"已得 ${current?.points} 分，继续敲击标记。"
        !canResume->"回首页签普通契约。云舟和擂台不参与。"
        g?.phase==Phase.FORGE->"当前作品不计分，下一件上砧时开始。"
        else->"取矿上砧开始。金色星芒精准一锤 3 分。"
    }
    StarText(b.report.ifBlank{"每一件新作品都会挑战一层。"},16,dawn,true)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(180.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(6.dp)){
            Box(Modifier.weight(1f),contentAlignment=Alignment.Center){
                AtlasTile(image,r.city,Modifier.fillMaxHeight().aspectRatio(1f))
            }
            StarText("${r.place.title}  ${r.step+1}/10",17,crown,true)
            StarText("灯火 ${r.lamps}/${r.max}   ${r.streak} 连胜",16)
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            val label=if(r.boss)"守门 · ${r.place.guardian}" else way
            StarText("第 ${r.floor+1} 层   $label     ${r.limit} 锤  ≥ ${r.goal} 分",20,crown,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                repeat(r.limit){i->
                    val past=current!=null && i<current.n
                    val gold=r.golden(i)
                    val symbol=if(past){if(current!!.hits and (1 shl i)!=0)"✓" else "×"}else if(gold)"★" else "●"
                    val tag=if(current!=null && current.n==i)g.spotLane else r.lane(i)
                    Column(Modifier.weight(1f).background(if(gold)crown.copy(alpha=.22f) else pad,frame).padding(4.dp),
                        horizontalAlignment=Alignment.CenterHorizontally){
                        StarText(symbol,18,if(gold)crown else dawn,true)
                        StarText(if(past)"已打" else listOf("左","左中","中","右中","右")[tag],14)
                    }
                }
            }
            StarText("示意落点会受居中、复奏等影响。以工件上的实际光圈为准。",14,cloud)
            StarText(hint,16,dawn,true)
            StarText(if(cards.isEmpty())"第 2、5、8 层后各选一张本城加护" else "加护   "+cards.joinToString(" · "){it.title},16,crown)
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        for(fast in listOf(false,true)){
            val example=r.copy(gale=fast)
            val label=if(fast)"险道" else "石桥"
            Key("$label ${example.limit}锤 / ${example.goal}分",Modifier.weight(1.2f),r.gale==fast,
                !r.paused && current==null){s.climb(b){it.route(fast)}}
        }
        Key(if(r.paused)"恢复登塔" else "暂停登塔",Modifier.weight(.9f)){s.climb(b){it.pause()}}
        Key(if(s.towerTable)"回工坊" else if(canResume)"继续契约" else "回首页签约",Modifier.weight(1f),true){
            if(s.towerTable || !canResume)s.back() else s.resume()
        }
    }
}

@Composable
private fun ColumnScope.Boons(s:ForgeSession,b:SpireBook,r:SpireRun){
    val tries=1+b.rank(SpireStudy.ROAD)-r.draws
    StarText(b.report,16,dawn,true)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.weight(1f)){StarText("三选一    ${r.place.title}  ·  灯火 ${r.lamps}/${r.max}",19,crown,true)}
        Key("重抽 · $tries 次",enabled=tries>0){s.climb(b){it.shuffle()}}
    }
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
        for(k in r.options){
            Column(Modifier.weight(1f).fillMaxHeight().background(pad,frame).padding(12.dp),
                verticalArrangement=Arrangement.spacedBy(6.dp)){
                StarText(k.title,22,crown,true)
                Box(Modifier.weight(1f)){StarText(k.detail,16,cloud,lines=4)}
                Key("带上${k.title}",Modifier.fillMaxWidth()){s.climb(b){it.take(k)}}
            }
        }
    }
    val old=SpireBoon.entries.filter(r::has).joinToString(" · "){it.title}
    StarText(if(old.isBlank())"加护仅在本城生效。重抽次数全城共用。" else "已携带  $old    ·    加护仅在本城生效。",16,dawn)
}

@Composable
private fun ColumnScope.Observatory(s:ForgeSession,b:SpireBook){
    StarText("天文台    最长 ${b.best} 连胜   ·   险道 ${b.gales} 次   ·   全精准 ${b.perfect} 次",17,dawn,true)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        for(k in SpireStudy.entries){
            Row(Modifier.fillMaxWidth().background(pad,frame).padding(9.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Box(Modifier.width(116.dp)){StarText("${k.title}  ${b.rank(k)}/3",18,crown,true)}
                Box(Modifier.weight(1f)){StarText(k.detail,16,cloud,lines=2)}
                val cost=b.price(k)
                Key(if(cost==0)"已满阶" else "升级 · $cost 星辉",Modifier.width(162.dp),
                    current=cost in 1..b.light,enabled=cost in 1..b.light){s.climb(b){it.learn(k)}}
            }
        }
    }
}

@Composable
private fun ColumnScope.TowerRules(){
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        StarText("一件作品试一层   ·   十座浮城，每座十层",20,crown,true)
        Caption("选城后，进入三日、七夜、远征、长约或无尽契约，取任意矿石上砧。手柄或裸手挥锤敲击光圈，也可以先注视锁定，再亲手落锤。没有眼动也能拿满星。")
        Caption("前 4 至 8 锤计分。精准一锤 2 分，带八角星芒的金点精准一锤 3 分。达到门槛并打完本层才能过关。作品归你，之后可以照常进贡、收藏或处理。提前交件会跳过这次挑战。")
        StarText("石桥稳，险道更快攒星辉",18,dawn,true)
        Caption("过关得一星，两个金点都精准得两星，全精准得三星。走险道时，两个金点都中、总共只漏一锤也有三星。第 5 和第 10 层是守门人。每层取最高星级，过城解锁对应星釉。")
        Caption("中途损毁或分数不足时，石桥扣 1 格灯火，险道扣 2 格。还有灯火就再试本层。灯火用尽要从这座城第一层重登。已得星级、星辉和永久研习保留。")
        Caption("每过一层得 1 星辉，每颗新星加 2。险道和守门层各加 2，可以叠加。第 2、5、8 层后选一张本城加护。未选牌前可照常锻造，登塔暂缓。")
        StarText("跨档续玩   ·   暂停登塔",18,dawn,true)
        Caption("星渊进度由十二个契约共享，切换存档仍可挑战同一层。某档先结算或改变路线后，其他档里未打完的本层挑战作废，作品保留。想只做日常订单，可以暂停登塔，恢复后从下一件继续。")
    }
}
