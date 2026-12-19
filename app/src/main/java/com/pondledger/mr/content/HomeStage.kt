package com.pondledger.mr.content

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.platform.LocalSpatialContainerStateManager
import com.pondledger.mr.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeStage() {
    val app = LocalContext.current.applicationContext
    val session = remember(app) { ForgeSession(app) }
    val focused by LocalSpatialContainerStateManager.current.isFocused
    val reading = session.academy.open
    val rig=session.rig
    val fitting=session.page==Page.DEVICES && rig.preview
    val sampleSteel=remember{DojoSetup().look}
    var hadFocus by remember { mutableStateOf(false) }
    DisposableEffect(session) { onDispose { session.close() } }
    LaunchedEffect(focused) {
        session.setForeground(focused)
        if (focused) { hadFocus = true; session.refreshPermission() }
        else if (hadFocus) session.pause()
    }
    val dojo=if(session.page==Page.DOJO)session.dojo else null
    val drill=dojo?.run?.takeIf{dojo.playing}
    val bench = session.sealBench.takeIf { session.page == Page.SEAL }
    val draft = bench?.run
    val sealing = bench?.playing == true && !reading && focused
    val original = if (bench != null) session.sealSword else null
    val onAnvil = remember(original, draft?.inks, draft?.step) {
        if (bench != null && original != null) bench.preview(original) else null
    }
    val toolPreview=dojo?.screen==DojoScreen.TOOLS
    val beatRound=if(drill?.course==DojoCourse.METER && focused && !reading)dojo?.round else null
    LaunchedEffect(beatRound){
        if(beatRound==null || drill==null)return@LaunchedEffect
        val step=drill.period.toLong()
        var beat=SystemClock.elapsedRealtime()+step
        while(isActive){
            delay((beat-SystemClock.elapsedRealtime()).coerceAtLeast(1L))
            session.dojoBeat(beatRound)
            val now=SystemClock.elapsedRealtime()
            do{beat+=step}while(beat<=now)
        }
    }
    val etch=if(session.page==Page.ETCHING)session.prism.run else null
    val music=session.tides
    val concert=session.page==Page.CONCERT && music.conducting
    val recital=concert && !music.live
    val song=if(concert)music.run?.song else null
    val demo=remember(song,recital){if(recital && song!=null)BladeLook(123L+song.ordinal,song.glaze,song.form) else null}
    LaunchedEffect(concert,focused,music.revision,reading){
        if(concert && focused && !reading)music.demonstrate()
    }
    val gems=session.jewelRun.takeIf{session.page==Page.JEWELS && !session.gemBook}
    val jeweling=gems!=null
    val sample=remember{BladeLook(17631L,0,1)}
    val shelter=session.page==Page.SPIRITS
    val gathering=session.page==Page.CATCH
    val catching=gathering && session.sparks.trip!=null
    val peek=if(shelter)session.sparks.selected else -1
    val entering=etch!=null
    val inlay=remember(etch?.key){etch?.let { PrismRoute.look(it.key) }}
    val planting=session.page==Page.GARDEN
    val garden=session.account.archive.garden.takeIf{planting && session.garden.tab==0}
    val lamps=session.page==Page.CIRCUIT
    val circuit=session.account.archive.circuit.run?.takeIf{lamps && session.circuitPlaying}
    val railway=session.page==Page.RAIL
    val rail=session.account.archive.rail.trip?.takeIf{railway && it.onTrack}
    val seaGuide=session.page==Page.REEF
    val survey=if(seaGuide)session.reef.route else -1
    val vista=when{
        survey>=0->WorkshopVista.REEF
        etch!=null && session.immersive->PrismRoute.skies[PrismRoute.world(etch.key)]
        else->session.vista
    }
    val g = session.stageGame.takeUnless { fitting || entering || gathering || shelter || recital || seaGuide || railway || lamps || planting }
    val playing = session.page == Page.TRIAL
    val track = if (playing) session.trials.run else null
    val sky = session.page in listOf(Page.TRACKS, Page.TRIAL, Page.RECAP, Page.PRISM, Page.ETCHING, Page.SPIRITS,Page.CATCH,Page.CONCERT)
    LaunchedEffect(playing, focused, reading) {
        if (playing && focused && !reading) while (isActive && session.page == Page.TRIAL && !session.academy.open) {
            session.advanceTrial()
            delay(24)
        }
    }
    LaunchedEffect(session.page, focused) {
        if (focused && session.page in listOf(Page.HOME, Page.TRACKS, Page.JOURNAL)) while(isActive) {
            session.refreshCalendar()
            delay(30000)
        }
    }
    val account = session.account
    val partner=when {
        shelter -> HearthBond(peek,account.spirits.ranks[peek])
        catching -> account.spirits.bond.takeIf{it.kind!=null} ?: HearthBond(SparkCourses.home(session.sparks.course).ordinal,1)
        session.page==Page.TABLE && g!=null && g.phase in listOf(Phase.MATERIAL,Phase.FORGE,Phase.RELICS) -> g.familiar
        else -> HearthBond()
    }
    val shelf = remember(account.collection, account.displaySwordId) { SwordShelf(account.exhibition, account.displaySwordId) }
    val setDisplay=session.page==Page.SET_VIEW
    val trio=session.page==Page.TRIO || setDisplay
    val viewing = session.page == Page.SHOWCASE || trio
    val cases=account.archive.cases
    val setItems=remember(setDisplay,cases,account.collection){
        if(setDisplay)cases.lineup(account.collection).filterNotNull() else emptyList()
    }
    val lineup=remember(trio,setDisplay,account.archive.tour,account.collection,setItems){
        if(setDisplay)setItems.map{it.showLook}
        else if(trio)account.archive.tour.lineup(account.collection).mapNotNull{it?.showLook} else emptyList()
    }
    val trying = session.trySkin.takeIf { session.page == Page.SHOP }
    LaunchedEffect(session.cleanShot, focused, session.page) {
        if (session.cleanShot) {
            if (focused && (viewing || trying != null || session.page==Page.VISTAS)) delay(12000)
            session.restoreBoard()
        }
    }
    val rented=dojo?.setup?.hammer
    val mountedSkins = remember(account.equipped, trying,rented) {
        SkinSlot.entries.associateWith {
            if(it==SkinSlot.HAMMER && rented!=null) rented
            else if (trying != null && trying.slot != SkinSlot.HAMMER && it != SkinSlot.HAMMER) trying.variant
            else account.equippedSkin(it).variant
        }
    }
    val exhibited = remember(shelf) { shelf.items.map { it.showLook } }
    val ticking = !reading && session.lesson==null && session.page == Page.TABLE && g?.phase == Phase.FORGE && g.isFrenzy
    val intense = ticking || (session.page == Page.TABLE && g?.phase == Phase.DRAGON)
    LaunchedEffect(vista, intense, focused, sky) { session.soundscape(vista, intense, sky) }
    LaunchedEffect(session.page, focused, ticking) {
        if (!focused) return@LaunchedEffect
        if (session.page == Page.DEVICES) while (isActive) { session.refreshPermission(); delay(650) }
        if (ticking) {
            var then = SystemClock.elapsedRealtime()
            while (isActive && !session.academy.open) {
                val left = session.stageGame?.frenzyMs ?: break
                if (left <= 0) break
                delay(FrenzyRhythm.nextTickDelay(left))
                if(session.academy.open)break
                val now = SystemClock.elapsedRealtime()
                session.tick((now - then).coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
                then = now
            }
        }
    }
    ForgeStage(
        state = ForgeSceneState(
            readingGuide=reading,
            rail=rail,circuit=circuit,garden=garden,gardenFrom=if(garden!=null)session.garden.index else -1,
            dojoId=when {
                fitting -> TrackerRig.TEST_ROUND
                sealing -> bench!!.round
                drill!=null -> session.dojo.round
                else -> 0
            },
            twinHammers=drill?.duet==true || (session.twinHammers && session.lesson==null &&
                (sealing || session.page==Page.TABLE && g?.phase==Phase.FORGE && !g.outOfHits)),
            duetSide=if(drill?.duet==true)if(drill.leftNext)0 else 1 else -1,
            active = fitting || sealing || drill!=null || toolPreview || garden!=null || circuit!=null && !circuit.done || rail!=null && !session.railReading || jeweling || concert || catching || etch?.locked==false || playing || session.page == Page.TABLE && g?.council==false && g.phase in listOf(Phase.FORGE, Phase.MATERIAL, Phase.DRAGON),
            gateLights=if(vista==WorkshopVista.PHOENIX)session.account.archive.spire.gateLights else 0,
            stormChain=if(vista==WorkshopVista.THUNDER && session.page==Page.TABLE && g?.phase==Phase.FORGE)g.chain else 0,
            kitePhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.KITE,
            stormPhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.THUNDER,
            phoenixPhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.PHOENIX,
            marketLamps=if(vista==WorkshopVista.BAZAAR)session.account.archive.market.lights else 0,
            marketSales=if(vista==WorkshopVista.BAZAAR)session.account.archive.market.sales else 0,
            caravanPhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.BAZAAR,
            whaleLights=if(vista==WorkshopVista.WHALE)session.account.archive.relay.crests else 0,
            whaleRounds=if(vista==WorkshopVista.WHALE)session.account.archive.relay.rounds else 0,
            whalePhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.WHALE,
            deerCall=session.deerCall,
            grovePhoto=session.page==Page.VISTAS && session.cleanShot && focused && vista==WorkshopVista.GROVE,
            groveSeals=if(vista==WorkshopVista.GROVE)session.account.archive.songs.seen else 0,
            groveCount=if(vista==WorkshopVista.GROVE)session.account.archive.songs.complete else 0,
            groveEnding=if(vista==WorkshopVista.GROVE)g?.stanza?.takeIf{it.enabled && it.beat==3}?.ending?.ordinal ?: -1 else -1,
            courtLights=if(vista==WorkshopVista.PALACE)session.account.archive.gala.courtLights(g.takeIf{session.page==Page.TABLE}) else 0,
            concert=concert,demonstrating=fitting && !rig.atTarget || toolPreview || concert && music.listening,
            catching=catching,spirit=partner.pet,growth=partner.rank,perch=shelter,
            trial = playing,
            beatAt = if (playing) session.trials.targetAt else null, beatInterval = track?.span ?: 0,
            selected = session.selected,
            strikeSerial = draft?.serial ?: if(fitting)rig.shots.size else if(dojo!=null)dojo.run?.hits ?: 0 else if(concert)music.serial else if(entering)session.prism.serial else if(playing)session.trials.impacts else g?.totalStrikes ?: 0,
            prismCode=if(concert)PrismCells.pack(List(5){if(it!=music.lit)0 else if(music.fault)2 else 1}) else etch?.code ?: -1,
            prismHint=if(concert)music.hint else if(entering)session.prism.hint else -1,
            boardRevision=bench?.boardId ?: if(fitting)Int.MIN_VALUE+rig.revision else if(dojo!=null)-10000000-dojo.round else if(garden!=null)3000000+session.garden.revision%1000000 else if(circuit!=null)2000000+circuit.id*1024+circuit.log.length else if(rail!=null)1000000+rail.stop*128+rail.board.steps else if(concert)-music.revision-1 else if(entering)session.prism.revision else 0,
            eyeEnabled = session.eyeEnabled, eyeInspect = session.page == Page.DEVICES && !rig.visible, recenterSerial = session.recenterSerial,
            heat = if (draft != null) .32f + draft.total * .05f else if(dojo!=null).52f else if (track!=null) minOf(.92f,.22f+track.chain*.12f) else if (g?.isFrenzy == true) 1f else (.26f + .065f * (g?.grade ?: 0)).coerceAtMost(.96f),
            sockets = gems?.code ?: -1,
            materialMode = jeweling || session.workshop.editing || !playing && g?.phase == Phase.MATERIAL,
            stoneRack = if(bench!=null || dojo!=null || session.lesson!=null)listOf(-1,-1,-1) else session.account.archive.mine.rack,
            starBeat = session.lesson==null && session.page==Page.TABLE && g!=null && session.account.archive.spire.live(g) &&
                session.account.archive.spire.run?.golden(g.strikes)==true,
            heldMaterial = if(jeweling)session.gemHand else if (session.workshop.editing || playing) -1 else g?.held ?: -1,
            dragon = session.page == Page.TABLE && g?.phase == Phase.DRAGON, rune = if (g?.phase == Phase.DRAGON) g.rune else -1,
            dragonAwake = g?.dragonAwake == true, waitingForSeal = g?.waitingForSeal == true,
            precisionOn = !reading && (fitting || sealing || drill!=null || concert || entering || playing || session.page == Page.TABLE && g?.phase == Phase.FORGE && !g.outOfHits && (session.lesson==null || session.lesson?.step==KilnStep.STRIKE)),
            spotT = if(draft!=null)draft.lane*.25f else if(drill!=null)drill.spot*.25f else if(track!=null)track.lane*.25f else g?.spotT ?: .5f,
            panelStrikeSerial = session.panelStrikeSerial, panelPrecise = session.panelPrecise,
            trialLane = if(playing || entering || concert) session.panelLane else -1,
            assistedSwing = !rig.enabled && bench==null && dojo==null && (concert || entering || session.lesson!=null || session.assistedSwing),
            allowRaySwing = !rig.enabled && bench==null && dojo==null && (concert || session.assistedSwing),
            ship=if(session.page==Page.TABLE)g?.shipMotion else null,
            artLight=when{
                g==null || session.page!=Page.TABLE || g.phase!=Phase.FORGE || g.verse.art==null->0
                g.verseBlock==null->1
                g.verse.left>0->2
                else->0
            },
            moon=if(session.lesson==null && session.rabbitEnabled && session.page==Page.TABLE && focused && !session.workshop.editing)
                MoonCue.from(g,session.account.archive.tales,session.rabbitColor) else null,
            wishCount=if(session.page==Page.TABLE && g?.wish?.active==true &&
                g.phase in listOf(Phase.MATERIAL,Phase.FORGE,Phase.RELICS,Phase.DUSK))g.wish.light else -1,
            forgedOre = if(original!=null)original.ore.coerceIn(0, 2) else if(fitting || dojo!=null)0 else if(etch!=null)PrismRoute.world(etch.key) else if(track!=null)track.chart.ordinal%3 else g?.ore ?: -1,
            frenzyLeft = if (playing || concert) 0 else g?.frenzyMs ?: 0, frenzySpan = g?.frenzyDurationMs ?: 4000,
            bladeLook = onAnvil ?: if(fitting)sampleSteel else dojo?.setup?.look ?: if(jeweling && !session.jewelLive)sample else demo ?: inlay ?: track?.chart?.keepsake ?: g?.look,
            bladeStrikes = if(onAnvil!=null || fitting || dojo!=null || jeweling || playing || entering || concert)6 else g?.strikes ?: 0,
            hasWorkpiece = onAnvil!=null || fitting || dojo!=null || jeweling || concert || playing || entering || (!viewing && trying == null && (g?.phase == Phase.FORGE || g?.phase == Phase.RELICS)),
            previewHammer = trying?.takeIf { it.slot == SkinSlot.HAMMER }?.variant ?: -1,
            cleanShot = session.cleanShot && focused && (viewing || trying != null || session.page==Page.VISTAS),
            reducedEffects = session.reducedEffects, haptics = session.haptics,
            trilogy=lineup,caseStars=if(setDisplay)cases.hall.rating(setItems) else 0,
            inspected = if (viewing && !trio) shelf.items.getOrNull(shelf.focus)?.showLook else null, viewAngle = session.viewAngle,
            temper = if (playing) Temper.NONE else g?.temper ?: Temper.NONE,
            chain = draft?.chain ?: dojo?.run?.chain ?: track?.chain ?: g?.chain ?: 0, ward = !playing && g?.ward == true,
            displaySwords = exhibited, displayFocus = shelf.focus,
            workshopSkins = mountedSkins, immersive = !fitting && (session.immersive || survey>=0), vista=if(fitting)WorkshopVista.MR else vista,
            survey=survey,marineFocus=if(survey>=0)session.reef.focus else -1,
            gazeDwellPercent = if(playing)100 else g?.gazeDwellPercent ?: 100,
            gazeRadiusScale = if(playing)1f else g?.gazeRadiusScale ?: 1f
        ),
        workshop = session.workshop,
        rig=rig,
        sparkGame=session.sparks,
        seaGuide=session.reef,
        tablePage = fitting || bench!=null || dojo!=null || garden!=null || circuit!=null || rail!=null || jeweling || survey>=0 || concert || shelter || catching || (etch?.locked==false) || playing || viewing || trying != null || (session.page == Page.TABLE && g?.council==false && g.phase in listOf(Phase.FORGE,Phase.MATERIAL,Phase.DRAGON)),
        menuKey = session.page.ordinal * 32 + (if (trying != null) 31 else if(session.page==Page.TABLE) g?.phase?.ordinal ?: 0 else 0),
        menuDistance = session.menuDistance,
        ledger = { WorkshopBoardSample(g,session.workshop.editing) },
        trialReadout = { PicoTheme { if(fitting)RigSign(rig) else if(bench!=null)SealSign(session) else if(dojo!=null)DojoSign(session) else StarReadout(session) } },
        onRecall = session::editWorkshop, onMix = session::updateMix, onRoomRelocated = session::pause,
        onAction = session::action, onFocus = session::focus, onGrab = session::grab, onPlace = session::place, onSocket = session::putGem, onRail=session::railMove,onCircuit=session::circuitMove,onGarden=session.garden::tap,
        onMoon={id,n->if(session.lesson==null && session.game?.let{it.lantern.id==id && it.strikes==n}==true)session.takeLight()},
        onDrop = session::drop, onEyeReport = session::tracking, onStrike = session::strike, onDrill=session::readHammer, onSpotLock = session::lockSpot
    ) { PicoTheme { ForgePanel(session, shelf) } }
}

@Composable
private fun ForgePanel(s: ForgeSession, shelf: SwordShelf) {
    KilnPanel {
        GuideHost(s) { ForgeContents(s,shelf) }
    }
}

@Composable
private fun ForgeContents(s:ForgeSession,shelf:SwordShelf){
        val practice=s.lesson
        if (s.page == Page.SEAL) {
            SealPanel(s)
        }else if(s.page==Page.DOJO){
            DojoPanel(s)
        }else if (practice!=null) {
            KilnLessonPanel(s,practice)
        } else if (s.page == Page.HOME) {
            WorkshopHome(s)
        } else if(s.page==Page.SPIRE){
            SpirePanel(s)
        } else if(s.page==Page.MINE){
            MinePanel(s)
        } else if(s.page==Page.MARKET){
            MarketPanel(s)
        } else if(s.page==Page.TALES){
            TalePanel(s)
        } else if(s.page==Page.RELAY){
            RelayPanel(s)
        } else if(s.page==Page.GARDEN){
            GardenPanel(s)
        } else if(s.page==Page.STANZA){
            VersePanel(s)
        } else if(s.page==Page.CIRCUIT){
            CircuitPanel(s)
        } else if(s.page==Page.RAIL){
            RailwayPanel(s)
        } else if(s.page==Page.SEASONS){
            SeasonsPanel(s)
        } else if(s.page==Page.JEWELS){
            JewelPanel(s)
        } else if(s.page==Page.KIT){
            TravelKitPanel(s)
        } else if(s.page==Page.GALA){
            GalaLobby(s)
        } else if(s.page==Page.HAND && s.game!=null){
            GalaHand(s,s.game!!)
        } else if(s.page==Page.TABLE && s.game?.pickingCard==true){
            GalaDraft(s,s.game!!)
        } else if(s.page==Page.TABLE && s.game?.tournament==true && s.game?.phase in listOf(Phase.WON,Phase.LOST)){
            GalaEnding(s,s.game!!)
        } else if(s.page==Page.REEF){
            ReefPanel(s)
        } else if(s.page==Page.CONCERT) {
            TidePanel(s)
        } else if (s.page == Page.ARTS) {
            HammerArtPanel(s,s::back)
        } else if (s.page == Page.SKY) {
            SkyDock(s)
        } else if (s.page == Page.TABLE && s.game?.airborne==true && s.game?.inHarbor==true) {
            SkyChoice(s,s.game!!)
        } else if (s.page == Page.TABLE && s.game?.airborne==true && s.game?.phase in listOf(Phase.LOST,Phase.WON)) {
            SkyEnding(s,s.game!!)
        } else if (s.page == Page.BOOK) {
            RelicPanel(s)
        } else if (s.page == Page.WISHES) {
            LanternPanel(s)
        } else if (s.page == Page.CAREER) {
            CareerPanel(s)
        } else if (s.page == Page.OATH) {
            OathPanel(s)
        } else if (s.page == Page.EXPEDITION) {
            VentureLobby(s)
        } else if (s.page == Page.PATH) {
            PathPanel(s)
        } else if (s.page == Page.TABLE && s.game?.council==true) {
            CouncilPanel(s,s.game!!)
        } else if (s.page == Page.TRACKS) {
            StarLobby(s)
        } else if (s.page == Page.TRIAL) {
            StarPerformance(s)
        } else if (s.page == Page.RECAP) {
            StarRecap(s)
        } else if (s.page == Page.JOURNAL) {
            ForgeJournal(s)
        } else if (s.page == Page.LETTERS) {
            TravelerPanel(s)
        } else if (s.page == Page.SPIRITS) {
            SpiritHouse(s)
        } else if (s.page == Page.CATCH) {
            CatchPanel(s)
        } else if (s.page == Page.PRISM) {
            PrismLobby(s)
        } else if (s.page == Page.ETCHING) {
            PrismTable(s)
        } else if (s.page == Page.VISTAS) {
            VistaPanel(s)
        } else if (s.page == Page.WORKSHOP) {
            WorkshopEditorPanel(s)
        } else if (s.page == Page.SHOP) {
            ShopPanel(s)
        } else if (s.page == Page.TOUR) {
            TourPanel(s)
        } else if (s.page==Page.CABINET || s.page==Page.SET_VIEW){
            CabinetPanel(s)
        } else if (s.page == Page.TRIO) {
            ExhibitPanel(s)
        } else if (s.page == Page.COLLECTION) {
            CollectionPanel(s, shelf)
        } else if (s.page == Page.SHOWCASE) {
            ShowcasePanel(s, shelf)
        } else if (s.page == Page.GUILD) {
            GuildPanel(s)
        } else if (s.page == Page.INHERIT) {
            InheritancePanel(s)
        } else if (s.page == Page.ACHIEVEMENTS) {
            AchievementPanel(s)
        } else if (s.page == Page.TABLE && s.game != null) {
            Box(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=13.dp)) { ForgeTablePanel(s, s.game!!) }
        } else when(s.page) {
            Page.DEVICES->DeviceSheet(s)
            Page.GUIDE->KilnGuide(s)
            Page.REPLACE->ReplaceSheet(s)
            else->RestSheet(s)
        }
}
