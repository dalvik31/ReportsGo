package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.main_orders

import android.graphics.drawable.VectorDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.OrderMainItem
import com.epacheco.reports.compose_reformat.general_components.SwipeAction
import com.epacheco.reports.compose_reformat.general_components.SwipeRevealActions
import com.epacheco.reports.compose_reformat.model.orders.OrderStatus
import com.epacheco.reports.compose_reformat.model.orders.OrderMain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderList(
    orderMains: List<OrderMain>,
    status: String,
    isRefreshing: Boolean = false,
    onDeleteOrderClick: ((OrderMain) -> Unit)? = null,
    onUpdateStatusOrderClick: ((OrderMain) -> Unit)? = null,
    onOrderClick: ((OrderMain) -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    showImgEmptyList: Boolean?,
) {
    val state = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { onRefresh?.invoke() },
        state = state,
        indicator = {
            Indicator(
                modifier = Modifier.align(Alignment.TopCenter),
                isRefreshing = isRefreshing,
                containerColor = MaterialTheme.colorScheme.onPrimary,
                color = MaterialTheme.colorScheme.primary,
                state = state
            )
        }
    ) {
        if (orderMains.isEmpty() && showImgEmptyList == false) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_vector_empty_main_orders),
                    contentDescription = null,
                )

            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize().padding(horizontal = 8.dp)
                    .background(color = Color.Transparent)
            ) {
                items(orderMains, key = { it.orderId }) { order ->
                    // Swipe a la izquierda: cambiar estado y eliminar.
                    // Eliminar invoca el mismo callback que antes usaba
                    // el long clic, así que la confirmación existente
                    // en la pantalla se conserva.
                    SwipeRevealActions(
                        actions = listOf(
                            SwipeAction(
                                label = if (order.orderStatus == OrderStatus.DONE) {
                                    "En progreso"
                                } else {
                                    "Completada"
                                },
                                icon =if (order.orderStatus == OrderStatus.DONE) {
                                    ImageVector.vectorResource(R.drawable.ic_return)
                                } else {
                                    ImageVector.vectorResource(R.drawable.ic_vector_ok)
                                } ,
                                backgroundColor = Color(0xFF34C759),
                                onClick = { onUpdateStatusOrderClick?.invoke(order) }
                            ),
                            SwipeAction(
                                label = "Eliminar",
                                icon = Icons.Filled.Delete,
                                backgroundColor = Color(0xFFFF3B30),
                                onClick = { onDeleteOrderClick?.invoke(order) }
                            )
                        )
                    ) {
                        OrderMainItem(
                            orderMain = order,
                            onMainOrderClick = {
                                onOrderClick?.invoke(order)
                            },
                            onDeleteOrderClick = {
                                onDeleteOrderClick?.invoke(it)
                            },
                        )
                    }
                }
            }
        }


    }
}