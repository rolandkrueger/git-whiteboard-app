package components

import config.GitGraphConfiguration
import konvajs.Circle
import konvajs.CircleConfig
import konvajs.Layer
import konvajs.Text
import konvajs.TextConfig

class CommitCircle(
    id: String,
    private val centerPosition: Point,
    private val commitColor: String,
    conflicting: Boolean = false
) : Renderable {

    var isLostInReflog: Boolean = false
        set(value) {
            field = value
            applyLook()
        }

    private var circle: Circle = createCircle()

    private var idLabel: CommitIdLabel = CommitIdLabel(id, centerPosition, idTextColor())

    private fun fillColor() = if (isLostInReflog) CanvasStyle.active.lostFill else CanvasStyle.active.commitFillFor(commitColor)
    private fun idTextColor() = CanvasStyle.active.commitIdTextFor(fillColor())

    private fun applyLook() {
        val style = CanvasStyle.active
        circle.stroke(if (isLostInReflog) style.lostStroke else style.commitStroke)
        circle.fill(fillColor())
        circle.dash(if (isLostInReflog) style.lostDash?.toTypedArray<Number>() ?: emptyArray() else emptyArray())
        idLabel.setTextColor(idTextColor())
        // Fade the conflict badge together with a lost commit.
        badge?.fill(if (isLostInReflog) style.lostFill else style.conflictBadgeFill)
    }

    /** Warning badge for a conflicting change (ADR 0006); null for unmarked commits. */
    private val badge: Circle? = if (conflicting) createBadge() else null
    private val badgeMark: Text? = if (conflicting) createBadgeMark() else null

    private fun badgeCenter() = Point(
        centerPosition.x + GitGraphConfiguration.commitRadius * 4 / 5,
        centerPosition.y - GitGraphConfiguration.commitRadius * 4 / 5
    )

    private fun createBadge(): Circle {
        val c = badgeCenter()
        return Circle(
            jso<CircleConfig> {
                x = c.x
                y = c.y
                radius = 10
                fill = CanvasStyle.active.conflictBadgeFill
                stroke = CanvasStyle.active.conflictBadgeBorder
                strokeWidth = CanvasStyle.active.commitBadgeStrokeWidth
                listening = false
            }
        )
    }

    private fun createBadgeMark(): Text {
        val c = badgeCenter()
        return Text(
            jso<TextConfig> {
                x = c.x - 10
                y = c.y - 8
                width = 20
                align = "center"
                text = "!"
                fontSize = CanvasStyle.active.commitBadgeFontSize
                fontStyle = "bold"
                fontFamily = "Arial"
                fill = CanvasStyle.active.conflictBadgeMark
                listening = false
            }
        )
    }

    private fun createCircle(): Circle {
        val r = GitGraphConfiguration.commitRadius
        return Circle(
            jso<CircleConfig> {
                // Konva circles are centered at x,y by default; use offsetX/offsetY to center
                x = centerPosition.x + r
                y = centerPosition.y + r
                offsetX = r
                offsetY = r
                radius = r
                fill = fillColor()
                stroke = if (isLostInReflog) CanvasStyle.active.lostStroke else CanvasStyle.active.commitStroke
                strokeWidth = CanvasStyle.active.commitStrokeWidth
                listening = true
            }
        )
    }

    override fun render(layer: Layer) {
        layer.add(circle.asDynamic())
        idLabel.render(layer)
        badge?.let { layer.add(it.asDynamic()) }
        badgeMark?.let { layer.add(it.asDynamic()) }
    }

    fun onDoubleClick(handler: () -> Unit) {
        circle.on("dblclick") { handler() }
        idLabel.onDoubleClick(handler)
    }

    /** Detaches the shapes but keeps them reusable, so a hidden lost commit can be shown again. */
    fun detach() {
        circle.remove()
        idLabel.detach()
        badge?.remove()
        badgeMark?.remove()
    }

    override fun removeFrom(layer: Layer) {
        circle.destroy()
        idLabel.removeFrom(layer)
        badge?.destroy()
        badgeMark?.destroy()
    }

    fun center() = centerPosition
    fun getUpperDockPoint() = Point(centerPosition.x, centerPosition.y - GitGraphConfiguration.commitRadius)
    fun getLowerDockPoint() = Point(centerPosition.x, centerPosition.y + GitGraphConfiguration.commitRadius)
    fun getRightDockPoint() = Point(centerPosition.x + GitGraphConfiguration.commitRadius, centerPosition.y)
    fun getLeftDockPoint() = Point(centerPosition.x - GitGraphConfiguration.commitRadius, centerPosition.y)
}

// Helper to create a JS object from a lambda without depending on kotlin-stdlib-js directly
@Suppress("UNCHECKED_CAST")
internal fun <T : Any> jso(block: T.() -> Unit): T {
    val result = js("{}") as T
    result.block()
    return result
}
