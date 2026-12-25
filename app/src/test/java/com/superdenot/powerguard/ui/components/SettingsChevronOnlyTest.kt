package com.superdenot.powerguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class SettingsChevronTestApplication : android.app.Application()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SettingsChevronTestApplication::class)
class SettingsChevronOnlyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onlyTrailingChevronOpensEachSettingsDestination() {
        data class RowCase(val title: String, val actionLabel: String)
        val rows = listOf(
            RowCase("Persiapan Izin", "Buka Persiapan Izin"),
            RowCase("Kapasitas Baterai", "Atur Kapasitas Baterai"),
            RowCase("Peringatan & Nada", "Atur Peringatan dan Nada"),
            RowCase("Tema & Gauge", "Konfigurasi tema dan gauge")
        )
        val opened = mutableStateListOf<String>()

        composeRule.setContent {
            MaterialTheme {
                Column {
                    rows.forEach { row ->
                        SettingsChevronRow(
                            title = row.title,
                            contentDescription = row.actionLabel,
                            onClick = { opened += row.title }
                        )
                    }
                }
            }
        }

        rows.forEach { row ->
            composeRule.onNodeWithText(row.title).performTouchInput { click() }
            composeRule.runOnIdle {
                assertFalse("Title tap must not open ${row.title}", row.title in opened)
            }
        }

        rows.forEach { row ->
            composeRule.onNodeWithContentDescription(row.actionLabel).performClick()
            composeRule.runOnIdle {
                assertEquals("Chevron must open ${row.title} exactly once", 1, opened.count { it == row.title })
            }
        }
    }
}
