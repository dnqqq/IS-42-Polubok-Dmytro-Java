package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.UUID;

/**
 * Спільна бізнес-логіка для всіх трьох реалізацій (щоб порівнювалась лише модель виконання).
 */
final class ScoringRules {

    static final int APPROVAL_THRESHOLD = 650;

    private ScoringRules() {
    }

    static void requireRequest(CreditRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request cannot be null");
        }
    }

    static List<RiskAgency> requireAgencies(List<RiskAgency> agencies) {
        if (agencies == null || agencies.isEmpty() || agencies.stream().anyMatch(a -> a == null)) {
            throw new IllegalArgumentException("agencies must be a non-empty list without nulls");
        }
        return List.copyOf(agencies);
    }

    /**
     * finalScore = середнє арифметичне балів (ціле ділення); якщо хоча б один isBlacklisted —
     * approved = false і finalScore = 0; інакше approved = finalScore >= 650.
     */
    static ScoringVerdict buildVerdict(CreditRequest request, List<RiskScore> scores, long startNanos) {
        boolean blacklisted = scores.stream().anyMatch(RiskScore::isBlacklisted);
        int finalScore;
        boolean approved;
        if (blacklisted) {
            finalScore = 0;
            approved = false;
        } else {
            int sum = 0;
            for (RiskScore score : scores) {
                sum += score.score();
            }
            finalScore = sum / scores.size();
            approved = finalScore >= APPROVAL_THRESHOLD;
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
        return new ScoringVerdict("TRACE-FIN-" + UUID.randomUUID(), request, finalScore, approved, elapsedMs);
    }
}
