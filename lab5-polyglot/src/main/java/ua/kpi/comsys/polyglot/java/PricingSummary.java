package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.List;

/**
 * Підсумок ціноутворення пакета.
 *
 * @param processedCount     кількість оброблених товарів
 * @param totalCatalogValue  сумарна вартість
 * @param categories         категорії, що брали участь
 */
public record PricingSummary(int processedCount, BigDecimal totalCatalogValue, List<String> categories) {
}
