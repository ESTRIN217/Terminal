package com.termux.terminal.compose

/**
 * Pure decision for opening the navigation drawer with a touch gesture.
 *
 * The Compose layer only translates pointer events into pixel inputs; this object holds the
 * policy so it can be tested with plain JUnit (no Android, no Compose).
 */
object DrawerEdgeGesture {
    /**
     * Start of the activation strip, in dp from the physical left edge. The first 16dp belong
     * to the Android system "back" gesture when gesture navigation is active (verified on the
     * reference device), so a drag there never reaches the app.
     */
    const val STRIP_START_DP = 16

    /** Width of the activation strip, in dp. */
    const val STRIP_WIDTH_DP = 40

    /**
     * Top inset of the strip, in dp. Keeps the session tabs and the file-manager top-bar
     * hamburger (spec 030) outside the gesture target.
     */
    const val STRIP_TOP_DP = 120

    /** Minimum horizontal travel before the drawer opens, in dp. */
    const val MIN_DRAG_DP = 4

    /**
     * @param startXPx Horizontal position where the gesture started, in pixels
     * @param dragPx Accumulated horizontal travel (positive means towards the right), in pixels
     * @param edgeWidthPx Width of the edge strip, in pixels
     * @param minDragPx Minimum travel required to open, in pixels
     * @return True only when the gesture starts at the left edge and drags far enough to the right
     */
    fun shouldOpen(
        startXPx: Float,
        dragPx: Float,
        edgeWidthPx: Int,
        minDragPx: Int
    ): Boolean = startXPx >= 0f && startXPx <= edgeWidthPx && dragPx >= minDragPx
}
