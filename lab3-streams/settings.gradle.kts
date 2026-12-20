plugins {
    // Автоматично завантажує JDK 25 (потрібен для java.util.stream.Gatherer), якщо його немає локально
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "lab3-streams"
