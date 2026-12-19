package com.pondledger.mr

/** The order is also the saved base-three digit for blade, trim and glow. */
internal enum class SealInk(val title:String, val path:List<Int>) {
    FLAME("朱焰", listOf(0,1,2,3)),
    TIDE("碧潮", listOf(4,3,2,1)),
    VOLT("紫电", listOf(1,3,1,2))
}

internal enum class SealStep { CHOOSE, PLAY, RETRY, FINISH }

/** A draft belongs to one sword. Only a finished draft may be signed by the player. */
internal data class SealRun(
    val swordId:String,
    val step:SealStep=SealStep.CHOOSE,
    val stage:Int=0,
    val inks:List<SealInk> = emptyList(),
    val hits:Int=0,
    val centers:Int=0,
    val total:Int=0,
    val serial:Int=0,
    val last:DojoMark?=null,
    val chain:Int=0,
    private val chainAtStart:Int=0,
    private val leftAt:Long= -1L,
    private val rightAt:Long= -1L
) {
    val need get()=stage+1
    val lane get()=inks.getOrNull(stage)?.path?.get(hits.coerceAtMost(3)) ?: 2
    val code get()=digit(0)*9+digit(1)*3+digit(2)
    private fun digit(index:Int)=inks.getOrNull(index)?.ordinal ?: 0
    val rank get()=when(total){
        12 -> "无瑕"
        in 9..11 -> "精刻"
        in 6..8 -> "初成"
        else -> "锻造中"
    }

    fun choose(ink:SealInk):SealRun {
        if(step!=SealStep.CHOOSE)return this
        return copy(step=SealStep.PLAY,inks=inks+ink,last=null,chainAtStart=chain)
    }

    fun mark(event:DojoMark):SealRun {
        if(step!=SealStep.PLAY || event.group==null)return this
        // Input uses monotonic elapsed milliseconds. Neither bad coordinates nor a
        // diagnostic (which may arrive ahead of buffered contact) advances the clocks.
        if(event.at !in 0L..(Long.MAX_VALUE/1_000_000L) || event.at<=maxOf(leftAt,rightAt))return this
        if(!event.x.isFinite() || !event.z.isFinite() || event.distance>.5f)return this
        if(event.fault!=null)return copy(last=event.copy(center=false,eye=false))
        val previous=if(event.left)leftAt else rightAt
        if(previous>=0L && event.at-previous<ForgeCadence.MIN_STRIKE_MS)
            return copy(last=DojoMark(event.at,event.source,fault=DojoFault.DOUBLE))

        val point=if(event.center)1 else 0
        val scored=copy(hits=hits+1,centers=centers+point,total=total+point,
            serial=serial+1,last=event,chain=if(event.center)chain+1 else 0,
            leftAt=if(event.left)event.at else leftAt,rightAt=if(event.left)rightAt else event.at)
        return when {
            scored.hits<4 -> scored
            scored.centers<need -> scored.copy(step=SealStep.RETRY)
            stage==2 -> scored.copy(step=SealStep.FINISH)
            else -> scored.copy(step=SealStep.CHOOSE,stage=stage+1,hits=0,centers=0)
        }
    }

    /** Only roll back this fire. The input clocks stay live across a retry. */
    fun retry():SealRun {
        if(step==SealStep.CHOOSE)return this
        return copy(step=SealStep.CHOOSE,inks=inks.take(stage),hits=0,centers=0,
            total=total-centers,serial=serial+1,last=null,chain=chainAtStart)
    }
}
