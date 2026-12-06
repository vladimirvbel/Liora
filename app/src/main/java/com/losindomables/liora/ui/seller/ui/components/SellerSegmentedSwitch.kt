package com.losindomables.liora.ui.seller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraRose

enum class SellerFormTab { PRODUCT, COURSE }

/**
 * Selector tipo píldora para alternar entre "Subir Prenda" y "Subir Curso",
 * alineado al prototipo Figma.
 */
@Composable
fun SellerSegmentedSwitch(
    selectedTab: SellerFormTab,
    onSelectProduct: () -> Unit,
    onSelectCourse: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = Color(0xFFFAF6F6),
        border = BorderStroke(1.dp, Color(0xFFE7DADA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            SegmentedTabItem(
                label = "Subir Prenda",
                selected = selectedTab == SellerFormTab.PRODUCT,
                onClick = onSelectProduct,
                modifier = Modifier.weight(1f)
            )
            SegmentedTabItem(
                label = "Subir Curso",
                selected = selectedTab == SellerFormTab.COURSE,
                onClick = onSelectCourse,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) LioraRose.copy(alpha = 0.85f) else Color.Transparent)
            .clickable(enabled = !selected, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = LioraBlack
        )
    }
}
