package com.superdenot.powerguard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Settings navigation row with one interactive surface: the trailing 48dp chevron.
 * The card, title, and optional supporting/value text are deliberately non-clickable.
 */
@Composable
internal fun SettingsChevronRow(
    title: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingValue: String? = null,
    supportingText: List<String> = emptyList(),
    cornerRadius: Dp = 14.dp,
    verticalPadding: Dp = 2.dp,
    horizontalEndPadding: Dp = 6.dp,
    rowSpacing: Dp = 8.dp,
    titleFontWeight: FontWeight = FontWeight.SemiBold
) {
    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                start = 14.dp,
                end = horizontalEndPadding,
                top = verticalPadding,
                bottom = verticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(title, fontWeight = titleFontWeight)
                supportingText.forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            trailingValue?.let { value ->
                Text(
                    value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PowerChevronButton(
                onClick = onClick,
                contentDescription = contentDescription
            )
        }
    }
}
