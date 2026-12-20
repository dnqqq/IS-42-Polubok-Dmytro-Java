package ua.kpi.comsys.polyglot.java;

import java.util.List;
import java.util.Objects;

/**
 * Пакетний запит до каталогу.
 *
 * @param productIds     ідентифікатори товарів
 * @param categoryFilter категорія для звіту
 */
public record ProductBatchQuery(List<Long> productIds, String categoryFilter) {

    public ProductBatchQuery {
        Objects.requireNonNull(productIds, "Product IDs list required");
        Objects.requireNonNull(categoryFilter, "Category filter required");
        productIds = List.copyOf(productIds); // незмінна копія; null-елементи відхиляються
    }
}
