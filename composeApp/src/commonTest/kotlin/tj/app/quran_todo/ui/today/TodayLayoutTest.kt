package tj.app.quran_todo.ui.today

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodayLayoutTest {
    private val c = TodayCardId.CONTINUE
    private val k = TodayCardId.KHATM
    private val f = TodayCardId.MEANING_FEED
    private val d = TodayCardId.DAY_AYAH
    private val l = TodayCardId.LESSON
    private val p = TodayCardId.PLAN
    private val r = TodayCardId.REVIEW
    private val g = TodayCardId.PROGRESS
    private val n = TodayCardId.NOTES

    @Test
    fun theCardsBelongToGoals() {
        assertNull(c.goal)
        assertNull(n.goal)
        assertEquals(Goal.READ, k.goal)
        assertEquals(Goal.MEANING, f.goal)
        assertNull(d.goal)
        assertEquals(listOf(Goal.MEMORIZE), listOf(l, p, r, g).map { it.goal }.distinct())
        assertEquals(TodayCardId.entries.size, TodayCardId.entries.map { it.key }.toSet().size)
    }

    @Test
    fun defaultsPerGoalSet() {
        assertEquals(listOf(c, d), TodayLayout.default(setOf(Goal.READ, Goal.MEANING)))
        assertEquals(listOf(c, d), TodayLayout.default(setOf(Goal.READ)))
        assertEquals(listOf(c, d), TodayLayout.default(setOf(Goal.MEANING)))
        assertEquals(listOf(l, c, d), TodayLayout.default(setOf(Goal.MEMORIZE)))
        assertEquals(listOf(l, c, d), TodayLayout.default(Goal.entries.toSet()))
        assertEquals(listOf(c, d), TodayLayout.default(emptySet()))
    }

    @Test
    fun theOldDefaultIsNotEditedAndGivesTheNewOne() {
        val all = Goal.entries.toSet()
        assertEquals(listOf(l, c, p, k, f, d, r, g), TodayLayout.legacyDefault(all))
        for (goals in listOf(all, setOf(Goal.MEMORIZE), setOf(Goal.READ, Goal.MEANING), setOf(Goal.READ), emptySet())) {
            val old = TodayLayout.legacyDefault(goals)
            assertTrue(TodayLayout.isLegacyDefault(old, goals), "$goals")
            assertEquals(TodayLayout.default(goals), TodayLayout.visible(old, goals), "$goals")
        }
        // The full old list stored while a goal is off: what the goals allow of it is the old default of those goals.
        assertEquals(TodayLayout.default(setOf(Goal.READ)), TodayLayout.visible(TodayLayout.legacyDefault(all), setOf(Goal.READ)))
    }

    @Test
    fun aListThePersonEditedStays() {
        val goals = setOf(Goal.MEMORIZE)
        // one card removed
        assertEquals(listOf(l, c, p, g), TodayLayout.visible(listOf(l, c, p, g), goals))
        // reordered
        assertEquals(listOf(c, l, p, r, g), TodayLayout.visible(listOf(c, l, p, r, g), goals))
        // a card added to the old default
        assertEquals(listOf(l, c, p, r, g, n), TodayLayout.visible(listOf(l, c, p, r, g, n), goals))
        // the new default stored as the person's own stays as it is
        assertEquals(listOf(l, c), TodayLayout.visible(listOf(l, c), goals))
    }

    @Test
    fun visibleFiltersTheCardsOfDisabledGoals() {
        val stored = listOf(l, c, k, p, f)
        assertEquals(listOf(c, k, f), TodayLayout.visible(stored, setOf(Goal.READ, Goal.MEANING)))
        assertEquals(listOf(l, c, p), TodayLayout.visible(stored, setOf(Goal.MEMORIZE)))
        assertEquals(TodayLayout.default(setOf(Goal.READ)), TodayLayout.visible(null, setOf(Goal.READ)))
        assertEquals(listOf(c), TodayLayout.visible(listOf(c, c), setOf(Goal.READ)))
    }

    @Test
    fun enablingAGoalInsertsItsMissingCardsAtTheirPlaces() {
        // the person removed the lesson card and re-enabled the goal later
        assertEquals(listOf(l, c, d), TodayLayout.enable(listOf(c, d), Goal.MEMORIZE))
        // the ayah of the day belongs to no goal: switching Understand on does not bring it back
        assertEquals(listOf(c), TodayLayout.enable(listOf(c), Goal.MEANING))
        // a goal whose cards are all there changes nothing
        assertEquals(listOf(c, k, f, d), TodayLayout.enable(listOf(c, k, f, d), Goal.READ))
        // the cards that are only in the "+" sheet do not come back by themselves
        assertEquals(listOf(c), TodayLayout.enable(listOf(c), Goal.READ))
    }

    @Test
    fun enableFindsTheKeptCardsOfADisabledGoal() {
        val stored = listOf(l, c, p, k)
        val onlyRead = TodayLayout.visible(stored, setOf(Goal.READ))
        assertEquals(listOf(c, k), onlyRead)
        val kept = TodayLayout.commit(stored, onlyRead, setOf(Goal.READ))
        assertEquals(listOf(l, c, p, k), kept)
        // a reorder of the visible cards leaves the hidden ones where they were
        assertEquals(listOf(l, k, p, c), TodayLayout.commit(stored, listOf(k, c), setOf(Goal.READ)))
        // switching the goal on finds them
        assertEquals(listOf(l, c, p, k), TodayLayout.visible(TodayLayout.enable(kept, Goal.MEMORIZE), setOf(Goal.READ, Goal.MEMORIZE)))
    }

    @Test
    fun removeAndAdd() {
        assertEquals(listOf(c, f), TodayLayout.remove(listOf(c, k, f), k))
        assertEquals(listOf(c, k), TodayLayout.add(listOf(c), k))
        assertEquals(listOf(c, k), TodayLayout.add(listOf(c, k), k))
    }

    @Test
    fun movesStayInsideTheList() {
        val list = listOf(c, k, f, d)
        assertEquals(listOf(k, f, c, d), TodayLayout.move(list, 0, 2))
        assertEquals(listOf(d, c, k, f), TodayLayout.move(list, 3, 0))
        assertEquals(list, TodayLayout.move(list, 1, 1))
        assertEquals(listOf(k, f, d, c), TodayLayout.move(list, 0, 99))
        assertEquals(list, TodayLayout.move(list, 7, 0))
        assertEquals(emptyList(), TodayLayout.move(emptyList(), 0, 1))
    }

    @Test
    fun upDownAndFirst() {
        val list = listOf(c, k, f)
        assertEquals(listOf(k, c, f), TodayLayout.moveUp(list, k))
        assertEquals(list, TodayLayout.moveUp(list, c))
        assertEquals(listOf(c, f, k), TodayLayout.moveDown(list, k))
        assertEquals(list, TodayLayout.moveDown(list, f))
        assertEquals(listOf(f, c, k), TodayLayout.moveFirst(list, f))
        assertEquals(list, TodayLayout.moveFirst(list, c))
        assertEquals(list, TodayLayout.moveFirst(list, d))
    }

    @Test
    fun addableAreGroupedByEnabledGoal() {
        val groups = TodayLayout.addable(listOf(c), setOf(Goal.READ, Goal.MEANING))
        assertEquals(listOf<Goal?>(null, Goal.READ, Goal.MEANING), groups.map { it.goal })
        // Phase 4: the card "Listen" is offered to everyone, and only here
        assertEquals(listOf(d, n, TodayCardId.LISTEN), groups[0].cards)
        assertEquals(listOf(k), groups[1].cards)
        assertEquals(listOf(f), groups[2].cards)
        // nothing of a disabled goal is offered, and a group without cards is left out
        val none = TodayLayout.addable(TodayLayout.default(setOf(Goal.READ)) + n, setOf(Goal.READ))
        assertEquals(listOf(AddableGroup(null, listOf(TodayCardId.LISTEN)), AddableGroup(Goal.READ, listOf(k))), none)
        // the cards that left the default are still offered
        val memorize = TodayLayout.addable(TodayLayout.default(setOf(Goal.MEMORIZE)), setOf(Goal.MEMORIZE))
        assertEquals(listOf(p, r, g, TodayCardId.MY_SURAHS), memorize.first { it.goal == Goal.MEMORIZE }.cards)
    }

    @Test
    fun decodeDropsUnknownKeysAndKeepsTheOrder() {
        assertEquals(listOf(k, c), TodayLayout.decode("khatm,nonsense,continue,khatm"))
        assertNull(TodayLayout.decode(null))
        assertEquals(emptyList(), TodayLayout.decode(""))
        assertEquals("continue,khatm", TodayLayout.encode(listOf(c, k, c)))
    }

    @Test
    fun theNewCardsOfPhase4AreOnlyInThePlusSheetNeverInTheDefault() {
        val mySurahs = TodayCardId.MY_SURAHS
        val listen = TodayCardId.LISTEN
        assertEquals(Goal.MEMORIZE, mySurahs.goal)
        assertNull(listen.goal)
        assertEquals("my_surahs", mySurahs.key)
        assertEquals("listen", listen.key)
        // Not in the default screen of any combination of goals, so the layout of an existing person does not change.
        val combinations = listOf(
            emptySet(), setOf(Goal.READ), setOf(Goal.MEANING), setOf(Goal.MEMORIZE), setOf(Goal.READ, Goal.MEANING),
            setOf(Goal.READ, Goal.MEMORIZE), setOf(Goal.MEANING, Goal.MEMORIZE), Goal.entries.toSet(),
        )
        for (goals in combinations) {
            val default = TodayLayout.default(goals)
            assertTrue(mySurahs !in default && listen !in default, "$goals")
            // The stored list of an existing person shows exactly what it showed.
            assertEquals(default, TodayLayout.visible(null, goals))
        }
        // Offered by the "+" sheet: the listen card to anyone, "My surahs" with the goal Memorize.
        val offered = TodayLayout.addable(TodayLayout.default(Goal.entries.toSet()), Goal.entries.toSet())
        assertTrue(listen in offered.first { it.goal == null }.cards)
        assertTrue(mySurahs in offered.first { it.goal == Goal.MEMORIZE }.cards)
        assertTrue(mySurahs !in TodayLayout.addable(TodayLayout.default(setOf(Goal.READ)), setOf(Goal.READ)).flatMap { it.cards })
        // Switching the goal on does not bring the new cards in by itself.
        val enabled = TodayLayout.enable(listOf(TodayCardId.CONTINUE), Goal.MEMORIZE)
        assertTrue(mySurahs !in enabled && listen !in enabled)
        // They can be added and stored like any card.
        val added = TodayLayout.add(TodayLayout.default(setOf(Goal.MEMORIZE)), mySurahs)
        assertEquals(mySurahs, added.last())
        assertEquals(added, TodayLayout.decode(TodayLayout.encode(added)))
    }

    @Test
    fun aRemovedCardComesBackToItsPlace() {
        val shown = listOf(c, k, f, d)
        val without = TodayLayout.remove(shown, k)
        assertEquals(shown, TodayLayout.insert(without, k, 1))
        assertEquals(listOf(k, c, f, d), TodayLayout.insert(without, k, -3))
        assertEquals(listOf(c, f, d, k), TodayLayout.insert(without, k, 99))
        // A card that is there already is not doubled.
        assertEquals(shown, TodayLayout.insert(shown, k, 0))
        // Through the stored list (the order of the goals' own cards is kept).
        val goals = setOf(Goal.READ, Goal.MEANING)
        assertEquals(shown, TodayLayout.commit(without, TodayLayout.insert(TodayLayout.visible(without, goals), k, 1), goals))
    }
}
