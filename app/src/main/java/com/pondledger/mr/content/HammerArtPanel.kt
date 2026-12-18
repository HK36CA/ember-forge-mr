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

@Composable
internal fun HammerArtPanel(s:ForgeSession,leave:()->Unit,initialArt:HammerArt?=null){
    val book=s.account.bench
    val tool=s.account.equippedSkin(SkinSlot.HAMMER).variant
    val home=HammerArt.entries[tool/3]
    val chosen=book.chosenArt
    val next=chosen ?: home
    var a by remember(initialArt){mutableStateOf(initialArt ?: next)}
    GuideFocus(when(a){
        HammerArt.THUNDER,HammerArt.CAPACITOR->"stormArt"
        HammerArt.LINE,HammerArt.FLOWER->"kiteArt"
        HammerArt.RETURNING->"swallowArt"
        else->"arts"
    })
    val rank=a.rank(book)
    val goal=listOf(1,5,12).getOrNull(rank)
    val work=a.practice(book)
    val gold=ForgeSwatch.MenuGold.color
    val cream=ForgeSwatch.MenuCream.color
    SkyPanel{
        Header("云海锤谱","共 ${HammerArt.entries.sumOf{it.rank(book)}}/${HammerArt.entries.size*3} 阶    已使用 ${Integer.bitCount(book.artsUsed)}/${HammerArt.entries.size} 招",leave)
        val volumes=HammerArt.entries.chunked(10)
        val section=a.ordinal/10
        for((line,row) in volumes[section].chunked(5).withIndex()){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                if(line==0)Key("换卷  ${section+1}/${volumes.size}",Modifier.weight(1.35f)){
                    a=volumes[(section+1)%volumes.size].first()
                }else Key("当前锤",Modifier.weight(1.35f),a==home){a=home}
                for(item in row){
                    val n=item.rank(book)
                    Key(item.family+(if(n==0)" ·" else " $n"),Modifier.weight(1f),item==a){a=item}
                }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.width(242.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                for(i in 0..2){
                    val id=a.ordinal*3+i
                    val n=book.training[id]
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        EquipmentPreview(SkinSlot.HAMMER,HammerCraft.colors(id),id,Modifier.width(119.dp).height(39.dp))
                        StarText(HammerCraft[id].title.substringAfter("·")+"  $n 件",15,if("hammer-$id" in s.account.ownedSkins || id==0)gold else cream)
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                StarText("${a.title}   ·   ${rank} 阶     同系精饰 $work 件"+(if(goal!=null)"  /  下阶 $goal 件" else "  ·  已满阶"),19,gold,true)
                StarText(a.effect,17,cream,lines=3)
                StarText("每件上砧锁定招式。普通落锤蓄势 1 点，精准蓄 2 点，满 4 点可用。",16,ForgeSwatch.MenuMuted.color,lines=2)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){
                StarText((if(chosen==null)"随锤 · " else "固定 · ")+next.title+
                    (if(next.rank(book)>0)" ${next.rank(book)} 阶" else "  精饰一件后解锁"),17,gold,true)
            }
            Key("随锤切换",current=chosen==null){
                s.rememberArt(null)
                a=home
            }
            Key(if(rank==0)"尚未解锁" else if(chosen==a)"已固定" else "固定使用 ${a.title}",current=true,enabled=rank>0 && chosen!=a){s.rememberArt(a)}
        }
    }
}
