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
        kotlin.srcDir(repositoryRoot.resolve("composeApp/src/commonMain/kotlin/com/nuvio/app/features/cloudstream"))
        kotlin.include("**/DevicePerformanceBudget.kt", "**/Cs3ResumeMatchPolicy.kt", "**/Cs3PluginSyncPolicy.kt")
    }
    sourceSets.named("test") {
        kotlin.srcDir(repositoryRoot.resolve("composeApp/src/commonTest/kotlin/com/nuvio/app/core/performance"))
        kotlin.srcDir(repositoryRoot.resolve("composeApp/src/commonTest/kotlin/com/nuvio/app/features/cloudstream"))
        kotlin.include("**/DevicePerformancePolicyTest.kt", "**/Cs3ResumeMatchPolicyTest.kt", "**/Cs3PluginSyncPolicyTest.kt")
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
        includeTestsMatching("com.nuvio.app.features.cloudstream.Cs3ResumeMatchPolicyTest")
        includeTestsMatching("com.nuvio.app.features.cloudstream.Cs3PluginSyncPolicyTest")
        isFailOnNoMatchingTests = true
    }
    testLogging {
        events("passed", "failed", "skipped")
    }
}
