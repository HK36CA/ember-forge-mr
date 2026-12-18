package com.pondledger.mr.content

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

private val creamKit get()=ForgeSwatch.MenuCream.color
private val goldKit get()=ForgeSwatch.MenuGold.color
private val iceKit get()=ForgeSwatch.FrenzyIce.color

@Composable
private fun SupplyImage(sheet:ImageBitmap?,item:Supply,modifier:Modifier){
    Canvas(modifier){
        val art=sheet ?:return@Canvas
        val n=item.ordinal
        val side=minOf(size.width,size.height).toInt()
        val width=art.width/4
        val height=art.height/2
        drawImage(art,srcOffset=IntOffset(n%4*width,n/4*height),srcSize=IntSize(width,height),
            dstOffset=IntOffset((size.width.toInt()-side)/2,(size.height.toInt()-side)/2),dstSize=IntSize(side,side))
    }
}

@Composable
internal fun TravelKitPanel(s:ForgeSession){
    val a=s.account
    val kit=a.kit
    val g=s.game.takeIf{s.kitAtForge}
    var k by remember{mutableStateOf(s.kitSelection)}
    val n=kit.rank(k)
    val choices=remember(k,n,g?.look){if(k==Supply.DYE && g!=null)g.dyes(n) else emptyList()}
    val res=LocalContext.current.resources
    val sheet by produceState<ImageBitmap?>(null,res){
        value=withContext(Dispatchers.IO){
            BitmapFactory.decodeResource(res,R.drawable.travel_kit,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()
        }
    }
    SkyPanel{
        Header("随身匣","可用 ${a.freeKitPoints} 点   ·   每项成就 1 点   ·   道具 ${kit.ranks.sum()}/24 阶",s::back)
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.width(376.dp).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(7.dp)){
                for(row in Supply.entries.chunked(2)){
                    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        for(item in row){
                            val current=k==item
                            val ink=if(current)ForgeSwatch.MenuDark.color else creamKit
                            Button(onClick={k=item},modifier=Modifier.weight(1f).fillMaxHeight(),
                                colors=ButtonDefaults.buttonColors(containerColor=if(current)goldKit else ForgeSwatch.MenuButton.color,
                                    contentColor=ink)){
                                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,
                                    horizontalArrangement=Arrangement.spacedBy(9.dp)){
                                    SupplyImage(sheet,item,Modifier.size(43.dp))
                                    Column(Modifier.weight(1f)){
                                        StarText(item.title,16,ink,true)
                                        StarText(if(kit.rank(item)>0)"${kit.rank(item)} 阶" else "未解锁",14,ink)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(i in 0..1){
                        val item=Supply.entries.getOrNull(kit.quick[i])
                        Key("快捷${i+1} · ${item?.title ?: "空"}",Modifier.weight(1f),item==k,enabled=n>0){
                            s.pinSupply(i,k)
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(key(k){rememberScrollState()}),verticalArrangement=Arrangement.spacedBy(6.dp)){
                StarText("${k.title}   ·   ${if(n==0)"解锁后" else "$n 阶"}",20,goldKit,true)
                StarText(k.detail(maxOf(1,n)),17,iceKit,true,2)
                val reason=g?.supplyReason(k)
                if(n>0 && g!=null){
                    if(choices.isNotEmpty()){
                        StarText("点选应用到本件，将用掉${g.kitCycle}次数",15,goldKit)
                        for(row in choices.indices.chunked(2)){
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                for(i in row)Button(onClick={s.consume(k,i)},modifier=Modifier.weight(1f).height(65.dp),
                                    colors=ButtonDefaults.buttonColors(containerColor=ForgeSwatch.MenuButton.color,contentColor=creamKit)){
                                    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                                        BladePreview(choices[i],Modifier.fillMaxWidth().height(28.dp))
                                        StarText(choices[i].styleName,14,creamKit)
                                    }
                                }
                                if(row.size==1)Spacer(Modifier.weight(1f))
                            }
                        }
                    } else Key(reason ?: "使用${k.title} · ${g.kitCycle}限一次",Modifier.fillMaxWidth(),reason==null,reason==null){
                        s.consume(k)
                    }
                }
                if(n<3){
                    val cost=kit.cost(k)
                    val can=a.freeKitPoints>=cost
                    if(n>0)StarText("下阶 · ${k.detail(n+1)}",16,creamKit,lines=2)
                    Key(if(can)"${if(n==0)"解锁" else "升阶"} · $cost 点" else "还差 ${cost-a.freeKitPoints} 点",
                        Modifier.fillMaxWidth(),current=can,enabled=can){s.kitUpgrade(k)}
                } else StarText("已满阶",16,goldKit)
                StarText(k.hint,16,creamKit,lines=4)
            }
        }
        StarText("选好道具后，点左下快捷栏可替换。共用一次机会，每日、每港或每场回复，重赛不补。",15,iceKit)
    }
}
