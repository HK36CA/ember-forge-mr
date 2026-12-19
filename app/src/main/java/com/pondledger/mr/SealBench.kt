package com.pondledger.mr

/**
 * A draft lives only while the selected sword is on the bench. The live contract
 * and the saved collection are never used as scratch space for previews.
 */
internal data class SealBench(
    val run: SealRun? = null,
    val paused: Boolean = false,
    private val revision: Int = 0
) {
    // Dojo owns positive ids, tracker fitting uses -690. A fresh id also makes
    // ForgeTracking discard the preceding grip sweep, including on resume.
    val boardId get() = -20_000_000 - revision
    val playing get() = run?.step == SealStep.PLAY && !paused
    val round get() = if (playing) boardId else 0

    private fun transition(to: SealRun?, pause: Boolean = false) =
        SealBench(to, pause, (revision + 1) % 1_000_000)

    fun start(sword: CollectedSword) = transition(SealRun(sword.id))
    fun close() = transition(null)
    fun pause() = if (playing) transition(run, true) else this
    fun resume() = if (paused) transition(run) else this

    fun choose(ink: SealInk): SealBench {
        val draft = run ?: return this
        if (draft.step != SealStep.CHOOSE || paused) return this
        return transition(draft.choose(ink))
    }

    fun retry(): SealBench {
        val draft = run ?: return this
        if (draft.step == SealStep.CHOOSE) return this
        return transition(draft.retry())
    }

    fun accept(id: Int, mark: DojoMark): SealBench {
        val draft = run ?: return this
        if (!playing || id != round) return this
        val next = draft.mark(mark)
        return when {
            next === draft -> this
            next.step != draft.step -> transition(next)
            else -> copy(run = next)
        }
    }

    fun sword(account: ForgeAccount): CollectedSword? {
        val id = run?.swordId ?: return null
        return account.collection.firstOrNull { it.id == id }
    }

    fun preview(sword: CollectedSword): BladeLook {
        val draft = run?.takeIf { it.swordId == sword.id } ?: return sword.showLook
        if (draft.inks.isEmpty()) return sword.showLook
        val master = draft.step == SealStep.FINISH &&
            (draft.total == 12 || sword.seals.best(draft.code) == 12)
        return SwordSeals.preview(sword.look, draft.code, draft.inks.size, master)
    }

    fun sign(account: ForgeAccount): ForgeAccount {
        val draft = run?.takeIf { it.step == SealStep.FINISH } ?: return account
        return replace(account) { it.record(draft.code, draft.total) }
    }

    fun equip(account: ForgeAccount, code: Int): ForgeAccount {
        val draft = run ?: return account
        if (draft.step != SealStep.CHOOSE || draft.inks.isNotEmpty()) return account
        return replace(account) { it.wear(code) }
    }

    private inline fun replace(account: ForgeAccount, change: (SwordSeals) -> SwordSeals): ForgeAccount {
        val sword = sword(account) ?: return account
        val seals = change(sword.seals)
        if (seals == sword.seals) return account
        return account.copy(
            collection = account.collection.map { if (it === sword) it.copy(seals = seals) else it },
            displaySwordId = sword.id
        )
    }
}
