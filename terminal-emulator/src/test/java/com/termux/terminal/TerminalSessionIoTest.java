package com.termux.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

/** Byte-loss regressions for the pty buffer change of spec 026 RF-9. */
public class TerminalSessionIoTest {

    @Test
    public void testPtyBuffersAreSixteenKiB() {
        assertEquals(16 * 1024, TerminalSession.PTY_READ_BUFFER_SIZE);
        assertEquals(16 * 1024, TerminalSession.PTY_INPUT_QUEUE_SIZE);
    }

    @Test
    public void testCoalescedBurstIsDrainedWithoutLoss() {
        ByteQueue queue = new ByteQueue(64 * 1024);
        byte[] readBuffer = new byte[TerminalSession.PTY_READ_BUFFER_SIZE];
        byte[] receiveBuffer = new byte[64 * 1024];

        // Two full reads fill the queue; a single coalesced wakeup must drain both.
        for (int chunk = 0; chunk < 2; chunk++) {
            Arrays.fill(readBuffer, (byte) ('A' + chunk));
            assertTrue(queue.write(readBuffer, 0, readBuffer.length));
        }

        assertEquals(2 * TerminalSession.PTY_READ_BUFFER_SIZE,
            queue.read(receiveBuffer, false));
        for (int chunk = 0; chunk < 2; chunk++) {
            int offset = chunk * TerminalSession.PTY_READ_BUFFER_SIZE;
            for (int i = 0; i < TerminalSession.PTY_READ_BUFFER_SIZE; i++) {
                assertEquals((byte) ('A' + chunk), receiveBuffer[offset + i]);
            }
        }
    }

    @Test
    public void testPartialDrainLeavesRemainderForNextWakeup() {
        ByteQueue queue = new ByteQueue(64 * 1024);
        byte[] data = new byte[20 * 1024];
        Arrays.fill(data, (byte) 0x5A);
        assertTrue(queue.write(data, 0, data.length));

        assertEquals(8 * 1024, queue.read(new byte[8 * 1024], false));
        assertEquals(12 * 1024, queue.read(new byte[20 * 1024], false));
        assertEquals(0, queue.read(new byte[20 * 1024], false));
    }
}
