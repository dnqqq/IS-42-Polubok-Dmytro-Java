# Лабораторна робота №3. Нескінченні потоки, Optional та Stream Gatherers

**Дисципліна:** Технології розробки на платформі Java
**ВНЗ:** КПІ ім. Ігоря Сікорського

## Опис проєкту

Сервіс `SecurityLogAnalyzer` обробляє (можливо нескінченні) потоки `Stream<SecurityLog>` у пакеті
`ua.kpi.comsys.streams`:

| Метод | Реалізація |
|-------|------------|
| `Optional<SecurityLog> findFirstCriticalEvent(Stream)` | `filter` + `findFirst` (коротке замикання), результат у `Optional` |
| `List<SecurityLog> getLogsBeforeDeadline(Stream, LocalDateTime)` | `takeWhile(timestamp < deadline)` |
| `List<String> detectIpBursts(Stream, int burstThreshold, int maxIpsToReport)` | кастомний стейтфул `Gatherer` (`Gatherer.ofSequential`) зі станом `BurstTracker` |

`null` у `stream`/`deadline` та некоректні `burstThreshold`, `maxIpsToReport` (`<= 0`) →
`IllegalArgumentException`.

Тести використовують нескінченні джерела (`Stream.iterate`, `Stream.generate`) та `@Timeout(2)`,
що підтверджує відсутність блокування.

## Розрахунок варіанта

`V = N mod 3`, N — порядковий номер студента у списку групи (залікової книжки немає): N = 11.
`V = 11 mod 3 = 2` → **Варіант 2: Обробка безпекових подій**.

## Збирання та тести

Потрібен JDK 25 (Stream Gatherers стабільні з Java 24). Якщо його немає, Gradle toolchain
(плагін foojay) завантажить його автоматично.

```bash
./gradlew build
./gradlew test
```

Звіт покриття JaCoCo: `build/reports/jacoco/test/html/index.html`.
