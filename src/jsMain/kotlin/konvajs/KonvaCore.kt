@file:JsModule("konva/lib/Core")
@file:JsNonModule

package konvajs

// Importing Core runs _CoreInternals, which attaches Konva.DD; the per-class
// imports (konva/lib/Stage, ...) do not, and Stage pointer handlers need it.
external object Konva {
    val DD: dynamic
}
