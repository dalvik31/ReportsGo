package com.epacheco.reports.compose_reformat.general_components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.epacheco.reports.compose_reformat.model.products.Product
import com.epacheco.reports.compose_reformat.ui.theme.Black
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import com.epacheco.reports.compose_reformat.ui.theme.White
import com.epacheco.reports.compose_reformat.utils.extensions.stockColor
import com.epacheco.reports.compose_reformat.utils.extensions.toColor
import com.epacheco.reports.compose_reformat.utils.extensions.toCurrencyFormat

@Composable
fun ProductItem(
    product: Product,
    onProductClick: (Product) -> Unit
) {
    // Tinte del color del producto; gris si no hay código válido.
    val tintColor = product.productColorCode
        .substringBefore(",")
        .trim()
        .takeIf { it.isNotEmpty() }
        ?.let { code ->
            runCatching {
                (if (code.startsWith("#")) code else "#$code").toColor()
            }.getOrNull()
        } ?: Color.Gray

    Card(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .padding(bottom = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                onProductClick.invoke(product)
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardColors(
            contentColor = MaterialTheme.colorScheme.onBackground,
            containerColor = Color.Transparent,
            disabledContentColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        )
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.35f),
                                tintColor.copy(alpha = 0.15f)
                            )
                        )
                    )
            ) {
                Image(
                    painter = rememberAsyncImagePainter(product.urlImage),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 5f)
                )

                // Badge de stock: punto de color + número, translúcido.
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(product.inStock.stockColor())
                    )
                    Text(
                        text = product.inStock.toString(),
                        modifier = Modifier.padding(start = 6.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Precio en pill negra flotante abajo a la derecha.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Black)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = product.productPriceSale.toCurrencyFormat(),
                        color = White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = product.productName.replaceFirstChar { it.uppercase() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 10.dp, end = 4.dp),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val detail = listOf(
                product.getSize(),
                product.productColor.ifEmpty { product.color },
                product.productType
            ).filter { it.isNotBlank() }.joinToString(" · ")

            if (detail.isNotEmpty()) {
            }
        }
    }
}

@Preview
@Composable
fun FavoriteCollectionElementPreview() {
    ReportsGoTheme {
        ProductItem(
            Product(
                productName = "Producto",
                inStock = 0,
                productSize = "Mediano",
                productColor = "Rojo",
                productColorCode = "#FF3B30",
                productType = "Mujer",
                productPriceSale = 299.0
            )
        ) {

        }
    }

}
