package com.termux.terminal;

/**
 * Shared geometry of the cursor cell for the cursor-only repaint (spec 027 RF-1 to RF-3).
 *
 * <p>Both renderers compute the same rectangle from the emulator state and their font metrics.
 * This class has no Android dependencies so the geometry can be unit tested. Rows are external
 * transcript indices; {@code topRow} is the first visible row.</p>
 */
public final class CursorCellBounds {

    private final boolean mOnScreen;
    private final int mRowToRender;
    private final float mLeft;
    private final float mTop;
    private final float mRight;
    private final float mBottom;

    private CursorCellBounds(boolean onScreen, int rowToRender, float left, float top,
            float right, float bottom) {
        mOnScreen = onScreen;
        mRowToRender = rowToRender;
        mLeft = left;
        mTop = top;
        mRight = right;
        mBottom = bottom;
    }

    /**
     * Compute the rectangle covering the cursor cell.
     *
     * @param col         Cursor column.
     * @param row         Cursor row as an external transcript index.
     * @param topRow      First visible external row.
     * @param rows        Number of visible rows.
     * @param columns     Number of visible columns.
     * @param cellWidth   Width of one cell in pixels.
     * @param lineSpacing Height of one row in pixels.
     * @param ascent      Font ascent offset of the first row in pixels.
     * @param wcWidth     Display width of the glyph under the cursor (1 or 2).
     * @return The bounds, with {@link #isOnScreen()} false when the cursor is not visible.
     */
    public static CursorCellBounds forCursor(int col, int row, int topRow, int rows,
            int columns, int cellWidth, float lineSpacing, float ascent, int wcWidth) {
        if (col < 0 || col >= columns || row < topRow || row >= topRow + rows)
            return new CursorCellBounds(false, -1, 0f, 0f, 0f, 0f);

        int screenRow = row - topRow;
        float left = col * (float) cellWidth;
        float right = (col + Math.max(1, wcWidth)) * (float) cellWidth;
        float top = ascent + screenRow * lineSpacing;
        return new CursorCellBounds(true, row, left, top, right, top + lineSpacing);
    }

    /**
     * @return Whether the cursor cell is inside the visible grid.
     */
    public boolean isOnScreen() {
        return mOnScreen;
    }

    /**
     * @return The external row the renderer must process, or -1 when off screen.
     */
    public int rowToRender() {
        return mRowToRender;
    }

    /**
     * @return Left edge in pixels.
     */
    public float left() {
        return mLeft;
    }

    /**
     * @return Top edge in pixels.
     */
    public float top() {
        return mTop;
    }

    /**
     * @return Right edge in pixels.
     */
    public float right() {
        return mRight;
    }

    /**
     * @return Bottom edge in pixels.
     */
    public float bottom() {
        return mBottom;
    }
}
