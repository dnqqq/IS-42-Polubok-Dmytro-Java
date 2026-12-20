package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;

/**
 * Навантажувальний бенчмарк трьох підходів.
 *
 * <p>Алгоритм: warm-up ({@code warmup} запитів) → вимір ({@code requests} паралельних запитів) →
 * метрики: загальний час, throughput (ops/sec), p50/p95/p99 latency (мс),
 * пік платформних потоків ОС та використання Heap (МБ).
 *
 * <p>Аргументи (необов'язкові): {@code [requests=10000] [warmup=1000] [poolSize=200]}.
 */
public final class PerformanceBenchmarkMain {

    private static final CreditRequest REQUEST =
            new CreditRequest("1234567890", new BigDecimal("50000.00"), 24);

    /** Результати вимірювань одного підходу. */
    record Result(String name, long totalMs, double throughput, long p50, long p95, long p99,
                  int peakThreads, long heapMb) {
    }

    public static void main(String[] args) throws Exception {
        int requests = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        int warmup = args.length > 1 ? Integer.parseInt(args[1]) : 1_000;
        int poolSize = args.length > 2 ? Integer.parseInt(args[2]) : 200;

        System.out.printf("Benchmark: %d requests (warm-up %d), platform pool size %d, JDK %s%n%n",
                requests, warmup, poolSize, System.getProperty("java.version"));

        List<Result> results = new ArrayList<>();
        results.add(benchmarkThreadPool(requests, warmup, poolSize));
        results.add(benchmarkCompletableFuture(requests, warmup, poolSize));
        results.add(benchmarkVirtualThreads(requests, warmup));
        printReport(results);
    }

    // ---------- 1. ThreadPoolExecutor ----------

    private static Result benchmarkThreadPool(int requests, int warmup, int poolSize) throws Exception {
        // callers — платформні потоки; окремий пул агентств, щоб уникнути взаємного блокування
        try (ThreadPoolScoringEngine engine =
                     new ThreadPoolScoringEngine(SimulatedRiskAgency.defaultAgencies(), poolSize);
             ExecutorService callers = Executors.newFixedThreadPool(Math.max(1, poolSize / 2))) {
            return measure("ThreadPoolExecutor", requests, warmup,
                    count -> submitAll(callers, engine, count));
        }
    }

    // ---------- 2. CompletableFuture ----------

    private static Result benchmarkCompletableFuture(int requests, int warmup, int poolSize) throws Exception {
        try (CompletableFutureScoringEngine engine =
                     new CompletableFutureScoringEngine(SimulatedRiskAgency.defaultAgencies(), poolSize)) {
            return measure("CompletableFuture", requests, warmup, count -> {
                long[] latencies = new long[count];
                List<CompletableFuture<Void>> all = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    int index = i;
                    long submitted = System.nanoTime();
                    all.add(engine.evaluateRequestAsync(REQUEST)
                            .thenAccept(v -> latencies[index] = millisSince(submitted)));
                }
                CompletableFuture.allOf(all.toArray(new CompletableFuture<?>[0])).join();
                return latencies;
            });
        }
    }

    // ---------- 3. Virtual Threads ----------

    private static Result benchmarkVirtualThreads(int requests, int warmup) throws Exception {
        VirtualThreadScoringEngine engine = new VirtualThreadScoringEngine(SimulatedRiskAgency.defaultAgencies());
        try (ExecutorService callers = Executors.newVirtualThreadPerTaskExecutor()) {
            return measure("Virtual Threads", requests, warmup, count -> submitAll(callers, engine, count));
        }
    }

    // ---------- спільна інфраструктура ----------

    private static long[] submitAll(ExecutorService callers, FinancialScoringEngine engine, int count)
            throws Exception {
        long[] latencies = new long[count];
        List<Future<?>> futures = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int index = i;
            long submitted = System.nanoTime();
            futures.add(callers.submit(() -> {
                engine.evaluateRequest(REQUEST);
                latencies[index] = millisSince(submitted);
            }));
        }
        for (Future<?> future : futures) {
            future.get();
        }
        return latencies;
    }

    @FunctionalInterface
    private interface Load {
        long[] run(int count) throws Exception;
    }

    private static Result measure(String name, int requests, int warmup, Load load) throws Exception {
        System.out.println("[" + name + "] warm-up...");
        load.run(warmup);

        System.gc();
        ManagementFactory.getThreadMXBean().resetPeakThreadCount();

        System.out.println("[" + name + "] executing " + requests + " requests...");
        long start = System.nanoTime();
        long[] latencies = load.run(requests);
        long totalMs = (System.nanoTime() - start) / 1_000_000;

        int peakThreads = ManagementFactory.getThreadMXBean().getPeakThreadCount();
        long heapMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);

        Arrays.sort(latencies);
        double throughput = requests * 1000.0 / Math.max(1, totalMs);
        return new Result(name, totalMs, throughput,
                percentile(latencies, 50), percentile(latencies, 95), percentile(latencies, 99),
                peakThreads, heapMb);
    }

    /** Перцентиль за методом найближчого рангу. */
    static long percentile(long[] sorted, int p) {
        if (sorted.length == 0) {
            return 0;
        }
        int rank = (int) Math.ceil(p / 100.0 * sorted.length);
        return sorted[Math.min(sorted.length, Math.max(1, rank)) - 1];
    }

    private static long millisSince(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private static void printReport(List<Result> results) {
        System.out.println();
        String header = "%-20s %12s %14s %9s %9s %9s %13s %10s";
        System.out.println(String.format(Locale.ROOT, header,
                "Approach", "Total, ms", "Throughput/s", "p50, ms", "p95, ms", "p99, ms", "Peak threads", "Heap, MB"));
        System.out.println("-".repeat(104));
        Function<Result, String> row = r -> String.format(Locale.ROOT,
                "%-20s %12d %14.1f %9d %9d %9d %13d %10d",
                r.name(), r.totalMs(), r.throughput(), r.p50(), r.p95(), r.p99(), r.peakThreads(), r.heapMb());
        results.forEach(r -> System.out.println(row.apply(r)));
    }

    private PerformanceBenchmarkMain() {
    }
}
