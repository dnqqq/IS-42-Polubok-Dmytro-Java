# Лабораторна робота №5. Інтероперабельність Java 25 та Kotlin

**Дисципліна:** Технології розробки на платформі Java
**ВНЗ:** КПІ ім. Ігоря Сікорського

## Опис проєкту

Двомовний Gradle-модуль (Java 25 + Kotlin) для варіанта «Оптимізатор динамічного каталогу та цінових стратегій».

| Шар | Пакет | Вміст |
|-----|-------|-------|
| Java (дані) | `ua.kpi.comsys.polyglot.java` | `ProductBatchQuery`, `PricingSummary` (records), `JavaProductRepository`, `package-info.java` з `@NullMarked` (JSpecify) |
| Kotlin (сервіс) | `ua.kpi.comsys.polyglot.kotlin` | `ProductCatalogOptimizer` (корутини на віртуальних потоках), extension `storeHeader()` |
| Java-клієнт | `ua.kpi.comsys.java` | `HybridApp` |

Ключові рішення:

- **Null-safety:** `@NullMarked` на пакеті; `findBasePrice` позначений `@Nullable`, тож Kotlin бачить `BigDecimal?` і зобов'язує обробити `null` (Елвіс `?: defaultPrice`).
- **Корутини на Virtual Threads:** `Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`, паралельні `async` + `awaitAll()` у `coroutineScope`.
- **Java-friendly ABI:** `calculateBatchValueAsync` повертає `CompletableFuture`, має `@JvmOverloads` (значення за замовчуванням) і `@Throws(IllegalArgumentException::class)`; фабрика `create` з `@JvmStatic` викликається без `.Companion`.
- **Extension-функція** `JavaProductRepository.storeHeader()` викликається з Java як `ProductRepositoryExtensionsKt.storeHeader(repo)`.

## Розрахунок варіанта

`V = N mod 3`, N — порядковий номер студента у списку групи (залікової книжки немає): N = 11.
`V = 11 mod 3 = 2` → **Варіант 2: Оптимізатор динамічного каталогу та цінових стратегій**.

## Збирання, запуск, тести

Потрібен JDK 25 (Gradle toolchain сам завантажить його через плагін foojay).

```bash
./gradlew build      # збирання (Java + Kotlin) і тести
./gradlew test       # лише тести
./gradlew run        # запуск HybridApp
```

Верифікація версії байткоду:

```bash
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
# очікується: major version: 69
```
