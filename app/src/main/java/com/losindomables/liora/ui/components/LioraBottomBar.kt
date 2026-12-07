package com.losindomables.liora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

data class BottomNavItem(
    val title: String,
    val iconResId: Int, // Cambiado de ImageVector a Int (Recurso Drawable)
    val route: String
)

@Composable
fun LioraBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (String) -> Unit
) {
    val isDark = isSystemInDarkTheme()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(top = 12.dp, bottom = 12.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                
                // Colores adaptativos según el diseño de Figma
                val strokeColor = Color(0xFFE49F9F) // Rosado más oscuro para el borde
                
                val contentColor = if (isSelected) {
                    Color.White // Pasa a blanco cuando está onpush
                } else {
                    if (isDark) Color(0xFFAAAAAA) else Color(0xFF9F9F9F) // Gris en default (adaptado claro/oscuro)
                }

                val itemModifier = if (isSelected) {
                    Modifier
                        .shadow(4.dp, RoundedCornerShape(16.dp)) // Dropshadow de 4px
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) // Fondo píldora
                        .border(2.dp, strokeColor, RoundedCornerShape(16.dp)) // Stroke rosado más oscuro
                } else {
                    Modifier.clip(RoundedCornerShape(16.dp))
                }

                Box(
                    modifier = itemModifier
                        .clickable { onItemClick(item.route) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = item.iconResId),
                            contentDescription = item.title,
                            tint = contentColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
