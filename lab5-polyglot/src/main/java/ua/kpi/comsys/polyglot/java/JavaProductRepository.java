package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

/**
 * Базовий репозиторій товарів (імітація блокуючого доступу до БД).
 */
public class JavaProductRepository {

    private final Map<Long, BigDecimal> prices = Map.of(
            1L, new BigDecimal("19.99"),
            2L, new BigDecimal("5.50"),
            3L, new BigDecimal("120.00"),
            4L, new BigDecimal("0.99"),
            5L, new BigDecimal("1499.00"));

    /**
     * Повертає базову ціну товару або {@code null}, якщо товар невідомий.
     * Блокує потік на 150–250 мс, імітуючи I/O.
     */
    public @Nullable BigDecimal findBasePrice(long productId) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading price of product " + productId, e);
        }
        return prices.get(productId);
    }

    public String getStoreLocation() {
        return "KPI-COMSYS-MAIN";
    }
}
