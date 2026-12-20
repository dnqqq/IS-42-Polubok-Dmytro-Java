package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class FinancialScoringEngineTest {

    private static final CreditRequest REQUEST = new CreditRequest("1234567890", new BigDecimal("5000.00"), 12);

    /** Фабрика реалізації за списком агентств. */
    interface EngineFactory {
        FinancialScoringEngine create(List<RiskAgency> agencies);
    }

    static Stream<Arguments> engines() {
        return Stream.of(
                Arguments.of("ThreadPool", (EngineFactory) a -> new ThreadPoolScoringEngine(a, 8)),
                Arguments.of("CompletableFuture", (EngineFactory) a -> new CompletableFutureScoringEngine(a, 8)),
                Arguments.of("VirtualThreads", (EngineFactory) VirtualThreadScoringEngine::new));
    }

    private static RiskAgency fixed(String name, int score, boolean blacklisted) {
        return request -> new RiskScore(name, score, blacklisted);
    }

    private static List<RiskAgency> scores(int s1, int s2, int s3) {
        return List.of(fixed("A", s1, false), fixed("B", s2, false), fixed("C", s3, false));
    }

    private static void close(FinancialScoringEngine engine) throws Exception {
        if (engine instanceof AutoCloseable closeable) {
            closeable.close();
        }
    }

    // ---------- бізнес-логіка ----------

    @ParameterizedTest(name = "{0}: середній бал >= 650 -> схвалено")
    @MethodSource("engines")
    void approvesWhenAverageAtLeast650(String name, EngineFactory factory) throws Exception {
        FinancialScoringEngine engine = factory.create(scores(700, 650, 700));
        try {
            ScoringVerdict verdict = engine.evaluateRequest(REQUEST);
            assertEquals(683, verdict.finalScore());
            assertTrue(verdict.approved());
            assertEquals(REQUEST, verdict.request());
        } finally {
            close(engine);
        }
    }

    @ParameterizedTest(name = "{0}: межа 650 схвалюється, 649 — ні")
    @MethodSource("engines")
    void thresholdBoundary(String name, EngineFactory factory) throws Exception {
        FinancialScoringEngine at = factory.create(scores(650, 650, 650));
        FinancialScoringEngine below = factory.create(scores(650, 649, 650)); // 1949 / 3 = 649
        try {
            assertTrue(at.evaluateRequest(REQUEST).approved());
            ScoringVerdict verdict = below.evaluateRequest(REQUEST);
            assertEquals(649, verdict.finalScore());
            assertFalse(verdict.approved());
        } finally {
            close(at);
            close(below);
        }
    }

    @ParameterizedTest(name = "{0}: хоча б один isBlacklisted -> відмова, бал 0")
    @MethodSource("engines")
    void blacklistOverridesScore(String name, EngineFactory factory) throws Exception {
        FinancialScoringEngine engine = factory.create(
                List.of(fixed("A", 850, false), fixed("B", 850, false), fixed("C", 850, true)));
        try {
            ScoringVerdict verdict = engine.evaluateRequest(REQUEST);
            assertEquals(0, verdict.finalScore());
            assertFalse(verdict.approved());
        } finally {
            close(engine);
        }
    }

    @ParameterizedTest(name = "{0}: traceId має формат TRACE-FIN-<UUID>")
    @MethodSource("engines")
    void traceIdFormat(String name, EngineFactory factory) throws Exception {
        FinancialScoringEngine engine = factory.create(scores(700, 700, 700));
        try {
            ScoringVerdict verdict = engine.evaluateRequest(REQUEST);
            assertTrue(verdict.traceId().matches(
                    "TRACE-FIN-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
            assertNotEqualsTrace(verdict, engine.evaluateRequest(REQUEST));
        } finally {
            close(engine);
        }
    }

    private static void assertNotEqualsTrace(ScoringVerdict a, ScoringVerdict b) {
        assertFalse(a.traceId().equals(b.traceId()));
    }

    // ---------- паралельність ----------

    @ParameterizedTest(name = "{0}: агентства опитуються паралельно")
    @MethodSource("engines")
    @Timeout(5)
    void agenciesAreQueriedInParallel(String name, EngineFactory factory) throws Exception {
        RiskAgency slow = request -> {
            Thread.sleep(300);
            return new RiskScore("slow", 700, false);
        };
        FinancialScoringEngine engine = factory.create(List.of(slow, slow, slow));
        try {
            long start = System.nanoTime();
            ScoringVerdict verdict = engine.evaluateRequest(REQUEST);
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            assertTrue(elapsedMs < 800, "sequential execution would take ~900 ms, got " + elapsedMs);
            assertTrue(verdict.processingTimeMs() >= 290, "processingTimeMs=" + verdict.processingTimeMs());
        } finally {
            close(engine);
        }
    }

    // ---------- помилки ----------

    @ParameterizedTest(name = "{0}: null-заявка -> IllegalArgumentException")
    @MethodSource("engines")
    void nullRequestThrows(String name, EngineFactory factory) throws Exception {
        FinancialScoringEngine engine = factory.create(scores(700, 700, 700));
        try {
            assertThrows(IllegalArgumentException.class, () -> engine.evaluateRequest(null));
        } finally {
            close(engine);
        }
    }

    @ParameterizedTest(name = "{0}: збій агентства -> IllegalStateException")
    @MethodSource("engines")
    void agencyFailureIsReported(String name, EngineFactory factory) throws Exception {
        RiskAgency failing = request -> {
            throw new RuntimeException("Provider timeout");
        };
        FinancialScoringEngine engine = factory.create(List.of(fixed("A", 700, false), failing, fixed("C", 700, false)));
        try {
            IllegalStateException ex =
                    assertThrows(IllegalStateException.class, () -> engine.evaluateRequest(REQUEST));
            assertNotNull(ex.getCause());
            assertEquals("Provider timeout", ex.getCause().getMessage());
        } finally {
            close(engine);
        }
    }

    @ParameterizedTest(name = "{0}: некоректний список агентств")
    @MethodSource("engines")
    void invalidAgenciesRejected(String name, EngineFactory factory) {
        assertThrows(IllegalArgumentException.class, () -> factory.create(null));
        assertThrows(IllegalArgumentException.class, () -> factory.create(List.of()));
    }

    @Test
    void invalidPoolSizeRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolScoringEngine(scores(1, 2, 3), 0));
        assertThrows(IllegalArgumentException.class, () -> new CompletableFutureScoringEngine(scores(1, 2, 3), -1));
    }

    // ---------- CompletableFuture API та масштабування ----------

    @Test
    void asyncApiReturnsVerdict() throws Exception {
        try (CompletableFutureScoringEngine engine = new CompletableFutureScoringEngine(scores(800, 800, 800), 4)) {
            ScoringVerdict verdict = engine.evaluateRequestAsync(REQUEST).get();
            assertEquals(800, verdict.finalScore());
            assertTrue(verdict.approved());
            assertThrows(IllegalArgumentException.class, () -> engine.evaluateRequestAsync(null));
        }
    }

    @Test
    @Timeout(15)
    void virtualThreadsScaleToThousandsOfConcurrentRequests() throws Exception {
        RiskAgency slow = request -> {
            Thread.sleep(100);
            return new RiskScore("slow", 700, false);
        };
        VirtualThreadScoringEngine engine = new VirtualThreadScoringEngine(List.of(slow, slow, slow));
        try (ExecutorService callers = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ScoringVerdict>> futures = new ArrayList<>();
            for (int i = 0; i < 2_000; i++) {
                futures.add(callers.submit(() -> engine.evaluateRequest(REQUEST)));
            }
            for (Future<ScoringVerdict> future : futures) {
                assertTrue(future.get().approved());
            }
        }
    }

    // ---------- імітація агентства ----------

    @Test
    void simulatedAgencyProducesScoreInRange() throws Exception {
        SimulatedRiskAgency agency = new SimulatedRiskAgency("Test", 0, 1, 0.0);
        for (int i = 0; i < 50; i++) {
            RiskScore score = agency.assess(REQUEST);
            assertEquals("Test", score.agencyName());
            assertTrue(score.score() >= 300 && score.score() <= 850);
            assertFalse(score.isBlacklisted());
        }
    }

    @Test
    void simulatedAgencyBlacklistProbabilityOne() throws Exception {
        assertTrue(new SimulatedRiskAgency("Test", 0, 0, 1.0).assess(REQUEST).isBlacklisted());
    }

    @Test
    void simulatedAgencyRejectsBadDelayRange() {
        assertThrows(IllegalArgumentException.class, () -> new SimulatedRiskAgency("T", -1, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> new SimulatedRiskAgency("T", 10, 5, 0));
    }

    @Test
    void defaultAgenciesAreThree() {
        assertEquals(3, SimulatedRiskAgency.defaultAgencies().size());
    }
}
