package com.pondledger.mr

import java.math.BigInteger

/** The day's single optional commission uses the same blade and tribute tray as normal play. */
data class Commission(
    val title: String,
    val ore: Ore,
    val minGrade: Int,
    val minPrecision: Int,
    val reward: BigInteger
) {
    val requirement: String
        get() = listOfNotNull(
            ore.title,
            if (minGrade > 0) "品级 +$minGrade" else null,
            if (minPrecision > 0) "本剑精准 $minPrecision 锤" else null
        ).joinToString(" · ")

    fun accepts(bladeOre: Int, grade: Int, preciseHits: Int) =
        bladeOre == ore.ordinal && grade >= minGrade && preciseHits >= minPrecision

    companion object {
        private data class Request(val title: String, val ore: Ore, val grade: Int, val hits: Int)
        private val requests = listOf(
            Request("晨钟礼器", Ore.IRON, 1, 0),
            Request("星图刻纹", Ore.SILVER, 0, 1),
            Request("余火祭礼", Ore.CRYSTAL, 2, 1),
            Request("银匠样剑", Ore.SILVER, 2, 0),
            Request("晶灯铭礼", Ore.CRYSTAL, 0, 2),
            Request("守炉徽记", Ore.IRON, 1, 1)
        )

        private val voyageRequests=listOf(
            Request("雾港灯架", Ore.IRON,1,0), Request("盐商信符",Ore.SILVER,1,1),
            Request("石桥通行印",Ore.CRYSTAL,2,2), Request("旅人佩饰",Ore.SILVER,3,1),
            Request("井底星芒",Ore.CRYSTAL,3,2), Request("两地盟约",Ore.IRON,2,2),
            Request("归客家书",Ore.IRON,4,2), Request("天穹仪仗",Ore.CRYSTAL,4,3),
            Request("镜中月",Ore.SILVER,4,2), Request("试火铭牌",Ore.CRYSTAL,5,3),
            Request("故乡之铃",Ore.SILVER,4,4), Request("龙庭贡礼",Ore.IRON,5,4)
        )
        fun forDay(day: Int, quota: BigInteger, express: Boolean = false, envoy: Boolean = false,
                   changes:Int=0, expedition:Boolean=false): Commission {
            val list=if(expedition) voyageRequests else requests
            val index = (day.coerceAtLeast(1) - 1+changes) % list.size
            val request = list[index]
            val grade = request.grade + if (request.grade > 0) (day / 7).coerceIn(0, 2) else 0
            val hits = request.hits + if (request.hits > 0 && day >= 13) 1 else 0
            val percent = 10 + (grade.coerceAtMost(4) * 2) + (hits.coerceAtMost(3) * 3)
            val reward = ((quota * percent.toBigInteger() + 99.toBigInteger()) / 100.toBigInteger()).max(3.toBigInteger())
            val fee = if (envoy) reward.shiftLeft(1) else reward
            if (!express) return Commission(request.title, request.ore, grade, hits, fee)
            val alternate = Ore.entries[(request.ore.ordinal + 1) % Ore.entries.size]
            return Commission("加急·${request.title}", alternate, grade + 2, hits + 2, fee * 3.toBigInteger())
        }
    }
}
