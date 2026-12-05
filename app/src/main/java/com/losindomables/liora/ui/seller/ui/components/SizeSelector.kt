package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SizeSelector(
    selectedSizes: Set<String>,
    onSizeToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    availableSizes: List<String> = listOf("XS", "S", "M", "L", "XL", "Ajustable")
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Tallas disponibles",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableSizes.forEach { size ->
                FilterChip(
                    selected = selectedSizes.contains(size),
                    onClick = { onSizeToggle(size) },
                    label = { Text(size) }
                )
            }
        }
    }
}
