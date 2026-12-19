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
    private var partner:ForgeHammer?=null
    var partnerUnavailable=false
        private set
    var hammerUnavailable=false
        private set
    var echoUnavailable=false
        private set
    private val rings=mutableListOf<Entity>()
    private val sparks=mutableListOf<Entity>()
    private val ores=mutableListOf<Entity>()
    private val minerals=mutableListOf<Entity>()
    private val gems=mutableListOf<Entity>()
    private var shownGems=false
    private val cutSpecimens=mutableMapOf<Mineral,Entity>()
    private var visibleStones:List<Int>?=null
    private data class Socket(val host:Entity,val lamp:Entity,val focus:Entity,val stones:List<Entity>)
    private var mounts=emptyList<Socket>()
    private var mountCode= -1
    private var mountFocus= -1
    private var mountForm= -1
    private var mountLift=0f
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
    private lateinit var spireMarker:Entity
    private var showStar=false
    private data class PrismMark(val host:Entity,val sun:Entity,val moon:Entity,val focus:Entity,val hint:Entity)
    private var prismMarks=emptyList<PrismMark>()
    private data class TideLamp(val idle:Entity,val crossed:Entity)
    private var tideLamps=emptyList<TideLamp>()
    private var lastConcert=false
    private var lastPrismCode= -1
    private var lastPrismHelp= -1
    private var lastPrismEye= -1
    private var lastPrismShape= -1
    private var lastPrismLift=Float.NaN
    private lateinit var beatHalo:Entity
    private var haloStep = -1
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
    private var dais:Entity?=null
    private val caseMedals=mutableListOf<Entity>()
    private var lastMedals=0
    private val trioPivots=mutableListOf<Entity>()
    private val trioModels=mutableListOf<SwordSlot>()
    private var previousTrio:List<BladeLook> = emptyList()
    private lateinit var sunSigil:Entity
    private lateinit var tideSigil:Entity
    private val counterJewels=mutableListOf<Entity>()
    private val impactRings=mutableListOf<Entity>()
    private var lastOrnament=-1L
    private var lastChain=-1
    private var lastBlessing=Temper.NONE
    private var lastView=-2
    private var boardHidden=false
    private var rackHidden=false
    private var sampleHammer:ForgeHammer?=null
    private var sampleVariant=-1
    private var hearthLayers=emptyList<Entity>()
    private var hearthTick=-1L
    private val cinders=mutableListOf<Entity>()
    private val dyeMaterials=mutableListOf<PhysicallyBasedMaterial>()
    private val swordFittings=mutableMapOf<Triple<Int,Int,BladeStage>,List<Pair<Int,MeshResource>>>()
    private val inlayMeshes = mutableMapOf<Triple<Int,Int,Int>,List<Pair<Int,MeshResource>>>()
    private val rackSlots=mutableListOf<SwordSlot>()
    private val rackTags=mutableListOf<Entity>()
    private lateinit var roomFloor:Entity
    private var smithy:Entity?=null
    private data class Pavilion(
        val shell:Entity, val rotors:List<Entity>, val motes:List<Entity>, val glow:Entity,
        val tails:List<Entity> = emptyList(),
        var quiet:Boolean?=null,var gathering:Float=0f,var updated:Long=0L,var schoolBearing:Double=0.0,
        val kite:KiteRig?=null
    )
    private val terraces=mutableMapOf<WorkshopVista,Pavilion>()
    private var activePavilion:Pavilion?=null
    private val courtOrnaments=mutableListOf<Entity>()
    private val groveAwards=mutableListOf<Entity>()
    private var groveProgress= -1
    private var groveLast= -1
    private var groveAt= -1L
    private var lastCall=0
    private var groveLastEnding= -1
    private var displayedBadges= -1
    private class MarineRig(val pivot:Entity,val body:Entity,val limbs:List<Entity>,
                            val light:Entity,val selected:Entity,var showing:Boolean?=null,var glowing:Boolean?=null)
    private var marine=emptyList<MarineRig>()
    var reefPoses=emptyList<MarinePose>()
        private set
    private var routeShown= -1
    private var lampRig:Entity?=null
    private var displayRack:Entity?=null
    private var lastVista=WorkshopVista.MR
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
    private var recoil=.034f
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
        spireMarker=group(spotMarker,"GildedBeat",0f,0f,0f)
        meshFurniture(spireMarker,"GateStar",ForgeSigils.gateStar(),true)
        spireMarker.enabled=false
        amberBullseye=bullseye("GoldTarget",0xFFCF5D)
        tealBullseye=bullseye("LockedTarget",0x41FFE1)
        // Follow the live target, leaving the calibrated contact circle and eye dwell unchanged.
        beatHalo=torus(spotMarker,"BeatHalo",0f,.0025f,0f,BladeSpot.RADIUS,.00094f,0xCCE8FF,true)
        beatHalo.enabled=false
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
        for(color in listOf(0xFFD87A,0x64FFF2,0xFF57D4,0x61FF89,0x499CFF)){
            val ring=group(station,"ImpactFlash$color",0f,0f,0f)
            meshFurniture(ring,"Fracture$color",ForgeSigils.impact(color),lit=true)
            ring.enabled=false
            impactRings+=ring
        }
    }
    private fun festivalDais() {
        val deck=group(root,"FestivalDais",anvilTarget.x,AnvilDeck.Y,anvilTarget.z)
        box(deck,"LaquerRail",0f,.012f,0f,.604f,.024f,.127f,0x1D2445)
        box(deck,"LeafGold",0f,.022f,0f,.610f,.004f,.131f,0xEAB452)
        for(i in 0..2){
            val x=(i-1)*.224f
            val lift=if(i==1).033f else 0f
            cylinder(deck,"Base$i",x,.034f+lift*.5f,0f,.021f+lift,.067f,0x213B60)
            cylinder(deck,"Rim$i",x,.045f+lift,0f,.004f,.065f,0xFFBB3D)
            torus(deck,"Iris$i",x,.048f+lift,0f,.051f,.0025f,listOf(0x34FFDF,0xFFDF54,0xF969EC)[i],true)
            val pivot=group(deck,"Turntable$i",x,.256f+lift,0f)
            val item=group(pivot,"Display$i",0f,0f,0f)
            // Display -X upwards and the engraved +Y face towards the viewer.
            item.components[TransformComponent::class.java]!!.quaternion=Quat(.5f,-.5f,-.5f,.5f)
            item.resize(.86f,.86f,.86f)
            trioPivots+=pivot
            trioModels+=SwordSlot(item)
        }
        for(i in 0..2){
            val medal=group(deck,"MuseumStar$i",(i-1)*.066f,.019f,.068f)
            medal.angle(90f,0f,0f)
            cylinder(medal,"RoyalSetting",0f,0f,0f,.009f,.021f,0x6F3217)
            torus(medal,"StarBezel",0f,.005f,0f,.018f,.0026f,0xFDE365,true)
            stone(medal,Gem.SUN,Point(0f,.009f,0f),.014f)
            medal.enabled=false
            caseMedals+=medal
        }
        dais=deck
    }

    private var lanternBar:Entity?=null
    private var shipBody:Entity?=null
    private var distress:Entity?=null
    private var paddles:Entity?=null
    private val sails=mutableMapOf<Int,Entity>()
    private val ports=mutableListOf<Pair<Entity,Entity>>()
    private var previousShip:ShipDisplay?=null
    private var shipFrame= -1L
    private fun showShip(display:ShipDisplay?,quiet:Boolean,now:Long){
        if(display==null){
            if(previousShip!=null)shipBody?.enabled=false
            previousShip=null
            return
        }
        val host=shipBody ?: group(root,"SkyCourier",.714f,.478f,-.277f).also{body->
            shipBody=body
            body.resize(.88f,.88f,.88f)
            meshFurniture(body,"Cabin",SkyShip.hull(),finishes=SkyShip.finish)
            distress=group(body,"DistressLantern",.018f,.401f,0f).also{host->
                box(host,"DistressBeacon",0f,0f,0f,.026f,.025f,.026f,0xFF2939,true)
                for(y in listOf(-.013f,.013f))
                    cylinder(host,"LanternCap",0f,y,0f,.004f,.018f,brass)
            }
            paddles=group(body,"WheelAxle",-.18f,-.001f,0f).also{
                meshFurniture(it,"Paddle",SkyShip.wheel(),finishes=SkyShip.finish)
            }
            for(i in 0..9){
                val x= -.097f+.025f*i
                val y=.004f+.85f*x*x
                val z=.087f-.92f*(x+.013f)*(x+.013f)
                val bezel=box(body,"Porthole$i",x,y,z,.019f,.019f,.009f,brass)
                val lamp=box(body,"SkyCargo$i",x,y,z+.005f,.014f,.014f,.006f,0x35FFE3,true)
                ports+=bezel to lamp
            }
        }
        if(previousShip!=display){
            host.enabled=true
            sails.getOrPut(display.ship){
                group(host,"Sails${display.ship}",0f,0f,0f).also{
                    meshFurniture(it,"SilkenWing${display.ship}",SkyShip.sails(display.ship),finishes=SkyShip.finish)
                }
            }
            for((k,part)in sails)part.enabled=display.ship==k
            distress?.enabled=display.hull<=2
            ports.forEachIndexed{i,(bezel,lamp)->
                bezel.enabled=i<display.capacity
                lamp.enabled=i<display.loaded
            }
            shipFrame= -1L
            previousShip=display
        }
        val frame=if(quiet)0L else now/50L+1L
        if(frame==shipFrame)return
        shipFrame=frame
        val t=if(quiet)0.0 else (now%60000L)*PI/30000
        val high=display.loaded==display.capacity && display.capacity>0
        val wave=sin(14*t).toFloat()
        host.move(.714f,.478f+wave*.012f+if(high).022f else 0f,-.277f)
        host.angle(wave*2f,-13f+4f*sin(5*t).toFloat(),wave*2.8f)
        paddles?.angle(0f,0f,((t*180/PI*(if(high)30 else 10))%360).toFloat())
    }
    private var guide:MoonRig?=null
    private fun showMoon(cue:MoonCue?,n:Int,quiet:Boolean,now:Long){
        if(cue==null){
            guide?.hide()
            return
        }
        (guide ?: MoonRig().also{guide=it}).update(cue,n,quiet,now)
    }

    /** The guide sits outside the left edge of the anvil and the hanging wish rack.
     * Its root is fixed so that animation cannot move a gaze target between samples. */
    private inner class MoonRig{
        private val xyz=MoonRabbit.origin
        private val anchor=group(root,"MoonRabbit",xyz.x,xyz.y,xyz.z)
        private val coat=group(anchor,"Brocade",0f,0f,0f)
        private val face=group(coat,"RabbitFace",0f,.043f,0f)
        private val eyes=group(face,"Blinks",0f,.002f,0f)
        private val ears=List(2){i->group(face,"RabbitEar$i",(2*i-1)*.026f,.036f,0f)}
        private val tail=group(coat,"SilkTassel",0f,-.097f,-.008f)
        private val emblem=group(coat,"LampGlyph",0f,-.051f,.068f)
        private val plate=group(coat,"MoonChain",0f,-.138f,.052f)
        private val ribbon=dyeMaterial(null)
        private val marks=List(5){i->group(emblem,"MoonSymbol$i",0f,0f,0f).apply{
            meshFurniture(this,"LampSign$i",MoonRabbit.icon(i),lit=true)
        }}
        private val dots=List(5){i->
            meshFurniture(plate,"MoonDrop",MoonRabbit.drop(),lit=true).single().apply{move((i-2)*.028f,0f,.011f)}
        }
        private val prompts=List(3){i->
            meshFurniture(coat,"MoonDot",MoonRabbit.drop(),lit=true).single().apply{
                move((i-1)*.019f,-.104f,.073f);resize(.83f,.83f,.83f)
            }
        }
        private val halo=torus(emblem,"MoonReady",0f,0f,0f,.037f,.003f,0xFFF564,true).apply{
            angle(90f,0f,0f)
        }
        private var shown=false
        private var last:MoonCue?=null
        private var count= -1
        private var pop= -5000L
        private var tick= -1L
        private var calm=false
        init {
            anchor.angle(-23f,23f,0f)
            meshFurniture(coat,"RabbitLantern",MoonRabbit.shade(),finishes=MoonRabbit.finishes)
            meshFurniture(coat,"RabbitKnot",MoonRabbit.ribbon(),finishes=emptyMap()).forEach{assign(it,ribbon)}
            meshFurniture(face,"MoonHead",MoonRabbit.head(),finishes=MoonRabbit.finishes)
            meshFurniture(eyes,"MoonEyes",MoonRabbit.eyes(),finishes=emptyMap())
            ears.forEach{meshFurniture(it,"LongEar",MoonRabbit.ear(),finishes=MoonRabbit.finishes)}
            meshFurniture(tail,"Tassel",MoonRabbit.tail(),finishes=MoonRabbit.finishes)
            meshFurniture(plate,"LightChain",MoonRabbit.beads(),finishes=MoonRabbit.finishes)
        }
        fun hide(){
            if(shown){
                anchor.enabled=false
                shown=false
                last=null
                pop= -5000L
            }
        }
        fun update(cue:MoonCue,n:Int,quiet:Boolean,now:Long){
            val before=last
            val run=cue.run
            val dirty=before!=cue || count!=n || quiet!=calm
            if(!shown){shown=true;anchor.enabled=true}
            if(dirty){
                if(before?.run?.id==run.id && (run.lit>before.run.lit || cue.deliver && !before.deliver))pop=now
                if(before?.chapter!=cue.chapter)dye(ribbon,MoonRabbit.chapters[cue.chapter],.42f)
                val glyph=cue.glyph()
                marks.forEachIndexed{i,m->m.enabled=i==glyph}
                val ready=cue.ready(n)
                halo.enabled=ready || cue.deliver
                val wait=run.waitCount(n)
                for(i in prompts.indices){
                    prompts[i].enabled=run.next>=0
                    assign(prompts[i],if(ready)material(0xFFEB65,true)
                        else if(i<wait)material(MoonRabbit.colors[glyph],true) else material(0x291653,false))
                }
                plate.enabled=run.tune.isNotEmpty()
                for(i in dots.indices){
                    val dot=dots[i]
                    val index=run.tune.getOrNull(i)?.let{it-'0'}
                    assign(dot,when{
                        index==null->material(0x251732,false)
                        i<run.lit->material(MoonRabbit.colors[index],true)
                        else->material(0x747390,false)
                    })
                }
                last=cue
                count=n
                calm=quiet
            }
            if(!dirty && (quiet || tick==now/33L))return
            tick=now/33L
            val time=if(quiet)0f else now%120000L*.001f
            val u=if(quiet)1f else ((now-pop)/660f).coerceIn(0f,1f)
            val rise=sin(3.141593f*u)
            val bob=sin(time*2.2f)
            coat.move(0f,bob*.006f+rise*.017f,0f)
            face.angle(1.7f*bob-7f*rise,4f*sin(time*1.4f),2f*sin(time*1.5f))
            val blink=if(quiet)1f else ((kotlin.math.abs(time%4.1f-2.25f)) * 12f).coerceIn(.08f,1f)
            eyes.resize(1f,blink,1f)
            ears.forEachIndexed{i,e->e.angle(-7f+rise*6f,0f,(1-2*i)*(14f+2f*bob+rise*14f))}
            tail.angle(0f,0f,sin(time*2.9f)*7f+sin(6.283f*u)*13f)
            val size=if(quiet || !cue.ready(n))1f else 1f+.065f*sin(time*5.4f)
            emblem.resize(size,size,size)
        }
    }

    private var previousWishes= -1
    private val lampFlames=mutableListOf<Pair<Entity,Entity>>()
    private fun updateLanterns(n:Int){
        if(previousWishes==n)return
        previousWishes=n
        if(n<0){
            lanternBar?.enabled=false
            return
        }
        if(lanternBar==null){
            val rail=group(root,"WishStand",-.075f,0f,-.237f)
            lanternBar=rail
            for(x in listOf(-.227f,.227f)){
                cylinder(rail,"BronzeFoot",x,.008f,0f,.016f,.03f,brass)
                cylinder(rail,"WishPost",x,.179f,0f,.346f,.008f,0x553133)
                cylinder(rail,"BrassHead",x,.357f,0f,.024f,.012f,brass)
            }
            box(rail,"GiltBeam",0f,.344f,0f,.52f,.012f,.014f,brass)
            val hues=listOf(0xFF6540,0xFFBB32,0xFFF484,0x2EFFE8,0xFF71AE)
            for(i in 0..4){
                val lamp=group(rail,"WishLight$i",(i-2)*.09f,.304f,0f)
                lamp.resize(.15f,.15f,.15f)
                meshFurniture(lamp,"LampSkeleton",SkyPavilion.lantern(),finishes=SkyPavilion.finishes)
                val dim=meshFurniture(lamp,"PaperShade",SkyPavilion.silk(0x313351)).single()
                val flame=meshFurniture(lamp,"LampFlame",SkyPavilion.silk(hues[i]),lit=true).single()
                lampFlames+=dim to flame
            }
        }
        lanternBar?.enabled=true
        lampFlames.forEachIndexed{i,(dim,flame)->dim.enabled=i>=n;flame.enabled=i<n}
    }
    private fun ornaments(state:ForgeSceneState,now:Long,forging:Boolean) {
        updateLanterns(state.wishCount)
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
        val tourChange=previousTrio!=state.trilogy
        if(tourChange) {
            if(state.trilogy.size==3 && dais==null)festivalDais()
            dais?.enabled=state.trilogy.size==3
            for((i,slot)in trioModels.withIndex())displaySword(slot,state.trilogy.getOrNull(i))
            previousTrio=state.trilogy
        }
        if(tourChange || lastMedals!=state.caseStars){
            lastMedals=state.caseStars
            caseMedals.forEachIndexed{i,e->e.enabled=i<lastMedals}
        }
        val changed=tourChange || state.inspected!=exhibit.look || lastView!=state.viewAngle
        if(changed) {
            displaySword(exhibit,state.inspected)
            lastView=state.viewAngle
        }
        if(sampleVariant!=state.previewHammer){
            sampleHammer?.close()
            sampleHammer=null
            sampleVariant=state.previewHammer
            if(sampleVariant in HammerCraft.all.indices)try {
                sampleHammer=ForgeHammer(root,bindFinish=::surface,variant=sampleVariant,bindTint=surfaceLibrary::bindAlbedo)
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
        if(state.trilogy.isNotEmpty() && (changed || lastView<0)){
            val yaw=if(lastView<0)(now%24000L)*.015f else lastView*90f
            for((i,pivot) in trioPivots.withIndex())pivot.angle(0f,yaw+(1-i)*8f,0f)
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
            val mineralHost=group(ore,"Uncut$i",0f,0f,0f)
            minerals+=mineralHost
            val mineral=ForgeOreGeometry.core(i)
            val mesh=shape("OreCrystal$i",mineral.points,mineral.triangles,mineral.uvs)
            val finish=listOf(ForgeFinish.MAGNETITE,ForgeFinish.STARSILVER,ForgeFinish.DRAGONCRYSTAL)[i]
            surface(finish,node(mineralHost,"Core",mesh,colors[i],i==2))
            val seam=ForgeOreGeometry.inclusions(i)
            node(mineralHost,"MineralSeam",shape("MineralSeam$i",seam.points,seam.triangles,seam.uvs),ForgeOreGeometry.seamColor(i),true)
            ores+=ore
        }
        oreFrame=group(trayRoot,"OreFocusDiadem",0f,0f,0f)
        meshFurniture(oreFrame,"OreHalo",ForgeSigils.oreHalo(),lit=true)
        oreFrame.enabled=false
    }
    private fun specimen(k:Mineral)=cutSpecimens.getOrPut(k){
        val host=group(ores[k.family],"Geode${k.name}",0f,0f,0f)
        val (matrix,seam)=ForgeOreGeometry.cut(k)
        val body=shape("Crystal${k.name}",matrix.points,matrix.triangles,matrix.uvs)
        surface(ForgeFinish.MINERAL,node(host,"Matrix",body,k.tint,true))
        node(host,"Veins",shape("Inclusions${k.name}",seam.points,seam.triangles,seam.uvs),k.flash,true)
        host
    }

    private fun showMinerals(rack:List<Int>){
        if(visibleStones==rack)return
        visibleStones=rack
        cutSpecimens.values.forEach{it.enabled=false}
        minerals.forEachIndexed{i,base->
            val k=Mineral.entries.getOrNull(rack.getOrNull(i) ?: -1)?.takeIf{it.family==i}
            base.enabled=!shownGems && k==null
            if(!shownGems && k!=null)specimen(k).enabled=true
        }
    }
    private fun stone(parent:Entity,gem:Gem,p:Point,r:Float):Entity{
        val host=group(parent,"Jewel${gem.ordinal}",p.x,p.y,p.z)
        val s=r/JewelCuts.RADIUS
        host.resize(s,s,s)
        meshFurniture(host,"TableCut${gem.ordinal}",JewelCuts.models[gem.ordinal],true,emptyMap())
        return host
    }
    private fun socket(i:Int):Socket{
        val host=group(root,"JewelMount$i",0f,0f,0f)
        host.angle(0f,BladeSpot.YAW_DEGREES,0f)
        node(host,"Cloisonne",geometry("Cloisonne"){MeshResource.createCylinder(.004f,.022f)},0x1D1941)
        torus(host,"JewelRim",0f,.002f,0f,.021f,.0022f,0xFFC63C,true)
        val lamp=torus(host,"OpenSeat",0f,.003f,0f,.008f,.0016f,0x91C8FF,true)
        val focus=torus(host,"SocketFocus",0f,.006f,0f,.026f,.0027f,0x12FFE7,true)
        val stones=Gem.entries.map{stone(host,it,Point(0f,.009f,0f),.018f)}
        return Socket(host,lamp,focus,stones)
    }
    fun showSockets(state:ForgeSceneState,focus:Int){
        if(!state.jeweling){
            if(mountCode>=0)mounts.forEach{it.host.enabled=false}
            mountCode= -1
            return
        }
        if(mounts.isEmpty())mounts=List(5,::socket)
        val move=mountCode<0 || mountForm!=state.contactShape || mountLift!=bladeLift
        if(!move && mountCode==state.sockets && focus==mountFocus)return
        for((i,m) in mounts.withIndex()){
            if(move){
                val p=BladeSpot.glyph(state,i,bladeLift)
                m.host.move(p.x,p.y,p.z)
                m.host.enabled=true
            }
            val set=Gem.at(state.sockets,i)
            if(mountCode!=state.sockets){
                m.lamp.enabled=set==null
                m.stones.forEachIndexed{j,e->e.enabled=set?.ordinal==j}
            }
            m.focus.enabled=i==focus
        }
        mountCode=state.sockets
        mountFocus=focus
        mountForm=state.contactShape
        mountLift=bladeLift
    }
    fun heldPosition(position:Point?) {
        val layout=frames ?:return
        if(held !in ores.indices || position==null)return
        val world=layout.bench.world(position)
        lastHeldWorld=world
        val local=layout.tray.localPoint(world)
        ores[held].move(local.x,local.y,local.z)
    }
    private var animal:CompanionRig?=null
    private var rail:CatchRig?=null
    fun showCompanion(state:ForgeSceneState,play:CatchView?,now:Long,visible:Boolean){
        val kind=Hearthling.entries.getOrNull(state.spirit)
        if(kind==null || !visible){
            animal?.host?.enabled=false
        }else{
            val egg=state.growth==0
            var model=animal
            if(model==null || model.kind!=kind || model.egg!=egg){
                model?.host?.takeIf{it.valid}?.destroy()
                model=CompanionRig(kind,egg)
                animal=model
            }
            model.host.enabled=true
            model.update(state,play,now)
        }
        if(!visible || play==null){
            rail?.host?.enabled=false
        }else {
            val stage=rail ?: CatchRig().also { rail=it }
            stage.host.enabled=true
            stage.update(play,state.reducedEffects)
        }
    }

    private inner class CompanionRig(val kind:Hearthling,val egg:Boolean){
        val host=group(root,"Hearthling",0f,0f,0f)
        val body=group(host,"Bob",0f,0f,0f)
        val eyes=group(body,"Blink",0f,.008f,0f)
        val crown=group(body,"TinyCrown",0f,if(kind==Hearthling.RAY).039f else .051f,.007f)
        val arms=mutableListOf<Entity>()
        val prefix="Hearth"+kind.name
        private var tick= -1L
        private var tier= -1
        private var display=false
        init {
            fun piece(parent:Entity,name:String,model:FurnitureGeometry) {
                meshFurniture(parent,prefix+name,model,finishes=emptyMap())
            }
            if(egg)piece(body,"Egg",HearthGeometry.egg(kind))
            else {
                piece(body,"Face",HearthGeometry.body(kind))
                piece(eyes,"Iris",HearthGeometry.eyes(kind))
                for(s in listOf(-1,1)){
                    val p=HearthGeometry.joint(kind,s)
                    val side=group(body,"Tip$s",p.x,p.y,p.z)
                    arms+=side
                    piece(side,"Side$s",HearthGeometry.fins(kind,s))
                }
                piece(crown,"Crown",HearthGeometry.crown(kind))
            }
            torus(host,"Glide",0f,-.089f,0f,.055f,.0019f,kind.trim,true)
        }
        fun update(state:ForgeSceneState,play:CatchView?,now:Long){
            val featured=state.perch || state.catching
            val key=now/32L
            if(tier!=state.growth || display!=featured){
                display=featured
                tier=state.growth
                val size=(if(featured)1.12f else .82f)*(if(egg)1f else .82f+.045f*tier)
                host.resize(size,size,size)
                crown.enabled=!egg && tier>=5
                tick= -1L
            }
            if(key==tick && play==null)return
            tick=key
            // The outer rail reaches x=0.227. Even an adult ray at maximum
            // wingspan clears it while the pedestal is mounted on the right.
            if(state.perch)host.move(.012f,AnvilDeck.Y+.188f,.015f)
            else host.move(.376f,AnvilDeck.Y+.138f,-.150f)
            val t=if(state.reducedEffects)0.0 else now%120000L*.001
            val u=(play?.pulse ?:0f)
            val react=if(state.reducedEffects || play==null || play.result<=0)0f else sin(PI*u).toFloat()
            val spin=if(state.perch)sin(t*1.06).toFloat()*29f else -23f+sin(t*1.24).toFloat()*6f
            val hover=sin(t*2.86).toFloat()
            body.move(0f,hover*.008f+react*.031f,0f)
            body.angle(-18f+2*hover,spin+react*13f,sin(t*1.43).toFloat()*3f)
            val blink=if(t==0.0)1f else (kotlin.math.abs(t%3.8-2.15)*12).toFloat().coerceIn(.07f,1f)
            eyes.resize(1f,blink,1f)
            for(i in arms.indices){
                val wings=kind==Hearthling.OWL || kind==Hearthling.RAY
                val amp=if(wings)18 else 6
                val frequency=if(wings)6.1 else 2.65
                val swing=sin(t*frequency).toFloat()*amp+react*14
                arms[i].angle(0f,0f,if(i==0)-swing else swing)
            }
        }
    }

    private inner class CatchRig{
        val host=group(root,"CatchLine",0f,0f,0f)
        private val landing=mutableListOf<Entity>()
        private val items=Cinder.entries.map { type->
            val icon=group(host,"Flare"+type.name,0f,0f,0f)
            meshFurniture(icon,"SparkShape"+type.name,HearthGeometry.spark(type),true)
            icon
        }
        private val halo=torus(host,"Requested",0f,0f,0f,.041f,.002f,0xFFF9D8,true)
        private val good=torus(host,"Gathered",0f,0f,0f,.045f,.003f,0x54FF9A,true)
        private val bad=torus(host,"Miss",0f,0f,0f,.045f,.003f,0xFF5398,true)
        private var lastLane= -2
        private var lastWave:SparkWave?=null
        init {
            halo.angle(68f,0f,0f)
            val mid=CatchLine.sockets[1]
            box(host,"SilkRail",mid.x,mid.y-.007f,mid.z,.339f,.004f,.008f,0x97724A)
            for((i,p) in CatchLine.sockets.withIndex()){
                cylinder(host,"Bowl$i",p.x,p.y-.006f,p.z,.011f,.051f,0x261840)
                torus(host,"Inlay$i",p.x,p.y,p.z,.05f,.0022f,0xFFBA54,true)
                for(n in 0..i)box(host,"Pip$i-$n",p.x+(n-.5f*i)*.014f,p.y+.001f,p.z,.008f,.002f,.008f,0xFFF1BE,true)
                landing+=torus(host,"Catch$i",p.x,p.y+.006f,p.z,.060f,.0034f,0x51FF91,true)
            }
        }
        fun update(snapshot:CatchView,calm:Boolean){
            if(lastLane!=snapshot.lane) {
                lastLane=snapshot.lane
                landing.forEachIndexed{ i,e->e.enabled=lastLane==i}
            }
            val w=snapshot.wave
            if(w!=lastWave){
                for((i,e) in items.withIndex()){
                    e.enabled=i==w.meal.ordinal || (w.other>=0 && i==w.extra.ordinal)
                    e.angle(-22f,0f,0f)
                }
                lastWave=w
            }
            val t=snapshot.fraction
            val shift=if(calm)0 else w.shift
            val goal=CatchLine.falling(w.target,shift,t)
            items[w.meal.ordinal].move(goal.x,goal.y,goal.z)
            halo.move(goal.x,goal.y,goal.z)
            if(w.other>=0){
                val p=CatchLine.falling(w.other,shift,t)
                val clear=if(shift==0)0f else sin(PI*t).toFloat()
                items[w.extra.ordinal].move(p.x,p.y+.036f*clear,p.z-.113f*clear)
            }
            val live=snapshot.previous in 0..2 && snapshot.pulse>0f
            val win=snapshot.result>0
            good.enabled=live && win
            bad.enabled=live && !win
            if(live){
                val hit=if(win)good else bad
                val center=CatchLine.sockets[snapshot.previous]
                val d=if(calm).2f else 1f-snapshot.pulse
                hit.move(center.x,center.y+.019f+d*.066f,center.z)
                hit.resize(.38f+d,.75f,.38f+d)
            }
        }
    }

    @JvmOverloads
    fun showHammer(held:HammerPose?,echo:HammerPose?,left:HammerPose?=null,reference:Boolean=false) {
        if(!hammerUnavailable)try{
            if(held!=null && hammer==null)hammer=ForgeHammer(root,bindFinish=::surface,variant=hammerVariant,bindTint=surfaceLibrary::bindAlbedo)
            if(held!=null)hammer?.appearance(held.calibration?.visibility ?: HammerVisibility.FULL)
            hammer?.show(held)
        }catch(e:Exception){
            hammerUnavailable=true
            runCatching{hammer?.close()}
            Log.e("EmberForge","Hammer could not be displayed. Forging is suspended.",e)
        }
        // This is a second full-size physical tool. It shares the grip and face pivot
        // with the right tool and has its own transform, unlike the assisted echo.
        if(!partnerUnavailable)try{
            if(left!=null && partner==null)
                partner=ForgeHammer(root,bindFinish=::surface,variant=hammerVariant,bindTint=surfaceLibrary::bindAlbedo)
            if(left!=null)partner?.appearance(if(reference)HammerVisibility.GHOST else left.calibration?.visibility ?: HammerVisibility.FULL)
            partner?.show(left)
        }catch(e:Exception){
            partnerUnavailable=true
            runCatching{partner?.close()}
            partner=null
            Log.w("EmberForge","Left hammer unavailable. Left contacts suspended.",e)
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
    private fun prismMark(i:Int):PrismMark {
        val mark=group(root,"PrismMark$i",0f,0f,0f)
        mark.angle(0f,BladeSpot.YAW_DEGREES,0f)
        val slate=0x142039
        val sun=0xFFBE1B
        val moon=0x3FECFF
        fun disc(parent:Entity,name:String,x:Float,y:Float,r:Float,c:Int,lit:Boolean) {
            node(parent,name,geometry("prism-$r"){MeshResource.createCylinder(.0011f,r)},c,lit)
                .move(x,y,0f)
        }
        disc(mark,"StarSlate",0f,0f,.021f,slate,false)
        torus(mark,"EtchedRim",0f,.001f,0f,.020f,.0014f,0xC4C6E3,true)
        val day=group(mark,"Sun",0f,.002f,0f)
        disc(day,"AmberSun",0f,0f,.0095f,sun,true)
        for(n in 0..7) {
            val a=PI*n/4
            box(day,"Ray$n",.0143f*cos(a).toFloat(),.0004f,-.0143f*sin(a).toFloat(),
                .005f,.0014f,.0023f,sun,true).angle(0f,n*45f,0f)
        }
        val night=group(mark,"Moon",0f,.002f,0f)
        disc(night,"CyanMoon",-.002f,0f,.0135f,moon,true)
        disc(night,"Shadow",.006f,.0013f,.012f,slate,false)
        box(night,"Companion",.0105f,.0026f,-.003f,.0044f,.001f,.0044f,moon,true).angle(0f,45f,0f)
        val hint=torus(mark,"Suggested",0f,.0015f,0f,.024f,.0018f,0xFF75DC,true)
        val focus=torus(mark,"EyeLock",0f,.003f,0f,.028f,.0021f,0x54FF96,true)
        return PrismMark(mark,day,night,focus,hint)
    }

    private fun tideLamp(i:Int):TideLamp{
        val host=prismMarks[i].host
        val dots=group(host,"NoteNumber$i",0f,.002f,0f)
        // The row counts from left to right. Low and high notes can also be read without sound.
        val positions=when(i){
            0->listOf(0 to 0)
            1->listOf(-1 to 0,1 to 0)
            2->listOf(-1 to 1,0 to -1,1 to 1)
            else->listOf(-1 to 1,-1 to -1,1 to 1,1 to -1)+if(i==4)listOf(0 to 0) else emptyList()
        }
        positions.forEachIndexed{n,(x,z)->
            box(dots,"Pearl$n",x*.0075f,.0008f,z*.0075f,.0053f,.002f,.0053f,0x67FAFF,true)
                .angle(0f,45f,0f)
        }
        val cross=group(host,"WrongNote$i",0f,.003f,0f)
        for(d in listOf(-1,1))box(cross,"Cross$d",0f,0f,0f,.028f,.002f,.005f,0xFF3259,true)
            .angle(0f,45f*d,0f)
        return TideLamp(dots,cross)
    }
    fun showPrism(state:ForgeSceneState,focus:Int){
        if(!state.etching) {
            if(lastPrismCode>=0)for(mark in prismMarks)mark.host.enabled=false
            lastPrismCode=-1
            return
        }
        if(prismMarks.isEmpty())prismMarks=List(5,::prismMark)
        if(state.concert && tideLamps.isEmpty())tideLamps=List(5,::tideLamp)
        val first=lastPrismCode<0
        val move=first || lastPrismLift!=bladeLift || lastPrismShape!=state.contactShape
        if(!move && lastConcert==state.concert && lastPrismCode==state.prismCode &&
            focus==lastPrismEye && lastPrismHelp==state.prismHint)return
        for((i,mark) in prismMarks.withIndex()) {
            if(first)mark.host.enabled=true
            if(move) {
                val p=BladeSpot.glyph(state,i,bladeLift)
                mark.host.move(p.x,p.y,p.z)
            }
            val phase=PrismCells.at(state.prismCode,i)
            mark.sun.enabled=phase==1
            mark.moon.enabled=phase==2 && !state.concert
            tideLamps.getOrNull(i)?.let{
                it.idle.enabled=state.concert && phase==0
                it.crossed.enabled=state.concert && phase==2
            }
            mark.focus.enabled=i==focus
            mark.hint.enabled=state.prismHint==i
        }
        lastPrismShape=state.contactShape
        lastConcert=state.concert
        lastPrismCode=state.prismCode
        lastPrismHelp=state.prismHint
        lastPrismLift=bladeLift
        lastPrismEye=focus
    }

    fun showSpot(spot:BladeSpot?,locked:Boolean,golden:Boolean=false){
        val shine=spot!=null && golden
        if(shine!=showStar){
            spireMarker.enabled=shine
            showStar=shine
        }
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
        applyRelative(roomFloor,layout.floor())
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
        activePavilion?.kite?.flight?.touch(sparkOrigin.x,precise)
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
        val due=state.beatAt
        val step=if (!sceneVisible || !state.trial || state.beatInterval<=0 || due==null) -1
            else if (state.reducedEffects) { if(now>=due-state.beatInterval*16/100) 0 else -1 }
            else (((due-now)*48L)/state.beatInterval).coerceIn(0L,48L).toInt()
        if (step!=haloStep) {
            if ((step<0)!=(haloStep<0)) beatHalo.enabled=step>=0
            if (step>=0) {
                val k=1f+step*(1.58f/48f)
                beatHalo.resize(k,1f,k)
            }
            haloStep=step
        }
        val portrait=state.cleanShot && state.immersive && (state.grovePhoto && state.vista==WorkshopVista.GROVE ||
            state.whalePhoto && state.vista==WorkshopVista.WHALE ||
            state.stormPhoto && state.vista==WorkshopVista.THUNDER ||
            state.kitePhoto && state.vista==WorkshopVista.KITE ||
            state.phoenixPhoto && state.vista==WorkshopVista.PHOENIX ||
            state.caravanPhoto && state.vista==WorkshopVista.BAZAAR)
        if(rackHidden!=portrait){
            rackHidden=portrait
            displayRack?.enabled=!portrait
        }
        if(boardHidden!=state.cleanShot){
            boardHidden=state.cleanShot
            boardRoot.enabled=!boardHidden
        }
        if(activePavilion!=null && (hearthTick!=now/50L || routeShown!=state.survey)) {
            hearthTick=now/50L
            routeShown=state.survey
            animatePavilion(requireNotNull(activePavilion),now,state)
        } else if(lastVista==WorkshopVista.HALL && hearthTick!=now/50L){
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
        val forging=sceneVisible && state.active && !state.materialMode && !state.dragon && state.rail==null && state.circuit==null && state.garden==null
        showShip(if(sceneVisible)state.ship else null,state.reducedEffects,now)
        val duet=state.duetSide
        hammer?.charge(if(duet==1)1 else if(forging)state.artLight else 0)
        partner?.charge(if(duet==0)1 else if(state.twinHammers && forging)state.artLight else 0)
        ornaments(state,now,forging)
        showMoon(if(forging)state.moon else null,state.bladeStrikes,state.reducedEffects,now)
        val fire=fireClock.frame(forging,state.frenzyLeft,state.frenzySpan,state.strikeSerial,now)
        showFrenzy(if(state.reducedEffects)null else fire,now)
        updateDragon(state,now)
        if(shownGems!=state.jeweling){
            shownGems=state.jeweling
            if(gems.isEmpty())ores.forEachIndexed{i,ore->
                gems+=stone(ore,Gem.entries[i],Point(0f,0f,0f),JewelCuts.RADIUS).apply{angle(29f,0f,0f)}
            }
            visibleStones=null
            gems.forEach{it.enabled=shownGems}
        }
        showMinerals(state.stoneRack)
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
            if(lastSerial!=null){
                // Rapid tapping pins the blade closer to the deck. The target, visible steel
                // and tested surface still travel together, with the original arc on a lone hit.
                val interval=now-strikeAt
                recoil=if(settled || strikeAt==0L).034f else
                    .006f+.028f*((interval-125L)/205f).coerceIn(0f,1f)
                strikeAt=now
                settled=false
            }
            lastSerial=state.strikeSerial
        }
        if(settled || now-lastAnim<16L)return
        lastAnim=now
        val t=((now-strikeAt)/470f).coerceIn(0f,1f)
        val pulse=t/.42f
        if(pulse<1f && !state.reducedEffects){
            val index=if(!precisionSparks)0 else when(hammerVariant/3){
                13,16->2
                14,19->3
                15,17->4
                18->if(hammerVariant==55)3 else 2
                else->1
            }
            impactRings.forEachIndexed{i,ring->if(i!=index && ring.enabled)ring.enabled=false}
            impactRings[index].apply{
                enabled=true
                move(sparkOrigin.x,sparkOrigin.y+.004f+.008f*pulse,sparkOrigin.z)
                val r=.25f+(if(precisionSparks)1.6f else .82f)*pulse
                resize(r,1f,r)
                angle(0f,56f*pulse,0f)
            }
        }else impactRings.forEach{if(it.enabled)it.enabled=false}
        bladeLift=sin(t*PI).toFloat()*(1-t)*recoil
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

    private var nursery:GardenRig?=null
    private inner class GardenPlant(val bed:Entity,val id:Int){
        private val p=GardenMesh.local[id]
        private val plant=group(bed,"Planter$id",p.x,p.y,p.z)
        private var padlock:Entity?=null
        private var stem:Entity?=null
        private var crown:Entity?=null
        private var last=BloomPot()
        private var sprout= -1L
        fun set(b:BloomGarden,time:Long,first:Boolean){
            val next=b.plots[id]
            val locked=id>=b.spaces
            if(locked && padlock==null){
                val cover=group(plant,"ExpansionTile",0f,0f,0f)
                meshFurniture(cover,"TileLock",GardenMesh.lock(),finishes=GardenMesh.finishes)
                padlock=cover
            }
            padlock?.enabled=locked
            if(next==last)return
            val k=next.flower
            if(k==null || k!=last.flower){
                crown?.takeIf{it.valid}?.destroy()
                crown=null
            }
            last=next
            if(k==null){
                stem?.enabled=false
                sprout= -1L
                return
            }
            val body=stem ?:group(plant,"Seedling",0f,.044f,0f).also{
                meshFurniture(it,"GardenLeaves",GardenMesh.stem())
                stem=it
            }
            body.enabled=true
            val y=GardenMesh.headHeight(next)
            body.resize(1f,(y-.044f)/.083f,1f)
            val flower=crown ?:group(plant,"CrystalBloom$id",0f,y,0f).also{
                meshFurniture(it,"BloomPetals${k.ordinal}",GardenMesh.petals(k))
                meshFurniture(it,"BloomJewel${k.ordinal}",GardenMesh.jewel(k),lit=true)
                crown=it
            }
            flower.move(0f,y,0f)
            flower.angle(26f,id*27f,0f)
            sprout=if(first) -1L else time
            size(1f)
        }
        private fun size(f:Float){
            val k=if(last.ripe)1f else .36f+.10f*last.steps
            crown?.resize(k*f,if(last.ripe)f else .77f*f,k*f)
        }
        fun animate(time:Long,quiet:Boolean){
            if(sprout<0L)return
            val t=if(quiet)1f else ((time-sprout)/420f).coerceIn(0f,1f)
            size(.63f+.37f*t+.29f*sin(PI*t).toFloat())
            if(t==1f)sprout= -1
        }
    }
    private inner class GardenRig{
        val host=GardenMesh.base.let{group(root,"JewelGarden",it.x,it.y,it.z)}
        val beds=GardenMesh.all.map{GardenPlant(host,it)}
        private val selected=torus(host,"PairAnchor",0f,0f,0f,.064f,.004f,0x22FFF9,true)
        private val focus=torus(host,"PlanterFocus",0f,0f,0f,.071f,.004f,0xFFCD21,true)
        private var before:BloomGarden?=null
        private var origin= -1
        private var pointed= -1
        init{
            meshFurniture(host,"StairGarden",GardenMesh.deck(),finishes=GardenMesh.finishes)
        }
        fun ring(mark:Entity,id:Int){
            mark.enabled=id in GardenMesh.all
            if(id in GardenMesh.all){
                val p=GardenMesh.local[id]
                mark.move(p.x,p.y+.046f,p.z)
            }
        }
        fun show(b:BloomGarden?,pick:Int,hover:Int,now:Long,quiet:Boolean){
            if(b==null){
                if(before!=null)host.enabled=false
                before=null
                return
            }
            if(before==null)host.enabled=true
            if(before!==b)for(bed in beds)bed.set(b,now,before==null)
            if(before==null || origin!=pick){ring(selected,pick);origin=pick}
            if(before==null || pointed!=hover){ring(focus,hover);pointed=hover}
            before=b
            for(bed in beds)bed.animate(now,quiet)
        }
    }
    fun showGarden(state:ForgeSceneState,focus:Int,now:Long){
        if(state.garden!=null && nursery==null)nursery=GardenRig()
        nursery?.show(state.garden,state.gardenFrom,focus,now,state.reducedEffects)
    }

    private var circuitTable:CircuitRig?=null
    private inner class RelayPiece(parent:Entity,val index:Int){
        private val pos=CircuitMesh.local[index]
        private val pad=group(parent,"Relay$index",pos.x,pos.y,pos.z)
        private val rotor=group(pad,"RelaySpindle",0f,0f,0f)
        private val paths=mutableMapOf<Int,Entity>()
        private val links=mutableMapOf<Int,Entity>()
        private var path:Entity?=null
        private var corners:Entity?=null
        private var lamp:Entity?=null
        private var dim:Entity?=null
        private var counter:Entity?=null
        private var from=0f
        private var to=0f
        private var rotation=0f
        private var start=0L
        private var settled=true

        fun set(run:CircuitRun,prev:CircuitRun?,time:Long,quiet:Boolean){
            val board=run.board
            val mask=board.tree[index]
            val shape=CircuitMesh.profile(mask)
            val on=run.lit and (1 shl index)!=0
            val key=shape+if(on)16 else 0
            val wire=paths.getOrPut(key){
                meshFurniture(rotor,"Lightway$key",CircuitMesh.path(shape,on),lit=true).single()
            }
            if(path!==wire){
                path?.enabled=false
                path=wire
                wire.enabled=true
            }
            if(prev?.id!=run.id){
                corners?.enabled=false
                corners=when{
                    board.set[index]<0->links.getOrPut(-1){
                        group(pad,"Pins",0f,0f,0f).also{
                            meshFurniture(it,"AnchoredPins",CircuitMesh.rivets(),finishes=CircuitMesh.finishes)
                        }
                    }
                    board.linked(index)->{
                        val band=board.set[index]
                        links.getOrPut(band){
                            meshFurniture(pad,"Band$band",CircuitMesh.corners(CircuitMesh.bands[band]),lit=true).single()
                        }
                    }
                    else->null
                }
                corners?.enabled=true
                val inverse=board.sign[index]<0
                if(inverse && counter==null){
                    counter=box(pad,"Inverse",-.034f,.011f,-.034f,.017f,.004f,.006f,0xFFFFFF,true)
                }
                counter?.enabled=inverse
                val end=board.destinations and (1 shl index)!=0
                if(end && lamp==null){
                    lamp=stone(pad,Gem.JADE,Point(0f,.017f,0f),.014f)
                    dim=torus(pad,"GlassSocket",0f,.011f,0f,.014f,.0024f,0xFF8962,true)
                }
            }
            val terminal=board.destinations and (1 shl index)!=0
            lamp?.enabled=terminal && on
            dim?.enabled=terminal && !on
            val target=-90f*(CircuitMesh.direction(mask,shape)+board.offset(run.turns,index))
            if(prev?.id!=run.id || quiet){
                from=target
                to=target
                rotation=target
                rotor.angle(0f,target,0f)
                settled=true
                return
            }
            var turn=(target-rotation)%360f
            if(turn>180f)turn-=360f
            if(turn< -180f)turn+=360f
            if(kotlin.math.abs(turn)<.01f){settled=true;return}
            from=rotation
            to=rotation+turn
            start=time
            settled=false
        }
        fun tick(now:Long,quiet:Boolean){
            if(settled)return
            val f=if(quiet)1f else ((now-start)/190f).coerceIn(0f,1f)
            rotation=from+(to-from)*f*f*(3f-2f*f)
            rotor.angle(0f,rotation,0f)
            settled=f>=1f
        }
    }
    private inner class CircuitRig{
        private val pivot=CircuitMesh.base
        val host=group(root,"StarLoom",pivot.x,pivot.y,pivot.z)
        private val pieces:List<RelayPiece>
        private val target:Entity
        private val focus:Entity
        private val source:Entity
        private var previous:CircuitRun?=null
        private var lastFocus= -1
        init{
            meshFurniture(host,"LoomBase",CircuitMesh.deck(),finishes=CircuitMesh.finishes)
            pieces=List(16){RelayPiece(host,it)}
            target=meshFurniture(host,"LampSuggestion",CircuitMesh.corners(0xFFFFFF,.039f,.014f),lit=true).single()
            focus=meshFurniture(host,"LampFocus",CircuitMesh.corners(0xFFB600,.053f,.012f),lit=true).single()
            source=group(host,"Sunstone",0f,0f,0f)
            stone(source,Gem.SUN,Point(0f,.023f,0f),.022f)
            torus(source,"Corona",0f,.012f,0f,.026f,.003f,0xFFE011,true)
            focus.enabled=false
            target.enabled=false
        }
        private fun at(marker:Entity,i:Int){
            marker.enabled=i in 0..15
            if(i in 0..15){
                val p=CircuitMesh.local[i]
                marker.move(p.x,p.y,p.z)
            }
        }
        fun show(run:CircuitRun?,hover:Int,time:Long,quiet:Boolean){
            if(run==null){
                if(previous!=null)host.enabled=false
                previous=null
                return
            }
            if(previous!=run){
                if(previous==null)host.enabled=true
                at(source,run.board.source)
                at(target,run.suggested)
                pieces.forEach{it.set(run,previous,time,quiet)}
            }
            if(previous==null || hover!=lastFocus || previous?.done!=run.done){
                lastFocus=hover
                at(focus,if(run.done)-1 else hover)
            }
            previous=run
            pieces.forEach{it.tick(time,quiet)}
        }
    }
    fun showCircuit(state:ForgeSceneState,focus:Int,now:Long){
        if(state.circuit!=null && circuitTable==null)circuitTable=CircuitRig()
        circuitTable?.show(state.circuit,focus,now,state.reducedEffects)
    }

    private var railway:ClockRig?=null
    private data class Station(val star:Entity,val storm:Entity,val open:Entity,val hint:Entity,val eye:Entity)
    private inner class ClockRig{
        private val pivot=ClockMesh.center
        val host=group(root,"TimeRail",pivot.x,pivot.y,pivot.z)
        private val places:List<Station>
        private val fleet=mutableMapOf<Engine,Entity>()
        private val compass=group(host,"WeatherHand",0f,.033f,0f)
        private var last:RailTrip?=null
        private var lit= -1
        private var departure=0L
        private var arc=0
        private var finished=true
        init {
            meshFurniture(host,"ConcentricTracks",ClockMesh.track(),finishes=ClockMesh.finishes)
            for(radius in listOf(.093f,.122f,.185f,.279f))
                torus(host,"BraidedRail",0f,.005f,0f,radius,.003f,ClockMesh.GOLD,true)
            cylinder(host,"SignalHub",0f,0f,0f,.043f,.070f,ClockMesh.DARK)
            torus(host,"Roundhouse",0f,.022f,0f,.065f,.004f,0xFFA632,true)
            box(compass,"Index",0f,0f,-.036f,.009f,.007f,.084f,0xFFB44F,true)
            for(s in listOf(-1f,1f))box(compass,"Arrow",s*.009f,0f,-.065f,.007f,.008f,.026f,
                0xFFF182,true).angle(0f,s*44f,0f)
            stone(host,Gem.JADE,Point(0f,.036f,0f),.019f)
            places=ClockMesh.local.mapIndexed{i,p->
                val face=group(host,"Station$i",p.x,p.y,p.z)
                cylinder(face,"Tile",0f,0f,0f,.016f,.049f,ClockMesh.DARK)
                torus(face,"Lip",0f,.008f,0f,.047f,.002f,ClockMesh.GOLD,true)
                val numeral=group(face,"Number$i",0f,.010f,0f)
                meshFurniture(numeral,"Numeral$i",ClockMesh.number(i),lit=true)
                val gold=stone(face,Gem.SUN,Point(.034f,.021f,0f),.0165f)
                val wind=group(face,"Storm",-.034f,.018f,0f)
                for(s in listOf(-1f,1f))box(wind,"Bolt",0f,0f,0f,.0075f,.007f,.033f,0xFF1640,true)
                    .angle(0f,s*45f,0f)
                val open=torus(face,"Route",0f,.013f,0f,.054f,.0038f,0x16FFE3,true)
                val hint=torus(face,"Guidance",0f,.016f,0f,.063f,.005f,0xE239FF,true)
                val eye=torus(face,"Aim",0f,.019f,0f,.043f,.004f,0xFFFFCE,true)
                Station(gold,wind,open,hint,eye)
            }
        }
        fun hide(){
            if(last!=null)host.enabled=false
            last=null
        }
        fun update(r:RailTrip,focus:Int,now:Long,quiet:Boolean){
            val old=last
            val b=r.board
            if(old==null || old.engine!=r.engine){
                host.enabled=true
                fleet.values.forEach{it.enabled=false}
                fleet.getOrPut(r.engine){
                    group(host,"Express${r.engine}",0f,0f,0f).also{
                        meshFurniture(it,"Engine${r.engine}",ClockMesh.engine(r.engine),finishes=ClockMesh.finishes)
                        it.resize(.85f,.85f,.85f)
                    }
                }.enabled=true
            }
            if(old!=r || lit!=focus){
                val open=r.jumps()
                places.forEachIndexed{i,p->
                    p.star.enabled=b.stars.railBit(i)
                    p.storm.enabled=b.storm.railBit(i)
                    p.open.enabled=i in open
                    p.hint.enabled=i==b.suggested
                    p.eye.enabled=i==focus
                }
                last=r
                lit=focus
                if(old==null || old.board.steps!=b.steps){
                    arc=if(old==null || old.stop!=r.stop)0 else ((b.lane-old.board.lane+4) and 7)-4
                    departure=now
                    finished=false
                }
            }
            if(finished)return
            val t=if(quiet || arc==0)1f else ((now-departure)/295f).coerceIn(0f,1f)
            val u=t*t*(3f-2f*t)
            val valence =b.lane-arc*(1f-u)
            val p=ClockMesh.orbit(valence.toDouble(),.1075f,.011f)
            val model=fleet.getValue(r.engine)
            model.move(p.x,p.y,p.z)
            model.angle(0f,-45f*valence+(if(r.reverseSign<0)180f else 0f),0f)
            compass.angle(0f,-45f*valence,0f)
            finished=t>=1f
        }
    }
    fun showRail(state:ForgeSceneState,focus:Int,now:Long){
        val r=state.rail
        if(r==null || !r.onTrack){railway?.hide();return}
        val rig=railway ?:ClockRig().also{railway=it}
        rig.update(r,focus,now,state.reducedEffects)
    }

    private class KiteRig(val bird:Entity,val links:List<Entity>,val azimuth:Entity,
                          val elevation:Entity,val cord:Entity,val flight:KiteFlight=KiteFlight())

    private fun buildKite(shell:Entity):Pavilion{
        // All points are metres in the existing terrace. No change to the shared player origin.
        val owner=group(shell,"MeadowPlacement",0f,0f,0f)
        val fitted=group(owner,"KiteScene",0f,0f,0f)
        fitted.resize(1f,1f,1f)
        val hub=KiteMeadow.pivot
        val bird=group(fitted,"WindSwallow",hub.x,hub.y,hub.z)
        meshFurniture(bird,"PaperPlumage",KiteMeadow.paper(),lit=true)
        meshFurniture(bird,"BambooBow",KiteMeadow.frame(),finishes=SkyPavilion.finishes)
        val links=mutableListOf<Entity>()
        for(d in listOf(-1,1)){
            val tip=KiteMeadow.tip(d.toFloat())
            val silk=KiteMeadow.silk(d<0)
            var joint=bird
            for(i in 0..2){
                val at=if(i==0)tip else Point(0f,-KiteMeadow.LINK,0f)
                joint=group(joint,"Ribbon_${d}_$i",at.x,at.y,at.z)
                meshFurniture(joint,"Brocade_${d}_$i",silk,lit=true)
                links+=joint
            }
            val chime=group(joint,"FlowerChime$d",0f,-KiteMeadow.LINK,0f)
            meshFurniture(chime,"ChimeBrass$d",KiteMeadow.bell(),lit=true)
            links+=chime
        }
        val post=KiteMeadow.spool
        val coil=group(fitted,"Windlass",post.x,post.y,post.z)
        meshFurniture(coil,"CottonReel",KiteMeadow.post(),finishes=SkyPavilion.finishes)
        val az=group(coil,"ThreadYaw",0f,0f,0f)
        val el=group(az,"ThreadPitch",0f,0f,0f)
        val cord=group(el,"ThreadSpan",0f,0f,0f)
        meshFurniture(cord,"KiteThread",KiteMeadow.line(),lit=true)
        val petal=Ginkgo.single().surfaces.values.single()
        val petalMesh=shape("BreezePetal",petal.points,petal.triangles,petal.uvs)
        val floating=List(12){i->node(fitted,"PeachDrift$i",petalMesh,
            if(i%3==0)KiteMeadow.CREAM else KiteMeadow.PINK,true).also{it.enabled=false}}
        val rig=KiteRig(bird,links,az,el,cord)
        placeKite(rig,true)
        return Pavilion(shell,emptyList(),floating,bird,kite=rig)
    }

    private fun placeKite(rig:KiteRig,still:Boolean){
        val flight=rig.flight
        val center=KiteMeadow.pivot+Point(flight.cross,flight.climb,0f)
        rig.bird.move(center.x,center.y,center.z)
        rig.bird.angle(0f,0f,flight.bank)
        val delta=center+Point(0f,0f,.263f)-KiteMeadow.spool
        val radial=sqrt(delta.x*delta.x+delta.z*delta.z)
        val deg=(180/PI).toFloat()
        rig.azimuth.angle(0f,kotlin.math.atan2(delta.x,delta.z)*deg,0f)
        rig.elevation.angle(kotlin.math.atan2(radial,delta.y)*deg,0f,0f)
        rig.cord.resize(1f,sqrt(delta.dot(delta)),1f)
        for((index,joint) in rig.links.withIndex()){
            val side=if(index<4)-1f else 1f
            val n=index%4
            val wave=if(still)0f else sin(4*flight.phase-.72*n+.36*side).toFloat()
            val bend=when(n){
                0->side*22f+wave*8f-flight.bank*.62f
                3->-side*12f-wave*11f
                else->wave*10f-3f*side
            }
            joint.angle(if(n==0)10f else wave*4f,0f,bend)
        }
    }

    private fun animateKite(p:Pavilion,rig:KiteRig,now:Long,state:ForgeSceneState){
        val frozen=state.reducedEffects || state.readingGuide || state.kitePhoto
        val mode=if(state.kitePhoto)1f else 0f
        if(frozen && p.quiet==true && p.gathering==mode)return
        p.quiet=frozen
        p.gathering=mode
        rig.flight.update(now,frozen,state.kitePhoto,if(state.active)state.chain else 0)
        placeKite(rig,frozen)
        for((i,flower) in p.motes.withIndex()){
            if(frozen){flower.enabled=false;continue}
            val u=((now+i*1747L)%9400L)/9400f
            val a=2*PI*u
            val size=.053f*sin(PI*u).toFloat()
            flower.enabled=size>.002f
            flower.move(-4.1f+u*8.2f,2.5f+.16f*(i%6)+.35f*sin(2*a+i).toFloat(),-4.94f-.12f*(i%5))
            flower.resize(size,size*.77f,size)
            flower.angle(11f,34f*sin(a).toFloat(),720f*u)
        }
    }

    private fun buildPavilion(world:WorkshopVista):Pavilion {
        val shell=group(roomFloor,"Terrace_${world.name}",0f,0f,0f)
        val ocean=world==WorkshopVista.REEF
        val sky=SkyPavilion.sky(ocean)
        val horizon=node(shell,"DistantHorizon",shape(if(ocean)"ReefDome" else "DistantHorizon",sky.points,sky.triangles,sky.uvs),
            if(world==WorkshopVista.CALDERA)0xA9483D else 0x6089BE,true)
        surface(requireNotNull(world.horizon),horizon)
        meshFurniture(shell,"Terrace_${world.name}",SkyPavilion.terrace(world),finishes=SkyPavilion.finishes)
        meshFurniture(shell,"Inlay_${world.name}",SkyPavilion.lit(world),lit=true)
        if(world==WorkshopVista.KITE)return buildKite(shell)
        val jewel=SkyPavilion.jewel(world.radiance).surfaces.values.single()
        val cut=shape("PavilionJewel",jewel.points,jewel.triangles,jewel.uvs)
        fun gem(group:Entity,name:String,tint:Int,where:Point,size:Float):Entity =
            node(group,name,cut,tint,true).apply {
                move(where.x,where.y,where.z)
                resize(size,size,size)
            }
        val rotors=mutableListOf<Entity>()
        val tails=mutableListOf<Entity>()
        val tint=world.radiance
        val focal=when(world) {
            WorkshopVista.THUNDER -> Point(0f,3.27f,-6.85f)
            WorkshopVista.PHOENIX -> Point(0f,3.88f,-7.33f)
            WorkshopVista.BAZAAR -> Point(0f,3.05f,-5.9f)
            WorkshopVista.WHALE -> Point(0f,3.02f,-6.01f)
            WorkshopVista.GROVE -> Point(0f,2.91f,-4.12f)
            WorkshopVista.CLOCK -> Point(0f,3.18f,-4.03f)
            WorkshopVista.PALACE -> Point(0f,2.73f,-3.75f)
            WorkshopVista.AURORA -> Point(0f,3.12f,-3.88f)
            WorkshopVista.HARBOR -> Point(2.89f,2.63f,-3.39f)
            else -> Point(-2.85f,2.95f,-3.21f)
        }
        val host=group(shell,"Crest_${world.name}",focal.x,focal.y,focal.z)
        val origin=Point(0f,0f,0f)
        when(world) {
            WorkshopVista.THUNDER->{
                meshFurniture(host,"CloudGate",StormIsle.gate(),finishes=SkyPavilion.finishes)
                meshFurniture(host,"GateBeacons",StormIsle.beacons(),lit=true)
                for(i in 0..1){
                    val ring=group(host,"ThunderHalo$i",0f,0f,.11f*i)
                    meshFurniture(ring,"RainCircle$i",StormIsle.ring(i==0),lit=i==1,finishes=SkyPavilion.finishes)
                    rotors+=ring
                    val arc=group(host,"ThunderFork$i",0f,0f,0f)
                    meshFurniture(arc,"Charge$i",StormIsle.lightning(if(i==0)-1 else 1),lit=true)
                    arc.enabled=false
                    tails+=arc
                }
            }
            WorkshopVista.PHOENIX->{
                val walls=SunPhoenix.gate()
                val lights=mutableListOf<Entity>()
                for(d in listOf(-1,1)){
                    val pier=group(shell,"SunGate$d",2.765f*d,0f,-2.878f)
                    pier.angle(0f,-39f*d,0f)
                    meshFurniture(pier,"SunCrestGates",walls,finishes=SunPhoenix.finishes)
                    for(k in 0..4){
                        val i=lights.size
                        val at=SunPhoenix.light(k)+Point(0f,0f,.099f)
                        lights+=gem(pier,"SpireCity$i",SunPhoenix.colors[i],at,.091f)
                    }
                }
                val base=group(shell,"PhoenixRoost",SunPhoenix.perch.x,0f,SunPhoenix.perch.z)
                meshFurniture(base,"LapisLotusPlinth",SunPhoenix.roost(),finishes=SunPhoenix.finishes)
                meshFurniture(host,"VermilionBreast",SunPhoenix.breast(),finishes=SunPhoenix.finishes)
                fun part(name:String,pos:Point,geo:FurnitureGeometry):Entity{
                    val root=group(host,name,pos.x,pos.y,pos.z)
                    meshFurniture(root,name+"Plumes",geo,finishes=SunPhoenix.finishes)
                    return root
                }
                val head=part("CrestedHead",SunPhoenix.neck,SunPhoenix.head())
                val left=part("PhoenixLeft",SunPhoenix.wing(-1),SunPhoenix.pinion(-1))
                val right=part("PhoenixRight",SunPhoenix.wing(1),SunPhoenix.pinion(1))
                val train=part("PhoenixTrain",SunPhoenix.rump,SunPhoenix.train())
                phoenix=PhoenixRig(host,head,left,right,train,lights)
            }
            WorkshopVista.BAZAAR->{
                val posts=DuneCaravan.kiosk()
                val bands=DuneCaravan.glow()
                val lanterns=mutableListOf<Entity>()
                for(d in listOf(-1,1)){
                    val stall=group(shell,"OasisStall$d",d*2.99f,0f,-2.17f)
                    stall.angle(0f,-54f*d,0f)
                    meshFurniture(stall,"OasisArchitecture",posts,finishes=DuneCaravan.finishes)
                    meshFurniture(stall,"KioskWindows",bands,lit=true)
                    for(k in 0..3){
                        val i=lanterns.size
                        val pos=DuneCaravan.lantern(k)
                        val at=group(stall,"MerchantLight$i",pos.x,pos.y,pos.z)
                        meshFurniture(at,"BuyerGlass$i",DuneCaravan.lamp(DuneCaravan.colors[i]),lit=true)
                        at.enabled=false
                        lanterns+=at
                    }
                }
                meshFurniture(host,"SilkCarpet",DuneCaravan.rug(),finishes=DuneCaravan.finishes)
                meshFurniture(host,"CaravanCargo",DuneCaravan.cargo(),finishes=DuneCaravan.finishes)
                val a=DuneCaravan.hinge
                val top=group(host,"LockedHinge",a.x,a.y,a.z)
                meshFurniture(top,"CopperChestLid",DuneCaravan.lid(),finishes=DuneCaravan.finishes)
                val trove=group(host,"CaravanLights",0f,0f,0f)
                meshFurniture(trove,"Emeralds",DuneCaravan.riches(),lit=true)
                trove.enabled=false
                caravan=CaravanRig(host,top,trove,lanterns)
            }
            WorkshopVista.WHALE->{
                val portals=CloudWhale.portal()
                val lights=mutableListOf<Entity>()
                for(side in listOf(-1,1)){
                    val pier=group(shell,"TransitPier$side",side*2.56f,0f,-3.00f)
                    pier.angle(0f,side*-40f,0f)
                    meshFurniture(pier,"TransitArch",portals,finishes=CloudWhale.finishes)
                    for(i in 0..6){
                        val id=lights.size+1
                        val lamp=CloudWhale.socket(i)+Point(0f,0f,.052f)
                        lights+=gem(pier,"RelayStar$id",CloudWhale.palette[(id-1)%4],lamp,.088f)
                    }
                }
                fun piece(parent:Entity,name:String,pt:Point,geometry:FurnitureGeometry)=
                    group(parent,name,pt.x,pt.y,pt.z).also{
                        meshFurniture(it,name+"Surface",geometry,finishes=CloudWhale.finishes)
                    }
                meshFurniture(host,"CloudMantle",CloudWhale.body(),finishes=CloudWhale.finishes)
                meshFurniture(host,"WhaleConstellation",CloudWhale.markings(),lit=true)
                val tail=piece(host,"WhalePeduncle",CloudWhale.tail,CloudWhale.tailStock())
                val tip=piece(tail,"WhaleFluke",CloudWhale.flukes,CloudWhale.flukePair())
                val near=piece(host,"NearFlipper",CloudWhale.shoulder(1),CloudWhale.flipper(1))
                val far=piece(host,"FarFlipper",CloudWhale.shoulder(-1),CloudWhale.flipper(-1))
                swimmer=WhaleRig(host,tail,tip,near,far,lights)
            }
            WorkshopVista.GROVE->{
                val boughs=Ginkgo.tree()
                val stone=Ginkgo.perch()
                val torso=Ginkgo.deer()
                val head=Ginkgo.head()
                for(d in listOf(-1f,1f)){
                    val tree=group(shell,"GinkgoTree",3.25f*d,0f,-2.08f)
                    tree.angle(0f,if(d<0)14f else 152f,0f)
                    meshFurniture(tree,"LeavesAndBranches",boughs,finishes=Ginkgo.finishes)
                    val stand=group(shell,"HindPerch",1.03f*d,0f,-3.38f)
                    stand.angle(0f,if(d<0)-23f else -157f,0f)
                    val seatHeight=1.6f
                    meshFurniture(stand,"LotusSeat",stone,finishes=Ginkgo.finishes).forEach{it.resize(1f,seatHeight,1f)}
                    val body=group(stand,"LakeStag",0f,.48f*seatHeight,0f)
                    meshFurniture(body,"SpiritCoat",torso,finishes=Ginkgo.finishes)
                    val a=Ginkgo.joint
                    val skull=group(body,"AntlerPivot",a.x,a.y,a.z)
                    meshFurniture(skull,"StagMask",head,finishes=Ginkgo.finishes)
                    rotors+=skull
                }
                meshFurniture(host,"GinkgoOrnaments",Ginkgo.seals(),finishes=Ginkgo.finishes)
                torus(host,"GoldenMedallion",0f,0f,0f,.61f,.013f,Ginkgo.GOLD).angle(90f,0f,0f)
                torus(host,"AutumnPearl",0f,0f,.019f,.141f,.013f,Ginkgo.GOLD).angle(90f,0f,0f)
                for(i in 0..11){
                    val pos=Ginkgo.socket(i)+Point(0f,0f,.061f)
                    groveAwards+=gem(host,"Keepsake$i",Ginkgo.colors[i%4],pos,.079f)
                }
            }
            WorkshopVista.CLOCK->{
                meshFurniture(host,"MeridianDial",ClockMesh.dial(),finishes=ClockMesh.finishes)
                meshFurniture(host,"MeridianScale",ClockMesh.ticks(),lit=true)
                val offsets=listOf(Point(0f,0f,.005f),Point(-.524f,0f,.005f),Point(.524f,0f,.005f))
                for((index,pivot) in offsets.withIndex()){
                    val wheel=group(host,"Wheel$index",pivot.x,pivot.y,pivot.z)
                    val c=if(index==0)ClockMesh.GOLD else ClockMesh.COPPER
                    meshFurniture(wheel,"MeridianWheel$index",
                        ClockMesh.cog(if(index==0).334f else .222f,if(index==0)18 else 12,c),finishes=ClockMesh.finishes)
                    rotors+=wheel
                }
                for(i in 0..1){
                    val hand=group(host,"MeridianHand$i",0f,0f,.115f+i*.038f)
                    meshFurniture(hand,"HandMesh$i",ClockMesh.hand(i==1),lit=true)
                    rotors+=hand
                }
                gem(host,"ClockBoss",0xFFCF58,Point(0f,0f,.193f),.093f)
                for(a in listOf(-1f,1f))gem(host,"Weight",tint,Point(.74f*a,-1.765f,-.03f),.110f)
                gem(host,"Pendant",0x50FFE4,Point(0f,-2.04f,0f),.157f)
            }
            WorkshopVista.PALACE->{
                for((i,yaw) in GalaPalace.bearings.withIndex()){
                    val angle=yaw*PI/180
                    val stand=group(shell,"BannerStand$i",4.19f*sin(angle).toFloat(),0f,-4.19f*cos(angle).toFloat())
                    stand.angle(0f,-yaw,0f)
                    meshFurniture(stand,"GalaStaff",GalaPalace.standard(),finishes=GalaPalace.finishes)
                    val cloth=group(stand,"Silk$i",0f,2.91f,.119f)
                    meshFurniture(cloth,"GalaSash$i",GalaPalace.banner(i),finishes=GalaPalace.finishes)
                    rotors+=cloth
                    for(k in -1..1){
                        val spot=Point(.184f*k,3.075f,.105f)
                        val socket=gem(stand,"Setting$k",0x713E29,spot,.092f)
                        socket.resize(.087f,.102f,.035f)
                        courtOrnaments+=gem(stand,"Award$k",if(k==0)GalaPalace.jewels[i] else 0xFFF379,
                            spot+Point(0f,0f,.042f),.078f)
                    }
                }
                meshFurniture(host,"Crown",GalaPalace.crown(),finishes=GalaPalace.finishes)
                for(k in -1..1){
                    courtOrnaments+=gem(host,"Diadem$k",if(k==0)0x64FFDD else 0xFFF346,
                        Point(k*.247f,-.026f,.526f),.085f)
                }
                for(i in 0..2){
                    val podium=group(shell,"Podium$i",.947f*(i-1),0f,-3.68f)
                    meshFurniture(podium,"Pedestal",GalaPalace.plinth(),finishes=GalaPalace.finishes)
                    val cup=group(podium,"Champion$i",0f,1.02f,0f)
                    meshFurniture(cup,"GalaCup$i",GalaPalace.trophy(i),finishes=GalaPalace.finishes)
                    courtOrnaments+=cup
                }
                check(courtOrnaments.size==24)
                tails+=host
            }
            WorkshopVista.REEF->{
                marine=SeaLife.entries.map{life->
                    val label=life.name
                    val pivot=group(shell,"Swimmer_$label",0f,0f,0f)
                    val body=group(pivot,"Body_$label",0f,0f,0f)
                    meshFurniture(body,"Profile_$label",OceanGeometry.body(life),finishes=emptyMap())
                    val sides=if(life==SeaLife.RAY || life==SeaLife.TURTLE)listOf(-1,1) else listOf(1)
                    val limbs=sides.map{side->
                        val joint=OceanGeometry.hinge(life,side)
                        val part=group(body,"Joint_${label}_$side",joint.x,joint.y,joint.z)
                        meshFurniture(part,"Fin_${label}_$side",OceanGeometry.appendage(life,side),finishes=emptyMap())
                        part
                    }
                    val ring=torus(pivot,"Focus_$label",0f,0f,0f,.417f,.013f,0x37FFAC,true)
                    ring.angle(90f,0f,0f)
                    val beacon=group(pivot,"SunSpot_$label",0f,.341f,0f)
                    val backing=cylinder(beacon,"Medal_$label",0f,.006f,-.018f,.019f,.115f,0x20275A)
                    backing.angle(90f,0f,0f)
                    gem(beacon,"Pearl_$label",0xFFDB18,origin,.056f)
                    for(n in 0..3){
                        val a=n*PI/2
                        box(beacon,"Ray$n",.088f*cos(a).toFloat(),.088f*sin(a).toFloat(),0f,
                            .054f,.016f,.012f,0xFFAC12,true).angle(0f,0f,90f*n)
                    }
                    MarineRig(pivot,body,limbs,beacon,ring)
                }
            }
            WorkshopVista.FESTIVAL->{
                repeat(9){i->
                    val shade=listOf(0xFF522E,0xFFB932,0xFF6384)[i%3]
                    val light=group(shell,"RiverLight$i",0f,0f,0f)
                    rotors+=light
                    val r=.48f+.11f*(i%4)
                    light.resize(r,r,r)
                    meshFurniture(light,"LampSkeleton",SkyPavilion.lantern(),finishes=SkyPavilion.finishes)
                    meshFurniture(light,"SilkLamp",SkyPavilion.silk(shade),lit=true)
                }
            }
            WorkshopVista.JADE->{
                repeat(5){i->
                    val color=listOf(0xFF551F,0xFFBF24,0xEC3988)[i%3]
                    val fish=group(shell,"Koi$i",0f,0f,0f)
                    rotors+=fish
                    val tail=group(fish,"CaudalFan$i",GardenKoi.HINGE,.016f,0f)
                    tails+=tail
                    val r=listOf(1.17f,.69f,.82f,1.04f,.76f)[i]
                    fish.resize(r,r,r)
                    meshFurniture(fish,"KoiBody$color",GardenKoi.body(color),finishes=emptyMap())
                    meshFurniture(tail,"KoiTail$color",GardenKoi.tail(color),finishes=emptyMap())
                }
            }
            WorkshopVista.AURORA -> {
                for((i,r) in listOf(.465f,.355f,.245f).withIndex()) {
                    val ring=group(host,"AstralOrbit$i",0f,0f,0f)
                    rotors+=ring
                    torus(ring,"OrreryBand$i",0f,0f,0f,r,.010f,0xFFC446,true)
                    if(i==0)repeat(8){ k->
                        val a=k*PI/4
                        gem(ring,"GiltStar$k",0xFFEB8C,
                            Point(r*cos(a).toFloat(),0f,r*sin(a).toFloat()),if(k%2==0).038f else .027f)
                    }
                }
                torus(host,"StarCoreHalo",0f,0f,0f,.159f,.0055f,0x80DAFF,true).angle(68f,12f,0f)
            }
            WorkshopVista.HARBOR -> {
                host.angle(0f,-40f,0f)
                val wheel=group(host,"SailRotor",0f,0f,0f)
                rotors+=wheel
                meshFurniture(wheel,"Sails",SkyPavilion.windwheel(),finishes=SkyPavilion.finishes)
                cylinder(host,"WindTower",0f,-1.33f,-.31f,2.68f,.10f,0x85502C)
                box(host,"Spindle",0f,0f,-.17f,.20f,.18f,.42f,brass)
                torus(wheel,"WheelRim",0f,0f,-.165f,1.135f,.018f,0xF5AF5C,true).angle(90f,0f,0f)
            }
            else -> {
                host.angle(0f,38f,0f)
                for(i in 0..1) {
                    val rotor=group(host,"SunSeal$i",0f,0f,0f)
                    rotors+=rotor
                    val r=.43f-i*.175f
                    torus(rotor,"GoldCorona$i",0f,0f,0f,r,.021f,0xFFAD26,true).angle(90f,0f,0f)
                    for(j in 0..7) {
                        val a=j*PI/4+i*.39
                        val stone=gem(rotor,"SunRay$j",if(i==0)tint else 0xFFED8B,
                            Point(r*cos(a).toFloat(),r*sin(a).toFloat(),0f),.1f)
                        stone.resize(.041f,if(i==0).118f else .066f,.04f)
                        stone.angle(0f,0f,(a*180/PI).toFloat()-90f)
                    }
                }
            }
        }
        val core=if(world==WorkshopVista.THUNDER)
            group(host,"StormHeart",0f,0f,.09f).also{meshFurniture(it,"StormFacet",StormIsle.crystal(),lit=true)}
        else gem(host,"StarHeart",if(world==WorkshopVista.CALDERA)0xFFDB37 else tint,
            if(world==WorkshopVista.HARBOR)Point(0f,0f,.125f) else origin,.12f)
        val motes=if(world==WorkshopVista.GROVE){
            val leaf=Ginkgo.single().surfaces.values.single()
            val mesh=shape("FallingFans",leaf.points,leaf.triangles,leaf.uvs)
            List(18){i->node(shell,"AutumnFan$i",mesh,if(i%3==0)0xFF8E10 else 0xFFDE32,true)}
        }else if(world==WorkshopVista.THUNDER)List(12){i->
            gem(host,"ChargeMote$i",if(i%2==0)StormIsle.WARM else StormIsle.SPARK,origin,.024f)
        }else if(world==WorkshopVista.PHOENIX)List(16){i->
            gem(host,"DawnSun$i",if(i%2==0)0xFFE467 else 0xFF7D17,origin,.02f).also{it.enabled=false}
        }else if(world==WorkshopVista.BAZAAR)List(14){i->
            gem(host,"TradeSpark$i",DuneCaravan.colors[i%8],origin,.019f).also{it.enabled=false}
        }else List(18) { n ->
            gem(shell,"VistaDrift$n",if(n%3==0)0xFFEDBA else tint,origin,.009f)
        }
        if(world==WorkshopVista.PHOENIX || world==WorkshopVista.BAZAAR || world==WorkshopVista.WHALE || world==WorkshopVista.FESTIVAL || world==WorkshopVista.JADE || world==WorkshopVista.REEF || world==WorkshopVista.CLOCK)core.enabled=false
        return Pavilion(shell,rotors,motes,core,tails)
    }

    private fun lanternDance(p:Pavilion,now:Long,quiet:Boolean,koi:Boolean,lit:Int){
        val dt=if(p.updated==0L)0f else (now-p.updated).coerceIn(0L,150L)/1000f
        p.updated=now
        val goal=if(lit==5)1f else 0f
        p.gathering=if(quiet)0f else p.gathering+(goal-p.gathering)*(dt*1.55f).coerceAtMost(1f)
        val t=if(quiet)0.0 else (now%120000L)*2.0*PI/120000.0
        if(koi && !quiet){
            val bearing=p.schoolBearing
            val path=kotlin.math.atan2(-sin(bearing),cos(bearing))
            p.schoolBearing=(bearing+if(goal==1f)path.coerceIn(-.62,.62)*dt else .15708*dt)%(2*PI)
        }
        for((i,host)in p.rotors.withIndex()){
            if(koi){
                // Compact the shoal around the nearest bearing without winding around a pole.
                val drift=13*t+2.1*i
                val spacing=(1f-p.gathering)*2*PI/5+p.gathering*.31
                val turn=p.schoolBearing+(i-2)*spacing+.045*sin(drift)
                val radius=3.13+.24*(i%3)+.08*sin(t*7+i)
                host.move((radius*sin(turn)).toFloat(),(1.82+.39*(i%3)+.16*sin(drift)).toFloat(),(-radius*cos(turn)).toFloat())
                host.angle(3f*cos(drift).toFloat(),(-turn*180/PI).toFloat()+6f*sin(t*29+i).toFloat(),6f*cos(drift).toFloat())
                p.tails[i].angle(0f,22f*sin(t*96+2*i).toFloat(),0f)
            }else{
                val a=(i-4)*2*PI/9+.104*sin(5*t+1.7*i)
                val radius=3.42+.25*cos(3*t+i)
                val y=1.97+.34*(i%4)+.19*sin(11*t+1.1*i)+p.gathering*(.84+.15*(i%3))
                host.move((radius*sin(a)).toFloat(),y.toFloat(),(-radius*cos(a)).toFloat())
                host.angle(5f*cos(t*6+i).toFloat(),(a*57.29578).toFloat(),7f*sin(t*7+i).toFloat())
            }
        }
    }

    private fun shoal(now:Long,state:ForgeSceneState){
        reefPoses=List(marine.size){i->ReefMotion.swim(i,now,state.reducedEffects,state.survey)}
        for((i,r) in marine.withIndex()){
            val a=reefPoses[i]
            val b=a.beat
            val s=a.scale
            val highlight=state.survey>=0 && state.marineFocus==i
            val golden=state.survey>=0 && a.gold
            if(r.showing!=highlight){r.selected.enabled=highlight;r.showing=highlight}
            if(r.glowing!=golden){r.light.enabled=golden;r.glowing=golden}
            r.pivot.move(a.center.x,a.center.y,a.center.z)
            r.pivot.angle(0f,a.bearing,0f)
            r.pivot.resize(s,s,s)
            val bank=when(a.kind){SeaLife.RAY->44f+6f*b;SeaLife.TURTLE->34f+4f*b;else->0f}
            r.body.angle(bank,a.yaw-a.bearing,3.5f*b)
            when(a.kind){
                SeaLife.WHALE->r.limbs[0].angle(0f,0f,b*21f)
                SeaLife.RAY,SeaLife.TURTLE->{
                    val reach=if(a.kind==SeaLife.RAY)23f else 32f
                    r.limbs[0].angle(reach*b,7f*b,0f)
                    r.limbs[1].angle(-reach*b,-7f*b,0f)
                }
                SeaLife.LANTERN->{
                    r.body.resize(1f+.09f*b,1f-.07f*b,1f+.09f*b)
                    r.limbs[0].angle(5f*b,11f*b,8f*b)
                }
                else->r.limbs[0].angle(0f,26f*b,0f)
            }
        }
    }

    private class PhoenixRig(val bird:Entity,val neck:Entity,val left:Entity,val right:Entity,val train:Entity,
                             val lamps:List<Entity>){
        var mask= -1
        var orbit=1.4
        var flap=.0
        var bearing=28.0
        var until=0L
        var sparks=false
    }
    private var phoenix:PhoenixRig?=null

    private fun animatePhoenix(p:Pavilion,now:Long,state:ForgeSceneState){
        val rig=phoenix ?:return
        val low=state.reducedEffects
        if(rig.mask!=state.gateLights){
            if(rig.mask!=-1 && (state.gateLights and rig.mask.inv())!=0 && !low)rig.until=now+8800L
            rig.mask=state.gateLights
            for((i,lamp) in rig.lamps.withIndex())lamp.enabled=(rig.mask and (1 shl i))!=0
        }
        if(low && p.quiet==true)return
        val dt=if(p.updated==0L)0.0 else (now-p.updated).coerceIn(0L,100L)/1000.0
        p.updated=now
        p.quiet=low
        val visit=state.phoenixPhoto || now<rig.until
        val goal=if(visit)1f else 0f
        p.gathering=if(low)1f else p.gathering+(goal-p.gathering).coerceIn(-.47f*dt.toFloat(),.41f*dt.toFloat())
        val x=p.gathering
        val land=x*x*(3f-2f*x)
        val air=1f-land
        rig.orbit=(rig.orbit+dt*.362*air)%(2*PI)
        rig.flap=(rig.flap+dt*(6.7+2.9*air))%(2*PI)
        val phase=rig.orbit
        val beat=rig.flap
        val sweep=sin(beat)
        val t=if(low)0.0 else (now%120000)*PI/60000.0
        val yaw=if(visit || low)14.0 else kotlin.math.atan2(2.723*cos(phase),-1.515*sin(phase))*180/PI
        val delta=(yaw-rig.bearing+540.0)%360.0-180.0
        rig.bearing=if(low)yaw else (rig.bearing+delta.coerceIn(-88*dt,88*dt)+540.0)%360.0-180.0
        val star=SunPhoenix.perch
        // Arc over the rail before settling flush with the roost. Never translate the camera.
        val px=(star.x*land+2.723*sin(phase)*air).toFloat()
        val py=(star.y*land+(3.88+.275*sin(2*phase)+.076*cos(beat))*air+.49*sin(x*PI)).toFloat()
        val pz=(star.z*land+(-7.33+1.515*cos(phase))*air).toFloat()
        rig.bird.move(px,py,pz)
        rig.bird.angle((-6f+3.5*sweep).toFloat()*air,rig.bearing.toFloat(),(9.5*sin(phase)*air).toFloat())
        val angle=((-13+30*sweep)*air+(5.4+2.5*sin(32*t))*land).toFloat()
        val slant=13f*air
        rig.left.angle(0f,-slant,-angle)
        rig.right.angle(0f,slant,angle)
        rig.neck.angle((3.1*sin(58*t)+2.5*air*sweep).toFloat(),(-16*land+11*sin(16*t)).toFloat(),(5*sin(25*t)).toFloat())
        rig.train.angle((-46*air+air*12*sin(beat-1)).toFloat(),(13*air*sin(phase)+land*5*sin(26*t)).toFloat(),
            (4.5*sin(30*t)).toFloat())
        val lit=!low && land>.31f && (visit || rig.sparks)
        if(lit!=rig.sparks){
            rig.sparks=lit
            p.motes.forEach{it.enabled=lit}
        }
        if(!lit)return
        for((i,b) in p.motes.withIndex()){
            val a=2*PI*i/p.motes.size+17*t
            val radius=1.29+.235*sin(3*a)
            val r=(.032+.016*sin(81*t+i)).toFloat()*((land-.31f)*2.1f).coerceIn(.01f,1f)
            b.move((radius*cos(a)).toFloat(),(.38+radius*sin(a)).toFloat(),-.82f)
            b.resize(r,r*1.67f,r)
        }
    }

    private class CaravanRig(val rug:Entity,val top:Entity,val gems:Entity,val lamps:List<Entity>){
        var lights= -1
        var sales= -1
        var until=0L
        var sparks=false
        var visible=false
        var flight=0.0
    }
    private var caravan:CaravanRig?=null
    private fun animateCaravan(p:Pavilion,now:Long,state:ForgeSceneState){
        val rig=caravan ?:return
        if(rig.lights!=state.marketLamps){
            rig.lights=state.marketLamps
            for((i,lamp)in rig.lamps.withIndex())lamp.enabled=rig.lights and (1 shl i)!=0
        }
        val quiet=state.reducedEffects
        if(rig.sales>=0 && rig.sales<state.marketSales && !quiet)rig.until=now+8400L
        rig.sales=state.marketSales
        if(quiet && p.quiet==true)return
        p.quiet=quiet
        val dt=if(p.updated==0L)0.0 else (now-p.updated).coerceIn(0L,100L)/1000.0
        p.updated=now
        val photo=state.caravanPhoto || rig.until>now
        val target=if(photo)1f else 0f
        p.gathering=if(quiet)1f else p.gathering+((target-p.gathering)*dt*1.65).toFloat()
        val near=p.gathering
        val free=1f-near
        rig.flight=(rig.flight+dt*.253*free)%(2*PI)
        val t=rig.flight
        val bob=if(quiet)0f else sin(now%5400L*2*PI/5400).toFloat()
        val slide=sin(t).toFloat()
        val tip=cos(t).toFloat()
        // Keep the central high silhouette clear of the panel and every customer lamp.
        rig.rug.move(free*slide*3.61f,3.02f+.329f*free+.095f*bob,-4.54f-free*(1.42f+.71f*slide*slide))
        rig.rug.angle(17f+8f*near+bob*1.9f,free*(-16f*slide+13f*tip),-6.8f*slide*free+bob*1.8f)
        val u=((near-.55f)/.41f).coerceIn(0f,1f)
        val opening=u*u*(3f-2f*u)
        rig.top.angle(-82f*opening,0f,0f)
        if(rig.visible!=(opening>.16f)){
            rig.visible=opening>.16f
            rig.gems.enabled=rig.visible
        }
        if(rig.visible)rig.gems.move(0f,-.227f*(1f-opening),0f)
        val shower=opening>.65f && !quiet
        if(rig.sparks!=shower){
            rig.sparks=shower
            p.motes.forEach{it.enabled=shower}
        }
        if(!shower)return
        for((i,jewel) in p.motes.withIndex()){
            val period=1550L+79*i
            val phase=((now+711*i)%period).toFloat()/period
            val a=i*2.39996
            val r=.11f+phase*.98f
            val size=.038f*sin(PI*phase).toFloat().coerceAtLeast(.01f)
            jewel.move(cos(a).toFloat()*r,.54f+4f*phase*(1.17f-phase),.12f+sin(a).toFloat()*r*.61f)
            jewel.resize(size,size*1.45f,size)
        }
    }

    private class WhaleRig(val body:Entity,val tail:Entity,val tip:Entity,val near:Entity,val far:Entity,
                           val lights:List<Entity>){
        var masks= -1
        var trips= -1
        var until=0L
        var bearing=16.0
        var orbit=0.0
    }
    private var swimmer:WhaleRig?=null

    private fun animateWhale(p:Pavilion,now:Long,state:ForgeSceneState){
        val rig=swimmer ?:return
        val quiet=state.reducedEffects
        if(rig.masks!=state.whaleLights){
            rig.masks=state.whaleLights
            for((i,lamp) in rig.lights.withIndex())lamp.enabled=rig.masks and (2 shl i)!=0
        }
        if(rig.trips>=0 && state.whaleRounds>rig.trips)rig.until=now+8750L
        rig.trips=state.whaleRounds
        if(p.quiet==true && quiet)return
        if(p.quiet!=quiet){
            p.motes.forEach{it.enabled=!quiet}
            p.quiet=quiet
        }
        val dt=if(p.updated==0L)0.0 else (now-p.updated).coerceIn(0L,100L)/1000.0
        p.updated=now
        val calling=state.whalePhoto || rig.until>now
        val target=if(calling || quiet)1f else 0f
        p.gathering=if(quiet)1f else p.gathering+((target-p.gathering)*dt*1.34).toFloat()
        val pose=p.gathering
        val free=1f-pose
        rig.orbit=(rig.orbit+dt*.233*free)%(2*PI)
        val phase=rig.orbit
        val t=if(quiet)0.0 else (now%120000L)*PI/60000.0
        val glide=sin(10*t)
        val bob=sin(25*t)
        val stroke=if(quiet).0 else 1.0
        val yaw=if(calling || quiet)17.0 else kotlin.math.atan2(-1.51*sin(phase),2.88*cos(phase))*180/PI
        val delta=(yaw-rig.bearing+540.0)%360.0-180.0
        rig.bearing=if(quiet)yaw else (rig.bearing+delta.coerceIn(-54*dt,54*dt)+540.0)%360.0-180.0
        val x=(-2.88*sin(phase)*free-.12*pose).toFloat()
        val y=(3.02+.30*glide*free+.079*bob-.343*pose).toFloat()
        val z=((-7.52+1.51*cos(phase))*free-5.23*pose).toFloat()
        rig.body.move(x,y,z)
        rig.body.angle((-7*glide+pose*7).toFloat(),rig.bearing.toFloat(),(-3.7*bob-2*pose).toFloat())
        rig.tail.angle(0f,0f,(stroke*16*sin(25*t-.83)).toFloat())
        rig.tip.angle(-16f-26f*pose+(stroke*5*glide).toFloat(),0f,(stroke*20*sin(25*t-1.72)).toFloat())
        val sweep=(stroke*12*sin(18*t+.83)).toFloat()
        rig.near.angle(10f+sweep,0f,0f)
        rig.far.angle(-10f-sweep,0f,0f)
        if(quiet)return
        for((i,mote)in p.motes.withIndex()){
            val a=i*2.39996
            val f=((now+i*937L)%6140L)/6140.0
            val weight=sin(f*PI).toFloat()
            val r=.008f+weight*(.017f+.014f*pose)
            mote.resize(r,r*1.47f,r)
            mote.move(x+(cos(a)*1.77).toFloat(),y-.99f+f.toFloat()*2.06f,z+1.04f*sin(a).toFloat())
        }
    }

    private fun animateGrove(p:Pavilion,now:Long,state:ForgeSceneState){
        val quiet=state.reducedEffects
        if(groveProgress!=state.groveSeals){
            groveProgress=state.groveSeals
            for((i,gem)in groveAwards.withIndex())gem.enabled=(groveProgress and (1 shl i))!=0
        }
        if(!quiet && (lastCall!=state.deerCall || groveLast>=0 && state.groveCount>groveLast)){
            groveAt=now
            groveLastEnding=if(lastCall!=state.deerCall) -2 else state.groveEnding
        }
        lastCall=state.deerCall
        groveLast=state.groveCount
        if(quiet)groveAt= -1L
        if(p.quiet==true && quiet)return
        if(p.quiet!=quiet){
            for(m in p.motes)m.enabled=!quiet
            p.quiet=quiet
        }
        val time=if(quiet)0.0 else (now%120000L)*PI/60000.0
        val progress=if(groveAt<0)1.0 else ((now-groveAt)/3150.0).coerceIn(0.0,1.0)
        val wave=sin(PI*progress).toFloat()
        val light=.104f+.049f*wave
        p.glow.resize(light,light,light)
        for((i,g)in groveAwards.withIndex()){
            val size=.079f+if(i==groveLastEnding || groveLastEnding== -2).052f*wave else 0f
            if(groveProgress and (1 shl i)!=0)g.resize(size,size,size)
        }
        for((i,deer) in p.rotors.withIndex()){
            val d=if(i==0)-1f else 1f
            val turn=if(quiet)0f else sin(time*11+3*i).toFloat()
            val graze=if(quiet)0f else (sin(time*15+2*i).toFloat()-1f)*4.3f
            deer.angle(0f,d*(13f+turn*7f+11f*wave),graze+wave*14f)
        }
        if(quiet)return
        for((i,leaf) in p.motes.withIndex()){
            val period=7370L+i*159
            val f=((now+2137L*i)%period).toFloat()/period
            val t=i*2.39996
            val side=if(i%2==0)1f else -1f
            val x=side*(2.59f+.68f*sin(t+f*7).toFloat()-.93f*wave)
            val z= -2.14f+.84f*cos(t+f*3).toFloat()-.73f*wave
            val y=.073f+3.41f*(1f-f)+.48f*wave
            val size=(1.13f+.42f*wave)*sin(f*PI).toFloat().coerceAtLeast(.01f)
            leaf.move(x,y,z)
            leaf.resize(size,size,size)
            leaf.angle(36f*sin(18f*f+i),f*520f,150f*i+275f*f)
        }
    }

    private fun animateStorm(p:Pavilion,now:Long,state:ForgeSceneState){
        val level=if(state.stormPhoto)3 else state.stormChain.coerceIn(0,3)
        val low=state.reducedEffects || state.readingGuide
        if(low && p.quiet==true && p.gathering==level.toFloat())return
        val dt=if(p.updated==0L)0.0 else (now-p.updated).coerceIn(0L,100L)*.001
        p.updated=now
        p.quiet=low
        p.gathering=level.toFloat()
        if(!low)p.schoolBearing=(p.schoolBearing+dt*(.31+.18*level))%(2*PI)
        val a=p.schoolBearing
        val angle=(a*180/PI).toFloat()
        p.rotors[0].angle(0f,0f,angle)
        p.rotors[1].angle(0f,0f,-2*angle)
        val size=.206f+.029f*level+.014f*sin(3*a).toFloat()
        p.glow.resize(size,size*1.51f,size)
        p.glow.angle(8f,angle*2f,0f)
        // Both forks cross the last air gap together. No brightness strobe or camera shake.
        for((i,arc) in p.tails.withIndex()){
            arc.enabled=level>=3
            if(level>=3)arc.resize(1f,1f+.17f*sin(6*a+PI*i).toFloat(),1f)
        }
        for((i,mote) in p.motes.withIndex()){
            val bank=i/4
            val lit=bank<level
            val t=a*(1+bank)+PI*.5*(i%4)+bank*.32
            val r=.64f+.23f*bank
            val w=if(lit).053f else .015f
            mote.resize(w,w*1.62f,w)
            mote.move(r*cos(t).toFloat(),r*sin(t).toFloat(),.27f)
            mote.angle(0f,0f,angle*(1+bank)+90f*(i%4))
        }
    }

    private fun animatePavilion(p:Pavilion,now:Long,state:ForgeSceneState) {
        p.kite?.let{animateKite(p,it,now,state);return}
        if(lastVista==WorkshopVista.THUNDER){animateStorm(p,now,state);return}
        if(lastVista==WorkshopVista.PHOENIX){animatePhoenix(p,now,state);return}
        if(lastVista==WorkshopVista.BAZAAR){animateCaravan(p,now,state);return}
        if(lastVista==WorkshopVista.WHALE){animateWhale(p,now,state);return}
        if(lastVista==WorkshopVista.GROVE){animateGrove(p,now,state);return}
        if(lastVista==WorkshopVista.REEF)shoal(now,state)
        if(lastVista==WorkshopVista.PALACE && displayedBadges!=state.courtLights){
            displayedBadges=state.courtLights
            for((i,part) in courtOrnaments.withIndex())part.enabled=(displayedBadges and (1 shl i))!=0
        }
        if(p.quiet==true && state.reducedEffects)return
        if(p.quiet!=state.reducedEffects){
            for(mote in p.motes)mote.enabled=!state.reducedEffects
            p.quiet=state.reducedEffects
        }
        val t=if(state.reducedEffects)0f else (now%72000L)*.005f
        val angle=t*PI/180
        val hot=state.active && state.frenzyLeft>0 && !state.reducedEffects
        when(lastVista) {
            WorkshopVista.CLOCK->{
                p.rotors[0].angle(0f,0f,t*2f)
                for(i in 1..2)p.rotors[i].angle(0f,0f,15f-t*3f)
                val minutes=if(state.reducedEffects)10f else (now%360000L)/6000f
                p.rotors[3].angle(0f,0f,60f-minutes*.5f)
                p.rotors[4].angle(0f,0f,-6f*minutes)
            }
            WorkshopVista.PALACE->{
                for((i,cloth)in p.rotors.withIndex()){
                    val breeze=if(state.reducedEffects)0f else (3.5+2.2*sin(angle*19+i)+1.6*sin(angle*31+.8*i)).toFloat()
                    cloth.angle(-breeze,0f,.2f*breeze)
                }
                val rise=if(state.reducedEffects)0f else .056f*sin(angle*14).toFloat()
                p.tails.first().move(0f,2.73f+rise,-3.75f)
                p.tails.first().angle(0f,8f*sin(angle*6).toFloat(),0f)
            }
            WorkshopVista.FESTIVAL,WorkshopVista.JADE->lanternDance(p,now,state.reducedEffects,lastVista==WorkshopVista.JADE,state.wishCount)
            WorkshopVista.AURORA -> for((i,r) in p.rotors.withIndex())
                r.angle(41f+i*46f,if(i==1)-t*2f else t*(i+1),i*34f+16f)
            WorkshopVista.HARBOR -> p.rotors.first().angle(0f,0f,18f-t*3f)
            else -> for((i,r) in p.rotors.withIndex())r.angle(0f,0f,if(i==0)t*2f else -t*3f)
        }
        val pulse=.12f+.009f*sin(angle*17).toFloat()+(if(hot).028f else 0f)
        p.glow.resize(pulse,pulse,pulse)
        if(state.reducedEffects)return
        for((i,mote) in p.motes.withIndex()) {
            val period=when(lastVista){ WorkshopVista.AURORA->8200L;WorkshopVista.HARBOR,WorkshopVista.JADE->14000L;WorkshopVista.PALACE->11500L;WorkshopVista.FESTIVAL->10300L;WorkshopVista.REEF->9800L;else->4700L }
            val progress=((now+2131L*i)%(period+i*111L))/(period+i*111f)
            val a=i*2.39996+.19*sin(2*PI*progress)
            val r=3.34f+.15f*(i%6)
            val y=when(lastVista) {
                WorkshopVista.PALACE -> 3.52f-3.38f*progress
                WorkshopVista.AURORA -> 4.44f-4.3f*progress
                WorkshopVista.REEF -> .33f+4.53f*progress
                WorkshopVista.HARBOR,WorkshopVista.JADE -> 1.79f+.85f*(i%3)+.32f*sin(2*PI*progress).toFloat()
                else -> .84f+3.04f*progress
            }
            val size=.001f+(if(hot).025f else .014f)*sin(PI*progress).toFloat()
            mote.move(r*sin(a).toFloat(),y,-r*cos(a).toFloat())
            mote.resize(size,size*if(lastVista==WorkshopVista.CALDERA)2.1f else 1f,size)
        }
    }

    private fun gallery(state:ForgeSceneState){
        val world=if(state.immersive)state.vista else WorkshopVista.MR
        if(lastVista!=world){
            lampRig?.takeIf{it.valid}?.destroy()
            lampRig=null
            activePavilion?.shell?.enabled=false
            groveLast= -1
            groveAt= -1L
            swimmer?.let{it.until=0L;it.trips= -1}
            caravan?.let{it.until=0L;it.sales= -1}
            phoenix?.let{it.until=0L;it.mask= -1}
            activePavilion=null
            if(world==WorkshopVista.HALL && smithy==null){
                val shell=group(roomFloor,"VaultedSmithy",0f,0f,0f)
                meshFurniture(shell,"SmithyMasonry",GalleryWorkshop.room(),finishes=GalleryWorkshop.finishes)
                meshFurniture(shell,"ClerestoryAndCoals",GalleryWorkshop.lights(),lit=true)
                hearthLayers=meshFurniture(shell,"HearthFlames",GalleryWorkshop.flames(),lit=true)
                val flake=ForgeSigils.fleck().surfaces.values.single()
                val mesh=shape("ForgingFlake",flake.points,flake.triangles,flake.uvs)
                repeat(11){i->cinders+=node(shell,"Cinder$i",mesh,if(i%2==0)0xFFD240 else 0xFF531C,true)}
                smithy=shell
            }
            smithy?.enabled=world==WorkshopVista.HALL
            if(world.horizon!=null) {
                activePavilion=terraces.getOrPut(world){buildPavilion(world)}
                activePavilion?.shell?.enabled=true
            }
            if(world!=WorkshopVista.MR){
                val rig=group(activePavilion?.shell ?: requireNotNull(smithy),"RoomLuminaires",0f,0f,0f)
                for(lamp in world.sockets){
                    val p=lamp.socket
                    val light=group(rig,lamp.name,p.x,p.y-lamp.outletBelow,p.z)
                    val color=Color4(linearChannel(lamp.hue,16),linearChannel(lamp.hue,8),linearChannel(lamp.hue,0),1f)
                    light.components.set(PointLightComponent(color,lamp.lumens,lamp.radius))
                }
                lampRig=rig
            }
            lastVista=world
            hearthTick=-1L
        }
        val work=state.bladeLook.takeIf{state.hasWorkpiece && (!state.materialMode || state.jeweling)}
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
                // Each hook owns a 151 mm bay. A wide crescent needs space on both sides.
                // Compensate vertically so that the guard still rests on its original hook.
                if (look!=null) {
                    val size=when(look.appearance.shape){4,in 8..15,in 20 until BladeLook.FORM_COUNT->.64f;5,6,7->.74f;else->.83f}
                    slot.host.resize(size,size,size)
                    slot.host.move(GalleryWorkshop.rackX[i],GalleryWorkshop.rackY+.109f*(.83f-size),.043f)
                }
                rackTags[i].enabled=look!=null && i==state.displayFocus
            }
        }
        for(slot in SkinSlot.entries){
            val variant=state.workshopSkins[slot] ?: 0
            if(appliedSkins[slot]==variant)continue
            if(slot==SkinSlot.RACK && displayRack==null)continue
            if(slot==SkinSlot.HAMMER){
                if(hammerVariant!=variant){
                    hammer?.close();hammerEcho?.close();partner?.close()
                    hammer=null;hammerEcho=null;partner=null;partnerUnavailable=false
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
        (shape==18 || shape==21) && stage>=BladeStage.PATTERNED->-12
        (shape==16 || shape==23) && stage>=BladeStage.PATTERNED->1
        shape>=12 && stage>=BladeStage.PATTERNED->-11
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
            -12->ForgeFinish.DAMASK;-11->ForgeFinish.NACRE;2->ForgeFinish.BILLET_HEAT;1->ForgeFinish.WOOTZ;else->ForgeFinish.STEEL})}
        val temper=ForgeSteelHeat.at(stage)
        dye(face,if(stage==BladeStage.FINISHED)a.body else temper.face,if(stage==BladeStage.FINISHED).23f else temper.emission,.012f)
        fun roleMaterial(role:Int):PhysicallyBasedMaterial{
            val finish=when(role){HIDE->ForgeFinish.LEATHER;IRON_TANG->ForgeFinish.IRON;else->null}
            val p=slot.dyes.getOrPut(role){dyeMaterial(finish)}
            val color=when(role){HIDE->a.secondary;FESTIVAL_ENAMEL->a.body;TRIM->a.trim;INK,GEM,ENGRAVING->a.glow;else->role}
            val strength=when(role){FESTIVAL_ENAMEL->.35f;GEM->.72f;ENGRAVING,INK->.46f*stage.dye;TRIM->.12f;else->.045f}
            dye(p,color,strength,if(finish==ForgeFinish.LEATHER).018f else .006f)
            return p
        }
        val before=previous?.appearance
        if(slot.model==null || slot.face==null || priorStage!=stage || before?.shape!=type || before.motif!=a.motif ||
            previous.inset!=look.inset || previous.sealCode!=look.sealCode || previous.sealStages!=look.sealStages ||
            previous.masterSeal!=look.masterSeal){
            slot.model?.takeIf{it.valid}?.destroy()
            val host=group(slot.host,"Workpiece_${stage.name}",0f,0f,0f)
            slot.model=host
            val surfaceId=GallerySword.surfaceId(stage,type)
            val form=GallerySword.surfaces[surfaceId]
            if(stage==BladeStage.FINISHED && Gem.packed(look.inset)){
                for(i in 0..4){
                    val p=form.topPoint(-.179f+.063f*i)
                    val gem=Gem.at(look.inset,i) ?:continue
                    torus(host,"InlaidGold",p.x,p.y+.0026f,p.z,.0105f,.00155f,0xFFBC35,true)
                    stone(host,gem,p+Point(0f,.004f,0f),.010f)
                }
            }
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
                    val pattern=if(stage>=BladeStage.PATTERNED && (role in listOf(ENGRAVING,TRIM,GEM,INK) || type>=16 && role==FESTIVAL_ENAMEL))a.motif else 0
                    val detailed=if(type>=8 || role==TRIM || role==GEM || role==INK || role==POLISHED_EDGE)stage.ordinal else 0
                    val key="SwordFitting${type}_${pattern}_${detailed}_$role"
                    role to shape(key,skin.points,skin.triangles,skin.uvs)
                }
            }
            for((role,piece) in fittings){
                assign(node(host,"SwordFitting$role",piece,role),roleMaterial(role))
            }
            if (stage == BladeStage.FINISHED && look.sealStages > 0) {
                val stamps = inlayMeshes.getOrPut(Triple(type, look.sealCode, look.sealStages)) {
                    SealInlay.facets(form, look.sealCode, look.sealStages).map { (role, skin) ->
                        // All inks share the same dark bed at each depth.
                        val code = if (role == SealInlay.ENAMEL) -1 else look.sealCode
                        val key = "SmithMark_${type}_${look.sealStages}_${code}_$role"
                        role to shape(key, skin.points, skin.triangles, skin.uvs)
                    }
                }
                for ((role, piece) in stamps) {
                    val glint = role == SealInlay.SILVER
                    val color = if (glint && look.masterSeal) SealInlay.GOLD else role
                    node(host, "SmithMark$role", piece, color, glint)
                }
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
        runCatching{hammer?.close()};runCatching{hammerEcho?.close()};runCatching{partner?.close()};runCatching{sampleHammer?.close()}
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
