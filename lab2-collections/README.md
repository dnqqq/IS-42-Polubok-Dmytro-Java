# Лабораторна робота №2. Gradle та Java Collections Framework

**Дисципліна:** Технології розробки на платформі Java
**ВНЗ:** КПІ ім. Ігоря Сікорського

## Опис проєкту

Gradle-проєкт (Kotlin DSL) із Version Catalog (`gradle/libs.versions.toml`) та класом
`WordCounter` — частотним аналізатором тексту, який використовує лише стандартний `java.util.*`.

- `Map<String, Integer> countWords(List<String> textLines)` — слово → кількість входжень;
- `Set<String> getUniqueWords(List<String> textLines)` — множина унікальних слів.

Правила: слово — послідовність латинських літер і цифр; регістр нижній; порожні слова ігноруються;
`textLines == null` → `IllegalArgumentException("textLines cannot be null")`.
Усі класи — у пакеті `ua.kpi.comsys.collections`.

## Розрахунок варіанта

`V = N mod 3`, N — порядковий номер студента у списку групи (залікової книжки немає): N = 11.
`V = 11 mod 3 = 2` → **Варіант 2: Частотний аналізатор тексту (`WordCounter`)**.

## Збирання та тести

Потрібен JDK 21+ (Gradle Wrapper завантажить Gradle самостійно).

```bash
./gradlew build   # збирання + тести
./gradlew test    # лише тести
```

Звіт покриття JaCoCo: `build/reports/jacoco/test/html/index.html`.
Версії залежностей (JUnit 5) керуються через `gradle/libs.versions.toml`.
