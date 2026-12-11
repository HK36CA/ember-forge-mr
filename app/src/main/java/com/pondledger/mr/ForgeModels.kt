package com.pondledger.mr

import android.util.Log
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Transform
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val iron=0x384856
private val steel=0x8497A3
private val brass=0xC79452
private val shadow=0x26252E
private val ember=0xFF9A36
private val blue=0x50D7C9
private val frenzySteel=run {
    val keys=intArrayOf(0xFF1746,0xFF7605,0xFFEB04,0x13F47D,0x00CCFF,0x7842FF,0xFF28BB)
    IntArray(keys.size*4){i->
        val a=keys[i/4];val b=keys[(i/4+1)%keys.size]
        fun mix(shift:Int):Int {
            val start=(a ushr shift) and 255
            val end=(b ushr shift) and 255
            return (start+(end-start)*(i%4)/4) shl shift
        }
        mix(16) or mix(8) or mix(0)
    }
}

internal class ForgeModels(val root:Entity):AutoCloseable {
    private val meshes=mutableMapOf<String,MeshResource>()
    private val materials=mutableMapOf<Pair<Int,Boolean>,PhysicallyBasedMaterial>()
    private val surfaceLibrary=ForgeFinishLibrary()
    private var closed=false
    private var hammer:ForgeHammer?=null
    private var hammerEcho:ForgeHammer?=null
    var hammerUnavailable=false
        private set
    var echoUnavailable=false
        private set
    private val rings=mutableListOf<Entity>()
    private val sparks=mutableListOf<Entity>()
    private val ores=mutableListOf<Entity>()
    private lateinit var oreFrame:Entity
    private lateinit var trayRoot:Entity
    private lateinit var boardRoot:Entity
    private val owners=mutableMapOf<FurnitureId,Entity>()
    private val stands=mutableMapOf<FurnitureId,Entity>()
    private val standardLegs=mutableMapOf<FurnitureId,Entity>()
    private val kitLegs=mutableMapOf<SkinSlot,Entity>()
    private lateinit var boardTrim:Entity
    private val handles=mutableMapOf<FurnitureId,Entity>()
    private val indicators=mutableMapOf<FurnitureId,LayoutIndicator>()
    private var frames:WorkshopFrames?=null
    private var panelDimensions=0f to 0f
    private var lastHeldWorld:Point?=null
    private var lastGrabbed:FurnitureId?=null
    private var landing:FurnitureId?=null
    private var landedAt=0L
    private class LayoutIndicator(val root:Entity,val edges:List<Entity>,val handles:List<Entity>) {
        var mode=-1
    }
    private var oldOreMode:Boolean?=null
    private var held=-1
    private lateinit var blade:Entity
    var bladeLift:Float=0f
        private set
    private lateinit var spotMarker:Entity
    private lateinit var amberBullseye:Entity
    private lateinit var tealBullseye:Entity
    private var visibleSpot:BladeSpot?=null
    private var lockedColor=false
    private var eyeRing:Entity?=null
    private val eyeSegments=mutableListOf<Entity>()
    private var eyeProgress=-1
    private var ringUnavailable=false
    private var bladeSteel:PhysicallyBasedMaterial?=null
    private lateinit var forgedStyle:SwordSlot
    private lateinit var exhibit:SwordSlot
    private lateinit var sunSigil:Entity
    private lateinit var tideSigil:Entity
    private val counterJewels=mutableListOf<Entity>()
    private val impactRings=mutableListOf<Entity>()
    private var lastOrnament=-1L
    private var lastChain=-1
    private var lastBlessing=Temper.NONE
    private var lastView=-2
    private var boardHidden=false
    private var sampleHammer:ForgeHammer?=null
    private var sampleVariant=-1
    private var hearthLayers=emptyList<Entity>()
    private var hearthTick=-1L
    private val cinders=mutableListOf<Entity>()
    private val dyeMaterials=mutableListOf<PhysicallyBasedMaterial>()
    private val swordFittings=mutableMapOf<Triple<Int,Int,BladeStage>,List<Pair<Int,MeshResource>>>()
    private val rackSlots=mutableListOf<SwordSlot>()
    private val rackTags=mutableListOf<Entity>()
    private lateinit var roomFloor:Entity
    private var smithy:Entity?=null
    private var lampRig:Entity?=null
    private var displayRack:Entity?=null
    private var lastImmersive=false
    private var lastDisplay:List<BladeLook>?=null
    private var lastDisplayFocus=-1
    private var hammerVariant=0
    private val appliedSkins=mutableMapOf<SkinSlot,Int>()
    private val enamel=mutableMapOf<SkinSlot,Entity>()
    private data class FinishTarget(val node:Entity,val finish:ForgeFinish,val originalColor:Int,val workingTool:Boolean)
    private val finishTargets=mutableMapOf<SkinSlot,MutableList<FinishTarget>>()
    private val stationFinish=mutableMapOf<Pair<ForgeFinish,Int>,PhysicallyBasedMaterial>()
    private class SwordSlot(val host:Entity){
        var look:BladeLook?=null
        var stage=BladeStage.BLANK
        var model:Entity?=null
        var face:Entity?=null
        val dyes=mutableMapOf<Int,PhysicallyBasedMaterial>()
    }
    private var lastSerial:Int?=null
    private var strikeAt=0L
    private var glowing=-1
    private var glowOre=-1
    private var hueStep=-1
    private val fireClock=ForgeFireClock()
    private var fireRoot:Entity?=null
    private val fireBatches=mutableMapOf<FireLayer,Entity>()
    private val fireShown=BooleanArray(FireLayer.entries.size)
    private var fireActive=false
    private var lastFireFrame=-1L
    private var sparkOrigin=Point(0f,.118f,0f)
    private var precisionSparks=false
    private var selected=-1
    private var lastAnim=-1L
    private var settled=true
    private lateinit var dragonHead:Entity
    private val dragonRunes=mutableListOf<Entity>()
    private val litRunes=mutableListOf<Entity>()
    private var wasDragon=false
    private var lastRune=-1
    private var dragonAt=0L

    fun build() {
        root.setName("EmberForgeTabletop")
        buildBench()
        meshFurniture(root,"ApronFittings",ForgeFurniture.benchTrim())
        val defaultLayout=WorkshopLayout()
        owners[FurnitureId.BENCH]=root
        for((kind,name) in listOf(FurnitureId.TRAY to "OreCaddy",FurnitureId.BOARD to "LedgerMount",
            FurnitureId.TRIBUTE to "TributeDesk",FurnitureId.RELIC to "RelicKiln")){
            val p=defaultLayout[kind]
            owners[kind]=group(root,name,p.x,p.y,p.z).apply{
                angle(0f,Math.toDegrees(p.yaw.toDouble()).toFloat(),0f)
            }
        }
        trayRoot=owners.getValue(FurnitureId.TRAY)
        boardRoot=owners.getValue(FurnitureId.BOARD)
        meshFurniture(trayRoot,"OreCaddyJoinery",ForgeFurniture.tray())
        for(id in listOf(FurnitureId.TRIBUTE,FurnitureId.RELIC)){
            meshFurniture(owners.getValue(id),"Counter_${id.name}",ForgeFurniture.sideTable(id))
        }
        boardTrim=group(boardRoot,"LedgerBezel",0f,0f,0f)
        meshFurniture(boardTrim,"Bezel",ForgeFurniture.boardTrim())
        for ((kind,owner) in owners) {
            furnitureFootprint(kind)?.let{pad->
                val legs=group(owner,"Stand_${kind.name}",0f,pad.bottom,0f)
                legs.resize(1f,.72f,1f)
                val original=group(legs,"OriginalTrestle",0f,0f,0f)
                standardLegs[kind]=original
                meshFurniture(original,"Legs_${kind.name}",ForgeFurniture.stand(kind))
                stands[kind]=legs
            }
            val p=furnitureHandle(kind,BOARD_TRIM_HEIGHT)
            val grip=group(owner,"LayoutHandle_${kind.name}",p.x,p.y,p.z)
            handles[kind]=grip
            meshFurniture(grip,"Bracket_${kind.name}",ForgeFurniture.handle(kind))
            val outlineParent=if(kind==FurnitureId.BOARD)boardTrim else owner
            val marker=group(outlineParent,"PlacementCorners_${kind.name}",0f,0f,0f)
            val edges=meshFurniture(marker,"Corner_${kind.name}",ForgeFurniture.outline(kind),true)
            // A thin collar on either end responds even when looking straight at the handle.
            val lights=listOf(-1f,1f).map { side->
                val x=side*if(kind==FurnitureId.TRAY).031f else .054f
                cylinder(grip,"GripMarker",x,0f,0f,.005f,if(kind==FurnitureId.TRAY).009f else .010f,blue)
                    .apply { angle(0f,0f,90f);enabled=false }
            }
            marker.enabled=false
            indicators[kind]=LayoutIndicator(marker,edges,lights)
        }
        val stations=stationLocalTargets.mapIndexed { i,p -> group(owners.getValue(stationFurniture[i]),listOf("Anvil","TributePan","RelicFurnace")[i],p.x,0f,p.z) }
        anvil(stations[0])
        buildFrenzy(stations[0])
        buildOrnaments(stations[0])
        spotMarker=group(root,"StrikeTarget",0f,0f,0f)
        fun bullseye(name:String,tint:Int):Entity=group(spotMarker,name,0f,0f,0f).also{e->
            // A dark insulating rim keeps the light ring readable over orange steel.
            torus(e,"StrikeContrast",0f,-.0005f,0f,BladeSpot.RADIUS,.0034f,0x202635)
            torus(e,"StrikeCircle",0f,.0009f,0f,BladeSpot.RADIUS,.00205f,tint,true)
            torus(e,"SightRing",0f,.0005f,0f,.0074f,.00110f,tint,true)
            meshFurniture(e,"Compass$name",ForgeSigils.sight(tint),lit=true)
            val mesh=geometry("StrikeDot"){MeshResource.createCylinder(.0012f,.002f)}
            node(e,"Center",mesh,tint,true)
        }
        amberBullseye=bullseye("GoldTarget",0xFFCF5D)
        tealBullseye=bullseye("LockedTarget",0x41FFE1)
        tealBullseye.enabled=false
        spotMarker.enabled=false
        tribute(group(stations[1],"WeighingScale",0f,0f,0f).apply{resize(1.76f,1.82f,1.76f)})
        furnace(group(stations[2],"CastingVessel",0f,0f,0f).apply{resize(2.02f,2.18f,2.02f)})
        for((i,station) in stations.withIndex()) {
            val color=listOf(ember,0xF9D777,blue)[i]
            val ring=torus(station,"SelectionHalo",0f,.013f,0f,listOf(.324f,.171f,.202f)[i],.004f,color,true)
            if(i==0)ring.resize(1f,1f,.64f)
            ring.enabled=false
            rings+=ring
        }
        buildDragon()
        buildOres()
        roomFloor=group(root,"WorkshopRoomFloor",0f,-.88f,0f)
        buildRack()
        val fleck=ForgeSigils.fleck().surfaces.values.single()
        val emberMesh=shape("ForgingFlake",fleck.points,fleck.triangles,fleck.uvs)
        repeat(14) { i ->
            val spark=node(stations[0],"Spark_$i",emberMesh,if(i%2==0)0xFFE7A0 else ember,true)
            spark.enabled=false
            sparks+=spark
        }
    }
    private fun buildOrnaments(station:Entity) {
        val presentation=group(root,"CollectorTurntable",.059f,.315f,.047f)
        presentation.resize(1.22f,1.22f,1.22f)
        presentation.enabled=false
        exhibit=SwordSlot(presentation)
        fun sign(name:String,solar:Boolean):Entity {
            val host=group(station,name,-.015f,AnvilDeck.Y+.003f,0f)
            meshFurniture(host,name,ForgeSigils.blessing(solar),lit=true)
            host.enabled=false
            return host
        }
        sunSigil=sign("SolarInscription",true)
        tideSigil=sign("TidalInscription",false)
        for(i in 0..2){
            val gem=group(station,"ChainGem$i",-.040f+i*.025f,AnvilDeck.Y+.006f,.116f)
            meshFurniture(gem,"ChainGem$i",ForgeSigils.charge(if(i<2)0x57FFE3 else 0xFFDA48),lit=true)
            gem.enabled=false
            counterJewels+=gem
        }
        for(color in listOf(0xFFD87A,0x64FFF2)){
            val ring=group(station,"ImpactFlash$color",0f,0f,0f)
            meshFurniture(ring,"Fracture$color",ForgeSigils.impact(color),lit=true)
            ring.enabled=false
            impactRings+=ring
        }
    }
    private fun ornaments(state:ForgeSceneState,now:Long,forging:Boolean) {
        val visible=if(!forging || state.frenzyLeft>0) Temper.NONE else when {
            state.ward -> Temper.TIDE
            state.temper==Temper.SUN -> Temper.SUN
            else -> Temper.NONE
        }
        if(visible!=lastBlessing){
            sunSigil.enabled=visible==Temper.SUN
            tideSigil.enabled=visible==Temper.TIDE
            lastBlessing=visible
        }
        val count=if(!forging || state.chain<=0)0 else 1+(state.chain-1)%3
        if(lastChain!=count){
            counterJewels.forEachIndexed{i,e->e.enabled=i<count}
            lastChain=count
        }
        val changed=state.inspected!=exhibit.look || lastView!=state.viewAngle
        if(changed) {
            displaySword(exhibit,state.inspected)
            lastView=state.viewAngle
        }
        if(sampleVariant!=state.previewHammer){
            sampleHammer?.close()
            sampleHammer=null
            sampleVariant=state.previewHammer
            if(sampleVariant in 0..8)try {
                sampleHammer=ForgeHammer(root,bindFinish=::surface,variant=sampleVariant)
            }catch(e:Exception){
                Log.w("EmberForge","Hammer preview unavailable",e)
            }
            lastOrnament=-1L
        }
        if(!changed && now/33L==lastOrnament)return
        lastOrnament=now/33L
        sampleHammer?.let { model ->
            val roll=(now%11200L)*.000560999f
            val orientation=HammerRotation(0f,0f,.644218f,.764842f)*HammerRotation.yaw(roll)
            model.show(HammerPose(Point(.114f,.301f,.065f),orientation))
        }
        if(state.inspected!=null && (changed || lastView<0)){
            // The long axis stays parallel to the worktop so the tip never swings into the viewer.
            val roll=if(lastView<0)(now%16000L)*.0225f else lastView*90f
            exhibit.host.angle(43f+roll,0f,0f)
        }
        if(visible!=Temper.NONE) {
            val glyph=if(visible==Temper.SUN)sunSigil else tideSigil
            glyph.angle(0f,(now%12000L)*(if(visible==Temper.SUN).03f else -.03f),0f)
        }
        if(oreFrame.enabled) {
            val scale=1f+.038f*sin((now%1500L)*.00418879f)
            oreFrame.resize(scale,scale,scale)
        }
    }
    private fun buildBench() {
        meshFurniture(root,"BenchJoinery",ForgeFurniture.benchTop())
        meshFurniture(root,"ForgingTongs",ForgeFurniture.benchTongs())
        surface(ForgeFinish.IRON,box(root,"AnvilBedding",anvilTarget.x-.042f,.002f,anvilTarget.z,.75f,.004f,.354f,0x48454A))
        for(x in listOf(-.433f,.433f))for(z in listOf(-.226f,.226f)){
            val head=cylinder(root,"Rivet",x,.003f,z,.006f,.008f,brass)
            surface(ForgeFinish.BRASS,head)
        }
        surface(ForgeFinish.BRASS,cylinder(root,"TongPin",.221f,.018f,-.180f,.013f,.009f,brass))
    }

    private fun anvil(station:Entity) {
        val body=group(station,"AnvilCasting",0f,0f,0f).apply{resize(AnvilDeck.SCALE_X,AnvilDeck.SCALE_Y,AnvilDeck.SCALE_Z)}
        meshFurniture(body,"ForgedAnvil",ForgeAnvilGeometry.casting(),finishes=ForgeAnvilGeometry.finishes)
        val base=BladeSpot.base
        blade=group(station,"SwordBlank",base.x,base.y,base.z)
        blade.angle(0f,BladeSpot.YAW_DEGREES,0f)
        blade.enabled=false
        forgedStyle=SwordSlot(group(blade,"CommissionedSword",0f,0f,0f))
    }
    private fun tribute(station:Entity) {
        val counter=owners.getValue(FurnitureId.TRIBUTE)
        meshFurniture(counter,"TitheWindow",ForgeStationLandmarks.tributeWindow(),finishes=ForgeStationLandmarks.finishes)
        meshFurniture(counter,"WyrmEye",ForgeStationLandmarks.tributeEye(),lit=true)
        meshFurniture(station,"TributeBalance",ForgeStationVessels.balance(),finishes=ForgeStationVessels.finishes)
    }

    private fun furnace(station:Entity) {
        meshFurniture(owners.getValue(FurnitureId.RELIC),"RelicCabinet",ForgeStationLandmarks.relicCabinet(),
            finishes=ForgeStationLandmarks.finishes)
        meshFurniture(station,"RelicCasting",ForgeStationVessels.kiln(),finishes=ForgeStationVessels.finishes)
        meshFurniture(station,"KilnCore",ForgeStationVessels.kilnLight(),lit=true)
    }

    private lateinit var dragonCrown:Entity
    private val dragonWings=mutableListOf<Entity>()
    private var dragonFrame=-1L
    private var lastAwake=false
    private var lastEcho=false
    private fun buildDragon() {
        dragonHead=group(root,"AshWyrm",0f,.291f,-.145f)
        meshFurniture(dragonHead,"WyrmMask",WyrmSculpture.head(),finishes=WyrmSculpture.finishes)
        meshFurniture(dragonHead,"WyrmEyes",WyrmSculpture.eyes(),lit=true)
        dragonCrown=group(dragonHead,"AwakenedCrown",0f,0f,0f)
        meshFurniture(dragonCrown,"WyrmCrest",WyrmSculpture.ascended(),lit=true)
        for(side in listOf(-1,1)){
            val wing=group(dragonHead,"CloudWing$side",side*.077f,.031f,-.038f)
            meshFurniture(wing,"WingEtching$side",WyrmSculpture.wing(side),finishes=WyrmSculpture.finishes)
            dragonWings+=wing
        }
        dragonHead.enabled=false
        for((i,t) in runeLocalTargets.withIndex()){
            val sign=group(owners.getValue(stationFurniture[i]),"Rune$i",t.x,t.y,t.z)
            sign.angle(-18f,0f,0f)
            meshFurniture(sign,"BronzeSeal",WyrmSculpture.seal(),finishes=WyrmSculpture.finishes)
            meshFurniture(sign,"RuneMark$i",WyrmSculpture.glyph(i),lit=true)
            val halo=group(sign,"ChosenRune",0f,0f,0f)
            meshFurniture(halo,"SealHalo",WyrmSculpture.halo(),lit=true)
            sign.enabled=false
            dragonRunes+=sign
            litRunes+=halo
        }
    }

    private fun updateDragon(state:ForgeSceneState,now:Long){
        if(wasDragon!=state.dragon || lastRune!=state.rune || lastAwake!=state.dragonAwake || lastEcho!=state.waitingForSeal) {
            if(state.dragon) dragonAt=now
            wasDragon=state.dragon
            lastRune=state.rune
            lastAwake=state.dragonAwake
            lastEcho=state.waitingForSeal
            dragonHead.enabled=state.dragon
            dragonCrown.enabled=lastAwake
            dragonRunes.forEachIndexed{i,r->
                r.enabled=state.dragon
                litRunes[i].enabled=i==state.rune
            }
            dragonFrame=-1L
        }
        if(!state.dragon || dragonFrame==now/25L)return
        dragonFrame=now/25L
        val t=((now-dragonAt)/425f).coerceIn(0f,1f)
        val recoil=sin(t*PI).toFloat()*(1f-t)
        val motion=sin((now%2600L)*.00241661f)
        val breath=if(lastAwake).012f else .007f
        dragonHead.move(-.216f,.299f+motion*breath+.047f*recoil,-.146f-.028f*recoil)
        val yaw=when(state.rune){1->27f;2->15f;else->4f}
        dragonHead.angle(-16f+recoil*28f,yaw+3f*motion,-3f*motion)
        val flourish=(if(lastAwake)16f else -2f)+motion*5f+recoil*25f
        dragonWings[0].angle(0f,0f,-flourish)
        dragonWings[1].angle(0f,0f,flourish)
        litRunes.getOrNull(state.rune)?.let { halo ->
            val turn=(now%3600L)*.1f
            halo.angle(0f,0f,if(lastEcho)-2f*turn else turn)
            val pulse=1f+.075f*sin((now%960L)*.006545f)+.23f*(1f-t)
            halo.resize(pulse,pulse,1f)
        }
    }
    private fun buildOres() {
        val names=listOf("Magnetite","StarSilver","DragonCrystal")
        val colors=listOf(0x526575,0xB8D5EC,0xA0E88E)
        for((i,p) in trayOreTargets.withIndex()) {
            torus(trayRoot,"SampleRecess",p.x,.020f,p.z,.051f,.0022f,brass)
            val ore=group(trayRoot,names[i],p.x,p.y,p.z).apply{resize(1.45f,1.45f,1.45f)}
            val mineral=ForgeOreGeometry.core(i)
            val mesh=shape("OreCrystal$i",mineral.points,mineral.triangles,mineral.uvs)
            val finish=listOf(ForgeFinish.MAGNETITE,ForgeFinish.STARSILVER,ForgeFinish.DRAGONCRYSTAL)[i]
            surface(finish,node(ore,"Core",mesh,colors[i],i==2))
            val seam=ForgeOreGeometry.inclusions(i)
            node(ore,"MineralSeam",shape("MineralSeam$i",seam.points,seam.triangles,seam.uvs),ForgeOreGeometry.seamColor(i),true)
            ores+=ore
        }
        oreFrame=group(trayRoot,"OreFocusDiadem",0f,0f,0f)
        meshFurniture(oreFrame,"OreHalo",ForgeSigils.oreHalo(),lit=true)
        oreFrame.enabled=false
    }
    fun heldPosition(position:Point?) {
        val layout=frames ?:return
        if(held !in ores.indices || position==null)return
        val world=layout.bench.world(position)
        lastHeldWorld=world
        val local=layout.tray.localPoint(world)
        ores[held].move(local.x,local.y,local.z)
    }
    fun showHammer(held:HammerPose?,echo:HammerPose?) {
        if(!hammerUnavailable)try{
            if(held!=null && hammer==null)hammer=ForgeHammer(root,bindFinish=::surface,variant=hammerVariant)
            hammer?.show(held)
        }catch(e:Exception){
            hammerUnavailable=true
            runCatching{hammer?.close()}
            Log.e("EmberForge","Hammer could not be displayed. Forging is suspended.",e)
        }
        if(!echoUnavailable)try{
            if(echo!=null && hammerEcho==null)hammerEcho=ForgeHammer(root,echo=true,variant=hammerVariant)
            hammerEcho?.show(echo)
        }catch(e:Exception){
            echoUnavailable=true
            runCatching{hammerEcho?.close()}
            Log.w("EmberForge","Assisted swing echo could not be displayed. Seated assistance is suspended.",e)
        }
    }
    fun showSpot(spot:BladeSpot?,locked:Boolean){
        if(spot!=visibleSpot){
            if((visibleSpot==null)!=(spot==null))spotMarker.enabled=spot!=null
            if(spot!=null)spotMarker.move(spot.center.x,spot.center.y,spot.center.z)
            visibleSpot=spot
        }
        if(locked!=lockedColor){
            amberBullseye.enabled=!locked;tealBullseye.enabled=locked;lockedColor=locked
        }
    }

    /** The segmented cyan sight is exclusive to native eye data. Its plane faces the observer. */
    fun showGaze(mark:GazeMark?) {
        if(ringUnavailable)return
        if(mark==null){
            if(eyeProgress>=0)eyeRing?.enabled=false
            eyeProgress=-1
            return
        }
        try {
            val mesh=geometry("NativeGazeArc"){
                val vertices=ArrayList<Vector3>()
                val indices=ArrayList<Int>()
                for(i in 0..6){
                    val angle=(4f + i*(37f/6f))*(PI/180.0)
                    for(radius in listOf(.017f,.021f))
                        vertices+=Vector3((sin(angle)*radius).toFloat(),(cos(angle)*radius).toFloat(),0f)
                    if(i>0){val n=2*i;indices+=listOf(n-2,n-1,n,n,n-1,n+1,n,n-1,n-2,n+1,n-1,n)}
                }
                MeshResource.createWithMeshModel(model=MeshModel(positions=vertices,triangleIndices=indices,
                    normals=vertices.map{Vector3(0f,0f,1f)}),name="GazeDwellArc")
            }
            val ring=eyeRing ?: group(root,"NativeEyeSight",0f,0f,0f).also{r->
                eyeRing=r
                for(i in 0..7)eyeSegments+=node(r,"DwellSegment$i",mesh,0x3F8790,true).apply{angle(0f,0f,-45f*i)}
                node(r,"GazeCenter",geometry("GazeCenter"){MeshResource.createSphere(.0021f)},0xC0FFF8,true)
            }
            val z=mark.facing
            val x=Point(0f,1f,0f).cross(z).unit() ?:Point(1f,0f,0f)
            val q=HammerRotation.basis(x,z.cross(x),z) ?:return
            val scale=GAZE_RADIUS_MULTIPLIER * (if(mark.small) .68f else 1f)
            ring.components[TransformComponent::class.java]?.apply{
                position=mark.point.vector();quaternion=Quat(q.x,q.y,q.z,q.w);scaleVector=Vector3(scale,scale,scale)
            }
            if(eyeProgress!=mark.steps) {
                for((i,part) in eyeSegments.withIndex()) {
                    if(eyeProgress<0 || (i<eyeProgress)!=(i<mark.steps)) {
                        val tint=if(i<mark.steps)0x75FFF0 else 0x3F8790
                        part.components.set(ModelComponent(mesh,material(tint,true)))
                    }
                }
                if(eyeProgress<0)ring.enabled=true
                eyeProgress=mark.steps
            }
        }catch(e:Exception){
            ringUnavailable=true
            runCatching{eyeRing?.enabled=false}
            Log.w("EmberForge","Eye sight could not be rendered",e)
        }
    }

    fun pose(placement:BenchPlacement) {
        val half=placement.yaw*.5f
        val world=Transform(placement.center.vector(),Quat(0f,sin(half),0f,cos(half)),Vector3.ONE)
        root.components.set(TransformComponent(root.getParent()?.convertTransformFrom(world,null) ?: world))
    }

    /** The SDK parent is shared, but tray and board remain fixed in their own room frames. */
    fun pose(layout:WorkshopFrames,panelWidth:Float,panelHeight:Float) {
        val previous=frames
        val changed=previous==null || previous.bench.center!=layout.bench.center || previous.bench.yaw!=layout.bench.yaw
        if (changed)pose(layout.bench)
        fun applyRelative(entity:Entity,space:BenchPlacement) {
            val center=layout.bench.localPoint(space.center)
            val half=(space.yaw-layout.bench.yaw)*.5f
            val transform=entity.components[TransformComponent::class.java] ?:return
            transform.position=center.vector()
            transform.quaternion=Quat(0f,sin(half),0f,cos(half))
        }
        // The enclosing room and cabinet follow the room anchor, never an individually moved bench.
        val floorY=if(layout.room.center.y in .30f..1.60f)0f else layout.room.center.y-.77f
        applyRelative(roomFloor,BenchPlacement(Point(layout.room.center.x,floorY,layout.room.center.z),layout.room.yaw))
        for((id,owner) in owners){
            val f=layout[id]
            val updated=changed || previous[id].center!=f.center || previous[id].yaw!=f.yaw
            if(updated && id!=FurnitureId.BENCH)applyRelative(owner,f)
            if(id==FurnitureId.TRAY && updated)lastHeldWorld?.takeIf{held in ores.indices}?.let{world->
                val p=f.localPoint(world)
                ores[held].move(p.x,p.y,p.z)
            }
            val legs=stands[id] ?:continue
            val table=id in layout.layout.tableMounted
            if(updated || previous?.layout?.tableMounted!=layout.layout.tableMounted){
                legs.enabled=!table
                val bottom=furnitureFootprint(id)!!.bottom
                val floorHeight=f.center.y+bottom
                // Floor-origin tracking supplies absolute height. Eye-origin sessions use one shared floor estimate.
                val span=if(layout.room.center.y in .30f..1.60f)floorHeight else .77f+f.center.y-layout.room.center.y+bottom
                legs.resize(1f,span.coerceIn(.045f,3.50f),1f)
            }
        }
        frames=layout
        if(panelWidth>0f && panelHeight>0f && (panelDimensions.first!=panelWidth || panelDimensions.second!=panelHeight)) {
            boardTrim.components[TransformComponent::class.java]?.scaleVector=
                Vector3(panelWidth/BOARD_TRIM_WIDTH,panelHeight/BOARD_TRIM_HEIGHT,1f)
            val p=furnitureHandle(FurnitureId.BOARD,panelHeight)
            handles[FurnitureId.BOARD]?.move(p.x,p.y,p.z)
            panelDimensions=panelWidth to panelHeight
        }
    }

    fun showFurnitureEdit(editing:Boolean,hovered:FurnitureId?,grabbed:FurnitureId?,now:Long) {
        if(lastGrabbed!=null && grabbed!=lastGrabbed && editing){landing=lastGrabbed;landedAt=now}
        lastGrabbed=grabbed
        if(!editing || now-landedAt>=380L)landing=null
        for((kind,indicator) in indicators) {
            val mode=when {
                !editing -> 0
                grabbed==kind -> 3
                landing==kind -> 4
                hovered==kind -> 2
                else -> 1
            }
            if(mode==indicator.mode)continue
            indicator.mode=mode
            val color=when(mode){2->0x94FFE2;3->0xFFBF6A;4->0xE7FFE1;else->0x52938E}
            indicator.root.enabled=mode>0
            indicator.handles.forEach{it.enabled=mode>0}
            if(mode>0) for(e in indicator.edges+indicator.handles) {
                val model=e.components[ModelComponent::class.java]
                if(model!=null && model.materials.size>0)model.materials[0]=material(color,true)
            }
            val size=when(mode){2->1.018f;3->1.04f;4->1.022f;else->1f}
            indicator.root.components[TransformComponent::class.java]?.scaleVector=Vector3(size,size,size)
        }
    }
    fun impactAt(benchLocal:Point,precise:Boolean) {
        val anvil=anvilTarget
        sparkOrigin=Point(benchLocal.x-anvil.x,benchLocal.y+.003f,benchLocal.z-anvil.z)
        if(precise!=precisionSparks){
            precisionSparks=precise
            sparks.forEachIndexed{i,spark->
                val hue=if(precise) { if(i%2==0)0xD3FFF4 else 0x71F5DB }
                    else if(i%2==0)0xFFE7A0 else ember
                spark.components[ModelComponent::class.java]?.let{m->if(m.materials.size>0)m.materials[0]=material(hue,true)}
            }
        }
    }
    private fun buildFrenzy(station:Entity){
        val host=group(station,"FrenzyAtAnvil",0f,0f,0f)
        host.enabled=false
        try{
            for(layer in FireLayer.entries){
                val part=meshFurniture(host,"Frenzy_${layer.name}",forgeFireGeometry(layer),lit=true).single()
                part.enabled=false
                fireBatches[layer]=part
            }
            fireRoot=host
        }catch(e:Exception){
            fireBatches.clear()
            if(host.valid)host.destroy()
            Log.w("EmberForge","Anvil fire could not be displayed",e)
        }
    }
    fun suspendFrenzy(){
        fireClock.suspend()
        hideFrenzy()
    }
    private fun hideFrenzy(){
        if(fireActive)fireRoot?.takeIf{it.valid}?.enabled=false
        fireActive=false
        lastFireFrame=-1L
    }
    private fun showFrenzy(frame:ForgeFireFrame?,now:Long){
        if(frame==null){hideFrenzy();return}
        val host=fireRoot?.takeIf{it.valid} ?:return
        if(fireActive && now-lastFireFrame in 0L..21L)return
        lastFireFrame=now
        for((layer,part) in fireBatches){
            val pose=frame.pose(layer)
            val visible=pose!=null
            if(fireShown[layer.ordinal]!=visible){
                part.enabled=visible
                fireShown[layer.ordinal]=visible
            }
            if(pose!=null){
                val transform=part.components[TransformComponent::class.java] ?:continue
                transform.position=Vector3(0f,pose.y,0f)
                transform.scaleVector=Vector3(pose.radius,pose.height,pose.radius)
                transform.eulerAngles=EulerAngles(0f,pose.turn,0f)
            }
        }
        if(!fireActive){host.enabled=true;fireActive=true}
    }
    fun frame(state:ForgeSceneState,now:Long,sceneVisible:Boolean=true) {
        gallery(state)
        if(boardHidden!=state.cleanShot){
            boardHidden=state.cleanShot
            boardRoot.enabled=!boardHidden
        }
        if(state.immersive && hearthTick!=now/50L){
            hearthTick=now/50L
            for((i,layer) in hearthLayers.withIndex()){
                val t=(now%10000L)*.0006283185f
                val size=.958f+.083f*sin((11+i*3)*t+i)+.054f*sin((23-i*2)*t)
                layer.resize(1f,size,1f)
                layer.move(.012f*sin(7*t+i),.779f*(1f-size),0f)
            }
            for((i,cinder) in cinders.withIndex()){
                val t=((now+351L*i)%(1240L+137L*i))/(1240f+137f*i)
                val x=.85f+.084f*(i-5)+.041f*sin(t*6.28f+i)
                cinder.move(x,.861f+.625f*t,-2.865f-.135f*t)
                val size=2.35f*sin(t*PI).toFloat()
                cinder.resize(size+.01f,size*.76f+.01f,size+.01f)
                cinder.angle(0f,0f,47f*sin(8f*t+i))
            }
        }
        val forging=sceneVisible && state.active && !state.materialMode && !state.dragon
        ornaments(state,now,forging)
        val fire=fireClock.frame(forging,state.frenzyLeft,state.frenzySpan,state.strikeSerial,now)
        showFrenzy(if(state.reducedEffects)null else fire,now)
        updateDragon(state,now)
        if(oldOreMode!=state.materialMode || held!=state.heldMaterial || selected!=state.selected){
            oldOreMode=state.materialMode
            val previousHeld=held
            held=state.heldMaterial
            if(previousHeld!=held)lastHeldWorld=null
            ores.forEachIndexed{i,e->
                val p=trayOreTargets[i]
                if(i!=held) e.move(p.x,p.y,p.z)
                // Panel pickup has no physical hand pose. Lift the sample over its own compartment
                // until a live hand pose is available; never assign it a guessed world position.
                else if(lastHeldWorld==null) e.move(p.x,p.y+.052f,p.z)
            }

            oreFrame.enabled=state.materialMode && held<0 && state.selected in ores.indices
            trayOreTargets.getOrNull(state.selected)?.let{oreFrame.move(it.x,it.y,it.z)}
            rings.forEachIndexed{i,e->e.enabled=!state.materialMode && i==state.selected}
        }
        if(selected!=state.selected) {
            selected=state.selected
            rings.forEachIndexed{i,e->e.enabled=!state.materialMode && i==selected}
        }
        val nextGlow=(state.heat.coerceIn(0f,1f)*4).toInt()
        val heatChanged=glowing!=nextGlow
        val nextHue=if(fire==null)-1 else if(state.reducedEffects)0 else (fire.elapsed/100)%frenzySteel.size
        if(heatChanged || glowOre!=state.forgedOre || hueStep!=nextHue){
            glowing=nextGlow;glowOre=state.forgedOre;hueStep=nextHue
            val hue=if(hueStep>=0)frenzySteel[hueStep] else when(glowOre) {
                Ore.SILVER.ordinal -> listOf(0x849FB1,0xAEC1CE,0xCDD2C6,0xEAD4AE,0xFFF1C4)
                Ore.CRYSTAL.ordinal -> listOf(0xA74F5F,0xCA5864,0xE97051,0xFB9C61,0xFFD59B)
                else -> listOf(0xD47548,0xF28B39,0xFFB650,0xFFD169,0xFFEDAA)
            }[glowing]
            val steel=bladeSteel
            if(steel!=null){
                val hot=glowing*.25f
                val stage=forgedStyle.stage
                val dye=forgedStyle.look!!.appearance.body
                val temper=ForgeSteelHeat.at(stage)
                val halo=if(hueStep>=0).94f else (.024f+.14f*hot)*(1f-temper.coverage)
                fun ember(shift:Int):Float{
                    val skin=linearChannel(temper.face,shift)
                    return skin+(linearChannel(temper.edge,shift)-skin)*(.10f+.32f*hot)
                }
                val r=linearChannel(hue,16)
                val g=linearChannel(hue,8)
                val b=linearChannel(hue,0)
                fun base(channel:Float,shift:Int):Float{
                    val neutral=linearChannel(if(stage<=BladeStage.SHAPED)0x98A0A4 else 0xBBC3C8,shift)
                    val metal=neutral*(1f-stage.dye)+(.012f+.985f*linearChannel(dye,shift))*stage.dye
                    val billet=metal*(1f-temper.coverage)+ember(shift)*temper.coverage
                    return billet*(1f-halo)+channel*halo
                }
                fun light(channel:Float,shift:Int)=if(hueStep>=0)channel*.72f
                    else ember(shift)*temper.emission+linearChannel(dye,shift)*(.13f+.065f*hot)*stage.dye
                if(stage<=BladeStage.EDGED){
                    val cooling=1f-.14f*stage.ordinal
                    val gain=if(hueStep>=0)1f else (.84f+.12f*hot)*cooling
                    steel.setBaseColor(Color4(1f,.94f*cooling,.81f*cooling,1f))
                    steel.setEmissiveColor(Color4(gain,gain*(.97f-.07f*stage.ordinal),gain*.86f,1f))
                }else{
                    steel.setBaseColor(Color4(base(r,16),base(g,8),base(b,0),1f))
                    steel.setEmissiveColor(Color4(light(r,16),light(g,8),light(b,0),1f))
                }
                if(heatChanged){
                    steel.setMetallic(.80f-.53f*temper.coverage-.08f*hot)
                    steel.setRoughness(if(stage<=BladeStage.SHAPED).78f else .32f+.10f*hot)
                }
            }
        }
        if(lastSerial!=state.strikeSerial){
            if(lastSerial!=null){ strikeAt=now;settled=false }
            lastSerial=state.strikeSerial
        }
        if(settled || now-lastAnim<16L)return
        lastAnim=now
        val t=((now-strikeAt)/470f).coerceIn(0f,1f)
        val pulse=t/.42f
        if(pulse<1f && !state.reducedEffects){
            val index=if(precisionSparks)1 else 0
            impactRings[1-index].enabled=false
            impactRings[index].apply{
                enabled=true
                move(sparkOrigin.x,sparkOrigin.y+.004f+.008f*pulse,sparkOrigin.z)
                val r=.25f+(if(precisionSparks)1.6f else .82f)*pulse
                resize(r,1f,r)
                angle(0f,56f*pulse,0f)
            }
        }else impactRings.forEach{if(it.enabled)it.enabled=false}
        bladeLift=sin(t*PI).toFloat()*(1-t)*.034f
        blade.move(BladeSpot.base.x,BladeSpot.base.y+bladeLift,BladeSpot.base.z)
        sparks.forEachIndexed {i,spark->
            spark.enabled=t<.88f && (!state.reducedEffects || i<4)
            if(t<.88f) {
                val angle=i*2.39996f
                val r=t*(.078f+(i%4)*.023f)*(if(precisionSparks)1.28f else 1f)
                val arc=t*(1f-t)*(.19f+(i%4)*.085f)
                spark.move(sparkOrigin.x+cos(angle)*r,sparkOrigin.y+arc,
                    sparkOrigin.z+sin(angle)*r)
                spark.angle(0f,-angle*57.29578f, -22f-135f*t)
                val scale=(1f-t)*if(precisionSparks)1.4f else 1f
                spark.resize(scale,scale*(.9f+(i%3)*.34f),scale)
            }
        }
        settled=t>=1f
    }

    private fun gallery(state:ForgeSceneState){
        if(lastImmersive!=state.immersive){
            lastImmersive=state.immersive
            if(lastImmersive && smithy==null){
                val shell=group(roomFloor,"VaultedSmithy",0f,0f,0f)
                meshFurniture(shell,"SmithyMasonry",GalleryWorkshop.room(),finishes=GalleryWorkshop.finishes)
                meshFurniture(shell,"ClerestoryAndCoals",GalleryWorkshop.lights(),lit=true)
                hearthLayers=meshFurniture(shell,"HearthFlames",GalleryWorkshop.flames(),lit=true)
                val flake=ForgeSigils.fleck().surfaces.values.single()
                val mesh=shape("ForgingFlake",flake.points,flake.triangles,flake.uvs)
                repeat(11){i->cinders+=node(shell,"Cinder$i",mesh,if(i%2==0)0xFFD240 else 0xFF531C,true)}
                smithy=shell
            }
            smithy?.enabled=lastImmersive
            if(lastImmersive){
                val rig=group(requireNotNull(smithy),"RoomLuminaires",0f,0f,0f)
                for(lamp in GalleryWorkshop.lamps){
                    val p=lamp.socket
                    val light=group(rig,lamp.name,p.x,p.y-lamp.outletBelow,p.z)
                    val color=Color4(linearChannel(lamp.hue,16),linearChannel(lamp.hue,8),linearChannel(lamp.hue,0),1f)
                    light.components.set(PointLightComponent(color,lamp.lumens,lamp.radius))
                }
                lampRig=rig
            }else{
                lampRig?.takeIf{it.valid}?.destroy()
                lampRig=null
            }
        }
        val work=state.bladeLook.takeIf{state.hasWorkpiece && !state.materialMode}
        val step=state.bladeStage
        if(forgedStyle.look!=work || (work!=null && forgedStyle.stage!=step)){
            if(forgedStyle.look!=work || step<forgedStyle.stage){
                // Replacing a blank or restoring an earlier save cannot inherit the previous tool animation.
                bladeLift=0f;settled=true;lastSerial=state.strikeSerial
                blade.move(BladeSpot.base.x,BladeSpot.base.y,BladeSpot.base.z)
                sparks.forEach{it.enabled=false}
                impactRings.forEach{it.enabled=false}
            }
            displaySword(forgedStyle,work,step)
            blade.enabled=work!=null
            bladeSteel=work?.let{forgedStyle.dyes[faceRole(it.appearance.shape,step)]}
            glowing=-1
        }
        if(displayRack!=null && (lastDisplay!=state.displaySwords || lastDisplayFocus!=state.displayFocus)){
            lastDisplay=state.displaySwords
            lastDisplayFocus=state.displayFocus
            for((i,slot) in rackSlots.withIndex()){
                val look=state.displaySwords.getOrNull(i)
                displaySword(slot,look)
                rackTags[i].enabled=look!=null && i==state.displayFocus
            }
        }
        for(slot in SkinSlot.entries){
            val variant=state.workshopSkins[slot] ?: 0
            if(appliedSkins[slot]==variant)continue
            if(slot==SkinSlot.RACK && displayRack==null)continue
            if(slot==SkinSlot.HAMMER){
                if(hammerVariant!=variant){
                    hammer?.close();hammerEcho?.close();hammer=null;hammerEcho=null
                    hammerUnavailable=false;echoUnavailable=false;hammerVariant=variant
                }
            }else stationStyle(slot,variant)
            appliedSkins[slot]=variant
        }
    }

    private fun buildRack(){
        val host=group(roomFloor,"CollectionRack",-1.02f,0f,-.83f)
        host.angle(0f,30f,0f)
        meshFurniture(host,"GalleryCabinet",GalleryWorkshop.rack(),finishes=GalleryWorkshop.finishes)
        for((i,x) in GalleryWorkshop.rackX.withIndex()){
            val mount=group(host,"SwordMount$i",x,GalleryWorkshop.rackY,.043f)
            // X (blade length) points up. Y (decorated bevel) faces the player.
            mount.components[TransformComponent::class.java]!!.quaternion=Quat(.5f,.5f,.5f,.5f)
            mount.resize(.83f,.83f,.83f)
            rackSlots+=SwordSlot(mount)
            rackTags+=box(host,"SelectedCartouche",x,.842f,.021f,.080f,.012f,.003f,0xFFE395,true)
                .also{it.enabled=false}
        }
        displayRack=host
    }

    private fun faceRole(shape:Int,stage:BladeStage)=when{
        stage<=BladeStage.EDGED->2
        stage>=BladeStage.PATTERNED && (shape==2 || shape==3)->1
        else->0
    }
    private fun dyeMaterial(finish:ForgeFinish?):PhysicallyBasedMaterial{
        val p=PhysicallyBasedMaterial.create()
        try{
            p.setMetallic(finish?.metallic ?: .42f);p.setRoughness(finish?.roughness ?: .39f)
            p.toGlobal()
            finish?.let{surfaceLibrary.bindAlbedo(it,p)}
            dyeMaterials+=p
            return p
        }catch(e:Exception){runCatching{if(p.valid)p.close()};throw e}
    }
    private fun dye(p:PhysicallyBasedMaterial,color:Int,light:Float=0f,floor:Float=0f){
        fun tint(shift:Int)=floor+(1f-floor)*linearChannel(color,shift)
        val r=tint(16);val g=tint(8);val b=tint(0)
        p.setBaseColor(Color4(r,g,b,1f))
        p.setEmissiveColor(Color4(r*light,g*light,b*light,1f))
    }
    private fun assign(node:Entity,p:PhysicallyBasedMaterial){
        node.components[ModelComponent::class.java]?.materials?.let{if(it.size>0)it[0]=p}
    }
    private fun displaySword(slot:SwordSlot,look:BladeLook?,stage:BladeStage=BladeStage.FINISHED){
        val previous=slot.look
        val priorStage=slot.stage
        if(previous==look && priorStage==stage)return
        slot.look=look
        slot.stage=stage
        if(look==null){slot.host.enabled=false;slot.face=null;return}
        val a=look.appearance
        val type=a.shape
        val faceKey=faceRole(type,stage)
        val face=slot.dyes.getOrPut(faceKey){dyeMaterial(when(faceKey){
            2->ForgeFinish.BILLET_HEAT;1->ForgeFinish.WOOTZ;else->ForgeFinish.STEEL})}
        val temper=ForgeSteelHeat.at(stage)
        dye(face,if(stage==BladeStage.FINISHED)a.body else temper.face,if(stage==BladeStage.FINISHED).23f else temper.emission,.012f)
        fun roleMaterial(role:Int):PhysicallyBasedMaterial{
            val finish=when(role){HIDE->ForgeFinish.LEATHER;IRON_TANG->ForgeFinish.IRON;else->null}
            val p=slot.dyes.getOrPut(role){dyeMaterial(finish)}
            val color=when(role){HIDE->a.secondary;TRIM->a.trim;INK,GEM,ENGRAVING->a.glow;else->role}
            val strength=when(role){GEM->.72f;ENGRAVING,INK->.46f*stage.dye;TRIM->.12f;else->.045f}
            dye(p,color,strength,if(finish==ForgeFinish.LEATHER).018f else .006f)
            return p
        }
        val before=previous?.appearance
        if(slot.model==null || slot.face==null || priorStage!=stage || before?.shape!=type || before.motif!=a.motif){
            slot.model?.takeIf{it.valid}?.destroy()
            val host=group(slot.host,"Workpiece_${stage.name}",0f,0f,0f)
            slot.model=host
            val surfaceId=GallerySword.surfaceId(stage,type)
            val form=GallerySword.surfaces[surfaceId]
            if(stage<=BladeStage.EDGED){
                val top=shape("HeatedBlade${surfaceId}Top",form.vertices,form.top,form.heatUvs)
                slot.face=node(host,"BilletHeatFace",top,temper.face).also{assign(it,face)}
                val wall=shape("HeatedBlade${surfaceId}Wall",form.vertices,form.indices.drop(form.top.size),form.uvs)
                val oxide=slot.dyes.getOrPut(-10){dyeMaterial(ForgeFinish.IRON)}
                dye(oxide,if(stage==BladeStage.BLANK)0x8D3022 else 0x702C24,.20f-.04f*stage.ordinal)
                oxide.setMetallic(.47f)
                oxide.setRoughness(.80f)
                assign(node(host,"BilletOxideWall",wall,0x7D2A20),oxide)
            }else{
                val mesh=shape("GalleryBlade$surfaceId",form.vertices,form.indices,form.uvs)
                slot.face=node(host,"BevelledBlade",mesh,steel).also{assign(it,face)}
            }
            val fittings=swordFittings.getOrPut(Triple(type,if(stage>=BladeStage.PATTERNED)a.motif else 0,stage)){
                form.fittings(type,a.motif,stage).surfaces.map{(role,skin)->
                    val pattern=if(stage>=BladeStage.PATTERNED && role in listOf(ENGRAVING,TRIM,GEM,INK))a.motif else 0
                    val detailed=if(role==TRIM || role==GEM || role==INK || role==POLISHED_EDGE)stage.ordinal else 0
                    val key="SwordFitting${type}_${pattern}_${detailed}_$role"
                    role to shape(key,skin.points,skin.triangles,skin.uvs)
                }
            }
            for((role,piece) in fittings){
                assign(node(host,"SwordFitting$role",piece,role),roleMaterial(role))
            }
        }else{
            // Same stock profile, different saved item: update the existing material slots in place.
            slot.dyes.keys.filter{it>2}.forEach{roleMaterial(it)}
        }
        slot.host.enabled=true
    }
    private fun stationStyle(slot:SkinSlot,variant:Int){
        val selected=ForgeSkin.catalog.firstOrNull{it.slot==slot && it.variant==variant} ?: return
        val a=selected.appearance
        for(target in finishTargets[slot].orEmpty()){
            val finish=target.finish
            if(finish in listOf(ForgeFinish.STEEL,ForgeFinish.MAGNETITE,ForgeFinish.STARSILVER,ForgeFinish.DRAGONCRYSTAL))continue
            val e=target.node
            surfaceLibrary.forgetPending(e)
            if(variant==0 && target.workingTool){
                assign(e,material(target.originalColor,false))
                surface(finish,e)
                continue
            }
            val metal=if(variant==2)ForgeFinish.STEEL else ForgeFinish.BRASS
            val coat=if(variant==1)ForgeFinish.JADE else ForgeFinish.LAPIS
            val mapped=if(variant==0)when(finish){
                ForgeFinish.OAK,ForgeFinish.HICKORY->ForgeFinish.OAK
                ForgeFinish.COPPER,ForgeFinish.BRASS->ForgeFinish.BRASS
                ForgeFinish.FIREBRICK,ForgeFinish.SLATE->ForgeFinish.BLUED
                ForgeFinish.ENAMEL,ForgeFinish.JADE->ForgeFinish.OAK
                ForgeFinish.BLUED->if(slot==SkinSlot.BOARD)ForgeFinish.OAK else ForgeFinish.BLUED
                else->finish
            }else when(finish){
                ForgeFinish.BRASS,ForgeFinish.COPPER->metal
                ForgeFinish.ENAMEL,ForgeFinish.JADE,ForgeFinish.FELT,ForgeFinish.FIREBRICK->coat
                ForgeFinish.OAK,ForgeFinish.HICKORY->if(variant==1)ForgeFinish.HICKORY else ForgeFinish.BLUED
                else->finish
            }
            val tint=when(mapped){
                metal->a.trim
                ForgeFinish.OAK,coat->a.body
                else->a.secondary
            }
            val p=stationFinish.getOrPut(mapped to tint){
                val floor=when{variant==0->.63f;mapped==coat->.42f;else->.26f}
                dyeMaterial(mapped).also{dye(it,tint,.025f,floor)}
            }
            assign(e,p)
        }
        enamel.remove(slot)?.let{if(it.valid)it.destroy()}
        kitLegs.remove(slot)?.takeIf{it.valid}?.destroy()
        val id=FurnitureId.entries.firstOrNull{it.name==slot.name}
        id?.let{standardLegs[it]}?.enabled=variant==0
        if(variant==0)return
        val owner=when(slot){
            SkinSlot.RACK->displayRack
            SkinSlot.BOARD->boardTrim
            else->id?.let(owners::get)
        } ?:return
        val finishMap=WorkshopJoinery.finishes(a)
        val casing=group(owner,"FurnitureCase",0f,0f,0f)
        meshFurniture(casing,"Case_${slot.name}_$variant",WorkshopJoinery.casing(slot,a),finishes=finishMap)
        enamel[slot]=casing
        if(id!=null && stands.containsKey(id)){
            val trestle=group(stands.getValue(id),"ThemedTrestle",0f,0f,0f)
            meshFurniture(trestle,"Trestle_${slot.name}_$variant",WorkshopJoinery.trestle(id,a),finishes=finishMap)
            kitLegs[slot]=trestle
        }
    }

    private fun group(parent:Entity,name:String,x:Float,y:Float,z:Float)=Entity().also{
        it.setName(name);parent.addChild(it);it.move(x,y,z)
    }
    private fun Entity.resize(x:Float,y:Float,z:Float){components[TransformComponent::class.java]!!.scaleVector=Vector3(x,y,z)}
    private fun Entity.move(x:Float,y:Float,z:Float){components[TransformComponent::class.java]!!.position=Vector3(x,y,z)}
    private fun Entity.angle(x:Float,y:Float,z:Float){components[TransformComponent::class.java]!!.eulerAngles=EulerAngles(x,y,z)}
    private fun node(parent:Entity,name:String,mesh:MeshResource,color:Int,lit:Boolean=false)=group(parent,name,0f,0f,0f).also{
        it.components.set(ModelComponent(mesh,material(color,lit)))
    }
    private fun meshFurniture(parent:Entity,name:String,geometry:FurnitureGeometry,lit:Boolean=false,
                              finishes:Map<Int,ForgeFinish> = ForgeFurniture.finishes):List<Entity> =
        geometry.surfaces.map { (color,skin) ->
            val key="${name}_${color.toString(16)}"
            node(parent,key,shape(key,skin.points,skin.triangles,skin.uvs),color,lit).also{e->
                if(!lit)finishes[color]?.let{finish->
                    surface(finish,e)
                    val slot=when(name){
                        "BenchJoinery","ApronFittings","ForgedAnvil"->SkinSlot.BENCH
                        "OreCaddyJoinery"->SkinSlot.TRAY
                        "Counter_TRIBUTE","TitheWindow","TributeBalance"->SkinSlot.TRIBUTE
                        "Counter_RELIC","RelicCabinet","RelicCasting"->SkinSlot.RELIC
                        "Bezel"->SkinSlot.BOARD
                        "GalleryCabinet"->SkinSlot.RACK
                        else->if(name.startsWith("Legs_") || name.startsWith("Bracket_"))
                            SkinSlot.entries.firstOrNull{it.name==name.substringAfter('_')} else null
                    }
                    if(slot!=null){
                        val tool=name=="ForgedAnvil" || name=="TributeBalance" || name=="RelicCasting"
                        finishTargets.getOrPut(slot){mutableListOf()}.add(FinishTarget(e,finish,color,tool))
                    }
                }
            }
        }
    private fun box(parent:Entity,name:String,x:Float,y:Float,z:Float,w:Float,h:Float,d:Float,color:Int,lit:Boolean=false):Entity {
        val mesh=geometry("box:$w/$h/$d"){MeshResource.createBox(Vector3(w,h,d),minOf(w,h,d)*.13f)}
        return node(parent,name,mesh,color,lit).also{it.move(x,y,z)}
    }
    private fun cylinder(parent:Entity,name:String,x:Float,y:Float,z:Float,height:Float,r:Float,color:Int):Entity{
        val mesh=geometry("cyl:$height/$r"){MeshResource.createCylinder(height,r)}
        return node(parent,name,mesh,color).also{it.move(x,y,z)}
    }
    private fun torus(parent:Entity,name:String,x:Float,y:Float,z:Float,r:Float,tube:Float,color:Int,lit:Boolean=false):Entity{
        val mesh=geometry("ring:$r/$tube"){
            val vertices=mutableListOf<Vector3>()
            val normals=mutableListOf<Vector3>()
            val indices=mutableListOf<Int>()
            val n=40; val m=6
            for(i in 0 until n)for(j in 0 until m){
                val a=2*PI*i/n;val b=2*PI*j/m
                val radial=r+tube*cos(b).toFloat()
                vertices+=Vector3(radial*cos(a).toFloat(),tube*sin(b).toFloat(),radial*sin(a).toFloat())
                normals+=Vector3((cos(a)*cos(b)).toFloat(),sin(b).toFloat(),(sin(a)*cos(b)).toFloat())
                val i0=i*m+j;val i1=i*m+(j+1)%m;val i2=((i+1)%n)*m+j;val i3=((i+1)%n)*m+(j+1)%m
                indices+=listOf(i0,i1,i2,i1,i3,i2)
            }
            MeshResource.createWithMeshModel(model=MeshModel(positions=vertices,triangleIndices=indices,normals=normals),name="ForgedRing")
        }
        return node(parent,name,mesh,color,lit).also{it.move(x,y,z)}
    }
    private fun shape(name:String,points:List<Point>,triangles:List<Int>,sourceUvs:List<Pair<Float,Float>>?=null)=geometry(name){
        val vertices=mutableListOf<Vector3>()
        val normals=mutableListOf<Vector3>()
        val uvs=mutableListOf<Vector2>()
        val lo=Point(points.minOf{it.x}, points.minOf{it.y}, points.minOf{it.z})
        val hi=Point(points.maxOf{it.x}, points.maxOf{it.y}, points.maxOf{it.z})
        val dim=hi-lo
        val authored=sourceUvs?.takeIf{it.size==points.size}
        for((i,j,k) in triangles.chunked(3)){
            val a=points[i];val b=points[j];val c=points[k]
            val u=b-a;val v=c-a
            val n=Point(u.y*v.z-u.z*v.y,u.z*v.x-u.x*v.z,u.x*v.y-u.y*v.x)
            val l=sqrt(n.dot(n)).coerceAtLeast(.000001f)
            vertices+=listOf(a.vector(),b.vector(),c.vector())
            repeat(3){normals+=(n*(1f/l)).vector()}
            val ax=kotlin.math.abs(n.x);val ay=kotlin.math.abs(n.y);val az=kotlin.math.abs(n.z)
            for(index in listOf(i,j,k)){
                if(authored!=null){
                    val uv=authored[index]
                    uvs+=Vector2(uv.first,uv.second)
                    continue
                }
                val vtx=points[index]
                val q=vtx-lo
                val x=q.x/dim.x.coerceAtLeast(.00001f)
                val y=q.y/dim.y.coerceAtLeast(.00001f)
                val z=q.z/dim.z.coerceAtLeast(.00001f)
                uvs+=when { ax>=ay && ax>=az -> Vector2(z,1-y); ay>=az -> Vector2(x,z); else -> Vector2(x,1-y) }
            }
        }
        MeshResource.createWithMeshModel(model=MeshModel(positions=vertices,triangleIndices=vertices.indices.toList(),normals=normals,uv0=uvs),name=name)
    }
    private inline fun geometry(key:String,make:()->MeshResource)=meshes.getOrPut(key){
        val mesh=make()
        try{mesh.apply{toGlobal()}}catch(e:Exception){
            runCatching{if(mesh.valid)mesh.close()}
            throw e
        }
    }
    private fun linearChannel(rgb:Int,shift:Int):Float {
        val s=((rgb shr shift) and 255)/255f
        return if(s<.04045f)s/12.92f else ((s+.055f)/1.055f).pow(2.4f)
    }
    private fun material(rgb:Int,lit:Boolean)=materials.getOrPut(rgb to lit) {
        val r=linearChannel(rgb,16);val g=linearChannel(rgb,8);val b=linearChannel(rgb,0)
        val pbr=PhysicallyBasedMaterial.create()
        try{
            pbr.apply{
                setBaseColor(Color4(r,g,b,1f));setRoughness(.55f);setMetallic(if(lit).15f else .38f)
                val glow=if(lit).65f else .21f
                setEmissiveColor(Color4(r*glow,g*glow,b*glow,1f));toGlobal()
            }
        }catch(e:Exception){
            runCatching{if(pbr.valid)pbr.close()}
            throw e
        }
    }
    private fun surface(finish:ForgeFinish,e:Entity) = surfaceLibrary.bind(finish,e)
    suspend fun loadTextures() = surfaceLibrary.load()
    override fun close(){
        if(closed)return
        closed=true
        runCatching{hammer?.close()};runCatching{hammerEcho?.close()};runCatching{sampleHammer?.close()}
        runCatching{if(root.valid)root.destroy()}

        for(m in dyeMaterials)runCatching{if(m.valid)m.close()}
        dyeMaterials.clear()
        bladeSteel=null
        for(m in materials.values) runCatching{if(m.valid)m.close()}
        for(m in meshes.values) runCatching{if(m.valid)m.close()}
        surfaceLibrary.close()
        materials.clear();meshes.clear()
    }
}
