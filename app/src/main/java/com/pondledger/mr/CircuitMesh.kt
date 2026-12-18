package com.pondledger.mr

/** Top-down, -Z at row zero. All dimensions are bench-local, exactly as in the picking frame. */
internal object CircuitMesh {
    const val pitch=.116f
    private const val bronze=0xDD832E
    private const val blue=0x155578
    private const val jet=0x172942
    private const val gold=0xFFC136
    val bands=listOf(0xFF3191,0xFFE347,0x8881FF,0x68FF3A)
    val finishes=mapOf(bronze to ForgeFinish.COPPER,gold to ForgeFinish.BRASS,blue to ForgeFinish.ENAMEL,jet to ForgeFinish.BLUED)
    val base=Point(anvilTarget.x,AnvilDeck.Y,anvilTarget.z)
    val local=List(16){i->Point((i%4-1.5f)*pitch,.062f,(i/4-1.5f)*pitch)}
    val centers=local.map{base+it+Point(0f,.011f,0f)}
    fun project(a:Aim):Int?{
        if(a.forward.y>=-.01f)return null
        val t=(centers[0].y-a.origin.y)/a.forward.y
        if(t<=0f || !t.isFinite())return null
        val p=a.origin+a.forward*t
        val x=(p.x-base.x)/pitch+2f
        val z=(p.z-base.z)/pitch+2f
        if(x<0f || x>=4f || z<0f || z>=4f || !x.isFinite() || !z.isFinite())return null
        return z.toInt()*4+x.toInt()
    }
    fun deck()=FurnitureGeometry().apply{
        block(0f,.0135f,0f,.405f,.027f,.222f,bronze,.006f)
        block(0f,.0385f,0f,.504f,.023f,.504f,jet,.006f)
        for(s in listOf(-1f,1f)){
            block(0f,.051f,s*.243f,.500f,.011f,.013f,gold)
            block(s*.243f,.051f,0f,.013f,.011f,.469f,gold)
            for(i in -8..8){
                val c=if(i%2==0)bronze else blue
                val span=if(i%4==0).016f else .009f
                block(i*.027f,.057f,s*.243f,.012f,.004f,span,c,.001f)
                block(s*.243f,.057f,i*.027f,span,.004f,.012f,c,.001f)
            }
        }
        for(p in local){
            block(p.x,.054f,p.z,.112f,.008f,.112f,bronze,.002f)
            block(p.x,.059f,p.z,.109f,.006f,.109f,blue,.002f)
            block(p.x,.062f,p.z,.100f,.004f,.100f,jet,.001f)
            for(u in listOf(-1f,1f))for(v in listOf(-1f,1f))
                block(p.x+u*.045f,.0645f,p.z+v*.045f,.006f,.003f,.006f,gold,.001f)
        }
    }
    val profiles=listOf(1,3,5,7,15)
    fun profile(mask:Int)=profiles.first{shape->(0..3).any{StarCircuit.spin(shape,it)==mask}}
    fun direction(mask:Int,shape:Int)=(0..3).first{StarCircuit.spin(shape,it)==mask}
    fun path(shape:Int,on:Boolean)=FurnitureGeometry().apply{
        val color=if(on)0x22FFF1 else 0x687FAD
        block(0f,.006f,0f,.020f,.006f,.020f,color)
        for(i in 0..3)if(shape and (1 shl i)!=0){
            val dx=listOf(0,1,0,-1)[i]
            val dz=listOf(-1,0,1,0)[i]
            block(dx*.032f,.006f,dz*.032f,if(dx==0).012f else .049f,.006f,
                if(dz==0).012f else .049f,color,.0015f)
        }
    }
    fun corners(color:Int,r:Float=.044f,y:Float=.007f)=FurnitureGeometry().apply{
        for(s in listOf(-1f,1f))for(t in listOf(-1f,1f)){
            block(s*r,y,t*(r-.008f),.006f,.005f,.022f,color,.001f)
            block(s*(r-.011f),y,t*r,.016f,.005f,.006f,color,.001f)
        }
    }
    fun rivets()=FurnitureGeometry().apply{
        for(u in listOf(-1f,1f))for(v in listOf(-1f,1f)){
            block(u*.034f,.006f,v*.034f,.016f,.007f,.016f,bronze)
            block(u*.034f,.010f,v*.034f,.012f,.004f,.003f,gold,.0006f)
        }
    }
}
