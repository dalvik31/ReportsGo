package com.epacheco.reports.compose_reformat.general_components.dialogs


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.ButtonItem

/**
 * Diálogo con los montos de donación.
 * El título y el precio de cada opción vienen de Play Console, así que
 * si cambias el precio ahí, aquí se refleja solo.
 */
@Composable
fun DonateDialog(
    products: List<ProductDetails>,
    isLoading: Boolean,
    onProductSelected: (ProductDetails) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.donate_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.donate_subtitle))
                Spacer(modifier = Modifier.height(16.dp))
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                } else if (products.isEmpty()) {
                    Text(text = stringResource(R.string.donate_unavailable))
                } else {
                    products.forEach { product ->
                        val price = product.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
                        ButtonItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            textButton = "${product.title} — $price",
                            onButtonClicked = { onProductSelected(product) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        },
    )
}