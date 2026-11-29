package com.superdenot.powerguard.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkResult
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkVerdict
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.chargerBenchmarkDataStore by preferencesDataStore(name = "charger_benchmark_profiles")
private val PROFILES_JSON = stringPreferencesKey("profiles_json")

data class ChargerProfile(
    val id: String,
    val name: String,
    val timestampMillis: Long,
    val peakPowerW: Double,
    val peakCurrentMa: Int,
    val sustainedPowerW: Double,
    val sustainedCurrentMa: Int,
    val voltageSpreadMv: Int,
    val stabilityPercent: Int,
    val temperatureDeltaCelsius: Float,
    val startingSocPercent: Int,
    val verdictLabel: String
)

object ChargerProfileStore {
    const val MAX_PROFILES = 8
    const val MAX_NAME_LENGTH = 28

    fun observe(context: Context): Flow<List<ChargerProfile>> =
        context.chargerBenchmarkDataStore.data.map { preferences ->
            decode(preferences[PROFILES_JSON].orEmpty()).sortedWith(
                compareByDescending<ChargerProfile> { it.sustainedPowerW }
                    .thenBy { it.timestampMillis }
                    .thenBy { it.id }
            ).take(MAX_PROFILES)
        }

    suspend fun save(
        context: Context,
        name: String,
        result: ChargerBenchmarkResult,
        timestampMillis: Long = System.currentTimeMillis(),
        id: String = UUID.randomUUID().toString()
    ): ChargerProfile? {
        val normalizedName = name.trim().take(MAX_NAME_LENGTH)
        if (normalizedName.isBlank()) return null
        val profile = ChargerProfile(
            id = id,
            name = normalizedName,
            timestampMillis = timestampMillis,
            peakPowerW = result.peakPowerW,
            peakCurrentMa = result.peakCurrentMa,
            sustainedPowerW = result.sustainedPowerW,
            sustainedCurrentMa = result.sustainedCurrentMa,
            voltageSpreadMv = result.voltageSpreadMv,
            stabilityPercent = result.currentStabilityPercent.coerceIn(0, 100),
            temperatureDeltaCelsius = result.temperatureDeltaCelsius,
            startingSocPercent = result.startingSocPercent.coerceIn(0, 100),
            verdictLabel = result.verdict.label
        )
        context.chargerBenchmarkDataStore.edit { preferences ->
            val current = decode(preferences[PROFILES_JSON].orEmpty()).toMutableList()
            current.removeAll { it.id == id }
            current += profile
            preferences[PROFILES_JSON] = encode(
                current.sortedWith(
                    compareByDescending<ChargerProfile> { it.sustainedPowerW }
                        .thenBy { it.timestampMillis }
                        .thenBy { it.id }
                ).take(MAX_PROFILES)
            )
        }
        return profile
    }

    suspend fun delete(context: Context, id: String) {
        context.chargerBenchmarkDataStore.edit { preferences ->
            preferences[PROFILES_JSON] = encode(
                decode(preferences[PROFILES_JSON].orEmpty()).filterNot { it.id == id }
            )
        }
    }

    internal fun encode(profiles: List<ChargerProfile>): String =
        JSONArray().apply {
            profiles.forEach { profile ->
                put(JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("timestampMillis", profile.timestampMillis)
                    put("peakPowerW", profile.peakPowerW)
                    put("peakCurrentMa", profile.peakCurrentMa)
                    put("sustainedPowerW", profile.sustainedPowerW)
                    put("sustainedCurrentMa", profile.sustainedCurrentMa)
                    put("voltageSpreadMv", profile.voltageSpreadMv)
                    put("stabilityPercent", profile.stabilityPercent)
                    put("temperatureDeltaCelsius", profile.temperatureDeltaCelsius.toDouble())
                    put("startingSocPercent", profile.startingSocPercent)
                    put("verdictLabel", profile.verdictLabel)
                })
            }
        }.toString()

    internal fun decode(raw: String): List<ChargerProfile> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val json = JSONArray(raw)
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.optJSONObject(index) ?: continue
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
                    val name = item.optString("name").trim().take(MAX_NAME_LENGTH)
                    if (name.isBlank()) continue
                    add(
                        ChargerProfile(
                            id = id,
                            name = name,
                            timestampMillis = item.optLong("timestampMillis"),
                            peakPowerW = item.optDouble("peakPowerW").takeIf(Double::isFinite) ?: 0.0,
                            peakCurrentMa = item.optInt("peakCurrentMa"),
                            sustainedPowerW = item.optDouble("sustainedPowerW").takeIf(Double::isFinite) ?: 0.0,
                            sustainedCurrentMa = item.optInt("sustainedCurrentMa"),
                            voltageSpreadMv = item.optInt("voltageSpreadMv").coerceAtLeast(0),
                            stabilityPercent = item.optInt("stabilityPercent").coerceIn(0, 100),
                            temperatureDeltaCelsius = item.optDouble("temperatureDeltaCelsius").toFloat()
                                .takeIf(Float::isFinite) ?: 0f,
                            startingSocPercent = item.optInt("startingSocPercent").coerceIn(0, 100),
                            verdictLabel = item.optString("verdictLabel", ChargerBenchmarkVerdict.NET_NEGATIVE.label)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
