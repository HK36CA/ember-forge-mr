package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Local +Z faces the viewer. Feathers are closed, cambered meshes with separate tips. */
internal object SunPhoenix {
    private const val RED=0xE61929
    private const val WINE=0x9D1242
    private const val FIRE=0xFF6314
    private const val SUN=0xFFCF34
    private const val MILK=0xFFF1BD
    private const val JEWEL=0x14E2D8
    private const val INK=0x1D143A
    private const val TURQ=0x00868E
    private const val NIGHT=0x31316F
    private const val GOLD=0xEDAF26
    private const val PALE=0xF3DB9D
    private const val TILE=0x00888D
    private const val LACQUER=0xAE1931
    val finishes=mapOf(GOLD to ForgeFinish.BRASS,TILE to ForgeFinish.ENAMEL,NIGHT to ForgeFinish.LAPIS)
    val colors=listOf(0xFFBF16,0x57F8EF,0x7FFF53,0xFF7333,0xB7F3FF,0xFF7EF9,0xFFFF59,0x5BBAFF,0xFF82AA,0xE98AFF)
    val neck=Point(0f,.138f,.162f)
    val rump=Point(0f,-.008f,-.22f)
    val perch=Point(0f,2.66f,-4.76f)
    fun wing(d:Int)=Point(.109f*d,.09f,.043f)
    fun light(i:Int)=Point((i-2)*.38f,2.135f,.31f)
    private val xAxis=Point(1f,0f,0f)
    private val yAxis=Point(0f,1f,0f)
    private val zAxis=Point(0f,0f,1f)

    private fun FurnitureGeometry.skin(c:Int)=surfaces.getOrPut(c){FurnitureSurface()}
    private fun loop(p:Point,u:Point,v:Point,n:Int)=List(n){i->
        val a=2*PI*i/n
        p+u*cos(a).toFloat()+v*sin(a).toFloat()
    }
    private fun FurnitureGeometry.rings(rows:List<List<Point>>,color:(Int)->Int){
        skin(color(0)).face(rows.first().asReversed())
        skin(color(rows.lastIndex-1)).face(rows.last())
        for(k in 1..rows.lastIndex){
            val a=rows[k-1]
            val b=rows[k]
            val surface=skin(color(k-1))
            for(i in a.indices){
                val j=(i+1)%a.size
                surface.face(listOf(a[i],a[j],b[j],b[i]))
            }
        }
    }
    private fun FurnitureGeometry.egg(p:Point,w:Float,h:Float,d:Float,c:Int,n:Int=9){
        val m=if(n<9)4 else 7
        rings(List(m+1){i->
            val a=(i.toDouble()/m-.5)*3.03
            val r=cos(a).toFloat()
            loop(p+zAxis*(d*sin(a).toFloat()),xAxis*(r*w),yAxis*(r*h),n)
        }){c}
    }
    private fun FurnitureGeometry.spindle(p:Point,c:Int,n:Int,vararg pairs:Pair<Float,Float>){
        rings(pairs.map{(y,r)->loop(p+yAxis*y,zAxis*r,xAxis*r,n)}){c}
    }
    private fun FurnitureGeometry.quill(a:Point,b:Point,bend:Point,side:Point,w:Float,base:Int,tip:Int,depth:Float=.22f){
        val axis=(b-a).unit()!!
        val normal=axis.cross(side).unit()!!
        val span=normal.cross(axis)
        val widths=floatArrayOf(.26f,.79f,1f,.80f,.52f,.042f)
        val height=floatArrayOf(0f,.23f,.54f,.75f,.88f,1f)
        rings(List(widths.size){i->
            val t=height[i]
            val r=widths[i]*w
            val p=a+(b-a)*t+bend*(4*t*(1-t))
            loop(p,span*r,normal*(r*depth),6)
        }){i->if(i>=4)tip else base}
    }
    fun breast()=FurnitureGeometry().apply{
        egg(Point(0f,.02f,-.04f),.178f,.168f,.345f,WINE,14)
        egg(Point(0f,.041f,.093f),.179f,.19f,.207f,FIRE,13)
        for(d in listOf(-1f,1f)){
            for(i in 0..3){
                quill(Point(d*.038f,.185f,.163f-i*.011f),Point(d*(.062f+.036f*i),-.153f+.058f*i,.194f-.093f*i),
                    Point(.039f*d,.011f,.091f),xAxis,.049f,if(i%2==0)RED else FIRE,SUN)
            }
            val foot=Point(.077f*d,-.344f,.061f)
            egg(Point(.082f*d,-.112f,-.026f),.068f,.107f,.081f,RED,8)
            strut(Point(.082f*d,-.173f,-.034f),foot,.026f,.026f,SUN)
            for(k in -1..1){
                val tip=foot+Point(k*.042f,-.035f,.105f-.014f*k*k)
                quill(foot,tip,Point(0f,.013f,0f),xAxis,.013f,SUN,INK,.82f)
            }
            quill(foot,foot+Point(0f,-.03f,-.08f),Point(0f,.014f,0f),xAxis,.012f,SUN,INK,.9f)
        }
        egg(Point(0f,.081f,.289f),.064f,.096f,.028f,SUN)
        egg(Point(0f,.092f,.313f),.04f,.066f,.023f,JEWEL)
    }
    fun head()=FurnitureGeometry().apply{
        val throat=listOf(
            Triple(-.057f,-.039f,.101f),Triple(.034f,.009f,.118f),Triple(.108f,.064f,.087f),
            Triple(.182f,.060f,.069f),Triple(.274f,.022f,.074f),Triple(.324f,.043f,.073f))
        rings(throat.map{(y,z,r)->loop(Point(0f,y,z),zAxis*(r*1.11f),xAxis*r,11)}){
            when(it){0,3->SUN;1->FIRE;else->RED}
        }
        egg(Point(0f,.322f,.067f),.098f,.10f,.133f,RED,13)
        egg(Point(0f,.296f,.109f),.093f,.067f,.10f,MILK,12)
        for(d in listOf(-1f,1f)){
            for(i in 0..2){
                quill(Point(.056f*d,.326f,.08f),Point((.154f-i*.018f)*d,.255f+i*.088f,-.188f-i*.043f),
                    Point(.027f*d,.027f,0f),yAxis,.04f,if(i==1)SUN else FIRE,RED)
            }
            egg(Point(.047f*d,.338f,.165f),.052f,.031f,.035f,INK)
            egg(Point(.053f*d,.34f,.185f),.023f,.026f,.019f,JEWEL)
            egg(Point(.054f*d,.339f,.194f),.012f,.02f,.014f,INK,7)
            egg(Point(.059f*d,.35f,.205f),.006f,.006f,.005f,MILK,6)
            quill(Point(.012f*d,.356f,.185f),Point(.121f*d,.413f,.005f),Point(0f,.014f,.03f),yAxis,.019f,SUN,MILK)
        }
        quill(Point(0f,.313f,.149f),Point(0f,.235f,.298f),Point(0f,.041f,.013f),xAxis,.048f,SUN,FIRE,.59f)
        quill(Point(0f,.279f,.164f),Point(0f,.246f,.268f),Point(0f,-.003f,0f),xAxis,.033f,FIRE,INK,.52f)
        for(i in -2..2){
            val tip=Point(.099f*i,.665f-.049f*i*i,-.207f+.026f*i*i)
            quill(Point(.017f*i,.395f,.04f),tip,Point(.011f*i,.059f,.034f),xAxis,.035f,if(i%2==0)SUN else RED,FIRE,.48f)
            egg(tip,.02f,.034f,.019f,if(i%2==0)JEWEL else SUN,7)
        }
    }
    fun pinion(d:Int)=FurnitureGeometry().apply{
        // Three overlapping ranks on each side, with the upper joint carried by the torso.
        val elbow=Point(d*.46f,.183f,.023f)
        quill(Point(0f,.01f,.014f),elbow,Point(0f,.035f,.036f),zAxis,.132f,FIRE,SUN,.52f)
        for(i in 0..10){
            val t=i/10f
            val pivot=elbow*(1f-.83f*t)
            val tip=Point(d*(1.49f-.981f*t+.072f*sin(t*PI).toFloat()),
                .993f-1.39f*t+.052f*t*t,.067f-.697f*t)
            val hue=when(i){0,3,6,9->FIRE;1,4,7->RED;else->WINE}
            val bow=Point(.099f*d,-.124f+.085f*t,-.054f)
            quill(pivot,tip,bow,yAxis,.116f-.031f*t,hue,SUN,.23f)
            // Secondaries cover the bases of the longer, darker primaries.
            val start=pivot*.76f+Point(0f,.013f,.043f)
            val end=pivot+(tip-pivot)*.651f+Point(0f,-.052f,.078f)
            quill(start,end,bow*.57f,yAxis,.092f,if(i%2==0)SUN else FIRE,MILK,.27f)
        }
        for(i in 0..7){
            val u=i/7f
            quill(Point(.041f*d,.01f,.081f),
                Point(d*(.799f-.50f*u),.378f-.608f*u,.115f-.196f*u),
                Point(.029f*d,.076f,.072f),yAxis,.071f,if(i%2==0)RED else WINE,if(i%2==0)SUN else FIRE,.3f)
        }
        for(i in 0..5){
            val t=i/5f
            val p=Point((.11f+t*.39f)*d,.075f+t*.166f,.16f+t*.029f)
            egg(p,.051f,.056f,.023f,SUN,7)
            egg(p+zAxis*.019f,.033f,.036f,.016f,if(i%2==0)TURQ else JEWEL,7)
        }
    }
    fun train()=FurnitureGeometry().apply{
        for(i in -4..4){
            val w=i/4f
            val p=Point(.072f*w,0f,0f)
            val tip=Point(w*1.314f,-1.592f+1.113f*w*w,-.665f+.38f*w*w)
            val bend=Point(.118f*w,-.023f+w*w*.09f,-.313f)
            val color=when(kotlin.math.abs(i)){0,3->RED;1,4->FIRE;else->TURQ}
            quill(p,tip,bend,xAxis,.119f,color,SUN,.28f)
            val eye=p+(tip-p)*.79f+bend*(4f*.79f*.21f)+zAxis*.026f
            egg(eye,.069f,.081f,.029f,SUN,8)
            egg(eye+zAxis*.019f,.051f,.061f,.023f,NIGHT,8)
            egg(eye+zAxis*.036f,.032f,.045f,.017f,JEWEL,8)
        }
    }
    private fun FurnitureGeometry.roof(h:Float,span:Float){
        val rows=listOf(0f,.48f,.82f,1f)
        fun ridge(d:Int,i:Int,t:Float):Point{
            val s=i/8f
            val u=s*s
            return Point(s*span*(.55f+t*.45f),h+span*(.54f*(1f-t)*(1f-t)+.234f*u*u*(.26f+t*.74f)),
                d*span*(.084f+.469f*t))
        }
        for(d in listOf(-1,1)){
            for(i in -8..7){
                for((a,b) in rows.zipWithNext()){
                    val patch=listOf(ridge(d,i,a),ridge(d,i,b),ridge(d,i+1,b),ridge(d,i+1,a))
                    skin(if(i%2==0)TILE else TURQ).face(if(d==1)patch else patch.asReversed())
                    skin(NIGHT).face((if(d==1)patch.asReversed() else patch).map{it-yAxis*.038f})
                }
                val left=ridge(d,i,1f)
                val right=ridge(d,i+1,1f)
                skin(GOLD).face(listOf(left,right,right-yAxis*.064f,left-yAxis*.064f))
                if(i%2==0)egg(left,.029f,.026f,.033f,SUN,6)
            }
            for((a,b) in rows.zipWithNext()){
                for(k in listOf(-8,8)){
                    val p=ridge(d,k,a)
                    val q=ridge(d,k,b)
                    strut(p,q,.041f,.047f,GOLD)
                }
            }
            for(k in listOf(-1,1)){
                val corner=ridge(d,8*k,1f)
                quill(corner,corner+Point(.153f*k,.203f,.098f*d),Point(.034f*k,-.032f,.023f*d),yAxis,.047f,GOLD,SUN,.59f)
            }
        }
        val y=h+span*.54f
        block(0f,y,0f,1.26f*span,.09f,.189f*span,GOLD,.01f)
        for(d in listOf(-1f,1f)){
            egg(Point(d*.601f*span,y+.051f,0f),.053f,.11f,.051f,SUN,7)
        }
    }
    private fun FurnitureGeometry.sunCrest(){
        // Open lattice strip ahead of the red upper lintel, below the second eave.
        val center=Point(0f,3.157f,.303f)
        for(d in listOf(-1,1)){
            val dy=.096f*d
            rail(0f,center.y+dy,.296f,1.246f,.017f,GOLD,6)
            for(j in 0..3){
                val a=.18f+j*.103f
                val p=center+xAxis*(a*d)
                val q=p+xAxis*(.105f*d)
                val peak=p+Point(.052f*d,if(j%2==0).065f else -.065f,0f)
                strut(p,peak,.018f,.021f,SUN)
                strut(peak,q,.018f,.021f,SUN)
            }
            val corner=center+xAxis*(.579f*d)
            egg(corner,.048f,.062f,.032f,GOLD,7)
            egg(corner+zAxis*.024f,.032f,.038f,.017f,JEWEL,7)
        }
        for(j in 0..11){
            val a=PI*j/6.0
            val d=Point(cos(a).toFloat(),sin(a).toFloat(),0f)
            val l=Point(-d.y,d.x,0f)
            val tip=center+d*(if(j%2==0).194f else .157f)
            val p=center+d*.067f
            skin(SUN).face(listOf(p-l*.036f,tip,p+zAxis*.05f))
            skin(GOLD).face(listOf(p+zAxis*.05f,tip,p+l*.036f))
        }
        egg(center+zAxis*.043f,.117f,.117f,.039f,GOLD,10)
        egg(center+zAxis*.072f,.085f,.085f,.032f,NIGHT,10)
        egg(center+zAxis*.091f,.055f,.055f,.024f,JEWEL,10)
    }
    fun gate()=FurnitureGeometry().apply{
        block(0f,.115f,0f,2.32f,.23f,.828f,PALE,.042f)
        block(0f,.237f,0f,2.23f,.041f,.783f,GOLD)
        block(0f,.586f,0f,2.092f,.677f,.612f,LACQUER,.036f)
        block(0f,.944f,0f,2.256f,.109f,.793f,PALE,.024f)
        for(k in -2..2){
            val x=k*.389f
            val p=Point(x,.574f,.316f)
            for(d in listOf(-1f,1f)){
                strut(p+yAxis*.263f,p+xAxis*(.159f*d),.033f,.036f,GOLD)
                strut(p-yAxis*.263f,p+xAxis*(.159f*d),.033f,.036f,GOLD)
            }
            egg(p,.074f,.105f,.047f,TILE,7)
        }
        for(d in listOf(-1f,1f)){
            val base=Point(d*.972f,1.001f,0f)
            spindle(base,PALE,8,0f to .147f,.152f to .136f,.268f to .093f)
            spindle(base,LACQUER,10,.221f to .092f,1.48f to .084f)
            for(y in listOf(.25f,1.293f,1.446f))spindle(base,GOLD,10,y to .106f,y+.055f to .107f)
            strut(base+Point(0f,1.112f,0f),base+Point(-d*.372f,1.461f,0f),.077f,.093f,TILE)
        }
        block(0f,2.486f,0f,2.174f,.193f,.43f,LACQUER,.018f)
        block(0f,2.395f,0f,2.19f,.046f,.462f,GOLD)
        roof(2.583f,1.23f)
        block(0f,3.058f,0f,1.306f,.36f,.561f,LACQUER,.024f)
        sunCrest()
        roof(3.251f,.916f)
        spindle(Point(0f,3.768f,0f),GOLD,10,0f to .14f,.102f to .058f,.153f to .102f,.397f to .008f)
        for(i in 0..4){
            val p=light(i)
            strut(p+yAxis*.131f,p+Point(0f,.324f,-.117f),.018f,.02f,GOLD)
            val parts=List(12){j->
                val a=j*PI/6
                val r=if(j%2==0).188f else .112f
                p+Point(r*sin(a).toFloat(),r*cos(a).toFloat(),0f)
            }
            for(j in parts.indices){
                val a=parts[j]
                val b=parts[(j+1)%parts.size]
                skin(GOLD).face(listOf(b,a,p+zAxis*.054f))
                skin(LACQUER).face(listOf(a,b,p-zAxis*.05f))
            }
            egg(p+zAxis*.052f,.084f,.095f,.037f,NIGHT,7)
            spindle(p,LACQUER,6,-.382f to .045f,-.219f to .019f,-.163f to .025f)
        }
    }
    fun roost()=FurnitureGeometry().apply{
        val p=Point(0f,0f,0f)
        spindle(p,PALE,12,-.71f to .11f,.721f to .27f,1.418f to .162f,1.82f to .226f)
        spindle(p,NIGHT,12,1.137f to .224f,1.467f to .194f,1.742f to .237f)
        for(y in listOf(1.113f,1.691f))spindle(p,GOLD,12,y to .242f,y+.036f to .261f,y+.07f to .246f)
        for(i in 0..7){
            val a=i*PI/4
            val r=Point(sin(a).toFloat(),0f,cos(a).toFloat())
            quill(yAxis*1.2f+r*.214f,yAxis*1.622f+r*.212f,r*.034f,xAxis*cos(a).toFloat()-zAxis*sin(a).toFloat(),.052f,GOLD,SUN)
        }
        spindle(p,TILE,16,1.74f to .235f,1.881f to .334f,2.18f to .486f)
        spindle(p,GOLD,16,2.15f to .513f,2.226f to .517f,2.235f to .442f)
        // Tip of each toe is 0.379 m below the animated root.
        spindle(p,LACQUER,20,2.229f to .438f,2.281f to .371f)
        for(i in 0..11){
            val a=i*PI/6
            val side=Point(cos(a).toFloat(),0f,-sin(a).toFloat())
            val r=Point(sin(a).toFloat(),0f,cos(a).toFloat())
            quill(p+yAxis*1.77f+r*.266f,p+yAxis*2.18f+r*.643f,r*.059f-yAxis*.061f,side,.158f,if(i%2==0)RED else FIRE,SUN,.41f)
        }
    }
}
