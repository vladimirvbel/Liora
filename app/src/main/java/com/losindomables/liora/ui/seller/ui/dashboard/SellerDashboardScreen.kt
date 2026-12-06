package com.losindomables.liora.ui.seller.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.theme.LioraBlack
import com.losindomables.liora.ui.theme.LioraCoral
import com.losindomables.liora.ui.theme.LioraGold
import com.losindomables.liora.ui.theme.LioraRose
import com.losindomables.liora.ui.theme.LioraTheme

/**
 * Panel principal del vendedor alineado al prototipo Figma ("Subir") y al Issue #29.
 * Solo emite callbacks de navegación y cierre de sesión.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerDashboardScreen(
    onLogoutClick: () -> Unit,
    onNewProduct: () -> Unit,
    onNewCourse: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LioraCoral,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Subir",
                        fontWeight = FontWeight.SemiBold,
                        color = LioraBlack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LioraCoral
                ),
                actions = {
                    IconButton(onClick = onLogoutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión",
                            tint = LioraBlack
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Hola, ¿qué deseas crear hoy?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = LioraBlack
            )

            Text(
                text = "Selecciona una opción para empezar",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF5D5353)
            )

            Spacer(modifier = Modifier.height(4.dp))

            SellerActionCard(
                title = "Subir Prenda",
                subtitle = "Añade ropa, accesorios y detalles de tus confecciones a la tienda",
                icon = Icons.Default.Checkroom,
                accentColor = LioraRose.copy(alpha = 0.5f),
                onClick = onNewProduct
            )

            SellerActionCard(
                title = "Subir nuevo curso",
                subtitle = "Comparte tus lecciones, patrones y conocimientos con la comunidad",
                icon = Icons.Default.School,
                accentColor = LioraGold.copy(alpha = 0.35f),
                onClick = onNewCourse
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SellerActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LioraBlack,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = LioraBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5D5353)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = LioraBlack
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SellerDashboardScreenPreview() {
    LioraTheme {
        SellerDashboardScreen(
            onLogoutClick = {},
            onNewProduct = {},
            onNewCourse = {}
        )
    }
}
