package com.pondledger.mr

import org.junit.Assert.*
import org.junit.Test

class SwordSealsTest {
    @Test fun everyRecipeHasItsOwnNameAndFinishWithoutReplacingTheOriginal() {
        val look = BladeLook(453L, glaze = 0, form = 43, print = 2, inset = 441)
        val original = CollectedSword("trial:6", "佩剑", 4, 123.toBigInteger(), 1, look, favorite = true)
        assertSame(look, original.showLook)
        val colors = mutableSetOf<ForgeAppearance>()
        val names = mutableSetOf<String>()
        for (code in 0..26) {
            val sword = original.copy(seals = original.seals.record(code, 10))
            val first = SwordSeals.preview(look, code, 1)
            val second = SwordSeals.preview(first, code, 2)
            val final = sword.showLook
            assertEquals(look.appearance.copy(body = SwordSeals.color(code / 9, 0),
                secondary = final.appearance.secondary), first.appearance)
            assertEquals(first.appearance.copy(trim = SwordSeals.color(code / 3 % 3, 1)), second.appearance)
            assertEquals(second.appearance.copy(glow = SwordSeals.color(code % 3, 2)), final.appearance)
            assertTrue(names.add(SwordSeals.title(code)))
            assertTrue(colors.add(final.appearance))
            assertTrue(final.styleName.contains(SwordSeals.title(code)))
            assertEquals(look.inset, final.inset)
            assertEquals(look, SwordSeals.preview(final, -1))
            assertEquals(look, SwordSeals.preview(final, code, 0))
            assertEquals(original, sword.copy(seals = SwordSeals()))
        }
    }

    @Test fun unlocksAndBestsSurviveOriginalColorAndChangingTheActiveFinish() {
        val empty = SwordSeals()
        assertSame(empty, empty.wear(1))
        assertSame(empty, empty.record(27, 9))
        assertSame(empty, empty.record(0, 13))
        var all = empty
        for (i in 0..26) all = all.record(i, i % 13)
        assertEquals(27, all.count)
        assertEquals(26, all.active)
        val restored = SwordSeals.decode(all.wear(-1).encode())
        assertEquals(-1, restored.active)
        for (i in 0..26) assertEquals(i % 13, restored.best(i))
        assertEquals(all, restored.wear(26))
        val oldBest = restored.record(12, 6)
        assertEquals(12, oldBest.active)
        assertEquals(12, oldBest.best(12))
        assertEquals(11, oldBest.record(0, 11).best(0))
        assertEquals(0, empty.count)
    }

    @Test fun legacyAndMalformedRecordsFallBackWithoutShiftingOtherMarks() {
        val encoded = SwordSeals().record(0, 6).record(26, 12).encode()
        assertEquals("q6" + "-".repeat(25) + "c", encoded)
        for (raw in listOf(null, "", "bad", encoded.dropLast(1), encoded + "-")) {
            assertEquals(SwordSeals(), SwordSeals.decode(raw))
        }
        val damaged = SwordSeals.decode(encoded.dropLast(1) + "?")
        assertEquals(-1, damaged.active)
        assertEquals(1, damaged.count)
        assertEquals(6, damaged.best(0))
        assertEquals(-1, damaged.best(26))
        val locked = SwordSeals.decode("a" + encoded.drop(1))
        assertEquals(-1, locked.active)
        assertEquals(12, locked.best(26))
    }
}
