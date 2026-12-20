package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Модель 2: асинхронна, на {@link CompletableFuture}. Неблокуючий ланцюжок
 * {@code supplyAsync -> allOf -> thenApply}; вихідний потік клієнта не блокується
 * ({@link #evaluateRequestAsync}). Агентства імітують блокуючий I/O, тому виконуються на
 * власному пулі платформних потоків, а не на спільному ForkJoinPool.
 */
public final class CompletableFutureScoringEngine implements FinancialScoringEngine, AutoCloseable {

    private final List<RiskAgency> agencies;
    private final ExecutorService executor;

    public CompletableFutureScoringEngine(List<RiskAgency> agencies, int poolSize) {
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        this.agencies = ScoringRules.requireAgencies(agencies);
        this.executor = Executors.newFixedThreadPool(poolSize);
    }

    /** Неблокуючий варіант: результат надходить через CompletableFuture. */
    public CompletableFuture<ScoringVerdict> evaluateRequestAsync(CreditRequest request) {
        ScoringRules.requireRequest(request);
        long start = System.nanoTime();
        List<CompletableFuture<RiskScore>> futures = agencies.stream()
                .map(agency -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return agency.assess(request);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new CompletionException(e);
                    } catch (Exception e) {
                        throw new CompletionException(e);
                    }
                }, executor))
                .toList();
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0]))
                .thenApply(ignored -> ScoringRules.buildVerdict(
                        request, futures.stream().map(CompletableFuture::join).toList(), start));
    }

    @Override
    public ScoringVerdict evaluateRequest(CreditRequest request) {
        try {
            return evaluateRequestAsync(request).join();
        } catch (CompletionException e) {
            throw new IllegalStateException("Scoring agency failed", e.getCause());
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
