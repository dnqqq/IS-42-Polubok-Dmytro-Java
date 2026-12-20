package ua.kpi.comsys.streams;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

/**
 * Аналітика безпекових подій над (можливо нескінченними) потоками логів.
 *
 * <p>Усі методи використовують ледачі операції та коротке замикання, тому коректно
 * працюють на нескінченних джерелах ({@code Stream.generate}, {@code Stream.iterate}).
 */
public class SecurityLogAnalyzer {

    private static final String CRITICAL = "CRITICAL";

    /**
     * Знаходить першу подію з рівнем {@code CRITICAL}.
     *
     * @param stream потік логів (може бути нескінченним)
     * @return перша критична подія або {@link Optional#empty()}
     * @throws IllegalArgumentException якщо {@code stream == null}
     */
    public Optional<SecurityLog> findFirstCriticalEvent(Stream<SecurityLog> stream) {
        requireStream(stream);
        return stream
                .filter(Objects::nonNull)
                .filter(log -> CRITICAL.equals(log.severityLevel()))
                .findFirst();
    }

    /**
     * Збирає події, доки не настане дедлайн (подія з {@code timestamp >= deadline} зупиняє збір).
     *
     * @param stream   потік логів, впорядкований за часом (може бути нескінченним)
     * @param deadline межа часу (виключно)
     * @return події, що відбулися строго до дедлайну
     * @throws IllegalArgumentException якщо {@code stream} або {@code deadline} дорівнює null
     */
    public List<SecurityLog> getLogsBeforeDeadline(Stream<SecurityLog> stream, LocalDateTime deadline) {
        requireStream(stream);
        if (deadline == null) {
            throw new IllegalArgumentException("deadline cannot be null");
        }
        return stream
                .takeWhile(log -> log != null
                        && log.timestamp() != null
                        && log.timestamp().isBefore(deadline))
                .toList();
    }

    /**
     * Виявляє «Burst»-атаки: IP, від якого надійшло щонайменше {@code burstThreshold} подій поспіль
     * без подій від інших IP. Кожна серія потрапляє у звіт один раз (при досягненні порога).
     * Обробка зупиняється після {@code maxIpsToReport} знайдених серій.
     *
     * @param stream         потік логів (може бути нескінченним)
     * @param burstThreshold мінімальна довжина серії (&gt; 0)
     * @param maxIpsToReport максимальна кількість IP у звіті (&gt; 0)
     * @return список IP-адрес, що утворили burst
     * @throws IllegalArgumentException якщо stream == null або параметри некоректні
     */
    public List<String> detectIpBursts(Stream<SecurityLog> stream, int burstThreshold, int maxIpsToReport) {
        requireStream(stream);
        if (burstThreshold <= 0) {
            throw new IllegalArgumentException("burstThreshold must be greater than 0");
        }
        if (maxIpsToReport <= 0) {
            throw new IllegalArgumentException("maxIpsToReport must be greater than 0");
        }
        return stream.gather(burstDetector(burstThreshold, maxIpsToReport)).toList();
    }

    /**
     * Кастомний стейтфул-Gatherer: тримає {@link BurstTracker} як стан і повертає {@code false}
     * з інтегратора після досягнення ліміту — це зупиняє споживання нескінченного джерела.
     */
    static Gatherer<SecurityLog, ?, String> burstDetector(int burstThreshold, int maxIpsToReport) {
        return Gatherer.<SecurityLog, BurstTracker, String>ofSequential(
                () -> new BurstTracker(burstThreshold, maxIpsToReport),
                Gatherer.Integrator.<BurstTracker, SecurityLog, String>of((tracker, log, downstream) -> {
                    String ip = log == null ? null : log.ipAddress();
                    if (tracker.offer(ip)) {
                        if (!downstream.push(tracker.currentIp())) {
                            return false;
                        }
                        return !tracker.limitReached();
                    }
                    return true;
                }));
    }

    private static void requireStream(Stream<?> stream) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
    }
}
