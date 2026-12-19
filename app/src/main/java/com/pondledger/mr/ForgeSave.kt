package com.pondledger.mr

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger

/** SharedPreferences keeps the contract and the permanent account as separate keys in one atomic edit. */
class ForgeSave(private val prefs: SharedPreferences) {
    private val accountKey = "forge_account_v1"

    var activeSlot = prefs.getInt("active_slot",0).takeIf { it in SLOT_RANGE } ?: 0
        private set
    var protectedSlots = prefs.getInt("saved_contract_locks",0) and ((1 shl SLOT_COUNT)-1)
        private set
    fun protect(slot:Int,enabled:Boolean){
        require(slot in SLOT_RANGE)
        val bit=1 shl slot
        protectedSlots=if(enabled)protectedSlots or bit else protectedSlots and bit.inv()
        prefs.edit().putInt("saved_contract_locks",protectedSlots).apply()
    }
    internal fun stored(slot:Int)=slot in SLOT_RANGE && prefs.getString(contractKey(slot),null)!=null
    // Slot one keeps its original key; existing installs require no copy or deletion.
    private fun contractKey(slot: Int) = if (slot == 0) "contract" else "contract_${slot+1}"
    fun activate(slot: Int) {
        require(slot in SLOT_RANGE)
        activeSlot = slot
        prefs.edit().putInt("active_slot",slot).apply()
    }
    internal fun badge(i:Int):SlotBadge {
        require(i in SLOT_RANGE)
        return SlotBadge.decode(i,prefs.getInt("slot_badge_$i",-1))
    }
    internal fun badge(i:Int,b:SlotBadge) {
        require(i in SLOT_RANGE && b.icon in SlotBadge.crests.indices && b.suffix in SlotBadge.titles.indices)
        prefs.edit().putInt("slot_badge_$i",b.encode()).apply()
    }
    internal fun changed(i:Int)=prefs.getLong("slot_time_$i",0L).coerceAtLeast(0L)
    private fun draft(g:ForgeGame,progress:Boolean):SharedPreferences.Editor {
        val editor=prefs.edit().putString(contractKey(activeSlot), encodeGame(g))
        if(progress)editor.putLong("slot_time_$activeSlot",System.currentTimeMillis())
        return editor
    }
    fun write(g:ForgeGame,progress:Boolean=true)=draft(g,progress).apply()
    fun writeAccount(a: ForgeAccount) = prefs.edit().putString(accountKey, encodeAccount(a)).apply()
    internal fun checkpoint(run: StarRun?) {
        val draft=prefs.edit()
        if (run==null) draft.remove(StarSave.KEY) else draft.putString(StarSave.KEY,StarSave.encode(run))
        draft.apply()
    }
    internal fun suspended(): StarRun? = prefs.getString(StarSave.KEY,null)?.let { text ->
        runCatching { StarSave.decode(text) }.getOrNull()
    }
    internal fun settleTrack(a: ForgeAccount) {
        prefs.edit().remove(StarSave.KEY).putString(accountKey,encodeAccount(a)).apply()
    }
    fun writeBoth(g: ForgeGame, a: ForgeAccount,progress:Boolean=true) {
        draft(g,progress).putString(accountKey, encodeAccount(a)).apply()
    }
    fun read(slot: Int = activeSlot): ForgeGame? = if(slot !in SLOT_RANGE)null else prefs.getString(contractKey(slot), null)?.let { runCatching { decodeGame(it) }.getOrNull() }

    fun readAccount(current: ForgeGame?): ForgeAccount {
        val existing = prefs.getString(accountKey, null)
        if (existing != null) return decodeAccount(existing)
        val oldRecord = prefs.all["record"]?.toString()?.let(::amount) ?: BigInteger.ZERO
        // A v1 terminal state retains the final day's tray even after its bell. Only that day is recoverable.
        val oldContract = prefs.getString("contract", null)
        val terminal = current?.phase in listOf(Phase.WON, Phase.DRAGON, Phase.FREED, Phase.LOST)
        val credit = if (terminal && oldContract != null && JSONObject(protectLegacyAmounts(oldContract)).optInt("version") == 1)
            current!!.surplusPayout else BigInteger.ZERO
        val result = ForgeAccount(coins = credit, record = oldRecord).let { if (current != null) it.remember(current) else it }
        writeAccount(result)
        return result
    }

    companion object {
        const val SLOT_COUNT=12
        val SLOT_RANGE=0 until SLOT_COUNT
        private val numberKeys = setOf("tribute", "value", "best", "lifetime", "commissionEarnings", "coins", "record")
        private val tokens = Regex("""("(?:\\.|[^"\\])*")(\s*:\s*(-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?))?""")

        // Android's JSON parser converts unquoted integers above Long.MAX_VALUE to Double.
        // Quote existing amount tokens first, keeping quoted strings (including escaped quotes) intact.
        internal fun protectLegacyAmounts(text: String): String = tokens.replace(text) { match ->
            val key = match.groupValues[1]
            val num = match.groupValues[3]
            if (num.isNotEmpty() && key.substring(1,key.length-1) in numberKeys)
                key + ":\"" + num + "\"" else match.value
        }
        internal fun amount(raw: String): BigInteger = (raw.toBigIntegerOrNull()
            ?: BigDecimal(raw).toBigIntegerExact()).max(BigInteger.ZERO)
        private fun JSONObject.money(k: String) = amount(optString(k, "0"))
        private fun JSONObject.ints(k: String, fallback: List<Int> = emptyList()) =
            optJSONArray(k)?.let { a -> List(a.length()) { a.getInt(it) } } ?: fallback
        private fun counts(j: JSONObject, key: String) = j.ints(key).let { ns ->
            List(Relic.entries.size) { (ns.getOrNull(it) ?: 0).coerceIn(0,minOf(5,Relic.entries[it].limit)) }
        }
        private fun JSONObject.studyLevels() = ints("studies").let { levels ->
            List(CraftStudy.entries.size) { levels.getOrNull(it)?.coerceIn(0, 3) ?: 0 }
        }
        private fun JSONObject.temper() = Temper.entries.firstOrNull { it.name == optString("temper") } ?: Temper.NONE

        internal fun encodeGame(g: ForgeGame) = JSONObject().apply {
            put("version", 3); put("days", g.days); put("rng", g.rng.toString()); put("phase", g.phase.name)
            put("day", g.day); put("blanks", g.blanks); put("tribute", g.tribute.toString()); put("anger", g.anger)
            put("grade", g.grade); put("value", g.value.toString()); put("charge", g.charge); put("frenzy", g.frenzyMs)
            put("dents", g.dents); put("bonus", g.bonus); put("strikes", g.strikes); put("total", g.totalStrikes)
            put("relics", JSONArray(g.relics)); put("shelf", JSONArray(g.shelf)); put("best", g.best.toString())
            put("lifetime", g.lifetime.toString()); put("last", g.last); put("hp", g.dragonHp); put("shields", g.shields)
            put("rune", g.rune); put("endless", g.endless); put("ore", g.ore)
            MineralSave.put(this,g.sample)
            g.climb?.let{put("climb",SpireSave.encode(it))}
            put("tickets", JSONArray(g.tickets)); put("lastTrade", g.lastTradeDay)
            put("spotLane", g.spotLane); put("precisionHits", g.precisionHits)
            put("bladePrecisionHits", g.bladePrecisionHits); put("commissionPaidDay", g.commissionPaidDay)
            put("commissionsCompleted", g.commissionsCompleted); put("commissionEarnings", g.commissionEarnings.toString())
            put("lookSeed", g.look.seed.toString()); put("hammerVariant", g.hammerVariant)
            put("glaze",g.look.glaze)
            put("form",g.look.form)
            if(g.seasonOrder!= -1)put("seasonOrder",g.seasonOrder)
            if(g.perfume>=0)put("perfume",g.perfume)
            if(g.relay!=RelayRun())put("relay",RelaySave.write(g.relay))
            if(g.lantern!=TaleRun())put("lantern",TaleSave.write(g.lantern))
            g.stanza?.let{put("stanza",VerseSave.write(it))}
            if(g.glowSeal!=0)put("glowSeal",g.glowSeal)
            if(g.seasonInk!=0)put("seasonInk",g.seasonInk)
            put("print",g.look.print)
            if(g.look.inset!=0)put("inset",g.look.inset)
            if(g.canInlay)g.inlay?.let{put("inlay",JSONArray(listOf(it.plan,it.code)))}
            put("rescue",g.rescue)
            if(g.supply.id>=0)put("supply",JSONArray(listOf(g.supply.day,g.supply.id,g.supply.centered,g.supply.extended)))
            if(g.tournament)put("gala",GalaSave.write(g.gala))
            if(g.shift.role!=null){
                put("role",g.shift.id)
                put("roleRank",g.shift.level)
                put("roleUsed",g.shift.used)
                put("roleCount",g.shift.left)
            }
            if(g.verse.art!=null)put("verse",JSONArray(listOf(g.verse.id,g.verse.rank,g.verse.uses,g.verse.left)))
            g.tune?.let{put("tune",StarSave.performance(it))}
            if(g.airborne)put("skyTrip",SkySave.write(g.air))
            if(g.loom!=RelicLoom())put("loom",JSONObject().apply{
                put("sand",g.loom.sand)
                put("branches",g.loom.branches)
                put("echoes",g.loom.echoes)
                put("built",g.loom.built)
            })
            if(g.wish.active)put("wish",JSONObject().apply {
                put("id",g.wish.id)
                put("light",g.wish.light)
                put("paid",g.wish.settled)
                put("arts",JSONArray(g.wish.ranks))
            })
            g.seal.skill?.let { put("seal",it.name);put("sealRank",g.seal.grade) }
            val seat=g.seat
            if(g.cores.hammer>=0)put("cores",CoreSave.write(g.cores))
            if(g.oath.active){
                put("oath",g.oath.flags)
                put("ores",g.oath.ores)
            }
            if(g.familiar.kind!=null) {
                put("familiar",g.familiar.pet);put("rank",g.familiar.rank)
            }
            if(seat.person!=null) put("guest",JSONObject().apply {
                put("id",seat.guest); put("bond",seat.bond); put("used",seat.spent)
                put("sight",seat.sight); put("still",seat.steady); put("sale",seat.premium)
                put("sparks",seat.sparks); put("slow",seat.extended); put("echo",seat.echo)
            })
            put("method", g.method.name)
            put("temper", g.temper.name)
            put("ward", g.ward)
            put("chain", g.chain)
            put("stormCharged",g.stormCharged)
            put("windMask",g.windMask)
            put("longestChain", g.longestChain)
            put("eyesOnSteel", g.eyesOnSteel)
            put("frenzyCount", g.frenzyCount)
            put("frenzyPrecision", g.frenzyPrecision)
            put("express", g.express)
            put("rushOrders", g.rushOrders)
            put("clearDays", g.clearDays)
            put("lastRefresh", g.lastRefreshDay)
            put("echoRune", g.echoRune)
            put("sealChain", g.sealChain)
            put("studies", JSONArray(g.studies))
            put("voyage",VentureSave.encode(g.path))
            put("heldAtSave",g.held>=0)
            g.grandfatheredQuota?.let { put("carriedQuota",it.toString()) }
        }.toString()

        private fun arts(j:JSONObject?)=List(LanternArt.entries.size){i->
            (j?.optJSONArray("arts")?.optInt(i) ?: 0).coerceIn(0,3)
        }
        private fun light(j:JSONObject?):LanternRun{
            val id=j?.optInt("id",-1) ?:return LanternRun()
            if(id !in LanternRoute.all.indices)return LanternRun()
            val n=j.optInt("light").coerceIn(0,5)
            return LanternRun(id,n,n==5 || (n>=3 && j.optBoolean("paid")),arts(j))
        }

        internal fun decodeGame(text: String): ForgeGame {
            val j = JSONObject(protectLegacyAmounts(text))
            require(j.getInt("version") in 1..3)
            val savedInventory = j.ints("relics"); val shelf = j.ints("shelf")
            require(savedInventory.size in listOf(8, 13, 17, 25, Relic.entries.size) && shelf.size == 3 && shelf.all { it in savedInventory.indices })
            val inventory = Relic.entries.map { (savedInventory.getOrNull(it.ordinal) ?: 0).coerceIn(0,it.limit) }
            val rng = j.getString("rng").toLong(); val day = j.getInt("day")
            val phase = Phase.valueOf(j.getString("phase"))
            val game = ForgeGame(days = j.getInt("days"), rng = rng, phase = phase, day = day,
                blanks = j.getInt("blanks"), tribute = j.money("tribute"), anger = j.getInt("anger"),
                grade = j.getInt("grade"), value = j.money("value"), charge = j.getInt("charge"), frenzyMs = j.getInt("frenzy"),
                dents = j.getInt("dents"), bonus = j.getInt("bonus"), strikes = j.getInt("strikes"), totalStrikes = j.getInt("total"),
                relics = inventory, shelf = shelf, best = j.money("best"), lifetime = j.money("lifetime"),
                last = if (phase == Phase.MATERIAL && j.optBoolean("heldAtSave",true)) "料架已就绪。请选择一块原料。" else j.getString("last"),
                dragonHp = j.getInt("hp"), shields = j.getInt("shields"), rune = j.getInt("rune"),
                endless = j.getBoolean("endless"), ore = j.getInt("ore"), sample=MineralSave.sample(j,j.getInt("ore")), tickets = j.ints("tickets", listOf(0,0,0)),
                lastTradeDay = j.optInt("lastTrade"), spotLane = j.optInt("spotLane",2).coerceIn(0,4),
                precisionHits = j.optInt("precisionHits"), bladePrecisionHits = j.optInt("bladePrecisionHits").coerceAtLeast(0),
                commissionPaidDay = j.optInt("commissionPaidDay").coerceIn(0,day),
                commissionsCompleted = j.optInt("commissionsCompleted").coerceAtLeast(0),
                commissionEarnings = j.money("commissionEarnings"),
                look = BladeLook(j.optString("lookSeed", rng.toString()).toLong(),
                    j.optInt("glaze",-1).takeIf { it in StarGlaze.entries.indices } ?: -1,
                    j.optInt("form",-1).takeIf { it in BladeLook.names.indices } ?: -1,
                    j.optInt("print",-1).takeIf{it in 0..3} ?: -1,Gem.saved(j.optInt("inset"))),
                seasonOrder=j.optInt("seasonOrder",-1).takeIf{it in -2..31} ?: -1,
                perfume=j.optInt("perfume",-1).takeIf{it in Perfume.entries.indices} ?: -1,
                stanza=VerseSave.read(j.optJSONObject("stanza")),
                relay=RelaySave.run(j.optJSONObject("relay")),
                climb=SpireSave.attempt(j.optJSONArray("climb"))?.takeIf{it.n==j.optInt("strikes")},
                lantern=TaleSave.run(j.optJSONObject("lantern"),j.getInt("strikes")),
                glowSeal=j.optInt("glowSeal").takeIf{it/4 in 6..11 && it%4!=0} ?:0,
                seasonInk=readSeasonInk(j.optInt("seasonInk")),
                inlay=j.optJSONArray("inlay")?.let{v->
                    val id=v.optInt(0,-1)
                    val code=v.optInt(1,-1)
                    if(id in JewelMap.routes.indices && code in 0..1023 && Gem.saved(j.optInt("inset"))==0)JewelRun(id,code) else null
                },
                rescue=j.optInt("rescue").coerceIn(0,if(j.getInt("days")==18)6 else 3),
                supply=j.optJSONArray("supply")?.let{v->
                    val item=Supply.entries.getOrNull(v.optInt(1,-1)) ?:return@let UsedSupply()
                    val used=v.optInt(0).takeIf{it in 1..day} ?:return@let UsedSupply()
                    UsedSupply(used,item.ordinal,if(item==Supply.NORTH && day==used)v.optInt(2).coerceIn(0,4) else 0,
                        if(item==Supply.CLOCK && day==used)v.optInt(3).coerceIn(0,1800) else 0)
                } ?: UsedSupply(),
                gala=if(j.getInt("days")==18)GalaSave.read(j.getJSONObject("gala"),day,phase) else Gala(),
                tune=if(j.optInt("strikes")>=6)StarSave.performance(j.optJSONObject("tune")) else null,
                verse=j.optJSONArray("verse")?.let{v->
                    val a=HammerVerse(v.optInt(0,-1),v.optInt(1))
                    val used=v.optInt(2).coerceIn(0,a.limit)
                    if(a.art==null)HammerVerse() else a.copy(uses=used,left=if(used==0)0 else v.optInt(3).coerceIn(0,2*a.rank))
                } ?: HammerVerse(),
                air=if(j.getInt("days")==9)SkySave.read(j.optJSONObject("skyTrip"),day) else SkyTrip(),
                loom=j.optJSONObject("loom")?.let{
                    RelicLoom(it.optInt("sand").coerceIn(0,999),it.optInt("branches") and 0xFFF,
                        it.optInt("echoes").coerceIn(0,3),it.optInt("built").coerceIn(0,999999))
                } ?: RelicLoom(),
                wish=light(j.optJSONObject("wish")),
                shift=CraftShift(j.optInt("role",-1),j.optInt("roleRank"),j.optBoolean("roleUsed"),j.optInt("roleCount")).checked(),
                hammerVariant = HammerCraft.valid(j.optInt("hammerVariant")),
                method = ForgeMethod.entries.firstOrNull { it.name == j.optString("method") } ?: ForgeMethod.CLASSIC,
                temper = j.temper(), ward = j.optBoolean("ward"),
                windMask=j.optInt("windMask") and 7,
                chain = j.optInt("chain"), stormCharged = j.optBoolean("stormCharged",j.optInt("chain")>=3), longestChain = j.optInt("longestChain"), eyesOnSteel = j.optInt("eyesOnSteel"),
                frenzyCount = j.optInt("frenzyCount"), frenzyPrecision = j.optInt("frenzyPrecision"),
                express = j.optBoolean("express"), rushOrders = j.optInt("rushOrders"),
                clearDays = j.optInt("clearDays"), lastRefreshDay = j.optInt("lastRefresh"),
                echoRune = j.optInt("echoRune", -1).coerceIn(-1, 2), sealChain = j.optInt("sealChain").coerceIn(0, 2),
                studies = j.studyLevels(),path=VentureSave.read(j.optJSONObject("voyage")),seal=PrismSave.seal(j),
                cores=CoreSave.active(j.optJSONObject("cores")),oath=CoreSave.vows(j),
                familiar=SpiritSave.bond(j),seat=j.optJSONObject("guest")?.let{
                    TravelerSeat(it.optInt("id",-1),it.optInt("bond"),it.optBoolean("used"),
                        it.optInt("sight"),it.optInt("still"),it.optBoolean("sale"),it.optInt("sparks"),
                        it.optInt("slow"),it.optBoolean("echo")).check()
                } ?: TravelerSeat())
            val carried = when {
                j.has("carriedQuota") -> j.money("carriedQuota")
                j.getInt("version") == 1 && phase != Phase.GIFT -> game.baselineQuota.min(900_000_000_000L.toBigInteger())
                else -> null
            }
            return game.copy(grandfatheredQuota = carried)
        }

        internal fun encodeAccount(a: ForgeAccount) = JSONObject().apply {
            put("version",1); put("coins",a.coins.toString()); put("record",a.record.toString())
            put("skins",JSONArray(a.ownedSkins.toList()))
            put("achievements", JSONArray(a.achievements.map { it.name }))
            put("archive",StarSave.archive(a.archive))
            put("voyages",VentureSave.log(a.expeditions))
            put("prism",PrismSave.write(a.prism))
            put("spirits",SpiritSave.encode(a.spirits))
            put("bench",CoreSave.encode(a.bench))
            put("kit",JSONObject().apply{
                put("ranks",JSONArray(a.kit.ranks))
                put("quick",JSONArray(a.kit.quick))
                put("used",a.kit.used)
            })
            put("licenses",a.career.claimed)
            put("chosenRole",a.career.chosen)
            put("sky",SkySave.encode(a.sky))
            put("albumBits",a.album.seen.toString())
            put("peaks",JSONArray(a.album.peaks))
            put("lamps",JSONObject().apply{
                put("petals",a.lanterns.petals)
                put("routes",a.lanterns.cleared)
                put("times",a.lanterns.festivals)
                put("arts",JSONArray(a.lanterns.ranks))
            })
            put("stamps", a.guild.stamps)
            put("earned", a.guild.earned)
            put("studies", JSONArray(a.guild.ranks))
            put("equipped",JSONObject().apply { a.equipped.forEach { (slot,id) -> put(slot.name,id) } })
            put("selected",JSONArray(a.selectedRelics)); a.sourceSlot?.let { put("sourceSlot",it) }
            a.displaySwordId?.let { put("display",it) }
            put("collection",JSONArray().apply {
                a.collection.forEach { sword -> put(JSONObject().apply {
                    put("id",sword.id); put("name",sword.name); put("grade",sword.grade); put("ore",sword.ore)
                    put("value",sword.value.toString()); put("seed",sword.look.seed.toString())
                    put("glaze",sword.look.glaze)
                    put("form",sword.look.form)
                    put("print",sword.look.print)
                    if(sword.look.inset!=0)put("inset",sword.look.inset)
                    put("madeOn", sword.forgedDay)
                    put("marks", sword.makerMarks)
                    put("temper", sword.temper.name)
                    put("pinned", sword.favorite)
                    if (sword.seals.count > 0) put("seals", sword.seals.encode())
                    MineralSave.put(this,sword.sample)
                }) }
            })
        }.toString()

        internal fun decodeAccount(text: String): ForgeAccount {
            val j = JSONObject(protectLegacyAmounts(text)); require(j.getInt("version") == 1)
            val swords = j.optJSONArray("collection") ?: JSONArray()
            val collection = List(swords.length()) { i ->
                val sword = swords.getJSONObject(i)
                CollectedSword(sword.getString("id"),sword.getString("name"),sword.getInt("grade"),
                    sword.money("value"),sword.getInt("ore"),BladeLook(sword.getString("seed").toLong(),
                        sword.optInt("glaze",-1).takeIf { index -> index in StarGlaze.entries.indices } ?: -1,
                        sword.optInt("form",-1).takeIf { index -> index in BladeLook.names.indices } ?: -1,
                        sword.optInt("print",-1).takeIf { index -> index in 0..3 } ?: -1,Gem.saved(sword.optInt("inset"))),
                    sword.optInt("madeOn"), sword.optInt("marks"), sword.temper(), sword.optBoolean("pinned"),
                    MineralSave.sample(sword,sword.getInt("ore")),
                    SwordSeals.decode(sword.opt("seals") as? String))
            }
            val skinIds = j.optJSONArray("skins") ?: JSONArray()
            val defaults = ForgeAccount()
            val owned = defaults.ownedSkins + List(skinIds.length()) { skinIds.getString(it) }.filter { ForgeSkin.find(it) != null }
            val eq = j.optJSONObject("equipped")
            val equipped = SkinSlot.entries.mapNotNull { slot ->
                val id = eq?.optString(slot.name) ?: return@mapNotNull null
                if (id in owned && ForgeSkin.find(id)?.slot == slot) slot to id else null
            }.toMap()
            // The source slot's actual inventory is loaded by ForgeSession. Only player choices persist.
            val album=RelicAlbum((j.optString("albumBits","0").toLongOrNull() ?: 0L) and ((1L shl Relic.entries.size)-1L),
                List(RelicPath.entries.size){i->(j.optJSONArray("peaks")?.optInt(i) ?: 0).coerceIn(0,3)})
            val lanterns=j.optJSONObject("lamps")?.let{
                LanternBook(it.optInt("petals").coerceIn(0,999999),it.optInt("routes") and 0xFFF,
                    it.optInt("times").coerceAtLeast(0),arts(it))
            } ?: LanternBook()
            val career=CareerBook(j.optInt("licenses") and 0xFFFFFF,j.optInt("chosenRole",-1))
            val source = j.optInt("sourceSlot",-1).takeIf { it in SLOT_RANGE }
            var budget = if (source == null) 0 else 5
            val selected = counts(j,"selected").map { n -> minOf(n,budget).also { budget -= it } }
            val badges = j.optJSONArray("achievements") ?: JSONArray()
            val names = (0 until badges.length()).map { badges.optString(it) }.toSet()
            val unlocked=ForgeAchievement.entries.filterTo(mutableSetOf()){it.name in names}
            val kit=j.optJSONObject("kit")?.let{k->
                val ranks=List(Supply.entries.size){i->(k.optJSONArray("ranks")?.optInt(i) ?: 0).coerceIn(if(i==0)1 else 0,3)}
                val taken=mutableSetOf<Int>()
                val picks=List(2){i->
                    k.optJSONArray("quick")?.optInt(i,-1)?.takeIf{it in ranks.indices && ranks[it]>0 && taken.add(it)} ?: -1
                }
                TravelKit(ranks,if(picks.all{it<0})listOf(0,-1) else picks,k.optInt("used") and 255)
                    .takeIf{it.spent<=unlocked.size+2}
            } ?: TravelKit()
            return ForgeAccount(j.money("coins"),j.money("record"),collection,owned,equipped,defaults.relicPool,selected,
                j.optString("display","").takeIf { id -> collection.any { it.id == id } },source,
                unlocked,
                Guild(j.optInt("stamps").coerceAtLeast(0), j.optInt("earned").coerceAtLeast(0), j.studyLevels()),
                StarSave.read(j.optJSONObject("archive")),VentureSave.history(j.optJSONObject("voyages")),
                runCatching { PrismSave.read(j.optJSONObject("prism")) }.getOrDefault(PrismBook()),
                runCatching { SpiritSave.read(j.optJSONObject("spirits")) }.getOrDefault(SpiritBook()),
                runCatching { CoreSave.read(j.optJSONObject("bench")) }.getOrDefault(HammerBench()),
                career.copy(chosen=career.role?.ordinal ?: -1),lanterns,album,SkySave.journal(j.optJSONObject("sky")),kit)
        }
    }
}
