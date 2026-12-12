package com.motorcycletracker.ui.garage

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.oil.OilChangeStatus
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.ui.theme.StatusAttentionContainer
import com.motorcycletracker.ui.theme.StatusAttentionContent
import com.motorcycletracker.ui.theme.StatusDueContainer
import com.motorcycletracker.ui.theme.StatusDueContent
import com.motorcycletracker.ui.theme.StatusOkContainer
import com.motorcycletracker.ui.theme.StatusOkContent
import com.motorcycletracker.ui.theme.StatusOverdueContainer
import com.motorcycletracker.ui.theme.StatusOverdueContent
import com.motorcycletracker.ui.theme.StatusUnknownContainer
import com.motorcycletracker.ui.theme.StatusUnknownContent
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
private val INDONESIAN_LOCALE = Locale.forLanguageTag("id-ID")

fun formatEpochDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(TIMESTAMP_FORMATTER)

fun formatIdr(amountIdr: Long): String {
    val formatted = NumberFormat.getNumberInstance(INDONESIAN_LOCALE).format(amountIdr)
    return "Rp $formatted"
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ScheduleSourceBadge(source: ScheduleSource) {
    val label = when (source) {
        ScheduleSource.MANUFACTURER -> stringResource(R.string.source_manufacturer)
        ScheduleSource.GENERIC -> stringResource(R.string.source_generic)
        ScheduleSource.CUSTOM -> stringResource(R.string.source_custom)
    }
    val (bg, fg) = when (source) {
        ScheduleSource.MANUFACTURER -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ScheduleSource.GENERIC -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ScheduleSource.CUSTOM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    StatusBadge(text = label, containerColor = bg, contentColor = fg)
}

@Composable
fun ScheduleStatusBadge(
    status: ScheduleStatus,
    modifier: Modifier = Modifier
) {
    val label = when (status) {
        ScheduleStatus.OVERDUE -> stringResource(R.string.status_overdue)
        ScheduleStatus.NEED_ATTENTION -> stringResource(R.string.oil_status_need_attention)
        ScheduleStatus.DUE_SOON -> stringResource(R.string.status_due_soon)
        ScheduleStatus.OK -> stringResource(R.string.status_ok)
        ScheduleStatus.UNKNOWN_BASELINE -> stringResource(R.string.status_unknown_baseline)
    }
    val (bg, fg) = when (status) {
        ScheduleStatus.OVERDUE -> StatusOverdueContainer to StatusOverdueContent
        ScheduleStatus.NEED_ATTENTION -> StatusAttentionContainer to StatusAttentionContent
        ScheduleStatus.DUE_SOON -> StatusDueContainer to StatusDueContent
        ScheduleStatus.OK -> StatusOkContainer to StatusOkContent
        ScheduleStatus.UNKNOWN_BASELINE -> StatusUnknownContainer to StatusUnknownContent
    }
    StatusBadge(
        text = label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
fun OilChangeStatusBadge(status: OilChangeStatus) {
    val label = when (status) {
        OilChangeStatus.GOOD -> stringResource(R.string.oil_status_good)
        OilChangeStatus.NEED_CHANGE -> stringResource(R.string.oil_status_need_change)
        OilChangeStatus.NEED_ATTENTION -> stringResource(R.string.oil_status_need_attention)
        OilChangeStatus.OVERDUE -> stringResource(R.string.oil_status_overdue)
        OilChangeStatus.UNKNOWN_BASELINE -> stringResource(R.string.oil_status_unknown)
    }
    val (bg, fg) = when (status) {
        OilChangeStatus.GOOD -> StatusOkContainer to StatusOkContent
        OilChangeStatus.NEED_CHANGE -> StatusDueContainer to StatusDueContent
        OilChangeStatus.NEED_ATTENTION -> StatusAttentionContainer to StatusAttentionContent
        OilChangeStatus.OVERDUE -> StatusOverdueContainer to StatusOverdueContent
        OilChangeStatus.UNKNOWN_BASELINE -> StatusUnknownContainer to StatusUnknownContent
    }
    StatusBadge(text = label, containerColor = bg, contentColor = fg)
}

@Composable
fun InspectionOutcomeBadge(outcome: InspectionOutcome) {
    val label = when (outcome) {
        InspectionOutcome.GOOD -> stringResource(R.string.outcome_good)
        InspectionOutcome.NEEDS_ATTENTION -> stringResource(R.string.outcome_needs_attention)
        InspectionOutcome.REPLACE_REQUIRED -> stringResource(R.string.outcome_replace_required)
    }
    val (bg, fg) = when (outcome) {
        InspectionOutcome.GOOD -> StatusOkContainer to StatusOkContent
        InspectionOutcome.NEEDS_ATTENTION -> StatusDueContainer to StatusDueContent
        InspectionOutcome.REPLACE_REQUIRED -> StatusOverdueContainer to StatusOverdueContent
    }
    StatusBadge(text = label, containerColor = bg, contentColor = fg)
}
