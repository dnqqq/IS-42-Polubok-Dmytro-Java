package ua.kpi.comsys.polyglot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.java.ProductBatchQuery;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.ProductRepositoryExtensionsKt;

class PolyglotInteropTest {

    private JavaProductRepository repo;
    private ProductCatalogOptimizer service;

    @BeforeEach
    void setUp() {
        repo = new JavaProductRepository();
        service = ProductCatalogOptimizer.create(repo);
    }

    @AfterEach
    void tearDown() {
        service.close();
    }

    // ---------- Java records та репозиторій ----------

    @Test
    void queryRejectsNulls() {
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(null, "ALL"));
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(List.of(1L), null));
    }

    @Test
    void queryCopiesIds() {
        var ids = new java.util.ArrayList<>(List.of(1L, 2L));
        var query = new ProductBatchQuery(ids, "ALL");
        ids.add(3L);
        assertEquals(List.of(1L, 2L), query.productIds());
    }

    @Test
    void repositoryReturnsKnownPriceAndNullForUnknown() {
        assertEquals(new BigDecimal("19.99"), repo.findBasePrice(1L));
        assertNull(repo.findBasePrice(999L));
    }

    @Test
    void repositoryImitatesBlockingIo() {
        long start = System.nanoTime();
        repo.findBasePrice(1L);
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertTrue(ms >= 145 && ms < 1000, "elapsed " + ms);
    }

    // ---------- Kotlin extension ----------

    @Test
    void extensionIsCallableAsStaticMethod() {
        assertEquals("<< STORE: KPI-COMSYS-MAIN >>", ProductRepositoryExtensionsKt.storeHeader(repo));
    }

    // ---------- Kotlin service через Java-фасад ----------

    @Test
    @Timeout(5)
    void sumsKnownPricesAndUsesFallbackForNull() {
        // 19.99 + 5.50 + (fallback 10) = 35.49
        PricingSummary summary = service.calculateBatchValueAsync(List.of(1L, 2L, 999L)).join();
        assertEquals(3, summary.processedCount());
        assertEquals(0, new BigDecimal("35.49").compareTo(summary.totalCatalogValue()));
        assertEquals(List.of("ALL"), summary.categories());
    }

    @Test
    @Timeout(5)
    void explicitDefaultPriceOverridesDefault() {
        PricingSummary summary =
                service.calculateBatchValueAsync(List.of(999L, 998L), new BigDecimal("100.00")).join();
        assertEquals(0, new BigDecimal("200.00").compareTo(summary.totalCatalogValue()));
    }

    @Test
    @Timeout(5)
    void emptyBatchGivesZero() {
        PricingSummary summary = service.calculateBatchValueAsync(List.of()).join();
        assertEquals(0, summary.processedCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(summary.totalCatalogValue()));
    }

    @Test
    @Timeout(5)
    void readsAreExecutedInParallel() {
        // 40 запитів по 150–250 мс: послідовно >= 6 с, паралельно близько 0.25 с
        List<Long> ids = java.util.stream.LongStream.rangeClosed(100, 139).boxed().toList();
        long start = System.nanoTime();
        PricingSummary summary = service.calculateBatchValueAsync(ids).join();
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertEquals(40, summary.processedCount());
        assertTrue(ms < 2000, "elapsed " + ms);
    }

    @Test
    void negativeDefaultPriceIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateBatchValueAsync(List.of(1L), new BigDecimal("-1")));
    }
}
