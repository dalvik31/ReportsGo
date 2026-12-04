package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.sales

import androidx.lifecycle.viewModelScope
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.domain.clients.GetClientDetailUseCase
import com.epacheco.reports.compose_reformat.domain.clients.UpdateClientLimitUseCase
import com.epacheco.reports.compose_reformat.domain.clients.UpdateBalanceClientUseCase
import com.epacheco.reports.compose_reformat.domain.products.GetProductByIdUseCase
import com.epacheco.reports.compose_reformat.domain.products.UpdateStockProductUseCase
import com.epacheco.reports.compose_reformat.domain.sales.CreateSaleUseCase
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.Finances.PaymentType
import com.epacheco.reports.compose_reformat.model.products.Product
import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import com.epacheco.reports.compose_reformat.utils.Constants
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.DateUtils.FORMAT_DATE1
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SalesViewModel @Inject constructor(
    private val getClientDetailUseCase: GetClientDetailUseCase,
    private val getProductByIdUseCase: GetProductByIdUseCase,
    private val createSaleUseCase: CreateSaleUseCase,
) :
    BaseViewModel() {

    private val _uiState = MutableStateFlow(SalesUiState())
    val uiState: StateFlow<SalesUiState> = _uiState


    fun handleIntent(intent: SalesUiIntent) {
        when (intent) {
            SalesUiIntent.Error -> setErrorMsg()
            is SalesUiIntent.GetClientById -> getClientById(intent.clientId)
            is SalesUiIntent.GetProductById -> getProductById(intent.productId)
            is SalesUiIntent.UpdateStock -> updateStock(intent.product, intent.incrementValue)
            is SalesUiIntent.RemoveProductList -> removeProduct(intent.productId)
            is SalesUiIntent.IsCreditSale -> setIsCreditSale(intent.isCreditSale)
            is SalesUiIntent.SetNewLimit -> setNewLimit(intent.newLimit)
            is SalesUiIntent.SetNewLimitUsed -> setNewLimitUsed(intent.newLimitUsed)
            is SalesUiIntent.SaveSale -> saveSale(intent.isCreditSale)
            SalesUiIntent.HideDialogs -> setErrorMsg()
            SalesUiIntent.RemoveClient -> removeClient()
        }
    }


    private fun removeClient() {
        _uiState.update { it.copy(client = null) }
    }

    private fun setNewLimitUsed(newLimitUsed: Double) {
        _uiState.update { it.copy(newLimitUsed = newLimitUsed) }
    }

    private fun setNewLimit(newLimit: Double) {
        _uiState.update { it.copy(newLimit = newLimit) }
    }

    private fun getClientById(clientId: String?) = viewModelScope.launch {
        if (!clientId.isNullOrEmpty()) {

            loading(true)
            when (val clientResponse = getClientDetailUseCase(clientId)) {
                is Resource.Failure -> {
                    setErrorMsg(clientResponse.exception.message)
                }

                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            client = clientResponse.result
                        )
                    }
                }
            }
            loading(false)

        }
    }

    private fun getProductById(productId: String?) = viewModelScope.launch {
        if (!productId.isNullOrEmpty()) {
            loading(true)
            when (val productResponse = getProductByIdUseCase(productId)) {
                is Resource.Failure -> {
                    setErrorMsg(productResponse.exception.message)
                }

                is Resource.Success -> {
                    addProduct(productResponse.result)
                }
            }
            loading(false)
        }

    }

    private fun addProduct(newProduct: Product) {
        val list = _uiState.value.cartProducts.toMutableList()
        val productList = list.find { it.productId == newProduct.productId }
        if (productList != null) {
            updateStock(newProduct, true)
        } else {
            newProduct.auxStock = newProduct.auxStock + 1
            _uiState.update {
                it.copy(
                    cartProducts = it.cartProducts.plus(newProduct),
                )
            }
            sumTotalSale()
        }
    }

    private fun removeProduct(productId: String?) {
        productId?.let { id ->
            val list = _uiState.value.cartProducts.toMutableList()
            val productList = list.find { it.productId == id }
            productList?.let { product ->
                subtractTotalSale(product)
                val indexItem = list.indexOf(productList)
                list.remove(list[indexItem])
                _uiState.update {
                    it.copy(
                        cartProducts = list,
                    )
                }
            }

        }
    }


    private fun updateStock(newProduct: Product, incrementValue: Boolean) {
        val list = _uiState.value.cartProducts.toMutableList()
        val productList = list.find { it.productId == newProduct.productId }
        if (productList != null) {
            val validationIncrementValue = productList.auxStock < newProduct.inStock
            val validationDecrementValue = productList.auxStock > 0
            val executeValidation =
                if (incrementValue) validationIncrementValue else validationDecrementValue
            if (executeValidation) {
                val indexItem = list.indexOf(productList)
                productList.auxStock =
                    if (incrementValue) productList.auxStock + 1 else productList.auxStock - 1
                list[indexItem] = productList
                _uiState.update {
                    it.copy(
                        cartProducts = list,
                    )
                }
                if (incrementValue) {
                    sumTotalSale()
                } else {
                    subtractTotalSale(newProduct)
                }

            }
        }
    }

    private fun sumTotalSale() {
        _uiState.update {
            it.copy(
                totalSale = it.cartProducts.sumOf { product -> product.productPriceSale * product.auxStock }
            )
        }
    }

    private fun subtractTotalSale(product: Product) {
        _uiState.update {
            it.copy(
                totalSale = if (it.totalSale != null) it.totalSale - (product.productPriceSale) else it.totalSale
            )
        }
    }

    private fun setIsCreditSale(isCreditSale: Boolean) {
        _uiState.update {
            it.copy(
                isCreditSale = isCreditSale
            )
        }
    }

    private fun getSaleDetail(product: Product): Sale {

        val saleId = System.currentTimeMillis().toString()
        return Sale(
            saleId = DateUtils.dateFormat(saleId, FORMAT_DATE1),
            paymentType = if (uiState.value.isCreditSale) PaymentType.CREDIT else PaymentType.CASH,
            idClient = uiState.value.client?.id ?: Constants.ID_GENERIC_SALES,
            nameClient = uiState.value.client?.name ?: "",
            imgProduct = product.urlImage,
            auxStock = product.auxStock,
            productName = product.productName,
            productPriceBuy = product.productPriceBuy,
            productPriceSale = product.productPriceSale,
            productId = product.productId,
            saleDate = saleId,
        )
    }

    private fun saveSale(isCreditSale: Boolean) = viewModelScope.launch {
        val listProducts = uiState.value.cartProducts
        if (listProducts.isEmpty()) return@launch
        loading(true)
        // Una sola llamada: la RPC crea todas las filas, baja el stock de
        // cada producto y (si es a crédito) actualiza deuda y límite del
        // cliente, todo en una transacción. Si algo falla, no queda nada
        // a medias y el mensaje del error es el que devuelve la función
        // (por ejemplo, "Stock insuficiente para ...").
        val items = listProducts.map { getSaleDetail(it) }
        when (val response = createSaleUseCase(items, isCreditSale)) {
            is Resource.Failure -> {
                setErrorMsg(response.exception.message)
            }
            is Resource.Success -> {
                resetValues()
            }
        }
        loading(false)
    }


    private fun resetValues() {
        _uiState.update {
            it.copy(
                successOperationMsg = R.string.msg_sale_update,
                cartProducts = emptyList(),
                totalSale = null,
                isCreditSale = false,
                product = null
            )
        }
        getClientById(uiState.value.client?.id)
    }

    override fun setErrorMsg(msgError: String?) {
        _uiState.update { it.copy(errorMessage = msgError, successOperationMsg = null) }
    }

    override fun loading(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading) }
    }
}