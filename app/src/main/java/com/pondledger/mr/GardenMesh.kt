package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** Stepped beds lift the far row above the nearer flowers. The front row is closest to +Z. */
internal object GardenMesh{
    val base=Point(anvilTarget.x,AnvilDeck.Y,anvilTarget.z)
    val all=(0..8).toList()
    const val pitch=.158f
    private const val brass=0xFFC03B
    private const val enamel=0x05897D
    private const val wood=0x783E2C
    private const val earth=0x502B25
    private const val slate=0x2C3067
    val local=all.map{i->Point((i%3-1)*pitch,.054f+.041f*(2-i/3),(i/3-1)*pitch)}
    val centers=local.map{p->base+p+Point(0f,.082f,0f)}
    val finishes=mapOf(brass to ForgeFinish.BRASS,enamel to ForgeFinish.JADE,wood to ForgeFinish.HICKORY,slate to ForgeFinish.LAPIS)
    fun target(ray:Aim,b:BloomGarden,eyes:Boolean,see:(Point)->Boolean):Int?{
        // Rank hits on the actual blossom heads. Also accept the exposed rim of the pot.
        var current=Float.MAX_VALUE
        var index:Int?=null
        val radius=if(eyes).077f else .069f
        for(i in all){
            val pot=b.plots[i]
            for(j in 0..1){
                if(j==1 && pot.id<0)break
                val y=if(j==0).044f else headHeight(pot)
                val p=base+local[i]+Point(0f,y,0f)
                val offset=p-ray.origin
                val depth=offset.dot(ray.forward)
                if(depth<=0f || depth>4.5f)continue
                val d=offset-ray.forward*depth
                val miss=d.dot(d)
                if(miss>radius*radius)continue
                val angle=miss/(depth*depth)
                if(angle<current && see(p)){current=angle;index=i}
            }
        }
        return index
    }
    fun headHeight(p:BloomPot)=if(p.ripe).129f else .071f+.016f*p.steps
    private fun FurnitureGeometry.band(x:Float,z:Float,lower:Float,upper:Float,a:Float,b:Float,c:Int,n:Int=12){
        val s=surfaces.getOrPut(c){FurnitureSurface()}
        fun ring(y:Float,r:Float)=List(n){i->
            val theta=2*PI*i/n
            Point(x+r*cos(theta).toFloat(),y,z-r*sin(theta).toFloat())
        }
        val lo=ring(lower,a)
        val hi=ring(upper,b)
        for(i in 0 until n){
            val j=(i+1)%n
            s.face(listOf(lo[i],lo[j],hi[j],hi[i]),listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f))
        }
        s.face(lo.asReversed())
        s.face(hi)
    }
    fun deck()=FurnitureGeometry().apply{
        block(0f,.013f,0f,.409f,.026f,.227f,wood,.005f)
        for(row in 0..2){
            val p=local[row*3+1]
            val h=p.y-.026f
            block(0f,.026f+h/2,p.z,.497f,h,.158f,wood,.005f)
            block(0f,p.y-.009f,p.z,.501f,.014f,.157f,slate)
            for(d in listOf(-1f,1f))block(.245f*d,p.y,p.z,.008f,.011f,.157f,brass)
            block(0f,p.y-.004f,p.z+.076f,.489f,.008f,.007f,brass)
        }
        for(p in local){
            val x=p.x
            val y=p.y
            val z=p.z
            band(x,z,y-.002f,y+.006f,.05f,.049f,brass)
            band(x,z,y+.006f,y+.033f,.045f,.058f,enamel)
            band(x,z,y+.033f,y+.042f,.060f,.06f,brass)
            band(x,z,y+.042f,y+.044f,.052f,.052f,earth)
        }
    }
    fun lock()=FurnitureGeometry().apply{
        band(0f,0f,.0441f,.048f,.053f,.051f,slate)
        for(d in listOf(-1f,1f))strut(Point(-.026f,.052f,d*.021f),Point(.026f,.052f,-d*.021f),.008f,.007f,brass)
    }
    private fun FurnitureGeometry.facet(a:Point,b:Point,c:Point,d:Point,color:Int){
        val s=surfaces.getOrPut(color){FurnitureSurface()}
        s.face(listOf(a,b,c))
        s.face(listOf(b,d,c))
        s.face(listOf(c,b,a))
        s.face(listOf(c,d,b))
    }
    private fun radial(t:Double,d:Float,y:Float)=Point(sin(t).toFloat()*d,y,-cos(t).toFloat()*d)
    fun stem()=FurnitureGeometry().apply{
        band(0f,0f,.0f,.083f,.005f,.0035f,0x208751,6)
        for(i in 0..4){
            val a=2.4*i
            val c=if(i%2==0)0x57E65F else 0x1FA63A
            val p=Point(0f,.012f+i*.007f,0f)
            val tip=radial(a,.047f+i*.002f,.048f+i*.006f)
            val mid=radial(a,.032f,.032f+i*.005f)
            val ridge=mid+Point(0f,.009f,0f)
            for(d in listOf(-1f,1f))facet(p,mid+radial(a+PI/2,d*.013f,0f),ridge,tip,c)
        }
    }

    fun petals(k:Bloom)=FurnitureGeometry().apply{
        val n=k.petals
        val layers=if(k==Bloom.RUBY || k==Bloom.MOON)1 else 2
        val twist=if(k==Bloom.TWIST).51 else if(k==Bloom.DAHLIA).23 else 0.0
        val rim=when(k){
            Bloom.FIRE,Bloom.SUN,Bloom.DAHLIA,Bloom.TWIST->0xFFDB1C
            Bloom.PRISM,Bloom.LAKE->0x1FCBFA
            Bloom.MAGNOLIA,Bloom.ROSE,Bloom.ICE->0xFFF8E2
            Bloom.JADE->0xE0FF22
            else->0xFF69D4
        }
        for(l in 0 until layers)for(i in 0 until n){
            val a=(i+.5*l)*PI*2/n
            val scale=if(l==1).705f else 1f
            val p=radial(a,.008f,.003f+.009f*l)
            val tip=radial(a+twist,.062f*scale,if(l==0).014f else .032f)
            val ridge=radial(a+twist*.46,.039f*scale,.017f+.012f*l)
            for(d in listOf(-1,1)){
                val wing=radial(a+twist*.38+d*2.9/n,.042f*scale,.003f+.015f*l)
                facet(p,wing,ridge,tip,k.tint)
                facet(wing,radial(a+twist*.68+d*1.61/n,.055f*scale,.011f+.014f*l),tip,
                    radial(a+twist,.0645f*scale,tip.y+.002f),rim)
            }
        }
    }
    fun jewel(k:Bloom)=FurnitureGeometry().apply{
        band(0f,0f,0f,.016f,.012f,.021f,k.core,9)
        band(0f,0f,.016f,.031f,.021f,.009f,k.core,9)
        if(k.tier>=1)for(i in 0..5){
            val p=radial(i*PI/3,.027f,.022f)
            band(p.x,p.z,.012f,.029f,.004f,.002f,
                if(k==Bloom.PRISM)listOf(0xFF1430,0xFFB71D,0xEFFA1B,0x0DFF65,0x149CFF,0xFE23EF)[i] else 0xFFFF8F,5)
        }
    }
}
