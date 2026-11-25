package com.termux.terminal.compose

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the pure "open the drawer from the left edge" decision.
 *
 * Plain JUnit (no Robolectric): the resolver is density-agnostic and takes pixels as inputs.
 */
class DrawerEdgeGestureTest {

    private val edgeWidthPx = 40
    private val minDragPx = 10

    @Test
    fun shouldOpen_leftEdgeAndRightDrag_opens() {
        assertTrue(DrawerEdgeGesture.shouldOpen(0f, 12f, edgeWidthPx, minDragPx))
        assertTrue(DrawerEdgeGesture.shouldOpen(20f, 15f, edgeWidthPx, minDragPx))
        // Boundary values are included.
        assertTrue(DrawerEdgeGesture.shouldOpen(edgeWidthPx.toFloat(), minDragPx.toFloat(), edgeWidthPx, minDragPx))
    }

    @Test
    fun shouldOpen_outsideEdge_doesNotOpen() {
        assertFalse(DrawerEdgeGesture.shouldOpen(41f, 30f, edgeWidthPx, minDragPx))
        assertFalse(DrawerEdgeGesture.shouldOpen(-1f, 30f, edgeWidthPx, minDragPx))
    }

    @Test
    fun shouldOpen_leftwardOrBelowThreshold_doesNotOpen() {
        assertFalse(DrawerEdgeGesture.shouldOpen(10f, -12f, edgeWidthPx, minDragPx))
        assertFalse(DrawerEdgeGesture.shouldOpen(10f, 9f, edgeWidthPx, minDragPx))
        assertFalse(DrawerEdgeGesture.shouldOpen(10f, 0f, edgeWidthPx, minDragPx))
    }
}
