import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Enforces ADR-0013: every Font Awesome icon used in the UI is registered in ui/Assets.kt. */
class IconRegistrationTest {
    /** An icon use such as `fas fa-plus`; [style] is `fas`, `far`, `fab` or null when no style class precedes it. */
    data class IconUse(val style: String?, val identifier: String)

    /** Identifiers registered in Assets.kt, split by the icon pack they are imported from. */
    data class Registered(val solid: Set<String>, val regular: Set<String>)

    companion object {
        private val modifiers = setOf(
            "fw", "lg", "xs", "sm", "2x", "3x", "4x", "5x", "6x", "7x", "8x", "9x", "10x",
            "ul", "li", "spin", "pulse", "border", "inverse", "stack", "layers", "pull-left", "pull-right",
        )
        private val useRegex = Regex("""(?:\b(fa[rsb])\s+)?\bfa-([a-z0-9]+(?:-[a-z0-9]+)*)""")
        private val identifierRegex = Regex("""\bfa[A-Z]\w*""")

        fun camel(kebab: String) = "fa" + kebab.split('-').joinToString("") { it.replaceFirstChar(Char::uppercase) }

        fun usesIn(text: String): Set<IconUse> = useRegex.findAll(text)
            .filter { it.groupValues[2] !in modifiers }
            .map { IconUse(it.groupValues[1].ifEmpty { null }, camel(it.groupValues[2])) }
            .toSet()

        fun registeredIn(assets: String): Registered {
            val (regularLines, solidLines) = assets.lines().partition { "free-regular-svg-icons" in it }
            fun ids(lines: List<String>) = lines.flatMap { identifierRegex.findAll(it).map { m -> m.value }.toList() }.toSet()
            return Registered(ids(solidLines), ids(regularLines))
        }

        /** Uses that have no whole-identifier registration in the pack their style class selects. */
        fun unregisteredIcons(used: Set<IconUse>, registered: Registered): Set<IconUse> = used.filter {
            when (it.style) {
                "far" -> it.identifier !in registered.regular
                "fas" -> it.identifier !in registered.solid
                else -> it.identifier !in registered.solid && it.identifier !in registered.regular
            }
        }.toSet()
    }

    private val assetsText = """
        private val solidIcons = listOf(
            js("require('@fortawesome/free-solid-svg-icons/faCodeBranch')").faCodeBranch,
            js("require('@fortawesome/free-solid-svg-icons/faPlusCircle')").faPlusCircle,
            js("require('@fortawesome/free-solid-svg-icons/faStar')").faStar,
        )
        library.add(js("require('@fortawesome/free-regular-svg-icons/faHandLizard')").faHandLizard)
    """.trimIndent()

    @Test
    fun `icon whose name is a prefix of a registered icon is reported as unregistered`() {
        val used = usesIn("""<i class="fas fa-code"></i><i class="fas fa-plus"></i>""")

        val missing = unregisteredIcons(used, registeredIn(assetsText))

        assertEquals(setOf(IconUse("fas", "faCode"), IconUse("fas", "faPlus")), missing)
    }

    @Test
    fun `icon registered under its full identifier is accepted`() {
        val used = usesIn("""<i class="fas fa-code-branch fa-2x"></i><i class="far fa-hand-lizard"></i>""")

        assertTrue(unregisteredIcons(used, registeredIn(assetsText)).isEmpty())
    }

    @Test
    fun `regular style use of an icon registered only as solid is reported`() {
        val used = usesIn("""<i class="far fa-star"></i>""")

        assertEquals(setOf(IconUse("far", "faStar")), unregisteredIcons(used, registeredIn(assetsText)))
    }

    @Test
    fun `size and layout modifiers are not treated as icons`() {
        assertTrue(usesIn("""<i class="fas fa-lg fa-fw fa-2x"></i>""").isEmpty())
    }

    @Test
    fun everyUsedIconIsRegisteredInAssets() {
        val assets = File("src/jsMain/kotlin/ui/Assets.kt").also { check(it.isFile) { "Assets.kt missing" } }.readText()
        val sources = File("src/jsMain/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() +
            File("src/commonMain/resources/index.html").also { check(it.isFile) { "index.html missing" } }
        val used = sources.flatMap { usesIn(it.readText()) }.toSet()
        assertTrue(used.isNotEmpty(), "no icons found; the scan is broken")

        val missing = unregisteredIcons(used, registeredIn(assets))

        assertTrue(missing.isEmpty(), "Icons used but not registered in ui/Assets.kt: $missing")
    }
}
