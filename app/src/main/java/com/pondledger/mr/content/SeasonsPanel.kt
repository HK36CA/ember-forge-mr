package com.pondledger.mr.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pondledger.mr.*
import com.pondledger.mr.theme.ForgeSwatch

private val sunInk get()=ForgeSwatch.MenuGold.color
private val moonInk get()=ForgeSwatch.FrenzyIce.color
private val pageInk get()=ForgeSwatch.MenuCream.color

@Composable
internal fun SeasonsPanel(s:ForgeSession){
    val book=s.account.archive.seasons
    val game=s.game.takeIf{s.seasonsAtTable}
    val order=game?.orderSlip
    var index by remember{mutableIntStateOf(order?.id ?: book.next((0..3).firstOrNull{!book.finale(it)} ?:0))}
    var tab by remember{mutableIntStateOf(0)}
    val q=SeasonOrder.all[index]
    val family=q.season
    val known=book.complete(index)
    val atForge=game?.phase==Phase.FORGE
    val active=atForge && order?.id==index
    val preview=remember(q,game?.look,atForge){
        if(atForge && order==q)q.style(game.look) else q.preview()
    }
    SkyPanel{
        Header("四时宝鉴","已落款 ${book.count}/32    结局 ${SeasonOrder.all.count{it.chapter==3 && book.complete(it.id)}}/8    选料前接单",s::back)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            for(f in Almanac.entries){
                val n=(0..7).count{book.complete(8*f.ordinal+it)}
                Key("${f.title}  $n/8",Modifier.weight(1f),tab==0 && family==f){
                    tab=0
                    index=if(order?.season==f)order.id else book.next(f.ordinal)
                }
            }
            Key("季印搭配",Modifier.weight(1f),tab==1){tab=1-tab}
        }
        if(tab==1)SeasonPair(s,book)
        else Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.width(301.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                repeat(4){part->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                        val i=8*family.ordinal+2*part
                        StarText(family.chapters[part],17,if(part==q.chapter)sunInk else pageInk,true)
                        repeat(2){side->
                            val id=i+side
                            val suffix=when{
                                order?.id==id->"接取"
                                book.complete(id)->"已成"
                                book.open(id)->"可接"
                                else->"锁"
                            }
                            Key((if(side==0)"昼 " else "夜 ")+suffix,Modifier.weight(1f),id==index){index=id}
                        }
                    }
                }
                StarText(if(known && q.chapter==3)if(index%2==0)family.dayEnd else family.nightEnd else family.opener,
                    15,if(known && q.chapter==3)sunInk else pageInk,lines=4)
            }
            key(index){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    StarText("${q.title}   ${preview.formName}   ${preview.styleName}",18,sunInk,true)
                    BladePreview(preview,Modifier.fillMaxWidth().height(64.dp))
                    StarText(q.brief,16,moonInk,true,2)
                    val missing=if(active)q.missing(game) else null
                    when{
                        active->{
                            Key(if(missing!=null)"还需 · $missing" else "给本件落款",Modifier.fillMaxWidth(),missing==null,missing==null,s::seasonSign)
                            StarText("落款后保留作品，用工单指定的器型与纹样，沿用当前釉色和宝石。",15,lines=2)
                        }
                        atForge && order!=null->Key("回到本件 · ${order.title}",current=true){index=order.id}
                        game?.seasonOrder== -2->StarText("本件已落款。返回锻造台可继续加工，或自行选择去向。",16,moonInk,lines=2)
                        !book.open(index)->StarText("完成上一幕的昼或夜工单即可开启。",16,moonInk)
                        game?.phase==Phase.MATERIAL->{
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                Key(if(order==q)"继续选料" else "接单 · 用${q.method.title}",Modifier.weight(1f),true){s.seasonSelect(index)}
                                if(order!=null)Key("取消接单"){s.seasonSelect(-1)}
                            }
                            StarText("请取${q.ore.title}，用料或火候不符会跳过本单。",15)
                        }
                        else->StarText("契约选料时，点「四时工单」。完成昼夜任一路可开启下一幕。",16,lines=2)
                    }
                    StarText(if(known)"已落款 · ${q.seal.title} ${book.rank(q.seal)} 阶，重做可定向制作。"
                        else "首次落款 · ${q.seal.title}升一阶   金币 +${q.payment}   印章 +1",15,sunInk,lines=2)
                    val reward=StarGlaze.entries[family.glaze]
                    StarText("终幕赠釉色「${reward.title}」。预览展示专属釉色，实际按上砧时的选色。",15,lines=2)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SeasonPair(s:ForgeSession,book:SeasonBook){
    var item by remember{mutableStateOf(SeasonSeal.entries.firstOrNull{book.rank(it)>0} ?: SeasonSeal.BUD)}
    val n=book.rank(item)
    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(351.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            for(pair in SeasonSeal.entries.chunked(2)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(k in pair)Key("${k.side} · ${k.title}  ${book.rank(k)}/4",Modifier.weight(1f),k==item){item=k}
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            StarText("${item.season.title} · ${item.side}   ${item.title}   ${n} 阶",20,sunInk,true)
            StarText((if(n==0)"一阶 · " else "")+item.effect(maxOf(1,n)),16,moonInk,lines=2)
            if(n in 1..3)StarText("下一阶 · ${item.effect(n+1)}",15,lines=2)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                repeat(2){i->
                    val k=SeasonSeal.entries.getOrNull(book.slots[i])
                    Key(if(k==item)"卸下${k.title}" else "替换${k?.title ?: "空位 ${i+1}"}",Modifier.weight(1f),k==item,n>0){
                        s.seasonEquip(i,if(k==item)null else item)
                    }
                }
            }
            StarText(book.harmony,16,sunInk,true,2)
            StarText("每张不同的工单为对应季印升一阶。空位会自动装备，点上方槽位可替换或卸下。下一次上砧生效。",15,lines=3)
        }
    }
}
