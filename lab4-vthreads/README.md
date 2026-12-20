# Лабораторна робота №4. Високопродуктивні сервіси на віртуальних потоках

**Дисципліна:** Технології розробки на платформі Java
**ВНЗ:** КПІ ім. Ігоря Сікорського

## Опис проєкту

Сервіс **фінансового скорингу позичальників** (`FinancialScoringEngine`) у трьох незалежних реалізаціях
одного й того самого бізнес-сценарію (пакет `ua.kpi.comsys.vthreads`):

| Клас | Модель виконання |
|------|------------------|
| `ThreadPoolScoringEngine` | класична: `ThreadPoolExecutor` з обмеженою кількістю платформних потоків |
| `CompletableFutureScoringEngine` | асинхронна: `supplyAsync` + `allOf` + `thenApply` |
| `VirtualThreadScoringEngine` | сучасна: `Executors.newVirtualThreadPerTaskExecutor()` |

Сценарій (`evaluateRequest(CreditRequest)`):

1. Валідація `CreditRequest` у компактному конструкторі (ІПН — 10 цифр; сума 1000.00–1000000.00; строк 1–120 міс.).
2. Паралельне опитування 3 агентств (`BureauCreditHistory`, `BankInternalScoring`, `BlacklistRegistry`)
   з блокуючою затримкою 300–700 мс (`Thread.sleep`).
3. `finalScore` = середнє арифметичне балів; якщо хоча б одне агентство повернуло `isBlacklisted == true` —
   `approved = false`, `finalScore = 0`; інакше `approved = (finalScore >= 650)`.
4. `ScoringVerdict` з `traceId = "TRACE-FIN-" + UUID` та часом обробки.

Спільна бізнес-логіка винесена в `ScoringRules`, тому бенчмарк порівнює лише модель виконання.

## Розрахунок варіанта

`V = N mod 3`, N — порядковий номер студента у списку групи (залікової книжки немає): N = 11.
`V = 11 mod 3 = 2` → **Варіант 2: Фінансовий скоринг позичальників**.

## Збирання, тести, бенчмарк

Потрібен JDK 25 (Gradle toolchain завантажить його автоматично через плагін foojay).

```bash
./gradlew build                                   # збирання + тести
./gradlew test                                    # лише тести
./gradlew run                                     # бенчмарк: 10 000 запитів, warm-up 1 000, пул 200
./gradlew run --args="10000 1000 200"             # те саме з явними параметрами [requests] [warmup] [poolSize]
```

`PerformanceBenchmarkMain` виконує warm-up (1 000 запитів), потім 10 000 паралельних запитів для кожного підходу
та виводить: загальний час, throughput (ops/sec), p50/p95/p99 latency (мс), пік платформних потоків
(`ThreadMXBean.getPeakThreadCount()`) та використання Heap (МБ).

Приклад результатів (JDK 21, хмарне середовище; на вашій машині значення відрізнятимуться) — файл
`benchmark-results-sample.txt`.
