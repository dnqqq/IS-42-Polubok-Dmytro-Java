package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Модель 1: класична, на платформних потоках. Фіксований {@link ThreadPoolExecutor}
 * з обмеженою кількістю потоків ОС; блокуючі виклики займають потік пулу на весь час I/O.
 */
public final class ThreadPoolScoringEngine implements FinancialScoringEngine, AutoCloseable {

    private final List<RiskAgency> agencies;
    private final ThreadPoolExecutor pool;

    public ThreadPoolScoringEngine(List<RiskAgency> agencies, int poolSize) {
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        this.agencies = ScoringRules.requireAgencies(agencies);
        this.pool = new ThreadPoolExecutor(poolSize, poolSize, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    public ScoringVerdict evaluateRequest(CreditRequest request) {
        ScoringRules.requireRequest(request);
        long start = System.nanoTime();
        List<Future<RiskScore>> futures = new ArrayList<>(agencies.size());
        for (RiskAgency agency : agencies) {
            futures.add(pool.submit(() -> agency.assess(request)));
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

    @Override
    public void close() {
        pool.shutdownNow();
    }
}
