plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.compose")
}


val ciClProvider = providers.environmentVariable("CI_CL").orElse("LOCAL")
val gitShaProvider = providers.environmentVariable("GIT_SHA").orElse("dev")
val gitShaShortProvider = providers.environmentVariable("GIT_SHA_SHORT").orElse("dev")
val gitBranchProvider = providers.environmentVariable("GIT_BRANCH").orElse("local")
val buildTimeWibProvider = providers.environmentVariable("BUILD_TIME_WIB").orElse("N/A")
val ciRunIdProvider = providers.environmentVariable("CI_RUN_ID").orElse("0")

val githubShaProvider = providers.environmentVariable("GITHUB_SHA").orElse(gitShaProvider)
val githubEventNameProvider = providers.environmentVariable("GITHUB_EVENT_NAME").orElse("local")
fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Resolve each Robolectric instrumented SDK jar in its own configuration.
// Gradle resolves conflicting versions of the same module to one version when they
// share a configuration; separate configurations are required to stage API 26/34/35.
val robolectricSdkArtifacts = listOf(
    "8.0.0_r4-robolectric-r1-i7",
    "14-robolectric-10818077-i7",
    "15-robolectric-12650502-i7"
).mapIndexed { index, version ->
    val sdkConfiguration = configurations.create("robolectricSdkApi${listOf(26, 34, 35)[index]}") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    dependencies.add(
        sdkConfiguration.name,
        "org.robolectric:android-all-instrumented:$version"
    )
    version to sdkConfiguration
}
val robolectricSdkDirectory = layout.buildDirectory.dir("robolectric-sdk")
val prepareRobolectricSdk = tasks.register(
    "prepareRobolectricSdk",
    org.gradle.api.tasks.Sync::class.java
) {
    robolectricSdkArtifacts.forEach { (_, sdkConfiguration) ->
        from(sdkConfiguration)
    }
    into(robolectricSdkDirectory)
    doLast {
        val missingArtifacts = robolectricSdkArtifacts
            .map { (version, _) -> "android-all-instrumented-$version.jar" }
            .filterNot { fileName -> robolectricSdkDirectory.get().file(fileName).asFile.isFile }
        check(missingArtifacts.isEmpty()) {
            "Robolectric SDK pre-warm did not stage required artifacts: ${missingArtifacts.joinToString()}"
        }
    }
}

android {
    namespace = "com.superdenot.powerguard"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.superdenot.superdguard"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "CI_CL", buildConfigString(ciClProvider.get()))
        buildConfigField("String", "GIT_SHA", buildConfigString(gitShaProvider.get()))
        buildConfigField("String", "GIT_SHA_SHORT", buildConfigString(gitShaShortProvider.get()))
        buildConfigField("String", "GIT_BRANCH", buildConfigString(gitBranchProvider.get()))
        buildConfigField("String", "BUILD_TIME_WIB", buildConfigString(buildTimeWibProvider.get()))
        buildConfigField("String", "CI_RUN_ID", buildConfigString(ciRunIdProvider.get()))
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all {
                it.systemProperty(
                    "robolectric.dependency.dir",
                    robolectricSdkDirectory.get().asFile.absolutePath
                )
            }
        }
    }
}

dependencies {
    // Core & Coroutines
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Room Database (dengan KSP)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // WorkManager (Untuk Daily Rollup & Pembersihan Log)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // DataStore (Menyimpan Kalibrasi Sensor & Kapasitas Desain Pabrik)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Unit & Regression Testing (Room + Robolectric + Coroutines + Compose UI)
    testImplementation(platform("androidx.compose:compose-bom:2024.11.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("androidx.room:room-testing:$roomVersion")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    // Robolectric SDK artifacts are declared in independent configurations above
    // to prevent Gradle from collapsing their distinct versions.
}

tasks.withType(org.gradle.api.tasks.testing.Test::class.java).configureEach {
    dependsOn(prepareRobolectricSdk)
}


val embeddedProvenanceFile = layout.projectDirectory.file("app/src/main/assets/build-provenance.json")
val provenanceGeneratorScript = rootProject.file("scripts/create-apk-provenance.py")
val generateEmbeddedBuildProvenance = tasks.register("generateEmbeddedBuildProvenance") {
    outputs.file(embeddedProvenanceFile)
    outputs.upToDateWhen { false }
    doLast {
        val output = embeddedProvenanceFile.asFile
        output.parentFile.mkdirs()
        if (provenanceGeneratorScript.isFile) {
            project.exec {
                workingDir(rootProject.projectDir)
                commandLine("python3", provenanceGeneratorScript.absolutePath, "--embed-output", output.absolutePath)
                environment("CI_CL", ciClProvider.get())
                environment("GIT_SHA", gitShaProvider.get())
                environment("GIT_SHA_SHORT", gitShaShortProvider.get())
                environment("GIT_BRANCH", gitBranchProvider.get())
                environment("BUILD_TIME_WIB", buildTimeWibProvider.get())
                environment("CI_RUN_ID", ciRunIdProvider.get())
                environment("GITHUB_SHA", githubShaProvider.get())
                environment("GITHUB_EVENT_NAME", githubEventNameProvider.get())
            }
        } else {
            val runNumber = ciClProvider.get().removePrefix("CL").toIntOrNull() ?: 0
            val runIdNumber = ciRunIdProvider.get().toLongOrNull() ?: 0L
            val pullRequestHeadSha = if (githubEventNameProvider.get() == "pull_request") "\"${gitShaProvider.get()}\"" else "null"
            val fallback = """
                {
                  "schema_version": 1,
                  "artifact": {"file_name":"app-debug.apk","size_bytes":0,"sha256":"EMBEDDED_PRE_BUILD","github_artifact_name":"android-debug-build-set-${ciClProvider.get()}","github_artifact_id":null,"github_artifact_id_note":"Generated by Gradle fallback."},
                  "application": {"label":"Superd Guard","application_id":"com.superdenot.superdguard","gradle_namespace":"com.superdenot.powerguard","version_name":"1.0.0","version_code":1,"build_variant":"debug"},
                  "source": {"repository":"","branch":"${gitBranchProvider.get()}","git_ref":"","build_commit_sha":"${githubShaProvider.get()}","pull_request_head_sha":$pullRequestHeadSha,"event":"${githubEventNameProvider.get()}","workflow":""},
                  "ci": {"cl":"${ciClProvider.get()}","run_number":$runNumber,"run_id":$runIdNumber,"run_attempt":null,"run_url":null,"build_timestamp_utc":""},
                  "changelog": {"file":"CHANGELOG.md","latest_heading":"Unavailable"},
                  "verification": {"unit_tests":"PENDING_PRE_BUILD","assemble_debug":"PENDING_PRE_BUILD","anti_slop_ui_audit":"REPORTED_AS_SEPARATE_WORKFLOW_JOB","workflow_conclusion":"PENDING_AT_ARTIFACT_GENERATION","physical_device_qa":"NOT_RUN_BY_CI"},
                  "build_details": {"build_time_wib":"${buildTimeWibProvider.get()}","git_sha_short":"${gitShaShortProvider.get()}","last_commit_subject":"Local build","recent_commits":[],"changelog_highlight":""}
                }
            """.trimIndent()
            output.writeText(fallback)
        }
    }
}
tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(generateEmbeddedBuildProvenance)
}
