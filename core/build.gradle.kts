import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo :core — Kotlin PURO (RNF02). Nenhuma dependência de Android, Compose, Room ou Retrofit.
plugins {
    alias(libs.plugins.kotlin.jvm)
    jacoco
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports { xml.required.set(true); html.required.set(true) }
}

// RNF04: meta de 90% de cobertura de linhas nos motores matemáticos (pacote engine).
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    classDirectories.setFrom(
        files(classDirectories.files.map {
            fileTree(it) { include("br/ufu/facom/pondera/core/engine/**") }
        })
    )
    violationRules {
        rule { limit { counter = "LINE"; minimum = "0.90".toBigDecimal() } }
    }
}
tasks.check { dependsOn(tasks.jacocoTestCoverageVerification) }
