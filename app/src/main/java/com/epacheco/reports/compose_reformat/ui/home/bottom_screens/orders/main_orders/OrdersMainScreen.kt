package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.main_orders

import android.widget.Toast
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.dialogs.ReportsDialog
import com.epacheco.reports.compose_reformat.model.orders.Season
import com.epacheco.reports.compose_reformat.ui.theme.FallColor
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import com.epacheco.reports.compose_reformat.ui.theme.SpringColor
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.DateUtils.FORMAT_DATE7
import com.epacheco.reports.compose_reformat.utils.SeasonUtils
import kotlinx.coroutines.flow.collectLatest


@Composable
fun OrdersMainScreen(
    ordersMainViewModel: OrdersMainViewModel = hiltViewModel<OrdersMainViewModel>(),
    onNavigateToElementsMain
    : ((String, Season?, String, String) -> Unit)? = null,
    onNavigateToProfile: (() -> Unit)? = null,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentState = lifecycleOwner.lifecycle.currentState
    val uiState by ordersMainViewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showDialogCreateOrder by remember { mutableStateOf(false) }

    var showDialogConfirmDeleteOrder by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (currentState.isAtLeast(Lifecycle.State.CREATED)) {
            ordersMainViewModel.handleIntent(OrdersMainUiIntent.LoadMainOrders)
        }
    }

    LaunchedEffect(ordersMainViewModel) {
        ordersMainViewModel.effectFlow.collectLatest { effect ->
            when (effect) {
                is OrdersMainUiEffect.NavigateToElementsMain -> {
                    onNavigateToElementsMain?.invoke(
                        effect.orderMainId,
                        effect.orderSeason,
                        effect.orderNameMain,
                        effect.dateOrderMain
                    )
                }
            }
        }
    }

    OrderMainView(
        orderMainMainList = uiState.orderMains,
        onNavigateToProfile = { onNavigateToProfile?.invoke() },
        onOrderClick = {
            ordersMainViewModel.handleIntent(
                OrdersMainUiIntent.GoToListOrders(
                    it.orderId.ifEmpty { it.dateOrder },
                    it.orderSeason,
                    it.nameOrder,
                    it.geProgressList(),
                    dateOrderMain = it.dateOrder
                )
            )
        },
        isRefreshing = uiState.isLoading,
        onCreateOrderMainClick = {
            ordersMainViewModel.onValueInputListChanged(input = "")
            showDialogCreateOrder = true
        },
        onDeleteOrderClick = { orderMain ->
            showDialogConfirmDeleteOrder = true
            ordersMainViewModel.onSetOrderMainIdToDelete(orderMain)
        },
        onUpdateStatusOrderClick = {
            ordersMainViewModel.handleIntent(
                OrdersMainUiIntent.UpdateStatusMainList(
                    it.orderId.ifEmpty { it.dateOrder },
                    orderStatus = it.orderStatus
                )
            )
        },
        onRefresh = {
            ordersMainViewModel.handleIntent(OrdersMainUiIntent.LoadMainOrders)
        })

    uiState.errorMessage?.let { msgError ->
        ReportsDialog(
            imgDialog = R.drawable.ic_error,
            confirmButtonText = stringResource(R.string.btn_ok),
            dialogSubTitle = msgError,
            onConfirmation = {
                ordersMainViewModel.handleIntent(OrdersMainUiIntent.HideDialogs)
            })
    }

    uiState.successOperationMsg?.let { msgSuccessOperation ->
        Toast.makeText(context, stringResource(msgSuccessOperation), Toast.LENGTH_SHORT).show()
        ordersMainViewModel.handleIntent(OrdersMainUiIntent.HideDialogs)
    }


    if (showDialogCreateOrder) {
        // Diseño como iOS: hojita de temporada, nombre sugerido y crear.
        val currentSeason = SeasonUtils.getSeason()
        val seasonColor = when (currentSeason) {
            Season.FALL -> FallColor
            Season.SPRING -> SpringColor
        }
        Dialog(onDismissRequest = { showDialogCreateOrder = false }) {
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
                            showDialogCreateOrder = false
                            ordersMainViewModel.handleIntent(
                                OrdersMainUiIntent.CreateOrderMainList
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.btn_create_order_list),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = { showDialogCreateOrder = false }) {
                        Text(text = stringResource(R.string.btn_cancel))
                    }
                }
            }
        }
    }
    if (showDialogConfirmDeleteOrder) {
        ReportsDialog(
            imgDialog = R.drawable.ic_vector_remove,
            dialogTitle = stringResource(R.string.msg_delete_main_order_title),
            dialogSubTitle = stringResource(
                R.string.msg_delete_main_order_list_body,
                ordersMainViewModel.onGetOrderMainIdToDelete()
            ),
            confirmButtonText = stringResource(R.string.btn_ok),
            cancelButtonText = stringResource(R.string.btn_cancel),
            onDismissRequest = { showDialogConfirmDeleteOrder = false },
            onConfirmation = {
                showDialogConfirmDeleteOrder = false
                ordersMainViewModel.uiState.value.orderMainIdToDelete?.let {
                    ordersMainViewModel.handleIntent(OrdersMainUiIntent.DeleteMainList(it.orderId))
                }

            }
        )
    }

}


@Preview(showBackground = true, showSystemUi = false)
@Composable
fun HomeScreenPreview() {
    ReportsGoTheme {
        OrderMainView(onOrderClick = {}, onDeleteOrderClick = {})
    }

}
