package components

import config.GitGraphConfiguration
import graph.Commit
import konvajs.Layer
import konvajs.Rect
import konvajs.RectConfig
import konvajs.Text
import konvajs.TextConfig
import style.LabelLook
import style.activeLabelText

abstract class CommitLabel protected constructor(
    private val text: String,
    private val look: LabelLook,
    var position: Point,
    private val labelOpacity: Double = 1.0
) : Renderable {

    private var labelWidth: Int = calcLabelWidth(text, CanvasStyle.active.labelCharWidth)

    private var rectangle: Rect = createRect(position, labelWidth, look, labelOpacity)
    private var textObject: Text = createText(text, position, look)
    private var line = LabelConnector(Point(0, 0), Point(0, 0))
    private var lineRendered = false

    override fun render(layer: Layer) {
        layer.add(rectangle.asDynamic())
        layer.add(textObject.asDynamic())
    }

    private fun setPosition(position: Point) {
        this.position = position
        rectangle.x(position.x.toDouble())
        rectangle.y(position.y.toDouble())
        textObject.x((position.x + 5).toDouble())
        textObject.y((position.y + 2).toDouble())
    }

    var isActive: Boolean = false
        set(value) {
            val displayText = if (value) activeLabelText(text, CanvasStyle.active.activeLabelMarker) else text
            textObject.fontStyle(if (value || look.bold) "bold" else "normal")
            textObject.text(displayText)
            labelWidth = calcLabelWidth(displayText, CanvasStyle.active.labelCharWidth)
            rectangle.width(labelWidth.toDouble())
            field = value
        }

    /** Greys the label out and makes it semi-transparent (or restores the normal look). */
    fun setMuted(muted: Boolean) {
        rectangle.fill(if (muted) CanvasStyle.active.mutedLabelFill else look.fill)
        textObject.fill(if (muted) CanvasStyle.active.mutedLabelText ?: look.text else look.text)
        rectangle.opacity(if (muted) MUTED_OPACITY else labelOpacity)
        textObject.opacity(if (muted) MUTED_OPACITY else 1.0)
    }

    fun attachToCommit(commit: Commit, layer: Layer) {
        setPosition(
            commit.commitCircle.getRightDockPoint()
                    + GitGraphConfiguration.labelOffset
                    + Point(0, (commit.branches.size - 1) * GitGraphConfiguration.labelYOffset)
        )
        setLinePosition(layer, getLeftDockPoint(), commit.commitCircle.getRightDockPoint())
    }

    fun attachToLabel(commitLabel: CommitLabel, layer: Layer) {
        setPosition(commitLabel.position + Point(commitLabel.labelWidth + 25, 0))
        setLinePosition(layer, getLeftDockPoint(), commitLabel.getRightDockPoint())
    }

    private fun setLinePosition(layer: Layer, start: Point, end: Point) {
        if (lineRendered) {
            line.removeFrom(layer)
        }
        line = LabelConnector(start, end)
        line.render(layer)
        lineRendered = true
    }

    fun onDoubleClick(handler: () -> Unit) {
        rectangle.on("dblclick") { handler() }
        textObject.on("dblclick") { handler() }
    }

    fun getLeftDockPoint(): Point = Point(position.x, position.y + GitGraphConfiguration.labelHeight / 2)
    fun getRightDockPoint(): Point = Point(position.x + labelWidth, position.y + GitGraphConfiguration.labelHeight / 2)

    override fun removeFrom(layer: Layer) {
        if (lineRendered) {
            line.removeFrom(layer)
            lineRendered = false
        }
        rectangle.destroy()
        textObject.destroy()
    }

    companion object {
        private const val MUTED_OPACITY = 0.5

        fun calcLabelWidth(text: String, charWidth: Int = 10) = text.length * charWidth + 10

        fun createRect(position: Point, width: Int, look: LabelLook, opacity: Double): Rect {
            return Rect(
                jso<RectConfig> {
                    x = position.x
                    y = position.y
                    this.width = width
                    height = GitGraphConfiguration.labelHeight
                    fill = look.fill
                    stroke = look.border
                    if (look.dashed) dash = arrayOf(6, 4)
                    strokeWidth = look.borderWidth
                    this.opacity = opacity
                    cornerRadius = look.cornerRadius
                    listening = true
                }
            )
        }

        fun createText(text: String, position: Point, look: LabelLook): Text {
            return Text(
                jso<TextConfig> {
                    x = position.x + 5
                    y = position.y + 2
                    this.text = text
                    fontSize = CanvasStyle.active.labelFontSize
                    if (look.bold) fontStyle = "bold"
                    fontFamily = "Courier New"
                    fill = look.text
                    listening = true
                }
            )
        }
    }
}

class HeadLabel(position: Point) : CommitLabel("HEAD", CanvasStyle.active.headLabel, position)

class TagLabel(tagName: String, position: Point) : CommitLabel(tagName, CanvasStyle.active.tagLabel, position)

class BranchLabel(branchName: String, position: Point) : CommitLabel(branchName, CanvasStyle.active.branchLabel, position)

/** Remote-tracking label: unfilled dashed pill (standard style: text and border share one dark red). */
class RemoteBranchLabel(text: String, position: Point) : CommitLabel(text, CanvasStyle.active.remoteLabel, position)
