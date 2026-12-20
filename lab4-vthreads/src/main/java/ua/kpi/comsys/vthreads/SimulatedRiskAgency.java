package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Імітація агентства: блокуюча затримка (Thread.sleep) та випадково згенерований рейтинг 300–850.
 */
public final class SimulatedRiskAgency implements RiskAgency {

    /** Стандартні агентства з умови завдання (затримка 300–700 мс). */
    public static List<RiskAgency> defaultAgencies() {
        return List.of(
                new SimulatedRiskAgency("BureauCreditHistory", 300, 700, 0.0),
                new SimulatedRiskAgency("BankInternalScoring", 300, 700, 0.0),
                new SimulatedRiskAgency("BlacklistRegistry", 300, 700, 0.03));
    }

    private final String name;
    private final int minDelayMs;
    private final int maxDelayMs;
    private final double blacklistProbability;

    public SimulatedRiskAgency(String name, int minDelayMs, int maxDelayMs, double blacklistProbability) {
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("Invalid delay range");
        }
        this.name = name;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.blacklistProbability = blacklistProbability;
    }

    @Override
    public RiskScore assess(CreditRequest request) throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Thread.sleep(random.nextInt(minDelayMs, maxDelayMs + 1));
        int score = random.nextInt(300, 851);
        boolean blacklisted = random.nextDouble() < blacklistProbability;
        return new RiskScore(name, score, blacklisted);
    }
}
