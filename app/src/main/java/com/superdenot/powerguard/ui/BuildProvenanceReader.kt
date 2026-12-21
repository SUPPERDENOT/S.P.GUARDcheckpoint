package com.superdenot.powerguard.ui

import android.content.Context
import com.superdenot.powerguard.BuildConfig
import org.json.JSONObject

internal data class BuildProvenanceInfo(
    val appLabel: String,
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val ciCl: String,
    val ciRunId: String,
    val gitSha: String,
    val gitShaShort: String,
    val gitBranch: String,
    val buildTimeWib: String,
    val metadataSource: String,
    val lastCommitSubject: String,
    val changelogHighlight: String,
    val recentCommits: List<String>
)

internal object BuildProvenanceReader {
    private const val ASSET_NAME = "build-provenance.json"

    fun read(context: Context): BuildProvenanceInfo {
        val embeddedJson = runCatching {
            context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        }.getOrNull()
        return embeddedJson?.let(::parseJson)?.copy(metadataSource = "Embedded APK Asset")
            ?: fallbackFromBuildConfig()
    }

    internal fun parseJson(json: String): BuildProvenanceInfo? = runCatching {
        val root = JSONObject(json)
        val application = requireNotNull(root.optJSONObject("application"))
        val ci = requireNotNull(root.optJSONObject("ci"))
        val source = requireNotNull(root.optJSONObject("source"))
        val details = requireNotNull(root.optJSONObject("build_details"))
        val prSha = source.optString("pull_request_head_sha").takeIf { it.isNotBlank() && it != "null" }
        val buildSha = source.optString("build_commit_sha").takeIf { it.isNotBlank() && it != "null" }
        val fullSha = prSha ?: buildSha ?: "dev"
        val recent = details.optJSONArray("recent_commits")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                array.optString(index).takeIf { it.isNotBlank() && it != "null" }
            }
        } ?: emptyList()
        BuildProvenanceInfo(
            appLabel = application.optString("label").takeIf { it.isNotBlank() } ?: "Superd Guard",
            applicationId = application.optString("application_id").takeIf { it.isNotBlank() } ?: BuildConfig.APPLICATION_ID,
            versionName = application.optString("version_name").takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME,
            versionCode = application.optInt("version_code", BuildConfig.VERSION_CODE),
            ciCl = ci.optString("cl").takeIf { it.isNotBlank() && it != "null" } ?: "LOCAL",
            ciRunId = ci.optString("run_id").takeIf { it.isNotBlank() && it != "null" } ?: "0",
            gitSha = fullSha,
            gitShaShort = details.optString("git_sha_short").takeIf { it.isNotBlank() } ?: fullSha.take(7),
            gitBranch = source.optString("branch").takeIf { it.isNotBlank() } ?: "local",
            buildTimeWib = details.optString("build_time_wib").takeIf { it.isNotBlank() } ?: "N/A",
            metadataSource = "Embedded APK Asset",
            lastCommitSubject = details.optString("last_commit_subject").takeIf { it.isNotBlank() } ?: "",
            changelogHighlight = details.optString("changelog_highlight"),
            recentCommits = recent
        )
    }.getOrNull()

    internal fun fallbackFromBuildConfig(): BuildProvenanceInfo = BuildProvenanceInfo(
        appLabel = "Superd Guard",
        applicationId = BuildConfig.APPLICATION_ID,
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        ciCl = BuildConfig.CI_CL,
        ciRunId = BuildConfig.CI_RUN_ID,
        gitSha = BuildConfig.GIT_SHA,
        gitShaShort = BuildConfig.GIT_SHA_SHORT,
        gitBranch = BuildConfig.GIT_BRANCH,
        buildTimeWib = BuildConfig.BUILD_TIME_WIB,
        metadataSource = "BuildConfig Fallback",
        lastCommitSubject = "",
        changelogHighlight = "",
        recentCommits = emptyList()
    )

    fun formatClipboardSummary(info: BuildProvenanceInfo): String = buildString {
        appendLine("Informasi Build & Version")
        appendLine("Aplikasi & Package: ${info.appLabel} (${info.applicationId})")
        appendLine("Versi: ${info.versionName} (versionCode ${info.versionCode})")
        appendLine("CI Build: ${info.ciCl} (Run ID: ${info.ciRunId})")
        appendLine("Git Commit: ${info.gitShaShort} (${info.gitSha})")
        appendLine("Branch: ${info.gitBranch}")
        appendLine("Waktu Build: ${info.buildTimeWib}")
        appendLine("Sumber Metadata: ${info.metadataSource}")
        if (info.lastCommitSubject.isNotBlank()) appendLine("Commit terakhir: ${info.lastCommitSubject}")
        appendLine("Ringkasan changelog: ${info.changelogHighlight}")
        appendLine("5 Commit Terbaru:")
        info.recentCommits.forEach { appendLine("• $it") }
    }.trim()
}
