package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests for the one-frame-per-vsync scroll aggregation of spec 026 RF-2. */
public class FrameUpdateAggregatorTest {

    @Test
    public void testBurstPublishesOneFrameWithAccumulatedScroll() {
        FrameUpdateAggregator aggregator = new FrameUpdateAggregator(true);

        assertTrue(aggregator.onUpdate(2));
        assertFalse(aggregator.onUpdate(1));
        assertFalse(aggregator.onUpdate(3));

        assertEquals(6, aggregator.consumePendingScrollCount());
        assertTrue("the latch is released when the frame is published",
            aggregator.onUpdate(0));
        assertEquals(0, aggregator.consumePendingScrollCount());
    }

    @Test
    public void testResetDropsPendingScroll() {
        FrameUpdateAggregator aggregator = new FrameUpdateAggregator(true);
        aggregator.onUpdate(5);

        aggregator.reset();

        assertTrue(aggregator.onUpdate(1));
        assertEquals(1, aggregator.consumePendingScrollCount());
    }

    @Test
    public void testDisabledAlwaysPublishesImmediately() {
        FrameUpdateAggregator aggregator = new FrameUpdateAggregator(false);

        assertTrue(aggregator.onUpdate(1));
        assertEquals(1, aggregator.consumePendingScrollCount());
        assertTrue(aggregator.onUpdate(2));
        assertEquals(2, aggregator.consumePendingScrollCount());
    }
}
