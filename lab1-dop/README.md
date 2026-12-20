# Лабораторна робота №1. Сучасні можливості Java та Data-Oriented Programming

**Дисципліна:** Технології розробки на платформі Java
**ВНЗ:** КПІ ім. Ігоря Сікорського

## Опис проєкту

Реалізація предметної моделі «Система повідомлень» за підходом Data-Oriented Programming (DOP):

- дані — незмінні `record`-и, об'єднані `sealed interface Notification`;
- логіка — окремий клас `NotificationProcessor`;
- обробка — `switch expression` з pattern matching без `default` (вичерпність гарантує компілятор);
- формування результату — Text Blocks (`"""`).

Усі класи розміщені в пакеті `ua.kpi.comsys.dop`.

```
Notification (sealed interface)
 ├── TextMsg(String sender, String text)
 ├── ImageMsg(String sender, String url, int sizeKb)
 └── AudioMsg(String sender, int durationSeconds)
```

Валідація в конструкторах records: `sender`, `text`, `url` не можуть бути `null`/порожніми/пробільними;
`sizeKb` і `durationSeconds` мають бути `> 0` — інакше `IllegalArgumentException`.
`NotificationProcessor.process(null)` кидає `IllegalArgumentException("Notification cannot be null")`.

## Розрахунок варіанта

`V = N mod 3`, де N — порядковий номер студента у списку групи (залікової книжки немає): N = 11.

`V = 11 mod 3 = 2` → **Варіант 2: Notification**.

## Вимоги

- JDK 21+
- Maven 3.9+

## Запуск тестів

```bash
mvn test
```

Звіт покриття JaCoCo (після `mvn test`): `target/site/jacoco/index.html`.

## Структура

```
src/main/java/ua/kpi/comsys/dop/   Notification, TextMsg, ImageMsg, AudioMsg, NotificationProcessor
src/test/java/ua/kpi/comsys/dop/   NotificationProcessorTest (JUnit 5)
```
