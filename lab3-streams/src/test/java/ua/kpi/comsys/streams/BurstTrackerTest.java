package ua.kpi.comsys.streams;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BurstTrackerTest {

    @Test
    void reportsOncePerRunAtThreshold() {
        BurstTracker t = new BurstTracker(3, 10);
        assertFalse(t.offer("A"));
        assertFalse(t.offer("A"));
        assertTrue(t.offer("A"));
        assertFalse(t.offer("A"));
        assertEquals("A", t.currentIp());
    }

    @Test
    void differentIpResetsRun() {
        BurstTracker t = new BurstTracker(2, 10);
        assertFalse(t.offer("A"));
        assertFalse(t.offer("B"));
        assertTrue(t.offer("B"));
        assertEquals("B", t.currentIp());
    }

    @Test
    void sameIpAfterBreakStartsNewRun() {
        BurstTracker t = new BurstTracker(2, 10);
        assertTrue(t.offer("A") || t.offer("A"));
        assertFalse(t.offer("B"));
        assertFalse(t.offer("A"));
        assertTrue(t.offer("A"));
    }

    @Test
    void nullIpResetsRun() {
        BurstTracker t = new BurstTracker(2, 10);
        assertFalse(t.offer("A"));
        assertFalse(t.offer(null));
        assertFalse(t.offer("A"));
        assertTrue(t.offer("A"));
    }

    @Test
    void limitReachedAfterMaxReports() {
        BurstTracker t = new BurstTracker(1, 2);
        assertFalse(t.limitReached());
        assertTrue(t.offer("A"));
        assertFalse(t.limitReached());
        assertTrue(t.offer("B"));
        assertTrue(t.limitReached());
    }
}
