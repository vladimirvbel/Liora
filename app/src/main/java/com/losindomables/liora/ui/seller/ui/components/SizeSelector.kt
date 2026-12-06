package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraCoral
import com.losindomables.liora.ui.theme.LioraRose

/**
 * Selector multi-selección de tallas con chips tipo píldora dentro de tarjeta blanca.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SizeSelector(
    selectedSizes: Set<String>,
    onSizeToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    availableSizes: List<String> = listOf("XS", "S", "M", "L", "XL", "Ajustable")
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, Color(0xFFEBE3E3))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Tallas disponibles",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableSizes.forEach { size ->
                    val isSelected = selectedSizes.contains(size)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSizeToggle(size) },
                        label = { Text(size) },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = LioraCoral,
                            labelColor = LioraBlack,
                            selectedContainerColor = LioraRose,
                            selectedLabelColor = LioraBlack
                        )
                    )
                }
            }
        }
    }
}
