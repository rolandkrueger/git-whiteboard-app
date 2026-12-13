package components

import style.HighContrast
import style.LabelKind
import style.LabelLook

/**
 * Every visual constant of the Konva canvas in one place (ADR-0012 view setting, not part of the graph model).
 * Components read [active] when they build their shapes; [switchTo] changes it and the app then re-renders all repos.
 */
data class CanvasStyle(
    val branchPalette: List<String>,
    val headColor: String,
    // Labels
    val branchLabel: LabelLook,
    val tagLabel: LabelLook,
    val headLabel: LabelLook,
    val remoteLabel: LabelLook,
    val labelFontSize: Int,
    /** Advance width per character used to size a label pill (Courier New at [labelFontSize]). */
    val labelCharWidth: Int,
    /** Leading marker of the checked-out branch label; null keeps the `*name*` form. */
    val activeLabelMarker: String?,
    val mutedLabelFill: String,
    /** Text colour of a muted label; null keeps the label's own text colour. */
    val mutedLabelText: String?,
    // Commits
    val commitStroke: String,
    val commitStrokeWidth: Int,
    val lostFill: String,
    val lostStroke: String,
    val lostDash: List<Int>?,
    /** Maps the colour stored with a branch to the fill actually drawn (identity in the standard style). */
    val commitFillFor: (String) -> String,
    /** Text colour of the commit ID for a given circle fill. */
    val commitIdTextFor: (String) -> String,
    val commitIdBold: Boolean,
    val commitIdBoxFill: String,
    val commitIdBoxBorder: String,
    val commitIdBoxOpacity: Double,
    val conflictBadgeFill: String,
    val conflictBadgeBorder: String,
    val conflictBadgeMark: String,
    // Edges and connectors
    val edgeColor: String,
    val edgeWidth: Int,
    val connectorColor: String,
    val connectorWidth: Double,
    // Rings
    val selectionRingColor: String,
    val selectionRingWidth: Int,
    val conflictRingColor: String,
    val conflictRingWidth: Int,
    val conflictRingDash: List<Int>?,
    // Repo region
    val regionActiveColor: String,
    val regionInactiveColor: String,
    val regionAlertColor: String,
    val regionNameInactive: String,
    val remoteTint: String,
    val remoteBadgeText: String,
    val originColor: String,
    val pendingBadgeFill: String,
    val pendingBadgeText: String,
    // Remaining stroke widths and font sizes
    val commitBadgeStrokeWidth: Int,
    val commitBadgeFontSize: Int,
    val commitIdBoxBorderWidth: Int,
    val regionBorderWidthActive: Int,
    val regionBorderWidthInactive: Int,
    val regionBorderWidthAlert: Int,
    val regionNameFontSize: Int,
    val remoteBadgeFontSize: Int,
    val originBadgeFontSize: Int,
    val pendingBadgeFontSize: Int,
    val originLineWidth: Int,
    val originLabelFontSize: Int
) {
    companion object {
        val Standard = CanvasStyle(
            branchPalette = listOf(
                "#A081EF", "#E39695", "#C1AE7C", "#067BC2", "#ecc30b", "#f37748", "#FF9FE5", "#861657", "#2B50AA",
                "#B3679B", "#84BCDA", "#F7B538", "#53A548", "#EEE82C", "#5DA271", "#2EC4B6", "#19381F"
            ),
            headColor = "#FF0F17",
            branchLabel = LabelLook("#6ECC84", "#000", "black", 1, dashed = false, cornerRadius = 5),
            tagLabel = LabelLook("#FFE068", "#000", "black", 1, dashed = false, cornerRadius = 5),
            headLabel = LabelLook("#7CA1EC", "#fff", "black", 1, dashed = false, cornerRadius = 5),
            // Unfilled (almost transparent, so it stays clickable) dashed pill in the usual remote-branch dark red;
            // bold because thin dark-red text on the canvas background is hard to read
            remoteLabel = LabelLook("rgba(255,255,255,0.01)", "#B71C1C", "#B71C1C", 1, dashed = true, cornerRadius = 5, bold = true),
            labelFontSize = 16,
            labelCharWidth = 10,
            activeLabelMarker = null,
            mutedLabelFill = "#9E9E9E",
            mutedLabelText = null,
            commitStroke = "#423462",
            commitStrokeWidth = 2,
            lostFill = "#CCC",
            lostStroke = "#CCC",
            lostDash = null,
            commitFillFor = { it },
            commitIdTextFor = { "#000" },
            commitIdBold = false,
            commitIdBoxFill = "#FFF",
            commitIdBoxBorder = "black",
            commitIdBoxOpacity = 0.8,
            conflictBadgeFill = "#E8590C",
            conflictBadgeBorder = "#FFF",
            conflictBadgeMark = "#FFF",
            edgeColor = "black",
            edgeWidth = 3,
            connectorColor = "#2196F3",
            connectorWidth = 1.5,
            selectionRingColor = "#1C7ED6",
            selectionRingWidth = 5,
            conflictRingColor = "#D7263D",
            conflictRingWidth = 4,
            conflictRingDash = null,
            regionActiveColor = "#2196F3",
            regionInactiveColor = "#CCCCCC",
            regionAlertColor = "#F14668",
            regionNameInactive = "#888888",
            remoteTint = "rgba(255, 193, 7, 0.10)",
            remoteBadgeText = "#FFFFFF",
            originColor = "#B7791F",
            pendingBadgeFill = "#D7263D",
            pendingBadgeText = "#FFFFFF",
            commitBadgeStrokeWidth = 2,
            commitBadgeFontSize = 16,
            commitIdBoxBorderWidth = 1,
            regionBorderWidthActive = 3,
            regionBorderWidthInactive = 1,
            regionBorderWidthAlert = 6,
            regionNameFontSize = 36,
            remoteBadgeFontSize = 26,
            originBadgeFontSize = 28,
            pendingBadgeFontSize = 13,
            originLineWidth = 3,
            originLabelFontSize = 32
        )

        val HighContrastStyle: CanvasStyle = run {
            val looks = HighContrast.labelLooks
            val standardPalette = Standard.branchPalette
            val standardHead = Standard.headColor
            Standard.copy(
                branchLabel = looks.getValue(LabelKind.BRANCH),
                tagLabel = looks.getValue(LabelKind.TAG),
                headLabel = looks.getValue(LabelKind.HEAD),
                remoteLabel = looks.getValue(LabelKind.REMOTE_TRACKING),
                labelFontSize = 17,
                labelCharWidth = 11,
                activeLabelMarker = HighContrast.ACTIVE_MARKER,
                mutedLabelFill = "#BDBDBD",
                mutedLabelText = HighContrast.INK,
                commitStroke = HighContrast.INK,
                commitStrokeWidth = 4,
                lostFill = HighContrast.BACKGROUND,
                lostStroke = "#222222",
                lostDash = listOf(8, 5),
                // Colours stored with a branch come from the standard palette; map them one-to-one at render time
                commitFillFor = { c ->
                    val i = standardPalette.indexOf(c)
                    val palette = HighContrast.commitPalette
                    if (c == standardHead) HighContrast.INK else if (i >= 0) palette[i % palette.size] else if (c in palette) c else palette[(c.hashCode() and 0x7fffffff) % palette.size]
                },
                // Opaque white plate with ink text: long IDs can overflow the circle and must still read
                commitIdTextFor = { HighContrast.INK },
                commitIdBold = true,
                commitIdBoxFill = HighContrast.ID_PLATE,
                commitIdBoxBorder = HighContrast.INK,
                commitIdBoxOpacity = 1.0,
                commitIdBoxBorderWidth = 2,
                edgeWidth = 5,
                connectorColor = HighContrast.INK,
                connectorWidth = 3.0,
                selectionRingColor = "#0072B2",
                selectionRingWidth = 9,
                conflictRingColor = "#D55E00",
                conflictRingWidth = 7,
                conflictRingDash = listOf(10, 6),
                regionInactiveColor = "#888888",
                regionNameInactive = "#555555",
                regionBorderWidthActive = 5,
                regionBorderWidthInactive = 2,
                conflictBadgeFill = "#D55E00",
                conflictBadgeBorder = HighContrast.INK,
                conflictBadgeMark = HighContrast.INK
            )
        }

        var active: CanvasStyle = Standard
            private set

        fun switchTo(style: CanvasStyle) {
            active = style
        }
    }
}
