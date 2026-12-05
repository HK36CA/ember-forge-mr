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

enum class Page { HOME, TABLE, PAUSE, DEVICES, GUIDE, BOOK, REPLACE, WORKSHOP, SHOP, COLLECTION, INHERIT, ACHIEVEMENTS }

class ForgeSession(private val context: Context) : AutoCloseable {
    private val prefs = context.getSharedPreferences("ember_forge_v1", Context.MODE_PRIVATE)
    private val save = ForgeSave(prefs)
    internal val workshop = WorkshopWorkspace(prefs)
    private var layoutReturn = Page.HOME
    private val audio = runCatching { EmberAudio(context) }.getOrNull()
    var activeSlot by mutableIntStateOf(save.activeSlot); private set
    var slots by mutableStateOf(List(3) { save.read(it) }); private set
    var game by mutableStateOf(slots[activeSlot]); private set
    var page by mutableStateOf(Page.HOME); private set
    private var backPage = Page.HOME
    private var contractChoice = 3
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
    var assistedSwing by mutableStateOf(prefs.getBoolean("assisted_swing",false)); private set
    var wantsEye by mutableStateOf(prefs.getBoolean("eye", false)); private set
    var permitted by mutableStateOf(hasPermission()); private set
    internal var eyeReport by mutableStateOf(EyeReport(EyeHealth.OFF)); private set
    var spotLocked by mutableStateOf(false); private set
    var panelStrikeSerial by mutableIntStateOf(0); private set
    var panelPrecise by mutableStateOf(false); private set
    var hardwareHint by mutableStateOf(""); private set
    var account by mutableStateOf(save.readAccount(slots[0]).let { loaded ->
        loaded.inheritanceFrom(loaded.sourceSlot,loaded.sourceSlot?.let(slots::getOrNull))
    }); private set
    val inheritanceSource get() = account.sourceSlot
    val availableInheritance get() = account.relicPool
    val record get() = account.record
    var achievementNotices by mutableStateOf(emptyList<ForgeAchievement>()); private set
    fun acknowledgeAchievement(badge: ForgeAchievement) {
        if (achievementNotices.firstOrNull() == badge) achievementNotices = achievementNotices.drop(1)
    }
    var immersive by mutableStateOf(prefs.getBoolean("immersive",false)); private set
    fun toggleImmersive() {
        immersive = !immersive
        prefs.edit().putBoolean("immersive",immersive).apply()
    }
    private var lastStrikeAt = 0L
    val eyeEnabled get() = wantsEye && permitted
    val canContinue get() = game != null && game?.phase != Phase.LOST

    init {
        audio?.setEnabled(sound)
        val restored = slots.filterNotNull().fold(account.recordAchievements(null, inventoryChanged = true)) { a, g ->
            a.recordAchievements(g)
        }
        if (restored != account) {
            account = restored
            save.writeAccount(restored)
        }
        syncEquippedHammer()
    }
    private fun syncEquippedHammer() {
        val current = game ?: return
        val equipped = account.equippedSkin(SkinSlot.HAMMER).variant
        if (current.hammerVariant != equipped) commit(current.copy(hammerVariant = equipped))
    }
    fun switchSlot(index: Int) {
        if (page != Page.HOME || index !in slots.indices || index == activeSlot) return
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

    fun focus(index: Int) { selected = index.coerceIn(-1, 2) }
    internal fun tracking(report: EyeReport) { eyeReport = report }
    fun lockSpot(locked: Boolean) { spotLocked = locked && page == Page.TABLE && game?.phase == Phase.FORGE }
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
    fun toggleAssistedSwing() {
        assistedSwing=!assistedSwing
        prefs.edit().putBoolean("assisted_swing",assistedSwing).apply()
    }
    fun toggleSound() {
        sound=!sound
        audio?.setEnabled(sound)
        prefs.edit().putBoolean("sound",sound).apply()
    }
    fun recenter() { recenterSerial++; hardwareHint = "本次将整间工坊移到面前，家具之间的摆法会保留。" }
    fun editWorkshop() {
        if (page == Page.SHOP && workshop.browsingShop) { back(); return }
        if (page != Page.WORKSHOP) {
            if (page == Page.TABLE) pause()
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
    fun details(target: Page) {
        if (page == Page.TABLE) parkTools()
        backPage = page
        page = target
    }
    fun openHammerShop() {
        if (page == Page.SHOP) return
        if (page == Page.WORKSHOP) {
            if (workshop.browseShop()) page = Page.SHOP
        } else details(Page.SHOP)
    }
    fun back() {
        if (page == Page.SHOP && workshop.browsingShop) {
            workshop.begin()
            page = Page.WORKSHOP
        } else page = backPage
    }
    private fun persistCurrent() {
        val current = game ?: return
        slots = slots.toMutableList().also { it[activeSlot] = current }
        save.write(current)
    }
    fun home() { audio?.stopAll(); persistCurrent(); page=Page.HOME }
    fun pause() {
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
            save.write(parked)
        }
        selected = -1
        spotLocked = false
    }
    fun resume() { if (game != null) { selected = -1; page = Page.TABLE } }
    fun start(days: Int) {
        contractChoice = days
        if (game != null && game?.phase !in listOf(Phase.LOST, Phase.FREED, Phase.WON)) details(Page.REPLACE)
        else confirmStart()
    }
    fun confirmStart() {
        val source = account.sourceSlot
        val verified = account.inheritanceFrom(source,source?.let(slots::getOrNull))
        selected = -1; lastStrikeAt = 0; page = Page.TABLE
        commit(ForgeGame.start(contractChoice,inherited = verified.selectedRelics,
            hammerVariant = verified.equippedSkin(SkinSlot.HAMMER).variant),EmberCue.DAY,wallet = verified)
    }
    private fun commit(next: ForgeGame, cue: EmberCue? = null, source:WorkSound=WorkSound.MENU, oreIndex:Int=-1,
                       wallet:ForgeAccount=account, deed:ForgeAchievement?=null) {
        val old = game
        if (old == next && wallet == account) return
        if(old?.phase==Phase.FORGE && old.isFrenzy && (next.phase!=Phase.FORGE || !next.isFrenzy))audio?.stopFrenzy()
        if (old?.phase != next.phase) { selected = -1; spotLocked = false }
        game = next
        slots = slots.toMutableList().also { it[activeSlot] = next }
        val inventoryChanged = wallet.collection !== account.collection || wallet.ownedSkins !== account.ownedSkins
        val nextAccount = wallet.remember(next).recordAchievements(next, deed, inventoryChanged).let { a ->
            if (a.sourceSlot == activeSlot) a.inheritanceFrom(activeSlot,next) else a
        }
        if (nextAccount != account) {
            showNewAchievements(nextAccount)
            account = nextAccount
            save.writeBoth(next, nextAccount)
        } else save.write(next)
        if (cue != null && sound) audio?.play(cue,source,oreIndex)
    }
    fun tick(ms: Int) {
        val g = game ?: return
        if(page!=Page.TABLE || g.phase!=Phase.FORGE || !g.isFrenzy)return
        val next=g.tick(ms)
        game=next
        if(!next.isFrenzy)audio?.stopFrenzy()
        else if(sound)audio?.frenzyBeat(g.frenzyMs,next.frenzyMs)
    }
    fun grab(index: Int) { if (page == Page.TABLE) game?.let { commit(it.grab(index),EmberCue.PICK,WorkSound.TRAY,index) } }
    fun drop() { if (page == Page.TABLE) game?.let { commit(it.drop(),EmberCue.PICK,WorkSound.TRAY,it.held) } }
    fun place() { if (page == Page.TABLE) game?.let { commit(it.place(), EmberCue.HOLD,WorkSound.ANVIL) } }
    fun strike(precise: Boolean, eyeHammer: Boolean = false):Boolean {
        val g = game ?: return false
        if (page != Page.TABLE || g.phase != Phase.FORGE) return false
        val now = SystemClock.elapsedRealtime()
        if (now - lastStrikeAt < ForgeCadence.MIN_STRIKE_MS) return false
        lastStrikeAt = now
        spotLocked = false
        val next = g.strike(precise,eyeHammer)
        val cue = when {
            next.blanks < g.blanks -> EmberCue.BREAK
            next.value < g.value -> EmberCue.DAMAGE
            precise || next.grade - g.grade >= 3 -> EmberCue.GREAT
            next.value == g.value -> EmberCue.HOLD
            else -> EmberCue.STRIKE
        }
        commit(next, cue,WorkSound.ANVIL,deed = ForgeAchievement.EYE_HAMMER.takeIf { precise && eyeHammer })
        val ignited=!g.isFrenzy && next.isFrenzy
        if(ignited && sound)audio?.play(EmberCue.FRENZY,WorkSound.ANVIL)
        return ignited
    }
    fun action(index: Int) {
        val g = game ?: return
        if (page != Page.TABLE || index !in 0..2) return
        when (g.phase) {
            Phase.DRAGON -> {
                val next = g.hitRune(index)
                val source=when(index){0->WorkSound.ANVIL;1->WorkSound.TRIBUTE;else->WorkSound.RELIC}
                commit(next, when { next.phase == Phase.FREED -> EmberCue.WIN; index == g.rune -> EmberCue.GREAT; else -> EmberCue.DAMAGE },source)
            }
            Phase.FORGE -> when (index) {
                0 -> if(assistedSwing) { panelPrecise = spotLocked; panelStrikeSerial++ }
                1 -> commit(g.offer(), EmberCue.BANK,WorkSound.TRIBUTE)
                2 -> commit(g.openRelics(),EmberCue.HOLD,WorkSound.RELIC)
            }
            else -> Unit
        }
    }
    fun relic(index: Int) { game?.let { commit(it.takeRelic(index), EmberCue.OFFER,WorkSound.RELIC) } }
    fun cancelRelic() { game?.let { commit(it.cancelRelics()) } }
    fun visitMerchant() { game?.let { commit(it.buyTickets(), EmberCue.OFFER,WorkSound.RELIC) } }
    fun prepareBell() { game?.let { commit(it.prepareBell()) } }
    fun cancelBell() { game?.let { commit(it.backFromBell()) } }
    fun ringBell() {
        val before = game ?: return
        if (page != Page.TABLE || before.phase != Phase.DUSK) return
        val result = ForgeLedger(before,account).bell()
        commit(result.game, when (result.game.phase) { Phase.LOST -> EmberCue.LOSE; Phase.WON -> EmberCue.WIN; else -> EmberCue.DAY },
            WorkSound.BELL, wallet = result.account,
            deed = ForgeAchievement.EXACT.takeIf { before.tribute == before.quota })
    }
    fun sellBlade() = disposeBlade(sell = true)
    fun collectBlade() = disposeBlade(sell = false)
    private fun disposeBlade(sell: Boolean) {
        val before = game ?: return
        if (page != Page.TABLE || before.phase != Phase.FORGE) return
        val ledger = ForgeLedger(before,account)
        val result = if (sell) ledger.sell() else ledger.collect()
        if (result == ledger) return
        commit(result.game, EmberCue.BANK, WorkSound.TRIBUTE, wallet = result.account,
            deed = ForgeAchievement.FIRST_SIGHT.takeIf { !sell && before.strikes == 1 })
    }
    private fun showNewAchievements(next: ForgeAccount) {
        val fresh = next.achievements - account.achievements
        if (fresh.isNotEmpty()) achievementNotices = achievementNotices + fresh
    }
    private fun updateAccount(next: ForgeAccount) {
        if (next == account) return
        val current = game
        if (current != null && current.hammerVariant != next.equippedSkin(SkinSlot.HAMMER).variant) {
            commit(current.copy(hammerVariant = next.equippedSkin(SkinSlot.HAMMER).variant), wallet = next)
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
    fun displaySword(id: String?) {
        if (id == null || account.collection.any { it.id == id }) updateAccount(account.copy(displaySwordId = id))
    }
    fun dragon() { game?.let { commit(it.faceDragon(), EmberCue.DRAGON) } }
    fun endless() { game?.let { commit(it.keepForging(), EmberCue.DAY) } }
    override fun close() { persistCurrent(); audio?.close() }
}
