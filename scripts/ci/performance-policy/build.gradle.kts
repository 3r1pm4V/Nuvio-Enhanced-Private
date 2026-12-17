plugins {
    kotlin("jvm") version "2.4.10"
}

repositories {
    mavenCentral()
}

val repositoryRoot = rootProject.projectDir.resolve("../../..")

kotlin {
    jvmToolchain(17)
    sourceSets.named("main") {
        kotlin.srcDir(repositoryRoot.resolve("composeApp/src/commonMain/kotlin/com/nuvio/app/core/performance"))
        kotlin.include("**/DevicePerformanceBudget.kt")
    }
    sourceSets.named("test") {
        kotlin.srcDir(repositoryRoot.resolve("composeApp/src/commonTest/kotlin/com/nuvio/app/core/performance"))
        kotlin.include("**/DevicePerformancePolicyTest.kt")
    }
}

dependencies {
    // DevicePerformanceBudget uses MutableStateFlow; the policy itself is pure Kotlin.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(kotlin("test-junit"))
}

tasks.test {
    useJUnit()
    filter {
        includeTestsMatching("com.nuvio.app.core.performance.DevicePerformancePolicyTest")
        isFailOnNoMatchingTests = true
    }
    testLogging {
        events("passed", "failed", "skipped")
    }
}
