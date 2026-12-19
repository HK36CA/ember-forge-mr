package com.pondledger.mr

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pondledger.mr.platform.EYE_PERMISSION
import com.pondledger.mr.platform.EyePermissionActivity

enum class Page { HOME, TABLE, PAUSE, DEVICES, GUIDE, BOOK, REPLACE, WORKSHOP, SHOP, COLLECTION, INHERIT, ACHIEVEMENTS, GUILD, SHOWCASE,
    TRACKS, TRIAL, RECAP, JOURNAL, EXPEDITION, PATH, VISTAS, PRISM, ETCHING, LETTERS, SPIRITS, CATCH, OATH, TOUR, TRIO, CAREER, WISHES, SKY, ARTS, CONCERT, REEF, GALA, HAND, KIT, JEWELS, SEASONS, RAIL, CIRCUIT, CABINET, SET_VIEW, STANZA, GARDEN, RELAY, TALES, MARKET, MINE, SPIRE, DOJO, SEAL }

internal enum class HammerMode(val title:String) {
    SINGLE("单手持锤"), TWIN("双手持锤"), ASSIST("辅助落锤")
}

class ForgeSession(private val context: Context) : AutoCloseable {
    private val prefs = context.getSharedPreferences("ember_forge_v1", Context.MODE_PRIVATE)
    internal val rig=TrackerRig(context.getSharedPreferences("tracker_rig",Context.MODE_PRIVATE))
    internal val academy = ApprenticeBook(prefs)
    internal val dojo=DojoDesk(DojoRepository(prefs))
    internal var sealBench by mutableStateOf(SealBench())
        private set
    internal val seal get() = sealBench.run
    internal val sealPaused get() = sealBench.paused
    internal var confirmLeaveSeal by mutableStateOf(false)
        private set
    internal val sealSword get() = sealBench.sword(account)
    internal val sealPreview get() = sealSword?.let { sealBench.preview(it) }

    internal fun openSeal(id: String) {
        if (page != Page.COLLECTION || lesson != null) return
        val sword = account.collection.firstOrNull { it.id == id } ?: return
        academy.dismiss()
        selected = -1
        spotLocked = false
        audio?.stopAll()
        sealBench = sealBench.start(sword)
        confirmLeaveSeal = false
        page = Page.SEAL
    }

    internal fun askLeaveSeal() {
        if (page != Page.SEAL || academy.open) return
        if (seal?.inks.isNullOrEmpty()) { leaveSeal(); return }
        pauseSeal()
        confirmLeaveSeal = true
    }

    internal fun cancelLeaveSeal() {
        confirmLeaveSeal = false
    }

    internal fun leaveSeal() {
        if (page != Page.SEAL) return
        academy.dismiss()
        audio?.stopAll()
        selected = -1
        spotLocked = false
        sealBench = sealBench.close()
        confirmLeaveSeal = false
        page = Page.COLLECTION
    }

    internal fun pickInk(ink: SealInk) {
        if (page != Page.SEAL || academy.open) return
        val next = sealBench.choose(ink)
        if (next === sealBench) return
        sealBench = next
        spotLocked = false
        if (sound) audio?.playNote(ink.path.first(), false)
    }

    internal fun restrikeSeal() {
        if (page != Page.SEAL || academy.open) return
        sealBench = sealBench.retry()
        spotLocked = false
        audio?.stopAll()
    }

    internal fun pauseSeal() {
        if (page != Page.SEAL || !sealBench.playing) return
        sealBench = sealBench.pause()
        spotLocked = false
        audio?.stopAll()
    }

    internal fun resumeSeal() {
        if (page != Page.SEAL || academy.open) return
        sealBench = sealBench.resume()
        spotLocked = false
    }

    internal fun signSeal() {
        if (page != Page.SEAL || confirmLeaveSeal || academy.open || seal?.step != SealStep.FINISH) return
        val signed = sealBench.sign(account)
        leaveSeal()
        if (signed !== account) updateAccount(signed)
        if (sound) audio?.play(EmberCue.COLLECT, WorkSound.RACK)
    }

    internal fun wearSeal(code: Int) {
        if (page != Page.SEAL || academy.open) return
        val dressed = sealBench.equip(account, code)
        if (dressed !== account) updateAccount(dressed)
    }

    private fun readSealHammer(id: Int, event: DojoMark): Boolean {
        if (academy.open) return false
        val before = seal ?: return false
        sealBench = sealBench.accept(id, event)
        val after = seal ?: return false
        if (after.serial == before.serial) return false
        spotLocked = false
        if (sound) {
            if (event.center) audio?.playNote(before.lane, event.eye)
            else audio?.play(EmberCue.STRIKE, WorkSound.ANVIL)
            when (after.step) {
                SealStep.FINISH -> audio?.play(EmberCue.STAR_WIN, WorkSound.HEARTH)
                SealStep.CHOOSE -> audio?.play(EmberCue.QUENCH, WorkSound.ANVIL)
                SealStep.RETRY -> audio?.play(EmberCue.HOLD, WorkSound.ANVIL)
                SealStep.PLAY -> Unit
            }
        }
        return after.step == SealStep.CHOOSE || after.step == SealStep.FINISH
    }
    private var dojoReturn=Page.HOME
    internal fun openDojo(){
        if(page!=Page.HOME && lesson==null)return
        dojoReturn=page
        dojo.open(account.equippedSkin(SkinSlot.HAMMER).variant)
        academy.dismiss()
        selected= -1
        spotLocked=false
        audio?.stopAll()
        page=Page.DOJO
    }
    internal fun leaveDojo(){
        if(page!=Page.DOJO)return
        audio?.stopAll()
        selected= -1
        spotLocked=false
        dojo.menu()
        page=dojoReturn
        academy.school()
    }
    internal fun readHammer(id:Int,event:DojoMark):Boolean{
        if (page == Page.SEAL) return readSealHammer(id, event)
        if(id==TrackerRig.TEST_ROUND){
            if(page==Page.DEVICES && !academy.open && rig.mark(event) && sound)
                audio?.play(if(event.center)EmberCue.PRECISE else EmberCue.STRIKE,WorkSound.ANVIL)
            return false
        }
        if(page!=Page.DOJO || academy.open)return false
        val was=dojo.run?.hits ?: return false
        val next=dojo.submit(id,event) ?: return false
        if(next.hits==was)return false
        spotLocked=false
        if(sound && next.duet){
            audio?.playDuet(next.hits-1,event.center)
        }else if(sound){
            audio?.play(if(event.center)EmberCue.PRECISE else EmberCue.STRIKE,WorkSound.ANVIL)
            if(next.ended)audio?.play(EmberCue.DAY,WorkSound.HEARTH)
            else if(next.course==DojoCourse.WALK)audio?.playNote(next.spot,false)
            else if(next.paired && dojo.soundBeat)
                audio?.playNote(if(next.answering)0 else if(next.matched)4 else 2,!next.answering && next.matched)
        }
        return next.ended && next.stars>=2
    }
    internal fun auditionPair(second:Boolean){
        if(page==Page.DOJO && dojo.screen==DojoScreen.TOOLS && dojo.group==2 &&
            sound && dojo.soundBeat && !academy.open)audio?.playNote(if(second)4 else 0,second)
    }
    internal fun dojoBeat(id:Int){
        if(page==Page.DOJO && dojo.playing && dojo.round==id && sound && dojo.soundBeat && !academy.open)
            audio?.playNote(1,false)
    }
    private val save = ForgeSave(prefs)
    internal val workshop = WorkshopWorkspace(prefs)
    private var layoutReturn = Page.HOME
    private val audio = runCatching { EmberAudio(context) }.getOrNull()
    internal val trials = StarDesk(prefs, save, audio)
    var today by mutableStateOf(forgeDay()); private set
    var activeSlot by mutableIntStateOf(save.activeSlot); private set
    var slots by mutableStateOf(List(ForgeSave.SLOT_COUNT) { save.read(it) }); private set
    private val unreadable=ForgeSave.SLOT_RANGE.filter{slots[it]==null && save.stored(it)}.toSet()
    internal var badges by mutableStateOf(ForgeSave.SLOT_RANGE.map { save.badge(it) })
        private set
    internal fun setBadge(i:Int,b:SlotBadge){
        if(page!=Page.HOME || i !in slots.indices || unavailable(i) || badges[i]==b)return
        save.badge(i,b)
        badges=badges.toMutableList().also{it[i]=b}
    }
    internal fun slotTime(i:Int)=save.changed(i)
    private var protectedSlots by mutableIntStateOf(save.protectedSlots)
    fun unavailable(i:Int)=i in unreadable
    fun isProtectedSlot(i:Int)=i in slots.indices && (protectedSlots and (1 shl i))!=0
    val firstEmpty get()=slots.indices.firstOrNull{slots[it]==null && !unavailable(it) && !isProtectedSlot(it)}
    fun protectSlot(i:Int,enabled:Boolean){
        if(page!=Page.HOME || i !in slots.indices || unavailable(i) || (slots[i]==null && enabled))return
        save.protect(i,enabled)
        protectedSlots=save.protectedSlots
    }
    var game by mutableStateOf(slots[activeSlot]); private set
    var page by mutableStateOf(Page.HOME); private set
    private var backPage = Page.HOME
    private var contractChoice = 3
    var homeTab by mutableIntStateOf(-1)
        private set
    fun switchHomeTab(i:Int){
        if(page==Page.HOME && i in -1..6){
            homeTab=i
            libraryLeaf=0
        }
    }
    var libraryLeaf by mutableIntStateOf(0)
        private set
    fun turnLibrary(){ if(page==Page.HOME && homeTab in 2..4) libraryLeaf=1-libraryLeaf }
    internal var lesson by mutableStateOf<FirstKiln?>(null)
        private set
    private var trained by mutableStateOf(prefs.getBoolean("first_kiln_done",false))
    internal val newcomer get() = !trained && slots.all{it==null} && unreadable.isEmpty()
    internal val stageGame get() = if(page==Page.DOJO || page==Page.SEAL)null else lesson?.let { if(it.step==KilnStep.FINISHED)null else it.game } ?: game.takeIf{lesson==null}
    internal fun beginLesson()=beginCourse(SmithCourse.FIRST)
    internal fun beginCourse(course:SmithCourse){
        if(page!=Page.HOME && lesson==null)return
        academy.dismiss()
        academy.started(course)
        audio?.stopAll()
        selected= -1
        spotLocked=false
        lesson=FirstKiln.start(course)
        homeTab= -1
        page=Page.TABLE
    }
    internal fun leaveLesson(play:Boolean=false){
        if(lesson==null)return
        audio?.stopAll()
        selected= -1
        spotLocked=false
        lesson=null
        page=Page.HOME
        if(play){
            if(canContinue)resume() else start(3)
        }
    }
    private fun practice(next:FirstKiln,cue:EmberCue,source:WorkSound=WorkSound.ANVIL,index:Int= -1){
        if(page!=Page.TABLE || lesson==null || lesson==next)return
        lesson=next
        selected= -1
        spotLocked=false
        if(sound)audio?.play(cue,source,index)
        if(next.step==KilnStep.FINISHED)academy.complete(next.course)
        if(next.step==KilnStep.FINISHED && next.course==SmithCourse.FIRST && !trained){
            trained=true
            prefs.edit().putBoolean("first_kiln_done",true).apply()
        }
    }
    internal fun ringPractice(){
        lesson?.let{practice(it.ring(),EmberCue.DAY,WorkSound.TRIBUTE)}
    }
    internal fun practiceChoice(expected:KilnStep,slot:Int=0){
        val current=lesson ?: return
        val sound=when(expected){
            KilnStep.TEMPER -> EmberCue.QUENCH
            KilnStep.SELL -> EmberCue.SELL
            KilnStep.DISPLAY -> EmberCue.COLLECT
            else -> EmberCue.PICK
        }
        practice(current.choose(expected,slot),sound)
    }
    var risk by mutableIntStateOf(0); private set
    fun riskLevel(index:Int) { risk=index.coerceIn(0,2) }
    var selected by mutableIntStateOf(-1); private set
    var recenterSerial by mutableIntStateOf(0); private set
    internal var menuDistance by mutableStateOf(
        menuDistances.getOrElse(prefs.getInt("menu_distance",1)){defaultMenuDistance}
    ); private set
    val menuDistanceLabel get()="菜单 ${(menuDistance*100+.5f).toInt()} cm"
    fun cycleMenuDistance() {
        val i=(menuDistances.indexOf(menuDistance)+1)%menuDistances.size
        menuDistance=menuDistances[i]
        prefs.edit().putInt("menu_distance",i).apply()
    }
    var sound by mutableStateOf(prefs.getBoolean("sound", true)); private set
    var music by mutableStateOf(prefs.getBoolean("music", sound)); private set
    var viewAngle by mutableIntStateOf(-1); private set
    var trySkin by mutableStateOf<ForgeSkin?>(null); private set
    var cleanShot by mutableStateOf(false); private set
    var reducedEffects by mutableStateOf(prefs.getBoolean("soft_fx",false)); private set
    var haptics by mutableStateOf(prefs.getBoolean("vibration",true)); private set
    var rabbitEnabled by mutableStateOf(prefs.getBoolean("moon_rabbit",true))
        private set
    var rabbitColor by mutableIntStateOf(prefs.getInt("moon_ribbon",-1).coerceIn(-1,7))
        private set
    fun toggleRabbit(){
        rabbitEnabled=!rabbitEnabled
        prefs.edit().putBoolean("moon_rabbit",rabbitEnabled).apply()
    }
    fun rabbitRibbon(i:Int){
        if(i!= -1 && (i !in 0..7 || !account.archive.tales.passed(i)))return
        rabbitColor=i
        prefs.edit().putInt("moon_ribbon",i).apply()
    }
    fun toggleEffects() {
        reducedEffects = !reducedEffects
        prefs.edit().putBoolean("soft_fx",reducedEffects).apply()
    }
    fun toggleHaptics() {
        haptics = !haptics
        prefs.edit().putBoolean("vibration",haptics).apply()
    }
    fun frameShot() { if (page == Page.VISTAS || page == Page.TRIO || page == Page.SET_VIEW || page == Page.SHOWCASE || (page == Page.SHOP && trySkin != null)) cleanShot = true }
    fun restoreBoard() { cleanShot = false }
    private var regularHammerMode by mutableStateOf(when {
        prefs.getBoolean("twin_hammers",false)->HammerMode.TWIN
        prefs.getBoolean("assisted_swing",false)->HammerMode.ASSIST
        else->HammerMode.SINGLE
    })
    private var trackedHammerMode by mutableStateOf(HammerMode.SINGLE)
    internal val hammerMode get()=if(rig.enabled)trackedHammerMode else regularHammerMode
    val assistedSwing get()=hammerMode==HammerMode.ASSIST
    internal val twinHammers get()=hammerMode==HammerMode.TWIN
    var wantsEye by mutableStateOf(prefs.getBoolean("eye", false)); private set
    var permitted by mutableStateOf(hasPermission()); private set
    internal var eyeReport by mutableStateOf(EyeReport(EyeHealth.OFF)); private set
    var spotLocked by mutableStateOf(false); private set
    var panelStrikeSerial by mutableIntStateOf(0); private set
    var panelPrecise by mutableStateOf(false); private set
    var panelLane by mutableIntStateOf(-1); private set
    var hardwareHint by mutableStateOf(""); private set
    var account by mutableStateOf(save.readAccount(slots[0]).let { loaded ->
        loaded.inheritanceFrom(loaded.sourceSlot,loaded.sourceSlot?.let(slots::getOrNull))
    }); private set
    val inheritanceSource get() = account.sourceSlot
    internal val prism=PrismDesk({account},::updateAccount,audio)
    internal val sparks=SparkDesk({account},::updateAccount,audio)
    var reply by mutableStateOf(-1)
        private set
    var showHelp by mutableStateOf(false)
        private set
    val inWorkshop get()=page==Page.LETTERS && backPage==Page.TABLE
    val availableInheritance get() = account.relicPool
    val record get() = account.record
    var achievementNotices by mutableStateOf(emptyList<ForgeAchievement>()); private set
    fun acknowledgeAchievement(badge: ForgeAchievement) {
        if (achievementNotices.firstOrNull() == badge) achievementNotices = achievementNotices.drop(1)
    }
    var vista by mutableStateOf(WorkshopVista.entries.find { it.name==prefs.getString("vista",null) }
        ?: if(prefs.getBoolean("immersive",false)) WorkshopVista.HALL else WorkshopVista.MR); private set
    val immersive get() = vista!=WorkshopVista.MR
    var deerCall by mutableIntStateOf(0)
        private set
    fun callPhoenix(){
        if(page!=Page.VISTAS || vista!=WorkshopVista.PHOENIX || cleanShot)return
        frameShot()
        if(sound)audio?.play(EmberCue.PHOENIX,WorkSound.HEARTH)
    }
    fun callWhale(){
        if(page!=Page.VISTAS || vista!=WorkshopVista.WHALE || cleanShot)return
        frameShot()
        if(sound)audio?.play(EmberCue.WHALE,WorkSound.HEARTH)
    }
    fun callGrove(){
        if(page!=Page.VISTAS || vista!=WorkshopVista.GROVE || cleanShot)return
        deerCall++
        frameShot()
        if(sound)audio?.play(EmberCue.DEER,WorkSound.HEARTH)
    }
    private var vistaReturn=Page.HOME
    fun vistas() {
        if (page!=Page.HOME && page!=Page.DEVICES && page!=Page.PAUSE) return
        vistaReturn=page
        page=Page.VISTAS
    }
    fun chooseVista(next:WorkshopVista) {
        if(page!=Page.VISTAS || next==vista) return
        vista=next
        prefs.edit().putString("vista",vista.name).putBoolean("immersive",immersive).apply()
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    private var lastStrikeAt = 0L
    val eyeEnabled get() = wantsEye && permitted
    val canContinue get() = game != null && game?.phase != Phase.LOST

    init {
        audio?.setEnabled(sound)
        audio?.setMusicEnabled(music)
        val restored = slots.filterNotNull().fold(account.claimGalaTools().restoreAtlas().claimJourneyTools().recordAchievements(null, inventoryChanged = true)) { a, g ->
            a.catalog(g).recordAchievements(g)
        }
        if (restored != account) {
            account = restored
            save.writeAccount(restored)
        }
        syncEquippedHammer()
    }
    private fun syncEquippedHammer() {
        val current = game ?: return
        val fitted=fitAccount(current,account)
        if(current!=fitted)commit(fitted,progress=false)
    }
    private fun fitAccount(g:ForgeGame,a:ForgeAccount):ForgeGame {
        val id=a.equippedSkin(SkinSlot.HAMMER).variant
        val chosen=if(g.shift.used)g.shift else a.career.shift
        return if(id==g.hammerVariant && chosen==g.shift)g else g.copy(hammerVariant=id,shift=chosen)
    }
    fun switchSlot(index: Int) {
        if (page != Page.HOME || index !in slots.indices || index == activeSlot || unavailable(index)) return
        loadSlot(index)
        switchHomeTab(-1)
    }
    private fun loadSlot(index:Int){
        persistCurrent()
        save.activate(index)
        activeSlot = index
        game = slots[index]
        selected = -1
        spotLocked = false
        lastStrikeAt = 0
        syncEquippedHammer()
    }
    fun selectInheritanceSource(index: Int) {
        val source = slots.getOrNull(index) ?: return
        updateAccount(account.inheritanceFrom(index,source))
    }
    fun updateMix(mix:WorkshopMix) { audio?.updateMix(mix) }
    fun setForeground(active: Boolean) { audio?.setForeground(active) }
    fun soundscape(room: WorkshopVista, intense: Boolean, stars: Boolean) { audio?.setScene(room, intense, stars) }
    fun toggleMusic() {
        music = !music
        prefs.edit().putBoolean("music", music).apply()
        audio?.setMusicEnabled(music)
    }

    fun focus(index: Int) { selected = index.coerceIn(-1, 2) }
    internal fun tracking(report: EyeReport) { eyeReport = report }
    fun lockSpot(locked: Boolean) {
        spotLocked = locked && (page==Page.SEAL && sealBench.playing || page==Page.DOJO && dojo.playing || page == Page.ETCHING || page == Page.TRIAL || page==Page.CONCERT || (page == Page.TABLE && stageGame?.phase == Phase.FORGE))
    }
    private fun hasPermission() = context.checkSelfPermission(EYE_PERMISSION) == PackageManager.PERMISSION_GRANTED
    fun refreshPermission() {
        permitted = hasPermission()
        if (!permitted && eyeReport.health != EyeHealth.OFF) eyeReport = EyeReport(EyeHealth.OFF)
    }
    fun toggleEye() {
        refreshPermission()
        if (wantsEye && permitted) {
            wantsEye = false
            eyeReport = EyeReport(EyeHealth.OFF)
        } else {
            wantsEye = true
            if (!permitted) {
                runCatching {
                    context.startActivity(Intent(context, EyePermissionActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure { hardwareHint = "请在系统应用权限里允许眼动追踪。" }
            }
        }
        prefs.edit().putBoolean("eye", wantsEye).apply()
    }
    internal fun connectTrackers(n:Int){
        if(page!=Page.DEVICES || !rig.visible)return
        trackedHammerMode=if(n==2)HammerMode.TWIN else HammerMode.SINGLE
        spotLocked=false
        rig.connect(n)
    }
    internal fun disableTrackers(){
        rig.disable()
        spotLocked=false
    }
    internal fun chooseHammerMode(mode:HammerMode){
        if(mode==HammerMode.ASSIST && rig.enabled)disableTrackers()
        if(mode==hammerMode)return
        spotLocked=false
        if(rig.enabled){
            trackedHammerMode=mode
            return
        }
        regularHammerMode=mode
        prefs.edit().putBoolean("assisted_swing",assistedSwing)
            .putBoolean("twin_hammers",twinHammers).apply()
    }
    fun toggleAssistedSwing() = chooseHammerMode(if(assistedSwing)HammerMode.SINGLE else HammerMode.ASSIST)
    fun toggleSound() {
        sound=!sound
        audio?.setEnabled(sound)
        prefs.edit().putBoolean("sound",sound).apply()
    }
    fun recenter() { recenterSerial++; hardwareHint = "本次将整间工坊移到面前，家具之间的摆法会保留。" }
    fun editWorkshop() {
        if(lesson!=null || page==Page.DOJO || page==Page.SEAL){ pause(); return }
        if(page==Page.REEF)reef.stop()
        restoreBoard()
        trySkin = null
        if (page == Page.SHOP && workshop.browsingShop) { back(); return }
        if (page != Page.WORKSHOP) {
            if (page == Page.TABLE || page == Page.TRIAL || page==Page.ETCHING || page==Page.CATCH || page==Page.CONCERT) pause()
            layoutReturn = page
            page = Page.WORKSHOP
            selected = -1
            spotLocked = false
        }
        workshop.begin()
    }
    fun finishWorkshop(saveLayout: Boolean, pin: Boolean = false) {
        if (page != Page.WORKSHOP) return
        if (saveLayout) { if (!workshop.save(pin)) return } else workshop.cancel()
        page = layoutReturn
    }
    var journalTab=0
        private set
    var benchFirst=false
        private set
    fun journal(tab:Int) {
        if(page!=Page.HOME)return
        details(Page.JOURNAL)
        journalTab=tab.coerceIn(0,2)
    }
    internal var studyTarget by mutableStateOf(prefs.getString("guide_target",null))
        private set
    internal var giftPreview by mutableIntStateOf(-1)
        private set
    internal fun viewGift(id:Int){
        if(page!=Page.HOME || id !in 33 until HammerCraft.all.size)return
        openHammerShop()
        giftPreview=id
    }
    internal fun trackLesson(key:String){
        if(page!=Page.HOME)return
        studyTarget=key.takeUnless{it==studyTarget}
        prefs.edit().putString("guide_target",studyTarget).apply()
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    internal fun trainLesson(shown:Lesson):Boolean{
        if(page!=Page.HOME)return false
        val next=account.trainFromGuide(shown)
        if(next==account)return false
        val paid=next.coins<account.coins || next.guild.stamps<account.guild.stamps
        updateAccount(next)
        if(!paid && sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
        return true
    }
    internal fun claimGuide(){
        if(page!=Page.HOME)return
        refreshCalendar()
        val next=account.collectGuide(today)
        if(next==account)return
        updateAccount(next)
        if(sound)audio?.play(EmberCue.BANK,WorkSound.MENU)
    }
    fun coreShortcut(){
        if(page!=Page.HOME)return
        openHammerShop()
        benchFirst=true
    }
    var kitSelection by mutableStateOf(Supply.FLAME)
        private set
    val kitAtForge get()=page==Page.KIT && backPage==Page.TABLE
    fun kitPanel(k:Supply?=null){
        if(page !in listOf(Page.TABLE,Page.PAUSE,Page.HOME))return
        kitSelection=k ?: Supply.entries.getOrNull(account.kit.quick.first()) ?: Supply.FLAME
        details(Page.KIT)
    }
    fun kitUpgrade(k:Supply){
        if(page!=Page.KIT)return
        val next=account.improveSupply(k)
        if(next==account)return
        updateAccount(next)
        if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
    }
    fun pinSupply(slot:Int,k:Supply){
        if(page!=Page.KIT)return
        updateAccount(account.copy(kit=account.kit.choose(slot,k)))
    }
    fun consume(k:Supply,pick:Int= -1){
        if(!kitAtForge && page!=Page.TABLE)return
        val g=game ?:return
        if(page==Page.TABLE && k==Supply.DYE){kitPanel(k);return}
        val ledger=ForgeLedger(g,account).useSupply(k,pick)
        if(ledger.game==g)return
        commit(ledger.game,EmberCue.RUNE,WorkSound.ANVIL,wallet=ledger.account)
        if(kitAtForge)back()
    }
    var gemHand by mutableIntStateOf(-1)
        private set
    var gemBook by mutableStateOf(false)
        private set
    var jewelPractice by mutableStateOf<JewelRun?>(null)
        private set
    val jewelLive get()=page==Page.JEWELS && backPage==Page.TABLE && game?.canInlay==true
    val jewelRun get()=if(jewelLive)game?.inlay else jewelPractice
    fun openJewels(){
        if(page!=Page.HOME && !(page==Page.TABLE && game?.canInlay==true))return
        val book=account.archive.jewels
        val g=game
        if(page==Page.TABLE && g!=null){
            if(g.inlay==null || !book.open(g.inlay.plan))commit(g.copy(inlay=JewelRun(book.next())))
            jewelPractice=null
        }else jewelPractice=JewelRun(book.next())
        gemBook=false
        gemHand= -1
        selected= -1
        details(Page.JEWELS)
    }
    fun jewelStudy(show:Boolean){
        if(page!=Page.JEWELS)return
        gemHand= -1
        selected= -1
        gemBook=show
    }
    fun learnGem(k:JewelArt){
        if(page!=Page.JEWELS || !gemBook)return
        val book=account.archive.jewels
        val next=book.train(k)
        if(next==book)return
        updateAccount(account.copy(archive=account.archive.copy(jewels=next)))
        if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
    }
    private fun editGems(r:JewelRun){
        gemHand= -1
        selected= -1
        if(jewelLive)game?.let{commit(it.copy(inlay=r))}
        else jewelPractice=r
    }
    fun jewelPlan(id:Int,clear:Boolean=false){
        if(page!=Page.JEWELS || gemBook || !account.archive.jewels.open(id))return
        val run=jewelRun ?:return
        editGems(JewelRun(id,if(clear)0 else run.code))
    }
    fun putGem(slot:Int){
        if(page!=Page.JEWELS || gemBook || slot !in 0..4 || gemHand !in 0..2)return
        val run=jewelRun ?:return
        val next=run.set(slot,gemHand)
        editGems(next)
        if(sound)audio?.playNote(slot,next.filled==5)
    }
    fun removeGem(slot:Int){
        if(page!=Page.JEWELS || gemBook || gemHand>=0 || slot !in 0..4)return
        val run=jewelRun ?:return
        if(Gem.at(run.code,slot)!=null)editGems(run.set(slot,-1))
    }
    fun sealGems(){
        if(!jewelLive || gemBook || gemHand>=0)return
        val g=game ?:return
        val next=ForgeLedger(g,account).sealGems()
        if(next.game==g)return
        commit(next.game,EmberCue.RUNE,WorkSound.ANVIL,wallet=next.account)
        back()
    }
    val seasonsAtTable get()=page==Page.SEASONS && backPage==Page.TABLE
    fun seasonPage(){
        if(page==Page.HOME || page==Page.TABLE && game?.let{it.held<0 && it.phase in listOf(Phase.MATERIAL,Phase.FORGE)}==true)
            details(Page.SEASONS)
    }
    fun seasonSelect(id:Int){
        if(!seasonsAtTable)return
        val g=game?.takeIf{it.phase==Phase.MATERIAL && it.held<0} ?:return
        val q=SeasonOrder.all.getOrNull(id)
        if(q==null && id!= -1 || q!=null && !account.archive.seasons.open(id))return
        commit(g.copy(seasonOrder=id,method=q?.method ?:g.method,
            last=q?.let{"已接${it.title} · 火候已选好，请拿${it.ore.title}。"} ?: "已收起工单。"),EmberCue.EQUIP)
        back()
    }
    fun seasonEquip(slot:Int,seal:SeasonSeal?){
        if(page!=Page.SEASONS)return
        val after=account.archive.seasons.equip(slot,seal)
        if(after==account.archive.seasons)return
        updateAccount(account.copy(archive=account.archive.copy(seasons=after)))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun seasonSign(){
        if(!seasonsAtTable)return
        val g=game ?:return
        val result=ForgeLedger(g,account).signSeason()
        if(result.game!=g)commit(result.game,EmberCue.RUNE,WorkSound.ANVIL,wallet=result.account)
    }
    var railReading by mutableStateOf(false)
    internal val garden=GardenDesk(
        current={account.takeIf{page==Page.GARDEN}},
        commit={wallet,note->
            updateAccount(wallet)
            if(sound)audio?.playNote(note,note==4)
        }
    )
    var circuitPlaying by mutableStateOf(false)
        private set
    private fun writeCircuit(next:CircuitBook){
        val old=account.archive.circuit
        if(page!=Page.CIRCUIT || next==old)return
        updateAccount(account.withCircuit(next))
        if(!sound)return
        val r=next.run
        val previous=old.run
        when{
            r?.done==true && previous?.done!=true->audio?.play(EmberCue.WIN,WorkSound.MENU)
            r!=null && previous!=null && r.log.length>previous.log.length->
                audio?.playNote((r.total-1).coerceAtLeast(0)%5,r.total>previous.total)
            next.levels!==old.levels->audio?.play(EmberCue.BUY,WorkSound.MENU)
            else->audio?.play(EmberCue.EQUIP,WorkSound.MENU)
        }
    }
    fun circuitStart(id:Int){
        if(page!=Page.CIRCUIT || !account.archive.circuit.open(id))return
        writeCircuit(account.archive.circuit.start(id))
        circuitPlaying=true
    }
    fun circuitView(show:Boolean){
        if(page==Page.CIRCUIT)circuitPlaying=show && account.archive.circuit.run!=null
    }
    private fun turnCircuit(block:(CircuitRun)->CircuitRun){
        if(circuitPlaying)writeCircuit(account.archive.circuit.change(block))
    }
    fun circuitMove(i:Int)=turnCircuit{it.move(i)}
    fun circuitFlip()=turnCircuit{it.copy(reverse=!it.reverse)}
    fun circuitUndo()=turnCircuit{it.rewind(account.archive.circuit)}
    fun circuitAssist()=turnCircuit{it.align(account.archive.circuit)}
    fun circuitHint()=turnCircuit{it.hint()}
    fun circuitLearn(k:CircuitArt)=writeCircuit(account.archive.circuit.learn(k))
    fun circuitEquip(k:CircuitArt)=writeCircuit(account.archive.circuit.wear(k))
    private fun changeRail(book:ClockBook){
        val old=account.archive.rail
        if(page!=Page.RAIL || old==book)return
        val delta=book.stars-old.stars
        val archive=account.archive.copy(rail=book)
        val updated=account.copy(archive=archive,coins=account.coins+(delta*60).toBigInteger()).earn(delta)
        updateAccount(updated)
        if(sound){
            val trip=book.trip
            val prev=old.trip
            when{
                prev?.onTrack==true && trip?.win==true->audio?.play(EmberCue.WIN,WorkSound.MENU)
                trip!=null && prev!=null && trip.onTrack && prev.onTrack && trip.board.steps>prev.board.steps->
                    audio?.playNote(trip.board.lane%5,prev.board.stars!=trip.board.stars)
                else->audio?.play(EmberCue.EQUIP,WorkSound.MENU)
            }
        }
    }
    fun railStart(train:Engine)=changeRail(account.archive.rail.launch(train,kotlin.random.Random.nextLong()))
    fun railStudy(k:RailLesson)=changeRail(account.archive.rail.learn(k))
    fun railEnd()=changeRail(account.archive.rail.close())
    fun railRoute(side:Int)=changeRail(account.archive.rail.change{it.prepare(side)})
    fun railMove(lane:Int){if(!railReading)changeRail(account.archive.rail.change{it.move(lane)})}
    fun railScan()=changeRail(account.archive.rail.change{it.scan()})
    fun railHalt()=changeRail(account.archive.rail.change{it.halt()})
    fun railRepair()=changeRail(account.archive.rail.change{it.repair()})
    fun railBuy(kit:ClockKit)=changeRail(account.archive.rail.change{it.buy(kit)})
    fun railDepart()=changeRail(account.archive.rail.change{it.depart()})
    val verseForge get()=page==Page.STANZA && backPage==Page.TABLE
    private fun verseChange(act:(Stanza)->Stanza){
        val g=game ?:return
        if(!verseForge || g.council || g.phase!=Phase.MATERIAL || g.held>=0)return
        val active=g.stanza ?:Stanza(seed=g.rng xor 0x137cad4e73L)
        val change=act(active)
        if(change!=g.stanza)commit(g.copy(stanza=change),EmberCue.EQUIP)
    }
    fun verseEnable()=verseChange{it.copy(enabled=game?.stanza?.enabled!=true)}
    fun verseStrict()=verseChange{it.copy(strict=!it.strict)}
    fun verseSlot(i:Int,m:VerseMove)=verseChange{it.slot(i,m)}
    fun verseStudy(m:VerseMove,seen:Int)=verseChange{if(it.rank(m)!=seen)it else it.learn(m)}
    fun verseAgain()=verseChange{it.reroll(game!!.day,account.archive.songs)}
    fun verseInvest(k:VerseStudy,seen:Int){
        val b=account.archive.songs
        if(page==Page.STANZA && b.rank(k)==seen)updateAccount(account.withVerse(b.train(k)))
    }
    val towerTable get()=page==Page.SPIRE && backPage==Page.TABLE
    internal fun climb(seen:SpireBook,act:(SpireBook)->SpireBook){
        if(page!=Page.SPIRE || seen!==account.archive.spire)return
        val b=act(seen)
        if(b==seen)return
        updateAccount(account.withTower(b))
        if(sound)audio?.play(EmberCue.RUNE,WorkSound.MENU)
    }
    internal fun mining(seen:MineralBook,change:(MineralBook)->MineralBook){
        if(page!=Page.MINE || account.archive.mine!==seen)return
        val updated=change(seen)
        if(updated==seen)return
        updateAccount(account.withMine(updated))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    val marketTable get()=page==Page.MARKET && backPage==Page.TABLE
    internal fun changeMarket(seen:MarketBook,move:(MarketBook)->MarketBook){
        if(page!=Page.MARKET || account.archive.market!==seen)return
        val next=move(seen)
        if(next==seen)return
        updateAccount(account.withMarket(next))
        if(sound)audio?.playNote(next.night?.lot?.turn ?: 1,next.tickets<seen.tickets)
    }
    internal fun closeDeal(seen:MarketBook,i:Int){
        if(page!=Page.MARKET || account.archive.market!==seen)return
        val next=account.acceptBid(i)
        if(next===account)return
        updateAccount(next)
        if(sound)audio?.play(EmberCue.SELL,WorkSound.TRIBUTE)
    }
    internal fun consign(seen:MarketBook,piece:ForgeGame){
        if(!marketTable || account.archive.market!==seen || piece!==game)return
        val old=ForgeLedger(piece,account)
        val next=old.consign()
        if(next===old)return
        commit(next.game,EmberCue.SELL,WorkSound.TRIBUTE,wallet=next.account,delivery=Delivery.SELL)
    }
    val talesAtAnvil get()=page==Page.TALES && backPage==Page.TABLE
    private fun editStory(change:(TaleBook)->TaleBook){
        if(page!=Page.TALES)return
        val next=account.withTales(change(account.archive.tales))
        if(next!=account){
            updateAccount(next)
            if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
        }
    }
    fun followTale(id:Int)=editStory{it.follow(id)}
    fun wearToken(k:Keepsake)=editStory{it.toggle(k)}
    fun growToken(k:Keepsake,seen:Int)=editStory{if(it.rank(k)==seen)it.train(k) else it}
    fun takeLight(){
        if(page!=Page.TABLE)return
        val g=game ?:return
        val hit=g.catchLantern()
        if(hit!=g)commit(hit)
    }
    val relayTable get()=page==Page.RELAY && backPage==Page.TABLE
    internal fun relayPick(option:RelayTrial?){
        if(!relayTable)return
        val g=game ?:return
        val next=g.selectRelay(option)
        if(next!=g)commit(next,EmberCue.RUNE)
    }
    internal fun relayForm(mark:Int,tint:Boolean){
        if(!relayTable)return
        val g=game ?:return
        val next=g.planRegalia(account.archive,mark,tint)
        if(next!=g)commit(next,EmberCue.EQUIP)
    }
    internal fun relayReroll(){
        if(!relayTable)return
        game?.let{commit(it.shuffleRelay(account.archive.relay),EmberCue.EQUIP)}
    }
    internal fun relayBank(){
        if(!relayTable)return
        val g=game ?:return
        if(!g.relay.canChoose(g))return
        val next=ForgeLedger(g,account).bankRelay()
        commit(next.game,EmberCue.BANK,wallet=next.account)
    }
    internal fun relayStudy(k:RelayStudy,level:Int){
        val book=account.archive.relay
        if(page!=Page.RELAY || level!=book.rank(k))return
        val next=account.withRelay(book.train(k))
        if(next!=account){
            updateAccount(next)
            if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
        }
    }
    fun details(target: Page) {
        if(lesson!=null)return
        if(target==Page.GARDEN)garden.open()
        if(target==Page.CIRCUIT)circuitPlaying=false
        if(target==Page.JOURNAL)journalTab=0
        if (page == Page.TRIAL) pause()
        if (page == Page.TABLE) parkTools()
        if (target==Page.JOURNAL || target==Page.TRACKS) refreshCalendar()
        backPage = page
        page = target
    }
    fun openHammerShop() {
        if (page == Page.SHOP) return
        benchFirst=false
        giftPreview= -1
        trySkin = null
        if (page == Page.WORKSHOP) {
            if (workshop.browseShop()) page = Page.SHOP
        } else details(Page.SHOP)
    }
    fun back() {
        if (page == Page.SEAL) {
            when {
                confirmLeaveSeal -> cancelLeaveSeal()
                sealBench.playing -> pauseSeal()
                else -> askLeaveSeal()
            }
            return
        }
        if(page==Page.DEVICES && rig.visible){rig.leave();return}
        if(page==Page.DOJO){leaveDojo();return}
        giftPreview= -1
        if(page==Page.JEWELS){gemHand= -1;selected= -1;jewelPractice=null;gemBook=false}
        if(page==Page.REEF)reef.stop()
        if(page==Page.CONCERT)tides.stop()
        restoreBoard()
        trySkin = null
        if (page == Page.VISTAS) page = vistaReturn
        else if(page==Page.SKY || page==Page.GALA)page=Page.HOME
        else if (page == Page.SHOWCASE || page == Page.TOUR) page = Page.COLLECTION
        else if (page == Page.TRIO) page = Page.TOUR
        else if (page == Page.SET_VIEW) page = Page.CABINET
        else if (page == Page.CABINET) page = cabinetReturn
        else if (page == Page.SHOP && workshop.browsingShop) {
            workshop.begin()
            page = Page.WORKSHOP
        } else page = backPage
    }
    private fun persistCurrent() {
        if(lesson!=null || page==Page.DOJO || page==Page.SEAL)return
        val current = game ?: return
        slots = slots.toMutableList().also { it[activeSlot] = current }
        save.write(current,progress=false)
    }
    fun home() {
        if (page == Page.SEAL) { askLeaveSeal(); return }
        if(rig.visible)rig.leave()
        if(page==Page.DOJO){leaveDojo();return}
        if(lesson!=null){leaveLesson();return}
        audio?.stopAll()
        persistCurrent()
        page=Page.HOME
        switchHomeTab(-1)
    }
    fun pause() {
        if (page == Page.SEAL) { pauseSeal(); return }
        if(page==Page.DOJO){
            audio?.stopAll()
            spotLocked=false
            dojo.pause()
            return
        }
        lesson?.let {
            audio?.stopAll()
            lesson=it.putBack()
            selected= -1
            spotLocked=false
            page=Page.PAUSE
            return
        }
        if(page==Page.CIRCUIT){circuitPlaying=false;audio?.stopAll();return}
        if(page==Page.JEWELS){gemHand= -1;selected= -1;audio?.stopAll();return}
        if(page==Page.REEF){
            reef.stop()
            audio?.stopAll()
            return
        }
        if(page==Page.CONCERT){
            tides.stop()
            audio?.stopAll()
            selected= -1
            spotLocked=false
            return
        }
        if(page==Page.CATCH) {
            sparks.pause()
            audio?.stopAll()
            page=Page.SPIRITS
            spotLocked=false
            selected= -1
            return
        }
        if(page==Page.ETCHING) {
            audio?.stopAll()
            selected=-1
            spotLocked=false
            page=Page.PRISM
            return
        }
        if (page==Page.TRIAL) {
            trials.pause()
            audio?.stopAll()
            spotLocked=false
            selected=-1
            page=Page.TRACKS
            return
        }
        if (page != Page.TABLE) { audio?.stopAll();return }
        parkTools()
        page = Page.PAUSE
    }
    private fun parkTools() {
        audio?.stopAll()
        game?.let { current ->
            val parked = if (current.phase == Phase.MATERIAL && current.held >= 0) current.drop() else current
            game = parked
            slots = slots.toMutableList().also { it[activeSlot] = parked }
            save.write(parked,progress=parked!==current)
        }
        selected = -1
        spotLocked = false
    }
    fun resume() { if (game != null || lesson!=null) { selected = -1; page = Page.TABLE } }
    var startOath=ForgeOath()
        private set
    private var league=Division.COPPER
    private var school=Judge.ANVIL
    fun compete(d:Division,j:Judge){
        if(page!=Page.GALA || !account.archive.gala.open(d))return
        league=d
        school=j
        start(18)
    }
    fun galaStudy(study:GalaStudy){
        if(page!=Page.GALA)return
        val b=account.archive.gala
        val after=b.study(study)
        if(after==b)return
        updateAccount(account.copy(archive=account.archive.copy(gala=after)))
        if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
    }
    fun pickCard(card:GalaCard){
        if(page!=Page.TABLE)return
        val g=game ?:return
        val next=ForgeLedger(g,account).pickCard(card)
        if(next.game!=g)commit(next.game,EmberCue.EQUIP,wallet=next.account)
    }
    fun swapCards()=changeRun(EmberCue.RUNE){it.swapCards()}
    private var startFleet=SkyFleet.SUN
    fun setSail(fleet:SkyFleet){
        if(page!=Page.SKY || fleet.stars>account.sky.stars)return
        startFleet=fleet
        start(9)
    }
    fun skyStudy(topic:SkyStudy){
        if(page!=Page.SKY)return
        val sky=account.sky.learn(topic)
        if(account.sky==sky)return
        updateAccount(account.copy(sky=sky))
        if(sound)audio?.play(EmberCue.RUNE,WorkSound.MENU)
    }
    fun arrive(side:Int){
        if(page==Page.TABLE)game?.let{commit(it.pickPort(side),EmberCue.DAY)}
    }
    fun refit(part:ShipKit?){
        if(page==Page.TABLE)game?.let{commit(it.install(part),EmberCue.EQUIP)}
    }
    fun start(days: Int,flags:Int=0) {
        startOath=ForgeOath(if(days==7 || days==24)flags and OathRule.ALL else 0)
        contractChoice = days
        if(game!=null || isProtectedSlot(activeSlot) || unavailable(activeSlot))details(Page.REPLACE)
        else launchContract()
    }
    fun startInEmpty(index:Int){
        if(page!=Page.REPLACE || firstEmpty!=index)return
        loadSlot(index)
        launchContract()
    }
    fun confirmStart(){
        if(page!=Page.REPLACE || isProtectedSlot(activeSlot) || unavailable(activeSlot))return
        launchContract()
    }
    private fun launchContract() {
        val source = account.sourceSlot
        val verified = account.inheritanceFrom(source,source?.let(slots::getOrNull))
        selected = -1; lastStrikeAt = 0; page = Page.TABLE
        val base=ForgeGame.start(contractChoice,inherited = if(startOath.has(OathRule.CLEAN))emptyList() else verified.selectedRelics,
            hammerVariant = verified.equippedSkin(SkinSlot.HAMMER).variant)
            .withWorkshop(verified.guild.ranks,risk,verified.expeditions.endings)
            .copy(oath=startOath,shift=verified.career.shift,rescue=verified.archive.tour.level(GalleryStudy.RESCUE),seal=verified.prism.seal,seat=verified.archive.letters.seat(),familiar=verified.spirits.bond)
        val run=if(base.airborne){
            val fleet=verified.sky.launch(startFleet,base.rng)
            base.copy(air=fleet,loom=base.loom.add(fleet.boost(SkyStudy.BUNKER)),blanks=2)
        }else if(base.tournament){
            val gala=Gala(seed=base.rng,division=league,school=school,ranks=verified.archive.gala.ranks)
            base.copy(gala=gala,rescue=base.rescue+gala.level(GalaStudy.SPARE))
        }else base
        commit(run,EmberCue.DAY,wallet=verified)
    }
    private fun commit(raw: ForgeGame, cue: EmberCue? = null, source:WorkSound=WorkSound.MENU, oreIndex:Int=-1,
                       wallet:ForgeAccount=account, deed:ForgeAchievement?=null,delivery:Delivery?=null,progress:Boolean=true) {
        val old = game
        if(old==raw && wallet==account)return
        val festival=ForgeLedger(raw,wallet).nextLight(old,delivery).reefGift(old,delivery).finishRelay(old).turnPage(old,delivery)
        val next=festival.game
        val won=festival.account
        val rewards=if(won.archive.relay!==account.archive.relay || won.archive.tales!==account.archive.tales ||
            won.archive.jewels!==account.archive.jewels || won.archive.seasons!==account.archive.seasons ||
            won.archive.songs.seen!=account.archive.songs.seen || won.archive.garden.orders!==account.archive.garden.orders)
            won.claimJourneyTools() else won
        if(old?.phase==Phase.FORGE && old.isFrenzy && (next.phase!=Phase.FORGE || !next.isFrenzy))audio?.stopFrenzy()
        if (old?.phase != next.phase) { selected = -1; spotLocked = false }
        game = next
        slots = slots.toMutableList().also { it[activeSlot] = next }
        val inventoryChanged = rewards.collection !== account.collection || rewards.ownedSkins !== account.ownedSkins
        today=forgeDay()
        val progressed=rewards.visitWorkshop(old,next,today,cue==EmberCue.SELL,cue==EmberCue.COLLECT)
            .voyageProgress(old,next)
            .deliver(old,next,delivery)
            .tend(old,next)
            .practiceHammer(old,next)
            .stormDelivery(old,next,delivery).windDelivery(old,next,delivery)
            .let{if(it.archive.spirits!=account.archive.spirits || it.archive.thunder!=account.archive.thunder ||
                it.archive.swallow!=account.archive.swallow || it.archive.windWorks!=account.archive.windWorks ||
                it.archive.stormWorks!=account.archive.stormWorks)it.claimJourneyTools() else it}
        val delivered=delivery!=null && progressed.archive.letters.count>account.archive.letters.count
        val logged=if(old?.relics!==next.relics || old.loom.branches!=next.loom.branches)
            progressed.catalog(next) else progressed
        val nextAccount = logged.remember(next).recordAchievements(next, deed, inventoryChanged || logged.ownedSkins!==account.ownedSkins).let { a ->
            if (a.sourceSlot == activeSlot) a.inheritanceFrom(activeSlot,next) else a
        }
        if (nextAccount != account) {
            if(sound && vista==WorkshopVista.PHOENIX && nextAccount.archive.spire.cities>account.archive.spire.cities)
                audio?.play(EmberCue.PHOENIX,WorkSound.HEARTH)
            if(sound && vista==WorkshopVista.WHALE && nextAccount.archive.relay.rounds>account.archive.relay.rounds)
                audio?.play(EmberCue.WHALE,WorkSound.HEARTH)
            showNewAchievements(nextAccount)
            account = nextAccount
            save.writeBoth(next, nextAccount,progress)
        } else save.write(next,progress)
        if (cue != null && sound) audio?.play(cue,source,oreIndex)
        if(sound && old?.relay?.target!=null && old.relay.target>=0 && next.relay.gift>=0 && next.relay.target<0 && next.relay.report.isNotEmpty())
            audio?.playNote(2*old.relay.wins.size,old.relay.wins.size==2)
        if(sound && old!=null && next.lantern.lit>old.lantern.lit)
            audio?.playNote((next.lantern.lit-1).coerceIn(0,4),next.lantern.next<0)
        if(sound && next.wish.light>raw.wish.light)audio?.playNote(next.wish.light-1,next.wish.light==5)
        if(delivered && page==Page.TABLE) {
            reply=progressed.archive.letters.recent
            showHelp=false
            backPage=Page.TABLE
            page=Page.LETTERS
        }
    }
    fun tick(ms: Int) {
        if(lesson!=null)return
        val g = game ?: return
        if(page!=Page.TABLE || g.phase!=Phase.FORGE || !g.isFrenzy)return
        val next=g.tick(ms)
        game=next
        if(!next.isFrenzy)audio?.stopFrenzy()
        else if(sound)audio?.frenzyBeat(g.frenzyMs,next.frenzyMs)
    }
    fun grab(index: Int) {
        lesson?.let { practice(it.pick(index),EmberCue.PICK,WorkSound.TRAY,index);return }
        if(page==Page.JEWELS && !gemBook && index in 0..2){
            gemHand=index
            if(sound)audio?.play(EmberCue.PICK,WorkSound.TRAY,index)
        }
        if (page == Page.TABLE) game?.takeUnless { it.council }?.let { commit(it.grab(index),EmberCue.PICK,WorkSound.TRAY,index) } }
    fun drop() {
        lesson?.let { practice(it.putBack(),EmberCue.PICK,WorkSound.TRAY,it.game.held);return }
        if(page==Page.JEWELS){gemHand= -1;selected= -1}
        if (page == Page.TABLE) game?.let { commit(it.drop(),EmberCue.PICK,WorkSound.TRAY,it.held) } }
    fun place() {
        lesson?.let { practice(it.place(),EmberCue.PLACE,index=it.game.held);return }
        if (page == Page.TABLE) game?.let {
        val placed=if(it.phase==Phase.MATERIAL && it.held in Ore.entries.indices)
            it.copy(sample=account.archive.mine.sample(it.held),stanza=it.stanza?.start(account.archive.songs),cores=account.bench.snapshot(it.hammerVariant),glowSeal=account.archive.circuit.sigil,
                verse=account.bench.technique(it.hammerVariant)).place() else it
        if(placed!=it){
            val atlas=account.archive
            val rolled=placed.vistaLook(vista,atlas)
            val look=placed.regalia(atlas) ?: atlas.decorate(rolled)
            val piece=placed.copy(look=look).seasonStart(account.archive.seasons)
            val project=ForgeLedger(piece,account).useDraft().burnPerfume().beginRelay()
            commit(project.game.beginTale(account.archive.tales).withMythTool().atGate(project.account.archive.spire),EmberCue.PLACE,WorkSound.ANVIL,it.held,wallet=project.account)
        }
    } }
    fun method(choice: ForgeMethod) { if (page == Page.TABLE) game?.let { commit(it.methodForNextBlade(choice), EmberCue.EQUIP) } }
    fun toggleRush() { if (page == Page.TABLE) game?.let { commit(it.chooseOrder(!it.express), EmberCue.RUNE) } }
    fun quench(kind: Temper) { if (page == Page.TABLE) game?.let { commit(it.quench(kind), EmberCue.QUENCH,WorkSound.ANVIL) } }
    fun strike(precise:Boolean,eyeHammer:Boolean=false,lane:Int= -1,contactAt:Long=SystemClock.elapsedRealtime()):Boolean {
        if(page==Page.DOJO || page==Page.SEAL)return false
        lesson?.let {
            practice(it.strike(precise,eyeHammer),if(precise)EmberCue.PRECISE else EmberCue.STRIKE)
            return false
        }
        if(page==Page.CONCERT){
            spotLocked=false
            return tides.hit(lane)
        }
        if(page==Page.ETCHING){
            spotLocked=false
            return prism.hit(lane)
        }
        if (page==Page.TRIAL) {
            spotLocked=false
            val accent=trials.hit(contactAt,precise,eyeHammer)
            finishIfReady()
            return accent
        }
        val g = game ?: return false
        if (page != Page.TABLE || g.phase != Phase.FORGE || g.outOfHits) return false
        if (contactAt - lastStrikeAt < ForgeCadence.MIN_STRIKE_MS) return false
        lastStrikeAt = contactAt
        spotLocked = false
        val ascent=account.archive.spire
        val reward=ForgeLedger(g.strike(precise,eyeHammer),account).verseReward(g).bloomStrike(g).refine(g).spireHit(g,precise)
        val next=reward.game
        val cue = when {
            next.blanks < g.blanks -> EmberCue.BREAK
            next.value < g.value -> EmberCue.DAMAGE
            g.ward && !next.ward -> EmberCue.QUENCH
            precise -> EmberCue.PRECISE
            next.grade - g.grade >= 3 -> EmberCue.GREAT
            next.value == g.value -> EmberCue.HOLD
            else -> EmberCue.STRIKE
        }
        commit(next, cue,WorkSound.ANVIL,g.ore,wallet=reward.account,deed = ForgeAchievement.EYE_HAMMER.takeIf { precise && eyeHammer })
        if(sound && next.phase==Phase.FORGE && (vista==WorkshopVista.KITE && g.chain<3 && next.chain>=3 ||
                g.windMask!=WindSeal.ALL && next.windMask==WindSeal.ALL))
            audio?.play(EmberCue.KITE,WorkSound.HEARTH)
        if(sound && vista==WorkshopVista.THUNDER && g.chain<3 && next.chain>=3 && next.phase==Phase.FORGE)
            audio?.play(EmberCue.THUNDER,WorkSound.HEARTH)
        if(sound && ascent.live(g) && next.phase==Phase.FORGE){
            val passed=reward.account.archive.spire.light>ascent.light
            if(passed || precise)audio?.playNote(g.spotLane,passed || ascent.run?.golden(g.strikes)==true)
        }
        if(sound && next.phase==Phase.FORGE && (next.stanza?.beat ?:0)>(g.stanza?.beat ?:0)){
            val step=next.stanza!!.beat
            audio?.playNote(2*(step-1),step==3)
            if(step==3 && vista==WorkshopVista.GROVE)audio?.play(EmberCue.DEER,WorkSound.HEARTH)
        }
        if (sound && next.chain > g.chain && next.chain % 3 == 0) audio?.play(EmberCue.CHAIN, WorkSound.ANVIL)
        val ignited=!g.isFrenzy && next.isFrenzy
        if(ignited && sound)audio?.play(EmberCue.FRENZY,WorkSound.ANVIL)
        return ignited
    }
    fun action(index: Int) {
        if(page==Page.DOJO || page==Page.SEAL)return
        lesson?.let {
            if(page!=Page.TABLE)return
            if(index==0 && it.step==KilnStep.STRIKE && !rig.enabled){
                panelLane= -1
                panelPrecise=spotLocked
                panelStrikeSerial++
            } else if(index==1)practice(it.offer(),EmberCue.BANK,WorkSound.TRIBUTE)
            return
        }
        val g = game ?: return
        if (page != Page.TABLE || index !in 0..2) return
        when (g.phase) {
            Phase.DRAGON -> {
                val next = g.hitRune(index)
                if (next==g) return
                val source=when(index){0->WorkSound.ANVIL;1->WorkSound.TRIBUTE;else->WorkSound.RELIC}
                val freed = next.phase == Phase.FREED
                if(g.voyage && next.shields==g.shields) echoNote(index)
                commit(next, when { freed -> EmberCue.WIN; next.shields>=g.shields -> EmberCue.RUNE; else -> EmberCue.DAMAGE },
                    source, wallet = if (freed) account.earn(3) else account)
            }
            Phase.FORGE -> when (index) {
                0 -> if(assistedSwing && !g.outOfHits) { panelLane=-1; panelPrecise = spotLocked; panelStrikeSerial++ }
                1 -> commit(g.offer(), EmberCue.BANK,WorkSound.TRIBUTE,
                    deed=ForgeAchievement.LAST_LIGHT.takeIf{g.outOfHits && g.brief.decisive && !g.gala.fulfilled && g.brief.accepts(g)},
                    delivery=if(g.airborne || g.tournament)null else Delivery.TRIBUTE)
                2 -> commit(g.openRelics(),EmberCue.HOLD,WorkSound.RELIC)
            }
            else -> Unit
        }
    }
    fun relic(index: Int) {
        val g=game ?:return
        if(page!=Page.TABLE)return
        val next=g.takeRelic(index)
        if(next==g)return
        val r=Relic.entries[g.shelf[index]]
        val grant=g.phase==Phase.GIFT && account.album.complete(r.house)
        val gift=if(grant)next.copy(loom=next.loom.add(1),last=next.last+" 全系赠礼 · 炉砂 +1。") else next
        commit(gift,EmberCue.OFFER,WorkSound.RELIC,delivery=Delivery.RELIC)
    }
    val canWorkLoom get()=page==Page.BOOK && backPage==Page.TABLE
    fun selectBranch(p:RelicPath){
        if(!canWorkLoom)return
        game?.let{commit(it.tune(p),EmberCue.EQUIP,WorkSound.RELIC)}
    }
    fun weave(r:Relic){
        if(!canWorkLoom)return
        game?.let{commit(it.synthesize(r),EmberCue.RUNE,WorkSound.RELIC)}
    }
    fun seek(h:RelicHouse){
        val g=game ?:return
        if(!canWorkLoom)return
        val choices=g.refreshShelf(h)
        if(g==choices)return
        commit(choices,EmberCue.RUNE,WorkSound.RELIC)
        back()
    }
    fun cancelRelic() { game?.let { commit(it.cancelRelics()) } }
    fun visitMerchant(index: Int) { if (page == Page.TABLE) game?.let { commit(it.buyTickets(index), EmberCue.OFFER,WorkSound.RELIC) } }
    fun refreshShelf() { if (page == Page.TABLE) game?.let { commit(it.refreshShelf(), EmberCue.RUNE,WorkSound.RELIC) } }
    fun prepareBell() { game?.let { commit(it.prepareBell()) } }
    fun cancelBell() { game?.let { commit(it.backFromBell()) } }
    fun ringBell() {
        val before = game ?: return
        if (page != Page.TABLE || before.phase != Phase.DUSK) return
        val result = ForgeLedger(before,account).bell()
        commit(result.game, when (result.game.phase) { Phase.LOST -> EmberCue.LOSE; Phase.WON -> EmberCue.WIN; else -> EmberCue.DAY },
            WorkSound.BELL, wallet = result.account,
            deed = ForgeAchievement.EXACT.takeIf { !before.airborne && !before.tournament && before.tribute == before.quota })
    }
    fun sellBlade() = disposeBlade(sell = true)
    fun collectBlade() = disposeBlade(sell = false)
    private fun disposeBlade(sell: Boolean) {
        val before = game ?: return
        if (page != Page.TABLE || before.phase != Phase.FORGE) return
        val ledger = ForgeLedger(before,account)
        val result = if (sell) ledger.sell() else ledger.collect()
        if (result == ledger) return
        commit(result.game, if (sell) EmberCue.SELL else EmberCue.COLLECT, if (sell) WorkSound.TRIBUTE else WorkSound.RACK, wallet = result.account,
            deed = ForgeAchievement.FIRST_SIGHT.takeIf { !sell && before.strikes == 1 },
            delivery=if(sell)Delivery.SELL else Delivery.EXHIBIT)
    }
    private fun showNewAchievements(next: ForgeAccount) {
        val fresh = next.achievements - account.achievements
        if (fresh.isNotEmpty()) {
            achievementNotices = achievementNotices + fresh
            if (sound) audio?.play(EmberCue.ACHIEVEMENT, WorkSound.MENU)
        }
    }
    private fun updateAccount(raw: ForgeAccount) {
        val next=raw.claimJourneyTools()
        if (next == account) return
        if (sound) when {
            next.coins < account.coins || next.guild.stamps < account.guild.stamps -> audio?.play(EmberCue.BUY, WorkSound.MENU)
            next.displaySwordId != account.displaySwordId || next.collection !== account.collection -> audio?.play(EmberCue.EQUIP, WorkSound.RACK)
            next.bench.slots != account.bench.slots || next.equipped != account.equipped || next.selectedRelics != account.selectedRelics -> audio?.play(EmberCue.EQUIP, WorkSound.MENU)
        }
        val current = game
        val fitted=current?.let{fitAccount(it,next)}
        if (fitted!=null && fitted!==current) {
            commit(fitted, wallet = next)
        } else {
            val updated = next.recordAchievements(current, inventoryChanged =
                next.ownedSkins !== account.ownedSkins || next.collection !== account.collection)
            showNewAchievements(updated)
            account = updated
            save.writeAccount(updated)
        }
    }
    fun clearInheritance(relic: Relic) = updateAccount(account.clearInheritance(relic))
    fun changeInheritance(relic: Relic, delta: Int) = updateAccount(account.changeInheritance(relic,delta))
    fun buySkin(id: String) = updateAccount(account.buy(id))
    fun equipSkin(id: String) = updateAccount(account.equip(id))
    fun equipWorkshopSet(variant: Int) = updateAccount(account.equipWorkshopSet(variant))
    fun buyAndEquipSkin(id: String) = updateAccount(account.buy(id).equip(id))
    fun fitting(skin: ForgeSkin?) {
        if (page != Page.SHOP || trySkin == skin) return
        trySkin = skin
        if (sound && skin != null) audio?.play(EmberCue.EQUIP, WorkSound.ANVIL)
    }
    val atWishStand get()=page==Page.WISHES && backPage==Page.TABLE
    fun joinWish(id:Int){
        if(!atWishStand)return
        val g=game ?:return
        val next=ForgeLedger(g,account).hang(id)
        if(next.game==g)return
        commit(next.game,EmberCue.EQUIP)
        back()
    }
    fun collectWish(){
        if(page!=Page.TABLE && !atWishStand)return
        val g=game ?:return
        if(!g.wish.canBank)return
        val next=ForgeLedger(g,account).bankLights()
        commit(next.game,EmberCue.BANK,wallet=next.account)
        if(atWishStand)back()
    }
    fun lampStudy(art:LanternArt){
        if(page!=Page.WISHES)return
        val book=account.lanterns.study(art)
        if(book==account.lanterns)return
        updateAccount(account.copy(lanterns=book))
        if(sound)audio?.play(EmberCue.RUNE,WorkSound.MENU)
    }
    fun claimTrade(role:CraftRole){
        if(page!=Page.CAREER)return
        val next=account.claimCareer(role)
        if(next==account)return
        updateAccount(next)
        if(sound)audio?.play(EmberCue.BANK,WorkSound.MENU)
    }
    fun chooseTrade(role:CraftRole){
        if(page!=Page.CAREER || account.career.rank(role)==0)return
        val id=if(account.career.role==role)-1 else role.ordinal
        updateAccount(account.copy(career=account.career.copy(chosen=id)))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun invokeTrade(){
        if(page!=Page.TABLE)return
        val g=game ?:return
        val next=ForgeLedger(g,account).invokeRole()
        if(next.game!=g)commit(next.game,EmberCue.RUNE,WorkSound.ANVIL,wallet=next.account)
    }
    fun rememberArt(a:HammerArt?){
        if(page!=Page.SHOP && page!=Page.ARTS)return
        val b=account.bench
        if(a!=null && a.rank(b)==0)return
        updateAccount(account.copy(bench=b.copy(artId=a?.ordinal ?: -1)))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.ANVIL)
    }
    fun castArt(){
        if(page!=Page.TABLE)return
        val g=game ?:return
        val move=g.recite()
        if(g==move)return
        val b=account.bench
        val mask=b.artsUsed or (1 shl g.verse.id)
        val deed=when{
            g.verse.art==HammerArt.REFRACT && g.insetColors==3->ForgeAchievement.RAINBOW_TOOL
            g.verse.art==HammerArt.PETAL && g.perfume>=0 && g.bonus-move.bonus==3->ForgeAchievement.ART_SECRET
            else->null
        }
        commit(move,EmberCue.RUNE,WorkSound.ANVIL,wallet=if(mask==b.artsUsed)account else account.copy(bench=b.copy(artsUsed=mask)),deed=deed)
    }
    fun studyCore(c:HammerCore) = updateAccount(account.polish(c))
    fun mountCore(c:HammerCore) = updateAccount(account.mount(c))
    fun study(topic: CraftStudy) = updateAccount(account.learn(topic))
    private inline fun changeRun(cue:EmberCue,apply:(ForgeGame)->ForgeGame) {
        if(page==Page.TABLE) game?.let { commit(apply(it),cue) }
    }
    fun takeRoad(danger:Boolean)=changeRun(EmberCue.DAY){it.chooseRoad(danger)}
    fun draft(plan:ForgePlan)=changeRun(EmberCue.EQUIP){it.choosePlan(plan)}
    fun redraw()=changeRun(EmberCue.RUNE){it.rerollPlans()}
    fun defer(wait:Boolean)=changeRun(EmberCue.HOLD){it.postponePlan(wait)}
    fun redirect()=changeRun(EmberCue.RUNE){it.redirect()}
    internal fun skill(move:Trick)=changeRun(EmberCue.QUENCH){it.trick(move)}
    fun conclude(end:VoyageEnd)=changeRun(if(end==VoyageEnd.DRAGON)EmberCue.DRAGON else EmberCue.WIN){it.conclude(end)}
    fun chantAssist(guide:Boolean)=changeRun(EmberCue.RUNE){it.listen(guide)}
    fun echoNote(slot:Int) { if(page==Page.TABLE && game?.phase==Phase.DRAGON && game?.voyage==true) audio?.playNote(slot*2,false) }
    fun pinSword(id: String) = updateAccount(account.pinSword(id))
    private var cabinetReturn=Page.HOME
    var cabinetReport by mutableStateOf("")
        private set
    fun cabinets(){
        if(page!=Page.HOME && page!=Page.COLLECTION)return
        cabinetReturn=page
        cabinetReport=""
        page=Page.CABINET
    }
    private fun cabinetChange(next:Museum){
        if(page!=Page.CABINET || account.archive.cases==next)return
        updateAccount(account.curate(next))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.RACK)
    }
    fun cabinetSelect(i:Int){
        if(i in Cabinet.entries.indices)cabinetChange(account.archive.cases.copy(index=i))
    }
    fun cabinetPlace(slot:Int,id:String)=cabinetChange(account.archive.cases.arrange(account.collection,slot,id))
    fun cabinetFill(){
        val b=account.archive.cases
        cabinetChange(b.fill(b.hall.best(account.collection).map{it.id}))
    }
    fun cabinetDraft(i:Int){
        if(page!=Page.CABINET)return
        updateAccount(account.reserveForm(i))
    }
    fun cabinetShow(){
        if(page!=Page.CABINET)return
        val b=account.archive.cases
        val trio=b.lineup(account.collection).filterNotNull()
        if(trio.size!=3 || trio.map{it.id}.distinct().size!=3)return
        val rating=b.hall.rating(trio)
        val delta=rating-b.records[b.index]
        cabinetReport=when{
            delta>0->"新获 $delta 星  ·  金币 +${250*delta}  印章 +${2*delta}"
            rating==0->"三个展位请放不同器型"
            else->"本柜记录 ${b.records[b.index]} 星"
        }
        updateAccount(account.certify())
        viewAngle=0
        if(sound)audio?.play(if(delta>0)EmberCue.WIN else EmberCue.EQUIP,WorkSound.RACK)
        page=Page.SET_VIEW
    }
    var exhibitReport by mutableStateOf("")
        private set
    fun tour(){
        if(page==Page.COLLECTION)page=Page.TOUR
    }
    private fun reviseTour(book:TourBook) {
        if(page!=Page.TOUR || book==account.archive.tour)return
        updateAccount(account.copy(archive=account.archive.copy(tour=book)))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.RACK)
    }
    fun visitShow(id:Int){
        val t=account.archive.tour
        if(t.unlocked(id))reviseTour(t.copy(show=id))
    }
    fun arrange(slot:Int,id:String){
        if(id.isEmpty() || account.collection.any{it.id==id})reviseTour(account.archive.tour.seat(slot,id))
    }
    fun studyExhibit(skill:GalleryStudy)=reviseTour(account.archive.tour.study(skill))
    fun curtain(){
        if(page!=Page.TOUR)return
        val t=account.archive.tour
        val trio=t.lineup(account.collection)
        if(trio.any{it==null} || trio.map{it?.id}.distinct().size!=3 || !t.unlocked(t.show))return
        val grade=t.starsOf(trio)
        val bonus=t.bonus(grade)
        val gain=grade-t.medals[t.show]
        exhibitReport=when{
            gain>0->"新获 $gain 星  ·  +$bonus 金币  ·  +$gain 印章"
            grade==3->"本场三星奖励已领齐，欢迎再次展出。"
            else->"回到布展，为未点亮的展位选择匹配的展品。"
        }
        updateAccount(account.openExhibit())
        viewAngle=0
        if(sound)audio?.play(if(gain>0)EmberCue.WIN else EmberCue.EQUIP,WorkSound.RACK)
        page=Page.TRIO
    }
    fun inspect(id: String) {
        if (page != Page.COLLECTION || account.collection.none { it.id == id }) return
        displaySword(id)
        viewAngle = -1
        page = Page.SHOWCASE
    }
    fun turnSword() { viewAngle = (viewAngle + 1) % 4 }
    fun spinSword() { viewAngle = -1 }
    fun displaySword(id: String?) {
        if (id == null || account.collection.any { it.id == id }) updateAccount(account.copy(displaySwordId = id))
    }
    fun dragon() { game?.let { commit(it.faceDragon(), EmberCue.DRAGON) } }
    fun endless() { game?.let {
        val next=it.keepForging()
        if(next.day!=it.day)commit(next.copy(seat=account.archive.letters.seat(),shift=account.career.shift), EmberCue.DAY)
    } }
    fun letters(help:Boolean=false){
        if(page !in listOf(Page.TABLE,Page.HOME,Page.PAUSE))return
        showHelp=help
        reply= -1
        details(Page.LETTERS)
    }
    internal fun follow(id:Int){
        if(page!=Page.LETTERS)return
        val archive=account.archive
        val next=archive.letters.follow(id)
        if(next==archive.letters)return
        reply= -1
        updateAccount(account.copy(archive=archive.copy(letters=next)))
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    internal fun invite(id:Int){
        if(page!=Page.LETTERS)return
        val archive=account.archive
        val next=archive.letters.invite(id)
        if(next.guest!=id)return
        val wallet=account.copy(archive=archive.copy(letters=next))
        val g=game
        if(inWorkshop && g!=null && g.canWelcome)
            commit(g.copy(seat=next.seat()),EmberCue.EQUIP,wallet=wallet)
        else {
            updateAccount(wallet)
            audio?.play(EmberCue.EQUIP,WorkSound.MENU)
        }
    }
    internal fun assistance(f:Favor){
        val g=game ?: return
        if(!inWorkshop || !g.favorReady(f))return
        commit(g.call(f),EmberCue.RUNE,WorkSound.ANVIL)
        back()
    }
    fun refreshCalendar() {
        today=forgeDay()
        val journal=account.archive.journal.forDate(today)
        if (journal!=account.archive.journal) updateAccount(account.copy(archive=account.archive.copy(journal=journal)))
    }
    fun claimOrder(index: Int) {
        if(page!=Page.JOURNAL) return
        refreshCalendar()
        val next=account.redeem(index,today)
        if (next==account) return
        updateAccount(next)
        audio?.play(EmberCue.BANK,WorkSound.MENU)
    }
    internal fun patronStyle(buyer:NightBuyer?,mark:Int= -1){
        if(page!=Page.MARKET)return
        val a=account.archive
        val rank=buyer?.let{a.market.gifts[it.ordinal]} ?: 0
        if(buyer!=null && rank==0 || mark !in -1..3 || mark>=0 && rank<3)return
        val next=a.copy(focus=buyer?.form ?: -1,print=mark,
            glaze=if(buyer==null)-1 else if(rank>=2)buyer.glaze.ordinal else a.glaze)
        if(next==a)return
        updateAccount(account.copy(archive=next))
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun focusForm(index: Int) {
        if (page!=Page.JOURNAL || !account.archive.canSelect(index) || account.archive.focus==index) return
        updateAccount(account.copy(archive=account.archive.copy(focus=index,print= -1)))
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun printForm(form:Int,motif:Int){
        val a=account.archive
        if(page!=Page.JOURNAL || !a.imprint(form) || motif !in -1..3)return
        updateAccount(account.copy(archive=a.copy(focus=form,print=motif)))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun wearGlaze(index: Int) {
        if(!account.archive.unlocked(index) || account.archive.glaze==index) return
        updateAccount(account.copy(archive=account.archive.copy(glaze=index)))
        audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun tracks() {
        if(page==Page.TRIAL) pause()
        if(page!=Page.RECAP && page!=Page.TRACKS) backPage=page
        refreshCalendar()
        page=Page.TRACKS
    }
    fun beginTrial(practice: Boolean, resume: Boolean=false, rehearse: Boolean=false) {
        if(page!=Page.TRACKS && page!=Page.RECAP) return
        if(!resume && trials.waitingForResume) return
        refreshCalendar()
        val next=when {
            resume -> trials.pending ?: return
            rehearse -> trials.run?.rehearse() ?: return
            else -> StarRun(trials.chosen,today,practice)
        }
        trials.begin(next)
        panelLane=-1
        spotLocked=false
        selected=-1
        page=Page.TRIAL
    }
    fun spirits(){
        if(page!=Page.HOME)return
        sparks.finish()
        details(Page.SPIRITS)
    }
    fun catchLight(resume:Boolean=false){
        if(page!=Page.SPIRITS && (page!=Page.CATCH || sparks.result==null))return
        if(!sparks.start(resume))return
        selected= -1
        spotLocked=false
        page=Page.CATCH
    }
    internal val reef=ReefDesk({account.archive.reef},::writeReef,audio)
    private fun writeReef(book:ReefBook) {
        if(page!=Page.REEF || book==account.archive.reef)return
        val next=account.copy(archive=account.archive.copy(reef=book)).recordAchievements(game)
        showNewAchievements(next)
        account=next
        save.writeAccount(next)
    }
    fun seaGuide(){
        if(page!=Page.VISTAS && page!=Page.HOME)return
        details(Page.REEF)
    }
    fun studySea(animal:SeaLife){
        val a=account.archive.reef
        val next=a.study(animal)
        if(next!=a && page==Page.REEF){
            writeReef(next)
            if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
        }
    }
    fun seaCompanion(i:Int){
        writeReef(account.archive.reef.choose(i))
        if(sound)audio?.play(EmberCue.EQUIP,WorkSound.MENU)
    }
    fun closeTrip(){
        reef.stop()
        writeReef(account.archive.reef.copy(trip=null))
    }
    internal val tides=TideDesk({game?.tune},{account.archive.tide},audio,
        store={r->if(page==Page.CONCERT)game?.let{g->commit(g.copy(tune=r))}},
        deliver={lane->if(page==Page.CONCERT)game?.let{g->
            val next=ForgeLedger(g,account).playTide(lane)
            commit(next.game,wallet=next.account)
        }})
    fun concert(){
        if(page!=Page.HOME && !(page==Page.TABLE && game?.canPlayTide==true))return
        tides.enter(page==Page.TABLE)
        details(Page.CONCERT)
    }
    fun playSong(song:TideSong){
        if(page!=Page.CONCERT || tides.conducting)return
        if(tides.live){
            val g=game?.takeIf{it.canPlayTide} ?:return
            val next=g.startTide(song,account.archive.tide)
            if(next.tune?.song!=song || next.tune.complete)return
            commit(next)
        }
        selected= -1
        spotLocked=false
        panelLane= -1
        panelPrecise=false
        tides.begin(song)
    }
    fun musicLane(i:Int){
        if(rig.enabled || page!=Page.CONCERT || !tides.ready || i !in 0..4)return
        panelLane=i
        panelPrecise=true
        panelStrikeSerial++
    }
    fun learnSong(art:TideArt){
        if(page!=Page.CONCERT || tides.conducting)return
        val archive=account.archive
        val book=archive.tide.learn(art)
        if(book==archive.tide)return
        updateAccount(account.copy(archive=archive.copy(tide=book)))
        if(sound)audio?.play(EmberCue.BUY,WorkSound.MENU)
    }
    fun pickTreasure(change:Boolean,glazed:Boolean=false){
        if(page!=Page.CONCERT || !tides.live)return
        val g=game ?:return
        val result=ForgeLedger(g,account).shapeTide(change,glazed)
        if(result.game==g)return
        commit(result.game,EmberCue.EQUIP,wallet=result.account)
        back()
    }
    fun etch(id:Int) {
        if((page!=Page.PRISM && page!=Page.ETCHING) || !prism.start(id))return
        selected=-1
        panelLane=-1
        panelPrecise=false
        spotLocked=false
        page=Page.ETCHING
    }
    fun etchLane(lane:Int) {
        if(rig.enabled || page!=Page.ETCHING || lane !in 0..4 || prism.run.locked)return
        panelLane=lane
        panelPrecise=true
        panelStrikeSerial++
    }
    fun playLane(lane: Int) {
        if(page!=Page.TRIAL || !assistedSwing || lane !in 0..4) return
        panelLane=lane
        panelPrecise=trials.run?.lane==lane
        panelStrikeSerial++
    }
    fun advanceTrial() {
        if(page!=Page.TRIAL) return
        if(!trials.step(SystemClock.elapsedRealtime())) { pause();return }
        finishIfReady()
    }
    private fun finishIfReady() {
        val result=trials.settle(account) ?: return
        val updated=result.wallet.recordAchievements(game,inventoryChanged=result.wallet.collection!==account.collection)
        save.settleTrack(updated)
        showNewAchievements(updated)
        account=updated
        spotLocked=false
        selected=-1
        page=Page.RECAP
    }
    override fun close() {
        rig.close()
        if(page==Page.TRIAL) trials.pause()
        if(page==Page.CATCH) sparks.pause()
        persistCurrent()
        audio?.close()
    }
}
