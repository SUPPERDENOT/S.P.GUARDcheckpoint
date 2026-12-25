package com.superdenot.powerguard.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkEvaluator
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkSample
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class ChargerProfileStoreTest {
    private lateinit var context: Context

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        ChargerProfileStore.observe(context).first().forEach { ChargerProfileStore.delete(context, it.id) }
    }

    private fun result(currentMa: Int): com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkResult =
        ChargerBenchmarkEvaluator.evaluate(
            (0 until 30).map {
                ChargerBenchmarkSample(it * 1_000L, currentMa, 4_000, 32f, true)
            },
            35
        )

    @Test
    fun profilesPersistAndSortBySustainedPowerDescending() = runBlocking {
        ChargerProfileStore.save(context, "Low", result(1_000), timestampMillis = 1L, id = "low")
        ChargerProfileStore.save(context, "High", result(2_500), timestampMillis = 2L, id = "high")
        ChargerProfileStore.save(context, "Mid", result(1_500), timestampMillis = 3L, id = "mid")

        val profiles = ChargerProfileStore.observe(context).first()
        assertEquals(listOf("high", "mid", "low"), profiles.map { it.id })
        assertEquals("High", profiles.first().name)
    }

    @Test
    fun eightProfileCapRetainsTopEightAndNamesDoNotCollide() = runBlocking {
        repeat(10) { index ->
            ChargerProfileStore.save(
                context,
                name = "Same name",
                result = result(1_000 + index * 100),
                timestampMillis = index.toLong(),
                id = "profile-" + index
            )
        }
        val profiles = ChargerProfileStore.observe(context).first()
        assertEquals(8, profiles.size)
        assertEquals("profile-9", profiles.first().id)
        assertEquals("profile-2", profiles.last().id)
        assertEquals(8, profiles.map { it.id }.distinct().size)
        assertTrue(profiles.all { it.name == "Same name" })
    }

    @Test
    fun deletingOneDuplicateNameUsesUniqueIdOnly() = runBlocking {
        val first = ChargerProfileStore.save(context, "Kabel", result(1_000), id = "first")!!
        val second = ChargerProfileStore.save(context, "Kabel", result(2_000), id = "second")!!
        assertNotEquals(first.id, second.id)
        ChargerProfileStore.delete(context, first.id)
        val remaining = ChargerProfileStore.observe(context).first()
        assertEquals(listOf("second"), remaining.map { it.id })
    }

    @Test
    fun namesAreTrimmedAndLimitedToTwentyEightCharacters() = runBlocking {
        val saved = ChargerProfileStore.save(context, "  " + "A".repeat(40) + "  ", result(1_500), id = "name")!!
        assertEquals(28, saved.name.length)
    }
}
