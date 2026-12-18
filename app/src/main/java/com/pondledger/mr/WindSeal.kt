package com.pondledger.mr

/** Three independent regions of a flying blade. Registered form IDs are permanent. */
internal object WindSeal {
    const val ALL=7
    val forms=40..43
    fun region(lane:Int)=when(lane){0,1->1;2->2;3,4->4;else->0}
    fun add(mask:Int,lane:Int)=mask or region(lane)
    fun target(mask:Int):Int=when{
        mask and 2==0 -> 2
        mask and 1==0 -> 1
        mask and 4==0 -> 3
        else -> 2
    }
    fun pending(mask:Int)=buildString {
        if(mask and 1==0)append("左")
        if(mask and 2==0)append("中")
        if(mask and 4==0)append("右")
    }
}

internal val ForgeGame.kiteBlade get()=phase==Phase.FORGE && look.form in WindSeal.forms
internal val ForgeGame.wingHint get()=if(windMask==WindSeal.ALL)"风印齐" else "风印缺"+WindSeal.pending(windMask)

internal fun ForgeAccount.windDelivery(old:ForgeGame?,next:ForgeGame,delivery:Delivery?):ForgeAccount{
    if(old==null || delivery==null || old.blanks<=next.blanks ||
        old.phase !in listOf(Phase.FORGE,Phase.RELICS) || old.look.form !in WindSeal.forms ||
        old.windMask!=WindSeal.ALL)return this
    return copy(archive=archive.copy(windWorks=(archive.windWorks+1).coerceAtMost(999999)))
}

/** Existing commissions, draft reservations and deliberate form selection retain priority. */
internal fun ForgeGame.vistaLook(vista:WorkshopVista,atlas:StarArchive):BladeLook {
    if(orderSlip!=null || atlas.focus>=0 || atlas.cases.draft>=0)return look
    val first=when(vista){
        WorkshopVista.THUNDER->36
        WorkshopVista.KITE->40
        else->return look
    }
    return look.copy(form=first+((look.seed ushr 31) and 3L).toInt())
}
