package com.motorcycletracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluation
import com.motorcycletracker.domain.notification.RegistrationExpiryStatus
import com.motorcycletracker.ui.theme.StatusDueContent
import com.motorcycletracker.ui.theme.StatusDueContainer
import com.motorcycletracker.ui.theme.StatusOverdueContent
import com.motorcycletracker.ui.theme.StatusOverdueContainer

@Composable
fun DocumentExpiryStrip(
    evaluation: RegistrationExpiryEvaluation,
    soonMessage: Int,
    overdueMessage: Int,
    updateAction: Int,
    buttonTag: String,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isExpired = evaluation.status == RegistrationExpiryStatus.EXPIRED
    val days = evaluation.daysUntilExpiry ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = if (isExpired) StatusOverdueContainer else StatusDueContainer,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                if (isExpired) overdueMessage else soonMessage,
                if (isExpired) -days else days
            ),
            color = if (isExpired) StatusOverdueContent else StatusDueContent,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onUpdate,
            modifier = Modifier.testTag(buttonTag)
        ) {
            Text(stringResource(updateAction))
        }
    }
}
