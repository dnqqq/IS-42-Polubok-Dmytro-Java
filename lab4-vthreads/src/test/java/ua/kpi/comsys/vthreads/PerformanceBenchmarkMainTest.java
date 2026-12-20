package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PerformanceBenchmarkMainTest {

    @Test
    void percentileUsesNearestRank() {
        long[] sorted = {10, 20, 30, 40, 50, 60, 70, 80, 90, 100};
        assertEquals(50, PerformanceBenchmarkMain.percentile(sorted, 50));
        assertEquals(100, PerformanceBenchmarkMain.percentile(sorted, 95));
        assertEquals(100, PerformanceBenchmarkMain.percentile(sorted, 99));
        assertEquals(10, PerformanceBenchmarkMain.percentile(sorted, 1));
    }

    @Test
    void percentileOfEmptyIsZero() {
        assertEquals(0, PerformanceBenchmarkMain.percentile(new long[0], 50));
    }
}
