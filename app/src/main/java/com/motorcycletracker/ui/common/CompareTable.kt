package com.motorcycletracker.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

data class CompareTableColumn(
    val id: String,
    val title: String
)

data class CompareTableRow(
    val id: String,
    val label: String,
    val values: List<String>
)

@Composable
fun CompareTable(
    columns: List<CompareTableColumn>,
    rows: List<CompareTableRow>,
    labelColumnWidth: Int = 112,
    valueColumnWidth: Int = 196,
    modifier: Modifier = Modifier,
    testTag: String
) {
    require(rows.all { it.values.size == columns.size }) {
        "Each compare row must contain one value per column"
    }

    val horizontalScrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "",
                modifier = Modifier.width(labelColumnWidth.dp)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState)
            ) {
                columns.forEach { column ->
                    Text(
                        text = column.title,
                        modifier = Modifier
                            .width(valueColumnWidth.dp)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .testTag("${testTag}_column_${column.id}"),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = row.label,
                    modifier = Modifier
                        .width(labelColumnWidth.dp)
                        .heightIn(min = 48.dp)
                        .padding(vertical = 12.dp),
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    row.values.forEachIndexed { index, value ->
                        Text(
                            text = value,
                            modifier = Modifier
                                .width(valueColumnWidth.dp)
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                                .testTag("${testTag}_value_${row.id}_${columns[index].id}"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            HorizontalDivider()
        }
    }
}
