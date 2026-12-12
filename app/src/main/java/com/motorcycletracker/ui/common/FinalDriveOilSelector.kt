package com.motorcycletracker.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory

data class FinalDriveOilOption(
    val product: OilProductEntity,
    val isVerified: Boolean?
)

fun finalDriveOilOptions(
    modelId: String?,
    oils: List<OilProductEntity>,
    compatibility: List<MotorcycleModelOilCompatibilityEntity>
): List<FinalDriveOilOption> {
    val modelCompatibility = compatibility.filter {
        it.modelId == modelId && it.category == OilCategory.FINAL_DRIVE
    }
    val compatibleIds = modelCompatibility.mapTo(mutableSetOf()) { it.oilProductId }
    return oils.filter { oil ->
        oil.category == OilCategory.FINAL_DRIVE &&
            (modelId == null || oil.id in compatibleIds)
    }.map { oil ->
        FinalDriveOilOption(
            product = oil,
            isVerified = modelCompatibility.firstOrNull { it.oilProductId == oil.id }
                ?.isVerified
        )
    }
}

@Composable
fun FinalDriveOilSelector(
    selectedOil: OilProductEntity?,
    options: List<FinalDriveOilOption>,
    testTag: String,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    actionLabelResource: Int? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Button(
            onClick = { expanded = true },
            modifier = Modifier.testTag(testTag)
        ) {
            Text(
                actionLabelResource?.let { stringResource(it) }
                    ?: selectedOil?.productName
                    ?: stringResource(R.string.label_select_oil_product)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.label_no_selected_oil)) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    modifier = Modifier.testTag("${testTag}_option_${option.product.id}"),
                    text = {
                        Text(
                            "${option.product.brand} ${option.product.productName}" +
                                if (option.isVerified == false) {
                                    " • ${stringResource(R.string.label_unverified_short)}"
                                } else {
                                    ""
                                }
                        )
                    },
                    onClick = {
                        onSelect(option.product.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
