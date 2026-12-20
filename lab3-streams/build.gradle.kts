plugins {
    java
    jacoco
}

group = "ua.kpi.comsys"
version = "1.0.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        // Stream Gatherers (JEP 485) стабільні починаючи з Java 24; використовуємо Java 25 LTS
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
}
