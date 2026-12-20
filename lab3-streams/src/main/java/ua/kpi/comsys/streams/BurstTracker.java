package ua.kpi.comsys.streams;

import java.util.Objects;

/**
 * Внутрішній стан детектора «Burst»-атак: підраховує неперервні серії подій від однієї IP-адреси.
 *
 * <p>Клас навмисно відокремлений від {@link java.util.stream.Gatherer}, щоб логіку стану
 * можна було тестувати незалежно від потоку.
 */
final class BurstTracker {

    private final int burstThreshold;
    private final int maxIpsToReport;

    private String currentIp;
    private int runLength;
    private int reported;

    BurstTracker(int burstThreshold, int maxIpsToReport) {
        this.burstThreshold = burstThreshold;
        this.maxIpsToReport = maxIpsToReport;
    }

    /**
     * Реєструє наступну подію.
     *
     * @param ip IP-адреса події (може бути {@code null} — розриває серію)
     * @return {@code true}, якщо ця подія щойно довела серію до порога (burst виявлено)
     */
    boolean offer(String ip) {
        if (ip == null) {
            currentIp = null;
            runLength = 0;
            return false;
        }
        if (runLength > 0 && Objects.equals(ip, currentIp)) {
            runLength++;
        } else {
            currentIp = ip;
            runLength = 1;
        }
        if (runLength == burstThreshold) {
            reported++;
            return true;
        }
        return false;
    }

    /** IP-адреса поточної серії. */
    String currentIp() {
        return currentIp;
    }

    /** Чи досягнуто ліміту кількості IP у звіті. */
    boolean limitReached() {
        return reported >= maxIpsToReport;
    }
}
