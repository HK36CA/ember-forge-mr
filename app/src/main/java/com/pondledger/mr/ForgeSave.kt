package com.pondledger.mr

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger

/** SharedPreferences keeps the contract and the permanent account as separate keys in one atomic edit. */
class ForgeSave(private val prefs: SharedPreferences) {
    private val accountKey = "forge_account_v1"

    var activeSlot = prefs.getInt("active_slot",0).coerceIn(0,2); private set
    // Slot one keeps its original key; existing installs require no copy or deletion.
    private fun contractKey(slot: Int) = if (slot == 0) "contract" else "contract_${slot+1}"
    fun activate(slot: Int) {
        require(slot in 0..2)
        activeSlot = slot
        prefs.edit().putInt("active_slot",slot).apply()
    }
    fun write(g: ForgeGame) = prefs.edit().putString(contractKey(activeSlot), encodeGame(g)).apply()
    fun writeAccount(a: ForgeAccount) = prefs.edit().putString(accountKey, encodeAccount(a)).apply()
    fun writeBoth(g: ForgeGame, a: ForgeAccount) {
        prefs.edit().putString(contractKey(activeSlot), encodeGame(g)).putString(accountKey, encodeAccount(a)).apply()
    }
    fun read(slot: Int = activeSlot): ForgeGame? = prefs.getString(contractKey(slot), null)?.let { runCatching { decodeGame(it) }.getOrNull() }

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
            put("tickets", JSONArray(g.tickets)); put("lastTrade", g.lastTradeDay)
            put("spotLane", g.spotLane); put("precisionHits", g.precisionHits)
            put("bladePrecisionHits", g.bladePrecisionHits); put("commissionPaidDay", g.commissionPaidDay)
            put("commissionsCompleted", g.commissionsCompleted); put("commissionEarnings", g.commissionEarnings.toString())
            put("lookSeed", g.look.seed.toString()); put("hammerVariant", g.hammerVariant)
            put("method", g.method.name)
            put("temper", g.temper.name)
            put("ward", g.ward)
            put("chain", g.chain)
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
            g.grandfatheredQuota?.let { put("carriedQuota",it.toString()) }
        }.toString()

        internal fun decodeGame(text: String): ForgeGame {
            val j = JSONObject(protectLegacyAmounts(text))
            require(j.getInt("version") in 1..3)
            val savedInventory = j.ints("relics"); val shelf = j.ints("shelf")
            require(savedInventory.size in listOf(8, 13, Relic.entries.size) && shelf.size == 3 && shelf.all { it in savedInventory.indices })
            val inventory = Relic.entries.map { (savedInventory.getOrNull(it.ordinal) ?: 0).coerceIn(0,it.limit) }
            val rng = j.getString("rng").toLong(); val day = j.getInt("day")
            val phase = Phase.valueOf(j.getString("phase"))
            val game = ForgeGame(days = j.getInt("days"), rng = rng, phase = phase, day = day,
                blanks = j.getInt("blanks"), tribute = j.money("tribute"), anger = j.getInt("anger"),
                grade = j.getInt("grade"), value = j.money("value"), charge = j.getInt("charge"), frenzyMs = j.getInt("frenzy"),
                dents = j.getInt("dents"), bonus = j.getInt("bonus"), strikes = j.getInt("strikes"), totalStrikes = j.getInt("total"),
                relics = inventory, shelf = shelf, best = j.money("best"), lifetime = j.money("lifetime"),
                last = if (phase == Phase.MATERIAL) "料架已就绪。请选择一块原料。" else j.getString("last"),
                dragonHp = j.getInt("hp"), shields = j.getInt("shields"), rune = j.getInt("rune"),
                endless = j.getBoolean("endless"), ore = j.getInt("ore"), tickets = j.ints("tickets", listOf(0,0,0)),
                lastTradeDay = j.optInt("lastTrade"), spotLane = j.optInt("spotLane",2).coerceIn(0,4),
                precisionHits = j.optInt("precisionHits"), bladePrecisionHits = j.optInt("bladePrecisionHits").coerceAtLeast(0),
                commissionPaidDay = j.optInt("commissionPaidDay").coerceIn(0,day),
                commissionsCompleted = j.optInt("commissionsCompleted").coerceAtLeast(0),
                commissionEarnings = j.money("commissionEarnings"),
                look = BladeLook(j.optString("lookSeed", rng.toString()).toLong()), hammerVariant = j.optInt("hammerVariant").coerceIn(0,8),
                method = ForgeMethod.entries.firstOrNull { it.name == j.optString("method") } ?: ForgeMethod.CLASSIC,
                temper = j.temper(), ward = j.optBoolean("ward") && j.temper() == Temper.TIDE,
                chain = j.optInt("chain"), longestChain = j.optInt("longestChain"), eyesOnSteel = j.optInt("eyesOnSteel"),
                frenzyCount = j.optInt("frenzyCount"), frenzyPrecision = j.optInt("frenzyPrecision"),
                express = j.optBoolean("express"), rushOrders = j.optInt("rushOrders"),
                clearDays = j.optInt("clearDays"), lastRefreshDay = j.optInt("lastRefresh"),
                echoRune = j.optInt("echoRune", -1).coerceIn(-1, 2), sealChain = j.optInt("sealChain").coerceIn(0, 2),
                studies = j.studyLevels())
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
                    put("madeOn", sword.forgedDay)
                    put("marks", sword.makerMarks)
                    put("temper", sword.temper.name)
                    put("pinned", sword.favorite)
                }) }
            })
        }.toString()

        internal fun decodeAccount(text: String): ForgeAccount {
            val j = JSONObject(protectLegacyAmounts(text)); require(j.getInt("version") == 1)
            val swords = j.optJSONArray("collection") ?: JSONArray()
            val collection = List(swords.length()) { i ->
                val sword = swords.getJSONObject(i)
                CollectedSword(sword.getString("id"),sword.getString("name"),sword.getInt("grade"),
                    sword.money("value"),sword.getInt("ore"),BladeLook(sword.getString("seed").toLong()),
                    sword.optInt("madeOn"), sword.optInt("marks"), sword.temper(), sword.optBoolean("pinned"))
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
            val source = j.optInt("sourceSlot",-1).takeIf { it in 0..2 }
            var budget = if (source == null) 0 else 5
            val selected = counts(j,"selected").map { n -> minOf(n,budget).also { budget -= it } }
            val badges = j.optJSONArray("achievements") ?: JSONArray()
            val names = (0 until badges.length()).map { badges.optString(it) }.toSet()
            return ForgeAccount(j.money("coins"),j.money("record"),collection,owned,equipped,defaults.relicPool,selected,
                j.optString("display","").takeIf { id -> collection.any { it.id == id } },source,
                ForgeAchievement.entries.filterTo(mutableSetOf()) { it.name in names },
                Guild(j.optInt("stamps").coerceAtLeast(0), j.optInt("earned").coerceAtLeast(0), j.studyLevels()))
        }
    }
}
