package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Модель 3: сучасна, на віртуальних потоках. Для кожного запиту створюється
 * {@code newVirtualThreadPerTaskExecutor()} у try-with-resources: на кожну блокуючу операцію
 * припадає окремий легковаговий потік, а {@code close()} гарантує відсутність витоків.
 */
public final class VirtualThreadScoringEngine implements FinancialScoringEngine {

    private final List<RiskAgency> agencies;

    public VirtualThreadScoringEngine(List<RiskAgency> agencies) {
        this.agencies = ScoringRules.requireAgencies(agencies);
    }

    @Override
    public ScoringVerdict evaluateRequest(CreditRequest request) {
        ScoringRules.requireRequest(request);
        long start = System.nanoTime();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<RiskScore>> futures = new ArrayList<>(agencies.size());
            for (RiskAgency agency : agencies) {
                futures.add(executor.submit(() -> agency.assess(request)));
            }
            List<RiskScore> scores = new ArrayList<>(futures.size());
            try {
                for (Future<RiskScore> future : futures) {
                    scores.add(future.get());
                }
            } catch (ExecutionException e) {
                futures.forEach(f -> f.cancel(true));
                throw new IllegalStateException("Scoring agency failed", e.getCause());
            } catch (InterruptedException e) {
                futures.forEach(f -> f.cancel(true));
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for scoring agencies", e);
            }
            return ScoringRules.buildVerdict(request, scores, start);
        }
    }
}
