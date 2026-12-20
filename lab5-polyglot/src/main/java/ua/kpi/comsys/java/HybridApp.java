package ua.kpi.comsys.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.ProductRepositoryExtensionsKt;

/**
 * Java-клієнт, що демонструє двосторонню інтероперабельність Java 25 ↔ Kotlin.
 */
public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        // 1. Java-репозиторій
        var repo = new JavaProductRepository();

        // 2. Kotlin extension-функція як статичний метод згенерованого класу *Kt
        String badge = ProductRepositoryExtensionsKt.storeHeader(repo);
        System.out.println("Extension Result: " + badge);

        // 3. Kotlin-сервіс; фабрика з @JvmStatic викликається без .Companion
        try (var service = ProductCatalogOptimizer.create(repo)) {
            // 4. Async-фасад із параметром за замовчуванням (@JvmOverloads): defaultPrice = 10
            //    ID 1..5 відомі репозиторію, 999 — ні (буде використано fallback)
            CompletableFuture<PricingSummary> future =
                    service.calculateBatchValueAsync(List.of(1L, 2L, 3L, 4L, 5L, 999L));

            var result = future.join();
            System.out.println("Processed result; " + result);

            // те саме з явним fallback
            var custom = service.calculateBatchValueAsync(List.of(1L, 999L), new BigDecimal("100.00")).join();
            System.out.println("Processed result (custom fallback); " + custom);
        }
    }
}
