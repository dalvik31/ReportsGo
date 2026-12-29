package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.orders.main_orders

import androidx.lifecycle.viewModelScope
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.ReportsApp
import com.epacheco.reports.compose_reformat.domain.orders.CreateMainOrderUseCase
import com.epacheco.reports.compose_reformat.domain.orders.DeleteMainOrderUseCase
import com.epacheco.reports.compose_reformat.domain.orders.GetOrdersMainListUseCase
import com.epacheco.reports.compose_reformat.domain.orders.UpdateStatusOrderMainUseCase
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.orders.OrderMain
import com.epacheco.reports.compose_reformat.model.orders.OrderStatus
import com.epacheco.reports.compose_reformat.model.orders.Season
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.DateUtils.FORMAT_DATE7
import com.epacheco.reports.compose_reformat.utils.SeasonUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.text.ifEmpty

@HiltViewModel
class OrdersMainViewModel @Inject constructor(
    private val getOrdersMainListUseCase: GetOrdersMainListUseCase,
    private val deleteMainOrderUseCase: DeleteMainOrderUseCase,
    private val createMainOrderUseCase: CreateMainOrderUseCase,
    private val updateStatusOrderMainUseCase: UpdateStatusOrderMainUseCase,
    private val app: ReportsApp
) :
    BaseViewModel() {

    private val _uiState = MutableStateFlow(OrdersMainUiState())
    val uiState: StateFlow<OrdersMainUiState> = _uiState


    private val _effectFlow = MutableSharedFlow<OrdersMainUiEffect>()
    val effectFlow: SharedFlow<OrdersMainUiEffect> = _effectFlow

    fun handleIntent(intent: OrdersMainUiIntent) {
        when (intent) {
            is OrdersMainUiIntent.DeleteMainList -> deleteMainOrder(intent.orderId)
            OrdersMainUiIntent.LoadMainOrders -> loadMainOrders()
            OrdersMainUiIntent.HideDialogs -> setErrorMsg()
            OrdersMainUiIntent.CreateOrderMainList -> createMainList()
            is OrdersMainUiIntent.UpdateStatusMainList -> updateStatusOrder(
                intent.orderId,
                intent.orderStatus
            )

            is OrdersMainUiIntent.GoToListOrders -> navigateToElementsOrderList(
                intent.orderMainId,
                intent.orderSeason,
                intent.orderNameMain,
                intent.progressList,
                intent.dateOrderMain

            )
        }
    }

    private fun checkUnCompleteOrders() {
        val listInProgress = _uiState.value.orderMains
        if (listInProgress.isNotEmpty()) {
            val listOrderComplete = arrayListOf<String>()
            val listOrderInProgress = arrayListOf<String>()
            for (itemProgressList in listInProgress) {
                val listMainOrder = itemProgressList.orderLists
                if (!listMainOrder.isNullOrEmpty()) {

                    if (itemProgressList.geProgressList() == 1f && itemProgressList.orderStatus == OrderStatus.IN_PROGRESS) {
                        if (!listOrderComplete.contains(itemProgressList.orderId)) {
                            listOrderComplete.add(itemProgressList.orderId)
                        }
                    } else if (itemProgressList.geProgressList() < 1f && itemProgressList.orderStatus == OrderStatus.DONE) {
                        if (!listOrderInProgress.contains(itemProgressList.orderId)) {
                            listOrderInProgress.add(itemProgressList.orderId)
                        }
                    }
                }

            }

            for (orderMainIdItem in listOrderComplete) {
                updateStatusOrder(orderMainIdItem, OrderStatus.IN_PROGRESS, true)
            }
            for (orderMainIdItem in listOrderInProgress) {
                updateStatusOrder(orderMainIdItem, OrderStatus.DONE, true)
            }
        }
    }


    private fun loadMainOrders() =
        viewModelScope.launch {
            loading(true)
            when (val orderMainResponse = getOrdersMainListUseCase()) {
                is Resource.Failure -> {
                }

                is Resource.Success -> {
                    _uiState.update { it.copy(orderMains = orderMainResponse.result) }
                    checkUnCompleteOrders()
                }
            }
            loading(false)
        }

    private fun reloadMainOrders() =
        viewModelScope.launch {
            loading(true)
            when (val orderMainResponse = getOrdersMainListUseCase()) {
                is Resource.Failure -> {
                }

                is Resource.Success -> {
                    _uiState.update { it.copy(orderMains = orderMainResponse.result) }
                }
            }
            loading(false)
        }

    private fun deleteMainOrder(orderId: String) =
        viewModelScope.launch {
            loading(true)
            when (val orderMainResponse = deleteMainOrderUseCase(orderId)) {
                is Resource.Failure -> setErrorMsg(orderMainResponse.exception.message)
                is Resource.Success -> {

                    _uiState.update { it.copy(successOperationMsg = R.string.msg_order_list_delete_success) }
                    loadMainOrders()
                }
            }
            loading(false)
        }

    private fun updateStatusOrder(
        orderId: String,
        orderStatus: OrderStatus,
        comeCheckOrder: Boolean = false
    ) =
        viewModelScope.launch {
            loading(true)
            val newOrderStatus =
                if (orderStatus == OrderStatus.DONE) OrderStatus.IN_PROGRESS else OrderStatus.DONE
            when (val orderMainResponse = updateStatusOrderMainUseCase(orderId, newOrderStatus)) {
                is Resource.Failure -> setErrorMsg(orderMainResponse.exception.message)
                is Resource.Success -> {
                    _uiState.update { it.copy(successOperationMsg = R.string.msg_order_list_update_success) }
                    if (comeCheckOrder) {
                        reloadMainOrders()
                    } else {
                        loadMainOrders()
                    }


                }
            }
            loading(false)
        }


    fun onValueInputListChanged(input: String) {
        _uiState.update { it.copy(listName = input) }
    }

    fun onSetOrderMainIdToDelete(orderMainToDelete: OrderMain) {
        _uiState.update { it.copy(orderMainIdToDelete = orderMainToDelete) }
    }

    fun onGetOrderMainIdToDelete(): String {
        return uiState.value.orderMainIdToDelete?.nameOrder?.ifEmpty {
            DateUtils.dateFormat(
                uiState.value.orderMainIdToDelete?.dateOrder ?: "",
                FORMAT_DATE7
            )
        } ?: ""
    }

    private fun navigateToElementsOrderList(
        orderMainId: String,
        season: Season?,
        nameOrderMain: String,
        progressList: Float,
        dateOrderMain: String
    ) {
        viewModelScope.launch {
            _effectFlow.emit(
                OrdersMainUiEffect.NavigateToElementsMain(
                    orderMainId,
                    season,
                    nameOrderMain,
                    progressList = progressList,
                    dateOrderMain = dateOrderMain
                )
            )
        }
    }

    private fun createMainList() =
        viewModelScope.launch {
            loading(true)
            val orderId = System.currentTimeMillis()
            when (val orderMainMainResponse = createMainOrderUseCase(
                OrderMain(
                    orderId = orderId.toString(),
                    dateOrder = orderId.toString(),
                    nameOrder = uiState.value.listName.ifBlank { DateUtils.suggestedMainOrderName(orderId) },
                    orderDate = DateUtils.dateFormat(orderId.toString(), DateUtils.FORMAT_DATE2),
                    orderSeason = SeasonUtils.getSeason()

                )
            )) {
                is Resource.Failure -> setErrorMsg(orderMainMainResponse.exception.message)
                is Resource.Success -> {
                    _uiState.update { it.copy(listName = "") }
                    loadMainOrders()
                }
            }
            loading(false)
        }

    override fun setErrorMsg(msgError: String?) {
        _uiState.update { it.copy(errorMessage = msgError, successOperationMsg = null) }
    }

    override fun loading(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading) }
    }
}