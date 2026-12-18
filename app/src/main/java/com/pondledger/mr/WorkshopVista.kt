package com.pondledger.mr

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Environmental choices sit outside all contracts. MR never mounts an opaque shell. */
enum class WorkshopVista(val title:String, val note:String) {
    MR("MR 透视",""),
    HALL("原初炉厅",""),
    AURORA("霜月星台","雪落星仪，金环随极光旋转。"),
    HARBOR("浮云港","云海之上，帆翼风轮乘风而转。"),
    CALDERA("赤曜遗城","玄岩熔脉，金色火星从深谷升起。"),
    FESTIVAL("锦灯水乡","晚风吹起水灯，灯愿满时灯火齐升。"),
    JADE("听瀑翠谷","锦鲤绕着玉台遨游，满愿时聚到台前。"),
    REEF("鲛宫观澜","海底灯台，六种海灵相伴。"),
    PALACE("金阙大典","云上宫城，锦旗与冠冕记下获星成绩。"),
    CLOCK("云上钟城","山谷晨曦，齿轮带动天文钟。"),
    GROVE("鹿鸣金庭","银杏湖畔，三段炉诀收尾会唤来鹿鸣与落叶。"),
    WHALE("云鲸星渡","浮岛云海，薪火接力三连唤来云鲸。"),
    BAZAAR("金沙蜃市","沙海落日，百面夜市的八位买家点亮灯亭，飞毯载着宝箱而来。"),
    PHOENIX("天阶凤阙","登上星渊百层，每闯过一城便点亮一盏宫灯。"),
    THUNDER("雷鸣铸岛","精准三连唤雷。取消定形，普通起炉锻造雷霆卷。"),
    KITE("花溪鸢野","燕子随落锤左右飞，精准连击升空。");

    internal val horizon:ForgeFinish? get() = when(this) {
        AURORA -> ForgeFinish.AURORA
        HARBOR -> ForgeFinish.HARBOR
        CALDERA -> ForgeFinish.CALDERA
        FESTIVAL -> ForgeFinish.FESTIVAL
        JADE -> ForgeFinish.WATERFALL
        REEF -> ForgeFinish.REEF
        CLOCK -> ForgeFinish.CLOCK
        GROVE -> ForgeFinish.GROVE
        WHALE -> ForgeFinish.WHALE
        PHOENIX -> ForgeFinish.PHOENIX
        THUNDER -> ForgeFinish.THUNDER
        KITE -> ForgeFinish.KITE
        BAZAAR -> ForgeFinish.BAZAAR
        PALACE -> ForgeFinish.PALACE
        else -> null
    }
    internal val radiance:Int get() = when(this) {
        AURORA -> 0x53ECFF
        HARBOR -> 0xFFE184
        FESTIVAL -> 0xFF8449
        JADE -> 0x4BFFD9
        REEF -> 0x56EEFF
        CLOCK -> 0xFFCA50
        GROVE -> 0xFFCF38
        WHALE -> 0x63FFFA
        PHOENIX -> 0xFF8E54
        THUNDER -> 0x35CBFF
        KITE -> 0xFF6298
        BAZAAR -> 0xFFCA2F
        PALACE -> 0xFFCA38
        else -> 0xFF661F
    }
    internal val sockets:List<GalleryWorkshop.Lamp> get() {
        if (this==HALL) return GalleryWorkshop.lamps
        val fill=when(this) {
            HARBOR -> 0xFFF6D6
            AURORA -> 0xCCE8FF
            FESTIVAL -> 0xFFD39F
            PHOENIX -> 0xFFF8E4
            THUNDER -> 0xE4F9FF
            KITE -> 0xFFF7E4
            BAZAAR -> 0xFFF3D2
            JADE -> 0xE7FFF9
            REEF,WHALE -> 0xE6F8FF
            PALACE,CLOCK,GROVE -> 0xFFEBC8
            else -> 0xFFE4B4
        }
        return listOf(
            GalleryWorkshop.Lamp("WorkshopKey",Point(-1.25f,3.16f,.72f),fill,1950f,6.5f),
            GalleryWorkshop.Lamp("WorkshopFill",Point(1.55f,2.78f,-.8f),0xFFF0DB,1620f,6f),
            GalleryWorkshop.Lamp("VistaBounce",Point(-.9f,1.38f,-2.95f),radiance,960f,5.6f)
        )
    }
}

/** An open colonnade in room-floor space. The centre is left free for all user-positioned stations. */
internal object SkyPavilion {
    private const val GOLD=0xF6AF38
    private const val STONE=0x374256
    private const val ICE=0x6AB0DE
    private const val GLASS=0x2074C1
    private const val TEAL=0x087D85
    private const val WOOD=0x965B3C
    private const val DARK=0x453449
    private const val SAIL=0xEDE6BA
    private const val FLAG=0xE74128
    val finishes = mapOf(GOLD to ForgeFinish.BRASS,STONE to ForgeFinish.SLATE,ICE to ForgeFinish.STARSILVER,
        GLASS to ForgeFinish.LAPIS,TEAL to ForgeFinish.ENAMEL,WOOD to ForgeFinish.OAK,DARK to ForgeFinish.BLUED)

    private fun radial(a:Double,r:Float,y:Float) = Point(sin(a).toFloat()*r,y,-cos(a).toFloat()*r)

    // Fold the horizon UV at the two side columns. The far side meets the front at the very
    // same texels on both edges. Above and below the painted vista, converge UVs into the poles.
    fun sky(underwater:Boolean=false) = FurnitureSurface().apply {
        val elevations=listOf(-90,-73,-56,-42,-34,-25,-14,0,14,25,34,42,56,73,90)
        fun knot(i:Int,e:Int):Pair<Point,Pair<Float,Float>> {
            val a=(i-32)*PI/32
            val phi=e*PI/180
            val u=(.5+asin(sin(a))/PI).toFloat()
            // Keep a strip of rippled water for the zenith instead of stretching a single scanline.
            val v=if(underwater && e>0)when(e){
                14->.349f
                25->.232f
                34->.158f
                42->.111f
                56->.064f
                73->.026f
                else->.001f
            }else(.5f-e/84f).coerceIn(.001f,.999f)
            val w=((90-kotlin.math.abs(e))/48f).coerceAtMost(1f)
            val point=radial(a,17f*cos(phi).toFloat(),1.45f+17f*sin(phi).toFloat())
            return point to (.5f+(u-.5f)*w to v)
        }
        for(i in 0 until 64) for((lo,hi) in elevations.zipWithNext()) {
            val corners=buildList {
                add(knot(i,lo))
                if(lo != -90) add(knot(i+1,lo))
                add(knot(i+1,hi))
                if(hi != 90) add(knot(i,hi))
            }
            face(corners.map { it.first },corners.map { it.second })
        }
    }

    private fun FurnitureGeometry.skin(c:Int)=surfaces.getOrPut(c) { FurnitureSurface() }
    private fun FurnitureGeometry.band(y:Float,inside:Float,outside:Float,c:Int,n:Int=48) {
        for(i in 0 until n) {
            val a=i*2*PI/n
            val b=(i+1)*2*PI/n
            val p=listOf(radial(a,inside,y),radial(b,inside,y),radial(b,outside,y),radial(a,outside,y))
            skin(c).face(p,listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f))
        }
    }

    private fun FurnitureGeometry.spire(base:Point,c:Int,n:Int,vararg rings:Pair<Float,Float>) {
        val layers=rings.map { (y,r) -> List(n) { k->base+radial(k*2*PI/n,r,y) } }
        val mesh=skin(c)
        for((bottom,top) in layers.zipWithNext()) for(i in 0 until n) {
            val j=(i+1)%n
            mesh.face(listOf(bottom[i],top[i],top[j],bottom[j]),
                listOf(0f to 1f,0f to 0f,1f to 0f,1f to 1f))
        }
        mesh.face(layers.first())
        mesh.face(layers.last().asReversed())
    }

    fun terrace(world:WorkshopVista) = FurnitureGeometry().apply {
        val trim=when(world) {
            WorkshopVista.AURORA,WorkshopVista.REEF,WorkshopVista.WHALE -> GLASS
            WorkshopVista.GROVE,WorkshopVista.CLOCK,WorkshopVista.HARBOR,WorkshopVista.JADE,WorkshopVista.KITE -> TEAL
            WorkshopVista.PHOENIX,WorkshopVista.FESTIVAL,WorkshopVista.PALACE -> 0xAC203E
            WorkshopVista.BAZAAR,WorkshopVista.THUNDER -> GLASS
            else -> DARK
        }
        val floor=when(world){WorkshopVista.KITE,WorkshopVista.HARBOR,WorkshopVista.FESTIVAL,WorkshopVista.PALACE,WorkshopVista.GROVE,WorkshopVista.CLOCK->WOOD; WorkshopVista.PHOENIX,WorkshopVista.WHALE,WorkshopVista.JADE->ICE;WorkshopVista.BAZAAR->TEAL;WorkshopVista.REEF->TEAL;else->STONE}
        val zero=Point(0f,0f,0f)
        spire(zero,trim,48,-.46f to 4.50f,-.17f to 4.90f,-.044f to 4.90f,-.013f to 4.84f)
        spire(zero,floor,24,-.02f to .75f,0f to .75f)
        for((j,r) in listOf(.74f,1.45f,2.20f,2.96f,3.73f,4.46f,4.82f).zipWithNext().withIndex()) {
            band(0f,r.first,r.second,if(j==5)trim else floor)
            band(.0015f,r.first,r.first+.012f,if(j==0 || j==5)GOLD else DARK)
        }
        band(.002f,2.16f,2.19f,GOLD)
        band(.002f,4.57f,4.63f,GOLD)
        for(i in 0 until 24) {
            val a=(i+.5)*PI/12
            val b=a+PI/12
            val p=radial(a,4.43f,0f)
            spire(p,trim,8,-.005f to .113f,.12f to .113f,.19f to .076f,.70f to .075f,.8f to .088f)
            spire(p,GOLD,8,.79f to .092f,.83f to .106f,.87f to .087f,.92f to .035f)
            for(y in listOf(.24f,.77f))
                strut(radial(a,4.43f,y),radial(b,4.43f,y),.064f,.060f,if(y>.5f)GOLD else trim,.008f)
            val edge=if(i%2==0)2.10f else 1.78f
            skin(GOLD).face(listOf(radial(a,1.51f,.002f),radial(a+.052,1.66f,.002f),
                radial(a,edge,.002f),radial(a-.052,1.66f,.002f)))
        }
        for(i in 0 until 8) {
            val a=(i+.5)*PI/4
            val p=radial(a,4.57f,0f)
            spire(p,trim,8,-.09f to .31f,.24f to .29f,.37f to .22f,.99f to .21f)
            spire(p,GOLD,8,.98f to .245f,1.06f to .25f,1.12f to .19f)
            when(world) {
                WorkshopVista.KITE,WorkshopVista.THUNDER,WorkshopVista.WHALE,WorkshopVista.GROVE,WorkshopVista.BAZAAR,WorkshopVista.PHOENIX->{
                    spire(p,TEAL,10,1.1f to .124f,1.265f to .081f,1.309f to .013f)
                    spire(p,GOLD,10,1.104f to .155f,1.154f to .15f)
                }
                WorkshopVista.CLOCK->{
                    spire(p,trim,8,1.11f to .193f,1.21f to .12f,2.34f to .10f,2.42f to .194f)
                    spire(p,GOLD,10,2.38f to .223f,2.49f to .241f,2.54f to .208f)
                    spire(p,TEAL,10,2.92f to .28f,3.10f to .174f,3.43f to .019f)
                    spire(p,GOLD,10,2.887f to .284f,2.94f to .303f)
                    spire(p,GOLD,8,3.34f to .035f,3.56f to .012f)
                    for(d in listOf(-1f,1f))for(z in listOf(-1f,1f))
                        block(p.x+.126f*d,2.72f,p.z+.126f*z,.026f,.40f,.026f,GOLD)
                }
                WorkshopVista.PALACE->{
                    spire(p,trim,10,1.10f to .162f,1.28f to .126f,3.42f to .105f,3.54f to .175f)
                    spire(p,GOLD,10,1.24f to .151f,1.32f to .151f)
                    spire(p,GOLD,10,3.23f to .123f,3.34f to .192f,3.38f to .175f)
                    spire(p,TEAL,8,3.48f to .285f,3.58f to .435f,3.68f to .33f,3.98f to .086f)
                    spire(p,GOLD,8,3.56f to .45f,3.615f to .45f)
                    spire(p,GOLD,8,3.92f to .128f,4.03f to .078f,4.17f to .015f)
                    val next=radial(a+PI/4,4.57f,3.34f)
                    strut(p+Point(0f,3.34f,0f),next,.114f,.144f,trim,.013f)
                    strut(p+Point(0f,3.42f,0f),next+Point(0f,.08f,0f),.035f,.14f,GOLD)
                }
                WorkshopVista.REEF->{
                    // Open pearl crowns. Keep the front sight lines clear of rail and overhead arches.
                    spire(p,ICE,10,1.07f to .19f,1.28f to .128f,1.56f to .086f,1.73f to .11f)
                    spire(p,GOLD,10,1.67f to .13f,1.78f to .16f,1.83f to .17f)
                    for(k in 0 until 6){
                        val angle=a+k*PI/3
                        val foot=p+radial(angle,.073f,1.69f)
                        val bend=p+radial(angle,.238f,1.94f)
                        val tip=p+radial(angle,.31f,2.28f)
                        val scale=skin(TEAL)
                        for(sign in listOf(-1,1)){
                            val side=p+radial(angle+sign*.34,.253f,2.016f)
                            val panel=listOf(foot,bend,side,tip)
                            scale.face(panel)
                            scale.face(panel.asReversed())
                            strut(foot,side,.024f,.024f,GOLD)
                            strut(side,tip,.02f,.02f,GOLD)
                        }
                    }
                }
                WorkshopVista.FESTIVAL -> {
                    spire(p,trim,12,1.10f to .142f,1.24f to .098f,3.34f to .10f,3.54f to .20f)
                    spire(p,GOLD,12,1.21f to .134f,1.31f to .117f)
                    spire(p,TEAL,8,3.53f to .20f,3.65f to .42f,3.68f to .42f,3.81f to .19f,4.12f to .03f)
                    spire(p,GOLD,8,3.63f to .43f,3.67f to .43f)
                    spire(p,GOLD,8,3.98f to .052f,4.11f to .105f,4.27f to .008f)
                    // Catenary between columns. Three lanterns per bay hang from the same samples.
                    var prev=p+Point(0f,3.42f,0f)
                    for(j in 1..12){
                        val q=radial(a+j*PI/48,4.57f,ropeHeight(j))
                        strut(prev,q,.021f,.021f,GOLD)
                        prev=q
                        if(j%3==0 && j<12){
                            strut(q,q+Point(0f,-.27f,0f),.014f,.014f,trim)
                            spire(q,GOLD,10,-.295f to .085f,-.247f to .079f)
                            spire(q,GOLD,10,-.637f to .079f,-.588f to .085f)
                            spire(q,trim,8,-.795f to .034f,-.655f to .012f,-.622f to .025f)
                        }
                    }
                }
                WorkshopVista.JADE -> {
                    spire(p,TEAL,8,1.1f to .158f,1.39f to .138f,2.8f to .10f,3.09f to .15f)
                    spire(p,GOLD,8,2.71f to .153f,2.82f to .155f,2.91f to .216f)
                    spire(p,ICE,8,2.91f to .212f,3.32f to .156f,3.68f to .07f)
                    // A corolla opens at the crown. Every blade folds around a raised midrib.
                    for(j in 0..7){
                        val q=a+2*PI*j/8
                        val root=p+Point(0f,2.83f,0f)
                        val tip=root+radial(q,.66f,if(j%2==0).73f else .45f)
                        val mid=root+radial(q,.345f,.40f)
                        val ridge=mid+Point(0f,.09f,0f)
                        for(sign in listOf(-1,1)){
                            val wing=mid+radial(q+sign*PI/2,.134f,0f)
                            for(leaf in listOf(listOf(root,ridge,wing),listOf(wing,ridge,tip))){
                                skin(if(j%2==0)0x2CCE92 else 0x68E1B7).apply{face(leaf);face(leaf.asReversed())}
                            }
                        }
                    }
                }
                WorkshopVista.AURORA -> {
                    spire(p,ICE,6,1.10f to .195f,1.48f to .12f,3.25f to .105f,3.60f to .22f,3.70f to .23f)
                    spire(p,GOLD,8,3.48f to .22f,3.59f to .28f,3.65f to .27f)
                    spire(p,GLASS,6,3.68f to .13f,3.94f to .25f,4.53f to .012f)
                    val b=a+PI/4
                    var prior=p+Point(0f,3.59f,0f)
                    for (j in 1..8) {
                        val next=radial(a+(b-a)*j/8,4.57f,3.59f+.89f*sin(PI*j/8).toFloat())
                        strut(prior,next,.098f,.12f,ICE,.012f)
                        prior=next
                    }
                }
                WorkshopVista.HARBOR -> {
                    spire(p,WOOD,10,1.11f to .16f,1.35f to .112f,3.78f to .092f,4.42f to .048f)
                    spire(p,GOLD,10,3.47f to .122f,3.65f to .105f)
                    spire(p,TEAL,8,4.37f to .082f,4.49f to .122f,4.80f to .01f)
                    val end=radial(a+.28,4.57f,4.18f)
                    strut(p+Point(0f,4.18f,0f),end,.044f,.044f,GOLD)
                    val pennant=listOf(p+Point(0f,4.15f,0f),end+Point(0f,-.03f,0f),
                        radial(a+.12,4.47f,3.45f),radial(a+.055,4.55f,3.67f))
                    skin(if(i%2==0)FLAG else SAIL).apply { face(pennant);face(pennant.asReversed()) }
                }
                else -> {
                    for(j in -1..1) {
                        val q=radial(a+j*.068,if(j==0)4.7f else 4.87f,0f)
                        val h=if(j==0)3.5f+.37f*(i%3) else 2.5f+.31f*((i+j+3)%3)
                        spire(q,DARK,5,.46f to .21f,1.49f to .26f,h-.40f to .21f,h+.22f to .017f)
                        spire(q,GOLD,5,h-.56f to .22f,h-.48f to .232f)
                    }
                }
            }
        }
    }

    fun lit(world:WorkshopVista) = FurnitureGeometry().apply {
        val hue=world.radiance
        band(.0018f,2.22f,2.24f,hue)
        band(.0022f,4.71f,4.74f,hue)
        for(i in 0 until 8) {
            val a=(i+.5)*PI/4
            val p=radial(a,4.57f,0f)
            when(world) {
                WorkshopVista.KITE,WorkshopVista.THUNDER,WorkshopVista.WHALE,WorkshopVista.GROVE,WorkshopVista.BAZAAR,WorkshopVista.PHOENIX->{
                    spire(p,0xFFF5AB,8,1.163f to .114f,1.243f to .099f)
                }
                WorkshopVista.CLOCK->{
                    spire(p,if(i%2==0)0xFFDB88 else 0x7DF3FF,12,2.51f to .13f,2.72f to .177f,2.91f to .13f)
                    spire(p,hue,8,1.26f to .126f,1.305f to .126f)
                }
                WorkshopVista.PALACE->{
                    spire(p,0xFFE988,8,3.02f to .112f,3.08f to .115f)
                    spire(p,hue,8,3.79f to .262f,3.83f to .236f)
                    spire(p,0xFFB046,8,1.38f to .132f,1.43f to .131f)
                }
                WorkshopVista.REEF->{
                    val light=if(i%2==0)0xFFE996 else 0xA8FDFF
                    spire(p,light,16,1.79f to .04f,1.84f to .133f,1.94f to .161f,
                        2.02f to .141f,2.08f to .108f,2.113f to .03f)
                    spire(p,hue,10,1.28f to .134f,1.33f to .135f)
                    spire(p,hue,10,1.45f to .11f,1.49f to .108f)
                }
                WorkshopVista.FESTIVAL->{
                    for(j in listOf(3,6,9)){
                        val q=radial(a+j*PI/48,4.57f,ropeHeight(j))
                        spire(q,if(j==6)0xFFCB51 else 0xFF452F,12,-.59f to .08f,-.53f to .138f,
                            -.44f to .151f,-.35f to .138f,-.29f to .08f)
                        spire(q,0xFFE591,12,-.455f to .153f,-.43f to .153f)
                    }
                }
                WorkshopVista.JADE -> {
                    spire(p,hue,10,1.21f to .156f,1.32f to .16f)
                    spire(p,0xFFE887,10,3.34f to .07f,3.63f to .122f,3.91f to .011f)
                }
                WorkshopVista.AURORA -> {
                    spire(p,hue,6,1.30f to .158f,1.40f to .148f)
                    spire(p,hue,6,3.87f to .246f,3.98f to .248f)
                    spire(radial(a-PI/8,4.57f,4.02f),hue,6,0f to .005f,.29f to .107f,.46f to .012f)
                }
                WorkshopVista.HARBOR -> {
                    spire(p,hue,12,1.17f to .169f,1.43f to .14f,1.48f to .108f)
                    spire(p,hue,8,3.39f to .116f,3.46f to .118f)
                }
                else -> {
                    val h=3.5f+.37f*(i%3)
                    for(j in listOf(-1,1)) {
                        val rail=radial(a+j*.024,4.48f,1.08f)
                        val bend=radial(a+j*.021,4.48f,2.20f)
                        strut(rail,bend,.026f,.026f,hue)
                        strut(bend,radial(a,4.54f,h-.27f),.024f,.022f,hue)
                    }
                    spire(radial(a,4.35f,1.62f),0xFFD159,5,0f to .01f,.38f to .115f,.84f to .005f)
                }
            }
        }
    }

    private fun ropeHeight(j:Int)=3.42f-.43f*sin(j*PI/12.0).toFloat()

    fun lantern()=FurnitureGeometry().apply{
        val zero=Point(0f,0f,0f)
        spire(zero,GOLD,12,-.228f to .097f,-.18f to .092f)
        spire(zero,GOLD,12,.18f to .09f,.23f to .098f)
        spire(zero,FLAG,8,-.48f to .032f,-.34f to .021f,-.23f to .009f)
        spire(zero,GOLD,8,-.33f to .031f,-.30f to .034f,-.27f to .029f)
        for(i in 0 until 8){
            val t=i*PI/4
            for(side in listOf(-1,1)){
                strut(radial(t,.094f,.19f*side),radial(t,.183f,.107f*side),.015f,.015f,GOLD)
                strut(radial(t,.183f,.107f*side),radial(t,.196f,0f),.014f,.014f,GOLD)
            }
        }
    }

    fun silk(rgb:Int)=FurnitureGeometry().apply{
        spire(Point(0f,0f,0f),rgb,16,-.186f to .092f,-.103f to .177f,0f to .191f,.103f to .177f,.186f to .092f)
    }

    fun jewel(rgb:Int) = FurnitureGeometry().apply {
        spire(Point(0f,0f,0f),rgb,10,-1f to .04f,-.68f to .65f,-.23f to .96f,
            .23f to .96f,.68f to .65f,1f to .04f)
    }

    /** Sailcloth turns about its own local Z. Both surfaces are visible from the observation deck. */
    fun windwheel() = FurnitureGeometry().apply {
        for(i in 0 until 6) {
            val a=i*PI/3
            fun tip(x:Float,y:Float,z:Float=0f) = Point((cos(a)*x-sin(a)*y).toFloat(),
                (sin(a)*x+cos(a)*y).toFloat(),z)
            strut(tip(.04f,0f),tip(1.18f,0f),.049f,.045f,GOLD)
            val path=listOf(tip(.30f,0f),tip(1.14f,0f),tip(1.04f,.41f,-.14f),tip(.32f,.104f,-.055f))
            skin(if(i%2==0) SAIL else FLAG).apply { face(path);face(path.asReversed()) }
            strut(tip(.95f,0f,.01f),tip(.87f,.335f,-.108f),.036f,.034f,TEAL)
        }
        block(0f,0f,0f,.22f,.22f,.24f,TEAL,.028f)
    }
}
