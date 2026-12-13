package reflog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReflogTest {
    @Test
    fun recordPutsNewestEntryFirst() {
        var log = emptyList<ReflogEntry>()
        log = Reflog.record(log, "m1", ReflogMessages.initialCommit("m1"))
        log = Reflog.record(log, "m2", ReflogMessages.commit("m2"))
        assertEquals(listOf("m2", "m1"), log.map { it.commitId })
    }

    @Test
    fun linesAreNumberedFromHeadZero() {
        val log = listOf(ReflogEntry("m2", "commit: m2"), ReflogEntry("m1", "commit (initial): m1"))
        assertEquals(
            listOf("HEAD@{0}  m2  commit: m2", "HEAD@{1}  m1  commit (initial): m1"),
            log.mapIndexed { i, e -> Reflog.line(i, e) }
        )
    }

    @Test
    fun commitIdOfResolvesAnEntryOrNull() {
        val log = listOf(ReflogEntry("m2", "x"), ReflogEntry("m1", "y"))
        assertEquals("m1", Reflog.commitIdOf(log, 1))
        assertNull(Reflog.commitIdOf(log, 2))
        assertNull(Reflog.commitIdOf(log, -1))
    }

    @Test
    fun referencedCommitIdsCollectsEveryEntryTarget() {
        val log = listOf(ReflogEntry("m2", "a"), ReflogEntry("m1", "b"), ReflogEntry("m2", "c"))
        assertEquals(setOf("m1", "m2"), Reflog.referencedCommitIds(log))
    }

    @Test
    fun messagesFollowGitWording() {
        assertEquals("commit (amend): m2*", ReflogMessages.amend("m2*"))
        assertEquals("commit (merge): mf3", ReflogMessages.mergeCommit("mf3"))
        assertEquals("checkout: moving from main to f", ReflogMessages.checkout("main", "f"))
        assertEquals("reset: moving to m1", ReflogMessages.reset("m1"))
        assertEquals("merge f: Fast-forward", ReflogMessages.mergeFastForward("merge", "f"))
        assertEquals("merge f: Merge made", ReflogMessages.mergeMade("merge", "f", squash = false))
        assertEquals("merge f: Merge made (squash)", ReflogMessages.mergeMade("merge", "f", squash = true))
        assertEquals("pull: Fast-forward", ReflogMessages.mergeFastForward("pull", "origin/main"))
        assertEquals("pull: Merge made", ReflogMessages.mergeMade("pull", "origin/main", squash = false))
        assertEquals("rebase (pick): m2*", ReflogMessages.rebasePick("rebase", "m2*"))
        assertEquals("rebase -i (finish): returning to refs/heads/main", ReflogMessages.rebaseFinish("rebase -i", "main"))
        assertEquals("pull --rebase (abort): returning to refs/heads/main", ReflogMessages.rebaseAbort("pull --rebase", "main"))
        assertEquals("rebase (abort): returning to m1", ReflogMessages.rebaseAbort("rebase", null, "m1"))
        assertEquals("cherry-pick: m3", ReflogMessages.cherryPick("m3"))
        assertEquals("revert: m3", ReflogMessages.revert("m3"))
        assertEquals("clone: from origin-repo", ReflogMessages.clone("origin-repo"))
    }

    @Test
    fun resetToEntryIsSpelledWithTheEntryLabel() {
        assertEquals("reset: moving to HEAD@{2}", ReflogMessages.reset(Reflog.label(2)))
    }

    @Test
    fun expireKeepsOnlyTheNewestEntry() {
        val log = listOf(ReflogEntry("m2", "commit: m2"), ReflogEntry("m1", "commit (initial): m1"))
        assertEquals(listOf(ReflogEntry("m2", "commit: m2")), Reflog.expire(log, "m2"))
    }

    @Test
    fun expireWritesFreshEntryWhenNewestDoesNotNameHead() {
        val log = listOf(ReflogEntry("m2", "commit: m2"), ReflogEntry("m1", "commit (initial): m1"))
        val result = Reflog.expire(log, "m3")
        assertEquals(1, result.size)
        assertEquals("m3", result.single().commitId)
        assertEquals(setOf("m3"), Reflog.referencedCommitIds(result))
    }

    @Test
    fun expireOnEmptyReflogWritesOneEntryForHead() {
        assertEquals(listOf("m1"), Reflog.expire(emptyList(), "m1").map { it.commitId })
    }

    @Test
    fun reachableFollowsParentsAndMergeParents() {
        val parents = mapOf("c" to listOf("b", "x"), "b" to listOf("a"), "x" to emptyList(), "a" to emptyList(), "d" to listOf("a"))
        assertEquals(setOf("c", "b", "x", "a"), Reflog.reachableFrom(parents, listOf("c")))
        assertEquals(setOf("d", "a"), Reflog.reachableFrom(parents, listOf("d", "missing")).minus("missing"))
    }

    @Test
    fun gcHintNamesKeptCommits() {
        assertEquals(null, GcHint.message(emptyList()))
        assertEquals(
            "Garbage collection kept 1 lost commit (z7) because the reflog still refers to it. Click \"Expire reflog\" first to let garbage collection remove it.",
            GcHint.message(listOf("z7"))
        )
        val two = GcHint.message(listOf("a1", "b2"))!!
        assertTrue(two.contains("2 lost commits (a1, b2)") && two.contains("refers to them"))
        val many = GcHint.message((1..10).map { "c$it" })!!
        assertTrue(many.contains("10 lost commits (c1, c2, c3, c4, c5, c6, c7, c8, ... (+2 more))"))
    }
}
