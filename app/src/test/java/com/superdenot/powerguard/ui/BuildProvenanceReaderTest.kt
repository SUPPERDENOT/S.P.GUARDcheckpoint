package com.superdenot.powerguard.ui

import com.superdenot.powerguard.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class BuildProvenanceReaderTestApplication : android.app.Application()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = BuildProvenanceReaderTestApplication::class)
class BuildProvenanceReaderTest {
    @Test
    fun parsesNestedEmbeddedProvenanceJson() {
        val json = """
            {
              "schema_version": 1,
              "artifact": {"file_name":"app-debug.apk","size_bytes":0,"sha256":"EMBEDDED_PRE_BUILD"},
              "application": {"label":"Superd Guard","application_id":"com.superdenot.superdguard","gradle_namespace":"com.superdenot.powerguard","version_name":"1.0.0","version_code":1},
              "source": {"branch":"feat/example","build_commit_sha":"merge-sha-1234567","pull_request_head_sha":"abcdef0123456789"},
              "ci": {"cl":"CL1878","run_id":987654321},
              "verification": {},
              "build_details": {
                "build_time_wib":"15 Dec 2026, 13:00 WIB",
                "git_sha_short":"abcdef0",
                "last_commit_subject":"Add version provenance card",
                "recent_commits":["abcdef0 Add version provenance card","1234567 Update CI"],
                "changelog_highlight":"Added embedded build identity"
              }
            }
        """.trimIndent()
        val info = BuildProvenanceReader.parseJson(json)
        assertTrue(info != null)
        assertEquals("Superd Guard", info?.appLabel)
        assertEquals("com.superdenot.superdguard", info?.applicationId)
        assertEquals("1.0.0", info?.versionName)
        assertEquals(1, info?.versionCode)
        assertEquals("CL1878", info?.ciCl)
        assertEquals("987654321", info?.ciRunId)
        assertEquals("abcdef0123456789", info?.gitSha)
        assertEquals("abcdef0", info?.gitShaShort)
        assertEquals("feat/example", info?.gitBranch)
        assertEquals("15 Dec 2026, 13:00 WIB", info?.buildTimeWib)
        assertEquals("Add version provenance card", info?.lastCommitSubject)
        assertEquals(2, info?.recentCommits?.size)
    }

    @Test
    fun invalidOrIncompleteJsonReturnsNullForBuildConfigFallback() {
        assertNull(BuildProvenanceReader.parseJson("{not-json"))
        assertNull(BuildProvenanceReader.parseJson("""{"application":{}}"""))
    }

    @Test
    fun fallbackUsesGeneratedBuildConfigIdentityAndEnvironmentFields() {
        val info = BuildProvenanceReader.fallbackFromBuildConfig()
        assertEquals(BuildConfig.APPLICATION_ID, info.applicationId)
        assertEquals(BuildConfig.VERSION_NAME, info.versionName)
        assertEquals(BuildConfig.VERSION_CODE, info.versionCode)
        assertEquals(BuildConfig.CI_CL, info.ciCl)
        assertEquals(BuildConfig.CI_RUN_ID, info.ciRunId)
        assertEquals(BuildConfig.GIT_SHA, info.gitSha)
        assertEquals(BuildConfig.GIT_SHA_SHORT, info.gitShaShort)
        assertEquals(BuildConfig.GIT_BRANCH, info.gitBranch)
        assertEquals("BuildConfig Fallback", info.metadataSource)
    }

    @Test
    fun missingCommitSubjectIsEmptyAndOmittedFromClipboardSummary() {
        val json = """
            {
              "application": {"label":"Superd Guard","application_id":"com.superdenot.superdguard","version_name":"1.0.0","version_code":1},
              "ci": {"cl":"CL1","run_id":1},
              "source": {"branch":"test","build_commit_sha":"abcdef0123456789"},
              "build_details": {"last_commit_subject":"", "recent_commits":[]}
            }
        """.trimIndent()
        val info = requireNotNull(BuildProvenanceReader.parseJson(json))
        assertEquals("", info.lastCommitSubject)
        assertTrue(!BuildProvenanceReader.formatClipboardSummary(info).contains("Commit terakhir:"))
    }

    @Test
    fun clipboardSummaryContainsBuildIdentityAndRecentCommits() {
        val info = BuildProvenanceReader.fallbackFromBuildConfig().copy(
            ciCl = "CL1878",
            gitSha = "abcdef0123456789",
            gitShaShort = "abcdef0",
            recentCommits = listOf("abcdef0 Add version provenance card")
        )
        val summary = BuildProvenanceReader.formatClipboardSummary(info)
        assertTrue(summary.contains("CL1878"))
        assertTrue(summary.contains("abcdef0"))
        assertTrue(summary.contains("Add version provenance card"))
        assertTrue(summary.contains("BuildConfig Fallback"))
    }
}
