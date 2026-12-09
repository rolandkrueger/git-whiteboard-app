package components

/**
 * Every visual constant of the Konva canvas in one place (ADR-0012 view setting, not part of the graph model).
 * Components read [active] when they build their shapes; [switchTo] changes it and the app then re-renders all repos.
 */
data class CanvasStyle(
    val branchPalette: List<String>,
    val headColor: String,
    // Labels
    val branchLabelFill: String,
    val tagLabelFill: String,
    val headLabelFill: String,
    val headLabelText: String,
    val remoteLabelColor: String,
    val labelText: String,
    val labelBorder: String,
    val labelBorderWidth: Int,
    val labelFontSize: Int,
    val labelHollowFill: String,
    val mutedLabelFill: String,
    // Commits
    val commitStroke: String,
    val commitStrokeWidth: Int,
    val lostColor: String,
    val commitIdBoxFill: String,
    val commitIdBoxBorder: String,
    val commitIdText: String,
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
            branchLabelFill = "#6ECC84",
            tagLabelFill = "#FFE068",
            headLabelFill = "#7CA1EC",
            headLabelText = "#fff",
            remoteLabelColor = "#B71C1C",
            labelText = "#000",
            labelBorder = "black",
            labelBorderWidth = 1,
            labelFontSize = 16,
            labelHollowFill = "rgba(255,255,255,0.01)",
            mutedLabelFill = "#9E9E9E",
            commitStroke = "#423462",
            commitStrokeWidth = 2,
            lostColor = "#CCC",
            commitIdBoxFill = "#FFF",
            commitIdBoxBorder = "black",
            commitIdText = "#000",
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

        var active: CanvasStyle = Standard
            private set

        fun switchTo(style: CanvasStyle) {
            active = style
        }
    }
}
