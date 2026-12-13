package refs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DefaultBranchTest {
    @Test
    fun storedDefaultWinsWhenItExists() {
        assertEquals("dev", DefaultBranch.resolve("dev", listOf("dev", "main"), "main"))
    }

    @Test
    fun missingFieldFallsBackToMain() {
        assertEquals("main", DefaultBranch.resolve(null, listOf("feature", "main"), "feature"))
    }

    @Test
    fun withoutMainFallsBackToCheckedOutThenFirst() {
        assertEquals("feature", DefaultBranch.resolve(null, listOf("a", "feature"), "feature"))
        assertEquals("a", DefaultBranch.resolve(null, listOf("a", "feature"), null))
        assertNull(DefaultBranch.resolve(null, emptyList(), null))
    }

    @Test
    fun staleStoredNameFallsBack() {
        assertEquals("main", DefaultBranch.resolve("gone", listOf("main"), null))
    }

    @Test
    fun deleteGuardRefusesOnlyTheDefault() {
        assertNotNull(DefaultBranch.deleteProblem("main", "main"))
        assertNull(DefaultBranch.deleteProblem("feature", "main"))
    }
}
