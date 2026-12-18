package com.pondledger.mr

/** A crest belongs to the slot, including when it has no contract yet. */
internal data class SlotBadge(val icon:Int, val suffix:Int, val starred:Boolean=false) {
    val title get()=crests[icon]+titles[suffix]
    fun encode()=icon+16*suffix+if(starred)256 else 0

    companion object {
        val crests=listOf("朝阳","潮珠","青木","赤焰","霜雪","幻蝶","流沙","蓝鲸","绯莲","弦月","紫龙","丹冠")
        val titles=listOf("初行","拾贝","守望","试炼","远征","逐星","漫游","巡航","珍藏","寻宝","登顶","无尽")
        fun initial(slot:Int)=SlotBadge(slot%crests.size,slot%titles.size)
        fun decode(slot:Int,code:Int):SlotBadge{
            val icon=code and 15
            val suffix=(code shr 4) and 15
            if(code !in 0..511 || icon !in crests.indices || suffix !in titles.indices)return initial(slot)
            return SlotBadge(icon,suffix,code>=256)
        }
    }
}
