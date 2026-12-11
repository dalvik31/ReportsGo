package com.epacheco.reports.compose_reformat.general_components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.CardColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.model.orders.OrderMain
import com.epacheco.reports.compose_reformat.model.orders.Season
import com.epacheco.reports.compose_reformat.ui.theme.GreenColor
import com.epacheco.reports.compose_reformat.ui.theme.White
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.DateUtils.FORMAT_DATE7
import com.epacheco.reports.compose_reformat.utils.Utils.getCardBackground

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OrderMainItem(
    orderMain: OrderMain,
    onMainOrderClick: (OrderMain) -> Unit,
    onDeleteOrderClick: ((OrderMain) -> Unit)? = null,
) {
    Surface(color = Color.Transparent) {
        Card(
            modifier =
                Modifier
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    // Eliminar ahora es con swipe (ver OrderMainList);
                    // onDeleteOrderClick se conserva en la firma por
                    // compatibilidad pero ya no se usa aquí.
                    .clickable {
                        onMainOrderClick.invoke(orderMain)
                    },
            colors =
                CardColors(
                    contentColor = White,
                    containerColor = MaterialTheme.colorScheme.surface,
                    disabledContentColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                ),
        ) {
            val numOrders = orderMain.orderLists?.size ?: 0
            val numBought = orderMain.orderLists?.values?.count { it?.orderBuy == true } ?: 0
            val numPending = numOrders - numBought
            val progressPercent = if (numOrders == 0) 0 else numBought * 100 / numOrders
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(Color.Transparent),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                getCardBackground(orderMain.orderSeason),
                            ),
                )
                Box {
                    Row(
                        modifier =
                            Modifier
                                .wrapContentHeight()
                                .animateContentSize(
                                    animationSpec =
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow,
                                        ),
                                ),
                    ) {
                        Column(
                            Modifier.wrapContentHeight(),
                            Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier =
                                        Modifier
                                            .wrapContentWidth()
                                            .padding(start = 8.dp),
                                    text =
                                        orderMain.nameOrder
                                            .replaceFirstChar {
                                                if (it.isLowerCase()) {
                                                    it.titlecase(
                                                        java.util.Locale.ROOT,
                                                    )
                                                } else {
                                                    it.toString()
                                                }
                                            }.ifEmpty {
                                                stringResource(
                                                    R.string.order_date_week,
                                                    DateUtils.dateFormat(
                                                        orderMain.dateOrder,
                                                        FORMAT_DATE7,
                                                    ),
                                                )
                                            },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OrderMainStat(
                                    value = numOrders.toString(),
                                    label = "Pedidos",
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    modifier = Modifier.height(36.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                                OrderMainStat(
                                    value = numBought.toString(),
                                    label = "Comprados",
                                    valueColor = GreenColor,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    modifier = Modifier.height(36.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                                OrderMainStat(
                                    value = numPending.toString(),
                                    label = "Pendientes",
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    modifier = Modifier.height(36.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                                OrderMainStat(
                                    value = "$progressPercent%",
                                    label = "Avance",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderMainStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Preview
@Composable
fun OrderMainItemPreview() {
    OrderMainItem(
        OrderMain(orderId = "0", nameOrder = "name", orderSeason = Season.SPRING),
        onMainOrderClick = {},
        onDeleteOrderClick = {},
    )
}
