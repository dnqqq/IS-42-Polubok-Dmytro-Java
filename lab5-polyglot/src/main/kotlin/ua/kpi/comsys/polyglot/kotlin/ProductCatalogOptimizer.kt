package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.PricingSummary
import ua.kpi.comsys.polyglot.java.ProductBatchQuery

/**
 * Асинхронний оптимізатор каталогу: паралельно зчитує ціни у корутинах, що виконуються
 * на віртуальних потоках Java 25.
 */
class ProductCatalogOptimizer(
    private val repository: JavaProductRepository
) : AutoCloseable {

    // Диспетчер корутин поверх віртуальних потоків: кожна корутина-«блокувальник» отримує власний
    // віртуальний потік, тому блокуючий Thread.sleep репозиторію не вичерпує пул потоків ОС.
    private val virtualThreadExecutor: ExecutorService = Executors.newVirtualThreadPerTaskExecutor()
    private val loomDispatcher: CoroutineDispatcher = virtualThreadExecutor.asCoroutineDispatcher()

    private val facadeScope = CoroutineScope(SupervisorJob() + loomDispatcher)

    suspend fun calculateBatchValue(
        query: ProductBatchQuery,
        defaultPrice: BigDecimal
    ): PricingSummary = coroutineScope {
        // паралельне читання цін: по одній async-корутині на товар
        val prices: List<BigDecimal> = query.productIds()
            .map { id ->
                async(loomDispatcher) {
                    // findBasePrice() може повернути null -> Елвіс-оператор підставляє fallback
                    repository.findBasePrice(id) ?: defaultPrice
                }
            }
            .awaitAll()

        val sum = prices.fold(BigDecimal.ZERO) { acc, price -> acc.add(price) }
        PricingSummary(prices.size, sum, listOf(query.categoryFilter()))
    }

    /**
     * Java-friendly фасад: повертає [CompletableFuture].
     *
     * - [JvmOverloads] — Java бачить перевантаження без параметрів за замовчуванням;
     * - [Throws] — попередження про [IllegalArgumentException] потрапляє в сигнатуру (`throws`).
     */
    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun calculateBatchValueAsync(
        productIds: List<Long>,
        defaultPrice: BigDecimal = BigDecimal.TEN
    ): CompletableFuture<PricingSummary> {
        require(defaultPrice.signum() >= 0) { "defaultPrice must not be negative" }
        val query = ProductBatchQuery(productIds, DEFAULT_CATEGORY)
        return facadeScope.future { calculateBatchValue(query, defaultPrice) }
    }

    override fun close() {
        facadeScope.cancel()
        virtualThreadExecutor.close()
    }

    companion object {
        const val DEFAULT_CATEGORY = "ALL"

        /** Виклик з Java без `.Companion`: `ProductCatalogOptimizer.create(repo)`. */
        @JvmStatic
        fun create(repository: JavaProductRepository): ProductCatalogOptimizer =
            ProductCatalogOptimizer(repository)
    }
}
