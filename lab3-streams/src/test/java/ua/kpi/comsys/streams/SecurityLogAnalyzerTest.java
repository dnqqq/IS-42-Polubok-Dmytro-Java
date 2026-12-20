package ua.kpi.comsys.streams;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class SecurityLogAnalyzerTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);

    private final SecurityLogAnalyzer analyzer = new SecurityLogAnalyzer();

    private static SecurityLog log(String ip, String severity, LocalDateTime ts) {
        return new SecurityLog(ip, severity, "event", ts);
    }

    private static SecurityLog log(String ip) {
        return log(ip, "INFO", START);
    }

    // ---------- findFirstCriticalEvent ----------

    @Test
    @Timeout(2)
    @DisplayName("findFirstCriticalEvent: нескінченний потік, коротке замикання")
    void findsFirstCriticalInInfiniteStream() {
        Stream<SecurityLog> infinite = Stream.iterate(0, i -> i + 1)
                .map(i -> log("10.0.0." + i, i % 5 == 4 ? "CRITICAL" : "INFO", START.plusMinutes(i)));
        Optional<SecurityLog> result = analyzer.findFirstCriticalEvent(infinite);
        assertTrue(result.isPresent());
        assertEquals("10.0.0.4", result.get().ipAddress());
    }

    @Test
    @Timeout(2)
    @DisplayName("findFirstCriticalEvent: Stream.generate, перший елемент критичний")
    void findsCriticalInGeneratedStream() {
        Optional<SecurityLog> result = analyzer.findFirstCriticalEvent(
                Stream.generate(() -> log("1.1.1.1", "CRITICAL", START)));
        assertTrue(result.isPresent());
    }

    @Test
    @DisplayName("findFirstCriticalEvent: лінива обробка — зчитано лише потрібні елементи")
    void findFirstIsLazy() {
        AtomicInteger pulled = new AtomicInteger();
        Stream<SecurityLog> source = Stream.of("INFO", "WARN", "CRITICAL", "CRITICAL", "INFO")
                .peek(s -> pulled.incrementAndGet())
                .map(s -> log("2.2.2.2", s, START));
        assertTrue(analyzer.findFirstCriticalEvent(source).isPresent());
        assertEquals(3, pulled.get());
    }

    @Test
    @DisplayName("findFirstCriticalEvent: у скінченному потоці немає CRITICAL -> empty")
    void noCriticalInFiniteStream() {
        assertTrue(analyzer.findFirstCriticalEvent(
                Stream.of(log("a"), log("b", "WARN", START))).isEmpty());
        assertTrue(analyzer.findFirstCriticalEvent(Stream.empty()).isEmpty());
    }

    @Test
    @DisplayName("findFirstCriticalEvent: регістр рівня важливості суттєвий, null-рівень безпечний")
    void criticalMatchIsExactAndNullSafe() {
        Stream<SecurityLog> stream = Stream.of(
                log("a", "critical", START), log("b", null, START), log("c", "CRITICAL", START));
        assertEquals("c", analyzer.findFirstCriticalEvent(stream).orElseThrow().ipAddress());
    }

    @Test
    @DisplayName("findFirstCriticalEvent(null) -> IllegalArgumentException")
    void findFirstNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.findFirstCriticalEvent(null));
    }

    // ---------- getLogsBeforeDeadline ----------

    @Test
    @Timeout(2)
    @DisplayName("getLogsBeforeDeadline: нескінченний потік зупиняється на дедлайні")
    void takesLogsBeforeDeadlineFromInfiniteStream() {
        Stream<SecurityLog> infinite = Stream.iterate(START, t -> t.plusMinutes(1))
                .map(t -> log("3.3.3.3", "INFO", t));
        List<SecurityLog> result = analyzer.getLogsBeforeDeadline(infinite, START.plusMinutes(5));
        assertEquals(5, result.size());
        assertEquals(START, result.getFirst().timestamp());
        assertEquals(START.plusMinutes(4), result.getLast().timestamp());
    }

    @Test
    @DisplayName("getLogsBeforeDeadline: подія рівно на дедлайні не включається")
    void deadlineIsExclusive() {
        Stream<SecurityLog> stream = Stream.of(
                log("a", "INFO", START), log("b", "INFO", START.plusMinutes(1)));
        assertEquals(1, analyzer.getLogsBeforeDeadline(stream, START.plusMinutes(1)).size());
    }

    @Test
    @DisplayName("getLogsBeforeDeadline: усі події після дедлайну, порожній і скінченний потік")
    void deadlineEdgeCases() {
        assertTrue(analyzer.getLogsBeforeDeadline(
                Stream.of(log("a", "INFO", START.plusDays(1))), START).isEmpty());
        assertTrue(analyzer.getLogsBeforeDeadline(Stream.empty(), START).isEmpty());
        assertEquals(2, analyzer.getLogsBeforeDeadline(
                Stream.of(log("a", "INFO", START), log("b", "INFO", START.plusMinutes(1))),
                START.plusDays(1)).size());
    }

    @Test
    @DisplayName("getLogsBeforeDeadline: null-елемент або null-час завершує збір")
    void deadlineStopsOnNullEntries() {
        Stream<SecurityLog> withNullTimestamp = Stream.of(
                log("a", "INFO", START), log("b", "INFO", null), log("c", "INFO", START));
        assertEquals(1, analyzer.getLogsBeforeDeadline(withNullTimestamp, START.plusDays(1)).size());
        Stream<SecurityLog> withNullElement = Stream.of(log("a", "INFO", START), null, log("c", "INFO", START));
        assertEquals(1, analyzer.getLogsBeforeDeadline(withNullElement, START.plusDays(1)).size());
    }

    @Test
    @DisplayName("getLogsBeforeDeadline: null-аргументи -> IllegalArgumentException")
    void deadlineNullArgsThrow() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.getLogsBeforeDeadline(null, START));
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.getLogsBeforeDeadline(Stream.empty(), null));
    }

    // ---------- detectIpBursts (Gatherer) ----------

    @Test
    @DisplayName("detectIpBursts: серія реєструється один раз, розрив серії скидає лічильник")
    void detectsBurstsInFiniteStream() {
        // A A A | B B | A A A A | C
        Stream<SecurityLog> stream = Stream.of("A", "A", "A", "B", "B", "A", "A", "A", "A", "C")
                .map(SecurityLogAnalyzerTest::log);
        assertEquals(List.of("A", "A"), analyzer.detectIpBursts(stream, 3, 10));
    }

    @Test
    @DisplayName("detectIpBursts: перемежовані IP не утворюють burst")
    void interleavedIpsProduceNoBurst() {
        Stream<SecurityLog> stream = Stream.of("A", "B", "A", "B", "A", "B").map(SecurityLogAnalyzerTest::log);
        assertTrue(analyzer.detectIpBursts(stream, 2, 5).isEmpty());
    }

    @Test
    @DisplayName("detectIpBursts: поріг 1 — кожна нова серія")
    void thresholdOneReportsEveryRun() {
        Stream<SecurityLog> stream = Stream.of("A", "A", "B", "C", "C").map(SecurityLogAnalyzerTest::log);
        assertEquals(List.of("A", "B", "C"), analyzer.detectIpBursts(stream, 1, 10));
    }

    @Test
    @Timeout(2)
    @DisplayName("detectIpBursts: нескінченний потік, зупинка за maxIpsToReport")
    void detectsBurstsInInfiniteStreamWithLimit() {
        // ip_i = 10.0.0.(i/3): кожна адреса зустрічається по 3 рази поспіль
        Stream<SecurityLog> infinite = Stream.iterate(0, i -> i + 1)
                .map(i -> log("10.0.0." + (i / 3)));
        assertEquals(List.of("10.0.0.0", "10.0.0.1", "10.0.0.2", "10.0.0.3"),
                analyzer.detectIpBursts(infinite, 3, 4));
    }

    @Test
    @Timeout(2)
    @DisplayName("detectIpBursts: Stream.generate з однією IP, ліміт 1")
    void detectsBurstInGeneratedStream() {
        assertEquals(List.of("9.9.9.9"),
                analyzer.detectIpBursts(Stream.generate(() -> log("9.9.9.9")), 5, 1));
    }

    @Test
    @DisplayName("detectIpBursts: коротке замикання — після ліміту потік не зчитується далі")
    void gathererShortCircuits() {
        AtomicInteger pulled = new AtomicInteger();
        Stream<SecurityLog> stream = Stream.of("A", "A", "B", "B", "C", "C")
                .peek(ip -> pulled.incrementAndGet())
                .map(SecurityLogAnalyzerTest::log);
        assertEquals(List.of("A"), analyzer.detectIpBursts(stream, 2, 1));
        assertTrue(pulled.get() <= 3, "pulled=" + pulled.get());
    }

    @Test
    @DisplayName("detectIpBursts: null-IP та null-елементи розривають серію")
    void nullIpBreaksRun() {
        Stream<SecurityLog> stream = Stream.of(log("A"), log(null), log("A"), log("A"));
        assertTrue(analyzer.detectIpBursts(stream, 3, 5).isEmpty());
        Stream<SecurityLog> withNullElement = Stream.of(log("A"), null, log("A"));
        assertTrue(analyzer.detectIpBursts(withNullElement, 2, 5).isEmpty());
    }

    @Test
    @DisplayName("detectIpBursts: порожній потік та поріг більший за довжини серій")
    void noBurstCases() {
        assertTrue(analyzer.detectIpBursts(Stream.empty(), 2, 2).isEmpty());
        assertTrue(analyzer.detectIpBursts(Stream.of(log("A"), log("A")), 3, 2).isEmpty());
    }

    @Test
    @DisplayName("detectIpBursts: некоректні аргументи -> IllegalArgumentException")
    void burstInvalidArgsThrow() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(null, 2, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 0, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), -1, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 2, 0));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 2, -3));
    }
}
