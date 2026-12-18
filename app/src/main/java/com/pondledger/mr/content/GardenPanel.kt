package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pondledger.mr.*
import com.pondledger.mr.R
import com.pondledger.mr.theme.ForgeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val pond get()=ForgeSwatch.FrenzyIce.color
private val dawn get()=ForgeSwatch.MenuGold.color
private val leaf get()=ForgeSwatch.MenuCream.color
private val earth get()=ForgeSwatch.MenuDark.color

@Composable
internal fun bloomAtlas():ImageBitmap?{
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.gem_flowers,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    return sheet
}

@Composable
internal fun BloomIcon(image:ImageBitmap?,k:Bloom,mod:Modifier){
    Canvas(mod.clip(RoundedCornerShape(10.dp))){
        image ?:return@Canvas
        val w=image.width/4
        val h=image.height/3
        val i=k.ordinal
        drawImage(image,srcOffset=IntOffset(i%4*w,i/4*h),srcSize=IntSize(w,h),
            dstSize=IntSize(size.width.toInt(),size.height.toInt()))
    }
}

@Composable
private fun RowScope.FlowerKey(atlas:ImageBitmap?,k:Bloom?,label:String,sub:String,accent:Boolean,click:()->Unit){
    Button(onClick=click,modifier=Modifier.weight(1f).fillMaxHeight(),colors=ButtonDefaults.buttonColors(
        containerColor=if(accent)dawn else ForgeSwatch.MenuButton.color,
        contentColor=if(accent)earth else leaf)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            if(k!=null)BloomIcon(atlas,k,Modifier.size(35.dp))
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                StarText(label,16,if(accent)earth else leaf,true)
                StarText(sub,14,if(accent)earth else pond)
            }
        }
    }
}

@Composable
internal fun GardenPanel(s:ForgeSession){
    val a=s.account
    val g=a.archive.garden
    val desk=s.garden
    GuideFocus(when(desk.tab){1->"breed";2,3->"scent";else->"garden"})
    val art=bloomAtlas()
    SkyPanel{
        Header("琉光花圃","花种 ${g.total}/12    花露 ${g.dew}    花粉 ${g.pollen}    印章 ${a.guild.stamps}",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            for((i,name)in listOf("花圃","花谱","花笺 ${g.stars}","调香","研习","玩法").withIndex()){
                Key(name,Modifier.weight(1f),i==desk.tab){desk.view(i)}
            }
        }
        when(desk.tab){
            0->PlotScreen(desk,art,g)
            1->BloomCatalogue(desk,art,g)
            2->FlowerOrders(desk,art,g)
            3->ScentShelf(desk,art,g)
            4->GardenStudy(desk,g)
            else->GardenRules(desk,g,a.guild.stamps)
        }
        if(desk.tab!=1)StarText(desk.message.ifBlank{
            when(desk.tab){
                0->when(desk.mode){
                    GardenAction.TEND->"点空地播种，点成熟花采收。精饰一件或消耗花露可让全园生长一轮。"
                    GardenAction.MOVE->"先选一朵花，再选目标位。移栽保留花期，两个花位可对调。"
                    GardenAction.PAIR->"依次点两朵相邻的成熟花。收下两朵原花，新花在第二格生长。"
                }
                2->"每颗新星获得金币、印章和花粉。每章 8 星解锁对应星釉。"
                3->"调香预留花材。下次上砧时自动用掉。更换或取消会先退回原料。"
                4->"采花和交花笺可获得花粉。升级会跨契约和存档保留。"
                else->"花露可以储存。离开游戏期间，花朵会维持当前花期。"
            }
        },16,if(desk.message.isEmpty())pond else dawn,true)
    }
}

@Composable
private fun ColumnScope.PlotScreen(d:GardenDesk,art:ImageBitmap?,b:BloomGarden){
    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(11.dp)){
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            for(row in 0..2){
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(col in 0..2){
                        val i=row*3+col
                        val p=b.plots[i]
                        val k=p.flower
                        val child=b.pair(d.index,i)
                        val tag=when{
                            i>=b.spaces->"研习藤架"
                            i==d.index->"已选中"
                            child!=null && d.mode==GardenAction.PAIR->"合出"+child.title
                            k==null->"空位 ${i+1}"
                            p.ripe->"已开花"
                            else->"还差 ${p.remaining} 轮"
                        }
                        val name=if(i>=b.spaces)"未开放" else k?.title ?:if(d.mode==GardenAction.TEND)"播种" else "空花盆"
                        FlowerKey(art,k,name,tag,d.index==i || p.ripe && d.mode==GardenAction.TEND){d.tap(i)}
                    }
                }
            }
        }
        Column(Modifier.width(265.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Key("选种 · ${d.seed.title}",Modifier.fillMaxWidth()){d.view(1)}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(k in GardenAction.entries)Key(if(k==GardenAction.TEND)"照料" else k.label,Modifier.weight(1f),d.mode==k){d.tool(k)}
            }
            Key("浇灌全园 · 1 露",Modifier.fillMaxWidth(),b.growing>0 && b.dew>0,b.growing>0 && b.dew>0,d::rain)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Key("种满空位",Modifier.weight(1f),enabled=b.plots.take(b.spaces).any{it.id<0},click=d::fill)
                Key("全收 ${b.ripe}",Modifier.weight(1f),enabled=b.ripe>0,click=d::gather)
            }
            StarText(if(b.dew==0)"去玩法页用印章补充花露" else "花位 ${b.spaces}/9   合绽 ${b.joined} 次",15,pond)
        }
    }
}

@Composable
private fun ColumnScope.BloomCatalogue(d:GardenDesk,art:ImageBitmap?,b:BloomGarden){
    var k by remember{mutableStateOf(d.seed)}
    for(row in 0..2){
        Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            for(col in 0..3){
                val item=Bloom.entries[row*4+col]
                FlowerKey(art,item,item.title,if(b.unlocked(item))"库存 ${b.bag[item.ordinal]}" else "看配方",item==k){k=item}
            }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.weight(1f)){StarText("${k.turns} 轮 · ${k.recipe}    "+if(b.unlocked(k))"花种已解锁" else "相邻合绽后采收解锁",16,pond)}
        Key("种${k.title}",current=b.unlocked(k),enabled=b.unlocked(k)){d.choose(k)}
    }
}

@Composable
private fun Basket(art:ImageBitmap?,g:BloomGarden,ids:List<Int>,cost:Int,includeHeld:Boolean=false){
    for(i in ids){
        val k=Bloom.entries[i]
        val n=g.bag[i]+if(includeHeld && g.fragrance?.flowers?.contains(i)==true)1 else 0
        Row(Modifier.width(116.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
            BloomIcon(art,k,Modifier.size(32.dp))
            Column{
                StarText(k.title,14,leaf)
                StarText("$n / $cost",14,if(n>=cost)pond else ForgeSwatch.FrenzyRose.color)
            }
        }
    }
}

@Composable
private fun ColumnScope.FlowerOrders(d:GardenDesk,art:ImageBitmap?,b:BloomGarden){
    var c by remember{mutableStateOf(BloomChapter.FIRST)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        for(x in BloomChapter.entries)Key("${x.title} ${b.chapter(x.ordinal)}",Modifier.weight(1f),x==c){c=x}
    }
    StarText("${c.glaze.title}   ·   ${b.chapter(c.ordinal)} / 8 星     每行列出库存和本次交付数量",16,dawn)
    key(c){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
            c.jobs.forEachIndexed{j,ids->
                val i=c.ordinal*4+j
                val level=b.orders[i]
                val ready=b.canSend(i)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    StarText("第 ${j+1} 笺    $level / 3 星",16,leaf,true)
                    Basket(art,b,ids,minOf(3,level+1))
                    Spacer(Modifier.weight(1f))
                    Key(if(level==3)"已交齐" else "交付 · ${40*(level+1)+12*b.rank(BloomSkill.FESTIVAL)} 金",
                        Modifier.width(175.dp),ready,ready){d.send(i,level)}
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ScentShelf(d:GardenDesk,art:ImageBitmap?,b:BloomGarden){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
        StarText("下件 · ${b.fragrance?.title ?: "未安排"}    使用花香 ${b.used} 次    材料数含预留",17,dawn,true)
        Spacer(Modifier.weight(1f))
        Key("取消并退还",enabled=b.scent>=0){d.perfume(-1)}
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        for(k in Perfume.entries){
            val on=b.fragrance==k
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Column(Modifier.weight(1f)){
                    StarText(k.title,18,if(on)dawn else leaf,true)
                    StarText(k.detail,15,pond,lines=2)
                }
                Basket(art,b,k.flowers.toList(),1,true)
                Key(if(on)"已预留" else "下件使用",Modifier.width(130.dp),on,!on && b.canWear(k)){d.perfume(k.ordinal)}
            }
        }
    }
}

@Composable
private fun ColumnScope.GardenStudy(d:GardenDesk,g:BloomGarden){
    var group by remember{mutableIntStateOf(0)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        for((i,name) in listOf("培育","采收","锻造与花笺").withIndex())Key(name,Modifier.weight(1f),i==group){group=i}
    }
    key(group){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            for(k in BloomSkill.entries.drop(4*group).take(4)){
                val n=g.rank(k)
                val price=g.price(k)
                val ready=price in 1..g.pollen
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    StarText("${k.title}  $n/3",17,dawn,true)
                    Box(Modifier.weight(1f)){StarText(k.detail,16,leaf,lines=2)}
                    Key(if(n==3)"已满阶" else "升级 · $price 粉",Modifier.width(158.dp),ready,ready){d.study(k,n)}
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.GardenRules(d:GardenDesk,g:BloomGarden,stamps:Int){
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        val tips=listOf(
            "打开花谱选种。先在相邻两格种焰心牡丹和霜铃花，浇灌全园两次。切到合绽，依次选两格，就能得到霞光莲。",
            "种花可直接点面板，也可近触、指向或看稳花盆后，按扳机、握键或捏合确认。点同一格可取消配对。只看不会采花。",
            "契约中每件精饰到第六锤，全园自动生长一轮并存一滴花露。也可以在下方用印章补充花露。每滴可让整片花圃前进一轮。",
            "合绽只认上下左右。移栽可对调花位。合绽时两朵原花都会收入花袋。新花第一次采收后，今后可直接种。",
            "交付花笺可得金币、印章和花粉。每笺有三阶，分别需要每种材料一、二、三朵。八星解锁本章釉色。",
            "调香一次只为一件作品预留花材，改配时旧材料退回。花圃、种类和研习在所有存档间共享。"
        )
        tips.forEachIndexed{i,t->StarText("${i+1}  $t",16,if(i==0)dawn else leaf,lines=4)}
    }
    Key("花 1 枚印章换 ${g.rate} 滴露",Modifier.fillMaxWidth(),enabled=stamps>0 && g.dew<=999999-g.rate,click=d::exchange)
}
