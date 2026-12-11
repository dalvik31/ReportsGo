package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.select_orders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.Loader
import com.epacheco.reports.compose_reformat.general_components.dialogs.ReportsDialog
import com.epacheco.reports.compose_reformat.general_components.dialogs.ReportsInfoDialog
import com.epacheco.reports.compose_reformat.model.orders.Order
import com.epacheco.reports.compose_reformat.model.orders.Season
import com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.main_orders.OrdersMainUiIntent
import com.epacheco.reports.compose_reformat.ui.theme.FallColor
import com.epacheco.reports.compose_reformat.ui.theme.SpringColor
import com.epacheco.reports.compose_reformat.ui.theme.White
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.SeasonUtils

@Composable
fun SelectOrderScreen(
    selectOrdersViewModel: SelectOrdersViewModel = hiltViewModel<SelectOrdersViewModel>(),
    onOrderMainSelected: ((String, Season?, String, String?) -> Unit)? = null,
    clientId: String? = null,
    orderListSelected: List<Order>? = null,
    orderMainId: String? = null,
    onBackPressed: (() -> Unit)? = null,
) {
    val uiState by selectOrdersViewModel.uiState.collectAsState()
    var showInfoDialog by remember { mutableStateOf(false) }
    var orderMainIdSelected by rememberSaveable { mutableStateOf("") }


    var showInfoMoveOrdersDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        selectOrdersViewModel.handleIntent(SelectOrdersUiIntent.SetOrderMainId(orderMainId))
        selectOrdersViewModel.handleIntent(SelectOrdersUiIntent.LoadSelectOrders)
    }

    SelectOrderView(
        clientOrders = uiState.orderMainList, onBackPressed = {
            onBackPressed?.invoke()
        }, onOrderSelected = { order ->
            clientId?.let {
                onOrderMainSelected?.invoke(order.orderId, order.orderSeason, order.nameOrder, it)
            } ?: run {
                orderMainIdSelected = order.orderId
                showInfoMoveOrdersDialog = true
            }

        },
        onCreateOrderClick = {
            showInfoDialog = true
        },
        selectOrderMode = clientId.isNullOrEmpty() && !orderListSelected.isNullOrEmpty()
    )
    if (uiState.isLoading) {
        Loader(false)
    }

    uiState.errorMessage?.let { msgError ->
        ReportsDialog(
            imgDialog = R.drawable.ic_error,
            confirmButtonText = stringResource(R.string.btn_ok),
            dialogSubTitle = msgError,
            onConfirmation = {
                selectOrdersViewModel.handleIntent(SelectOrdersUiIntent.HideDialogs)
            })
    }

    if (showInfoDialog) {
        // Diseño como iOS: hojita de temporada, nombre sugerido y crear.
        val currentSeason = SeasonUtils.getSeason()
        val seasonColor = when (currentSeason) {
            Season.FALL -> FallColor
            Season.SPRING -> SpringColor
        }
        Dialog(onDismissRequest = { showInfoDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Eco,
                        contentDescription = null,
                        tint = seasonColor,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = stringResource(R.string.title_season),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(seasonColor)
                        )
                        Text(
                            text = when (currentSeason) {
                                Season.FALL -> stringResource(R.string.season_fall)
                                Season.SPRING -> stringResource(R.string.season_spring)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = DateUtils.suggestedMainOrderName(DateUtils.now()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showInfoDialog = false
                            selectOrdersViewModel.handleIntent(
                                SelectOrdersUiIntent.CreateOrderMain
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.btn_create_order_list),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text(text = stringResource(R.string.btn_cancel))
                    }
                }
            }
        }

    }
    /* if (showInfoDialog) {
         val currentSeason = SeasonUtils.getSeason()
         ReportsInfoDialog(
             dialogTitle = stringResource(R.string.title_season),
             lottieAnimation = when (currentSeason) {
                 Season.FALL -> R.raw.shopping_fall
                 Season.SPRING -> R.raw.shopping_spring
             },
             background = White,
             dialogSubTitle = when (currentSeason) {
                 Season.FALL -> stringResource(R.string.season_fall)
                 Season.SPRING -> stringResource(R.string.season_spring)
             },
             onDismissRequest = {
                 showInfoDialog = false
             },
             onConfirmation = {
                 showInfoDialog = false
                 selectOrdersViewModel.handleIntent(SelectOrdersUiIntent.CreateOrderMain)
             },
             confirmButtonText = stringResource(R.string.btn_create_order_list),
             iconDialog = when (currentSeason) {
                 Season.FALL -> R.drawable.ic_snow
                 Season.SPRING -> R.drawable.ic_sun
             },
         )
     }*/

    if (showInfoMoveOrdersDialog) {
        ReportsInfoDialog(
            dialogTitle = stringResource(R.string.option_info),
            background = White,
            dialogSubTitle = "¿Estas seguro de mover los pedidos ${orderListSelected?.size} a otra lista?",
            onDismissRequest = {
                showInfoMoveOrdersDialog = false
            },
            onConfirmation = {
                showInfoMoveOrdersDialog = false
                selectOrdersViewModel.moveOrders(
                    orderListSelected ?: emptyList(),
                    orderMainIdSelected ?: ""
                )
            },
            confirmButtonText = stringResource(R.string.move),
        )
    }

    uiState.successMessage?.let {

        ReportsDialog(
            imgDialog = R.drawable.ic_notfication,
            dialogTitle = stringResource(R.string.option_info),
            dialogSubTitle = it,
            confirmButtonText = stringResource(R.string.btn_ok),
            closeAutomatically = true,
            onConfirmation = {
                selectOrdersViewModel.handleIntent(SelectOrdersUiIntent.HideDialogs)
                onBackPressed?.invoke()
            }
        )


    }
}

